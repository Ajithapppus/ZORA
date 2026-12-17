package com.example.domain

enum class WellnessTipCategory(val label: String) {
    LIGHT_CIRCADIAN("Light & Circadian"),
    TEMPERATURE("Room Temp"),
    NUTRITION_TIMING("Caffeine & Meals"),
    WIND_DOWN("Wind-Down"),
    CONSISTENCY("Consistency")
}

data class WellnessTip(
    val id: String,
    val category: WellnessTipCategory,
    val title: String,
    val summary: String,
    val scienceMechanism: String,
    val timingCue: String,
    val evidenceBadge: String
)

data class WellnessTipSelection(
    val selectedTip: WellnessTip,
    val updatedSeenIds: Set<String>,
    val didResetCycle: Boolean
)

/**
 * Curated catalog of science-backed sleep & recovery habits and deterministic
 * non-repeating selection helpers backed by DataStore history & user preferences.
 */
object WellnessTipsCatalog {

    val ALL_TIPS: List<WellnessTip> = listOf(
        WellnessTip(
            id = "blue_light_reduction",
            category = WellnessTipCategory.LIGHT_CIRCADIAN,
            title = "Dim Blue Light 60–90 Min Before Bed",
            summary = "Switch overhead LEDs to warm lamps and turn on amber night filters on your phone and TV in the final hour before sleep.",
            scienceMechanism = "Short-wavelength blue light (460–480 nm) stimulates retinal melanopsin cells, suppressing natural melatonin release and shifting circadian timing later.",
            timingCue = "60–90 min pre-bed",
            evidenceBadge = "Melatonin Guard"
        ),
        WellnessTip(
            id = "room_temp_optimization",
            category = WellnessTipCategory.TEMPERATURE,
            title = "Cool Your Bedroom to 18°C–19.5°C",
            summary = "Set your AC or fan to 18°C–19.5°C (65°F–67°F) and use breathable cotton or linen bedding so trapped heat can escape overnight.",
            scienceMechanism = "Core body temperature must drop by ~1°C to initiate sleep; a cool ambient room speeds sleep onset and deepens slow-wave N3 recovery.",
            timingCue = "All night",
            evidenceBadge = "Core Temp Drop"
        ),
        WellnessTip(
            id = "morning_daylight_anchor",
            category = WellnessTipCategory.LIGHT_CIRCADIAN,
            title = "Get 10 Min of Outdoor Morning Light",
            summary = "Step onto a balcony or outside within 45 minutes of waking—even on cloudy days, outdoor brightness far exceeds indoor bulbs.",
            scienceMechanism = "Morning bright-lux exposure triggers a healthy daytime cortisol pulse and sets a ~14–16 hour timer for evening melatonin secretion.",
            timingCue = "Within 45m of wake",
            evidenceBadge = "Circadian Anchor"
        ),
        WellnessTip(
            id = "caffeine_cutoff_window",
            category = WellnessTipCategory.NUTRITION_TIMING,
            title = "Keep an 8–10 Hour Caffeine Cutoff",
            summary = "Enjoy your last coffee, strong tea, or energy drink at least 8–10 hours before bedtime, switching to water or herbal infusions later.",
            scienceMechanism = "Caffeine has a 5–7 hour half-life and blocks adenosine sleep-pressure receptors, thinning deep slow-wave sleep even when you fall asleep fast.",
            timingCue = "8–10h pre-bed",
            evidenceBadge = "Adenosine Pressure"
        ),
        WellnessTip(
            id = "warm_shower_thermal_drop",
            category = WellnessTipCategory.TEMPERATURE,
            title = "Take a Warm Shower 90 Min Before Sleep",
            summary = "Spend 10 minutes in a warm shower or bath 60–90 minutes before lights out, then step into your cool bedroom.",
            scienceMechanism = "Warm water draws blood to hands and feet; afterward, rapid peripheral heat dumping lowers core body temperature right as you get into bed.",
            timingCue = "60–90 min pre-bed",
            evidenceBadge = "Thermal Rebound"
        ),
        WellnessTip(
            id = "consistent_wake_anchor",
            category = WellnessTipCategory.CONSISTENCY,
            title = "Anchor Your Wake Time Within ±30 Min",
            summary = "Wake within 30 minutes of the same clock time every morning—even on weekends—to stabilize energy and sleep efficiency.",
            scienceMechanism = "Irregular wake times cause circadian phase drift ('social jetlag'), fragmenting late-morning REM sleep and elevating morning grogginess.",
            timingCue = "Every morning",
            evidenceBadge = "Sleep Architecture"
        ),
        WellnessTip(
            id = "evening_meal_cutoff",
            category = WellnessTipCategory.NUTRITION_TIMING,
            title = "Finish Heavy Meals 3 Hours Pre-Bed",
            summary = "Aim to wrap up large or spicy dinners 2.5–3 hours before sleep; choose a light protein or complex-carb snack if hungry later.",
            scienceMechanism = "Active late-night digestion elevates resting heart rate and core body temperature, suppressing overnight HRV recovery.",
            timingCue = "3h before bed",
            evidenceBadge = "Overnight HRV"
        ),
        WellnessTip(
            id = "slow_exhale_breathwork",
            category = WellnessTipCategory.WIND_DOWN,
            title = "Practice 5 Min of Extended-Exhale Breathing",
            summary = "Inhale gently through your nose for 4 seconds and exhale slowly for 6–8 seconds for 5 minutes once in bed.",
            scienceMechanism = "Longer exhalations stimulate vagus nerve parasympathetic activity, slowing resting heart rate and quieting pre-sleep cognitive arousal.",
            timingCue = "At lights out",
            evidenceBadge = "Vagal Tone"
        ),
        WellnessTip(
            id = "darkness_under_one_lux",
            category = WellnessTipCategory.LIGHT_CIRCADIAN,
            title = "Eliminate Stray LEDs & Bedroom Glare",
            summary = "Cover standby charger LEDs, close blackout curtains tightly, or wear a contoured sleep mask for uninterrupted pitch darkness.",
            scienceMechanism = "Even dim ambient room light during sleep (~10–40 lux) penetrates closed eyelids, elevating nocturnal heart rate and impairing morning glucose control.",
            timingCue = "Sleep window",
            evidenceBadge = "Darkness Shield"
        ),
        WellnessTip(
            id = "screen_parking_station",
            category = WellnessTipCategory.WIND_DOWN,
            title = "Park Your Phone Outside Arm's Reach",
            summary = "Charge your phone across the room or set Bedtime Mode 30 minutes before sleep so alerts and endless feeds don't fragment rest.",
            scienceMechanism = "Interactive notifications trigger dopamine-driven micro-wakefulness and keep the brain in alert vigilance rather than restorative downshift.",
            timingCue = "30 min pre-bed",
            evidenceBadge = "Autonomic Calm"
        )
    )

