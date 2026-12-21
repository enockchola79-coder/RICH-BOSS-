package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.CommunityModernizationReport
import com.example.data.ImprovementArea
import com.example.data.ImprovementComment
import com.example.data.ModernAppPreferences
import com.example.data.ModernizationStatus
import com.example.data.PilotTaskInput
import com.example.data.TaskCategory
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.ui.components.CommentStatusDialog
import com.example.ui.components.CompactSelectChip
import com.example.ui.components.ErrorDeckState
import com.example.ui.components.IconicBadgePill
import com.example.ui.components.IconicSectionLabel
import com.example.ui.components.ImprovementCommentCard
import com.example.ui.components.ImprovementCommentSheet
import com.example.ui.components.ModernizationActionCard
import com.example.ui.components.UniversalNeedCard
import com.example.ui.components.icon
import com.example.ui.theme.GhostLineTheme
import kotlinx.coroutines.launch

@Composable
fun FeedbackScreen(
    feedbackViewModel: FeedbackViewModel,
    taskViewModel: TaskViewModel,
    preferences: ModernAppPreferences,
    onUpdatePreferences: (ModernAppPreferences) -> Unit,
    initialSubTab: Int = 0,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val commentsState by feedbackViewModel.commentsState.collectAsStateWithLifecycle()
    val actionsState by feedbackViewModel.actionsState.collectAsStateWithLifecycle()
    val analysisState by feedbackViewModel.analysisState.collectAsStateWithLifecycle()
    val isMutating by feedbackViewModel.isMutating.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var selectedTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) } // 0=Comments, 1=Modernize, 2=Roadmap
    var areaFilter by remember { mutableStateOf<ImprovementArea?>(null) }
    var showCommentSheet by remember { mutableStateOf(false) }
    var editingComment by remember { mutableStateOf<ImprovementComment?>(null) }

    val comments = (commentsState as? UiState.Success)?.data.orEmpty()
    val actions = (actionsState as? UiState.Success)?.data.orEmpty()
    val ops = GhostLineTheme.opsColors

    LaunchedEffect(Unit) {
        feedbackViewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (selectedTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { showCommentSheet = true },
                    icon = { Icon(Icons.Rounded.AddComment, contentDescription = null) },
                    text = { Text("Comment", fontWeight = FontWeight.Bold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("fab_post_feedback"),
                )
            }
        },
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                item(key = "fb_header") {
                    Row(
                        modifier = Modifier
                            .statusBarsPadding()
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("feedback_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Home")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            IconicSectionLabel(
                                icon = Icons.Rounded.Forum,
                                text = "MEMBER VOICE",
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Feedback & Modernize",
                                style = MaterialTheme.typography.headlineMedium,
                            )
                        }
                    }
                }

                // Iconic Sub-Tabs
                item(key = "fb_tabs") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CompactSelectChip(
                            label = "Comments (${comments.size})",
                            selected = selectedTab == 0,
                            icon = Icons.Rounded.Forum,
                            onClick = { selectedTab = 0 },
                            modifier = Modifier.testTag("feedback_tab_comments"),
                        )
                        CompactSelectChip(
                            label = "Modernize AI",
                            selected = selectedTab == 1,
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = { selectedTab = 1 },
                            modifier = Modifier.testTag("feedback_tab_modernize"),
                        )
                        CompactSelectChip(
                            label = "Roadmap (${actions.size})",
                            selected = selectedTab == 2,
                            icon = Icons.Rounded.RocketLaunch,
                            onClick = { selectedTab = 2 },
                            modifier = Modifier.testTag("feedback_tab_roadmap"),
                        )
                    }
                }

                when (selectedTab) {
                    0 -> {
                        item(key = "area_filters") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CompactSelectChip(
                                    label = "All Areas",
                                    selected = areaFilter == null,
                                    onClick = { areaFilter = null },
                                )
                                ImprovementArea.entries.forEach { area ->
                                    CompactSelectChip(
                                        label = area.label,
                                        selected = areaFilter == area,
                                        icon = area.icon(),
                                        onClick = { areaFilter = if (areaFilter == area) null else area },
                                    )
                                }
                            }
                        }

                        when (val state = commentsState) {
                            UiState.Loading -> item(key = "c_loading") {
                                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                            is UiState.Error -> item(key = "c_error") {
                                ErrorDeckState(message = state.message, onRetry = feedbackViewModel::retry)
                            }
                            is UiState.Success -> {
                                val filtered = if (areaFilter == null) state.data else state.data.filter { it.parsedArea == areaFilter }
                                if (filtered.isEmpty()) {
                                    item(key = "c_empty") {
                                        Surface(
                                            shape = MaterialTheme.shapes.large,
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, ops.cardBorder),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(24.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Forum,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(36.dp),
                                                )
                                                Text("No improvement comments yet", style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = "Tap Comment below to suggest an improvement for everyone. Members can vote so AI spots what matters most.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    items(filtered, key = { it.id }) { comment ->
                                        ImprovementCommentCard(
                                            comment = comment,
                                            currentUserId = feedbackViewModel.currentUserId,
                                            onToggleVote = { feedbackViewModel.toggleCommentVote(comment.id) },
                                            onEditStatus = { editingComment = comment },
                                            onDelete = { feedbackViewModel.deleteComment(comment.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // AI Universal Needs Scanner Card
                        item(key = "ai_scanner_card") {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    IconicBadgePill(
                                        icon = Icons.Rounded.AutoAwesome,
                                        text = "UNIVERSAL NEEDS ANALYZER",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "Find What Everyone Needs",
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                    Text(
                                        text = "Analyzes all ${comments.size} member comments and consensus votes to spot shared priorities and recommend modern-society upgrades.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Button(
                                        onClick = { feedbackViewModel.analyzeUniversalNeeds(comments) },
                                        enabled = analysisState !is AiUiState.Loading,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("analyze_needs_button"),
                                    ) {
                                        if (analysisState is AiUiState.Loading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Analyzing consensus...")
                                        } else {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Identify Shared Priorities", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        when (val ai = analysisState) {
                            is AiUiState.Error -> item(key = "ai_err") {
                                Text(
                                    text = ai.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            }
                            is AiUiState.Success -> {
                                val report: CommunityModernizationReport = ai.data
                                item(key = "ai_summary") {
                                    Surface(
                                        shape = MaterialTheme.shapes.large,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, ops.cardBorder),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            IconicBadgePill(
                                                icon = Icons.Rounded.Lightbulb,
                                                text = "TOP VALUE: ${report.topSocietyPillar.uppercase()}",
                                                containerColor = ops.completedContainer,
                                                contentColor = ops.completed,
                                            )
                                            Text(report.executiveSummary, style = MaterialTheme.typography.bodyMedium)
                                            if (report.quickWins.isNotEmpty()) {
                                                Spacer(Modifier.height(4.dp))
                                                IconicSectionLabel(icon = Icons.Rounded.RocketLaunch, text = "QUICK WINS")
                                                report.quickWins.forEach { win ->
                                                    Text("• $win", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                                items(report.universalNeeds, key = { "${it.priorityRank}_${it.title}" }) { insight ->
                                    UniversalNeedCard(
                                        insight = insight,
                                        isPublishing = isMutating,
                                        onApplySetting = { setting ->
                                            val updated = when (setting) {
                                                "readable_text" -> preferences.copy(readableTextScale = true)
                                                "calm_spacing" -> preferences.copy(calmSpacingMode = true)
                                                "focus_no_ads" -> preferences.copy(hideSponsoredSpotlights = true)
                                                "light_mode" -> preferences.copy(isDarkTheme = false)
                                                "dark_mode" -> preferences.copy(isDarkTheme = true)
                                                else -> preferences
                                            }
                                            onUpdatePreferences(updated)
                                            scope.launch { snackbarHostState.showSnackbar("Applied live improvement across app") }
                                        },
                                        onPublishToRoadmap = {
                                            feedbackViewModel.adoptNeedAsAction(insight, comments.size)
                                        },
                                        onCreateTask = {
                                            taskViewModel.createTask(
                                                input = PilotTaskInput(
                                                    callsign = "MOD-${insight.priorityRank}0${(comments.size % 9) + 1}",
                                                    title = insight.title.take(100),
                                                    description = "${insight.rationale}\n\nSteps:\n- ${insight.actionSteps.joinToString("\n- ")}".take(600),
                                                    status = TaskStatus.PENDING,
                                                    priority = when (insight.urgency.lowercase()) {
                                                        "critical" -> TaskPriority.CRITICAL
                                                        "high" -> TaskPriority.HIGH
                                                        else -> TaskPriority.MEDIUM
                                                    },
                                                    category = TaskCategory.ONLINE_TASK,
                                                    aircraft = "",
                                                    dueLabel = "Modernize",
                                                ),
                                            )
                                            scope.launch { snackbarHostState.showSnackbar("Added '${insight.title}' to Task Deck") }
                                        },
                                    )
                                }
                            }
                            else -> Unit
                        }

                        // Instant Modern Society Experience Controls
                        item(key = "modern_prefs_card") {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ops.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    IconicSectionLabel(
                                        icon = Icons.Rounded.Tune,
                                        text = "LIVE MODERN-SOCIETY IMPROVEMENTS",
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    ModernPrefRow(
                                        icon = Icons.Rounded.AccessibilityNew,
                                        title = "Readable Text Boost",
                                        subtitle = "Increases font size 12% across every screen for accessibility",
                                        checked = preferences.readableTextScale,
                                        onCheckedChange = { onUpdatePreferences(preferences.copy(readableTextScale = it)) },
                                    )
                                    ModernPrefRow(
                                        icon = Icons.Rounded.SpaceDashboard,
                                        title = "Calm Spacious Mode",
                                        subtitle = "Adds extra breathing room inside feedback & roadmap cards",
                                        checked = preferences.calmSpacingMode,
                                        onCheckedChange = { onUpdatePreferences(preferences.copy(calmSpacingMode = it)) },
                                    )
                                    ModernPrefRow(
                                        icon = Icons.Rounded.DoNotDisturbOn,
                                        title = "Focus Mode (Hide Promos)",
                                        subtitle = "Hides sponsored spotlight banners on Home for distraction-free work",
                                        checked = preferences.hideSponsoredSpotlights,
                                        onCheckedChange = { onUpdatePreferences(preferences.copy(hideSponsoredSpotlights = it)) },
                                    )
                                    ModernPrefRow(
                                        icon = Icons.Rounded.DarkMode,
                                        title = "Dark Appearance",
                                        subtitle = "Toggle sleek low-glare dark mode vs crisp daylight light mode",
                                        checked = preferences.isDarkTheme,
                                        onCheckedChange = { onUpdatePreferences(preferences.copy(isDarkTheme = it)) },
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        when (val state = actionsState) {
                            UiState.Loading -> item(key = "a_loading") {
                                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                            is UiState.Error -> item(key = "a_error") {
                                ErrorDeckState(message = state.message, onRetry = feedbackViewModel::retry)
                            }
                            is UiState.Success -> {
                                if (state.data.isEmpty()) {
                                    item(key = "a_empty") {
                                        Surface(
                                            shape = MaterialTheme.shapes.large,
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, ops.cardBorder),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(24.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.RocketLaunch,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(36.dp),
                                                )
                                                Text("No roadmap upgrades yet", style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = "Run Modernize AI to turn member comments into shared upgrade plans everyone can back.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    items(state.data, key = { it.id }) { action ->
                                        ModernizationActionCard(
                                            action = action,
                                            currentUserId = feedbackViewModel.currentUserId,
                                            onToggleVote = { feedbackViewModel.toggleActionVote(action.id) },
                                            onAdvanceStatus = {
                                                val next = when (action.parsedStatus) {
                                                    ModernizationStatus.PROPOSED -> ModernizationStatus.ADOPTED
                                                    ModernizationStatus.ADOPTED -> ModernizationStatus.IMPLEMENTED
                                                    ModernizationStatus.IMPLEMENTED -> ModernizationStatus.IMPLEMENTED
                                                }
                                                feedbackViewModel.updateActionStatus(action.id, next)
                                            },
                                            onDelete = { feedbackViewModel.deleteAction(action.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCommentSheet) {
        ImprovementCommentSheet(
            isSaving = isMutating,
            onDismiss = { showCommentSheet = false },
            onSubmit = { title, body, area, tag ->
                feedbackViewModel.postComment(title, body, area, tag) { ok ->
                    if (ok) showCommentSheet = false
                }
            },
        )
    }

    editingComment?.let { comment ->
        CommentStatusDialog(
            comment = comment,
            onDismiss = { editingComment = null },
            onSave = { status, note ->
                feedbackViewModel.updateCommentStatus(comment.id, status, note)
                editingComment = null
            },
        )
    }
}

@Composable
private fun ModernPrefRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
