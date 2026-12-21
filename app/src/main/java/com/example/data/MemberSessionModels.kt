package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.text.DateFormat
import java.util.Date

@Keep
@IgnoreExtraProperties
data class MemberProfile(
    val userId: String = "",
    val displayName: String = "",
    val loginCount: Long = 1L,
    val firstLoginAt: Timestamp? = null,
    val lastLoginAt: Timestamp? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val isReturningMember: Boolean get() = loginCount > 1L
}

data class ReturningMemberSnapshot(
    val hasLoggedInBefore: Boolean = false,
    val lastDisplayName: String = "",
    val lastUid: String = "",
    val loginCount: Long = 0L,
    val firstLoginEpochMs: Long = 0L,
    val lastLoginEpochMs: Long = 0L,
) {
    val isReturning: Boolean get() = hasLoggedInBefore && loginCount > 1L

    fun formattedDate(epochMs: Long): String {
        if (epochMs <= 0L) return "Just now"
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(epochMs))
    }
}

/**
 * Stores strictly non-sensitive display metadata on-device so the app can recognize
 * returning members immediately on launch—even when offline or before signing back in.
 * Never stores passwords, auth tokens, emails, or payment secrets.
 */
class ReturningMemberStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readSnapshot(): ReturningMemberSnapshot {
        val hasHistory = prefs.getBoolean(KEY_HAS_LOGGED_IN, false)
        return ReturningMemberSnapshot(
            hasLoggedInBefore = hasHistory,
            lastDisplayName = prefs.getString(KEY_LAST_DISPLAY_NAME, "").orEmpty(),
            lastUid = prefs.getString(KEY_LAST_UID, "").orEmpty(),
            loginCount = prefs.getLong(KEY_LOGIN_COUNT, 0L),
            firstLoginEpochMs = prefs.getLong(KEY_FIRST_LOGIN_MS, 0L),
            lastLoginEpochMs = prefs.getLong(KEY_LAST_LOGIN_MS, 0L),
        )
    }

    fun recordLocalSession(uid: String, displayName: String, nowMs: Long = System.currentTimeMillis()): ReturningMemberSnapshot {
        val prevUid = prefs.getString(KEY_LAST_UID, "").orEmpty()
        val prevCount = if (prevUid == uid) prefs.getLong(KEY_LOGIN_COUNT, 0L) else 0L
        val firstMs = if (prevUid == uid && prefs.getLong(KEY_FIRST_LOGIN_MS, 0L) > 0L) {
            prefs.getLong(KEY_FIRST_LOGIN_MS, nowMs)
        } else {
            nowMs
        }
        val cleanName = displayName.trim().ifEmpty { "Member" }.take(80)
        val nextCount = (prevCount + 1L).coerceAtLeast(1L)

        prefs.edit()
            .putBoolean(KEY_HAS_LOGGED_IN, true)
            .putString(KEY_LAST_UID, uid)
            .putString(KEY_LAST_DISPLAY_NAME, cleanName)
            .putLong(KEY_LOGIN_COUNT, nextCount)
            .putLong(KEY_FIRST_LOGIN_MS, firstMs)
            .putLong(KEY_LAST_LOGIN_MS, nowMs)
            .apply()

        return ReturningMemberSnapshot(
            hasLoggedInBefore = true,
            lastDisplayName = cleanName,
            lastUid = uid,
            loginCount = nextCount,
            firstLoginEpochMs = firstMs,
            lastLoginEpochMs = nowMs,
        )
    }

    fun syncFromCloudProfile(profile: MemberProfile): ReturningMemberSnapshot {
        val existing = readSnapshot()
        val mergedCount = maxOf(profile.loginCount, existing.loginCount).coerceAtLeast(1L)
        val firstMs = profile.firstLoginAt?.toDate()?.time ?: existing.firstLoginEpochMs
        val lastMs = profile.lastLoginAt?.toDate()?.time ?: existing.lastLoginEpochMs
        val cleanName = profile.displayName.trim().ifEmpty { existing.lastDisplayName.ifEmpty { "Member" } }.take(80)

        prefs.edit()
            .putBoolean(KEY_HAS_LOGGED_IN, true)
            .putString(KEY_LAST_UID, profile.userId)
            .putString(KEY_LAST_DISPLAY_NAME, cleanName)
            .putLong(KEY_LOGIN_COUNT, mergedCount)
            .putLong(KEY_FIRST_LOGIN_MS, firstMs)
            .putLong(KEY_LAST_LOGIN_MS, lastMs)
            .apply()

        return ReturningMemberSnapshot(
            hasLoggedInBefore = true,
            lastDisplayName = cleanName,
            lastUid = profile.userId,
            loginCount = mergedCount,
            firstLoginEpochMs = firstMs,
            lastLoginEpochMs = lastMs,
        )
    }

    private companion object {
        const val PREFS_NAME = "ghostline_member_history"
        const val KEY_HAS_LOGGED_IN = "has_logged_in_before"
        const val KEY_LAST_UID = "last_uid"
        const val KEY_LAST_DISPLAY_NAME = "last_display_name"
        const val KEY_LOGIN_COUNT = "login_count"
        const val KEY_FIRST_LOGIN_MS = "first_login_ms"
        const val KEY_LAST_LOGIN_MS = "last_login_ms"
    }
}

