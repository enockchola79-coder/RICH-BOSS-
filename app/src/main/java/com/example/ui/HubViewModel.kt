package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AdCopyDraft
import com.example.ai.GhostLineAiAssistant
import com.example.ai.RoyaltyClaimDraft
import com.example.data.AdCampaign
import com.example.data.AdCampaignInput
import com.example.data.AdPlacement
import com.example.data.AdStatus
import com.example.data.HubRepository
import com.example.data.ListingStatus
import com.example.data.MarketplaceListing
import com.example.data.MarketplaceListingInput
import com.example.data.PaymentRail
import com.example.data.RoyaltyEntry
import com.example.data.RoyaltyInput
import com.example.data.RoyaltyStatus
import com.example.data.SecurityReport
import com.example.data.SecurityReportInput
import com.example.data.SecurityReportStatus
import com.example.data.TradeOrder
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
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
class HubViewModel(
    private val repository: HubRepository,
    val currentUserId: String,
    private val displayName: String,
    private val aiAssistant: GhostLineAiAssistant = GhostLineAiAssistant(),
) : ViewModel() {

    private val _retryTrigger = MutableStateFlow(0)
    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _claimDraftState = MutableStateFlow<AiUiState<RoyaltyClaimDraft>>(AiUiState.Idle)
    val claimDraftState: StateFlow<AiUiState<RoyaltyClaimDraft>> = _claimDraftState.asStateFlow()

    private val _adCopyState = MutableStateFlow<AiUiState<AdCopyDraft>>(AiUiState.Idle)
    val adCopyState: StateFlow<AiUiState<AdCopyDraft>> = _adCopyState.asStateFlow()

    private fun <T> observeState(
        label: String,
        source: () -> Flow<List<T>>,
    ): StateFlow<UiState<List<T>>> = _retryTrigger
        .flatMapLatest {
            source()
                .map<List<T>, UiState<List<T>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    Log.w(TAG, "Error observing $label", root)
                    emit(UiState.Error(root.localizedMessage ?: "Failed to sync $label."))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val royaltiesState: StateFlow<UiState<List<RoyaltyEntry>>> =
        observeState("royalties") { repository.observeRoyalties(currentUserId) }

    val publicListingsState: StateFlow<UiState<List<MarketplaceListing>>> =
        observeState("marketplace listings") { repository.observePublicListings(currentUserId) }

    val myListingsState: StateFlow<UiState<List<MarketplaceListing>>> =
        observeState("your listings") { repository.observeMyListings(currentUserId) }

    val myOrdersState: StateFlow<UiState<List<TradeOrder>>> =
        observeState("trade orders") { repository.observeMyOrders(currentUserId) }

    val activeAdsState: StateFlow<UiState<List<AdCampaign>>> =
        observeState("sponsored ads") { repository.observeActiveAds(currentUserId) }

    val myAdsState: StateFlow<UiState<List<AdCampaign>>> =
        observeState("your campaigns") { repository.observeMyAds(currentUserId) }

    val reportsState: StateFlow<UiState<List<SecurityReport>>> =
        observeState("security reports") { repository.observeSecurityReports(currentUserId) }

    fun refreshAll() {
        _retryTrigger.value += 1
    }

    fun clearClaimDraft() {
        _claimDraftState.value = AiUiState.Idle
    }

    fun clearAdCopyDraft() {
        _adCopyState.value = AiUiState.Idle
    }

    // ---- Royalties ----
    fun saveRoyalty(editingId: String?, input: RoyaltyInput, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = if (editingId == null) {
                repository.createRoyalty(currentUserId, input).map { Unit }
            } else {
                repository.updateRoyalty(currentUserId, editingId, input)
            }
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _messages.emit(if (editingId == null) "Work registered for royalties" else "Royalty entry updated")
                    onDone(true)
                },
                onFailure = {
                    _messages.emit(it.message ?: "Could not save royalty entry.")
                    onDone(false)
                },
            )
        }
    }

    fun saveRoyaltiesBatch(inputs: List<RoyaltyInput>, onDone: (Boolean) -> Unit = {}) {
        if (inputs.isEmpty()) {
            onDone(false)
            return
        }
        if (inputs.size == 1) {
            saveRoyalty(null, inputs.first(), onDone)
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            var savedCount = 0
            var lastError: String? = null
            inputs.forEach { input ->
                val result = repository.createRoyalty(currentUserId, input)
                result.fold(
                    onSuccess = { savedCount += 1 },
                    onFailure = { lastError = it.message },
                )
            }
            _isMutating.value = false
            if (savedCount > 0) {
                val msg = if (savedCount == inputs.size) {
                    "Tracking work across $savedCount platforms"
                } else {
                    "Saved $savedCount of ${inputs.size} platforms${lastError?.let { " ($it)" }.orEmpty()}"
                }
                _messages.emit(msg)
                onDone(true)
            } else {
                _messages.emit(lastError ?: "Could not save royalty entries.")
                onDone(false)
            }
        }
    }

    fun cycleRoyaltyStatus(entry: RoyaltyEntry) {
        viewModelScope.launch {
            val next = entry.parsedStatus.next()
            repository.updateRoyaltyStatus(currentUserId, entry.id, next).fold(
                onSuccess = { _messages.emit("${entry.workTitle} → ${next.label}") },
                onFailure = { _messages.emit(it.message ?: "Could not update status.") },
            )
        }
    }

    fun setRoyaltyStatus(entryId: String, status: RoyaltyStatus) {
        viewModelScope.launch {
            repository.updateRoyaltyStatus(currentUserId, entryId, status).fold(
                onSuccess = { _messages.emit("Status updated to ${status.label}") },
                onFailure = { _messages.emit(it.message ?: "Could not update status.") },
            )
        }
    }

    fun saveClaimDraft(entryId: String, draft: String) {
        viewModelScope.launch {
            repository.saveRoyaltyClaimDraft(currentUserId, entryId, draft).fold(
                onSuccess = { _messages.emit("Claim notice saved to work record") },
                onFailure = { _messages.emit(it.message ?: "Could not save claim draft.") },
            )
        }
    }

    fun deleteRoyalty(entryId: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteRoyalty(currentUserId, entryId)
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _messages.emit("Royalty entry removed")
                    onDone(true)
                },
                onFailure = {
                    _messages.emit(it.message ?: "Could not delete entry.")
                    onDone(false)
                },
            )
        }
    }

    fun generateRoyaltyClaim(entry: RoyaltyEntry) {
        viewModelScope.launch {
            _claimDraftState.value = AiUiState.Loading
            try {
                val result = aiAssistant.draftRoyaltyClaim(
                    workTitle = entry.workTitle,
                    artistName = entry.artistName.ifBlank { displayName },
                    platform = entry.platform,
                    isrcCode = entry.isrcCode,
                    streamsCount = entry.streamsCount,
                    splitPct = entry.royaltySplitPct,
                    formattedAmount = entry.formattedAccrued,
                    notes = entry.claimNotes,
                )
                _claimDraftState.value = AiUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _claimDraftState.value = AiUiState.Error("Claim drafting timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI claim drafting failed", e)
                _claimDraftState.value = AiUiState.Error(e.localizedMessage ?: "Failed to draft claim notice.")
            }
        }
    }

    // ---- Marketplace & Trade Orders ----
    fun createListing(input: MarketplaceListingInput, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createListing(currentUserId, input)
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _messages.emit("Listing published to Marketplace")
                    onDone(true)
                },
                onFailure = {
                    _messages.emit(it.message ?: "Could not publish listing.")
                    onDone(false)
                },
            )
        }
    }

    fun setListingStatus(listingId: String, status: ListingStatus) {
        viewModelScope.launch {
            repository.updateListingStatus(currentUserId, listingId, status).fold(
                onSuccess = { _messages.emit("Listing marked ${status.label}") },
                onFailure = { _messages.emit(it.message ?: "Could not update listing.") },
            )
        }
    }

    fun deleteListing(listingId: String) {
        viewModelScope.launch {
            repository.deleteListing(currentUserId, listingId).fold(
                onSuccess = { _messages.emit("Listing deleted") },
                onFailure = { _messages.emit(it.message ?: "Could not delete listing.") },
            )
        }
    }

    fun placeTradeOrder(listing: MarketplaceListing, offerNote: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createTradeOrder(currentUserId, displayName, listing, offerNote)
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _messages.emit("Protected offer sent to ${listing.sellerName}")
                    onDone(true)
                },
                onFailure = {
                    _messages.emit(it.message ?: "Could not send offer.")
                    onDone(false)
                },
            )
        }
    }

    fun verifyOrderEscrow(
        orderId: String,
        escrowRef: String,
        paymentRail: PaymentRail? = null,
        paymentProvider: String = "",
    ) {
        viewModelScope.launch {
            repository.markOrderEscrowHeld(
                userId = currentUserId,
                orderId = orderId,
                escrowRef = escrowRef,
                paymentRail = paymentRail,
                paymentProvider = paymentProvider,
            ).fold(
                onSuccess = {
                    val via = if (paymentProvider.isNotBlank()) " via $paymentProvider" else ""
                    _messages.emit("Escrow verification reference recorded$via")
                },
                onFailure = { _messages.emit(it.message ?: "Could not verify escrow.") },
            )
        }
    }

    fun markOrderDelivered(orderId: String, deliveryNote: String) {
        viewModelScope.launch {
            repository.markOrderDelivered(currentUserId, orderId, deliveryNote).fold(
                onSuccess = { _messages.emit("Order marked delivered for buyer confirmation") },
                onFailure = { _messages.emit(it.message ?: "Could not mark delivered.") },
            )
        }
    }

    fun confirmOrderCompleted(orderId: String) {
        viewModelScope.launch {
            repository.markOrderCompleted(currentUserId, orderId).fold(
                onSuccess = { _messages.emit("Trade completed and locked in audit log") },
                onFailure = { _messages.emit(it.message ?: "Could not complete trade.") },
            )
        }
    }

    fun raiseOrderDispute(orderId: String, reason: String) {
        viewModelScope.launch {
            repository.markOrderDisputed(currentUserId, orderId, reason).fold(
                onSuccess = { _messages.emit("Dispute logged on trade order") },
                onFailure = { _messages.emit(it.message ?: "Could not raise dispute.") },
            )
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            repository.cancelOrder(currentUserId, orderId).fold(
                onSuccess = { _messages.emit("Trade offer cancelled") },
                onFailure = { _messages.emit(it.message ?: "Could not cancel order.") },
            )
        }
    }

    // ---- Ads & Campaigns ----
    fun createAdCampaign(input: AdCampaignInput, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createAdCampaign(currentUserId, input)
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _messages.emit("Ad campaign created")
                    onDone(true)
                },
                onFailure = {
                    _messages.emit(it.message ?: "Could not launch campaign.")
                    onDone(false)
                },
            )
        }
    }

    fun setAdStatus(campaignId: String, status: AdStatus) {
        viewModelScope.launch {
            repository.updateAdStatus(currentUserId, campaignId, status).fold(
                onSuccess = { _messages.emit("Campaign set to ${status.label}") },
                onFailure = { _messages.emit(it.message ?: "Could not update campaign.") },
            )
        }
    }

    fun recordAdClick(campaignId: String) {
        viewModelScope.launch {
            repository.recordAdClick(currentUserId, campaignId)
        }
    }

    fun deleteAdCampaign(campaignId: String) {
        viewModelScope.launch {
            repository.deleteAdCampaign(currentUserId, campaignId).fold(
                onSuccess = { _messages.emit("Campaign deleted") },
                onFailure = { _messages.emit(it.message ?: "Could not delete campaign.") },
            )
        }
    }

    fun generateAdCopy(
        businessName: String,
        productDescription: String,
        targetAudience: String,
        placement: AdPlacement,
    ) {
        viewModelScope.launch {
            _adCopyState.value = AiUiState.Loading
            try {
                val result = aiAssistant.draftAdCopy(
                    businessName = businessName,
                    productDescription = productDescription,
                    targetAudience = targetAudience,
                    placementLabel = placement.label,
                )
                _adCopyState.value = AiUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _adCopyState.value = AiUiState.Error("Ad drafting timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI ad drafting failed", e)
                _adCopyState.value = AiUiState.Error(e.localizedMessage ?: "Failed to draft ad copy.")
            }
        }
    }

    // ---- Security & Disputes ----
    fun submitSecurityReport(input: SecurityReportInput, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createSecurityReport(currentUserId, input)
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _messages.emit("Security report filed safely")
                    onDone(true)
                },
                onFailure = {
                    _messages.emit(it.message ?: "Could not submit report.")
                    onDone(false)
                },
            )
        }
    }

    fun updateReportStatus(reportId: String, status: SecurityReportStatus) {
        viewModelScope.launch {
            repository.updateReportStatus(currentUserId, reportId, status).fold(
                onSuccess = { _messages.emit("Report updated to ${status.label}") },
                onFailure = { _messages.emit(it.message ?: "Could not update report.") },
            )
        }
    }

    private companion object {
        const val TAG = "HubVM"
    }
}
