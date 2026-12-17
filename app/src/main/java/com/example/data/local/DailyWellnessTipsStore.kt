package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.WellnessTip
import com.example.domain.WellnessTipCategory
import com.example.domain.WellnessTipsCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.wellnessTipsDataStore by preferencesDataStore(name = "orvi_wellness_tips_preferences")

@Immutable
data class DailyWellnessTipState(
    val currentTip: WellnessTip = WellnessTipsCatalog.ALL_TIPS.first(),
    val currentDateKey: String = "",
    val seenTipIds: Set<String> = emptySet(),
    val completedTipIds: Set<String> = emptySet(),
    val mutedCategories: Set<WellnessTipCategory> = emptySet(),
    val avoidCompletedTips: Boolean = true,
    val lastUpdatedMs: Long = 0L
) {
    val isCurrentTipCompleted: Boolean
        get() = currentTip.id in completedTipIds

    val totalCatalogCount: Int
        get() = WellnessTipsCatalog.ALL_TIPS.size

    val exploredCount: Int
        get() = seenTipIds.size.coerceAtMost(totalCatalogCount)

    val completedCount: Int
        get() = completedTipIds.size
}

/**
 * DataStore-backed repository for Daily Wellness Tips.
 * Tracks seen tip IDs, completed habits, and topic preferences so users never receive
 * repeated tips across days or manual cycles until all eligible habits are explored.
 */
class DailyWellnessTipsStore(private val context: Context) {

    private object Keys {
        val CURRENT_TIP_ID = stringPreferencesKey("current_wellness_tip_id")
        val CURRENT_TIP_DATE_KEY = stringPreferencesKey("current_wellness_tip_date_key")
        val SEEN_TIP_IDS = stringSetPreferencesKey("seen_wellness_tip_ids")
        val COMPLETED_TIP_IDS = stringSetPreferencesKey("completed_wellness_tip_ids")
        val MUTED_CATEGORIES = stringSetPreferencesKey("muted_wellness_categories")
        val AVOID_COMPLETED_TIPS = booleanPreferencesKey("avoid_completed_wellness_tips")
        val LAST_UPDATED_MS = longPreferencesKey("wellness_tips_last_updated_ms")
    }

    val stateFlow: Flow<DailyWellnessTipState> = context.wellnessTipsDataStore.data.map { prefs ->
        val validIds = WellnessTipsCatalog.ALL_TIPS.mapTo(HashSet()) { it.id }
        val seenIds = (prefs[Keys.SEEN_TIP_IDS] ?: emptySet()).filterTo(HashSet()) { it in validIds }
        val completedIds = (prefs[Keys.COMPLETED_TIP_IDS] ?: emptySet()).filterTo(HashSet()) { it in validIds }
        val mutedCategories = (prefs[Keys.MUTED_CATEGORIES] ?: emptySet())
            .mapNotNullTo(HashSet()) { raw ->
                runCatching { WellnessTipCategory.valueOf(raw) }.getOrNull()
            }
        val avoidCompleted = prefs[Keys.AVOID_COMPLETED_TIPS] ?: true
        val storedTip = WellnessTipsCatalog.findById(prefs[Keys.CURRENT_TIP_ID])
            ?: WellnessTipsCatalog.ALL_TIPS.first()

        DailyWellnessTipState(
            currentTip = storedTip,
            currentDateKey = prefs[Keys.CURRENT_TIP_DATE_KEY].orEmpty(),
            seenTipIds = seenIds,
            completedTipIds = completedIds,
            mutedCategories = mutedCategories,
            avoidCompletedTips = avoidCompleted,
            lastUpdatedMs = prefs[Keys.LAST_UPDATED_MS] ?: 0L
        )
    }

    suspend fun getSnapshot(): DailyWellnessTipState = stateFlow.first()

    /**
     * Ensures a daily tip is locked in for [dateKey] without repeating previously shown tips.
     */
    suspend fun ensureTipForDate(dateKey: String) {
        context.wellnessTipsDataStore.edit { prefs ->
            val currentDate = prefs[Keys.CURRENT_TIP_DATE_KEY]
            val currentTipId = prefs[Keys.CURRENT_TIP_ID]
            val currentTipValid = WellnessTipsCatalog.findById(currentTipId) != null
            val muted = parseMutedCategories(prefs[Keys.MUTED_CATEGORIES])
            val currentTip = WellnessTipsCatalog.findById(currentTipId)
            val isCurrentMuted = currentTip != null &&
                currentTip.category in muted &&
                muted.size < WellnessTipCategory.entries.size

            if (currentDate == dateKey && currentTipValid && !isCurrentMuted) {
                val seen = prefs[Keys.SEEN_TIP_IDS] ?: emptySet()
                if (currentTipId != null && currentTipId !in seen) {
                    prefs[Keys.SEEN_TIP_IDS] = seen + currentTipId
                }
                return@edit
            }

            val selection = WellnessTipsCatalog.selectNextTip(
                seenTipIds = prefs[Keys.SEEN_TIP_IDS] ?: emptySet(),
                completedTipIds = prefs[Keys.COMPLETED_TIP_IDS] ?: emptySet(),
                mutedCategories = muted,
                lastTipId = currentTipId,
                avoidCompletedTips = prefs[Keys.AVOID_COMPLETED_TIPS] ?: true
            )
            prefs[Keys.CURRENT_TIP_ID] = selection.selectedTip.id
            prefs[Keys.CURRENT_TIP_DATE_KEY] = dateKey
            prefs[Keys.SEEN_TIP_IDS] = selection.updatedSeenIds
            prefs[Keys.LAST_UPDATED_MS] = System.currentTimeMillis()
        }
    }

