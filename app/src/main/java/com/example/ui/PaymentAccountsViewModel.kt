package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PaymentAccount
import com.example.data.PaymentAccountInput
import com.example.data.PaymentAccountRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class PaymentAccountsViewModel(
    private val repository: PaymentAccountRepository,
    val currentUserId: String,
) : ViewModel() {

    private val _retryTrigger = MutableStateFlow(0)
    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val accountsState: StateFlow<UiState<List<PaymentAccount>>> = _retryTrigger
        .flatMapLatest {
            repository.observePaymentAccounts(currentUserId)
                .map<List<PaymentAccount>, UiState<List<PaymentAccount>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    Log.w(TAG, "Error observing payment accounts", root)
                    emit(UiState.Error(root.localizedMessage ?: "Failed to load saved payment methods."))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    fun retry() {
        _retryTrigger.value += 1
    }

    fun addAccount(input: PaymentAccountInput, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.savePaymentAccount(currentUserId, input)
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _messages.emit("${input.provider} saved securely")
                    onDone(true)
                },
                onFailure = {
                    _messages.emit(it.message ?: "Could not save payment method.")
                    onDone(false)
                },
            )
        }
    }

    fun togglePreferred(account: PaymentAccount) {
        viewModelScope.launch {
            repository.setPreferred(currentUserId, account.id, !account.preferredAccount).fold(
                onSuccess = { _messages.emit(if (!account.preferredAccount) "${account.provider} set as preferred" else "Unset preferred") },
                onFailure = { _messages.emit(it.message ?: "Could not update method.") },
            )
        }
    }

    fun deleteAccount(accountId: String) {
        viewModelScope.launch {
            repository.deleteAccount(currentUserId, accountId).fold(
                onSuccess = { _messages.emit("Payment method removed") },
                onFailure = { _messages.emit(it.message ?: "Could not remove payment method.") },
            )
        }
    }

    private companion object {
        const val TAG = "PaymentsVM"
    }
}
