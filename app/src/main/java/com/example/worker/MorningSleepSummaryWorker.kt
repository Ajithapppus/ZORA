package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.local.SleepGoalPreferences
import com.example.data.local.SleepGoalPreferencesStore
import com.example.data.model.SessionStatus
import com.example.data.model.SleepSession
import com.example.data.remote.SomnaRepository
import com.example.domain.DailySleepScoreInput
import com.example.domain.DailySleepScoreResult
import com.example.domain.SleepCalculator
import com.example.domain.SleepScoreCalculator
import com.example.notifications.SomnaNotificationManager
import com.example.tracking.SleepDetectionCoordinator
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Daily WorkManager task that runs in the morning to summarize the previous night's
 * sleep score and display a notification with a quick action to view insights.
 */
class MorningSleepSummaryWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uid = Firebase.auth.currentUser?.uid ?: return Result.success()
        if (!SomnaNotificationManager.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        val db = FirebaseFirestore.getInstance(
            applicationContext.getString(R.string.firestore_database_id)
        )
        val repository = SomnaRepository(db)
        val profile = repository.getOrCreateProfile(
            displayName = Firebase.auth.currentUser?.displayName ?: "Sleeper",
            email = Firebase.auth.currentUser?.email
        ).getOrNull()

        if (profile?.morningReportNotifEnabled == false) {
            return Result.success()
        }

        val goalPrefs = SleepGoalPreferencesStore(applicationContext).getSnapshot()
        val nowMs = System.currentTimeMillis()
        val todayKey = SleepCalculator.dateKeyForEpoch(nowMs)
        if (wasNotifiedForDate(applicationContext, todayKey)) {
            return Result.success()
        }

        // Refresh overnight sleep data (Health Connect & 3h+ phone inactivity) before summarizing.
        val coordinator = SleepDetectionCoordinator(
            context = applicationContext,
            repository = repository
        )
        runCatching {
            coordinator.runAutomaticDetectionScan(
                profile = profile,
                notifyOnMorningReport = false
            )
        }

        val recentSessions = repository.getRecentSleepSessionsOnce(uid)
        val previousNight = selectPreviousNightSession(recentSessions, nowMs)
            ?: return Result.success()

        val activeGoalMinutes = if (goalPrefs.hasSavedCustomGoal) {
            goalPrefs.targetSleepDurationMinutes
        } else {
            profile?.sleepGoalMinutes ?: goalPrefs.targetSleepDurationMinutes
        }
        val activeBedtimeMinutes = if (goalPrefs.hasSavedCustomGoal) {
            goalPrefs.targetBedtimeMinutes
        } else {
            profile?.preferredBedtimeMinutes ?: goalPrefs.targetBedtimeMinutes
        }

        val effectiveDuration = (previousNight.actualSleepMinutes ?: previousNight.totalRestMinutes)
            .coerceAtLeast(1L)
        val consistency = SleepScoreCalculator.calculateConsistencyScore(
            restStartMs = previousNight.effectiveStartMs,
            preferredBedtimeMinutes = activeBedtimeMinutes,
            recentSessions = recentSessions.filterNot { it.id == previousNight.id }
        )
        val scoreResult = SleepScoreCalculator.calculateDailySleepScore(
            DailySleepScoreInput(
                durationMinutes = effectiveDuration,
                goalMinutes = activeGoalMinutes,
                efficiencyPercent = previousNight.sleepEfficiencyPercent,
                consistencyScore = consistency,
                deepMinutes = previousNight.deepMinutes,
                remMinutes = previousNight.remMinutes,
                lightMinutes = previousNight.lightMinutes
            )
        )

        val effectivePrefs = goalPrefs.copy(
            targetSleepDurationMinutes = activeGoalMinutes,
            targetBedtimeMinutes = activeBedtimeMinutes
        )
        val summaryBody = buildMorningSummaryText(
            sleepScoreResult = scoreResult,
            preferences = effectivePrefs,
            session = previousNight
        )
        val durationLabel = SleepCalculator.formatDuration(effectiveDuration)

        SomnaNotificationManager.showMorningReportNotification(
            context = applicationContext,
            sleepScore = scoreResult.score,
            durationLabel = durationLabel,
            motivationText = summaryBody
        )
        markNotifiedForDate(applicationContext, todayKey)

        return Result.success()
    }

    companion object {
        const val UNIQUE_MORNING_WORK_NAME = "orvi_morning_sleep_summary_daily"
        private const val UNIQUE_MORNING_IMMEDIATE_WORK = "orvi_morning_sleep_summary_now"
        private const val PREFS_NAME = "orvi_morning_summary_prefs"
        private const val KEY_LAST_NOTIFIED_DATE = "last_morning_notified_date"
        const val DEFAULT_MORNING_MINUTE_OF_DAY = 7L * 60L + 30L // 7:30 AM
        private const val PREVIOUS_NIGHT_LOOKBACK_MS = 36L * 3600_000L

        fun scheduleDaily(
            context: Context,
            targetMinuteOfDay: Long = DEFAULT_MORNING_MINUTE_OF_DAY,
            replaceExisting: Boolean = false
        ) {
            val initialDelayMs = computeInitialDelayMillis(
                nowMs = System.currentTimeMillis(),
                targetMinuteOfDay = targetMinuteOfDay
            )
            val request = PeriodicWorkRequestBuilder<MorningSleepSummaryWorker>(
                24, TimeUnit.HOURS
            )
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .build()

            val policy = if (replaceExisting) {
                ExistingPeriodicWorkPolicy.UPDATE
            } else {
                ExistingPeriodicWorkPolicy.KEEP
            }

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_MORNING_WORK_NAME,
                policy,
                request
            )
        }

        fun enqueueImmediateCheck(context: Context) {
            val request = OneTimeWorkRequestBuilder<MorningSleepSummaryWorker>().build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                UNIQUE_MORNING_IMMEDIATE_WORK,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun cancelDaily(context: Context) {
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork(UNIQUE_MORNING_WORK_NAME)
        }

        fun clearHistory(context: Context) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }

        fun markNotifiedForDate(context: Context, dateKey: String) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_NOTIFIED_DATE, dateKey)
                .apply()
        }

        fun wasNotifiedForDate(context: Context, dateKey: String): Boolean {
            val last = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LAST_NOTIFIED_DATE, null)
            return last == dateKey
        }

        fun computeInitialDelayMillis(nowMs: Long, targetMinuteOfDay: Long): Long {
            val normalizedMin = ((targetMinuteOfDay % 1440L) + 1440L) % 1440L
            val targetHour = (normalizedMin / 60L).toInt()
            val targetMinute = (normalizedMin % 60L).toInt()

            val targetCal = Calendar.getInstance().apply {
                timeInMillis = nowMs
                set(Calendar.HOUR_OF_DAY, targetHour)
                set(Calendar.MINUTE, targetMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= nowMs) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            return (targetCal.timeInMillis - nowMs).coerceAtLeast(60_000L)
        }

        fun selectPreviousNightSession(
            sessions: List<SleepSession>,
            nowMs: Long
        ): SleepSession? {
            if (sessions.isEmpty()) return null
            val cutoffMs = nowMs - PREVIOUS_NIGHT_LOOKBACK_MS
            val recent = sessions.filter { session ->
                val anchor = session.effectiveWakeMs ?: session.effectiveStartMs
                anchor in cutoffMs..nowMs
            }
            return recent
                .filter { it.sessionStatus == SessionStatus.COMPLETED.name }
                .maxByOrNull { it.effectiveWakeMs ?: it.effectiveStartMs }
                ?: recent.maxByOrNull { it.effectiveWakeMs ?: it.effectiveStartMs }
        }

        fun buildMorningSummaryText(
            sleepScoreResult: DailySleepScoreResult,
            preferences: SleepGoalPreferences,
            session: SleepSession
        ): String {
            val insight = SleepGoalPreferencesStore.buildPersonalizedInsight(
                preferences = preferences,
                latestSession = session
            )
            return "${sleepScoreResult.tier.label} sleep (${sleepScoreResult.score}/100). $insight"
        }
    }
}