    /**
     * Advances immediately to an unseen wellness tip and records the transition in DataStore.
     */
    suspend fun showNextTip(dateKey: String) {
        context.wellnessTipsDataStore.edit { prefs ->
            val previousId = prefs[Keys.CURRENT_TIP_ID]
            val seenWithPrevious = (prefs[Keys.SEEN_TIP_IDS] ?: emptySet()).let { seen ->
                if (!previousId.isNullOrBlank()) seen + previousId else seen
            }
            val selection = WellnessTipsCatalog.selectNextTip(
                seenTipIds = seenWithPrevious,
                completedTipIds = prefs[Keys.COMPLETED_TIP_IDS] ?: emptySet(),
                mutedCategories = parseMutedCategories(prefs[Keys.MUTED_CATEGORIES]),
                lastTipId = previousId,
                avoidCompletedTips = prefs[Keys.AVOID_COMPLETED_TIPS] ?: true
            )
            prefs[Keys.CURRENT_TIP_ID] = selection.selectedTip.id
            prefs[Keys.CURRENT_TIP_DATE_KEY] = dateKey
            prefs[Keys.SEEN_TIP_IDS] = selection.updatedSeenIds
            prefs[Keys.LAST_UPDATED_MS] = System.currentTimeMillis()
        }
    }

    suspend fun toggleCurrentTipCompleted() {
        context.wellnessTipsDataStore.edit { prefs ->
            val currentId = prefs[Keys.CURRENT_TIP_ID]
                ?.takeIf { WellnessTipsCatalog.findById(it) != null }
                ?: WellnessTipsCatalog.ALL_TIPS.first().id
            val completed = prefs[Keys.COMPLETED_TIP_IDS] ?: emptySet()
            prefs[Keys.COMPLETED_TIP_IDS] = if (currentId in completed) {
                completed - currentId
            } else {
                completed + currentId
            }
            val seen = prefs[Keys.SEEN_TIP_IDS] ?: emptySet()
            prefs[Keys.SEEN_TIP_IDS] = seen + currentId
            prefs[Keys.LAST_UPDATED_MS] = System.currentTimeMillis()
        }
    }

    suspend fun setAvoidCompletedTips(enabled: Boolean) {
        context.wellnessTipsDataStore.edit { prefs ->
            prefs[Keys.AVOID_COMPLETED_TIPS] = enabled
            prefs[Keys.LAST_UPDATED_MS] = System.currentTimeMillis()
        }
    }

    suspend fun toggleCategoryEnabled(category: WellnessTipCategory, dateKey: String) {
        context.wellnessTipsDataStore.edit { prefs ->
            val currentMuted = parseMutedCategories(prefs[Keys.MUTED_CATEGORIES]).toMutableSet()
            if (category in currentMuted) {
                currentMuted.remove(category)
            } else {
                // Keep at least 1 topic enabled so recommendations never run empty
                if (currentMuted.size + 1 < WellnessTipCategory.entries.size) {
                    currentMuted.add(category)
                }
            }
            prefs[Keys.MUTED_CATEGORIES] = currentMuted.mapTo(HashSet()) { it.name }

            val activeTip = WellnessTipsCatalog.findById(prefs[Keys.CURRENT_TIP_ID])
            if (activeTip == null || activeTip.category in currentMuted) {
                val selection = WellnessTipsCatalog.selectNextTip(
                    seenTipIds = prefs[Keys.SEEN_TIP_IDS] ?: emptySet(),
                    completedTipIds = prefs[Keys.COMPLETED_TIP_IDS] ?: emptySet(),
                    mutedCategories = currentMuted,
                    lastTipId = activeTip?.id,
                    avoidCompletedTips = prefs[Keys.AVOID_COMPLETED_TIPS] ?: true
                )
                prefs[Keys.CURRENT_TIP_ID] = selection.selectedTip.id
                prefs[Keys.CURRENT_TIP_DATE_KEY] = dateKey
                prefs[Keys.SEEN_TIP_IDS] = selection.updatedSeenIds
            }
            prefs[Keys.LAST_UPDATED_MS] = System.currentTimeMillis()
        }
    }

    suspend fun resetHistory(dateKey: String) {
        context.wellnessTipsDataStore.edit { prefs ->
            val previousId = prefs[Keys.CURRENT_TIP_ID]
            val selection = WellnessTipsCatalog.selectNextTip(
                seenTipIds = emptySet(),
                completedTipIds = emptySet(),
                mutedCategories = parseMutedCategories(prefs[Keys.MUTED_CATEGORIES]),
                lastTipId = previousId,
                avoidCompletedTips = false
            )
            prefs[Keys.COMPLETED_TIP_IDS] = emptySet()
            prefs[Keys.CURRENT_TIP_ID] = selection.selectedTip.id
            prefs[Keys.CURRENT_TIP_DATE_KEY] = dateKey
            prefs[Keys.SEEN_TIP_IDS] = selection.updatedSeenIds
            prefs[Keys.LAST_UPDATED_MS] = System.currentTimeMillis()
        }
    }

    suspend fun clearAll() {
        context.wellnessTipsDataStore.edit { it.clear() }
    }

    private fun parseMutedCategories(raw: Set<String>?): Set<WellnessTipCategory> =
        (raw ?: emptySet()).mapNotNullTo(HashSet()) { name ->
            runCatching { WellnessTipCategory.valueOf(name) }.getOrNull()
        }
}
