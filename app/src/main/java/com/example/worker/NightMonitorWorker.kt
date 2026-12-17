package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.remote.SomnaRepository
import com.example.domain.AppOveruseAlertEngine
import com.example.domain.SleepCalculator
import com.example.notifications.OveruseVoicePlayer
import com.example.notifications.SomnaNotificationManager
import com.example.tracking.AppUsageAnalyzer
import com.example.tracking.AppUsageWindow
import com.example.tracking.PendingSessionStore
import com.example.tracking.SleepDetectionCoordinator
import com.example.tracking.SleepSensorActivityMonitor
import com.example.tracking.UsageInactivityTracker
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import java.util.Calendar
import java.util.concurrent.TimeUnit

class NightMonitorWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        Firebase.auth.currentUser?.uid ?: return Result.success()
        return try {
            val db = FirebaseFirestore.getInstance(applicationContext.getString(R.string.firestore_database_id))
            val repository = SomnaRepository(db)
            val pendingStore = PendingSessionStore(applicationContext)
            val pendingBefore = pendingStore.getSnapshot()
            if (!pendingBefore.monitoringEnabled) {
                return Result.success()
            }

            val sensorMonitor = SleepSensorActivityMonitor(applicationContext)
            val sensorSample = sensorMonitor.sampleScreenAndSensors(
                previousStepCount = pendingBefore.lastSensorStepCount,
                previousSampleMs = pendingBefore.lastSensorProbeAtMs.takeIf { it > 0L }
            )

            pendingStore.recordSensorProbe(
                probeAtMs = sensorSample.sampledAtMs,
                screenState = sensorSample.screenState.name,
                rawStepCount = sensorSample.rawStepCounter,
                motionDeltaRms = sensorSample.motionDeltaRms,
                isStationary = sensorSample.isSensorStationary
            )

            val todaySteps = sensorSample.rawStepCounter?.let { rawSteps ->
                val todayKey = SleepCalculator.dateKeyForEpoch(sensorSample.sampledAtMs)
                pendingStore.computeTodaySensorSteps(rawSteps, todayKey)
            }

            val coordinator = SleepDetectionCoordinator(
                context = applicationContext,
                repository = repository,
                pendingStore = pendingStore
            )

            val profileResult = repository.getOrCreateProfile(
                displayName = Firebase.auth.currentUser?.displayName ?: "Sleeper",
                email = Firebase.auth.currentUser?.email
            )
            val profile = profileResult.getOrNull()

            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val isMorningHours = hour in 5..12
            val hasObservedWake = pendingBefore.observedWakeAtMs != null

            coordinator.runAutomaticDetectionScan(
                profile = profile,
                notifyOnMorningReport = isMorningHours || hasObservedWake,
                phoneTodaySteps = todaySteps,
                sensorSample = sensorSample
            )

            val effectiveOveruseEnabled = AppOveruseAlertWorker.isEffectiveEnabled(
                applicationContext,
                pendingBefore.appOveruseAlertEnabled
            )
            if (!effectiveOveruseEnabled) {
                AppOveruseAlertWorker.disableEverywhereSync(applicationContext)
            } else if (SomnaNotificationManager.hasNotificationPermission(applicationContext) &&
                SomnaNotificationManager.isOveruseChannelBlockedByUser(applicationContext)
            ) {
                AppOveruseAlertWorker.disableEverywhereSync(applicationContext)
                pendingStore.updateOveruseAlertSettings(enabled = false)
            } else if (!com.example.tracking.AppOveruseMonitorService.isDeviceUnlockedAndInteractive(applicationContext)) {
                com.example.tracking.AppOveruseMonitorService.stop(applicationContext)
                OveruseVoicePlayer.stopSpeaking()
                SomnaNotificationManager.cancelAppOverusePopupNotification(applicationContext)
            } else if (SomnaNotificationManager.areAppOveruseNotificationsEnabled(applicationContext)) {
                val nowMs = System.currentTimeMillis()
                val todayKey = SleepCalculator.dateKeyForEpoch(nowMs)
                val usageReport = AppUsageAnalyzer(applicationContext).analyze(
                    window = AppUsageWindow.TODAY,
                    nowMs = nowMs,
                    nightStartMinutes = pendingBefore.nightWindowStartMinutes,
                    nightEndMinutes = pendingBefore.nightWindowEndMinutes
                )
                val lastNotified = AppOveruseAlertWorker.readLastNotifiedMap(applicationContext, todayKey)
                val overuseConfig = AppOveruseAlertWorker.configFromState(pendingBefore)
                val overuseAlert = AppOveruseAlertEngine.evaluateOveruse(
                    report = usageReport,
                    config = overuseConfig,
                    selfPackageName = applicationContext.packageName,
                    lastNotifiedByPkgMs = lastNotified,
                    nowMs = nowMs,
                    requireActiveForegroundApp = true
                )
                val stillEnabled = AppOveruseAlertWorker.isEffectiveEnabled(
                    applicationContext,
                    pendingStore.getSnapshot().appOveruseAlertEnabled
                )
                if (overuseAlert != null &&
                    stillEnabled &&
                    com.example.tracking.AppOveruseMonitorService.isDeviceUnlockedAndInteractive(applicationContext) &&
                    SomnaNotificationManager.areAppOveruseNotificationsEnabled(applicationContext)
                ) {
                    SomnaNotificationManager.createNotificationChannels(applicationContext)
                    SomnaNotificationManager.showAppOverusePopupNotification(
                        context = applicationContext,
                        alert = overuseAlert,
                        silentNotificationSound = overuseConfig.shouldSpeakOnNotification
                    )
                    if (overuseConfig.shouldSpeakOnNotification) {
                        OveruseVoicePlayer.speakOveruseAlert(
                            context = applicationContext,
                            alert = overuseAlert,
                            respectSilentRinger = true
                        )
                    }
                    AppOveruseAlertWorker.saveLastNotifiedTimestamp(
                        context = applicationContext,
                        todayKey = todayKey,
                        packageName = overuseAlert.packageName,
                        timestampMs = nowMs
                    )
                }
            }

            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "NightMonitorWorker probe failed: ${e.javaClass.simpleName}")
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val TAG = "NightMonitorWorker"
        private const val UNIQUE_WORK_NAME = "somna_night_monitor_periodic"
        private const val UNIQUE_WAKE_SYNC_WORK = "somna_screen_wake_sync"
        private const val UNIQUE_THRESHOLD_CHECK_WORK = "somna_night_threshold_check"

        fun schedule(context: Context, replaceExisting: Boolean = false) {
            val request = PeriodicWorkRequestBuilder<NightMonitorWorker>(
                15, TimeUnit.MINUTES
            )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
                .build()

            val policy = if (replaceExisting) {
                ExistingPeriodicWorkPolicy.UPDATE
            } else {
                ExistingPeriodicWorkPolicy.KEEP
            }

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                policy,
                request
            )
        }

        fun enqueueImmediateSync(context: Context) {
            val request = OneTimeWorkRequestBuilder<NightMonitorWorker>()
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 2, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                UNIQUE_WAKE_SYNC_WORK,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun enqueueScannerCheck(
            context: Context,
            delayMinutes: Long = UsageInactivityTracker.MIN_SCREEN_OFF_SLEEP_MINUTES
        ) {
            val request = OneTimeWorkRequestBuilder<NightMonitorWorker>()
                .setInitialDelay(delayMinutes.coerceIn(15L, 360L), TimeUnit.MINUTES)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                UNIQUE_THRESHOLD_CHECK_WORK,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun cancel(context: Context) {
            val wm = WorkManager.getInstance(context.applicationContext)
            wm.cancelUniqueWork(UNIQUE_WORK_NAME)
            wm.cancelUniqueWork(UNIQUE_WAKE_SYNC_WORK)
            wm.cancelUniqueWork(UNIQUE_THRESHOLD_CHECK_WORK)
        }
    }
}
