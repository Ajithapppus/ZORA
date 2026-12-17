package com.example.gym

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

enum class GymWorkoutCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val muscleFocus: String,
    val estMinutes: Int,
    val waterBoostLiters: Double
) {
    PUSH_UPPER(
        id = "push_upper",
        title = "Push Day",
        subtitle = "Chest, Shoulders & Triceps",
        muscleFocus = "Upper Push",
        estMinutes = 45,
        waterBoostLiters = 0.5
    ),
    PULL_BACK(
        id = "pull_back",
        title = "Pull Day",
        subtitle = "Back, Lats & Biceps",
        muscleFocus = "Upper Pull",
        estMinutes = 45,
        waterBoostLiters = 0.5
    ),
    LEGS_POWER(
        id = "legs_power",
        title = "Legs & Glutes",
        subtitle = "Quads, Hamstrings & Calves",
        muscleFocus = "Lower Body",
        estMinutes = 50,
        waterBoostLiters = 0.7
    ),
    CORE_ABS(
        id = "core_abs",
        title = "Core & Abs",
        subtitle = "Upper/Lower Abs & Stability",
        muscleFocus = "Core",
        estMinutes = 20,
        waterBoostLiters = 0.3
    ),
    HIIT_CARDIO(
        id = "hiit_cardio",
        title = "HIIT & Fat Burn",
        subtitle = "Conditioning & Endurance",
        muscleFocus = "Cardio",
        estMinutes = 30,
        waterBoostLiters = 0.7
    ),
    MOBILITY_FLOW(
        id = "mobility_flow",
        title = "Mobility & Rehab",
        subtitle = "Joint Range & Active Recovery",
        muscleFocus = "Mobility",
        estMinutes = 20,
        waterBoostLiters = 0.2
    );

    companion object {
        fun fromId(raw: String?): GymWorkoutCategory? =
            entries.firstOrNull { it.id == raw || it.name == raw }
    }
}

@Immutable
data class GymExerciseItem(
    val id: String,
    val category: GymWorkoutCategory,
    val name: String,
    val setsAndReps: String,
    val restInfo: String,
    val targetMuscle: String,
    val formTip: String
)

@Immutable
data class GymRecoveryStep(
    val id: String,
    val title: String,
    val durationLabel: String,
    val detail: String
)

enum class GymDietGoal(
    val label: String,
    val subtitle: String
) {
    BALANCED_MUSCLE(
        label = "Muscle & Strength",
        subtitle = "High protein + complex carbs for growth & recovery"
    ),
    LEAN_CUT(
        label = "Lean Fat Burn",
        subtitle = "High protein + clean fiber & controlled calories"
    );

    companion object {
        fun fromRaw(raw: String?): GymDietGoal =
            entries.firstOrNull { it.name == raw } ?: BALANCED_MUSCLE
    }
}

@Immutable
data class GymDietMeal(
    val id: String,
    val timing: String,
    val title: String,
    val menuItems: String,
    val macroNote: String
)

@Immutable
data class GymDailySummary(
    val selectedWorkoutTitles: List<String> = emptyList(),
    val waterIntakeLiters: Double = 0.0,
    val waterTargetLiters: Double = 3.0,
    val bodyWeightKg: Int = 70,
    val checkedExerciseCount: Int = 0,
    val totalPlannedExercises: Int = 0,
    val completedWorkoutsTotal: Int = 0,
    val lastMotivationMessage: String? = null
)

object GymPlannerEngine {

