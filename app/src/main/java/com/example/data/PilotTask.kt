package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PilotTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val callsign: String = "",
    val title: String = "",
    val description: String = "",
    val status: String = TaskStatus.PENDING.key,
    val priority: String = TaskPriority.MEDIUM.key,
    val category: String = TaskCategory.FLIGHT_OPS.key,
    val aircraft: String = "",
    val dueLabel: String = "",
    val platform: String = "",
    val platformUrl: String = "",
    val contactHandle: String = "",
    val lastMessage: String = "",
    val lastAiDraft: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedStatus: TaskStatus
        get() = TaskStatus.fromKey(status)

    val parsedPriority: TaskPriority
        get() = TaskPriority.fromKey(priority)

    val parsedCategory: TaskCategory
        get() = TaskCategory.fromKey(category)

    val hasPlatformContext: Boolean
        get() = platform.isNotBlank() || platformUrl.isNotBlank() || contactHandle.isNotBlank() || lastMessage.isNotBlank()
}

enum class TaskStatus(val key: String, val label: String, val shortLabel: String) {
    PENDING("pending", "Pending", "Pending"),
    IN_PROGRESS("in_progress", "In Progress", "Active"),
    COMPLETED("completed", "Completed", "Done");

    fun next(): TaskStatus = when (this) {
        PENDING -> IN_PROGRESS
        IN_PROGRESS -> COMPLETED
        COMPLETED -> PENDING
    }

    companion object {
        fun fromKey(raw: String?): TaskStatus =
            entries.firstOrNull { it.key == raw } ?: PENDING
    }
}

enum class TaskPriority(val key: String, val label: String, val sortWeight: Int) {
    CRITICAL("critical", "Critical", 4),
    HIGH("high", "High", 3),
    MEDIUM("medium", "Medium", 2),
    LOW("low", "Low", 1);

    companion object {
        fun fromKey(raw: String?): TaskPriority =
            entries.firstOrNull { it.key == raw } ?: MEDIUM
    }
}

enum class TaskCategory(val key: String, val label: String) {
    PRE_FLIGHT("pre_flight", "Pre-Flight"),
    FLIGHT_OPS("flight_ops", "Flight Ops"),
    POST_FLIGHT("post_flight", "Post-Flight"),
    MAINTENANCE("maintenance", "Maintenance"),
    BRIEFING("briefing", "Briefing"),
    SOCIAL_COMMS("social_comms", "Social Comms"),
    ONLINE_TASK("online_task", "Online Task");

    companion object {
        fun fromKey(raw: String?): TaskCategory =
            entries.firstOrNull { it.key == raw } ?: FLIGHT_OPS
    }
}

enum class TaskSortOption(val label: String) {
    PRIORITY_DESC("Priority (High → Low)"),
    STATUS_ACTIVE("Status (Active First)"),
    NEWEST_FIRST("Newest Assigned"),
    CALLSIGN_ASC("Callsign (A → Z)"),
}

val SupportedPlatforms: List<String> = listOf(
    "Instagram",
    "X / Twitter",
    "LinkedIn",
    "Facebook",
    "WhatsApp",
    "Discord",
    "Slack",
    "Email",
    "Web Portal",
)

data class PilotTaskTemplate(
    val label: String,
    val callsign: String,
    val title: String,
    val description: String,
    val priority: TaskPriority,
    val category: TaskCategory,
    val aircraft: String,
    val dueLabel: String,
    val platform: String = "",
    val contactHandle: String = "",
    val lastMessage: String = "",
)

val PilotTaskTemplates: List<PilotTaskTemplate> = listOf(
    PilotTaskTemplate(
        label = "Social Follow-up",
        callsign = "SOC-102",
        title = "Keep client thread moving on Instagram DM",
        description = "Respond warmly, confirm availability, and ask one open-ended question to continue the conversation.",
        priority = TaskPriority.HIGH,
        category = TaskCategory.SOCIAL_COMMS,
        aircraft = "",
        dueLabel = "Today",
        platform = "Instagram",
        contactHandle = "@client_handle",
        lastMessage = "Thanks for the info! We're still deciding on timing for next week.",
    ),
    PilotTaskTemplate(
        label = "Stalled Online Task",
        callsign = "WEB-205",
        title = "Finish pending online vendor verification form",
        description = "Unblock the stalled submission by verifying missing documents and sending a concise follow-up.",
        priority = TaskPriority.CRITICAL,
        category = TaskCategory.ONLINE_TASK,
        aircraft = "",
        dueLabel = "ASAP",
        platform = "Web Portal",
        contactHandle = "Vendor Support",
        lastMessage = "Application paused: awaiting confirmation of updated contact details.",
    ),
    PilotTaskTemplate(
        label = "Pre-Flight Walkaround",
        callsign = "PRE-101",
        title = "Complete exterior walkaround & pitot check",
        description = "Verify control surfaces, tire pressure, static ports, pitot covers removed, and fuel caps secured.",
        priority = TaskPriority.HIGH,
        category = TaskCategory.PRE_FLIGHT,
        aircraft = "N408GL",
        dueLabel = "T-45 min",
    ),
    PilotTaskTemplate(
        label = "Weather & NOTAM",
        callsign = "BRF-204",
        title = "Review en-route METARs, TAFs & NOTAMs",
        description = "Confirm destination minimums, icing SIGMETs, alternate fuel requirements, and runway closures.",
        priority = TaskPriority.CRITICAL,
        category = TaskCategory.BRIEFING,
        aircraft = "GL-G650",
        dueLabel = "Before Push",
    ),
    PilotTaskTemplate(
        label = "Post-Flight Log",
        callsign = "LOG-412",
        title = "Submit tech log & block-time debrief",
        description = "Record hobbs/tach times, landing count, any avionics squawks, and confirm hangar tow handover.",
        priority = TaskPriority.LOW,
        category = TaskCategory.POST_FLIGHT,
        aircraft = "C208B",
        dueLabel = "Post Block-In",
    ),
)

object PilotTaskBounds {
    const val CALLSIGN_MIN = 1
    const val CALLSIGN_MAX = 24
    const val TITLE_MIN = 2
    const val TITLE_MAX = 100
    const val DESCRIPTION_MAX = 600
    const val AIRCRAFT_MAX = 40
    const val DUE_LABEL_MAX = 40
    const val PLATFORM_MAX = 40
    const val PLATFORM_URL_MAX = 500
    const val CONTACT_HANDLE_MAX = 80
    const val LAST_MESSAGE_MAX = 1000
    const val LAST_AI_DRAFT_MAX = 1500
}

data class PilotTaskInput(
    val callsign: String,
    val title: String,
    val description: String,
    val status: TaskStatus,
    val priority: TaskPriority,
    val category: TaskCategory,
    val aircraft: String,
    val dueLabel: String,
    val platform: String = "",
    val platformUrl: String = "",
    val contactHandle: String = "",
    val lastMessage: String = "",
)
