package com.example.tracking

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.DetectionSource
import com.example.data.model.SessionStatus
import com.example.ui.theme.SomnaThemeOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.somnaDataStore by preferencesDataStore(name = "somna_pending_state")

@Immutable
data class PendingRestState(
    val activeSessionId: String = "",
    val sessionDateKey: String = "",
    val lastActivityAtMs: Long = 0L,
    val screenOffAtMs: Long? = null,
    val estimatedRestStartMs: Long = 0L,
    val estimatedWakeMs: Long? = null,
    val observedScreenOffStartMs: Long? = null,
    val observedWakeAtMs: Long? = null,
    val lastCompletedWakeMs: Long = 0L,
    val detectionSource: String = DetectionSource.PHONE_USAGE_EVENTS.name,
    val sessionStatus: String = SessionStatus.WAITING_ACTIVITY.name,
    val monitoringEnabled: Boolean = true,
    val nightWindowStartMinutes: Long = 22L * 60L,
    val nightWindowEndMinutes: Long = 11L * 60L,
    val minScreenOffMinutes: Long = UsageInactivityTracker.MIN_SCREEN_OFF_SLEEP_MINUTES,
    val preSleepReminderEnabled: Boolean = true,
    val nightModeEnabled: Boolean = false,
    val themeOption: String = SomnaThemeOption.CORAL_AMOLED.name,
    val customAccentArgb: Long? = null,
    val lastScanTimestampMs: Long = 0L,
    val dailyStepGoal: Long = 8000L,
    val lastSensorProbeAtMs: Long = 0L,
    val lastSensorStepCount: Long? = null,
    val lastMotionDeltaRms: Double? = null,
    val consecutiveStillProbes: Long = 0L,
    val lastProbeScreenState: String = "",
    val smartAlarmEnabled: Boolean = false,
    val smartAlarmTargetMinutes: Long = 7L * 60L,
    val appOveruseAlertEnabled: Boolean = false,
    val appOveruseThresholdMinutes: Long = com.example.domain.AppOveruseAlertEngine.DEFAULT_THRESHOLD_MINUTES,
    val appOveruseCooldownMinutes: Long = com.example.domain.AppOveruseAlertEngine.DEFAULT_COOLDOWN_MINUTES,
    val appOveruseMonitorAll: Boolean = true,
    val appOveruseWatchedPackagesSerialized: String = com.example.domain.AppOveruseAlertEngine.serializeSelectedPackages(
        com.example.domain.AppOveruseAlertEngine.DEFAULT_WATCHED_PACKAGES
    ),
    val appOveruseTone: String = com.example.domain.OveruseRoastTone.FUNNY_ROAST.name,
    val appOveruseCustomMessage: String = "",
    val appOveruseVoicePersona: String = com.example.domain.OveruseVoicePersona.MASS_HERO_STYLE.name,
    val appOveruseSpeakOnNotification: Boolean = true,
    val clickSoundsEnabled: Boolean = true,
    val scoreBarModel: String = com.example.ui.components.ScoreBarModel.CLASSIC_ARC.name,
    val scoreBarSizeScale: String = com.example.ui.components.ScoreBarSizeScale.BALANCED.name,
    val scoreBarThickness: String = com.example.ui.components.ScoreBarThickness.STANDARD.name,
    val scoreBarColorStyle: String = com.example.ui.components.ScoreBarColorStyle.THEME_DEFAULT.name,
    val scoreBarShowGlow: Boolean = true,
    val scoreBarShowPercentUnit: Boolean = false,
    val scoreBarAnimateMotion: Boolean = true,
    val githubDownloadUrl: String = ""
) {
    fun toScoreBarConfig(): com.example.ui.components.ScoreBarConfig =
        com.example.ui.components.ScoreBarConfig(
            model = com.example.ui.components.ScoreBarModel.fromRaw(scoreBarModel),
            sizeScale = com.example.ui.components.ScoreBarSizeScale.fromRaw(scoreBarSizeScale),
            thickness = com.example.ui.components.ScoreBarThickness.fromRaw(scoreBarThickness),
            colorStyle = com.example.ui.components.ScoreBarColorStyle.fromRaw(scoreBarColorStyle),
            showGlow = scoreBarShowGlow,
            showPercentUnit = scoreBarShowPercentUnit,
            animateMotion = scoreBarAnimateMotion
        )
}

class PendingSessionStore(private val context: Context) {