    val ALL_EXERCISES: List<GymExerciseItem> = listOf(
        // Push
        GymExerciseItem(
            id = "push_bench_press",
            category = GymWorkoutCategory.PUSH_UPPER,
            name = "Flat Bench Press (Barbell / Dumbbell)",
            setsAndReps = "4 sets × 8–10 reps",
            restInfo = "Rest 90s",
            targetMuscle = "Chest",
            formTip = "Retract shoulder blades, lower under control to mid-chest, drive feet firmly."
        ),
        GymExerciseItem(
            id = "push_incline_db",
            category = GymWorkoutCategory.PUSH_UPPER,
            name = "Incline Dumbbell Press",
            setsAndReps = "3 sets × 10–12 reps",
            restInfo = "Rest 75s",
            targetMuscle = "Upper Chest",
            formTip = "Keep bench at 30° angle and elbows tucked 45° from ribs."
        ),
        GymExerciseItem(
            id = "push_ohp",
            category = GymWorkoutCategory.PUSH_UPPER,
            name = "Seated / Standing Shoulder Press",
            setsAndReps = "3 sets × 10 reps",
            restInfo = "Rest 75s",
            targetMuscle = "Shoulders",
            formTip = "Brace core tight and avoid arching lower back while pressing overhead."
        ),
        GymExerciseItem(
            id = "push_lateral_raise",
            category = GymWorkoutCategory.PUSH_UPPER,
            name = "Dumbbell Lateral Raises",
            setsAndReps = "3 sets × 12–15 reps",
            restInfo = "Rest 45s",
            targetMuscle = "Side Delts",
            formTip = "Lead smoothly with elbows up to shoulder height without swinging torso."
        ),
        GymExerciseItem(
            id = "push_tricep_pushdown",
            category = GymWorkoutCategory.PUSH_UPPER,
            name = "Cable Rope Triceps Pushdown / Dips",
            setsAndReps = "3 sets × 12–15 reps",
            restInfo = "Rest 60s",
            targetMuscle = "Triceps",
            formTip = "Pin elbows tight to your sides and spread the rope at the bottom squeeze."
        ),

        // Pull
        GymExerciseItem(
            id = "pull_lat_pulldown",
            category = GymWorkoutCategory.PULL_BACK,
            name = "Lat Pulldown / Assisted Pull-Ups",
            setsAndReps = "4 sets × 8–12 reps",
            restInfo = "Rest 90s",
            targetMuscle = "Lats",
            formTip = "Pull elbows down toward hips and pause briefly at upper chest."
        ),
        GymExerciseItem(
            id = "pull_cable_row",
            category = GymWorkoutCategory.PULL_BACK,
            name = "Seated Cable Row / One-Arm DB Row",
            setsAndReps = "3 sets × 10–12 reps",
            restInfo = "Rest 75s",
            targetMuscle = "Mid Back",
            formTip = "Keep chest proud and squeeze shoulder blades together for 1 second."
        ),
        GymExerciseItem(
            id = "pull_face_pull",
            category = GymWorkoutCategory.PULL_BACK,
            name = "Rope Face Pulls",
            setsAndReps = "3 sets × 15 reps",
            restInfo = "Rest 45s",
            targetMuscle = "Rear Delts & Posture",
            formTip = "Pull rope toward forehead with thumbs pointing backward."
        ),
        GymExerciseItem(
            id = "pull_bicep_curl",
            category = GymWorkoutCategory.PULL_BACK,
            name = "EZ-Bar / Dumbbell Bicep Curl",
            setsAndReps = "3 sets × 10–12 reps",
            restInfo = "Rest 60s",
            targetMuscle = "Biceps",
            formTip = "Lower weights slowly over 2–3 seconds without swinging shoulders."
        ),
        GymExerciseItem(
            id = "pull_hammer_curl",
            category = GymWorkoutCategory.PULL_BACK,
            name = "Hammer Curls",
            setsAndReps = "3 sets × 12 reps",
            restInfo = "Rest 45s",
            targetMuscle = "Brachialis & Forearms",
            formTip = "Keep palms facing each other and control every rep."
        ),

        // Legs
        GymExerciseItem(
            id = "legs_squat",
            category = GymWorkoutCategory.LEGS_POWER,
            name = "Barbell Back Squat / Goblet Squat",
            setsAndReps = "4 sets × 8–10 reps",
            restInfo = "Rest 120s",
            targetMuscle = "Quads & Glutes",
            formTip = "Push knees slightly out tracking over toes and keep torso braced."
        ),
        GymExerciseItem(
            id = "legs_rdl",
            category = GymWorkoutCategory.LEGS_POWER,
            name = "Romanian Deadlift (RDL)",
            setsAndReps = "3 sets × 10 reps",
            restInfo = "Rest 90s",
            targetMuscle = "Hamstrings & Glutes",
            formTip = "Hinge hips back with flat spine until you feel a deep hamstring stretch."
        ),
        GymExerciseItem(
            id = "legs_lunges",
            category = GymWorkoutCategory.LEGS_POWER,
            name = "Walking Lunges / Leg Press",
            setsAndReps = "3 sets × 12 reps/leg",
            restInfo = "Rest 75s",
            targetMuscle = "Quads & Glutes",
            formTip = "Drive up cleanly through the front heel."
        ),
        GymExerciseItem(
            id = "legs_curl",
            category = GymWorkoutCategory.LEGS_POWER,
            name = "Seated / Lying Leg Curl",
            setsAndReps = "3 sets × 12–15 reps",
            restInfo = "Rest 60s",
            targetMuscle = "Hamstrings",
            formTip = "Pause at peak contraction and control the return phase."
        ),
        GymExerciseItem(
            id = "legs_calf_raise",
            category = GymWorkoutCategory.LEGS_POWER,
            name = "Standing Calf Raises",
            setsAndReps = "4 sets × 15–20 reps",
            restInfo = "Rest 45s",
            targetMuscle = "Calves",
            formTip = "Stretch heels fully at bottom for 1 second before pressing onto toes."
        ),

        // Core
        GymExerciseItem(
            id = "core_knee_raise",
            category = GymWorkoutCategory.CORE_ABS,
            name = "Hanging Knee Raises / Reverse Crunch",
            setsAndReps = "3 sets × 12–15 reps",
            restInfo = "Rest 45s",
            targetMuscle = "Lower Abs",
            formTip = "Curl pelvis upward smoothly instead of swinging legs."
        ),
        GymExerciseItem(
            id = "core_cable_crunch",
            category = GymWorkoutCategory.CORE_ABS,
            name = "Cable Rope Crunch / Weighted Crunch",
            setsAndReps = "3 sets × 15 reps",
            restInfo = "Rest 45s",
            targetMuscle = "Upper Abs",
            formTip = "Exhale hard while flexing ribs toward hips."
        ),
        GymExerciseItem(
            id = "core_russian_twist",
            category = GymWorkoutCategory.CORE_ABS,
            name = "Seated Russian Twists",
            setsAndReps = "3 sets × 20 twists",
            restInfo = "Rest 40s",
            targetMuscle = "Obliques",
            formTip = "Rotate shoulders side to side while keeping lower back steady."
        ),
        GymExerciseItem(
            id = "core_plank",
            category = GymWorkoutCategory.CORE_ABS,
            name = "Forearm Plank Hold",
            setsAndReps = "3 sets × 45–60 sec",
            restInfo = "Rest 45s",
            targetMuscle = "Deep Core",
            formTip = "Squeeze glutes and pull belly button gently inward."
        ),

        // HIIT
        GymExerciseItem(
            id = "hiit_warmup",
            category = GymWorkoutCategory.HIIT_CARDIO,
            name = "Treadmill / Cycling Dynamic Warm-Up",
            setsAndReps = "5 min steady ramp",
            restInfo = "Continuous",
            targetMuscle = "Heart & Joints",
            formTip = "Gradually bring heart rate up before sprint intervals."
        ),
        GymExerciseItem(
            id = "hiit_intervals",
            category = GymWorkoutCategory.HIIT_CARDIO,
            name = "Incline Treadmill / Bike Intervals",
            setsAndReps = "6 rounds × (30s fast / 60s walk)",
            restInfo = "Active rest 60s",
            targetMuscle = "VO2 & Fat Burn",
            formTip = "Keep breathing steady during recovery walks."
        ),
        GymExerciseItem(
            id = "hiit_kettlebell",
            category = GymWorkoutCategory.HIIT_CARDIO,
            name = "Kettlebell Swings / Battle Ropes",
            setsAndReps = "3 sets × 30 sec",
            restInfo = "Rest 45s",
            targetMuscle = "Posterior Chain & Conditioning",
            formTip = "Snap hips forward forcefully rather than lifting with arms."
        ),
        GymExerciseItem(
            id = "hiit_climbers",
            category = GymWorkoutCategory.HIIT_CARDIO,
            name = "Mountain Climbers + Step-Back Burpees",
            setsAndReps = "3 sets × 12–15 reps",
            restInfo = "Rest 45s",
            targetMuscle = "Full Body",
            formTip = "Keep wrists stacked directly under shoulders."
        ),

        // Mobility
        GymExerciseItem(
            id = "mob_cat_cow",
            category = GymWorkoutCategory.MOBILITY_FLOW,
            name = "Cat-Cow & Thoracic Spine Openers",
            setsAndReps = "2 sets × 10 reps",
            restInfo = "Slow nasal breathing",
            targetMuscle = "Spine & Upper Back",
            formTip = "Move smoothly segment-by-segment with deep inhales and exhales."
        ),
        GymExerciseItem(
            id = "mob_hip_hamstring",
            category = GymWorkoutCategory.MOBILITY_FLOW,
            name = "Hip Flexor Lunge & Hamstring Floss",
            setsAndReps = "2 sets × 45s/side",
            restInfo = "30s switch",
            targetMuscle = "Hips & Legs",
            formTip = "Tuck tailbone gently forward to feel clean hip flexor release."
        ),
        GymExerciseItem(
            id = "mob_band_pull",
            category = GymWorkoutCategory.MOBILITY_FLOW,
            name = "Band Pull-Aparts & Shoulder Circles",
            setsAndReps = "3 sets × 12 reps",
            restInfo = "Rest 30s",
            targetMuscle = "Rotator Cuff",
            formTip = "Keep shoulders relaxed away from ears."
        ),
        GymExerciseItem(
            id = "mob_deep_squat",
            category = GymWorkoutCategory.MOBILITY_FLOW,
            name = "Deep Squat & Calf Ankle Stretch Hold",
            setsAndReps = "2 sets × 45 sec",
            restInfo = "Rest 30s",
            targetMuscle = "Ankles, Knees & Lower Back",
            formTip = "Hold rack post lightly if heels need support while opening hips."
        )
    )

