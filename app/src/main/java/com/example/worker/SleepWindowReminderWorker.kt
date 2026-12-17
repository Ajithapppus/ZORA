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
import com.example.data.remote.SomnaRepository
import com.example.domain.SleepCalculator
import com.example.notifications.SomnaNotificationManager
import com.example.tracking.PendingSessionStore
import com.example.tracking.UsageInactivityTracker
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Daily WorkManager task that sends a gentle wind-down reminder 30 minutes
 * before the user's configured sleep window start time.
 */
class SleepWindowReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!SomnaNotificationManager.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        val pendingStore = PendingSessionStore(applicationContext)
        val pendingSnapshot = pendingStore.getSnapshot()

        val uid = Firebase.auth.currentUser?.uid
        val profile = if (uid != null) {
            runCatching {
                val db = FirebaseFirestore.getInstance(
                    applicationContext.getString(R.string.firestore_database_id)
                )
                SomnaRepository(db).getOrCreateProfile(
                    displayName = Firebase.auth.currentUser?.displayName ?: "Sleeper",
                    email = Firebase.auth.currentUser?.email
                ).getOrNull()
            }.getOrNull()
        } else {
            null
        }

        val reminderEnabled = profile?.bedtimeReminderEnabled ?: pendingSnapshot.preSleepReminderEnabled
        if (!reminderEnabled) {
            return Result.success()
        }

        val configuredStartMinutes = normalizeMinuteOfDay(
            profile?.nightWindowStartMinutes ?: pendingSnapshot.nightWindowStartMinutes
        )
        val nowMs = System.currentTimeMillis()
        val todayKey = SleepCalculator.dateKeyForEpoch(nowMs)
        if (wasNotifiedForDate(applicationContext, todayKey)) {
            return Result.success()
        }

        val thresholdMinutes = pendingSnapshot.minScreenOffMinutes.coerceIn(30L, 360L)
        val windowStartLabel = SleepCalculator.formatMinutesOfDay(configuredStartMinutes)
        val thresholdLabel = SleepCalculator.formatDuration(thresholdMinutes)

        SomnaNotificationManager.showSleepWindowReminderNotification(
            context = applicationContext,
            windowStartLabel = windowStartLabel,
            inactivityThresholdLabel = thresholdLabel
        )
        markNotifiedForDate(applicationContext, todayKey)

        return Result.success()
    }

    companion object {
        const val UNIQUE_SLEEP_REMINDER_WORK_NAME = "orvi_sleep_window_reminder_daily"
        private const val UNIQUE_SLEEP_REMINDER_PRE_WINDOW = "orvi_sleep_window_reminder_upcoming"
        private const val PREFS_NAME = "orvi_sleep_window_reminder_prefs"
        private const val KEY_LAST_NOTIFIED_DATE = "last_sleep_reminder_notified_date"
        const val REMINDER_LEAD_MINUTES = 30L

        fun normalizeMinuteOfDay(minuteOfDay: Long): Long =
            ((minuteOfDay % 1440L) + 1440L) % 1440L

        /**
         * Returns the minute of day (0..1439) that is 30 minutes before [nightWindowStartMinutes],
         * wrapping cleanly across midnight (e.g. 12:15 AM -> 11:45 PM).
         */
        fun computeReminderMinuteOfDay(nightWindowStartMinutes: Long): Long =
            normalizeMinuteOfDay(nightWindowStartMinutes - REMINDER_LEAD_MINUTES)

        fun computeInitialDelayMillis(
            nowMs: Long,
            nightWindowStartMinutes: Long
        ): Long {
            val reminderMinute = computeReminderMinuteOfDay(nightWindowStartMinutes)
            val targetHour = (reminderMinute / 60L).toInt()
            val targetMinute = (reminderMinute % 60L).toInt()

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

        /**
         * If the user updates their sleep window start time so it is less than 24 hours away
         * and the next reminder falls cleanly ahead of `nowMs`, schedules both the recurring
         * 24h periodic task and an exact-delay one-time pre-window check so the very next
         * reminder fires accurately even when WorkManager's periodic flex varies.
         */
        fun scheduleDaily(
            context: Context,
            nightWindowStartMinutes: Long = UsageInactivityTracker.DEFAULT_NIGHT_START_MINUTES,
            enabled: Boolean = true,
            replaceExisting: Boolean = false
        ) {
            val appContext = context.applicationContext
            if (!enabled) {
                cancelDaily(appContext)
                return
            }

            val initialDelayMs = computeInitialDelayMillis(
                nowMs = System.currentTimeMillis(),
                nightWindowStartMinutes = nightWindowStartMinutes
            )

            val periodicRequest = PeriodicWorkRequestBuilder<SleepWindowReminderWorker>(
                24, TimeUnit.HOURS
            )
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .build()

            val policy = if (replaceExisting) {
                ExistingPeriodicWorkPolicy.UPDATE
            } else {
                ExistingPeriodicWorkPolicy.KEEP
            }

            val wm = WorkManager.getInstance(appContext)
            wm.enqueueUniquePeriodicWork(
                UNIQUE_SLEEP_REMINDER_WORK_NAME,
                policy,
                periodicRequest
            )

            if (replaceExisting) {
                // Ensure the upcoming reminder fires reliably at initialDelayMs after custom edits.
                val upcomingRequest = OneTimeWorkRequestBuilder<SleepWindowReminderWorker>()
                    .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                    .build()
                wm.enqueueUniqueWork(
                    UNIQUE_SLEEP_REMINDER_PRE_WINDOW,
                    ExistingWorkPolicy.REPLACE,
                    upcomingRequest
                )
            }
        }

        fun cancelDaily(context: Context) {
            val wm = WorkManager.getInstance(context.applicationContext)
            wm.cancelUniqueWork(UNIQUE_SLEEP_REMINDER_WORK_NAME)
            wm.cancelUniqueWork(UNIQUE_SLEEP_REMINDER_PRE_WINDOW)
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

        fun clearNotifiedDateForEdit(context: Context) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_LAST_NOTIFIED_DATE)
                .apply()
        }
    }
}
