package com.example

import android.app.Application
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.domain.SleepCalculator
import com.example.notifications.OveruseVoicePlayer
import com.example.notifications.SomnaNotificationManager
import com.example.tracking.AppOveruseMonitorService
import com.example.tracking.NightSleepScannerService
import com.example.tracking.PendingSessionStore
import com.example.tracking.UsageInactivityTracker
import com.example.worker.AppOveruseAlertWorker
import com.example.worker.MorningSleepSummaryWorker
import com.example.worker.NightMonitorWorker
import com.example.worker.SleepWindowReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SomnaApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            val action = intent?.action ?: return
            val nowMs = System.currentTimeMillis()
            val pendingStore = PendingSessionStore(applicationContext)
            val keyguardManager = applicationContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            val powerManager = applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val isInteractiveNow = powerManager?.isInteractive
            val isLockedNow = keyguardManager?.isKeyguardLocked == true

            // Cross-verify live hardware/keyguard state before acting on system broadcast
            when (action) {
                Intent.ACTION_SCREEN_OFF -> if (isInteractiveNow == true) return
                Intent.ACTION_SCREEN_ON -> if (isInteractiveNow == false) return
                Intent.ACTION_USER_PRESENT -> if (isLockedNow) return
                else -> return
            }

            val pendingResult = goAsync()

            appScope.launch {
                try {
                    val snapshot = pendingStore.getSnapshot()
                    when (action) {
                        Intent.ACTION_SCREEN_OFF -> {
                            AppOveruseMonitorService.stop(applicationContext)
                            OveruseVoicePlayer.stopSpeaking()
                            SomnaNotificationManager.cancelAppOverusePopupNotification(applicationContext)
                            val currentMin = SleepCalculator.minutesFromMidnight(nowMs)
                            val inOrNearNight = UsageInactivityTracker.isMinuteInOrNearNightWindow(
                                minuteOfDay = currentMin,
                                nightStartMinutes = snapshot.nightWindowStartMinutes,
                                nightEndMinutes = snapshot.nightWindowEndMinutes
                            )
                            if (snapshot.monitoringEnabled && inOrNearNight) {
                                pendingStore.recordScreenOffIfUnset(nowMs)
                                val startedFgs = NightSleepScannerService.startScanner(applicationContext)
                                if (!startedFgs) {
                                    NightMonitorWorker.enqueueScannerCheck(
                                        context = applicationContext,
                                        delayMinutes = snapshot.minScreenOffMinutes
                                    )
                                }
                            }
                        }
                        Intent.ACTION_USER_PRESENT -> {
                            val closedSleepSession = pendingStore.handleMobileWorkingEvent(
                                activeAtMs = nowMs,
                                enforceNightWindow = true
                            )
                            NightSleepScannerService.stopScanner(
                                context = applicationContext,
                                statusMessage = if (closedSleepSession) {
                                    "Phone unlocked after night sleep • Syncing report"
                                } else {
                                    "Phone unlocked • Scanner paused until screen turns off"
                                }
                            )
                            if (closedSleepSession) {
                                NightMonitorWorker.enqueueImmediateSync(applicationContext)
                            }
                            val effectiveOveruseEnabled = AppOveruseAlertWorker.isEffectiveEnabled(
                                applicationContext,
                                snapshot.appOveruseAlertEnabled
                            )
                            if (effectiveOveruseEnabled &&
                                SomnaNotificationManager.areAppOveruseNotificationsEnabled(applicationContext)
                            ) {
                                AppOveruseMonitorService.start(applicationContext)
                                AppOveruseAlertWorker.schedule(
                                    context = applicationContext,
                                    enabled = true,
                                    replaceExisting = false
                                )
                            } else if (!effectiveOveruseEnabled) {
                                AppOveruseAlertWorker.disableEverywhereSync(applicationContext)
                            }
                        }
                        Intent.ACTION_SCREEN_ON -> {
                            // Keep monitoring when a notification turns the screen on while locked;
                            // only stop on screen-on if the device has no lockscreen (already unlocked).
                            if (!isLockedNow) {
                                val closedSleepSession = pendingStore.handleMobileWorkingEvent(
                                    activeAtMs = nowMs,
                                    enforceNightWindow = true
                                )
                                NightSleepScannerService.stopScanner(
                                    context = applicationContext,
                                    statusMessage = if (closedSleepSession) {
                                        "Phone unlocked after night sleep • Syncing report"
                                    } else {
                                        "Phone unlocked • Scanner paused until screen turns off"
                                    }
                                )
                                if (closedSleepSession) {
                                    NightMonitorWorker.enqueueImmediateSync(applicationContext)
                                }
                                val effectiveOveruseEnabled = AppOveruseAlertWorker.isEffectiveEnabled(
                                    applicationContext,
                                    snapshot.appOveruseAlertEnabled
                                )
                                if (effectiveOveruseEnabled &&
                                    SomnaNotificationManager.areAppOveruseNotificationsEnabled(applicationContext)
                                ) {
                                    AppOveruseMonitorService.start(applicationContext)
                                    AppOveruseAlertWorker.schedule(
                                        context = applicationContext,
                                        enabled = true,
                                        replaceExisting = false
                                    )
                                } else if (!effectiveOveruseEnabled) {
                                    AppOveruseAlertWorker.disableEverywhereSync(applicationContext)
                                }
                            }
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        SomnaNotificationManager.createNotificationChannels(this)
        NightMonitorWorker.schedule(this)
        MorningSleepSummaryWorker.scheduleDaily(this)
        appScope.launch {
            val snap = runCatching { PendingSessionStore(applicationContext).getSnapshot() }.getOrNull()
            SleepWindowReminderWorker.scheduleDaily(
                context = applicationContext,
                nightWindowStartMinutes = snap?.nightWindowStartMinutes
                    ?: UsageInactivityTracker.DEFAULT_NIGHT_START_MINUTES,
                enabled = snap?.preSleepReminderEnabled != false,
                replaceExisting = false
            )
            val effectiveOveruseEnabled = AppOveruseAlertWorker.isEffectiveEnabled(
                applicationContext,
                snap?.appOveruseAlertEnabled == true
            )
            if (!effectiveOveruseEnabled) {
                AppOveruseAlertWorker.disableEverywhereSync(applicationContext)
            } else if (SomnaNotificationManager.areAppOveruseNotificationsEnabled(applicationContext)) {
                AppOveruseAlertWorker.schedule(
                    context = applicationContext,
                    enabled = true,
                    replaceExisting = false
                )
                if (AppOveruseMonitorService.isDeviceUnlockedAndInteractive(applicationContext)) {
                    AppOveruseMonitorService.start(applicationContext)
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            screenStateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }
}
