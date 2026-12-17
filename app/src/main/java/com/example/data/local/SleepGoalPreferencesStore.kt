package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SleepSession
import com.example.domain.SleepCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.math.abs

private val Context.sleepGoalDataStore by preferencesDataStore(name = "orvi_sleep_goal_preferences")

@Immutable
data class SleepGoalPreferences(
    val targetSleepDurationMinutes: Long = DEFAULT_TARGET_DURATION_MINUTES,
    val targetBedtimeMinutes: Long = DEFAULT_TARGET_BEDTIME_MINUTES,
    val hasSavedCustomGoal: Boolean = false,
    val updatedAtMs: Long = 0L
) {
    val suggestedWakeTimeMinutes: Long
        get() = ((targetBedtimeMinutes + targetSleepDurationMinutes) % 1440L + 1440L) % 1440L

    val windDownReminderMinutes: Long
        get() = ((targetBedtimeMinutes - 30L) % 1440L + 1440L) % 1440L

    companion object {
        const val MIN_DURATION_MINUTES = 240L
        const val MAX_DURATION_MINUTES = 720L
        const val DEFAULT_TARGET_DURATION_MINUTES = 480L
        const val DEFAULT_TARGET_BEDTIME_MINUTES = 22L * 60L + 45L
    }
}

/**
 * DataStore-backed preference repository for storing user target sleep duration
 * and target bedtime to power personalized insights and sleep goal coaching.
 */
class SleepGoalPreferencesStore(private val context: Context) {

    private object Keys {
        val TARGET_DURATION_MINUTES = longPreferencesKey("target_sleep_duration_minutes")
        val TARGET_BEDTIME_MINUTES = longPreferencesKey("target_bedtime_minutes")
        val HAS_SAVED_CUSTOM_GOAL = booleanPreferencesKey("has_saved_custom_goal")
        val UPDATED_AT_MS = longPreferencesKey("sleep_goal_updated_at_ms")
    }

    val preferencesFlow: Flow<SleepGoalPreferences> = context.sleepGoalDataStore.data.map { prefs ->
        val rawDuration = prefs[Keys.TARGET_DURATION_MINUTES]
            ?: SleepGoalPreferences.DEFAULT_TARGET_DURATION_MINUTES
        val rawBedtime = prefs[Keys.TARGET_BEDTIME_MINUTES]
            ?: SleepGoalPreferences.DEFAULT_TARGET_BEDTIME_MINUTES
        SleepGoalPreferences(
            targetSleepDurationMinutes = rawDuration.coerceIn(
                SleepGoalPreferences.MIN_DURATION_MINUTES,
                SleepGoalPreferences.MAX_DURATION_MINUTES
            ),
            targetBedtimeMinutes = ((rawBedtime % 1440L) + 1440L) % 1440L,
            hasSavedCustomGoal = prefs[Keys.HAS_SAVED_CUSTOM_GOAL] ?: false,
            updatedAtMs = prefs[Keys.UPDATED_AT_MS] ?: 0L
        )
    }

    suspend fun getSnapshot(): SleepGoalPreferences = preferencesFlow.first()

    suspend fun saveSleepGoalPreferences(
        targetDurationMinutes: Long,
        targetBedtimeMinutes: Long
    ) {
        val safeDuration = targetDurationMinutes.coerceIn(
            SleepGoalPreferences.MIN_DURATION_MINUTES,
            SleepGoalPreferences.MAX_DURATION_MINUTES
        )
        val safeBedtime = ((targetBedtimeMinutes % 1440L) + 1440L) % 1440L
        context.sleepGoalDataStore.edit { prefs ->
            prefs[Keys.TARGET_DURATION_MINUTES] = safeDuration
            prefs[Keys.TARGET_BEDTIME_MINUTES] = safeBedtime
            prefs[Keys.HAS_SAVED_CUSTOM_GOAL] = true
            prefs[Keys.UPDATED_AT_MS] = System.currentTimeMillis()
        }
    }

    suspend fun clear() {
        context.sleepGoalDataStore.edit { it.clear() }
    }

    companion object {
        /**
         * Generates a personalized daily insight comparing the user's saved sleep goal
         * and target bedtime against their latest recorded sleep session.
         */
        fun buildPersonalizedInsight(
            preferences: SleepGoalPreferences,
            latestSession: SleepSession?
        ): String {
            val targetDurationLabel = SleepCalculator.formatDuration(preferences.targetSleepDurationMinutes)
            val bedtimeLabel = SleepCalculator.formatMinutesOfDay(preferences.targetBedtimeMinutes)
            val windDownLabel = SleepCalculator.formatMinutesOfDay(preferences.windDownReminderMinutes)
            val wakeLabel = SleepCalculator.formatMinutesOfDay(preferences.suggestedWakeTimeMinutes)

            if (latestSession == null) {
                return "Aim to start winding down at $windDownLabel for your $bedtimeLabel bedtime " +
                    "to hit $targetDurationLabel and wake refreshed around $wakeLabel."
            }

            val actualMin = (latestSession.actualSleepMinutes ?: latestSession.totalRestMinutes)
                .coerceAtLeast(0L)
            val durationDelta = actualMin - preferences.targetSleepDurationMinutes
            val sessionStartMin = SleepCalculator.minutesFromMidnight(latestSession.effectiveStartMs)
            val bedtimeDrift = SleepCalculator.circularMinuteDistance(
                sessionStartMin,
                preferences.targetBedtimeMinutes
            )

            val durationInsight = when {
                durationDelta >= 15L ->
                    "You exceeded your $targetDurationLabel goal by ${SleepCalculator.formatDuration(durationDelta)}."
                durationDelta <= -30L ->
                    "Last night was ${SleepCalculator.formatDuration(abs(durationDelta))} short of your $targetDurationLabel target."
                else ->
                    "You stayed right on track with your $targetDurationLabel duration goal."
            }

            val timingInsight = when {
                bedtimeDrift <= 20L ->
                    "Bedtime alignment was spot-on near $bedtimeLabel — keep winding down around $windDownLabel."
                else ->
                    "Try starting wind-down at $windDownLabel to lock in your $bedtimeLabel bedtime (projected wake $wakeLabel)."
            }

            return "$durationInsight $timingInsight"
        }
    }
}
