package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GhostLineAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class ReplyTone(val label: String, val instruction: String) {
    FRIENDLY("Friendly", "Warm, natural, approachable, human tone that invites a reply."),
    PROFESSIONAL("Professional", "Clear, polite, dependable, business-appropriate tone."),
    ENGAGING("Engaging", "Conversational and curious, keeping momentum high with a thoughtful hook."),
    CONCISE("Concise", "Short, punchy, respectful of the reader's time while staying warm."),
    RE_ENGAGE("Re-engage", "Gentle no-pressure bump for a stalled or quiet thread."),
}

data class ReplyOption(
    val label: String,
    val message: String,
    val whyItWorks: String,
)

data class ConversationReplyPlan(
    val summary: String,
    val replies: List<ReplyOption>,
    val followUpQuestion: String,
)

data class TaskCompletionPlan(
    val diagnosis: String,
    val nextAction: String,
    val steps: List<String>,
    val readyDraft: String,
)

data class RoyaltyClaimDraft(
    val subject: String,
    val claimLetter: String,
    val checklist: List<String>,
)

data class AdCopyDraft(
    val headline: String,
    val bodyCopy: String,
    val ctaLabel: String,
    val audienceTip: String,
)

data class CommunityCommentDigest(
    val id: String,
    val title: String,
    val body: String,
    val area: String,
    val modernTag: String,
    val votes: Int,
)

data class UniversalNeedInsight(
    val priorityRank: Int,
    val title: String,
    val areaKey: String,
    val modernTagKey: String,
    val affectedVotes: Int,
    val urgency: String,
    val rationale: String,
    val modernSocietyFit: String,
    val actionSteps: List<String>,
    val sourceCommentIds: List<String>,
    val recommendedSetting: String,
)

data class CommunityModernizationReport(
    val executiveSummary: String,
    val topSocietyPillar: String,
    val universalNeeds: List<UniversalNeedInsight>,
    val quickWins: List<String>,
)

class GhostLineAiAssistant {

    private val systemPrompt = content {
        text(
            "You are the Ghost Line Ltd operations copilot helping assigned pilots and " +
                "operators finish stalled or unfinished online tasks and keep assigned social media " +
                "conversations moving naturally. Write authentic, respectful, human-sounding messages " +
                "matched to the target platform's style and length norms. Never fabricate account " +
                "logins, never claim to have posted or submitted anything on the user's behalf, " +
                "and avoid spammy or manipulative wording."
        )
    }

