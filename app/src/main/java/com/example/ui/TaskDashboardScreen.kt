package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.PilotTask
import com.example.data.TaskSortOption
import com.example.ui.components.AccountDialog
import com.example.ui.components.AiAssistMode
import com.example.ui.components.AiAssistSheet
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.EmptyDeckState
import com.example.ui.components.ErrorDeckState
import com.example.ui.components.IconicSectionLabel
import com.example.ui.components.PilotTaskCard
import com.example.ui.components.PriorityFilterRow
import com.example.ui.components.StatusFilterBar
import com.example.ui.components.StatusTelemetryStrip
import com.example.ui.components.TaskDetailSheet
import com.example.ui.components.TaskEditorSheet
import com.example.ui.theme.GhostLineTheme

@Composable
fun TaskDashboardScreen(
    viewModel: TaskViewModel,
    pilotDisplayName: String,
    pilotEmail: String,
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val aiReplyState by viewModel.aiReplyState.collectAsStateWithLifecycle()
    val aiPlanState by viewModel.aiPlanState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<PilotTask?>(null) }
    var inspectingTaskId by remember { mutableStateOf<String?>(null) }
    var showAiSheet by remember { mutableStateOf(false) }
    var aiTargetTask by remember { mutableStateOf<PilotTask?>(null) }
    var aiInitialMode by remember { mutableStateOf(AiAssistMode.CONVERSATION) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    // Keep detail sheet synced with live Firestore updates
    val inspectingTask = remember(dashboard.tasksState, inspectingTaskId) {
        val state = dashboard.tasksState
        if (state is UiState.Success && inspectingTaskId != null) {
            state.data.firstOrNull { it.id == inspectingTaskId }
        } else {
            null
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is TaskSnackbarEvent.StatusUpdated -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "${event.callsign} → ${event.newStatus.label}",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoStatusChange(event.taskId, event.previousStatus)
                    }
                }

                is TaskSnackbarEvent.Message -> {
                    snackbarHostState.showSnackbar(
                        message = event.text,
                        duration = SnackbarDuration.Short,
                    )
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingTask = null
                    showEditorSheet = true
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_add_task),
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.action_new_task),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("fab_new_task"),
            )
        },
    ) { _ ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 680.dp
            val maxContentWidth = if (isWide) 980.dp else 600.dp

            // Subtle atmospheric header banner behind top bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp),
            ) {
                AsyncDrawableImage(
                    resId = R.drawable.img_cockpit_banner,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    placeholderColor = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    GhostLineTheme.opsColors.bannerScrimTop,
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                                    MaterialTheme.colorScheme.background,
                                ),
                            ),
                        ),
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = maxContentWidth)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 112.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Top Header
                item(key = "header") {
                    DashboardHeader(
                        pilotDisplayName = pilotDisplayName,
                        isDarkTheme = isDarkTheme,
                        currentSort = dashboard.filters.sortOption,
                        showSortMenu = showSortMenu,
                        onOpenSortMenu = { showSortMenu = true },
                        onDismissSortMenu = { showSortMenu = false },
                        onSelectSort = { option ->
                            viewModel.setSortOption(option)
                            showSortMenu = false
                        },
                        onToggleTheme = { onToggleTheme(!isDarkTheme) },
                        onOpenCopilot = {
                            viewModel.clearAiResults()
                            aiTargetTask = null
                            aiInitialMode = AiAssistMode.CONVERSATION
                            showAiSheet = true
                        },
                        onOpenAccount = { showAccountDialog = true },
                        modifier = Modifier.statusBarsPadding(),
                    )
                }

                // Live Flight-Deck KPI Telemetry Card
                item(key = "telemetry") {
                    StatusTelemetryStrip(
                        metrics = dashboard.metrics,
                        selectedStatus = dashboard.filters.statusFilter,
                        onSelectStatus = viewModel::setStatusFilter,
                    )
                }

                // Search bar
                item(key = "search") {
                    OutlinedTextField(
                        value = dashboard.filters.searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_tasks_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingIcon = {
                            AnimatedVisibility(
                                visible = dashboard.filters.searchQuery.isNotEmpty(),
                                enter = fadeIn(),
                                exit = fadeOut(),
                            ) {
                                IconButton(
                                    onClick = { viewModel.setSearchQuery("") },
                                    modifier = Modifier.testTag("clear_search_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = GhostLineTheme.opsColors.cardBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_tasks_input"),
                    )
                }

                // Status Filter Tabs
                item(key = "status_filters") {
                    StatusFilterBar(
                        selectedStatus = dashboard.filters.statusFilter,
                        metrics = dashboard.metrics,
                        onSelectStatus = viewModel::setStatusFilter,
                    )
                }

                // Priority Filter Chips
                item(key = "priority_filters") {
                    PriorityFilterRow(
                        selectedPriority = dashboard.filters.priorityFilter,
                        onTogglePriority = viewModel::setPriorityFilter,
                    )
                }

                // Content Body based on UI state
                when (val state = dashboard.tasksState) {
                    is UiState.Loading -> {
                        item(key = "loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 64.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.primary,
                                        strokeWidth = 3.dp,
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    IconicSectionLabel(
                                        icon = Icons.Rounded.Sync,
                                        text = "Syncing flight deck…",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    is UiState.Error -> {
                        item(key = "error") {
                            ErrorDeckState(
                                message = state.message,
                                onRetry = viewModel::triggerRefresh,
                            )
                        }
                    }

                    is UiState.Success -> {
                        val visibleTasks = dashboard.filteredTasks
                        if (visibleTasks.isEmpty()) {
                            item(key = "empty") {
                                EmptyDeckState(
                                    hasActiveFilters = dashboard.filters.hasActiveFilters,
                                    onPrimaryAction = {
                                        if (dashboard.filters.hasActiveFilters) {
                                            viewModel.clearFilters()
                                        } else {
                                            editingTask = null
                                            showEditorSheet = true
                                        }
                                    },
                                )
                            }
                        } else {
                            // List section header
                            item(key = "section_count") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val filterName = dashboard.filters.statusFilter?.label ?: "All Tasks"
                                    IconicSectionLabel(
                                        icon = Icons.Rounded.Checklist,
                                        text = "$filterName (${visibleTasks.size})".uppercase(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (dashboard.filters.hasActiveFilters) {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(onClick = viewModel::clearFilters)
                                                .testTag("header_reset_filters"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.FilterAltOff,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = "RESET",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (isWide) {
                                val rows = visibleTasks.chunked(2)
                                items(
                                    items = rows,
                                    key = { row -> row.joinToString("-") { it.id } },
                                ) { rowItems ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        rowItems.forEach { task ->
                                            PilotTaskCard(
                                                task = task,
                                                onCardClick = { inspectingTaskId = task.id },
                                                onAdvanceStatus = { viewModel.cycleTaskStatus(task) },
                                                onAssistClick = {
                                                    viewModel.clearAiResults()
                                                    aiTargetTask = task
                                                    aiInitialMode = if (task.parsedCategory == com.example.data.TaskCategory.ONLINE_TASK) {
                                                        AiAssistMode.FINISH_TASK
                                                    } else {
                                                        AiAssistMode.CONVERSATION
                                                    }
                                                    showAiSheet = true
                                                },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        if (rowItems.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                items(
                                    items = visibleTasks,
                                    key = { it.id },
                                ) { task ->
                                    PilotTaskCard(
                                        task = task,
                                        onCardClick = { inspectingTaskId = task.id },
                                        onAdvanceStatus = { viewModel.cycleTaskStatus(task) },
                                        onAssistClick = {
                                            viewModel.clearAiResults()
                                            aiTargetTask = task
                                            aiInitialMode = if (task.parsedCategory == com.example.data.TaskCategory.ONLINE_TASK) {
                                                AiAssistMode.FINISH_TASK
                                            } else {
                                                AiAssistMode.CONVERSATION
                                            }
                                            showAiSheet = true
                                        },
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        TaskEditorSheet(
            editingTask = editingTask,
            isSaving = isMutating,
            onDismiss = {
                showEditorSheet = false
                editingTask = null
            },
            onSubmit = { input ->
                val target = editingTask
                if (target == null) {
                    viewModel.createTask(input) { ok ->
                        if (ok) {
                            showEditorSheet = false
                        }
                    }
                } else {
                    viewModel.updateTask(target.id, input) { ok ->
                        if (ok) {
                            showEditorSheet = false
                            editingTask = null
                        }
                    }
                }
            },
        )
    }

    if (inspectingTask != null) {
        TaskDetailSheet(
            task = inspectingTask,
            onDismiss = { inspectingTaskId = null },
            onStatusSelected = { newStatus ->
                viewModel.setTaskStatus(inspectingTask, newStatus)
            },
            onOpenCopilot = { mode ->
                val target = inspectingTask
                inspectingTaskId = null
                viewModel.clearAiResults()
                aiTargetTask = target
                aiInitialMode = mode
                showAiSheet = true
            },
            onEditClick = {
                val target = inspectingTask
                inspectingTaskId = null
                editingTask = target
                showEditorSheet = true
            },
            onDeleteConfirm = {
                val target = inspectingTask
                viewModel.deleteTask(target) { ok ->
                    if (ok) inspectingTaskId = null
                }
            },
        )
    }

    if (showAiSheet) {
        AiAssistSheet(
            task = aiTargetTask,
            replyState = aiReplyState,
            planState = aiPlanState,
            initialMode = aiInitialMode,
            onDismiss = {
                showAiSheet = false
                aiTargetTask = null
            },
            onGenerateReplies = viewModel::generateConversationReplies,
            onGeneratePlan = viewModel::generateTaskCompletionPlan,
            onSaveDraft = viewModel::saveAiDraftToTask,
            onUpdateTaskStatus = { task, newStatus ->
                viewModel.setTaskStatus(task, newStatus)
            },
        )
    }

    if (showAccountDialog) {
        AccountDialog(
            displayName = pilotDisplayName,
            email = pilotEmail,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            onSignOut = {
                showAccountDialog = false
                onSignOut()
            },
            onDismiss = { showAccountDialog = false },
        )
    }
}

@Composable
private fun DashboardHeader(
    pilotDisplayName: String,
    isDarkTheme: Boolean,
    currentSort: TaskSortOption,
    showSortMenu: Boolean,
    onOpenSortMenu: () -> Unit,
    onDismissSortMenu: () -> Unit,
    onSelectSort: (TaskSortOption) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenCopilot: () -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val firstLetter = pilotDisplayName.firstOrNull()?.uppercase() ?: "P"
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(GhostLineTheme.opsColors.completed, CircleShape),
                )
                Text(
                    text = stringResource(R.string.brand_org),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = stringResource(R.string.dashboard_title),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenCopilot,
                modifier = Modifier.testTag("header_copilot_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = stringResource(R.string.cd_ops_copilot),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }

            Box {
                IconButton(
                    onClick = onOpenSortMenu,
                    modifier = Modifier.testTag("sort_menu_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sort,
                        contentDescription = stringResource(R.string.cd_sort_tasks),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = onDismissSortMenu,
                ) {
                    TaskSortOption.entries.forEach { option ->
                        val sortIcon = when (option) {
                            TaskSortOption.PRIORITY_DESC -> Icons.Rounded.Flag
                            TaskSortOption.STATUS_ACTIVE -> Icons.Rounded.TrackChanges
                            TaskSortOption.NEWEST_FIRST -> Icons.Rounded.Schedule
                            TaskSortOption.CALLSIGN_ASC -> Icons.Rounded.SortByAlpha
                        }
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = sortIcon,
                                    contentDescription = null,
                                    tint = if (option == currentSort) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            text = {
                                Text(
                                    text = option.label,
                                    fontWeight = if (option == currentSort) FontWeight.Bold else FontWeight.Normal,
                                    color = if (option == currentSort) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            },
                            onClick = { onSelectSort(option) },
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("theme_toggle_button"),
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = stringResource(R.string.cd_toggle_theme),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onOpenAccount)
                    .testTag("account_avatar_button"),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = firstLetter,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
    }
}