    private object Keys {
        val ACTIVE_SESSION_ID = stringPreferencesKey("active_session_id")
        val SESSION_DATE_KEY = stringPreferencesKey("session_date_key")
        val LAST_ACTIVITY_MS = longPreferencesKey("last_activity_ms")
        val SCREEN_OFF_MS = longPreferencesKey("screen_off_ms")
        val ESTIMATED_REST_START_MS = longPreferencesKey("estimated_rest_start_ms")
        val ESTIMATED_WAKE_MS = longPreferencesKey("estimated_wake_ms")
        val OBSERVED_SCREEN_OFF_START_MS = longPreferencesKey("observed_screen_off_start_ms")
        val OBSERVED_WAKE_AT_MS = longPreferencesKey("observed_wake_at_ms")
        val LAST_COMPLETED_WAKE_MS = longPreferencesKey("last_completed_wake_ms")
        val DETECTION_SOURCE = stringPreferencesKey("detection_source")
        val SESSION_STATUS = stringPreferencesKey("session_status")
        val MONITORING_ENABLED = booleanPreferencesKey("monitoring_enabled")
        val NIGHT_WINDOW_START_MIN = longPreferencesKey("night_window_start_min")
        val NIGHT_WINDOW_END_MIN = longPreferencesKey("night_window_end_min")
        val MIN_SCREEN_OFF_MINUTES = longPreferencesKey("min_screen_off_minutes")
        val PRE_SLEEP_REMINDER_ENABLED = booleanPreferencesKey("pre_sleep_reminder_enabled")
        val NIGHT_MODE_ENABLED = booleanPreferencesKey("night_mode_enabled")
        val THEME_OPTION = stringPreferencesKey("theme_option")
        val CUSTOM_ACCENT_ARGB = longPreferencesKey("custom_accent_argb")
        val LAST_SCAN_MS = longPreferencesKey("last_scan_ms")
        val DAILY_STEP_GOAL = longPreferencesKey("daily_step_goal")
        val STEP_BASELINE_DATE_KEY = stringPreferencesKey("step_baseline_date_key")
        val STEP_BASELINE_RAW_COUNT = longPreferencesKey("step_baseline_raw_count")
        val LAST_SENSOR_PROBE_AT_MS = longPreferencesKey("last_sensor_probe_at_ms")
        val LAST_SENSOR_STEP_COUNT = longPreferencesKey("last_sensor_step_count")
        val LAST_MOTION_RMS_MILLI = longPreferencesKey("last_motion_rms_milli")
        val CONSECUTIVE_STILL_PROBES = longPreferencesKey("consecutive_still_probes")
        val LAST_PROBE_SCREEN_STATE = stringPreferencesKey("last_probe_screen_state")
        val SMART_ALARM_ENABLED = booleanPreferencesKey("smart_alarm_enabled")
        val SMART_ALARM_TARGET_MINUTES = longPreferencesKey("smart_alarm_target_minutes")
        val APP_OVERUSE_ALERT_ENABLED = booleanPreferencesKey("app_overuse_alert_enabled")
        val APP_OVERUSE_THRESHOLD_MIN = longPreferencesKey("app_overuse_threshold_min")
        val APP_OVERUSE_COOLDOWN_MIN = longPreferencesKey("app_overuse_cooldown_min")
        val APP_OVERUSE_MONITOR_ALL = booleanPreferencesKey("app_overuse_monitor_all")
        val APP_OVERUSE_WATCHED_PACKAGES = stringPreferencesKey("app_overuse_watched_packages")
        val APP_OVERUSE_TONE = stringPreferencesKey("app_overuse_tone")
        val APP_OVERUSE_CUSTOM_MESSAGE = stringPreferencesKey("app_overuse_custom_message")
        val APP_OVERUSE_VOICE_PERSONA = stringPreferencesKey("app_overuse_voice_persona")
        val APP_OVERUSE_SPEAK_ON_NOTIFICATION = booleanPreferencesKey("app_overuse_speak_on_notification")
        val CLICK_SOUNDS_ENABLED = booleanPreferencesKey("click_sounds_enabled")
        val SCORE_BAR_MODEL = stringPreferencesKey("score_bar_model")
        val SCORE_BAR_SIZE_SCALE = stringPreferencesKey("score_bar_size_scale")
        val SCORE_BAR_THICKNESS = stringPreferencesKey("score_bar_thickness")
        val SCORE_BAR_COLOR_STYLE = stringPreferencesKey("score_bar_color_style")
        val SCORE_BAR_SHOW_GLOW = booleanPreferencesKey("score_bar_show_glow")
        val SCORE_BAR_SHOW_PERCENT_UNIT = booleanPreferencesKey("score_bar_show_percent_unit")
        val SCORE_BAR_ANIMATE_MOTION = booleanPreferencesKey("score_bar_animate_motion")
        val GITHUB_DOWNLOAD_URL = stringPreferencesKey("github_download_url")

