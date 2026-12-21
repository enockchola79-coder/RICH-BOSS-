package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ConversationReplyPlan
import com.example.ai.GhostLineAiAssistant
import com.example.ai.ReplyTone
import com.example.ai.TaskCompletionPlan
import com.example.data.PilotTask
import com.example.data.PilotTaskInput
import com.example.data.PilotTaskRepository
import com.example.data.TaskPriority
import com.example.data.TaskSortOption
import com.example.data.TaskStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiUiState<out T> {
    data object Idle : AiUiState<Nothing>
    data object Loading : AiUiState<Nothing>
    data class Success<T>(val data: T) : AiUiState<T>
    data class Error(val message: String) : AiUiState<Nothing>
}

data class FilterState(
    val statusFilter: TaskStatus? = null,
    val priorityFilter: TaskPriority? = null,
    val searchQuery: String = "",
    val sortOption: TaskSortOption = TaskSortOption.PRIORITY_DESC,
) {
    val hasActiveFilters: Boolean
        get() = statusFilter != null || priorityFilter != null || searchQuery.isNotBlank()
}

data class DashboardMetrics(
    val totalCount: Int = 0,
    val pendingCount: Int = 0,
    val inProgressCount: Int = 0,
    val completedCount: Int = 0,
    val criticalOpenCount: Int = 0,
    val highOpenCount: Int = 0,
) {
    val completionFraction: Float
        get() = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()
}

data class DashboardUiModel(
    val tasksState: UiState<List<PilotTask>> = UiState.Loading,
    val filteredTasks: List<PilotTask> = emptyList(),
    val metrics: DashboardMetrics = DashboardMetrics(),
    val filters: FilterState = FilterState(),
)

sealed interface TaskSnackbarEvent {
    data class StatusUpdated(
        val taskId: String,
        val callsign: String,
        val previousStatus: TaskStatus,
        val newStatus: TaskStatus,
    ) : TaskSnackbarEvent

