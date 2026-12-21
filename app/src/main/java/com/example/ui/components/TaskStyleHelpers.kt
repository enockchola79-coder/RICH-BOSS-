package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.FlightLand
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material.icons.rounded.LowPriority
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.TaskCategory
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.ui.theme.GhostLineTheme

@Composable
fun TaskStatus.accentColor(): Color {
    val ops = GhostLineTheme.opsColors
    return when (this) {
        TaskStatus.PENDING -> ops.pending
        TaskStatus.IN_PROGRESS -> ops.inProgress
        TaskStatus.COMPLETED -> ops.completed
    }
}

@Composable
fun TaskStatus.containerColor(): Color {
    val ops = GhostLineTheme.opsColors
    return when (this) {
        TaskStatus.PENDING -> ops.pendingContainer
        TaskStatus.IN_PROGRESS -> ops.inProgressContainer
        TaskStatus.COMPLETED -> ops.completedContainer
    }
}

fun TaskStatus.icon(): ImageVector = when (this) {
    TaskStatus.PENDING -> Icons.Rounded.Schedule
    TaskStatus.IN_PROGRESS -> Icons.Rounded.PlayArrow
    TaskStatus.COMPLETED -> Icons.Rounded.CheckCircle
}

@Composable
fun TaskPriority.accentColor(): Color {
    val ops = GhostLineTheme.opsColors
    return when (this) {
        TaskPriority.CRITICAL -> ops.critical
        TaskPriority.HIGH -> ops.high
        TaskPriority.MEDIUM -> ops.medium
        TaskPriority.LOW -> ops.low
    }
}

@Composable
fun TaskPriority.containerColor(): Color {
    val ops = GhostLineTheme.opsColors
    return when (this) {
        TaskPriority.CRITICAL -> ops.criticalContainer
        TaskPriority.HIGH -> ops.highContainer
        TaskPriority.MEDIUM -> ops.mediumContainer
        TaskPriority.LOW -> ops.lowContainer
    }
}

fun TaskPriority.icon(): ImageVector = when (this) {
    TaskPriority.CRITICAL -> Icons.Rounded.PriorityHigh
    TaskPriority.HIGH -> Icons.Rounded.KeyboardDoubleArrowUp
    TaskPriority.MEDIUM -> Icons.Rounded.Remove
    TaskPriority.LOW -> Icons.Rounded.LowPriority
}

fun TaskCategory.icon(): ImageVector = when (this) {
    TaskCategory.PRE_FLIGHT -> Icons.Rounded.FlightTakeoff
    TaskCategory.FLIGHT_OPS -> Icons.Rounded.Flight
    TaskCategory.POST_FLIGHT -> Icons.Rounded.FlightLand
    TaskCategory.MAINTENANCE -> Icons.Rounded.Build
    TaskCategory.BRIEFING -> Icons.Rounded.Assignment
    TaskCategory.SOCIAL_COMMS -> Icons.Rounded.Forum
    TaskCategory.ONLINE_TASK -> Icons.Rounded.Public
}

fun TaskPriority.shortCode(): String = when (this) {
    TaskPriority.CRITICAL -> "P1"
    TaskPriority.HIGH -> "P2"
    TaskPriority.MEDIUM -> "P3"
    TaskPriority.LOW -> "P4"
}
