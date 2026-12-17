package com.example.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.tracking.PendingSessionStore
import com.example.tracking.UsageInactivityTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val appCtx = context.applicationContext
            NightMonitorWorker.schedule(appCtx)
            MorningSleepSummaryWorker.scheduleDaily(appCtx)
            WorkManager.getInstance(appCtx).enqueueUniqueWork(
                UNIQUE_BOOT_SYNC_WORK,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<NightMonitorWorker>().build()
            )
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val snap = runCatching { PendingSessionStore(appCtx).getSnapshot() }.getOrNull()
                    SleepWindowReminderWorker.scheduleDaily(
                        context = appCtx,
                        nightWindowStartMinutes = snap?.nightWindowStartMinutes
                            ?: UsageInactivityTracker.DEFAULT_NIGHT_START_MINUTES,
                        enabled = snap?.preSleepReminderEnabled != false,
                        replaceExisting = false
                    )
                    if (snap?.smartAlarmEnabled == true) {
                        val optimalWake = com.example.domain.SmartAlarmCalculator.calculateOptimalWakeTime(
                            setAlarmMinutes = snap.smartAlarmTargetMinutes,
                            recoveryScore = null,
                            enabled = true
                        ).suggestedWakeMinutes
                        SmartAlarmWorker.scheduleDaily(
                            context = appCtx,
                            targetWakeMinuteOfDay = optimalWake,
                            enabled = true,
                            replaceExisting = false
                        )
                    }
                    val effectiveOveruseEnabled = AppOveruseAlertWorker.isEffectiveEnabled(
                        appCtx,
                        snap?.appOveruseAlertEnabled == true
                    )
                    if (!effectiveOveruseEnabled) {
                        AppOveruseAlertWorker.disableEverywhereSync(appCtx)
                    } else if (com.example.notifications.SomnaNotificationManager.areAppOveruseNotificationsEnabled(appCtx)) {
                        AppOveruseAlertWorker.schedule(
                            context = appCtx,
                            enabled = true,
                            replaceExisting = false
                        )
                        if (com.example.tracking.AppOveruseMonitorService.isDeviceUnlockedAndInteractive(appCtx)) {
                            com.example.tracking.AppOveruseMonitorService.start(appCtx)
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private companion object {
        const val UNIQUE_BOOT_SYNC_WORK = "orvi_boot_sync_once"
    }
}