        fun profileAvatarPathKey(userId: String) =
            stringPreferencesKey("profile_avatar_path_${userId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }}")
    }

    val stateFlow: Flow<PendingRestState> = context.somnaDataStore.data.map { prefs ->
        val screenOffRaw = prefs[Keys.SCREEN_OFF_MS] ?: -1L
        val wakeRaw = prefs[Keys.ESTIMATED_WAKE_MS] ?: -1L
        val observedOffRaw = prefs[Keys.OBSERVED_SCREEN_OFF_START_MS] ?: -1L
        val observedWakeRaw = prefs[Keys.OBSERVED_WAKE_AT_MS] ?: -1L
        PendingRestState(
            activeSessionId = prefs[Keys.ACTIVE_SESSION_ID] ?: "",
            sessionDateKey = prefs[Keys.SESSION_DATE_KEY] ?: "",
            lastActivityAtMs = prefs[Keys.LAST_ACTIVITY_MS] ?: 0L,
            screenOffAtMs = screenOffRaw.takeIf { it > 0L },
            estimatedRestStartMs = prefs[Keys.ESTIMATED_REST_START_MS] ?: 0L,
            estimatedWakeMs = wakeRaw.takeIf { it > 0L },
            observedScreenOffStartMs = observedOffRaw.takeIf { it > 0L },
            observedWakeAtMs = observedWakeRaw.takeIf { it > 0L },
            lastCompletedWakeMs = prefs[Keys.LAST_COMPLETED_WAKE_MS] ?: 0L,
            detectionSource = prefs[Keys.DETECTION_SOURCE] ?: DetectionSource.PHONE_USAGE_EVENTS.name,
            sessionStatus = prefs[Keys.SESSION_STATUS] ?: SessionStatus.WAITING_ACTIVITY.name,
            monitoringEnabled = prefs[Keys.MONITORING_ENABLED] ?: true,
            nightWindowStartMinutes = prefs[Keys.NIGHT_WINDOW_START_MIN] ?: (22L * 60L),
            nightWindowEndMinutes = prefs[Keys.NIGHT_WINDOW_END_MIN] ?: (11L * 60L),
            minScreenOffMinutes = (prefs[Keys.MIN_SCREEN_OFF_MINUTES]
                ?: UsageInactivityTracker.MIN_SCREEN_OFF_SLEEP_MINUTES).coerceIn(30L, 360L),
            preSleepReminderEnabled = prefs[Keys.PRE_SLEEP_REMINDER_ENABLED] ?: true,
            nightModeEnabled = prefs[Keys.NIGHT_MODE_ENABLED] ?: false,
            themeOption = SomnaThemeOption.fromRaw(prefs[Keys.THEME_OPTION]).name,
            customAccentArgb = prefs[Keys.CUSTOM_ACCENT_ARGB]?.takeIf { it != -1L },
            lastScanTimestampMs = prefs[Keys.LAST_SCAN_MS] ?: 0L,
            dailyStepGoal = (prefs[Keys.DAILY_STEP_GOAL] ?: 8000L).coerceIn(2000L, 30000L),
            lastSensorProbeAtMs = prefs[Keys.LAST_SENSOR_PROBE_AT_MS] ?: 0L,
            lastSensorStepCount = (prefs[Keys.LAST_SENSOR_STEP_COUNT] ?: -1L).takeIf { it >= 0L },
            lastMotionDeltaRms = (prefs[Keys.LAST_MOTION_RMS_MILLI] ?: -1L).takeIf { it >= 0L }?.div(1000.0),
            consecutiveStillProbes = (prefs[Keys.CONSECUTIVE_STILL_PROBES] ?: 0L).coerceAtLeast(0L),
            lastProbeScreenState = prefs[Keys.LAST_PROBE_SCREEN_STATE] ?: "",
            smartAlarmEnabled = prefs[Keys.SMART_ALARM_ENABLED] ?: false,
            smartAlarmTargetMinutes = ((prefs[Keys.SMART_ALARM_TARGET_MINUTES] ?: (7L * 60L)) % 1440L + 1440L) % 1440L,
            appOveruseAlertEnabled = prefs[Keys.APP_OVERUSE_ALERT_ENABLED] ?: false,
            appOveruseThresholdMinutes = com.example.domain.AppOveruseAlertEngine.sanitizeThresholdMinutes(
                prefs[Keys.APP_OVERUSE_THRESHOLD_MIN] ?: com.example.domain.AppOveruseAlertEngine.DEFAULT_THRESHOLD_MINUTES
            ),
            appOveruseCooldownMinutes = com.example.domain.AppOveruseAlertEngine.sanitizeCooldownMinutes(
                prefs[Keys.APP_OVERUSE_COOLDOWN_MIN] ?: com.example.domain.AppOveruseAlertEngine.DEFAULT_COOLDOWN_MINUTES
            ),
            appOveruseMonitorAll = prefs[Keys.APP_OVERUSE_MONITOR_ALL] ?: true,
            appOveruseWatchedPackagesSerialized = prefs[Keys.APP_OVERUSE_WATCHED_PACKAGES]
                ?: com.example.domain.AppOveruseAlertEngine.serializeSelectedPackages(
                    com.example.domain.AppOveruseAlertEngine.DEFAULT_WATCHED_PACKAGES
                ),
            appOveruseTone = com.example.domain.OveruseRoastTone.fromRaw(prefs[Keys.APP_OVERUSE_TONE]).name,
            appOveruseCustomMessage = prefs[Keys.APP_OVERUSE_CUSTOM_MESSAGE] ?: "",
            appOveruseVoicePersona = com.example.domain.OveruseVoicePersona.fromRaw(prefs[Keys.APP_OVERUSE_VOICE_PERSONA]).name,
            appOveruseSpeakOnNotification = prefs[Keys.APP_OVERUSE_SPEAK_ON_NOTIFICATION] ?: true,
            clickSoundsEnabled = prefs[Keys.CLICK_SOUNDS_ENABLED] ?: true,
            scoreBarModel = com.example.ui.components.ScoreBarModel.fromRaw(prefs[Keys.SCORE_BAR_MODEL]).name,
            scoreBarSizeScale = com.example.ui.components.ScoreBarSizeScale.fromRaw(prefs[Keys.SCORE_BAR_SIZE_SCALE]).name,
            scoreBarThickness = com.example.ui.components.ScoreBarThickness.fromRaw(prefs[Keys.SCORE_BAR_THICKNESS]).name,
            scoreBarColorStyle = com.example.ui.components.ScoreBarColorStyle.fromRaw(prefs[Keys.SCORE_BAR_COLOR_STYLE]).name,
            scoreBarShowGlow = prefs[Keys.SCORE_BAR_SHOW_GLOW] ?: true,
            scoreBarShowPercentUnit = prefs[Keys.SCORE_BAR_SHOW_PERCENT_UNIT] ?: false,
            scoreBarAnimateMotion = prefs[Keys.SCORE_BAR_ANIMATE_MOTION] ?: true,
            githubDownloadUrl = com.example.domain.AppApkDistributor
                .normalizeGithubReleaseUrl(prefs[Keys.GITHUB_DOWNLOAD_URL].orEmpty())
                .orEmpty()
        )
    }

