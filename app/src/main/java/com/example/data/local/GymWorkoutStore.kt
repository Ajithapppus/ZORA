package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.gym.GymDietGoal
import com.example.gym.GymWorkoutCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

private val Context.gymWorkoutDataStore by preferencesDataStore(name = "orvi_gym_workout_preferences")

@Immutable
data class GymActiveSessionState(
    val selectedWorkoutIds: Set<String> = setOf(GymWorkoutCategory.PUSH_UPPER.id),
    val checkedExerciseIds: Set<String> = emptySet(),
    val checkedRecoveryIds: Set<String> = emptySet(),
    val todayWaterLiters: Double = 0.0,
    val activeDateKey: String = "",
    val bodyWeightKg: Int = 70,
    val dietGoal: GymDietGoal = GymDietGoal.BALANCED_MUSCLE,
    val sessionMinutes: Int = 45,
    val lastMotivationMessage: String? = null
) {
    val selectedCategories: Set<GymWorkoutCategory>
        get() = selectedWorkoutIds.mapNotNullTo(LinkedHashSet()) { GymWorkoutCategory.fromId(it) }
            .ifEmpty { setOf(GymWorkoutCategory.PUSH_UPPER) }
}

class GymWorkoutStore(private val context: Context) {

    private object Keys {
        val SELECTED_WORKOUT_IDS = stringSetPreferencesKey("gym_selected_workout_ids")
        val CHECKED_EXERCISE_IDS = stringSetPreferencesKey("gym_checked_exercise_ids")
        val CHECKED_RECOVERY_IDS = stringSetPreferencesKey("gym_checked_recovery_ids")
        val TODAY_WATER_LITERS = doublePreferencesKey("gym_today_water_liters")
        val ACTIVE_DATE_KEY = stringPreferencesKey("gym_active_date_key")
        val BODY_WEIGHT_KG = intPreferencesKey("gym_body_weight_kg")
        val DIET_GOAL = stringPreferencesKey("gym_diet_goal")
        val SESSION_MINUTES = intPreferencesKey("gym_session_minutes")
        val LAST_MOTIVATION_MESSAGE = stringPreferencesKey("gym_last_motivation_message")
    }

    val stateFlow: Flow<GymActiveSessionState> = context.gymWorkoutDataStore.data.map { prefs ->
        val selectedIds = (prefs[Keys.SELECTED_WORKOUT_IDS] ?: setOf(GymWorkoutCategory.PUSH_UPPER.id))
            .filterTo(LinkedHashSet()) { GymWorkoutCategory.fromId(it) != null }
            .ifEmpty { setOf(GymWorkoutCategory.PUSH_UPPER.id) }
        val checkedExercises = prefs[Keys.CHECKED_EXERCISE_IDS] ?: emptySet()
        val checkedRecovery = prefs[Keys.CHECKED_RECOVERY_IDS] ?: emptySet()
        val waterLiters = (prefs[Keys.TODAY_WATER_LITERS] ?: 0.0).coerceIn(0.0, 12.0)
        val bodyWeight = (prefs[Keys.BODY_WEIGHT_KG] ?: 70).coerceIn(40, 150)
        val dietGoal = GymDietGoal.fromRaw(prefs[Keys.DIET_GOAL])
        val sessionMinutes = (prefs[Keys.SESSION_MINUTES] ?: 45).coerceIn(15, 180)
        GymActiveSessionState(
            selectedWorkoutIds = selectedIds,
            checkedExerciseIds = checkedExercises,
            checkedRecoveryIds = checkedRecovery,
            todayWaterLiters = waterLiters,
            activeDateKey = prefs[Keys.ACTIVE_DATE_KEY].orEmpty(),
            bodyWeightKg = bodyWeight,
            dietGoal = dietGoal,
            sessionMinutes = sessionMinutes,
            lastMotivationMessage = prefs[Keys.LAST_MOTIVATION_MESSAGE]
        )
    }

    suspend fun getSnapshot(): GymActiveSessionState = stateFlow.first()

    suspend fun ensureDate(dateKey: String) {
        if (dateKey.isBlank()) return
        context.gymWorkoutDataStore.edit { prefs ->
            rollDateIfChanged(prefs, dateKey)
        }
    }