    fun exercisesForCategories(selected: Set<GymWorkoutCategory>): List<GymExerciseItem> {
        val active = selected.ifEmpty { setOf(GymWorkoutCategory.PUSH_UPPER) }
        val orderMap = GymWorkoutCategory.entries.withIndex().associate { it.value to it.index }
        return ALL_EXERCISES
            .filter { it.category in active }
            .sortedBy { orderMap[it.category] ?: 99 }
    }

    /**
     * Personalized daily water target in liters based on body weight & workout intensity.
     * Typically yields 2.8 L – 4.5 L rounded to 0.1 L.
     */
    fun calculateWaterTargetLiters(
        bodyWeightKg: Int,
        selected: Set<GymWorkoutCategory>
    ): Double {
        val safeWeight = bodyWeightKg.coerceIn(40, 150)
        val baseLiters = safeWeight * 0.035
        val active = selected.ifEmpty { setOf(GymWorkoutCategory.PUSH_UPPER) }
        val maxSingleBoost = active.maxOf { it.waterBoostLiters }
        val multiWorkoutBonus = if (active.size > 1) 0.25 * (active.size - 1).coerceAtMost(2) else 0.0
        val total = (baseLiters + maxSingleBoost + multiWorkoutBonus).coerceIn(2.2, 5.5)
        return (total * 10.0).roundToInt() / 10.0
    }

