package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PilotTask
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.ui.DashboardMetrics
import com.example.ui.theme.GhostLineTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@Composable
fun StatusTelemetryStrip(
    metrics: DashboardMetrics,
    selectedStatus: TaskStatus?,
    onSelectStatus: (TaskStatus?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ops = GhostLineTheme.opsColors
    val animatedFraction by animateFloatAsState(
        targetValue = metrics.completionFraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 280f),
        label = "completion_arc",
    )

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ops.cardBorder),
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Radial Flight Readiness Gauge
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(74.dp),
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    val progressColor = ops.completed
                    val activeAccent = ops.inProgress
                    Canvas(modifier = Modifier.size(70.dp)) {
                        val strokePx = 7.dp.toPx()
                        val inset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        val topLeft = Offset(inset, inset)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                        val sweep = 360f * animatedFraction
                        if (sweep > 0.5f) {
                            drawArc(
                                color = if (metrics.completionFraction >= 0.99f) progressColor else activeAccent,
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(metrics.completionFraction * 100).roundToInt()}%",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "CLEAR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${metrics.completedCount} of ${metrics.totalCount} Completed",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    if (metrics.criticalOpenCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = ops.criticalContainer,
                            border = BorderStroke(1.dp, ops.critical.copy(alpha = 0.4f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = ops.critical,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${metrics.criticalOpenCount} CRITICAL OPEN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ops.critical,
                                )
                            }
                        }
                    } else if (metrics.highOpenCount > 0) {
                        Text(
                            text = "${metrics.highOpenCount} high-priority task${if (metrics.highOpenCount == 1) "" else "s"} remaining",
                            style = MaterialTheme.typography.bodySmall,
                            color = ops.high,
                        )
                    } else if (metrics.totalCount > 0) {
                        Text(
                            text = "All critical checks cleared for departure.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ops.completed,
                        )
                    } else {
                        Text(
                            text = "Ready for mission task assignment.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive KPI Status Filter Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TelemetryCountTile(
                    label = "Pending",
                    count = metrics.pendingCount,
                    accent = ops.pending,
                    container = ops.pendingContainer,
                    isSelected = selectedStatus == TaskStatus.PENDING,
                    onClick = {
                        onSelectStatus(if (selectedStatus == TaskStatus.PENDING) null else TaskStatus.PENDING)
                    },
                    testTag = "kpi_pending",
                    modifier = Modifier.weight(1f),
                )
                TelemetryCountTile(
                    label = "Active",
                    count = metrics.inProgressCount,
                    accent = ops.inProgress,
                    container = ops.inProgressContainer,
                    isSelected = selectedStatus == TaskStatus.IN_PROGRESS,
                    onClick = {
                        onSelectStatus(if (selectedStatus == TaskStatus.IN_PROGRESS) null else TaskStatus.IN_PROGRESS)
                    },
                    testTag = "kpi_in_progress",
                    modifier = Modifier.weight(1f),
                )
                TelemetryCountTile(
                    label = "Done",
                    count = metrics.completedCount,
                    accent = ops.completed,
                    container = ops.completedContainer,
                    isSelected = selectedStatus == TaskStatus.COMPLETED,
                    onClick = {
                        onSelectStatus(if (selectedStatus == TaskStatus.COMPLETED) null else TaskStatus.COMPLETED)
                    },
                    testTag = "kpi_completed",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TelemetryCountTile(
    label: String,
    count: Int,
    accent: Color,
    container: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) container else MaterialTheme.colorScheme.surfaceContainer,
        label = "kpi_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) accent else GhostLineTheme.opsColors.cardBorder,
        label = "kpi_border",
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        onClick = onClick,
        modifier = modifier
            .testTag(testTag)
            .semantics {
                contentDescription = "Filter by $label, $count tasks"
            },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(accent, CircleShape),
                )
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun StatusFilterBar(
    selectedStatus: TaskStatus?,
    metrics: DashboardMetrics,
    onSelectStatus: (TaskStatus?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusPillChip(
            label = stringResource(R.string.filter_all),
            count = metrics.totalCount,
            selected = selectedStatus == null,
            accent = MaterialTheme.colorScheme.primary,
            onClick = { onSelectStatus(null) },
            testTag = "status_filter_all",
        )
        StatusPillChip(
            label = stringResource(R.string.filter_pending),
            count = metrics.pendingCount,
            selected = selectedStatus == TaskStatus.PENDING,
            accent = TaskStatus.PENDING.accentColor(),
            onClick = { onSelectStatus(TaskStatus.PENDING) },
            testTag = "status_filter_pending",
        )
        StatusPillChip(
            label = stringResource(R.string.filter_in_progress),
            count = metrics.inProgressCount,
            selected = selectedStatus == TaskStatus.IN_PROGRESS,
            accent = TaskStatus.IN_PROGRESS.accentColor(),
            onClick = { onSelectStatus(TaskStatus.IN_PROGRESS) },
            testTag = "status_filter_in_progress",
        )
        StatusPillChip(
            label = stringResource(R.string.filter_completed),
            count = metrics.completedCount,
            selected = selectedStatus == TaskStatus.COMPLETED,
            accent = TaskStatus.COMPLETED.accentColor(),
            onClick = { onSelectStatus(TaskStatus.COMPLETED) },
            testTag = "status_filter_completed",
        )
    }
}

@Composable
private fun StatusPillChip(
    label: String,
    count: Int,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent else MaterialTheme.colorScheme.surface,
        label = "status_chip_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
        label = "status_chip_fg",
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(role = Role.Tab, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = bgColor,
            border = BorderStroke(
                width = 1.dp,
                color = if (selected) accent else GhostLineTheme.opsColors.cardBorder,
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    maxLines = 1,
                )
                Surface(
                    shape = CircleShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.background.copy(alpha = 0.22f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun PriorityFilterRow(
    selectedPriority: TaskPriority?,
    onTogglePriority: (TaskPriority) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "PRIORITY",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 2.dp),
        )
        TaskPriority.entries.forEach { priority ->
            val isSelected = selectedPriority == priority
            val accent = priority.accentColor()
            val container = priority.containerColor()
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(
                        role = Role.Checkbox,
                        onClick = { onTogglePriority(priority) },
                    )
                    .testTag("priority_filter_${priority.key}"),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) container else Color.Transparent,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) accent else GhostLineTheme.opsColors.cardBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(accent, CircleShape),
                        )
                        Text(
                            text = priority.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PriorityBadge(
    priority: TaskPriority,
    modifier: Modifier = Modifier,
) {
    val accent = priority.accentColor()
    val container = priority.containerColor()
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = priority.icon(),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = "${priority.shortCode()} · ${priority.label.uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun PilotTaskCard(
    task: PilotTask,
    onCardClick: () -> Unit,
    onAdvanceStatus: () -> Unit,
    onAssistClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val status = task.parsedStatus
    val priority = task.parsedPriority
    val category = task.parsedCategory
    val isDone = status == TaskStatus.COMPLETED
    val priorityColor = priority.accentColor()
    val statusColor = status.accentColor()
    val statusContainer = status.containerColor()

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isDone) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (priority == TaskPriority.CRITICAL && !isDone) 1.25.dp else 1.dp,
            color = if (priority == TaskPriority.CRITICAL && !isDone) {
                priorityColor.copy(alpha = 0.55f)
            } else {
                GhostLineTheme.opsColors.cardBorder
            },
        ),
        tonalElevation = if (isDone) 0.dp else 2.dp,
        onClick = onCardClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("task_card_${task.callsign}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            // Left vertical priority stripe for instant at-a-glance scanning
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(if (isDone) statusColor.copy(alpha = 0.45f) else priorityColor),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
            ) {
                // Top Telemetry Row: Callsign + optional Platform badge + Priority Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = task.callsign.ifBlank { "GL-TASK" },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        if (task.platform.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                            ) {
                                Text(
                                    text = task.platform.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    PriorityBadge(priority = priority)
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Task Title
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDone) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (task.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Row: Metadata Chips + Quick Status Advance Control
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = category.icon(),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (task.aircraft.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AirplanemodeActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = task.aircraft,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        } else if (task.dueLabel.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = task.dueLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // Accessible >=48dp Ops Copilot button
                    IconButton(
                        onClick = onAssistClick,
                        modifier = Modifier.testTag("assist_task_${task.callsign}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Open Ops Copilot for ${task.callsign}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    // Accessible >=48dp quick status advance control
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClick = onAdvanceStatus,
                            )
                            .semantics {
                                contentDescription = "${task.callsign} status ${status.label}. Tap to mark ${status.next().label}"
                            }
                            .testTag("status_cycle_${task.callsign}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = statusContainer,
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = status.icon(),
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = status.shortLabel.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = statusColor,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyDeckState(
    hasActiveFilters: Boolean,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AsyncDrawableImage(
                resId = R.drawable.img_clear_runway,
                contentDescription = stringResource(R.string.cd_empty_runway),
                contentScale = ContentScale.Crop,
                placeholderColor = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(MaterialTheme.shapes.medium),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(
                    if (hasActiveFilters) R.string.empty_filtered_title else R.string.empty_all_title
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(
                    if (hasActiveFilters) R.string.empty_filtered_subtitle else R.string.empty_all_subtitle
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(20.dp))
            if (hasActiveFilters) {
                OutlinedButton(
                    onClick = onPrimaryAction,
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("empty_clear_filters_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FilterAltOff,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_reset_filters))
                }
            } else {
                Button(
                    onClick = onPrimaryAction,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 13.dp),
                    modifier = Modifier.testTag("empty_new_task_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_new_task))
                }
            }
        }
    }
}

@Composable
fun ErrorDeckState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(40.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Telemetry Sync Interrupted",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onRetry,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.testTag("error_retry_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}