class MemberSessionRepository(
    private val db: FirebaseFirestore,
    private val memberStore: ReturningMemberStore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    /**
     * Records the signed-in session both locally (for immediate offline recognition)
     * and in Firestore at /users/{userId} (owner-only, cross-device returning-member identity).
     * Never throws when offline so the downloaded app stays active without internet.
     */
    suspend fun identifyAndRecordLogin(userId: String, displayName: String): ReturningMemberSnapshot {
        val cleanName = displayName.trim().ifEmpty { "Member" }.take(80)
        val localSnapshot = memberStore.recordLocalSession(userId, cleanName)

        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank() || currentUid != userId) return localSnapshot

        return try {
            val docRef = db.collection("users").document(userId)
            val snap = try {
                docRef.get(Source.DEFAULT).await()
            } catch (_: Exception) {
                try {
                    docRef.get(Source.CACHE).await()
                } catch (_: Exception) {
                    null
                }
            }

            if (snap != null && snap.exists()) {
                val existing = snap.toObject(
                    MemberProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                val nextCount = ((existing?.loginCount ?: 1L) + 1L).coerceAtMost(1_000_000L)
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "loginCount" to nextCount,
                        "lastLoginAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                val updated = existing?.copy(
                    userId = userId,
                    displayName = cleanName,
                    loginCount = nextCount,
                ) ?: MemberProfile(userId = userId, displayName = cleanName, loginCount = nextCount)
                memberStore.syncFromCloudProfile(updated)
            } else {
                val payload = mapOf(
                    "userId" to userId,
                    "displayName" to cleanName,
                    "loginCount" to 1L,
                    "firstLoginAt" to FieldValue.serverTimestamp(),
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                memberStore.syncFromCloudProfile(
                    MemberProfile(
                        userId = userId,
                        displayName = cleanName,
                        loginCount = 1L,
                        firstLoginAt = Timestamp.now(),
                        lastLoginAt = Timestamp.now(),
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Stay fully active offline using local snapshot; Firestore queues writes automatically
            Log.w(TAG, "Continuing with offline member recognition: ${e.message}")
            localSnapshot
        }
    }

    private companion object {
        const val TAG = "MemberSession"
    }
}

object AppDistributionInfo {
    const val SHARED_APP_URL = "https://ais-pre-csykhfk2q5j72tcfxwl5d3-41144722933.europe-west1.run.app"
    const val PACKAGE_ID = "com.aistudio.ghostlinepilot.kzvqrm"
    const val APP_NAME = "Ghost Line"
}
