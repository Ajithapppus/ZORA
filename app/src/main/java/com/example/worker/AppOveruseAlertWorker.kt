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
import com.example.domain.AppOveruseAlertEngine
import com.example.domain.OveruseAlertConfig
import com.example.domain.OveruseDetectionAlert
import com.example.domain.OveruseRoastTone
import com.example.domain.OveruseVoicePersona
import com.example.domain.SleepCalculator
import com.example.notifications.OveruseVoicePlayer
import com.example.notifications.SomnaNotificationManager
import com.example.tracking.AppUsageAnalyzer
import com.example.tracking.AppUsageWindow
import com.example.tracking.PendingRestState
import com.example.tracking.PendingSessionStore
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

class AppOveruseAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val pendingStore = PendingSessionStore(applicationContext)
            val state = pendingStore.getSnapshot()
            if (!isEffectiveEnabled(applicationContext, state.appOveruseAlertEnabled)) {
                disableEverywhereSync(applicationContext)
                return Result.success()
            }

            if (SomnaNotificationManager.hasNotificationPermission(applicationContext) &&
                SomnaNotificationManager.isOveruseChannelBlockedByUser(applicationContext)
            ) {
                disableEverywhereSync(applicationContext)
                pendingStore.updateOveruseAlertSettings(enabled = false)
                return Result.success()
            }

            if (!SomnaNotificationManager.areAppOveruseNotificationsEnabled(applicationContext)) {
                com.example.tracking.AppOveruseMonitorService.stop(applicationContext)
                OveruseVoicePlayer.stopSpeaking()
                SomnaNotificationManager.cancelAppOverusePopupNotification(applicationContext)
                return Result.success()
            }

            if (!com.example.tracking.AppOveruseMonitorService.isDeviceUnlockedAndInteractive(applicationContext)) {
                com.example.tracking.AppOveruseMonitorService.stop(applicationContext)
                OveruseVoicePlayer.stopSpeaking()
                SomnaNotificationManager.cancelAppOverusePopupNotification(applicationContext)
                return Result.success()
            }

            val config = configFromState(state)
            val nowMs = System.currentTimeMillis()
            val todayKey = SleepCalculator.dateKeyForEpoch(nowMs)

            val analyzer = AppUsageAnalyzer(applicationContext)
            val report = analyzer.analyze(
                window = AppUsageWindow.TODAY,
                nowMs = nowMs,
                nightStartMinutes = state.nightWindowStartMinutes,
                nightEndMinutes = state.nightWindowEndMinutes
            )

            val lastNotifiedMap = readLastNotifiedMap(applicationContext, todayKey)
            val approaching = AppOveruseAlertEngine.findApproachingAlert(
                report = report,
                config = config,
                selfPackageName = applicationContext.packageName,
                lastNotifiedByPkgMs = lastNotifiedMap,
                nowMs = nowMs,
                requireActiveForegroundApp = true
            )
            if (approaching != null) {
                runCatching { OveruseVoicePlayer.prewarmAlertVoice(applicationContext, approaching) }
            }

            val alert = AppOveruseAlertEngine.evaluateOveruse(
                report = report,
                config = config,
                selfPackageName = applicationContext.packageName,
                lastNotifiedByPkgMs = lastNotifiedMap,
                nowMs = nowMs,
                requireActiveForegroundApp = true
            )

            // Re-verify screen is still unlocked, app alerts are still enabled, and notifications are on
            val stillEnabled = isEffectiveEnabled(
                applicationContext,
                pendingStore.getSnapshot().appOveruseAlertEnabled
            )
            if (!stillEnabled ||
                !com.example.tracking.AppOveruseMonitorService.isDeviceUnlockedAndInteractive(applicationContext) ||
                !SomnaNotificationManager.areAppOveruseNotificationsEnabled(applicationContext)
            ) {
                if (!stillEnabled) disableEverywhereSync(applicationContext)
                return Result.success()
            }

            if (alert != null) {
                SomnaNotificationManager.createNotificationChannels(applicationContext)
                SomnaNotificationManager.showAppOverusePopupNotification(
                    context = applicationContext,
                    alert = alert,
                    silentNotificationSound = config.shouldSpeakOnNotification
                )
                if (config.shouldSpeakOnNotification) {
                    OveruseVoicePlayer.speakOveruseAlert(
                        context = applicationContext,
                        alert = alert,
                        respectSilentRinger = true
                    )
                }
                saveLastNotifiedTimestamp(applicationContext, todayKey, alert.packageName, nowMs)
            }

            if (!com.example.tracking.AppOveruseMonitorService.isRunning.value) {
                com.example.tracking.AppOveruseMonitorService.start(applicationContext)
            }

            // Re-arm adaptive 3-minute check ONLY while unlocked and enabled
            enqueueFollowUpCheck(applicationContext, delayMinutes = 3L)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "AppOveruseAlertWorker failed", e)
            if (runAttemptCount < 2) Result.retry() else Result.success()
        }
    }

    companion object {
        private const val TAG = "AppOveruseAlertWorker"
        private const val UNIQUE_PERIODIC_WORK = "orvi_app_overuse_periodic"
        private const val UNIQUE_FOLLOWUP_WORK = "orvi_app_overuse_followup"
        private const val PREFS_NAME = "orvi_app_overuse_prefs"
        private const val KEY_DATE = "last_date_key"
        private const val KEY_HISTORY = "pkg_timestamps_csv"
        private const val KEY_EXPLICIT_STATE = "explicit_enabled_state"
        private const val STATE_ON = "ON"
        private const val STATE_OFF = "OFF"

        fun setExplicitEnabled(context: Context, enabled: Boolean) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_EXPLICIT_STATE, if (enabled) STATE_ON else STATE_OFF)
                .commit()
        }

        fun isExplicitlyDisabled(context: Context): Boolean {
            val raw = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_EXPLICIT_STATE, null)
            return raw == STATE_OFF
        }

        fun isEffectiveEnabled(context: Context, datastoreEnabled: Boolean): Boolean {
            val raw = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_EXPLICIT_STATE, null)
            return when (raw) {
                STATE_OFF -> false
                STATE_ON -> datastoreEnabled
                else -> datastoreEnabled
            }
        }

        fun disableEverywhereSync(context: Context) {
            val appCtx = context.applicationContext
            setExplicitEnabled(appCtx, false)
            cancel(appCtx)
            com.example.tracking.AppOveruseMonitorService.stop(appCtx)
            OveruseVoicePlayer.stopSpeaking()
            SomnaNotificationManager.cancelAppOverusePopupNotification(appCtx)
        }

        fun configFromState(state: PendingRestState): OveruseAlertConfig =
            OveruseAlertConfig(
                enabled = state.appOveruseAlertEnabled,
                thresholdMinutes = state.appOveruseThresholdMinutes,
                cooldownMinutes = state.appOveruseCooldownMinutes,
                monitorAllApps = state.appOveruseMonitorAll,
                selectedPackages = AppOveruseAlertEngine.parseSelectedPackages(
                    state.appOveruseWatchedPackagesSerialized
                ),
                tone = OveruseRoastTone.fromRaw(state.appOveruseTone),
                customMessageTemplate = state.appOveruseCustomMessage,
                voicePersona = OveruseVoicePersona.fromRaw(state.appOveruseVoicePersona),
                speakOnNotification = state.appOveruseSpeakOnNotification
            )

        fun schedule(
            context: Context,
            enabled: Boolean,
            replaceExisting: Boolean = true
        ) {
            val appCtx = context.applicationContext
            val wm = WorkManager.getInstance(appCtx)
            if (!enabled || isExplicitlyDisabled(appCtx)) {
                cancel(appCtx)
                return
            }

            val periodic = PeriodicWorkRequestBuilder<AppOveruseAlertWorker>(
                15L, TimeUnit.MINUTES
            )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 2L, TimeUnit.MINUTES)
                .build()

            wm.enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK,
                if (replaceExisting) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
                periodic
            )

            if (com.example.tracking.AppOveruseMonitorService.isDeviceUnlockedAndInteractive(appCtx)) {
                enqueueFollowUpCheck(appCtx, delayMinutes = 5L)
            }
        }

        fun enqueueFollowUpCheck(context: Context, delayMinutes: Long = 5L) {
            val appCtx = context.applicationContext
            if (isExplicitlyDisabled(appCtx)) return
            if (!com.example.tracking.AppOveruseMonitorService.isDeviceUnlockedAndInteractive(appCtx)) return
            val request = OneTimeWorkRequestBuilder<AppOveruseAlertWorker>()
                .setInitialDelay(delayMinutes.coerceIn(1L, 30L), TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(appCtx).enqueueUniqueWork(
                UNIQUE_FOLLOWUP_WORK,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun cancel(context: Context) {
            val wm = WorkManager.getInstance(context.applicationContext)
            wm.cancelUniqueWork(UNIQUE_PERIODIC_WORK)
            wm.cancelUniqueWork(UNIQUE_FOLLOWUP_WORK)
        }

        fun readLastNotifiedMap(context: Context, todayKey: String): Map<String, Long> {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (prefs.getString(KEY_DATE, null) != todayKey) {
                return emptyMap()
            }
            val raw = prefs.getString(KEY_HISTORY, "").orEmpty()
            if (raw.isBlank()) return emptyMap()
            val result = mutableMapOf<String, Long>()
            raw.split(';').forEach { token ->
                val parts = token.split('=')
                if (parts.size == 2) {
                    val pkg = parts[0].trim()
                    val ts = parts[1].toLongOrNull()
                    if (pkg.isNotEmpty() && ts != null && ts > 0L) {
                        result[pkg] = ts
                    }
                }
            }
            return result
        }

        fun saveLastNotifiedTimestamp(
            context: Context,
            todayKey: String,
            packageName: String,
            timestampMs: Long
        ) {
            val current = readLastNotifiedMap(context, todayKey).toMutableMap()
            current[packageName] = timestampMs
            val serialized = current.entries.joinToString(";") { "${it.key}=${it.value}" }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DATE, todayKey)
                .putString(KEY_HISTORY, serialized)
                .apply()
        }

        fun clearHistory(context: Context) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }
    }
}
