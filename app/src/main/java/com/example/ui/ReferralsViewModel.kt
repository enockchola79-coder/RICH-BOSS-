package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ReferralPayoutClaim
import com.example.data.ReferralPayoutInput
import com.example.data.ReferralRedemption
import com.example.data.ReferralRepository
import com.example.data.ReferralRules
import com.example.data.generateReferralCodeForUid
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ReferralsViewModel(
    private val repository: ReferralRepository,
    val currentUserId: String,
    private val displayName: String,
) : ViewModel() {

    val myReferralCode: String = generateReferralCodeForUid(currentUserId)

    private val _retryTrigger = MutableStateFlow(0)
    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private fun <T> observeSafe(label: String, source: () -> Flow<T>): StateFlow<UiState<T>> =
        _retryTrigger
            .flatMapLatest {
                source()
                    .map<T, UiState<T>> { UiState.Success(it) }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        val root = fsError ?: error
                        Log.w(TAG, "Error observing $label", root)
                        emit(UiState.Error(root.localizedMessage ?: "Failed to sync $label."))
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val incomingRedemptionsState: StateFlow<UiState<List<ReferralRedemption>>> =
        observeSafe("referrals") { repository.observeIncomingRedemptions(currentUserId) }

    val myRedemptionState: StateFlow<UiState<ReferralRedemption?>> =
        observeSafe("my redemption") { repository.observeMyRedemptionStatus(currentUserId) }

    val payoutClaimsState: StateFlow<UiState<List<ReferralPayoutClaim>>> =
        observeSafe("payout claims") { repository.observeMyPayoutClaims(currentUserId) }

    init {
        viewModelScope.launch {
            repository.ensureMyReferralCode(currentUserId, displayName)
            repository.confirmMyReferralAppAccess(currentUserId, displayName)
        }
    }

    fun retry() {
        _retryTrigger.value += 1
        viewModelScope.launch {
            repository.ensureMyReferralCode(currentUserId, displayName)
            repository.confirmMyReferralAppAccess(currentUserId, displayName)
        }
    }

    fun confirmMyAccess() {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.confirmMyReferralAppAccess(currentUserId, displayName)
            _isMutating.value = false
            result.fold(
                onSuccess = { confirmed ->
                    if (confirmed) {
                        _messages.emit("App access confirmed! Your referrer's K10.00 progress is now credited.")
                    } else {
                        _messages.emit("Your app access is already verified.")
                    }
                },
                onFailure = {
                    _messages.emit(it.message ?: "Could not confirm app access right now.")
                },
            )
        }
    }

    fun redeemCode(rawCode: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.redeemReferralCode(currentUserId, displayName, rawCode)
            _isMutating.value = false
            result.fold(
                onSuccess = { msg ->
                    _messages.emit(msg)
                    onDone(true)
                },
                onFailure = {
                    _messages.emit(it.message ?: "Could not verify referral code.")
                    onDone(false)
                },
            )
        }
    }

    fun claimK10Reward(input: ReferralPayoutInput, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val allRedemptions = (incomingRedemptionsState.value as? UiState.Success)?.data.orEmpty()
            val accessedInvitees = allRedemptions
                .filter { it.appAccessed }
                .map { it.inviteeUid }
            val alreadyClaimed = (payoutClaimsState.value as? UiState.Success)?.data.orEmpty()
                .flatMap { it.inviteeUids }
                .toSet()
            val unclaimed = accessedInvitees.filterNot { it in alreadyClaimed }.distinct()

            if (unclaimed.size < ReferralRules.REQUIRED_INVITES) {
                val pendingCount = allRedemptions.count { !it.appAccessed && it.inviteeUid !in alreadyClaimed }
                val remaining = ReferralRules.REQUIRED_INVITES - unclaimed.size
                val hint = if (pendingCount > 0) " ($pendingCount awaiting app access)" else ""
                _messages.emit("$remaining more friend${if (remaining == 1) "" else "s"} must access the app with your code to unlock K10.00$hint.")
                onDone(false)
                return@launch
            }

            _isMutating.value = true
            val result = repository.submitK10PayoutClaim(
                userId = currentUserId,
                code = myReferralCode,
                unclaimedInviteeUids = unclaimed,
                input = input,
            )
            _isMutating.value = false
            result.fold(
                onSuccess = { ref ->
                    _messages.emit("K10.00 payout request queued ($ref) via ${input.payoutProvider}")
                    onDone(true)
                },
                onFailure = {
                    _messages.emit(it.message ?: "Could not submit K10.00 payout claim.")
                    onDone(false)
                },
            )
        }
    }

    private companion object {
        const val TAG = "ReferralsVM"
    }
}
