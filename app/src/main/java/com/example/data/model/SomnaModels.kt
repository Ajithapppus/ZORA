package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ActivityLevel(val label: String) {
    SEDENTARY("Lightly Active"),
    MODERATE("Moderately Active"),
    ACTIVE("Active"),
    ATHLETE("Highly Active");

    companion object {
        fun fromRaw(raw: String?): ActivityLevel =
            entries.firstOrNull { it.name == raw } ?: MODERATE
    }
}

enum class DetectionSource(val label: String) {
    PHONE_SCREEN_OFF("Phone Screen-Off Event"),
    PHONE_USAGE_EVENTS("Last Phone Activity"),
    HEALTH_CONNECT("Health Connect Sleep"),
    MANUAL_CONFIRMATION("User Confirmed");

    companion object {
        fun fromRaw(raw: String?): DetectionSource =
            entries.firstOrNull { it.name == raw } ?: PHONE_USAGE_EVENTS
    }
}

enum class ConfidenceLevel(val label: String) {
    LOW("Low Confidence"),
    MEDIUM("Medium Confidence"),
    HIGH("High Confidence");

    companion object {
        fun fromRaw(raw: String?): ConfidenceLevel =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class SessionStatus(val label: String) {
    WAITING_ACTIVITY("Waiting for nighttime inactivity"),
    POSSIBLE_REST("Possible rest detected"),
    REST_ACTIVE("Rest session active"),
    POSSIBLE_WAKE("Possible wake-up detected"),
    AWAITING_CONFIRMATION("Awaiting confirmation"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String?): SessionStatus =
            entries.firstOrNull { it.name == raw } ?: WAITING_ACTIVITY
    }
}

enum class RecoveryStatus(val label: String) {
    EXCELLENT("Excellent"),
    GOOD("Good"),
    MODERATE("Moderate"),
    NEEDS_ATTENTION("Needs Attention"),
    INSUFFICIENT_DATA("Not enough data");

    companion object {
        fun fromRaw(raw: String?): RecoveryStatus =
            entries.firstOrNull { it.name == raw } ?: INSUFFICIENT_DATA
    }
}

enum class MotivationCategory {
    GOOD_SLEEP,
    LOW_SLEEP,
    RECOVERY_EXCELLENT,
    RECOVERY_GOOD,
    RECOVERY_MODERATE,
    RECOVERY_LOW,
    STREAK;

    companion object {
        fun fromRaw(raw: String?): MotivationCategory =
            entries.firstOrNull { it.name == raw } ?: GOOD_SLEEP
    }
}

enum class DeviceSource(val label: String) {
    ANDROID_HEALTH_CONNECT("Android Health Connect"),
    WEAR_OS("Wear OS / Smartwatch"),
    PHONE_USAGE_STATS("Phone Activity Monitor");

    companion object {
        fun fromRaw(raw: String?): DeviceSource =
            entries.firstOrNull { it.name == raw } ?: ANDROID_HEALTH_CONNECT
    }
}

enum class DeviceSyncStatus(val label: String) {
    CONNECTED("Connected"),
    PERMISSION_NEEDED("Permission Needed"),
    DISCONNECTED("Disconnected"),
    UNAVAILABLE("Unavailable");