    fun buildWaterSchedule(targetLiters: Double): List<Pair<String, String>> {
        val preGymMl = 500
        val duringGymMl = ((targetLiters * 0.22 * 1000.0) / 50.0).roundToInt().coerceIn(500, 950) * 50 / 50
        val postGymMl = 500
        val restDayLiters = ((targetLiters - (preGymMl + duringGymMl + postGymMl) / 1000.0)
            .coerceAtLeast(1.0) * 10.0).roundToInt() / 10.0
        return listOf(
            "Pre-Workout (30m before)" to "${preGymMl} ml plain water + pinch of rock salt/electrolyte if humid",
            "During Workout" to "Sip ${duringGymMl} ml slowly between sets (~150 ml every 15 min)",
            "Post-Workout (within 30m)" to "${postGymMl} ml water along with protein meal/shake",
            "Rest of the Day" to "${restDayLiters} L spread evenly before dinner so sleep stays undisturbed"
        )
    }

    fun buildRecoveryPlan(
        selected: Set<GymWorkoutCategory>,
        latestRecoveryScore: Long? = null
    ): List<GymRecoveryStep> {
        val active = selected.ifEmpty { setOf(GymWorkoutCategory.PUSH_UPPER) }
        val stretchDetail = buildString {
            val parts = mutableListOf<String>()
            if (GymWorkoutCategory.PUSH_UPPER in active) parts += "Chest doorway stretch & triceps overhead hold"
            if (GymWorkoutCategory.PULL_BACK in active) parts += "Child's pose lat stretch & forearm flexors"
            if (GymWorkoutCategory.LEGS_POWER in active) parts += "Quad wall stretch, figure-4 glutes & calf stretch"
            if (GymWorkoutCategory.CORE_ABS in active) parts += "Gentle cobra abdominal stretch"
            if (GymWorkoutCategory.HIIT_CARDIO in active) parts += "5-min slow cooldown walk until HR < 105 BPM"
            if (parts.isEmpty()) parts += "Slow full-body neck, shoulder & hip mobility holds"
            append(parts.joinToString(" • "))
        }
        val sleepNote = if (latestRecoveryScore != null && latestRecoveryScore < 65L) {
            "ZORA Recovery is $latestRecoveryScore/100 — aim for 8h+ sleep tonight and keep tomorrow's load moderate."
        } else {
            "Target 7h 30m–8h 30m deep sleep tonight; muscle fibers repair and grow fastest during Deep & REM sleep."
        }
        return listOf(
            GymRecoveryStep(
                id = "rec_cooldown_stretch",
                title = "Targeted Cool-Down Stretch",
                durationLabel = "6–8 min",
                detail = stretchDetail
            ),
            GymRecoveryStep(
                id = "rec_protein_window",
                title = "Post-Workout Protein + Minerals",
                durationLabel = "Within 45 min",
                detail = "Take 25–35 g lean protein (eggs/chicken/paneer/whey) + banana or tender coconut water to stop muscle breakdown."
            ),
            GymRecoveryStep(
                id = "rec_shower_contrast",
                title = "Warm/Cool Shower & Breath Reset",
                durationLabel = "5 min",
                detail = "Wash off sweat cleanly; finish with 30s cool water & 6 slow box breaths to calm nervous system."
            ),
            GymRecoveryStep(
                id = "rec_sleep_repair",
                title = "Overnight Sleep Recovery",
                durationLabel = "Tonight",
                detail = sleepNote
            )
        )
    }

