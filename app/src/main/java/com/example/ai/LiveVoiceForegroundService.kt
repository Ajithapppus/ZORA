package com.example.ai

import android.Manifest
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import com.example.notifications.SomnaNotificationManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object LiveVoiceServiceBridge {
    private val _stopRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val stopRequests: SharedFlow<Unit> = _stopRequests.asSharedFlow()

    fun requestStopFromNotification() {
        _stopRequests.tryEmit(Unit)
    }
}

class LiveVoiceForegroundService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_FROM_NOTIFICATION) {
            LiveVoiceServiceBridge.requestStopFromNotification()
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasMic) {
            Log.w(TAG, "Cannot promote microphone foreground service without RECORD_AUDIO permission.")
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        SomnaNotificationManager.createNotificationChannels(this)
        promoteToForeground()
        acquirePartialWakeLock()
        return START_NOT_STICKY
    }

    private fun promoteToForeground() {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, LiveVoiceForegroundService::class.java).apply {
            action = ACTION_STOP_FROM_NOTIFICATION
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            REQ_STOP_VOICE,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, SomnaNotificationManager.CHANNEL_LIVE_VOICE)
            .setSmallIcon(R.drawable.ic_zora_notification)
            .setContentTitle(getString(R.string.live_voice_notif_title))
            .setContentText(getString(R.string.live_voice_notif_body))
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_zora_notification,
                getString(R.string.live_voice_notif_end),
                stopPendingIntent
            )
            .build()

        try {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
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
            Log.e(TAG, "Failed to start Live Voice foreground service", e)
            stopSelfCleanly()
        }
    }

    private fun acquirePartialWakeLock() {
        try {
            if (wakeLock?.isHeld == true) return
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).apply {
                setReferenceCounted(false)
                // Cap at 2 hours for battery safety
                acquire(MAX_WAKE_LOCK_MS)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to acquire partial wake lock", e)
        }
    }

    private fun releasePartialWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    private fun stopSelfCleanly() {
        releasePartialWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releasePartialWakeLock()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "LiveVoiceFGS"
        private const val NOTIFICATION_ID = 2041
        private const val REQ_OPEN_APP = 2042
        private const val REQ_STOP_VOICE = 2043
        private const val ACTION_STOP_FROM_NOTIFICATION = "com.example.action.STOP_LIVE_VOICE"
        private const val WAKE_LOCK_TAG = "ORVI::LiveVoiceWakeLock"
        private const val MAX_WAKE_LOCK_MS = 2L * 60L * 60L * 1000L

        fun start(context: Context) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, LiveVoiceForegroundService::class.java)
            runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }.onFailure { err ->
                Log.w(TAG, "Unable to launch foreground service for Live Voice", err)
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            runCatching {
                appCtx.stopService(Intent(appCtx, LiveVoiceForegroundService::class.java))
            }
        }
    }
}
