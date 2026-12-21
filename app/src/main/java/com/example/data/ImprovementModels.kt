package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

enum class ImprovementArea(val key: String, val label: String) {
    TASKS("tasks", "Tasks"),
    ROYALTIES("royalties", "Royalties"),
    MARKETPLACE("marketplace", "Market"),
    ADS("ads", "Ads"),
    SECURITY("security", "Security"),
    ACCESSIBILITY("accessibility", "Access"),
    PAYMENTS("payments", "Payouts"),
    AI_COPILOT("ai_copilot", "AI Copilot"),
    DESIGN("design", "Design"),
    COMMUNITY("community", "Community");

    companion object {
        fun fromKey(key: String?): ImprovementArea =
            entries.firstOrNull { it.key == key } ?: COMMUNITY
    }
}

enum class ModernTag(val key: String, val label: String) {
    ACCESSIBILITY("accessibility", "Accessible"),
    MOBILE_FIRST("mobile_first", "Mobile-First"),
    PRIVACY("privacy", "Privacy"),
    AUTOMATION("automation", "Automation"),
    FAIR_PAY("fair_pay", "Fair Pay"),
    TRANSPARENCY("transparency", "Transparent"),
    INCLUSIVITY("inclusivity", "Inclusive"),
    SPEED("speed", "Fast UX");

    companion object {
        fun fromKey(key: String?): ModernTag =
            entries.firstOrNull { it.key == key } ?: INCLUSIVITY
    }
}

enum class ImprovementStatus(val key: String, val label: String) {
    OPEN("open", "Open"),
    PRIORITIZED("prioritized", "Prioritized"),
    IN_PROGRESS("in_progress", "In Progress"),
    IMPLEMENTED("implemented", "Improved");

    companion object {
        fun fromKey(key: String?): ImprovementStatus =
            entries.firstOrNull { it.key == key } ?: OPEN
    }
}

enum class ModernizationStatus(val key: String, val label: String) {
    PROPOSED("proposed", "Proposed"),
    ADOPTED("adopted", "Adopted"),
    IMPLEMENTED("implemented", "Live");

    companion object {
        fun fromKey(key: String?): ModernizationStatus =
            entries.firstOrNull { it.key == key } ?: PROPOSED
    }
}

object ImprovementBounds {
    const val AUTHOR_NAME_MAX = 80
    const val TITLE_MIN = 3
    const val TITLE_MAX = 120
    const val BODY_MIN = 5
    const val BODY_MAX = 1000
    const val SUMMARY_MIN = 5
    const val SUMMARY_MAX = 600
    const val NOTE_MAX = 600
    const val MAX_VOTERS = 500
    const val MAX_STEPS = 6
    const val MAX_SOURCE_IDS = 20
}

@Keep
@IgnoreExtraProperties
data class ImprovementComment(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val body: String = "",
    val area: String = ImprovementArea.COMMUNITY.key,
    val modernTag: String = ModernTag.INCLUSIVITY.key,
    val status: String = ImprovementStatus.OPEN.key,
    val visibility: String = "public",
    val voterUids: List<String> = emptyList(),
    val supportCount: Int = 0,
    val improvementNote: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val parsedArea: ImprovementArea get() = ImprovementArea.fromKey(area)
    val parsedModernTag: ModernTag get() = ModernTag.fromKey(modernTag)
    val parsedStatus: ImprovementStatus get() = ImprovementStatus.fromKey(status)
    val effectiveVotes: Int get() = maxOf(supportCount, voterUids.size)
    fun isSupportedBy(uid: String): Boolean = uid.isNotBlank() && uid in voterUids
}

data class ImprovementCommentInput(
    val authorName: String,
    val title: String,
    val body: String,
    val area: ImprovementArea,
    val modernTag: ModernTag,
    val status: ImprovementStatus = ImprovementStatus.OPEN,
    val improvementNote: String = "",
)

@Keep
@IgnoreExtraProperties
data class ModernizationAction(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val summary: String = "",
    val area: String = ImprovementArea.COMMUNITY.key,
    val modernTag: String = ModernTag.INCLUSIVITY.key,
    val actionSteps: List<String> = emptyList(),
    val basedOnCommentCount: Int = 0,
    val sourceCommentIds: List<String> = emptyList(),
    val status: String = ModernizationStatus.PROPOSED.key,
    val visibility: String = "public",
    val voterUids: List<String> = emptyList(),
    val supportCount: Int = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val parsedArea: ImprovementArea get() = ImprovementArea.fromKey(area)
    val parsedModernTag: ModernTag get() = ModernTag.fromKey(modernTag)
    val parsedStatus: ModernizationStatus get() = ModernizationStatus.fromKey(status)
    val effectiveVotes: Int get() = maxOf(supportCount, voterUids.size)
    fun isSupportedBy(uid: String): Boolean = uid.isNotBlank() && uid in voterUids
}

data class ModernizationActionInput(
    val authorName: String,
    val title: String,
    val summary: String,
    val area: ImprovementArea,
    val modernTag: ModernTag,
    val actionSteps: List<String>,
    val basedOnCommentCount: Int,
    val sourceCommentIds: List<String>,
)

data class ModernAppPreferences(
    val isDarkTheme: Boolean = true,
    val readableTextScale: Boolean = false,
    val calmSpacingMode: Boolean = false,
    val hideSponsoredSpotlights: Boolean = false,
)