    suspend fun getSnapshot(): PendingRestState = stateFlow.first()

    suspend fun savePendingState(state: PendingRestState) {
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_SESSION_ID] = state.activeSessionId
            prefs[Keys.SESSION_DATE_KEY] = state.sessionDateKey
            prefs[Keys.LAST_ACTIVITY_MS] = state.lastActivityAtMs
            prefs[Keys.SCREEN_OFF_MS] = state.screenOffAtMs ?: -1L
            prefs[Keys.ESTIMATED_REST_START_MS] = state.estimatedRestStartMs
            prefs[Keys.ESTIMATED_WAKE_MS] = state.estimatedWakeMs ?: -1L
            prefs[Keys.OBSERVED_SCREEN_OFF_START_MS] = state.observedScreenOffStartMs ?: -1L
            prefs[Keys.OBSERVED_WAKE_AT_MS] = state.observedWakeAtMs ?: -1L
            prefs[Keys.LAST_COMPLETED_WAKE_MS] = state.lastCompletedWakeMs
            prefs[Keys.DETECTION_SOURCE] = state.detectionSource
            prefs[Keys.SESSION_STATUS] = state.sessionStatus
            prefs[Keys.MONITORING_ENABLED] = state.monitoringEnabled
            prefs[Keys.NIGHT_WINDOW_START_MIN] = state.nightWindowStartMinutes
            prefs[Keys.NIGHT_WINDOW_END_MIN] = state.nightWindowEndMinutes
            prefs[Keys.MIN_SCREEN_OFF_MINUTES] = state.minScreenOffMinutes.coerceIn(30L, 360L)
            prefs[Keys.PRE_SLEEP_REMINDER_ENABLED] = state.preSleepReminderEnabled
            prefs[Keys.NIGHT_MODE_ENABLED] = state.nightModeEnabled
            prefs[Keys.THEME_OPTION] = SomnaThemeOption.fromRaw(state.themeOption).name
            prefs[Keys.CUSTOM_ACCENT_ARGB] = state.customAccentArgb ?: -1L
            prefs[Keys.LAST_SCAN_MS] = state.lastScanTimestampMs
            prefs[Keys.SMART_ALARM_ENABLED] = state.smartAlarmEnabled
            prefs[Keys.SMART_ALARM_TARGET_MINUTES] = ((state.smartAlarmTargetMinutes % 1440L) + 1440L) % 1440L
            prefs[Keys.APP_OVERUSE_ALERT_ENABLED] = state.appOveruseAlertEnabled
            prefs[Keys.APP_OVERUSE_THRESHOLD_MIN] = com.example.domain.AppOveruseAlertEngine.sanitizeThresholdMinutes(state.appOveruseThresholdMinutes)
            prefs[Keys.APP_OVERUSE_COOLDOWN_MIN] = com.example.domain.AppOveruseAlertEngine.sanitizeCooldownMinutes(state.appOveruseCooldownMinutes)
            prefs[Keys.APP_OVERUSE_MONITOR_ALL] = state.appOveruseMonitorAll
            prefs[Keys.APP_OVERUSE_WATCHED_PACKAGES] = state.appOveruseWatchedPackagesSerialized
            prefs[Keys.APP_OVERUSE_TONE] = com.example.domain.OveruseRoastTone.fromRaw(state.appOveruseTone).name
            prefs[Keys.APP_OVERUSE_CUSTOM_MESSAGE] = com.example.domain.AppOveruseAlertEngine.sanitizeCustomMessage(state.appOveruseCustomMessage)
            prefs[Keys.APP_OVERUSE_VOICE_PERSONA] = com.example.domain.OveruseVoicePersona.fromRaw(state.appOveruseVoicePersona).name
            prefs[Keys.APP_OVERUSE_SPEAK_ON_NOTIFICATION] = state.appOveruseSpeakOnNotification
            prefs[Keys.CLICK_SOUNDS_ENABLED] = state.clickSoundsEnabled
            prefs[Keys.SCORE_BAR_MODEL] = com.example.ui.components.ScoreBarModel.fromRaw(state.scoreBarModel).name
            prefs[Keys.SCORE_BAR_SIZE_SCALE] = com.example.ui.components.ScoreBarSizeScale.fromRaw(state.scoreBarSizeScale).name
            prefs[Keys.SCORE_BAR_THICKNESS] = com.example.ui.components.ScoreBarThickness.fromRaw(state.scoreBarThickness).name
            prefs[Keys.SCORE_BAR_COLOR_STYLE] = com.example.ui.components.ScoreBarColorStyle.fromRaw(state.scoreBarColorStyle).name
            prefs[Keys.SCORE_BAR_SHOW_GLOW] = state.scoreBarShowGlow
            prefs[Keys.SCORE_BAR_SHOW_PERCENT_UNIT] = state.scoreBarShowPercentUnit
            prefs[Keys.SCORE_BAR_ANIMATE_MOTION] = state.scoreBarAnimateMotion
            prefs[Keys.GITHUB_DOWNLOAD_URL] = com.example.domain.AppApkDistributor
                .normalizeGithubReleaseUrl(state.githubDownloadUrl)
                .orEmpty()
        }
    }

    suspend fun setSmartAlarmSettings(enabled: Boolean, targetMinutes: Long) {
        val safeTarget = ((targetMinutes % 1440L) + 1440L) % 1440L
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.SMART_ALARM_ENABLED] = enabled
            prefs[Keys.SMART_ALARM_TARGET_MINUTES] = safeTarget
        }
    }

    suspend fun updateOveruseAlertSettings(
        enabled: Boolean? = null,
        thresholdMinutes: Long? = null,
        cooldownMinutes: Long? = null,
        monitorAllApps: Boolean? = null,
        selectedPackages: Set<String>? = null,
        tone: com.example.domain.OveruseRoastTone? = null,
        customMessageTemplate: String? = null,
        voicePersona: com.example.domain.OveruseVoicePersona? = null,
        speakOnNotification: Boolean? = null
    ) {
        context.somnaDataStore.edit { prefs ->
            if (enabled != null) prefs[Keys.APP_OVERUSE_ALERT_ENABLED] = enabled
            if (thresholdMinutes != null) {
                prefs[Keys.APP_OVERUSE_THRESHOLD_MIN] =
                    com.example.domain.AppOveruseAlertEngine.sanitizeThresholdMinutes(thresholdMinutes)
            }
            if (cooldownMinutes != null) {
                prefs[Keys.APP_OVERUSE_COOLDOWN_MIN] =
                    com.example.domain.AppOveruseAlertEngine.sanitizeCooldownMinutes(cooldownMinutes)
            }
            if (monitorAllApps != null) prefs[Keys.APP_OVERUSE_MONITOR_ALL] = monitorAllApps
            if (selectedPackages != null) {
                prefs[Keys.APP_OVERUSE_WATCHED_PACKAGES] =
                    com.example.domain.AppOveruseAlertEngine.serializeSelectedPackages(selectedPackages)
            }
            if (tone != null) prefs[Keys.APP_OVERUSE_TONE] = tone.name
            if (customMessageTemplate != null) {
                prefs[Keys.APP_OVERUSE_CUSTOM_MESSAGE] =
                    com.example.domain.AppOveruseAlertEngine.sanitizeCustomMessage(customMessageTemplate)
            }
            if (voicePersona != null) prefs[Keys.APP_OVERUSE_VOICE_PERSONA] = voicePersona.name
            if (speakOnNotification != null) prefs[Keys.APP_OVERUSE_SPEAK_ON_NOTIFICATION] = speakOnNotification
        }
    }

    suspend fun setMinScreenOffMinutes(minutes: Long) {
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.MIN_SCREEN_OFF_MINUTES] = minutes.coerceIn(30L, 360L)
        }
    }

    suspend fun setPreSleepReminderEnabled(enabled: Boolean) {
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.PRE_SLEEP_REMINDER_ENABLED] = enabled
        }
    }

    suspend fun setNightModeEnabled(enabled: Boolean) {
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.NIGHT_MODE_ENABLED] = enabled
        }
    }

    suspend fun setClickSoundsEnabled(enabled: Boolean) {
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.CLICK_SOUNDS_ENABLED] = enabled
        }
    }

    suspend fun setScoreBarModel(model: com.example.ui.components.ScoreBarModel) {
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.SCORE_BAR_MODEL] = model.name
        }
    }

    suspend fun setScoreBarConfig(config: com.example.ui.components.ScoreBarConfig) {
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.SCORE_BAR_MODEL] = config.model.name
            prefs[Keys.SCORE_BAR_SIZE_SCALE] = config.sizeScale.name
            prefs[Keys.SCORE_BAR_THICKNESS] = config.thickness.name
            prefs[Keys.SCORE_BAR_COLOR_STYLE] = config.colorStyle.name
            prefs[Keys.SCORE_BAR_SHOW_GLOW] = config.showGlow
            prefs[Keys.SCORE_BAR_SHOW_PERCENT_UNIT] = config.showPercentUnit
            prefs[Keys.SCORE_BAR_ANIMATE_MOTION] = config.animateMotion
        }
    }

    suspend fun setGithubDownloadUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            context.somnaDataStore.edit { prefs ->
                prefs[Keys.GITHUB_DOWNLOAD_URL] = ""
            }
            return true
        }
        val normalized = com.example.domain.AppApkDistributor.normalizeGithubReleaseUrl(trimmed)
            ?: return false
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.GITHUB_DOWNLOAD_URL] = normalized
        }
        return true
    }

    suspend fun setThemeOption(option: SomnaThemeOption, disableNightMode: Boolean = true) {
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.THEME_OPTION] = option.name
            if (disableNightMode) {
                prefs[Keys.NIGHT_MODE_ENABLED] = false
            }
        }
    }

    suspend fun setCustomAccentArgb(argb: Long?, disableNightMode: Boolean = true) {
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_ACCENT_ARGB] = argb ?: -1L
            if (disableNightMode && argb != null) {
                prefs[Keys.NIGHT_MODE_ENABLED] = false
            }
        }
    }

    fun observeProfileAvatarPath(userId: String): Flow<String?> {
        val key = Keys.profileAvatarPathKey(userId)
        return context.somnaDataStore.data.map { prefs ->
            prefs[key]?.takeIf { it.isNotBlank() }
        }
    }

    suspend fun setProfileAvatarPath(userId: String, path: String?) {
        val key = Keys.profileAvatarPathKey(userId)
        context.somnaDataStore.edit { prefs ->
            if (path.isNullOrBlank()) {
                prefs.remove(key)
            } else {
                prefs[key] = path
            }
        }
    }

    suspend fun updateSleepControlSettings(
        nightWindowStartMinutes: Long,
        nightWindowEndMinutes: Long,
        minScreenOffMinutes: Long,
        monitoringEnabled: Boolean,
        preSleepReminderEnabled: Boolean? = null
    ) {
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.NIGHT_WINDOW_START_MIN] = ((nightWindowStartMinutes % 1440L) + 1440L) % 1440L
            prefs[Keys.NIGHT_WINDOW_END_MIN] = ((nightWindowEndMinutes % 1440L) + 1440L) % 1440L
            prefs[Keys.MIN_SCREEN_OFF_MINUTES] = minScreenOffMinutes.coerceIn(30L, 360L)
            prefs[Keys.MONITORING_ENABLED] = monitoringEnabled
            if (preSleepReminderEnabled != null) {
                prefs[Keys.PRE_SLEEP_REMINDER_ENABLED] = preSleepReminderEnabled
            }
        }
    }

    suspend fun recordScreenOffIfUnset(offAtMs: Long) {
        context.somnaDataStore.edit { prefs ->
            val currentOff = prefs[Keys.OBSERVED_SCREEN_OFF_START_MS] ?: -1L
            val pendingWake = prefs[Keys.OBSERVED_WAKE_AT_MS] ?: -1L
            val lastCompleted = prefs[Keys.LAST_COMPLETED_WAKE_MS] ?: 0L
            // Do not overwrite an active >=3h screen-off waiting for wake finalization,
            // and only start fresh if no unresolved wake is pending.
            if (currentOff <= 0L && pendingWake <= 0L && offAtMs >= lastCompleted) {
                prefs[Keys.OBSERVED_SCREEN_OFF_START_MS] = offAtMs
                prefs[Keys.SCREEN_OFF_MS] = offAtMs
            }
        }
    }

    suspend fun clearObservedScreenOffCandidate() {
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.OBSERVED_SCREEN_OFF_START_MS] = -1L
            prefs[Keys.OBSERVED_WAKE_AT_MS] = -1L
            prefs[Keys.CONSECUTIVE_STILL_PROBES] = 0L
            if ((prefs[Keys.ESTIMATED_REST_START_MS] ?: 0L) <= 0L) {
                prefs[Keys.SCREEN_OFF_MS] = -1L
            }
        }
    }

    suspend fun recordSensorProbe(
        probeAtMs: Long,
        screenState: String,
        rawStepCount: Long?,
        motionDeltaRms: Double?,
        isStationary: Boolean
    ): Long {
        var updatedConsecutive = 0L
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.LAST_SENSOR_PROBE_AT_MS] = probeAtMs
            prefs[Keys.LAST_PROBE_SCREEN_STATE] = screenState
            if (rawStepCount != null && rawStepCount >= 0L) {
                prefs[Keys.LAST_SENSOR_STEP_COUNT] = rawStepCount
            }
            prefs[Keys.LAST_MOTION_RMS_MILLI] = motionDeltaRms
                ?.let { (it * 1000.0).toLong().coerceAtLeast(0L) }
                ?: -1L
            val currentStreak = (prefs[Keys.CONSECUTIVE_STILL_PROBES] ?: 0L).coerceAtLeast(0L)
            updatedConsecutive = if (isStationary && screenState != ScreenStateKind.UNLOCKED_ACTIVE.name) {
                currentStreak + 1L
            } else {
                0L
            }
            prefs[Keys.CONSECUTIVE_STILL_PROBES] = updatedConsecutive
        }
        return updatedConsecutive
    }

    /**
     * Called when the mobile becomes active/unlocked again.
     * Returns true if a >= minOffDurationMs screen-off period just ended and is ready to close.
     */
    suspend fun handleMobileWorkingEvent(
        activeAtMs: Long,
        minSleepDurationMs: Long? = null,
        enforceNightWindow: Boolean = true
    ): Boolean {
        var closedSleepSession = false
        context.somnaDataStore.edit { prefs ->
            val currentOff = prefs[Keys.OBSERVED_SCREEN_OFF_START_MS] ?: -1L
            val nightStart = prefs[Keys.NIGHT_WINDOW_START_MIN] ?: (22L * 60L)
            val nightEnd = prefs[Keys.NIGHT_WINDOW_END_MIN] ?: (11L * 60L)
            val thresholdMs = minSleepDurationMs ?: ((prefs[Keys.MIN_SCREEN_OFF_MINUTES]
                ?: UsageInactivityTracker.MIN_SCREEN_OFF_SLEEP_MINUTES).coerceIn(30L, 360L) * 60_000L)
            if (currentOff > 0L) {
                val evaluation = UsageInactivityTracker.evaluateNightControlWindow(
                    screenOffStartMs = currentOff,
                    checkNowMs = activeAtMs,
                    nightStartMinutes = nightStart,
                    nightEndMinutes = nightEnd,
                    minOffDurationMs = thresholdMs
                )
                val qualifies = if (enforceNightWindow) {
                    evaluation.reachedOffThreshold
                } else {
                    (activeAtMs - currentOff) >= thresholdMs
                }
                if (qualifies) {
                    val effectiveStart = if (enforceNightWindow) {
                        evaluation.effectiveNightStartMs ?: currentOff
                    } else {
                        currentOff
                    }
                    prefs[Keys.OBSERVED_SCREEN_OFF_START_MS] = effectiveStart
                    prefs[Keys.SCREEN_OFF_MS] = effectiveStart
                    prefs[Keys.OBSERVED_WAKE_AT_MS] = activeAtMs
                    closedSleepSession = true
                } else {
                    prefs[Keys.OBSERVED_SCREEN_OFF_START_MS] = -1L
                    prefs[Keys.OBSERVED_WAKE_AT_MS] = -1L
                    if ((prefs[Keys.ESTIMATED_REST_START_MS] ?: 0L) <= 0L) {
                        prefs[Keys.SCREEN_OFF_MS] = -1L
                    }
                }
            }
        }
        return closedSleepSession
    }

    suspend fun markSessionCompletedAndReset(
        completedWakeMs: Long,
        nowMs: Long
    ) {
        context.somnaDataStore.edit { prefs ->
            val existingCompleted = prefs[Keys.LAST_COMPLETED_WAKE_MS] ?: 0L
            prefs[Keys.ACTIVE_SESSION_ID] = ""
            prefs[Keys.SESSION_DATE_KEY] = ""
            prefs[Keys.LAST_ACTIVITY_MS] = completedWakeMs
            prefs[Keys.ESTIMATED_REST_START_MS] = 0L
            prefs[Keys.ESTIMATED_WAKE_MS] = -1L
            prefs[Keys.SCREEN_OFF_MS] = -1L
            prefs[Keys.OBSERVED_SCREEN_OFF_START_MS] = -1L
            prefs[Keys.OBSERVED_WAKE_AT_MS] = -1L
            prefs[Keys.LAST_COMPLETED_WAKE_MS] = maxOf(existingCompleted, completedWakeMs)
            prefs[Keys.CONSECUTIVE_STILL_PROBES] = 0L
            prefs[Keys.SESSION_STATUS] = SessionStatus.WAITING_ACTIVITY.name
            prefs[Keys.LAST_SCAN_MS] = nowMs
        }
    }

    suspend fun setDailyStepGoal(goal: Long) {
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.DAILY_STEP_GOAL] = goal.coerceIn(2000L, 30000L)
        }
    }

    suspend fun computeTodaySensorSteps(rawSensorCount: Long, todayKey: String): Long {
        var todaySteps = 0L
        context.somnaDataStore.edit { prefs ->
            val savedDate = prefs[Keys.STEP_BASELINE_DATE_KEY]
            val savedBaseline = prefs[Keys.STEP_BASELINE_RAW_COUNT] ?: -1L
            if (savedDate != todayKey || savedBaseline < 0L || rawSensorCount < savedBaseline) {
                prefs[Keys.STEP_BASELINE_DATE_KEY] = todayKey
                prefs[Keys.STEP_BASELINE_RAW_COUNT] = rawSensorCount
                todaySteps = 0L
            } else {
                todaySteps = (rawSensorCount - savedBaseline).coerceAtLeast(0L)
            }
        }
        return todaySteps
    }

    suspend fun clearActiveSession() {
        context.somnaDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_SESSION_ID] = ""
            prefs[Keys.SESSION_DATE_KEY] = ""
            prefs[Keys.ESTIMATED_REST_START_MS] = 0L
            prefs[Keys.ESTIMATED_WAKE_MS] = -1L
            prefs[Keys.SCREEN_OFF_MS] = -1L
            prefs[Keys.OBSERVED_SCREEN_OFF_START_MS] = -1L
            prefs[Keys.OBSERVED_WAKE_AT_MS] = -1L
            prefs[Keys.CONSECUTIVE_STILL_PROBES] = 0L
            prefs[Keys.SESSION_STATUS] = SessionStatus.WAITING_ACTIVITY.name
        }
    }

    suspend fun clearAll() {
        context.somnaDataStore.edit { it.clear() }
    }
}
