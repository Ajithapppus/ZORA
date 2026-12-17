package com.example.worker

import android.content.Context
import android.util.Log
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
import com.example.domain.SmartAlarmCalculator
import com.example.notifications.SomnaNotificationManager
import com.example.tracking.PendingSessionStore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

class SmartAlarmWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val nowMs = System.currentTimeMillis()
            val todayKey = SleepCalculator.dateKeyForEpoch(nowMs)
            if (prefs.getString(KEY_LAST_TRIGGERED_DATE, null) == todayKey) {
                return Result.success()
            }

            val pendingStore = PendingSessionStore(applicationContext)
            val snapshot = runCatching { pendingStore.getSnapshot() }.getOrNull()
            if (snapshot == null || !snapshot.smartAlarmEnabled) {
                return Result.success()
            }

            val user = Firebase.auth.currentUser
            val recommendation = if (user != null) {
                val databaseId = applicationContext.getString(R.string.firestore_database_id)
                val repo = SomnaRepository(FirebaseFirestore.getInstance(databaseId))
                val profile = runCatching { repo.observeUserProfile(user.uid).first() }.getOrNull()
                val sessions = runCatching { repo.observeSleepSessions(user.uid).first() }.getOrDefault(emptyList())
                val recoveries = runCatching { repo.observeRecoveryRecords(user.uid).first() }.getOrDefault(emptyList())
                SmartAlarmCalculator.resolveFromUserData(
                    setAlarmMinutes = snapshot.smartAlarmTargetMinutes,
                    enabled = snapshot.smartAlarmEnabled,
                    profile = profile,
                    latestSession = sessions.firstOrNull(),
                    latestRecovery = recoveries.firstOrNull()
                )
            } else {
                SmartAlarmCalculator.calculateOptimalWakeTime(
                    setAlarmMinutes = snapshot.smartAlarmTargetMinutes,
                    recoveryScore = null,
                    enabled = snapshot.smartAlarmEnabled
                )
            }

            SomnaNotificationManager.createNotificationChannels(applicationContext)
            SomnaNotificationManager.showSmartAlarmNotification(
                context = applicationContext,
                suggestedWakeLabel = recommendation.suggestedWakeLabel,
                setAlarmLabel = recommendation.setAlarmLabel,
                offsetLabel = recommendation.offsetLabel,
                recoveryScore = recommendation.recoveryScore,
                rationale = recommendation.rationale
            )
            prefs.edit().putString(KEY_LAST_TRIGGERED_DATE, todayKey).apply()

            // Re-arm tomorrow's one-shot trigger at the updated optimal wake-up time
            scheduleDaily(
                context = applicationContext,
                targetWakeMinuteOfDay = recommendation.suggestedWakeMinutes,
                enabled = true,
                replaceExisting = true
            )
            Result.success()
        } catch (e: Exception) {
            Log.w(TAG, "Smart alarm worker failed", e)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "SmartAlarmWorker"
        private const val UNIQUE_PERIODIC_WORK_NAME = "orvi_smart_alarm_daily"
        private const val UNIQUE_NEXT_ALARM_WORK_NAME = "orvi_smart_alarm_next_trigger"
        private const val PREFS_NAME = "orvi_smart_alarm_prefs"
        private const val KEY_LAST_TRIGGERED_DATE = "last_triggered_date"

        fun scheduleDaily(
            context: Context,
            targetWakeMinuteOfDay: Long,
            enabled: Boolean = true,
            replaceExisting: Boolean = true
        ) {
            val workManager = WorkManager.getInstance(context)
            if (!enabled) {
                cancelDaily(context)
                return
            }

            val safeMinute = SmartAlarmCalculator.wrapMinuteOfDay(targetWakeMinuteOfDay)
            val delayMs = computeDelayToMinuteOfDay(System.currentTimeMillis(), safeMinute)

            val oneShotRequest = OneTimeWorkRequestBuilder<SmartAlarmWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .build()
            workManager.enqueueUniqueWork(
                UNIQUE_NEXT_ALARM_WORK_NAME,
                if (replaceExisting) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
                oneShotRequest
            )

            val periodicRequest = PeriodicWorkRequestBuilder<SmartAlarmWorker>(24L, TimeUnit.HOURS)
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .build()
            workManager.enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK_NAME,
                if (replaceExisting) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
                periodicRequest
            )
        }

        fun cancelDaily(context: Context) {
            val wm = WorkManager.getInstance(context)
            wm.cancelUniqueWork(UNIQUE_NEXT_ALARM_WORK_NAME)
            wm.cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
        }

        fun clearTriggeredDateForEdit(context: Context) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_LAST_TRIGGERED_DATE)
                .apply()
        }

        fun computeDelayToMinuteOfDay(
            nowMs: Long,
            targetMinuteOfDay: Long
        ): Long {
            val safeTargetMin = SmartAlarmCalculator.wrapMinuteOfDay(targetMinuteOfDay)
            val hour = (safeTargetMin / 60L).toInt().coerceIn(0, 23)
            val minute = (safeTargetMin % 60L).toInt().coerceIn(0, 59)

            val targetCal = Calendar.getInstance().apply {
                timeInMillis = nowMs
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (targetCal.timeInMillis <= nowMs + 5_000L) {
                targetCal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return (targetCal.timeInMillis - nowMs).coerceAtLeast(1_000L)
        }
    }
}
