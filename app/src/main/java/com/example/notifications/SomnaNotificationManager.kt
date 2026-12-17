package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object SomnaNotificationManager {

    const val CHANNEL_MORNING_REPORTS = "somna_morning_reports"
    const val CHANNEL_BEDTIME_REMINDERS = "somna_bedtime_reminders"
    const val CHANNEL_LIVE_VOICE = "orvi_live_voice_channel"
    const val CHANNEL_NIGHT_SCANNER = "orvi_night_sleep_scanner"
    const val CHANNEL_SMART_ALARM = "orvi_smart_alarm"
    const val CHANNEL_APP_OVERUSE = "orvi_app_overuse_alerts"
    const val CHANNEL_OVERUSE_MONITOR = "orvi_app_overuse_monitor"

    const val EXTRA_NAV_DESTINATION = "orvi_extra_nav_destination"
    const val ACTION_TURN_OFF_OVERUSE_ALERTS = "com.example.action.TURN_OFF_OVERUSE_ALERTS"
    const val DEST_SLEEP_INSIGHTS = "sleep_insights"
    const val DEST_SLEEP_REPORT = "sleep_report"
    const val DEST_SLEEP_SETTINGS = "sleep_settings"
    const val DEST_APP_OVERUSE_POPUP = "app_overuse_popup"

    private val ALLOWED_DESTINATIONS = setOf(
        DEST_SLEEP_INSIGHTS,
        DEST_SLEEP_REPORT,
        DEST_SLEEP_SETTINGS,
        DEST_APP_OVERUSE_POPUP
    )

    fun sanitizeDestination(raw: String?): String? {
        val candidate = raw?.trim()?.take(64) ?: return null
        return candidate.takeIf { it in ALLOWED_DESTINATIONS }
    }

    private const val NOTIF_ID_MORNING_REPORT = 1001
    private const val NOTIF_ID_ACHIEVEMENT = 1002
    private const val NOTIF_ID_SLEEP_WINDOW_REMINDER = 1003
    private const val NOTIF_ID_SMART_ALARM = 1004
    private const val NOTIF_ID_APP_OVERUSE = 1005
    private const val REQ_CODE_OPEN_APP = 100
    private const val REQ_CODE_VIEW_INSIGHTS = 101
    private const val REQ_CODE_SLEEP_REMINDER_HOME = 102
    private const val REQ_CODE_SLEEP_REMINDER_SETTINGS = 103
    private const val REQ_CODE_SMART_ALARM_OPEN = 104
    private const val REQ_CODE_SMART_ALARM_REPORT = 105
    private const val REQ_CODE_APP_OVERUSE_POPUP = 106
    private const val REQ_CODE_APP_OVERUSE_CUSTOMIZE = 107
    private const val REQ_CODE_APP_OVERUSE_TURN_OFF = 108

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val reportsChannel = NotificationChannel(
            CHANNEL_MORNING_REPORTS,
            context.getString(R.string.notif_channel_reports_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_reports_desc)
        }

        val remindersChannel = NotificationChannel(
            CHANNEL_BEDTIME_REMINDERS,
            context.getString(R.string.notif_channel_reminders_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_reminders_desc)
        }

        val liveVoiceChannel = NotificationChannel(
            CHANNEL_LIVE_VOICE,
            context.getString(R.string.notif_channel_live_voice_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_live_voice_desc)
            setShowBadge(false)
        }

        val nightScannerChannel = NotificationChannel(
            CHANNEL_NIGHT_SCANNER,
            context.getString(R.string.notif_channel_night_scanner_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_night_scanner_desc)
            setShowBadge(false)
        }

        val alarmSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val smartAlarmChannel = NotificationChannel(
            CHANNEL_SMART_ALARM,
            context.getString(R.string.notif_channel_smart_alarm_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_smart_alarm_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 400L, 250L, 400L)
            if (alarmSoundUri != null) {
                setSound(
                    alarmSoundUri,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
        }

        val appOveruseChannel = NotificationChannel(
            CHANNEL_APP_OVERUSE,
            context.getString(R.string.notif_channel_app_overuse_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_app_overuse_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 220L, 140L, 220L)
        }

        val overuseMonitorChannel = NotificationChannel(
            CHANNEL_OVERUSE_MONITOR,
            context.getString(R.string.notif_channel_overuse_monitor_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_overuse_monitor_desc)
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }

        manager.createNotificationChannel(reportsChannel)
        manager.createNotificationChannel(remindersChannel)
        manager.createNotificationChannel(liveVoiceChannel)
        manager.createNotificationChannel(nightScannerChannel)
        manager.createNotificationChannel(smartAlarmChannel)
        manager.createNotificationChannel(appOveruseChannel)
        manager.createNotificationChannel(overuseMonitorChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isOveruseChannelBlockedByUser(context: Context): Boolean {
        val nmCompat = NotificationManagerCompat.from(context)
        if (!nmCompat.areNotificationsEnabled()) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val overuseImportance = manager?.getNotificationChannel(CHANNEL_APP_OVERUSE)?.importance
            if (overuseImportance == NotificationManager.IMPORTANCE_NONE) return true
        }
        return false
    }

    fun areAppOveruseNotificationsEnabled(context: Context): Boolean {
        return hasNotificationPermission(context) && !isOveruseChannelBlockedByUser(context)
    }

    fun cancelAppOverusePopupNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIF_ID_APP_OVERUSE)
        }
    }

    fun showMorningReportNotification(
        context: Context,
        sleepScore: Long,
        durationLabel: String,
        motivationText: String
    ) {
        if (!hasNotificationPermission(context)) return

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NAV_DESTINATION, DEST_SLEEP_REPORT)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            REQ_CODE_OPEN_APP,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val insightsIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NAV_DESTINATION, DEST_SLEEP_INSIGHTS)
        }
        val viewInsightsPendingIntent = PendingIntent.getActivity(
            context,
            REQ_CODE_VIEW_INSIGHTS,
            insightsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_MORNING_REPORTS)
            .setSmallIcon(R.drawable.ic_zora_notification)
            .setContentTitle("Good Morning • Sleep Score $sleepScore/100 ($durationLabel)")
            .setContentText(motivationText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(motivationText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_zora_notification,
                context.getString(R.string.notif_action_view_insights),
                viewInsightsPendingIntent
            )
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_MORNING_REPORT, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showSleepWindowReminderNotification(
        context: Context,
        windowStartLabel: String,
        inactivityThresholdLabel: String
    ) {
        if (!hasNotificationPermission(context)) return

        val homeIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val homePendingIntent = PendingIntent.getActivity(
            context,
            REQ_CODE_SLEEP_REMINDER_HOME,
            homeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val settingsIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NAV_DESTINATION, DEST_SLEEP_SETTINGS)
        }
        val adjustWindowPendingIntent = PendingIntent.getActivity(
            context,
            REQ_CODE_SLEEP_REMINDER_SETTINGS,
            settingsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = context.getString(R.string.notif_sleep_window_reminder_title, windowStartLabel)
        val body = context.getString(
            R.string.notif_sleep_window_reminder_body,
            windowStartLabel,
            inactivityThresholdLabel
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_BEDTIME_REMINDERS)
            .setSmallIcon(R.drawable.ic_zora_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(homePendingIntent)
            .addAction(
                R.drawable.ic_zora_notification,
                context.getString(R.string.notif_action_adjust_window),
                adjustWindowPendingIntent
            )
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_SLEEP_WINDOW_REMINDER, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showAchievementNotification(context: Context, title: String, body: String) {
        if (!hasNotificationPermission(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_MORNING_REPORTS)
            .setSmallIcon(R.drawable.ic_zora_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_ACHIEVEMENT, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showSmartAlarmNotification(
        context: Context,
        suggestedWakeLabel: String,
        setAlarmLabel: String,
        offsetLabel: String,
        recoveryScore: Int?,
        rationale: String
    ) {
        if (!hasNotificationPermission(context)) return

        val homeIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val homePendingIntent = PendingIntent.getActivity(
            context,
            REQ_CODE_SMART_ALARM_OPEN,
            homeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val reportIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NAV_DESTINATION, DEST_SLEEP_REPORT)
        }
        val reportPendingIntent = PendingIntent.getActivity(
            context,
            REQ_CODE_SMART_ALARM_REPORT,
            reportIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val recoveryChip = recoveryScore?.let { " • Recovery $it%" } ?: ""
        val title = "ZORA Smart Alarm • $suggestedWakeLabel$recoveryChip"
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val body = "Optimal wake ($offsetLabel before $setAlarmLabel). $rationale"

        val builder = NotificationCompat.Builder(context, CHANNEL_SMART_ALARM)
            .setSmallIcon(R.drawable.ic_zora_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setVibrate(longArrayOf(0L, 400L, 250L, 400L))
            .setContentIntent(homePendingIntent)
            .addAction(
                R.drawable.ic_zora_notification,
                context.getString(R.string.notif_action_view_sleep),
                reportPendingIntent
            )
            .setAutoCancel(true)

        if (alarmUri != null) {
            builder.setSound(alarmUri)
        }

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_SMART_ALARM, builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun showAppOverusePopupNotification(
        context: Context,
        alert: com.example.domain.OveruseDetectionAlert,
        silentNotificationSound: Boolean = false
    ) {
        if (!areAppOveruseNotificationsEnabled(context)) return
        if (!alert.isPreview) {
            if (!com.example.tracking.AppOveruseMonitorService.isDeviceUnlockedAndInteractive(context)) return
            if (!alert.isActiveForegroundApp) return
        }

        val popupIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NAV_DESTINATION, DEST_APP_OVERUSE_POPUP)
        }
        val popupPendingIntent = PendingIntent.getActivity(
            context,
            REQ_CODE_APP_OVERUSE_POPUP,
            popupIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val customizeIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NAV_DESTINATION, DEST_SLEEP_INSIGHTS)
        }
        val customizePendingIntent = PendingIntent.getActivity(
            context,
            REQ_CODE_APP_OVERUSE_CUSTOMIZE,
            customizeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val turnOffIntent = Intent(context, OveruseAlertControlReceiver::class.java).apply {
            action = ACTION_TURN_OFF_OVERUSE_ALERTS
        }
        val turnOffPendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_CODE_APP_OVERUSE_TURN_OFF,
            turnOffIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val voiceBadge = if (alert.voicePersona != com.example.domain.OveruseVoicePersona.SILENT) {
            " • 🔊 ${alert.voicePersona.malayalamTag}"
        } else {
            ""
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_APP_OVERUSE)
            .setSmallIcon(R.drawable.ic_zora_notification)
            .setContentTitle("${alert.headlineMalayalam} • ${alert.appName} (${alert.durationLabel})")
            .setContentText(alert.funnyMessageMalayalam)
            .setSubText("${alert.voicePersona.displayName}$voiceBadge")
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.funnyMessageMalayalam))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(longArrayOf(0L, 220L, 140L, 220L))
            .setSilent(silentNotificationSound)
            .setContentIntent(popupPendingIntent)
            .addAction(
                R.drawable.ic_zora_notification,
                context.getString(R.string.notif_action_customize_limit),
                customizePendingIntent
            )
            .addAction(
                R.drawable.ic_zora_notification,
                context.getString(R.string.notif_action_turn_off_overuse),
                turnOffPendingIntent
            )
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_APP_OVERUSE, builder.build())
        } catch (_: SecurityException) {
        }
    }
}