    fun findById(id: String?): WellnessTip? =
        if (id.isNullOrBlank()) null else ALL_TIPS.firstOrNull { it.id == id }

    /**
     * Picks the next science-backed tip while avoiding previously seen tips (and optionally
     * skipping completed habits) until the eligible pool has been exhausted.
     */
    fun selectNextTip(
        seenTipIds: Set<String>,
        completedTipIds: Set<String>,
        mutedCategories: Set<WellnessTipCategory>,
        lastTipId: String?,
        avoidCompletedTips: Boolean
    ): WellnessTipSelection {
        val categoryEligible = ALL_TIPS.filter { it.category !in mutedCategories }
            .ifEmpty { ALL_TIPS }

        val preferencePool = if (avoidCompletedTips) {
            categoryEligible.filter { it.id !in completedTipIds }.ifEmpty { categoryEligible }
        } else {
            categoryEligible
        }

        val unseenPool = preferencePool.filter { it.id !in seenTipIds && it.id != lastTipId }
        if (unseenPool.isNotEmpty()) {
            val chosen = pickOrderedNext(pool = unseenPool, fullOrder = preferencePool, afterId = lastTipId)
            return WellnessTipSelection(
                selectedTip = chosen,
                updatedSeenIds = seenTipIds + chosen.id,
                didResetCycle = false
            )
        }

        // All eligible tips have been seen: start a fresh non-repeating cycle without immediate repeat
        val resetPool = preferencePool.filter { it.id != lastTipId }.ifEmpty { preferencePool }
        val chosen = pickOrderedNext(pool = resetPool, fullOrder = preferencePool, afterId = lastTipId)
        return WellnessTipSelection(
            selectedTip = chosen,
            updatedSeenIds = setOf(chosen.id),
            didResetCycle = true
        )
    }

    private fun pickOrderedNext(
        pool: List<WellnessTip>,
        fullOrder: List<WellnessTip>,
        afterId: String?
    ): WellnessTip {
        if (afterId == null) return pool.first()
        val lastIndex = fullOrder.indexOfFirst { it.id == afterId }
        if (lastIndex < 0) return pool.first()
        val poolIds = pool.mapTo(HashSet(pool.size)) { it.id }
        val total = fullOrder.size
        for (offset in 1..total) {
            val candidate = fullOrder[(lastIndex + offset) % total]
            if (candidate.id in poolIds) return candidate
        }
        return pool.first()
    }
}