    fun buildDietPlan(
        goal: GymDietGoal,
        selected: Set<GymWorkoutCategory>,
        waterTargetLiters: Double
    ): List<GymDietMeal> {
        val isMultiOrHeavy = selected.size >= 2 ||
            GymWorkoutCategory.LEGS_POWER in selected ||
            GymWorkoutCategory.HIIT_CARDIO in selected
        return when (goal) {
            GymDietGoal.BALANCED_MUSCLE -> listOf(
                GymDietMeal(
                    id = "meal_pre",
                    timing = "Pre-Workout (45–60 min before)",
                    title = "Clean Energy Fuel",
                    menuItems = "1–2 Bananas or 40g Oats + Black Coffee / 5 Soaked Almonds",
                    macroNote = if (isMultiOrHeavy) "~30g clean carbs for multi/heavy training" else "~22g light fast-digesting carbs"
                ),
                GymDietMeal(
                    id = "meal_post",
                    timing = "Post-Workout (within 45 min)",
                    title = "Muscle Repair Shake / Meal",
                    menuItems = "4 Boiled Egg Whites + 1 Whole Egg (or 100g Paneer / 1 scoop Whey) + 1 Fruit",
                    macroNote = "~28–32g fast protein + potassium"
                ),
                GymDietMeal(
                    id = "meal_breakfast",
                    timing = "Breakfast",
                    title = "Balanced Kerala / High-Protein Start",
                    menuItems = "2 Appam or 3 Idli + Kadala Curry / Egg Roast (low oil) + 1 glass Milk/Curd",
                    macroNote = "~24g protein • steady morning energy"
                ),
                GymDietMeal(
                    id = "meal_lunch",
                    timing = "Lunch",
                    title = "Strength Plate",
                    menuItems = "Measured Matta Rice or 2–3 Chapatis + 150g Grilled Fish/Chicken/Soya + Thoran + Cucumber Salad",
                    macroNote = "~35g protein • micronutrients & fiber"
                ),
                GymDietMeal(
                    id = "meal_snack",
                    timing = "Evening Snack",
                    title = "Sustained Recovery Fuel",
                    menuItems = "Boiled Chickpea / Green Gram Sundal or Roasted Peanuts (handful) + Tender Coconut Water",
                    macroNote = "Electrolytes + ~12g plant protein"
                ),
                GymDietMeal(
                    id = "meal_dinner",
                    timing = "Dinner (2h before sleep)",
                    title = "Light Overnight Repair",
                    menuItems = "2 Wheat Chapatis + 120g Grilled Chicken / Paneer / Dal + Steamed Veggies",
                    macroNote = "Water goal ${String.format(java.util.Locale.US, "%.1f", waterTargetLiters)} L complete before 9 PM"
                )
            )

            GymDietGoal.LEAN_CUT -> listOf(
                GymDietGoal.LEAN_CUT.let {
                    GymDietMeal(
                        id = "meal_pre",
                        timing = "Pre-Workout (30–45 min before)",
                        title = "Light Fat-Burn Primer",
                        menuItems = "1 Small Banana or Apple + Unsweetened Black Coffee / Green Tea",
                        macroNote = "~18g clean carbs • zero heavy fats"
                    )
                },
                GymDietMeal(
                    id = "meal_post",
                    timing = "Post-Workout (within 45 min)",
                    title = "Lean Protein Recovery",
                    menuItems = "5 Boiled Egg Whites (or 1 scoop Whey Isolate in water) + Cucumber/Guava",
                    macroNote = "~25–28g lean protein • ~150 kcal"
                ),
                GymDietMeal(
                    id = "meal_breakfast",
                    timing = "Breakfast",
                    title = "High-Satiety Protein Bowl",
                    menuItems = "2–3 Egg Omlette with Spinach/Tomato + 1 slice Whole Wheat Toast or Oats Porridge",
                    macroNote = "~22g protein • keeps cravings away"
                ),
                GymDietMeal(
                    id = "meal_lunch",
                    timing = "Lunch",
                    title = "Smart Portion Cut Plate",
                    menuItems = "Half-cup Matta Rice or 2 Chapatis + 150g Fish Curry/Grilled Chicken/Tofu + Big Salad + Thoran",
                    macroNote = "Half plate veggies + ~34g protein"
                ),
                GymDietMeal(
                    id = "meal_snack",
                    timing = "Evening Snack",
                    title = "Hydration & Crunch",
                    menuItems = "Sprouts Bowl with Lemon + Green Tea / Buttermilk (Sambharam)",
                    macroNote = "Low calorie • cooling hydration"
                ),
                GymDietMeal(
                    id = "meal_dinner",
                    timing = "Dinner (Light & Early)",
                    title = "Clean Sleep-Friendly Meal",
                    menuItems = "Clear Veg/Chicken Soup + 120g Grilled Paneer/Fish + Stir-fried Broccoli/Beans",
                    macroNote = "Low evening carbs • targets ${String.format(java.util.Locale.US, "%.1f", waterTargetLiters)} L daily water"
                )
            )
        }
    }

