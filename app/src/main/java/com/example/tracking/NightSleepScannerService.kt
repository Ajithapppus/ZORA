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
import androidx.compose.runtime.Immutable
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.remote.SomnaRepository
import com.example.domain.SleepCalculator
import com.example.notifications.SomnaNotificationManager
import com.example.worker.NightMonitorWorker
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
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

@Immutable
data class NightScannerRuntimeStatus(
    val isRunning: Boolean = false,
    val isDeviceScreenOff: Boolean = false,
    val screenOffStartMs: Long? = null,
    val nightOverlapMs: Long = 0L,
    val thresholdMinutes: Long = UsageInactivityTracker.MIN_SCREEN_OFF_SLEEP_MINUTES,
    val remainingToThresholdMs: Long = UsageInactivityTracker.MIN_SCREEN_OFF_SLEEP_MS,
    val reachedThreshold: Boolean = false,
    val statusMessage: String = "Scanner armed for post-10:00 PM screen-off tracking",
    val lastFinalizedWakeMs: Long? = null
)

/**
 * Foreground background scanner service that monitors post-10:00 PM screen-off periods
 * for the configurable sleep-control threshold (default 1 hour) and immediately closes & evaluates sleep
 * when the user's phone turns back on and becomes active.
 */
class NightSleepScannerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorTickerJob: Job? = null
    private var hasNotifiedThresholdSync = false
    private var receiverRegistered = false

    private val screenEventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val nowMs = System.currentTimeMillis()
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            val isKeyguardLocked = km?.isKeyguardLocked == true
            val isInteractiveNow = pm?.isInteractive
            when (action) {
                Intent.ACTION_SCREEN_OFF -> {
                    if (isInteractiveNow == true) return
                    hasNotifiedThresholdSync = false
                    serviceScope.launch {
                        handleScreenOff(nowMs)
                    }
                }
                Intent.ACTION_USER_PRESENT -> {
                    if (isKeyguardLocked) return
                    serviceScope.launch {
                        handlePhoneUnlocked(nowMs)
                    }
                }
                Intent.ACTION_SCREEN_ON -> {
                    if (isInteractiveNow == false) return
                    if (isKeyguardLocked) {
                        // Notification or lockscreen peek while phone is still locked: remain asleep & keep monitoring!
                        serviceScope.launch {
                            evaluateScannerTick(nowMs)
                        }
                    } else {
                        // Device has no lockscreen at all -> treat direct screen-on as unlocked
                        serviceScope.launch {
                            handlePhoneUnlocked(nowMs)
                        }
                    }
                }
                Intent.ACTION_TIME_TICK -> {
                    serviceScope.launch {
                        evaluateScannerTick(nowMs)
                    }
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_SCANNER) {
            stopScannerCleanly()
            return START_NOT_STICKY
        }

        SomnaNotificationManager.createNotificationChannels(this)
        promoteToForeground("Night Sleep Scanner active • Waiting for screen-off after 10:00 PM")
        registerScreenReceiverIfNeeded()
        startSafetyTicker()

        serviceScope.launch {
            val nowMs = System.currentTimeMillis()
            val tracker = UsageInactivityTracker(applicationContext)
            if (!tracker.isDeviceInteractiveNow()) {
                handleScreenOff(nowMs)
            } else {
                evaluateScannerTick(nowMs)
            }
        }

        return START_STICKY
    }

    private fun registerScreenReceiverIfNeeded() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_TIME_TICK)
        }
        ContextCompat.registerReceiver(
            this,
            screenEventReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true
    }

    private fun startSafetyTicker() {
        if (monitorTickerJob?.isActive == true) return
        monitorTickerJob = serviceScope.launch {
            while (isActive) {
                delay(60_000L)
                evaluateScannerTick(System.currentTimeMillis())
            }
        }
    }

    private suspend fun handleScreenOff(nowMs: Long) {
        val pendingStore = PendingSessionStore(applicationContext)
        val pending = pendingStore.getSnapshot()
        if (!pending.monitoringEnabled) {
            stopScannerCleanly()
            return
        }
        val minOfDay = SleepCalculator.minutesFromMidnight(nowMs)
        val eligibleNight = UsageInactivityTracker.isMinuteInOrNearNightWindow(
            minuteOfDay = minOfDay,
            nightStartMinutes = pending.nightWindowStartMinutes,
            nightEndMinutes = pending.nightWindowEndMinutes
        )
        if (eligibleNight) {
            pendingStore.recordScreenOffIfUnset(nowMs)
        }
        evaluateScannerTick(nowMs)
    }

    private suspend fun evaluateScannerTick(nowMs: Long) {
        val tracker = UsageInactivityTracker(applicationContext)
        val pendingStore = PendingSessionStore(applicationContext)
        val pending = pendingStore.getSnapshot()
        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isKeyguardLocked = km?.isKeyguardLocked == true
        val isScreenOff = !tracker.isDeviceInteractiveNow()
        val nightStart = pending.nightWindowStartMinutes
        val nightEnd = pending.nightWindowEndMinutes
        val thresholdMin = pending.minScreenOffMinutes.coerceIn(30L, 360L)
        val thresholdMs = thresholdMin * 60_000L
        val thresholdLabel = if (thresholdMin % 60L == 0L) "${thresholdMin / 60L}h" else SleepCalculator.formatDuration(thresholdMin)
        val currentMin = SleepCalculator.minutesFromMidnight(nowMs)
        val inOrNearNight = UsageInactivityTracker.isMinuteInOrNearNightWindow(
            minuteOfDay = currentMin,
            nightStartMinutes = nightStart,
            nightEndMinutes = nightEnd
        )

        val offStart = pending.observedScreenOffStartMs
        val isLockscreenNotificationWake = !isScreenOff && isKeyguardLocked && offStart != null
        if ((isScreenOff || isLockscreenNotificationWake) && offStart != null) {
            val eval = UsageInactivityTracker.evaluateNightControlWindow(
                screenOffStartMs = offStart,
                checkNowMs = nowMs,
                nightStartMinutes = nightStart,
                nightEndMinutes = nightEnd,
                minOffDurationMs = thresholdMs
            )
            val statusText = when {
                isLockscreenNotificationWake && eval.reachedOffThreshold -> {
                    "Screen lit (locked) • Still monitoring sleep (${SleepCalculator.formatDuration(eval.nightOverlapMs / 60_000L)})"
                }
                isLockscreenNotificationWake -> {
                    "Notification wake (locked) • Sleep scan continues"
                }
                eval.reachedOffThreshold -> {
                    val startLabel = SleepCalculator.formatTimeOfDay(eval.effectiveNightStartMs ?: offStart)
                    "Sleep Control Active (${SleepCalculator.formatDuration(eval.nightOverlapMs / 60_000L)} since $startLabel)"
                }
                eval.isInNightWindowNow -> {
                    val remMin = (eval.remainingMsToThreshold / 60_000L).coerceAtLeast(1L)
                    "Screen off • ${SleepCalculator.formatDuration(remMin)} left to $thresholdLabel sleep control"
                }
                else -> {
                    "Screen off • Waiting for ${SleepCalculator.formatMinutesOfDay(nightStart)} sleep window"
                }
            }

            _runtimeStatus.value = NightScannerRuntimeStatus(
                isRunning = true,
                isDeviceScreenOff = isScreenOff,
                screenOffStartMs = eval.effectiveNightStartMs ?: offStart,
                nightOverlapMs = eval.nightOverlapMs,
                thresholdMinutes = thresholdMin,
                remainingToThresholdMs = eval.remainingMsToThreshold,
                reachedThreshold = eval.reachedOffThreshold,
                statusMessage = statusText,
                lastFinalizedWakeMs = _runtimeStatus.value.lastFinalizedWakeMs
            )
            updateNotification(statusText)

            if (eval.reachedOffThreshold && !hasNotifiedThresholdSync) {
                hasNotifiedThresholdSync = true
                runCoordinatorScan(notifyMorningReport = false)
            }
        } else {
            val statusText = if (inOrNearNight) {
                "Night Scanner armed (${SleepCalculator.formatMinutesOfDay(nightStart)}+ • $thresholdLabel) • Starts when screen turns off"
            } else {
                "Scanner armed • Activates after ${SleepCalculator.formatMinutesOfDay(nightStart)} ($thresholdLabel off)"
            }
            _runtimeStatus.value = NightScannerRuntimeStatus(
                isRunning = true,
                isDeviceScreenOff = isScreenOff,
                screenOffStartMs = offStart,
                nightOverlapMs = 0L,
                thresholdMinutes = thresholdMin,
                remainingToThresholdMs = thresholdMs,
                reachedThreshold = false,
                statusMessage = statusText,
                lastFinalizedWakeMs = _runtimeStatus.value.lastFinalizedWakeMs
            )
            updateNotification(statusText)
        }
    }

    private suspend fun handlePhoneUnlocked(nowMs: Long) {
        val pendingStore = PendingSessionStore(applicationContext)
        val snapshot = pendingStore.getSnapshot()
        val thresholdMin = snapshot.minScreenOffMinutes.coerceIn(30L, 360L)
        val thresholdLabel = if (thresholdMin % 60L == 0L) "${thresholdMin / 60L}h" else SleepCalculator.formatDuration(thresholdMin)
        val closedSleep = pendingStore.handleMobileWorkingEvent(
            activeAtMs = nowMs,
            enforceNightWindow = true
        )
        hasNotifiedThresholdSync = false

        if (closedSleep) {
            val outcome = runCoordinatorScan(notifyMorningReport = true)
            if (outcome == null) {
                NightMonitorWorker.enqueueImmediateSync(applicationContext)
            }
            _runtimeStatus.value = NightScannerRuntimeStatus(
                isRunning = false,
                isDeviceScreenOff = false,
                screenOffStartMs = null,
                nightOverlapMs = 0L,
                thresholdMinutes = thresholdMin,
                remainingToThresholdMs = thresholdMin * 60_000L,
                reachedThreshold = false,
                statusMessage = outcome?.statusSummary
                    ?: "Phone unlocked after ${thresholdLabel}+ night rest • Scanner stopped",
                lastFinalizedWakeMs = nowMs
            )
        } else {
            _runtimeStatus.value = NightScannerRuntimeStatus(
                isRunning = false,
                isDeviceScreenOff = false,
                screenOffStartMs = null,
                nightOverlapMs = 0L,
                thresholdMinutes = thresholdMin,
                remainingToThresholdMs = thresholdMin * 60_000L,
                reachedThreshold = false,
                statusMessage = "Phone unlocked • Scanner paused until screen turns off",
                lastFinalizedWakeMs = _runtimeStatus.value.lastFinalizedWakeMs
            )
        }
        // Always stop scanner on unlock; it automatically turns back on when screen turns off again
        stopScannerCleanly()
    }

    private suspend fun runCoordinatorScan(notifyMorningReport: Boolean): DetectionSyncOutcome? {
        return try {
            val uid = Firebase.auth.currentUser?.uid ?: return null
            val db = FirebaseFirestore.getInstance(applicationContext.getString(R.string.firestore_database_id))
            val repo = SomnaRepository(db)
            val pendingStore = PendingSessionStore(applicationContext)
            val coordinator = SleepDetectionCoordinator(
                context = applicationContext,
                repository = repo,
                pendingStore = pendingStore
            )
            val profile = repo.getOrCreateProfile(
                displayName = Firebase.auth.currentUser?.displayName ?: "Sleeper",
                email = Firebase.auth.currentUser?.email
            ).getOrNull()
            coordinator.runAutomaticDetectionScan(
                profile = profile,
                notifyOnMorningReport = notifyMorningReport
            )
        } catch (e: Exception) {
            Log.w(TAG, "Coordinator scan inside NightSleepScannerService failed, falling back to WorkManager", e)
            null
        }
    }

    private fun promoteToForeground(statusText: String) {
        val notification = buildNotification(statusText)
        try {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                fgsType
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start NightSleepScannerService in foreground", e)
            stopScannerCleanly()
        }
    }

    private fun updateNotification(statusText: String) {
        if (!SomnaNotificationManager.hasNotificationPermission(this)) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching {
            manager.notify(NOTIFICATION_ID, buildNotification(statusText))
        }
    }

    private fun buildNotification(statusText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(SomnaNotificationManager.EXTRA_NAV_DESTINATION, SomnaNotificationManager.DEST_SLEEP_REPORT)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, NightSleepScannerService::class.java).apply {
            action = ACTION_STOP_SCANNER
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            REQ_STOP_SCANNER,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, SomnaNotificationManager.CHANNEL_NIGHT_SCANNER)
            .setSmallIcon(R.drawable.ic_zora_notification)
            .setContentTitle("ZORA Night Sleep Scanner")
            .setContentText(statusText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(statusText))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_zora_notification,
                getString(R.string.night_scanner_stop),
                stopPendingIntent
            )
            .build()
    }

    private fun stopScannerCleanly() {
        monitorTickerJob?.cancel()
        monitorTickerJob = null
        if (receiverRegistered) {
            runCatching { unregisterReceiver(screenEventReceiver) }
            receiverRegistered = false
        }
        _runtimeStatus.value = _runtimeStatus.value.copy(isRunning = false)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        monitorTickerJob?.cancel()
        if (receiverRegistered) {
            runCatching { unregisterReceiver(screenEventReceiver) }
            receiverRegistered = false
        }
        _runtimeStatus.value = _runtimeStatus.value.copy(isRunning = false)
        serviceScope.cancel()
        super.onDestroy()
    }

    enum class LockscreenScannerAction {
        START_OR_RESUME_SCANNER,
        CONTINUE_LOCKSCREEN_SLEEP,
        STOP_AND_FINALIZE_ON_UNLOCK,
        STOP_ON_EARLY_UNLOCK,
        NO_OP
    }

    companion object {
        private const val TAG = "NightSleepScanner"
        private const val NOTIFICATION_ID = 2055
        private const val REQ_OPEN_APP = 2056
        private const val REQ_STOP_SCANNER = 2057
        private const val ACTION_STOP_SCANNER = "com.example.action.STOP_NIGHT_SCANNER"

        private val _runtimeStatus = MutableStateFlow(NightScannerRuntimeStatus())
        val runtimeStatus: StateFlow<NightScannerRuntimeStatus> = _runtimeStatus.asStateFlow()

        fun evaluateScreenTransition(
            intentAction: String,
            isKeyguardLocked: Boolean,
            monitoringEnabled: Boolean,
            inOrNearNightWindow: Boolean,
            reachedThreshold: Boolean
        ): LockscreenScannerAction {
            return when (intentAction) {
                Intent.ACTION_SCREEN_OFF -> {
                    if (monitoringEnabled && inOrNearNightWindow) {
                        LockscreenScannerAction.START_OR_RESUME_SCANNER
                    } else {
                        LockscreenScannerAction.NO_OP
                    }
                }
                Intent.ACTION_SCREEN_ON -> {
                    if (isKeyguardLocked) {
                        LockscreenScannerAction.CONTINUE_LOCKSCREEN_SLEEP
                    } else if (reachedThreshold) {
                        LockscreenScannerAction.STOP_AND_FINALIZE_ON_UNLOCK
                    } else {
                        LockscreenScannerAction.STOP_ON_EARLY_UNLOCK
                    }
                }
                Intent.ACTION_USER_PRESENT -> {
                    if (reachedThreshold) {
                        LockscreenScannerAction.STOP_AND_FINALIZE_ON_UNLOCK
                    } else {
                        LockscreenScannerAction.STOP_ON_EARLY_UNLOCK
                    }
                }
                else -> LockscreenScannerAction.NO_OP
            }
        }

        fun startScanner(context: Context): Boolean {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, NightSleepScannerService::class.java)
            return try {
                ContextCompat.startForegroundService(appCtx, intent)
                true
            } catch (e: Exception) {
                Log.w(TAG, "Unable to promote NightSleepScannerService: ${e.javaClass.simpleName}")
                false
            }
        }

        fun stopScanner(context: Context, statusMessage: String? = null) {
            val appCtx = context.applicationContext
            runCatching {
                appCtx.stopService(Intent(appCtx, NightSleepScannerService::class.java))
            }
            _runtimeStatus.value = _runtimeStatus.value.copy(
                isRunning = false,
                statusMessage = statusMessage ?: _runtimeStatus.value.statusMessage
            )
        }
    }
}
