package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.ConversationReplyPlan
import com.example.ai.ReplyTone
import com.example.ai.TaskCompletionPlan
import com.example.data.PilotTask
import com.example.data.SupportedPlatforms
import com.example.data.TaskCategory
import com.example.data.TaskStatus
import com.example.ui.AiUiState
import com.example.ui.theme.GhostLineTheme

enum class AiAssistMode {
    CONVERSATION,
    FINISH_TASK,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistSheet(
    task: PilotTask?,
    replyState: AiUiState<ConversationReplyPlan>,
    planState: AiUiState<TaskCompletionPlan>,
    initialMode: AiAssistMode = if (task?.parsedCategory == TaskCategory.SOCIAL_COMMS) {
        AiAssistMode.CONVERSATION
    } else if (task?.parsedCategory == TaskCategory.ONLINE_TASK) {
        AiAssistMode.FINISH_TASK
    } else {
        AiAssistMode.CONVERSATION
    },
    onDismiss: () -> Unit,
    onGenerateReplies: (
        platform: String,
        contactHandle: String,
        taskTitle: String,
        lastMessage: String,
        notes: String,
        tone: ReplyTone,
    ) -> Unit,
    onGeneratePlan: (
        platform: String,
        platformUrl: String,
        taskTitle: String,
        notes: String,
        lastMessage: String,
    ) -> Unit,
    onSaveDraft: (taskId: String, callsign: String, draft: String) -> Unit,
    onUpdateTaskStatus: (PilotTask, TaskStatus) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var mode by remember(task?.id, initialMode) { mutableStateOf(initialMode) }
    var platform by remember(task?.id) { mutableStateOf(task?.platform.orEmpty().ifBlank { "Instagram" }) }
    var platformUrl by remember(task?.id) { mutableStateOf(task?.platformUrl.orEmpty()) }
    var contactHandle by remember(task?.id) { mutableStateOf(task?.contactHandle.orEmpty()) }
    var taskTitle by remember(task?.id) { mutableStateOf(task?.title.orEmpty()) }
    var lastMessage by remember(task?.id) { mutableStateOf(task?.lastMessage.orEmpty()) }
    var notes by remember(task?.id) { mutableStateOf(task?.description.orEmpty()) }
    var tone by remember { mutableStateOf(ReplyTone.ENGAGING) }
    val checkedSteps = remember(planState) { mutableStateListOf<Int>() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Ops Copilot",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (task != null) {
                                "${task.callsign} · Ready for ${platform.ifBlank { "online" }}"
                            } else {
                                "Draft replies & finish stalled online tasks"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("ai_sheet_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Mode switcher: Keep Chat Going | Finish Task
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ModeTabChip(
                    label = "Keep Chat Going",
                    icon = Icons.Rounded.Forum,
                    selected = mode == AiAssistMode.CONVERSATION,
                    onClick = { mode = AiAssistMode.CONVERSATION },
                    testTag = "ai_tab_conversation",
                    modifier = Modifier.weight(1f),
                )
                ModeTabChip(
                    label = "Finish Task",
                    icon = Icons.Rounded.TaskAlt,
                    selected = mode == AiAssistMode.FINISH_TASK,
                    onClick = { mode = AiAssistMode.FINISH_TASK },
                    testTag = "ai_tab_finish_task",
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Platform quick selector
            Text(
                text = "PLATFORM",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SupportedPlatforms.forEach { item ->
                    val selected = platform.equals(item, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(role = Role.RadioButton) { platform = item },
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    GhostLineTheme.opsColors.cardBorder
                                },
                            ),
                        ) {
                            Text(
                                text = item,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (mode == AiAssistMode.CONVERSATION) {
                OutlinedTextField(
                    value = contactHandle,
                    onValueChange = { contactHandle = it },
                    label = { Text("Contact / Handle") },
                    placeholder = { Text("@name, client, or group") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_contact_input"),
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = lastMessage,
                    onValueChange = { lastMessage = it },
                    label = { Text("Last Message / Thread Context") },
                    placeholder = { Text("Paste their last message or describe where the chat paused…") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_last_message_input"),
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Goal (Optional)") },
                    placeholder = { Text("e.g. Confirm schedule, stay warm, book a call") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "TONE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ReplyTone.entries.forEach { item ->
                        val selected = tone == item
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(role = Role.RadioButton) { tone = item },
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) {
                                    GhostLineTheme.opsColors.inProgressContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) GhostLineTheme.opsColors.inProgress else GhostLineTheme.opsColors.cardBorder,
                                ),
                            ) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) {
                                        GhostLineTheme.opsColors.inProgress
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        onGenerateReplies(
                            platform,
                            contactHandle,
                            taskTitle,
                            lastMessage,
                            notes,
                            tone,
                        )
                    },
                    enabled = replyState !is AiUiState.Loading,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("ai_generate_replies_button"),
                ) {
                    if (replyState is AiUiState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Drafting replies…")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Draft Replies")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                when (replyState) {
                    is AiUiState.Idle -> {
                        Text(
                            text = "Human-in-the-loop: pick a reply, then copy, share directly to $platform, or open the thread link to post it yourself.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    is AiUiState.Loading -> Unit

                    is AiUiState.Error -> {
                        AiErrorBanner(replyState.message)
                    }

                    is AiUiState.Success -> {
                        val plan = replyState.data
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = plan.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            plan.replies.forEach { option ->
                                ReplyOptionCard(
                                    label = option.label,
                                    message = option.message,
                                    whyItWorks = option.whyItWorks,
                                    canSaveToTask = task != null,
                                    onCopy = { copyTextToClipboard(context, "Reply", option.message) },
                                    onShare = { shareTextToPlatform(context, option.message, "Send to $platform") },
                                    onSave = {
                                        if (task != null) {
                                            onSaveDraft(task.id, task.callsign, option.message)
                                        }
                                    },
                                )
                            }
                        }
                        if (plan.followUpQuestion.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = GhostLineTheme.opsColors.pendingContainer.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, GhostLineTheme.opsColors.pending.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "FOLLOW-UP QUESTION IF QUIET",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GhostLineTheme.opsColors.pending,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = plan.followUpQuestion,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(
                                            onClick = {
                                                copyTextToClipboard(context, "Follow-up", plan.followUpQuestion)
                                            },
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Copy")
                                        }
                                        TextButton(
                                            onClick = {
                                                shareTextToPlatform(context, plan.followUpQuestion, "Send via $platform")
                                            },
                                        ) {
                                            Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Share")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // FINISH TASK MODE
                OutlinedTextField(
                    value = taskTitle,
                    onValueChange = { taskTitle = it },
                    label = { Text("Unfinished Task") },
                    placeholder = { Text("What needs to be completed online?") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_task_title_input"),
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = lastMessage,
                    onValueChange = { lastMessage = it },
                    label = { Text("Where Is It Stuck / Latest Update") },
                    placeholder = { Text("Error message, missing info, or awaiting response…") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_blocker_input"),
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Extra Notes / Goal (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        checkedSteps.clear()
                        onGeneratePlan(
                            platform,
                            platformUrl,
                            taskTitle,
                            notes,
                            lastMessage,
                        )
                    },
                    enabled = planState !is AiUiState.Loading,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("ai_generate_plan_button"),
                ) {
                    if (planState is AiUiState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Building completion plan…")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Build Finish Plan")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                when (planState) {
                    is AiUiState.Idle -> {
                        Text(
                            text = "Get an ordered checklist and a ready-to-paste unblock note so you can finish this task on $platform right away.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    is AiUiState.Loading -> Unit

                    is AiUiState.Error -> {
                        AiErrorBanner(planState.message)
                    }

                    is AiUiState.Success -> {
                        val plan = planState.data
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = GhostLineTheme.opsColors.inProgressContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, GhostLineTheme.opsColors.inProgress.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "BEST NEXT MOVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GhostLineTheme.opsColors.inProgress,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = plan.nextAction.ifBlank { plan.diagnosis },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (plan.nextAction.isNotBlank() && plan.diagnosis.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = plan.diagnosis,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "ACTION CHECKLIST (${checkedSteps.size}/${plan.steps.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            plan.steps.forEachIndexed { idx, step ->
                                val isChecked = checkedSteps.contains(idx)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
                                    onClick = {
                                        if (isChecked) checkedSteps.remove(idx) else checkedSteps.add(idx)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Icon(
                                            imageVector = if (isChecked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                            contentDescription = null,
                                            tint = if (isChecked) GhostLineTheme.opsColors.completed else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "${idx + 1}. $step",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                            textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                        )
                                    }
                                }
                            }
                        }

                        if (plan.readyDraft.isNotBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            ReplyOptionCard(
                                label = "Ready-to-Paste Draft",
                                message = plan.readyDraft,
                                whyItWorks = "Use this on $platform to unblock or close out the task.",
                                canSaveToTask = task != null,
                                onCopy = { copyTextToClipboard(context, "Task draft", plan.readyDraft) },
                                onShare = { shareTextToPlatform(context, plan.readyDraft, "Send via $platform") },
                                onSave = {
                                    if (task != null) {
                                        onSaveDraft(task.id, task.callsign, plan.readyDraft)
                                    }
                                },
                            )
                        }

                        if (task != null) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onUpdateTaskStatus(task, TaskStatus.IN_PROGRESS) },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Mark Active")
                                }
                                Button(
                                    onClick = {
                                        onUpdateTaskStatus(task, TaskStatus.COMPLETED)
                                        onDismiss()
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GhostLineTheme.opsColors.completed,
                                        contentColor = MaterialTheme.colorScheme.background,
                                    ),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Complete")
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = platformUrl.isNotBlank()) {
                OutlinedButton(
                    onClick = { openSafePlatformUrl(context, platformUrl) },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                        .height(48.dp)
                        .testTag("ai_open_platform_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open $platform Link")
                }
            }
        }
    }
}

@Composable
private fun ModeTabChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else GhostLineTheme.opsColors.cardBorder,
        ),
        onClick = onClick,
        modifier = modifier
            .height(48.dp)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ReplyOptionCard(
    label: String,
    message: String,
    whyItWorks: String,
    canSaveToTask: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (whyItWorks.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = whyItWorks,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onCopy) {
                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy")
                }
                TextButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share")
                }
                if (canSaveToTask) {
                    TextButton(onClick = onSave) {
                        Icon(Icons.Rounded.BookmarkAdd, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun AiErrorBanner(message: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}
