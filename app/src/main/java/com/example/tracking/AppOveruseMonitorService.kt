package com.example.tracking

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.AppOveruseAlertEngine
import com.example.domain.SleepCalculator
import com.example.notifications.OveruseVoicePlayer
import com.example.notifications.SomnaNotificationManager
import com.example.worker.AppOveruseAlertWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Lightweight foreground watcher that runs ONLY while App Overuse Alerts are enabled AND the
 * user's mobile screen is unlocked and active. Polls foreground app usage every 30 seconds so
 * funny Malayalam overuse notifications and spoken actor voices fire promptly while the user is
 * spending too much time in another app (e.g., Instagram, YouTube) without waiting on Doze.
 * Stops automatically when the screen turns off or the device locks.
 */
class AppOveruseMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorLoopJob: Job? = null
    private var receiverRegistered = false
    private var lastNotificationStatus: String = ""
    private var lastPrewarmedSignature: String = ""

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    OveruseVoicePlayer.stopSpeaking()
                    SomnaNotificationManager.cancelAppOverusePopupNotification(applicationContext)
                    stopCleanly()
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        SomnaNotificationManager.createNotificationChannels(this)

        if (intent?.action == ACTION_PAUSE_MONITOR) {
            AppOveruseAlertWorker.disableEverywhereSync(applicationContext)
            serviceScope.launch {
                runCatching {
                    PendingSessionStore(applicationContext).updateOveruseAlertSettings(enabled = false)
                }
                stopCleanly()
            }
            return START_NOT_STICKY
        }

        if (!promoteToForeground("Watching mobile apps for overuse alerts")) {
            return START_NOT_STICKY
        }
        if (AppOveruseAlertWorker.isExplicitlyDisabled(applicationContext) ||
            !SomnaNotificationManager.areAppOveruseNotificationsEnabled(applicationContext) ||
            !isDeviceUnlockedAndInteractive(applicationContext)
        ) {
            OveruseVoicePlayer.stopSpeaking()
            SomnaNotificationManager.cancelAppOverusePopupNotification(applicationContext)
            stopCleanly()
            return START_NOT_STICKY
        }
        _isRunning.value = true
        registerScreenOffReceiverIfNeeded()
        startMonitoringLoop()
        return START_NOT_STICKY
    }

    private fun registerScreenOffReceiverIfNeeded() {
        if (receiverRegistered) return
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true
    }

    private fun startMonitoringLoop() {
        if (monitorLoopJob?.isActive == true) return
        monitorLoopJob = serviceScope.launch {
            while (isActive) {
                try {
                    val keepRunning = evaluateTick()
                    if (!keepRunning) {
                        stopCleanly()
                        break
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Overuse monitor tick failed", e)
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private suspend fun evaluateTick(): Boolean {
        val pendingStore = PendingSessionStore(applicationContext)
        val state = pendingStore.getSnapshot()
        if (!AppOveruseAlertWorker.isEffectiveEnabled(applicationContext, state.appOveruseAlertEnabled)) {
            AppOveruseAlertWorker.disableEverywhereSync(applicationContext)
            return false
        }
        if (!isDeviceUnlockedAndInteractive(applicationContext)) {
            OveruseVoicePlayer.stopSpeaking()
            SomnaNotificationManager.cancelAppOverusePopupNotification(applicationContext)
            return false
        }
        if (SomnaNotificationManager.hasNotificationPermission(applicationContext) &&
            SomnaNotificationManager.isOveruseChannelBlockedByUser(applicationContext)
        ) {
            AppOveruseAlertWorker.disableEverywhereSync(applicationContext)
            pendingStore.updateOveruseAlertSettings(enabled = false)
            return false
        }
        if (!SomnaNotificationManager.areAppOveruseNotificationsEnabled(applicationContext)) {
            SomnaNotificationManager.cancelAppOverusePopupNotification(applicationContext)
            return false
        }

        val config = AppOveruseAlertWorker.configFromState(state)
        val thresholdLabel = SleepCalculator.formatDuration(
            AppOveruseAlertEngine.sanitizeThresholdMinutes(config.thresholdMinutes)
        )

        val tracker = UsageInactivityTracker(applicationContext)
        if (!tracker.hasUsageAccessPermission()) {
            updateStatusNotification("Usage Access needed • Tap to grant permission")
            return true
        }

        val nowMs = System.currentTimeMillis()
        val todayKey = SleepCalculator.dateKeyForEpoch(nowMs)
        val analyzer = AppUsageAnalyzer(applicationContext)
        val report = analyzer.analyze(
            window = AppUsageWindow.TODAY,
            nowMs = nowMs,
            nightStartMinutes = state.nightWindowStartMinutes,
            nightEndMinutes = state.nightWindowEndMinutes
        )

        val lastNotifiedMap = AppOveruseAlertWorker.readLastNotifiedMap(applicationContext, todayKey)

        // Pre-warm natural Malayalam audio only when actively using an approaching external app
        val approachingAlert = AppOveruseAlertEngine.findApproachingAlert(
            report = report,
            config = config,
            selfPackageName = applicationContext.packageName,
            lastNotifiedByPkgMs = lastNotifiedMap,
            nowMs = nowMs,
            requireActiveForegroundApp = true
        )
        if (approachingAlert != null) {
            val sig = "${approachingAlert.packageName}|${approachingAlert.voicePersona.name}|${approachingAlert.spokenMalayalamScript.hashCode()}"
            if (sig != lastPrewarmedSignature) {
                lastPrewarmedSignature = sig
                serviceScope.launch {
                    runCatching {
                        OveruseVoicePlayer.prewarmAlertVoice(applicationContext, approachingAlert)
                    }
                }
            }
        }

        val alert = AppOveruseAlertEngine.evaluateOveruse(
            report = report,
            config = config,
            selfPackageName = applicationContext.packageName,
            lastNotifiedByPkgMs = lastNotifiedMap,
            nowMs = nowMs,
            requireActiveForegroundApp = true
        )

        val stillEnabled = AppOveruseAlertWorker.isEffectiveEnabled(
            applicationContext,
            pendingStore.getSnapshot().appOveruseAlertEnabled
        )
        if (!stillEnabled) {
            AppOveruseAlertWorker.disableEverywhereSync(applicationContext)
            return false
        }
        if (!isDeviceUnlockedAndInteractive(applicationContext) ||
            !SomnaNotificationManager.areAppOveruseNotificationsEnabled(applicationContext)
        ) {
            OveruseVoicePlayer.stopSpeaking()
            SomnaNotificationManager.cancelAppOverusePopupNotification(applicationContext)
            return false
        }

        if (alert != null) {
            SomnaNotificationManager.createNotificationChannels(applicationContext)
            SomnaNotificationManager.showAppOverusePopupNotification(
                context = applicationContext,
                alert = alert,
                silentNotificationSound = config.shouldSpeakOnNotification
            )
            AppOveruseAlertWorker.saveLastNotifiedTimestamp(
                context = applicationContext,
                todayKey = todayKey,
                packageName = alert.packageName,
                timestampMs = nowMs
            )
            if (config.shouldSpeakOnNotification) {
                serviceScope.launch {
                    runCatching {
                        OveruseVoicePlayer.speakOveruseAlert(
                            context = applicationContext,
                            alert = alert,
                            respectSilentRinger = true
                        )
                    }
                }
            }
            updateStatusNotification(
                "Alerted ${alert.appName} (${alert.durationLabel}) • Limit $thresholdLabel"
            )
        } else {
            val activeExternal = report.currentForegroundAppExcluding(applicationContext.packageName)
                ?.takeIf { it.packageName !in AppUsageAnalyzer.DEFAULT_EXCLUDED_PACKAGES }
            val topExternal = report.mostUsedAppExcluding(applicationContext.packageName)
                ?.takeIf { it.packageName !in AppUsageAnalyzer.DEFAULT_EXCLUDED_PACKAGES }
            val statusText = when {
                activeExternal != null && topExternal != null && activeExternal.packageName == topExternal.packageName -> {
                    val totalLabel = AppUsageAnalyzer.formatUsageDuration(activeExternal.totalTodayForegroundMs)
                    "Using ${activeExternal.appName} ($totalLabel) • #1 Most Used • Limit $thresholdLabel"
                }
                activeExternal != null && topExternal != null -> {
                    val activeLabel = AppUsageAnalyzer.formatUsageDuration(activeExternal.totalTodayForegroundMs)
                    val topLabel = AppUsageAnalyzer.formatUsageDuration(topExternal.totalForegroundMs)
                    "Using: ${activeExternal.appName} ($activeLabel) • #1: ${topExternal.appName} ($topLabel)"
                }
                activeExternal != null -> {
                    val activeLabel = AppUsageAnalyzer.formatUsageDuration(activeExternal.totalTodayForegroundMs)
                    "Using: ${activeExternal.appName} ($activeLabel) • Limit $thresholdLabel"
                }
                topExternal != null -> {
                    val topLabel = AppUsageAnalyzer.formatUsageDuration(topExternal.totalForegroundMs)
                    "#1 Most Used: ${topExternal.appName} ($topLabel) • Limit $thresholdLabel"
                }
                else -> "Watching active apps • Limit $thresholdLabel (${config.voicePersona.displayName})"
            }
            updateStatusNotification(statusText)
        }

        return true
    }

    private fun promoteToForeground(statusText: String): Boolean {
        return try {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(statusText),
                fgsType
            )
            lastNotificationStatus = statusText
            true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to promote AppOveruseMonitorService to foreground", e)
            _isRunning.value = false
            stopSelf()
            false
        }
    }

    private fun updateStatusNotification(statusText: String) {
        if (statusText == lastNotificationStatus) return
        if (!SomnaNotificationManager.hasNotificationPermission(this)) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        lastNotificationStatus = statusText
        runCatching {
            manager.notify(NOTIFICATION_ID, buildNotification(statusText))
        }
    }

    private fun buildNotification(statusText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(
                SomnaNotificationManager.EXTRA_NAV_DESTINATION,
                SomnaNotificationManager.DEST_SLEEP_INSIGHTS
            )
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_SETTINGS,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = Intent(this, AppOveruseMonitorService::class.java).apply {
            action = ACTION_PAUSE_MONITOR
        }
        val pausePendingIntent = PendingIntent.getService(
            this,
            REQ_PAUSE_MONITOR,
            pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, SomnaNotificationManager.CHANNEL_OVERUSE_MONITOR)
            .setSmallIcon(R.drawable.ic_zora_notification)
            .setContentTitle("ZORA App Overuse Watcher")
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_zora_notification,
                getString(R.string.overuse_monitor_pause),
                pausePendingIntent
            )
            .build()
    }

    private fun stopCleanly() {
        monitorLoopJob?.cancel()
        monitorLoopJob = null
        if (receiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            receiverRegistered = false
        }
        _isRunning.value = false
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        stopSelf()
    }

    override fun onDestroy() {
        monitorLoopJob?.cancel()
        if (receiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            receiverRegistered = false
        }
        _isRunning.value = false
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AppOveruseMonitor"
        private const val NOTIFICATION_ID = 2075
        private const val REQ_OPEN_SETTINGS = 2076
        private const val REQ_PAUSE_MONITOR = 2077
        private const val ACTION_PAUSE_MONITOR = "com.example.action.PAUSE_OVERUSE_MONITOR"
        private const val POLL_INTERVAL_MS = 15_000L

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun isDeviceUnlockedAndInteractive(context: Context): Boolean {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            val interactive = pm?.isInteractive ?: true
            val locked = km?.isKeyguardLocked == true
            return interactive && !locked
        }

        fun start(context: Context): Boolean {
            val appCtx = context.applicationContext
            if (AppOveruseAlertWorker.isExplicitlyDisabled(appCtx)) return false
            if (!SomnaNotificationManager.areAppOveruseNotificationsEnabled(appCtx)) return false
            if (!isDeviceUnlockedAndInteractive(appCtx)) return false
            val intent = Intent(appCtx, AppOveruseMonitorService::class.java)
            return try {
                ContextCompat.startForegroundService(appCtx, intent)
                true
            } catch (e: Exception) {
                Log.w(TAG, "Unable to start AppOveruseMonitorService: ${e.javaClass.simpleName}")
                false
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            runCatching {
                appCtx.stopService(Intent(appCtx, AppOveruseMonitorService::class.java))
            }
            _isRunning.value = false
        }
    }
}