    suspend fun toggleWorkoutCategory(category: GymWorkoutCategory, dateKey: String) {
        context.gymWorkoutDataStore.edit { prefs ->
            rollDateIfChanged(prefs, dateKey)
            val current = (prefs[Keys.SELECTED_WORKOUT_IDS] ?: setOf(GymWorkoutCategory.PUSH_UPPER.id))
                .filterTo(LinkedHashSet()) { GymWorkoutCategory.fromId(it) != null }
                .ifEmpty { linkedSetOf(GymWorkoutCategory.PUSH_UPPER.id) }
            val next = current.toMutableSet()
            if (category.id in next) {
                if (next.size > 1) {
                    next.remove(category.id)
                }
            } else {
                next.add(category.id)
            }
            prefs[Keys.SELECTED_WORKOUT_IDS] = next
            val estMinutes = next.mapNotNull { GymWorkoutCategory.fromId(it) }
                .sumOf { it.estMinutes }
                .coerceIn(15, 180)
            prefs[Keys.SESSION_MINUTES] = estMinutes
        }
    }

    suspend fun toggleExerciseChecked(exerciseId: String, dateKey: String) {
        context.gymWorkoutDataStore.edit { prefs ->
            rollDateIfChanged(prefs, dateKey)
            val current = (prefs[Keys.CHECKED_EXERCISE_IDS] ?: emptySet()).toMutableSet()
            if (exerciseId in current) current.remove(exerciseId) else current.add(exerciseId)
            prefs[Keys.CHECKED_EXERCISE_IDS] = current
        }
    }

    suspend fun selectAllExercises(exerciseIds: Set<String>, dateKey: String) {
        context.gymWorkoutDataStore.edit { prefs ->
            rollDateIfChanged(prefs, dateKey)
            prefs[Keys.CHECKED_EXERCISE_IDS] = exerciseIds
        }
    }

    suspend fun clearExerciseChecks(dateKey: String) {
        context.gymWorkoutDataStore.edit { prefs ->
            rollDateIfChanged(prefs, dateKey)
            prefs[Keys.CHECKED_EXERCISE_IDS] = emptySet()
        }
    }

    suspend fun toggleRecoveryChecked(stepId: String, dateKey: String) {
        context.gymWorkoutDataStore.edit { prefs ->
            rollDateIfChanged(prefs, dateKey)
            val current = (prefs[Keys.CHECKED_RECOVERY_IDS] ?: emptySet()).toMutableSet()
            if (stepId in current) current.remove(stepId) else current.add(stepId)
            prefs[Keys.CHECKED_RECOVERY_IDS] = current
        }
    }

    suspend fun adjustWaterLiters(deltaLiters: Double, dateKey: String) {
        context.gymWorkoutDataStore.edit { prefs ->
            rollDateIfChanged(prefs, dateKey)
            val current = prefs[Keys.TODAY_WATER_LITERS] ?: 0.0
            val next = ((current + deltaLiters).coerceIn(0.0, 12.0) * 100.0).roundToInt() / 100.0
            prefs[Keys.TODAY_WATER_LITERS] = next
        }
    }

    suspend fun adjustBodyWeightKg(deltaKg: Int) {
        context.gymWorkoutDataStore.edit { prefs ->
            val current = prefs[Keys.BODY_WEIGHT_KG] ?: 70
            prefs[Keys.BODY_WEIGHT_KG] = (current + deltaKg).coerceIn(40, 150)
        }
    }

    suspend fun setDietGoal(goal: GymDietGoal) {
        context.gymWorkoutDataStore.edit { prefs ->
            prefs[Keys.DIET_GOAL] = goal.name
        }
    }

    suspend fun adjustDurationMinutes(deltaMinutes: Int) {
        context.gymWorkoutDataStore.edit { prefs ->
            val current = prefs[Keys.SESSION_MINUTES] ?: 45
            prefs[Keys.SESSION_MINUTES] = (current + deltaMinutes).coerceIn(15, 180)
        }
    }

    suspend fun recordWorkoutLogged(motivationMessage: String, dateKey: String) {
        context.gymWorkoutDataStore.edit { prefs ->
            rollDateIfChanged(prefs, dateKey)
            prefs[Keys.LAST_MOTIVATION_MESSAGE] = motivationMessage.take(500)
            prefs[Keys.CHECKED_EXERCISE_IDS] = emptySet()
        }
    }

    suspend fun clearAll() {
        context.gymWorkoutDataStore.edit { it.clear() }
    }

    private fun rollDateIfChanged(prefs: androidx.datastore.preferences.core.MutablePreferences, dateKey: String) {
        if (dateKey.isBlank()) return
        val existingDate = prefs[Keys.ACTIVE_DATE_KEY].orEmpty()
        if (existingDate != dateKey) {
            prefs[Keys.ACTIVE_DATE_KEY] = dateKey
            prefs[Keys.CHECKED_EXERCISE_IDS] = emptySet()
            prefs[Keys.CHECKED_RECOVERY_IDS] = emptySet()
            prefs[Keys.TODAY_WATER_LITERS] = 0.0
        }
    }
}