    private val replySchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "One-sentence read of the conversation state."),
            "replies" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string(description = "Short 2-3 word angle label."),
                        "message" to Schema.string(description = "Ready-to-send reply message matching the platform."),
                        "whyItWorks" to Schema.string(description = "Brief reason this keeps the conversation going."),
                    )
                ),
                description = "Exactly 3 distinct reply options.",
            ),
            "followUpQuestion" to Schema.string(description = "An open-ended follow-up question to keep momentum if the thread stalls."),
        )
    )

    private val completionSchema = Schema.obj(
        properties = mapOf(
            "diagnosis" to Schema.string(description = "Brief explanation of what is keeping the task unfinished."),
            "nextAction" to Schema.string(description = "Single shortest concrete action to take right now."),
            "steps" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 clear, actionable steps to finish the task on the target platform.",
            ),
            "readyDraft" to Schema.string(description = "Ready-to-copy message, email, or form response that helps unblock or complete the task."),
        )
    )

    private fun replyConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = replySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val royaltyClaimSchema = Schema.obj(
        properties = mapOf(
            "subject" to Schema.string(description = "Formal claim or licensing notice subject line."),
            "claimLetter" to Schema.string(description = "Ready-to-submit royalty claim or rights attribution notice."),
            "checklist" to Schema.array(
                items = Schema.string(),
                description = "3 concise evidence items to attach when submitting on the platform panel.",
            ),
        )
    )

    private val adCopySchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short punchy ad headline under 70 characters."),
            "bodyCopy" to Schema.string(description = "Clear honest promotional body copy under 280 characters."),
            "ctaLabel" to Schema.string(description = "Short 2-3 word button label."),
            "audienceTip" to Schema.string(description = "One concise targeting recommendation."),
        )
    )

    private val modernizationSchema = Schema.obj(
        properties = mapOf(
            "executiveSummary" to Schema.string(description = "2 concise sentences explaining what the community collectively requires most right now."),
            "topSocietyPillar" to Schema.string(description = "Single strongest modern society value emerging from the comments."),
            "universalNeeds" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "priorityRank" to Schema.integer(description = "1 = highest consensus priority."),
                        "title" to Schema.string(description = "Concise title of the shared need."),
                        "areaKey" to Schema.enumeration(
                            values = listOf("tasks", "royalties", "marketplace", "ads", "security", "accessibility", "payments", "ai_copilot", "design", "community"),
                            description = "Primary app area.",
                        ),
                        "modernTagKey" to Schema.enumeration(
                            values = listOf("accessibility", "mobile_first", "privacy", "automation", "fair_pay", "transparency", "inclusivity", "speed"),
                            description = "Modern society pillar.",
                        ),
                        "affectedVotes" to Schema.integer(description = "Combined support votes from related comments."),
                        "urgency" to Schema.enumeration(values = listOf("critical", "high", "medium")),
                        "rationale" to Schema.string(description = "Why everyone/multiple members are asking for this."),
                        "modernSocietyFit" to Schema.string(description = "How implementing this aligns the app with modern society expectations."),
                        "actionSteps" to Schema.array(
                            items = Schema.string(),
                            description = "2 to 4 concrete improvement steps to implement.",
                        ),
                        "sourceCommentIds" to Schema.array(
                            items = Schema.string(),
                            description = "IDs of the input comments grouped into this need.",
                        ),
                        "recommendedSetting" to Schema.enumeration(
                            values = listOf("none", "readable_text", "calm_spacing", "focus_no_ads", "light_mode", "dark_mode"),
                            description = "Optional built-in live app setting that can immediately help.",
                        ),
                    )
                ),
                description = "2 to 5 clustered universal member needs ranked by consensus votes and impact.",
            ),
            "quickWins" to Schema.array(
                items = Schema.string(),
                description = "3 immediate practical improvements the community can adopt right away.",
            ),
        )
    )

    private fun completionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = completionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun schemaConfig(schema: Schema, level: ThinkingLevel, tokens: Int = 4096) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = tokens
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryReplyModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = replyConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackReplyModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = replyConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private val primaryCompletionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = completionConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackCompletionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = completionConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private val primaryClaimModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = schemaConfig(royaltyClaimSchema, ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackClaimModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = schemaConfig(royaltyClaimSchema, ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private val primaryAdModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = schemaConfig(adCopySchema, ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackAdModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = schemaConfig(adCopySchema, ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private val primaryModernizeModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = schemaConfig(modernizationSchema, ThinkingLevel.LOW, tokens = 8192),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackModernizeModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = schemaConfig(modernizationSchema, ThinkingLevel.MINIMAL, tokens = 8192),
            systemInstruction = systemPrompt,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateConversationReplies(
        platform: String,
        contactHandle: String,
        taskTitle: String,
        lastMessage: String,
        notes: String,
        tone: ReplyTone,
    ): ConversationReplyPlan {
        val prompt = buildString {
            appendLine("Draft 3 authentic replies to keep this assigned conversation going.")
            appendLine("Platform: ${platform.ifBlank { "General social media / messaging" }}")
            if (contactHandle.isNotBlank()) appendLine("Contact: $contactHandle")
            if (taskTitle.isNotBlank()) appendLine("Assigned Task: $taskTitle")
            appendLine("Requested Tone: ${tone.label} — ${tone.instruction}")
            appendLine("Latest message or thread context: ${lastMessage.ifBlank { "Thread has gone quiet after initial outreach." }}")
            if (notes.isNotBlank()) appendLine("Goal / notes: $notes")
            appendLine("Tailor reply length and formatting to the platform.")
        }

        val jsonText = runWithFallback(primaryReplyModel, fallbackReplyModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        check(jsonText.isNotBlank()) { "Model returned an empty response." }
        val json = JSONObject(jsonText)
        val summary = json.optString("summary", "Ready-to-send options drafted.")
        val followUp = json.optString("followUpQuestion", "")
        val repliesArr = json.optJSONArray("replies")
        val replies = if (repliesArr != null) {
            (0 until repliesArr.length()).mapNotNull { i ->
                val obj = repliesArr.optJSONObject(i) ?: return@mapNotNull null
                val message = obj.optString("message").trim()
                if (message.isEmpty()) return@mapNotNull null
                ReplyOption(
                    label = obj.optString("label", "Option ${i + 1}").trim(),
                    message = message,
                    whyItWorks = obj.optString("whyItWorks", "").trim(),
                )
            }
        } else {
            emptyList()
        }
        check(replies.isNotEmpty()) { "Could not generate reply suggestions. Try adding more context." }
        return ConversationReplyPlan(
            summary = summary,
            replies = replies,
            followUpQuestion = followUp,
        )
    }

    suspend fun generateTaskCompletionPlan(
        platform: String,
        platformUrl: String,
        taskTitle: String,
        notes: String,
        lastMessage: String,
    ): TaskCompletionPlan {
        val prompt = buildString {
            appendLine("Create a practical step-by-step plan to finish this unfinished or stalled online task.")
            appendLine("Platform: ${platform.ifBlank { "Online platform" }}")
            if (platformUrl.isNotBlank()) appendLine("Link: $platformUrl")
            appendLine("Task Title: ${taskTitle.ifBlank { "Unfinished assigned task" }}")
            if (notes.isNotBlank()) appendLine("Details / goal: $notes")
            if (lastMessage.isNotBlank()) appendLine("Current blocker or latest update: $lastMessage")
            appendLine("Give 3 to 5 concrete steps and a ready-to-paste follow-up message or submission text.")
        }

        val jsonText = runWithFallback(primaryCompletionModel, fallbackCompletionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        check(jsonText.isNotBlank()) { "Model returned an empty response." }
        val json = JSONObject(jsonText)
        val diagnosis = json.optString("diagnosis", "Here is the fastest path to clear this task.")
        val nextAction = json.optString("nextAction", "")
        val readyDraft = json.optString("readyDraft", "")
        val stepsArr = json.optJSONArray("steps")
        val steps = if (stepsArr != null) {
            (0 until stepsArr.length()).mapNotNull { i ->
                stepsArr.optString(i).trim().takeIf { it.isNotEmpty() }
            }
        } else {
            emptyList()
        }
        check(steps.isNotEmpty()) { "Could not generate an action plan. Try adding task details." }
        return TaskCompletionPlan(
            diagnosis = diagnosis,
            nextAction = nextAction,
            steps = steps,
            readyDraft = readyDraft,
        )
    }

    suspend fun draftRoyaltyClaim(
        workTitle: String,
        artistName: String,
        platform: String,
        isrcCode: String,
        streamsCount: Long,
        splitPct: Int,
        formattedAmount: String,
        notes: String,
    ): RoyaltyClaimDraft {
        val prompt = buildString {
            appendLine("Draft a polite, formal royalty claim and attribution verification notice for an artist.")
            appendLine("Work Title: $workTitle")
            if (artistName.isNotBlank()) appendLine("Artist / Rights Holder: $artistName")
            appendLine("Platform / Distribution Panel: $platform")
            if (isrcCode.isNotBlank()) appendLine("ISRC / Content ID: $isrcCode")
            appendLine("Reported Streams/Plays: $streamsCount")
            appendLine("Artist Royalty Share: $splitPct%")
            appendLine("Estimated Accrued Balance: $formattedAmount")
            if (notes.isNotBlank()) appendLine("Additional context: $notes")
            appendLine("Do not claim payment is guaranteed; request statement reconciliation and payout routing instructions.")
        }

        val jsonText = runWithFallback(primaryClaimModel, fallbackClaimModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        check(jsonText.isNotBlank()) { "Model returned an empty response." }
        val json = JSONObject(jsonText)
        val checklistArr = json.optJSONArray("checklist")
        val checklist = if (checklistArr != null) {
            (0 until checklistArr.length()).mapNotNull { i ->
                checklistArr.optString(i).trim().takeIf { it.isNotEmpty() }
            }
        } else {
            emptyList()
        }
        return RoyaltyClaimDraft(
            subject = json.optString("subject", "Royalty Verification Request: $workTitle").trim(),
            claimLetter = json.optString("claimLetter", "").trim().also {
                check(it.isNotEmpty()) { "Could not draft claim notice." }
            },
            checklist = checklist,
        )
    }

    suspend fun draftAdCopy(
        businessName: String,
        productDescription: String,
        targetAudience: String,
        placementLabel: String,
    ): AdCopyDraft {
        val prompt = buildString {
            appendLine("Write clean, honest, compliant sponsored ad copy for a business listing inside Ghost Line.")
            appendLine("Business: ${businessName.ifBlank { "Independent Business" }}")
            appendLine("Offer / Product: $productDescription")
            appendLine("Audience: ${targetAudience.ifBlank { "Artists, creators, and business buyers" }}")
            appendLine("Placement: $placementLabel")
            appendLine("Avoid exaggerated or spammy guarantees.")
        }

        val jsonText = runWithFallback(primaryAdModel, fallbackAdModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        check(jsonText.isNotBlank()) { "Model returned an empty response." }
        val json = JSONObject(jsonText)
        val headline = json.optString("headline", "").trim().take(90)
        val body = json.optString("bodyCopy", "").trim().take(400)
        check(headline.isNotEmpty() && body.isNotEmpty()) { "Could not draft ad copy." }
        return AdCopyDraft(
            headline = headline,
            bodyCopy = body,
            ctaLabel = json.optString("ctaLabel", "Learn More").trim().take(30),
            audienceTip = json.optString("audienceTip", "").trim(),
        )
    }

    suspend fun analyzeCommunityNeeds(
        comments: List<CommunityCommentDigest>,
    ): CommunityModernizationReport {
        require(comments.isNotEmpty()) { "Post at least one improvement comment before running analysis." }
        val prompt = buildString {
            appendLine("Analyze these real member improvement comments from the Ghost Line app.")
            appendLine("Identify what is universally needed by everyone (prioritize recurring themes and higher vote counts).")
            appendLine("Propose practical modern-society upgrades focused on accessibility, privacy, transparency, fair pay, speed, mobile-first UX, inclusivity, and automation.")
            appendLine("Only reference comment IDs that appear below. Never invent member names or statistics.")
            appendLine("Comments (${comments.size}):")
            comments.take(40).forEach { c ->
                appendLine("- [id=${c.id}] votes=${c.votes} area=${c.area} tag=${c.modernTag} | ${c.title}: ${c.body}")
            }
        }

        val jsonText = runWithFallback(primaryModernizeModel, fallbackModernizeModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        check(jsonText.isNotBlank()) { "Model returned an empty analysis." }
        val json = JSONObject(jsonText)
        val needsArr = json.optJSONArray("universalNeeds")
        val needs = if (needsArr != null) {
            (0 until needsArr.length()).mapNotNull { i ->
                val obj = needsArr.optJSONObject(i) ?: return@mapNotNull null
                val title = obj.optString("title").trim()
                if (title.isEmpty()) return@mapNotNull null
                val stepsArr = obj.optJSONArray("actionSteps")
                val steps = if (stepsArr != null) {
                    (0 until stepsArr.length()).mapNotNull { j ->
                        stepsArr.optString(j).trim().takeIf { it.isNotEmpty() }
                    }.take(6)
                } else emptyList()
                val idsArr = obj.optJSONArray("sourceCommentIds")
                val sourceIds = if (idsArr != null) {
                    (0 until idsArr.length()).mapNotNull { j ->
                        idsArr.optString(j).trim().takeIf { it.isNotEmpty() }
                    }.take(20)
                } else emptyList()
                UniversalNeedInsight(
                    priorityRank = obj.optInt("priorityRank", i + 1),
                    title = title.take(120),
                    areaKey = obj.optString("areaKey", "community").trim(),
                    modernTagKey = obj.optString("modernTagKey", "inclusivity").trim(),
                    affectedVotes = obj.optInt("affectedVotes", 1).coerceAtLeast(0),
                    urgency = obj.optString("urgency", "high").trim(),
                    rationale = obj.optString("rationale", "").trim().take(600),
                    modernSocietyFit = obj.optString("modernSocietyFit", "").trim().take(400),
                    actionSteps = steps.ifEmpty { listOf("Review member comments and ship iterative update") },
                    sourceCommentIds = sourceIds,
                    recommendedSetting = obj.optString("recommendedSetting", "none").trim(),
                )
            }.sortedBy { it.priorityRank }
        } else emptyList()

        val winsArr = json.optJSONArray("quickWins")
        val quickWins = if (winsArr != null) {
            (0 until winsArr.length()).mapNotNull { i ->
                winsArr.optString(i).trim().takeIf { it.isNotEmpty() }
            }
        } else emptyList()

        check(needs.isNotEmpty()) { "Could not extract universal priorities from the current comments." }
        return CommunityModernizationReport(
            executiveSummary = json.optString("executiveSummary", "Shared priorities identified from member feedback.").trim(),
            topSocietyPillar = json.optString("topSocietyPillar", "Inclusivity").trim(),
            universalNeeds = needs,
            quickWins = quickWins,
        )
    }
}
