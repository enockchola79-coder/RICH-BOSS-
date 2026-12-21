package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ThumbUpOffAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.UniversalNeedInsight
import com.example.data.ImprovementArea
import com.example.data.ImprovementComment
import com.example.data.ImprovementStatus
import com.example.data.ModernTag
import com.example.data.ModernizationAction
import com.example.data.ModernizationStatus
import com.example.ui.theme.GhostLineTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ImprovementCommentCard(
    comment: ImprovementComment,
    currentUserId: String,
    onToggleVote: () -> Unit,
    onEditStatus: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ops = GhostLineTheme.opsColors
    val calm = GhostLineTheme.calmSpacing
    val voted = comment.isSupportedBy(currentUserId)
    val isAuthor = comment.authorId == currentUserId
    val area = comment.parsedArea
    val modernTag = comment.parsedModernTag
    val status = comment.parsedStatus

    val (statusFg, statusBg) = when (status) {
        ImprovementStatus.OPEN -> ops.pending to ops.pendingContainer
        ImprovementStatus.PRIORITIZED -> ops.high to ops.highContainer
        ImprovementStatus.IN_PROGRESS -> ops.inProgress to ops.inProgressContainer
        ImprovementStatus.IMPLEMENTED -> ops.completed to ops.completedContainer
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (voted) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else ops.cardBorder,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(if (calm) 18.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (calm) 12.dp else 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconicBadgePill(
                        icon = area.icon(),
                        text = area.label,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    )
                    IconicBadgePill(
                        icon = modernTag.icon(),
                        text = modernTag.label,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                    )
                    IconicBadgePill(
                        icon = status.icon(),
                        text = status.label,
                        containerColor = statusBg,
                        contentColor = statusFg,
                    )
                }
            }

            Text(
                text = comment.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = comment.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (comment.improvementNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ops.completedContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, ops.completed.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Update: ${comment.improvementNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ops.completed,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "By ${comment.authorName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isAuthor) {
                        IconButton(onClick = onEditStatus, modifier = Modifier.testTag("comment_edit_${comment.id}")) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Update status",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.testTag("comment_delete_${comment.id}")) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete comment",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (voted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        onClick = onToggleVote,
                        modifier = Modifier.testTag("comment_vote_${comment.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (voted) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbUpOffAlt,
                                contentDescription = if (voted) "Remove support" else "Support this improvement",
                                tint = if (voted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${comment.effectiveVotes}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (voted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UniversalNeedCard(
    insight: UniversalNeedInsight,
    isPublishing: Boolean,
    onApplySetting: (String) -> Unit,
    onPublishToRoadmap: () -> Unit,
    onCreateTask: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ops = GhostLineTheme.opsColors
    val calm = GhostLineTheme.calmSpacing
    val area = ImprovementArea.fromKey(insight.areaKey)
    val modernTag = ModernTag.fromKey(insight.modernTagKey)
    val (urgencyColor, urgencyBg) = when (insight.urgency.lowercase()) {
        "critical" -> ops.critical to ops.criticalContainer
        "high" -> ops.high to ops.highContainer
        else -> ops.medium to ops.mediumContainer
    }
    val settingLabel = when (insight.recommendedSetting) {
        "readable_text" -> "Enable Readable Text"
        "calm_spacing" -> "Enable Calm Spacing"
        "focus_no_ads" -> "Enable Focus Mode"
        "light_mode" -> "Switch to Light Mode"
        "dark_mode" -> "Switch to Dark Mode"
        else -> null
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, urgencyColor.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(if (calm) 18.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (calm) 12.dp else 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconicBadgePill(
                    icon = Icons.Rounded.People,
                    text = "#${insight.priorityRank} · ${insight.affectedVotes} votes",
                    containerColor = urgencyBg,
                    contentColor = urgencyColor,
                )
                IconicBadgePill(
                    icon = area.icon(),
                    text = area.label,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
                IconicBadgePill(
                    icon = modernTag.icon(),
                    text = modernTag.label,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                )
            }

            Text(
                text = insight.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = insight.rationale,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (insight.modernSocietyFit.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Modern Fit: ${insight.modernSocietyFit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                insight.actionSteps.forEach { step ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = ops.completed,
                            modifier = Modifier.padding(top = 2.dp).size(15.dp),
                        )
                        Text(step, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (settingLabel != null) {
                Button(
                    onClick = { onApplySetting(insight.recommendedSetting) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Apply Now: $settingLabel", fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onPublishToRoadmap,
                    enabled = !isPublishing,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Roadmap", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onCreateTask,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Task", maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun ModernizationActionCard(
    action: ModernizationAction,
    currentUserId: String,
    onToggleVote: () -> Unit,
    onAdvanceStatus: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ops = GhostLineTheme.opsColors
    val calm = GhostLineTheme.calmSpacing
    val voted = action.isSupportedBy(currentUserId)
    val isAuthor = action.authorId == currentUserId
    val status = action.parsedStatus
    val (statusFg, statusBg) = when (status) {
        ModernizationStatus.PROPOSED -> ops.pending to ops.pendingContainer
        ModernizationStatus.ADOPTED -> ops.inProgress to ops.inProgressContainer
        ModernizationStatus.IMPLEMENTED -> ops.completed to ops.completedContainer
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ops.cardBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(if (calm) 18.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (calm) 12.dp else 8.dp),
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconicBadgePill(
                    icon = status.icon(),
                    text = status.label,
                    containerColor = statusBg,
                    contentColor = statusFg,
                )
                IconicBadgePill(
                    icon = action.parsedArea.icon(),
                    text = action.parsedArea.label,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
                IconicBadgePill(
                    icon = action.parsedModernTag.icon(),
                    text = action.parsedModernTag.label,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                )
            }

            Text(action.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(action.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                action.actionSteps.forEach { step ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (status == ModernizationStatus.IMPLEMENTED) ops.completed else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp).size(14.dp),
                        )
                        Text(step, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "From ${action.basedOnCommentCount} comments · ${action.authorName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isAuthor) {
                        val nextStatus = when (status) {
                            ModernizationStatus.PROPOSED -> ModernizationStatus.ADOPTED
                            ModernizationStatus.ADOPTED -> ModernizationStatus.IMPLEMENTED
                            ModernizationStatus.IMPLEMENTED -> null
                        }
                        if (nextStatus != null) {
                            OutlinedButton(
                                onClick = onAdvanceStatus,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text("Mark ${nextStatus.label}", maxLines = 1)
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete roadmap item",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (voted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        onClick = onToggleVote,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (voted) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbUpOffAlt,
                                contentDescription = if (voted) "Remove backing" else "Back this plan",
                                tint = if (voted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "${action.effectiveVotes}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (voted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}
