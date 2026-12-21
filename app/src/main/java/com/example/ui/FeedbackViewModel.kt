package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.CommunityCommentDigest
import com.example.ai.CommunityModernizationReport
import com.example.ai.GhostLineAiAssistant
import com.example.ai.UniversalNeedInsight
import com.example.data.ImprovementArea
import com.example.data.ImprovementComment
import com.example.data.ImprovementCommentInput
import com.example.data.ImprovementRepository
import com.example.data.ImprovementStatus
import com.example.data.ModernTag
import com.example.data.ModernizationAction
import com.example.data.ModernizationActionInput
import com.example.data.ModernizationStatus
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
class FeedbackViewModel(
    private val repository: ImprovementRepository,
    val currentUserId: String,
    private val displayName: String,
    private val aiAssistant: GhostLineAiAssistant = GhostLineAiAssistant(),
) : ViewModel() {

    private val _retryTrigger = MutableStateFlow(0)
    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _analysisState = MutableStateFlow<AiUiState<CommunityModernizationReport>>(AiUiState.Idle)
    val analysisState: StateFlow<AiUiState<CommunityModernizationReport>> = _analysisState.asStateFlow()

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

    val commentsState: StateFlow<UiState<List<ImprovementComment>>> =
        observeState("improvement comments") { repository.observeComments(currentUserId) }

    val actionsState: StateFlow<UiState<List<ModernizationAction>>> =
        observeState("modernization roadmap") { repository.observeActions(currentUserId) }

    fun retry() {
        _retryTrigger.value += 1
    }

    fun postComment(
        title: String,
        body: String,
        area: ImprovementArea,
        modernTag: ModernTag,
        onDone: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createComment(
                currentUserId,
                ImprovementCommentInput(
                    authorName = displayName,
                    title = title,
                    body = body,
                    area = area,
                    modernTag = modernTag,
                ),
            )
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _messages.emit("Improvement comment shared with members")
                    onDone(true)
                },
                onFailure = {
                    _messages.emit(it.message ?: "Could not post comment.")
                    onDone(false)
                },
            )
        }
    }

    fun toggleCommentVote(commentId: String) {
        viewModelScope.launch {
            repository.toggleCommentVote(currentUserId, commentId).fold(
                onSuccess = { added ->
                    _messages.emit(if (added) "You seconded this improvement" else "Support removed")
                },
                onFailure = {
                    _messages.emit(it.message ?: "Could not update vote.")
                },
            )
        }
    }

    fun updateCommentStatus(commentId: String, status: ImprovementStatus, note: String = "") {
        viewModelScope.launch {
            repository.updateCommentStatus(currentUserId, commentId, status, note).fold(
                onSuccess = { _messages.emit("Comment marked ${status.label}") },
                onFailure = { _messages.emit(it.message ?: "Could not update status.") },
            )
        }
    }

    fun deleteComment(commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(currentUserId, commentId).fold(
                onSuccess = { _messages.emit("Comment removed") },
                onFailure = { _messages.emit(it.message ?: "Could not delete comment.") },
            )
        }
    }

    fun analyzeUniversalNeeds(comments: List<ImprovementComment>) {
        if (comments.isEmpty()) {
            _analysisState.value = AiUiState.Error("Post at least one member comment first so AI can identify shared priorities.")
            return
        }
        viewModelScope.launch {
            _analysisState.value = AiUiState.Loading
            try {
                val digest = comments.map {
                    CommunityCommentDigest(
                        id = it.id,
                        title = it.title,
                        body = it.body,
                        area = it.area,
                        modernTag = it.modernTag,
                        votes = it.effectiveVotes,
                    )
                }
                val report = aiAssistant.analyzeCommunityNeeds(digest)
                _analysisState.value = AiUiState.Success(report)
            } catch (e: TimeoutCancellationException) {
                _analysisState.value = AiUiState.Error("Analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Community needs analysis failed", e)
                _analysisState.value = AiUiState.Error(e.localizedMessage ?: "Could not analyze member comments.")
            }
        }
    }

    fun adoptNeedAsAction(insight: UniversalNeedInsight, totalCommentsAnalyzed: Int) {
        viewModelScope.launch {
            _isMutating.value = true
            val summary = buildString {
                append(insight.rationale.trim())
                if (insight.modernSocietyFit.isNotBlank()) {
                    append(" • ")
                    append(insight.modernSocietyFit.trim())
                }
            }.take(600)

            val result = repository.createAction(
                currentUserId,
                ModernizationActionInput(
                    authorName = displayName,
                    title = insight.title,
                    summary = summary.ifBlank { "Community-identified modernization priority." },
                    area = ImprovementArea.fromKey(insight.areaKey),
                    modernTag = ModernTag.fromKey(insight.modernTagKey),
                    actionSteps = insight.actionSteps,
                    basedOnCommentCount = totalCommentsAnalyzed,
                    sourceCommentIds = insight.sourceCommentIds,
                ),
            )
            _isMutating.value = false
            result.fold(
                onSuccess = { _messages.emit("Published '${insight.title}' to shared roadmap") },
                onFailure = { _messages.emit(it.message ?: "Could not publish modernization action.") },
            )
        }
    }

    fun toggleActionVote(actionId: String) {
        viewModelScope.launch {
            repository.toggleActionVote(currentUserId, actionId).fold(
                onSuccess = { added ->
                    _messages.emit(if (added) "Backed this modernization plan" else "Backing removed")
                },
                onFailure = { _messages.emit(it.message ?: "Could not update vote.") },
            )
        }
    }

    fun updateActionStatus(actionId: String, status: ModernizationStatus) {
        viewModelScope.launch {
            repository.updateActionStatus(currentUserId, actionId, status).fold(
                onSuccess = { _messages.emit("Roadmap item marked ${status.label}") },
                onFailure = { _messages.emit(it.message ?: "Could not update roadmap status.") },
            )
        }
    }

    fun deleteAction(actionId: String) {
        viewModelScope.launch {
            repository.deleteAction(currentUserId, actionId).fold(
                onSuccess = { _messages.emit("Roadmap item removed") },
                onFailure = { _messages.emit(it.message ?: "Could not remove item.") },
            )
        }
    }

    private companion object {
        const val TAG = "FeedbackVM"
    }
}