    private val MOTIVATION_BANK = listOf(
        "Polichuu! Every rep you finished today built a stronger version of you — stay consistent and fuel up with water & sleep!",
        "Beast mode unlocked! You showed up, crushed %COUNT% exercises, and earned your recovery tonight.",
        "Discipline beats motivation every single day. Session #%TOTAL% logged — proud of your grit!",
        "Strong body, sharper mind! Your muscles grow while you hydrate and sleep well tonight — keep this streak rolling!",
        "Another gym victory in the books! Small daily wins stack up into massive transformations."
    )

    fun pickCompletionMotivation(
        workoutNames: List<String>,
        exercisesDoneCount: Int,
        totalCompletedWorkouts: Int,
        waterLiters: Double,
        waterTargetLiters: Double
    ): String {
        val nextSessionNumber = totalCompletedWorkouts + 1
        val template = MOTIVATION_BANK[totalCompletedWorkouts % MOTIVATION_BANK.size]
        val baseMsg = template
            .replace("%COUNT%", exercisesDoneCount.coerceAtLeast(1).toString())
            .replace("%TOTAL%", nextSessionNumber.toString())
        val workoutTag = workoutNames.joinToString(" + ").ifBlank { "Gym Workout" }
        val hydrationNote = if (waterLiters >= waterTargetLiters) {
            "Hydration target hit (${String.format(java.util.Locale.US, "%.1f", waterLiters)} L)!"
        } else {
            val remaining = ((waterTargetLiters - waterLiters).coerceAtLeast(0.0) * 10.0).roundToInt() / 10.0
            "Sip ${String.format(java.util.Locale.US, "%.1f", remaining)} L more water today for peak recovery."
        }
        return "$baseMsg [$workoutTag • $hydrationNote]"
    }
}