    companion object {
        fun fromRaw(raw: String?): DeviceSyncStatus =
            entries.firstOrNull { it.name == raw } ?: PERMISSION_NEEDED
    }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Sleeper",
    val email: String? = null,
    val age: Long? = null,
    val preferredBedtimeMinutes: Long = 22L * 60L + 45L,
    val preferredWakeMinutes: Long = 6L * 60L + 45L,
    val sleepGoalMinutes: Long = 8L * 60L,
    val activityLevel: String = ActivityLevel.MODERATE.name,
    val nightWindowStartMinutes: Long = 22L * 60L,
    val nightWindowEndMinutes: Long = 11L * 60L,
    val morningReportNotifEnabled: Boolean = true,
    val bedtimeReminderEnabled: Boolean = true,
    val healthConnectEnabled: Boolean = false,
    val usageAccessEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val baselineRestingHr: Double? = null,
    val baselineHrvMs: Double? = null,
    val streakCount: Long = 0L,
    val personalBestSleepMinutes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "displayName" to displayName.trim().take(80).ifBlank { "Sleeper" },
            "email" to email?.take(120),
            "age" to age?.takeIf { it in 13L..120L },
            "preferredBedtimeMinutes" to preferredBedtimeMinutes.coerceIn(0L, 1439L),
            "preferredWakeMinutes" to preferredWakeMinutes.coerceIn(0L, 1439L),
            "sleepGoalMinutes" to sleepGoalMinutes.coerceIn(240L, 720L),
            "activityLevel" to ActivityLevel.fromRaw(activityLevel).name,
            "nightWindowStartMinutes" to nightWindowStartMinutes.coerceIn(0L, 1439L),
            "nightWindowEndMinutes" to nightWindowEndMinutes.coerceIn(0L, 1439L),
            "morningReportNotifEnabled" to morningReportNotifEnabled,
            "bedtimeReminderEnabled" to bedtimeReminderEnabled,
            "healthConnectEnabled" to healthConnectEnabled,
            "usageAccessEnabled" to usageAccessEnabled,
            "onboardingCompleted" to onboardingCompleted,
            "baselineRestingHr" to baselineRestingHr?.takeIf { it in 30.0..180.0 },
            "baselineHrvMs" to baselineHrvMs?.takeIf { it in 5.0..300.0 },
            "streakCount" to streakCount.coerceIn(0L, 10000L),
            "personalBestSleepMinutes" to personalBestSleepMinutes.coerceIn(0L, 1440L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class GymWorkoutLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val workoutDateKey: String = "",
    val workoutNames: List<String> = emptyList(),
    val exercisesCompleted: List<String> = emptyList(),
    val totalExercisesPlanned: Long = 1L,
    val durationMinutes: Long = 45L,
    val waterIntakeLiters: Double = 0.0,
    val waterTargetLiters: Double = 3.0,
    val recoveryChecklistDone: Long = 0L,
    val motivationMessage: String = "",
    val completedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val safeNames = workoutNames.mapNotNull { it.trim().take(80).takeIf(String::isNotBlank) }.take(8)
            .ifEmpty { listOf("Gym Workout") }
        val safeExercises = exercisesCompleted.mapNotNull { it.trim().take(120).takeIf(String::isNotBlank) }.take(50)
            .ifEmpty { listOf("Completed session") }
        return mapOf(
            "userId" to userId,
            "workoutDateKey" to workoutDateKey,
            "workoutNames" to safeNames,
            "exercisesCompleted" to safeExercises,
            "totalExercisesPlanned" to totalExercisesPlanned.coerceIn(1L, 50L),
            "durationMinutes" to durationMinutes.coerceIn(5L, 360L),
            "waterIntakeLiters" to waterIntakeLiters.coerceIn(0.0, 12.0),
            "waterTargetLiters" to waterTargetLiters.coerceIn(1.5, 10.0),
            "recoveryChecklistDone" to recoveryChecklistDone.coerceIn(0L, 10L),
            "motivationMessage" to motivationMessage.trim().take(500).ifBlank {
                "Great workout completed!"
            },
            "completedAtMs" to completedAtMs.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class SleepSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionDateKey: String = "",
    val lastActivityAtMs: Long = 0L,
    val screenOffAtMs: Long? = null,
    val estimatedRestStartMs: Long = 0L,
    val confirmedRestStartMs: Long? = null,
    val estimatedWakeMs: Long? = null,
    val confirmedWakeMs: Long? = null,
    val totalRestMinutes: Long = 0L,
    val actualSleepMinutes: Long? = null,
    val sleepEfficiencyPercent: Long? = null,
    val deepMinutes: Long? = null,
    val remMinutes: Long? = null,
    val lightMinutes: Long? = null,
    val awakeMinutes: Long? = null,
    val sleepScore: Long = 0L,
    val sleepConsistencyScore: Long = 0L,
    val detectionSource: String = DetectionSource.PHONE_USAGE_EVENTS.name,
    val confidenceLevel: String = ConfidenceLevel.MEDIUM.name,
    val sessionStatus: String = SessionStatus.WAITING_ACTIVITY.name,
    val healthConnectRecordId: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveStartMs: Long
        get() = confirmedRestStartMs ?: estimatedRestStartMs

    val effectiveWakeMs: Long?
        get() = confirmedWakeMs ?: estimatedWakeMs

    val hasMeasuredSleepStages: Boolean
        get() = (deepMinutes ?: 0L) + (remMinutes ?: 0L) + (lightMinutes ?: 0L) > 0L

    val hasVerifiedSleepDuration: Boolean
        get() = actualSleepMinutes != null && actualSleepMinutes > 0L

    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "sessionDateKey" to sessionDateKey,
            "lastActivityAtMs" to lastActivityAtMs.coerceAtLeast(0L),
            "screenOffAtMs" to screenOffAtMs?.takeIf { it >= 0L },
            "estimatedRestStartMs" to estimatedRestStartMs.coerceAtLeast(0L),
            "confirmedRestStartMs" to confirmedRestStartMs?.takeIf { it >= 0L },
            "estimatedWakeMs" to estimatedWakeMs?.takeIf { it >= 0L },
            "confirmedWakeMs" to confirmedWakeMs?.takeIf { it >= 0L },
            "totalRestMinutes" to totalRestMinutes.coerceIn(0L, 1440L),
            "actualSleepMinutes" to actualSleepMinutes?.coerceIn(0L, 1440L),
            "sleepEfficiencyPercent" to sleepEfficiencyPercent?.coerceIn(0L, 100L),
            "deepMinutes" to deepMinutes?.coerceIn(0L, 720L),
            "remMinutes" to remMinutes?.coerceIn(0L, 720L),
            "lightMinutes" to lightMinutes?.coerceIn(0L, 720L),
            "awakeMinutes" to awakeMinutes?.coerceIn(0L, 720L),
            "sleepScore" to sleepScore.coerceIn(0L, 100L),
            "sleepConsistencyScore" to sleepConsistencyScore.coerceIn(0L, 100L),
            "detectionSource" to DetectionSource.fromRaw(detectionSource).name,
            "confidenceLevel" to ConfidenceLevel.fromRaw(confidenceLevel).name,
            "sessionStatus" to SessionStatus.fromRaw(sessionStatus).name,
            "healthConnectRecordId" to healthConnectRecordId?.take(128),
            "notes" to notes?.take(500),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class RecoveryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val measurementDateKey: String = "",
    val sleepSessionId: String? = null,
    val recoveryScore: Long? = null,
    val recoveryStatus: String = RecoveryStatus.INSUFFICIENT_DATA.name,
    val restingHeartRateBpm: Double? = null,
    val hrvRmssdMs: Double? = null,
    val respiratoryRateBrpm: Double? = null,
    val stepsCount: Long? = null,
    val calculationVersion: String = "v1.0",
    val recommendationText: String = "Keep building a consistent sleep schedule.",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "measurementDateKey" to measurementDateKey,
            "sleepSessionId" to sleepSessionId?.take(128),
            "recoveryScore" to recoveryScore?.coerceIn(0L, 100L),
            "recoveryStatus" to RecoveryStatus.fromRaw(recoveryStatus).name,
            "restingHeartRateBpm" to restingHeartRateBpm?.takeIf { it in 30.0..180.0 },
            "hrvRmssdMs" to hrvRmssdMs?.takeIf { it in 5.0..300.0 },
            "respiratoryRateBrpm" to respiratoryRateBrpm?.takeIf { it in 5.0..60.0 },
            "stepsCount" to stepsCount?.coerceIn(0L, 200000L),
            "calculationVersion" to calculationVersion.take(20).ifBlank { "v1.0" },
            "recommendationText" to recommendationText.take(500).ifBlank { "Listen to your body today." },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class MotivationHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val messageId: String = "",
    val category: String = MotivationCategory.GOOD_SLEEP.name,
    val messageText: String = "",
    val sleepSessionId: String? = null,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "messageId" to messageId.take(80),
            "category" to MotivationCategory.fromRaw(category).name,
            "messageText" to messageText.take(500),
            "sleepSessionId" to sleepSessionId?.take(128),
            "dateKey" to dateKey,
            "createdAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class SleepAchievement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val achievementKey: String = "",
    val title: String = "",
    val description: String = "",
    val unlockedDateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        return mapOf(
            "userId" to userId,
            "achievementKey" to achievementKey.take(64),
            "title" to title.take(100),
            "description" to description.take(300),
            "unlockedDateKey" to unlockedDateKey,
            "createdAt" to FieldValue.serverTimestamp()
        )
    }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class ConnectedDevice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceName: String = "",
    val platformSource: String = DeviceSource.ANDROID_HEALTH_CONNECT.name,
    val syncStatus: String = DeviceSyncStatus.PERMISSION_NEEDED.name,
    val lastSyncedAtMs: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "deviceName" to deviceName.take(100),
            "platformSource" to DeviceSource.fromRaw(platformSource).name,
            "syncStatus" to DeviceSyncStatus.fromRaw(syncStatus).name,
            "lastSyncedAtMs" to lastSyncedAtMs?.takeIf { it >= 0L },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}
