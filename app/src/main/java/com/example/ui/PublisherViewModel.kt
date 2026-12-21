package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PublisherMetric
import com.example.data.PublisherPayoutAccount
import com.example.data.PublisherPayoutInput
import com.example.data.PublisherRepository
import com.example.data.PublisherVaultConfig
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
class PublisherViewModel(
    private val repository: PublisherRepository,
) : ViewModel() {

    private val _retryTrigger = MutableStateFlow(0)
    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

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
                        emit(UiState.Error(root.localizedMessage ?: "Failed to load $label."))
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val metricsState: StateFlow<UiState<List<PublisherMetric>>> =
        observeSafe("publisher metrics") { repository.observeAllMetrics() }

    val vaultConfigState: StateFlow<UiState<PublisherVaultConfig>> =
        observeSafe("publisher config") { repository.observeVaultConfig() }

    val payoutAccountsState: StateFlow<UiState<List<PublisherPayoutAccount>>> =
        observeSafe("publisher payout vault") { repository.observePayoutAccounts() }

    fun retry() {
        _retryTrigger.value += 1
    }

    fun saveConfig(config: PublisherVaultConfig, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveVaultConfig(config)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _messages.emit("Private monetization rate estimates updated.")
                    onDone(true)
                },
                onFailure = {
                    _messages.emit(it.message ?: "Could not save publisher configuration.")
                    onDone(false)
                },
            )
        }
    }

    fun addPayoutAccount(input: PublisherPayoutInput, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.addPayoutAccount(input)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _messages.emit("Masked payout destination saved privately.")
                    onDone(true)
                },
                onFailure = {
                    _messages.emit(it.message ?: "Could not save payout account.")
                    onDone(false)
                },
            )
        }
    }

    fun deletePayoutAccount(accountId: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deletePayoutAccount(accountId)
            _isSaving.value = false
            result.fold(
                onSuccess = { _messages.emit("Masked payout destination removed.") },
                onFailure = { _messages.emit(it.message ?: "Could not remove destination.") },
            )
        }
    }

    private companion object {
        const val TAG = "PublisherVM"
    }
}