    data class Message(val text: String, val isError: Boolean = false) : TaskSnackbarEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class TaskViewModel(
    private val repository: PilotTaskRepository,
    private val currentUserId: String,
    private val aiAssistant: GhostLineAiAssistant = GhostLineAiAssistant(),
) : ViewModel() {

    private val _filters = MutableStateFlow(FilterState())
    val filters: StateFlow<FilterState> = _filters.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _events = MutableSharedFlow<TaskSnackbarEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<TaskSnackbarEvent> = _events.asSharedFlow()

    private val _aiReplyState = MutableStateFlow<AiUiState<ConversationReplyPlan>>(AiUiState.Idle)
    val aiReplyState: StateFlow<AiUiState<ConversationReplyPlan>> = _aiReplyState.asStateFlow()

    private val _aiPlanState = MutableStateFlow<AiUiState<TaskCompletionPlan>>(AiUiState.Idle)
    val aiPlanState: StateFlow<AiUiState<TaskCompletionPlan>> = _aiPlanState.asStateFlow()

    private val _retryTrigger = MutableStateFlow(0)

    private val rawTasksState: StateFlow<UiState<List<PilotTask>>> = _retryTrigger
        .flatMapLatest {
            repository.observeTasks(currentUserId)
                .map<List<PilotTask>, UiState<List<PilotTask>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing pilot tasks", rootError)
                    emit(UiState.Error(rootError.localizedMessage ?: "Failed to load pilot tasks."))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val dashboard: StateFlow<DashboardUiModel> = combine(
        rawTasksState,
        _filters,
    ) { state, filter ->
        when (state) {
            is UiState.Loading -> DashboardUiModel(
                tasksState = UiState.Loading,
                filters = filter,
            )

            is UiState.Error -> DashboardUiModel(
                tasksState = state,
                filters = filter,
            )

            is UiState.Success -> {
                val all = state.data
                val metrics = DashboardMetrics(
                    totalCount = all.size,
                    pendingCount = all.count { it.parsedStatus == TaskStatus.PENDING },
                    inProgressCount = all.count { it.parsedStatus == TaskStatus.IN_PROGRESS },
                    completedCount = all.count { it.parsedStatus == TaskStatus.COMPLETED },
                    criticalOpenCount = all.count {
                        it.parsedPriority == TaskPriority.CRITICAL &&
                            it.parsedStatus != TaskStatus.COMPLETED
                    },
                    highOpenCount = all.count {
                        it.parsedPriority == TaskPriority.HIGH &&
                            it.parsedStatus != TaskStatus.COMPLETED
                    },
                )
                val filtered = applyFiltersAndSort(all, filter)
                DashboardUiModel(
                    tasksState = state,
                    filteredTasks = filtered,
                    metrics = metrics,
                    filters = filter,
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = DashboardUiModel(),
    )

    fun setStatusFilter(status: TaskStatus?) {
        _filters.value = _filters.value.copy(statusFilter = status)
    }

    fun setPriorityFilter(priority: TaskPriority?) {
        val next = if (_filters.value.priorityFilter == priority) null else priority
        _filters.value = _filters.value.copy(priorityFilter = next)
    }

    fun setSearchQuery(query: String) {
        _filters.value = _filters.value.copy(searchQuery = query)
    }

    fun setSortOption(option: TaskSortOption) {
        _filters.value = _filters.value.copy(sortOption = option)
    }

    fun clearFilters() {
        _filters.value = FilterState(sortOption = _filters.value.sortOption)
    }

    fun triggerRefresh() {
        _retryTrigger.value += 1
    }

    fun clearAiResults() {
        _aiReplyState.value = AiUiState.Idle
        _aiPlanState.value = AiUiState.Idle
    }

    fun generateConversationReplies(
        platform: String,
        contactHandle: String,
        taskTitle: String,
        lastMessage: String,
        notes: String,
        tone: ReplyTone,
    ) {
        viewModelScope.launch {
            _aiReplyState.value = AiUiState.Loading
            try {
                val result = aiAssistant.generateConversationReplies(
                    platform = platform,
                    contactHandle = contactHandle,
                    taskTitle = taskTitle,
                    lastMessage = lastMessage,
                    notes = notes,
                    tone = tone,
                )
                _aiReplyState.value = AiUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI reply drafting timed out", e)
                _aiReplyState.value = AiUiState.Error(
                    "Reply drafting timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI reply drafting failed", e)
                _aiReplyState.value = AiUiState.Error(
                    e.localizedMessage ?: "Failed to draft replies."
                )
            }
        }
    }

    fun generateTaskCompletionPlan(
        platform: String,
        platformUrl: String,
        taskTitle: String,
        notes: String,
        lastMessage: String,
    ) {
        viewModelScope.launch {
            _aiPlanState.value = AiUiState.Loading
            try {
                val result = aiAssistant.generateTaskCompletionPlan(
                    platform = platform,
                    platformUrl = platformUrl,
                    taskTitle = taskTitle,
                    notes = notes,
                    lastMessage = lastMessage,
                )
                _aiPlanState.value = AiUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI task plan timed out", e)
                _aiPlanState.value = AiUiState.Error(
                    "Action plan generation timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI task plan failed", e)
                _aiPlanState.value = AiUiState.Error(
                    e.localizedMessage ?: "Failed to build completion plan."
                )
            }
        }
    }

    fun saveAiDraftToTask(taskId: String, callsign: String, draft: String) {
        viewModelScope.launch {
            val result = repository.saveAiDraft(currentUserId, taskId, draft)
            result.fold(
                onSuccess = {
                    _events.emit(TaskSnackbarEvent.Message("Draft saved to $callsign"))
                },
                onFailure = { error ->
                    _events.emit(
                        TaskSnackbarEvent.Message(
                            error.message ?: "Could not save draft.",
                            isError = true,
                        )
                    )
                },
            )
        }
    }

    fun createTask(input: PilotTaskInput, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createTask(currentUserId, input)
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _events.emit(TaskSnackbarEvent.Message("${input.callsign.trim().uppercase()} assigned"))
                    onComplete(true)
                },
                onFailure = { error ->
                    _events.emit(
                        TaskSnackbarEvent.Message(
                            error.message ?: "Could not assign task.",
                            isError = true,
                        )
                    )
                    onComplete(false)
                },
            )
        }
    }

    fun updateTask(taskId: String, input: PilotTaskInput, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateTask(currentUserId, taskId, input)
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _events.emit(TaskSnackbarEvent.Message("${input.callsign.trim().uppercase()} updated"))
                    onComplete(true)
                },
                onFailure = { error ->
                    _events.emit(
                        TaskSnackbarEvent.Message(
                            error.message ?: "Could not update task.",
                            isError = true,
                        )
                    )
                    onComplete(false)
                },
            )
        }
    }

    fun cycleTaskStatus(task: PilotTask) {
        val next = task.parsedStatus.next()
        setTaskStatus(task, next, allowUndo = true)
    }

    fun setTaskStatus(task: PilotTask, newStatus: TaskStatus, allowUndo: Boolean = false) {
        val previous = task.parsedStatus
        if (previous == newStatus) return
        viewModelScope.launch {
            val result = repository.updateTaskStatus(currentUserId, task.id, newStatus)
            result.fold(
                onSuccess = {
                    if (allowUndo) {
                        _events.emit(
                            TaskSnackbarEvent.StatusUpdated(
                                taskId = task.id,
                                callsign = task.callsign,
                                previousStatus = previous,
                                newStatus = newStatus,
                            )
                        )
                    } else {
                        _events.emit(
                            TaskSnackbarEvent.Message("${task.callsign} → ${newStatus.label}")
                        )
                    }
                },
                onFailure = { error ->
                    _events.emit(
                        TaskSnackbarEvent.Message(
                            error.message ?: "Could not update status.",
                            isError = true,
                        )
                    )
                },
            )
        }
    }

    fun undoStatusChange(taskId: String, previousStatus: TaskStatus) {
        viewModelScope.launch {
            val result = repository.updateTaskStatus(currentUserId, taskId, previousStatus)
            result.onFailure { error ->
                _events.emit(
                    TaskSnackbarEvent.Message(
                        error.message ?: "Could not undo status change.",
                        isError = true,
                    )
                )
            }
        }
    }

    fun deleteTask(task: PilotTask, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteTask(currentUserId, task.id)
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _events.emit(TaskSnackbarEvent.Message("${task.callsign} removed"))
                    onComplete(true)
                },
                onFailure = { error ->
                    _events.emit(
                        TaskSnackbarEvent.Message(
                            error.message ?: "Could not delete task.",
                            isError = true,
                        )
                    )
                    onComplete(false)
                },
            )
        }
    }

    private fun applyFiltersAndSort(
        items: List<PilotTask>,
        filter: FilterState,
    ): List<PilotTask> {
        val query = filter.searchQuery.trim().lowercase()
        val filtered = items.filter { task ->
            val matchesStatus = filter.statusFilter == null || task.parsedStatus == filter.statusFilter
            val matchesPriority = filter.priorityFilter == null || task.parsedPriority == filter.priorityFilter
            val matchesQuery = query.isEmpty() ||
                task.title.lowercase().contains(query) ||
                task.callsign.lowercase().contains(query) ||
                task.aircraft.lowercase().contains(query) ||
                task.platform.lowercase().contains(query) ||
                task.contactHandle.lowercase().contains(query) ||
                task.description.lowercase().contains(query) ||
                task.parsedCategory.label.lowercase().contains(query)
            matchesStatus && matchesPriority && matchesQuery
        }

        return when (filter.sortOption) {
            TaskSortOption.PRIORITY_DESC -> filtered.sortedWith(
                compareBy<PilotTask> { it.parsedStatus == TaskStatus.COMPLETED }
                    .thenByDescending { it.parsedPriority.sortWeight }
                    .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            )

            TaskSortOption.STATUS_ACTIVE -> filtered.sortedWith(
                compareBy<PilotTask> {
                    when (it.parsedStatus) {
                        TaskStatus.IN_PROGRESS -> 0
                        TaskStatus.PENDING -> 1
                        TaskStatus.COMPLETED -> 2
                    }
                }.thenByDescending { it.parsedPriority.sortWeight }
            )

            TaskSortOption.NEWEST_FIRST -> filtered.sortedByDescending {
                it.createdAt ?: Timestamp(0, 0)
            }

            TaskSortOption.CALLSIGN_ASC -> filtered.sortedBy { it.callsign.uppercase() }
        }
    }

    private companion object {
        const val TAG = "TaskVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
