package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.SleepCalculator
import com.example.gym.GymDietGoal
import com.example.gym.GymWorkoutCategory
import com.example.tracking.DeviceClockSnapshot
import com.example.ui.components.AdaptiveMetricRow
import com.example.ui.components.ExportReportDialog
import com.example.ui.components.GymCompletedCelebrationDialog
import com.example.ui.components.GymDietPlanCard
import com.example.ui.components.GymExercisesChecklistCard
import com.example.ui.components.GymHistoryAndReportCard
import com.example.ui.components.GymHydrationTrackerCard
import com.example.ui.components.GymRecoveryChecklistCard
import com.example.ui.components.GymWorkoutSelectorCard
import com.example.ui.components.SomnaGlowCard
import com.example.ui.components.SomnaResponsiveContainer
import com.example.ui.theme.SomnaBackground
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaCard
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber
import com.example.ui.viewmodel.GymWorkoutUiState
import com.example.ui.viewmodel.SomnaDashboardBundle
import com.example.ui.viewmodel.VitalsSnapshot
import java.util.Locale

private enum class GymSectionTab(val label: String) {
    ALL("All"),
    WORKOUT("Workout"),
    WATER("Water"),
    RECOVERY("Recovery"),
    DIET("Diet"),
    HISTORY("History")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GymWorkoutScreen(
    bundle: SomnaDashboardBundle,
    gymState: GymWorkoutUiState,
    vitals: VitalsSnapshot,
    deviceClock: DeviceClockSnapshot,
    onEnsureGymDate: (String) -> Unit,
    onToggleWorkoutCategory: (GymWorkoutCategory) -> Unit,
    onToggleExerciseChecked: (String) -> Unit,
    onSelectAllExercises: () -> Unit,
    onClearExerciseChecks: () -> Unit,
    onToggleRecoveryStep: (String) -> Unit,
    onAdjustWaterLiters: (Double) -> Unit,
    onAdjustBodyWeightKg: (Int) -> Unit,
    onSelectDietGoal: (GymDietGoal) -> Unit,
    onAdjustDurationMinutes: (Int) -> Unit,
    onCompleteWorkout: () -> Unit,
    onDeleteWorkoutLog: (String) -> Unit,
    onDismissCelebration: () -> Unit,
    onNavigateBack: () -> Unit = {}
) {
    val todayDateKey = SleepCalculator.dateKeyForEpoch(deviceClock.nowMs)
    LaunchedEffect(todayDateKey) {
        onEnsureGymDate(todayDateKey)
    }

    var selectedTab by remember { mutableStateOf(GymSectionTab.ALL) }
    var showExportDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        onNavigateBack()
    }

    val doneToday = gymState.plannedExercises.count { it.id in gymState.active.checkedExerciseIds }

    SomnaResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(SomnaBackground)
    ) { metrics ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = metrics.maxContentWidth)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = metrics.horizontalPadding,
                    vertical = metrics.verticalPadding
                ),
                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                IconButton(
                                    onClick = onNavigateBack,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("gym_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back",
                                        tint = SomnaTextPrimary
                                    )
                                }
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FitnessCenter,
                                            contentDescription = null,
                                            tint = SomnaPrimaryPurple,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "ZORA GYM Studio",
                                            style = if (metrics.isNarrow) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                                            color = SomnaTextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "Workouts, Water (L), Recovery, Diet & Reports",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SomnaTextSecondary
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { showExportDialog = true },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("gym_header_report_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.55f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureAsPdf,
                                    contentDescription = "Export report",
                                    tint = SomnaPrimaryPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        SomnaGlowCard(
                            glowColor = SomnaRecoveryTeal,
                            glowAlpha = 0.14f,
                            contentPadding = metrics.cardPadding
                        ) {
                            AdaptiveMetricRow {
                                SummaryMetricColumn(
                                    label = "Workouts Logged",
                                    value = "${gymState.completedWorkouts.size}",
                                    highlight = SomnaPrimaryPurple
                                )
                                SummaryMetricColumn(
                                    label = "Done Today",
                                    value = "$doneToday / ${gymState.plannedExercises.size}",
                                    highlight = SomnaRecoveryTeal
                                )
                                SummaryMetricColumn(
                                    label = "Water Today",
                                    value = String.format(
                                        Locale.US,
                                        "%.1f / %.1f L",
                                        gymState.active.todayWaterLiters,
                                        gymState.waterTargetLiters
                                    ),
                                    highlight = SomnaWarningAmber
                                )
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GymSectionTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedTab = tab },
                                    label = { Text(tab.label) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("gym_filter_${tab.name.lowercase()}"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SomnaPrimaryPurple.copy(alpha = 0.22f),
                                        selectedLabelColor = SomnaPrimaryPurple,
                                        containerColor = SomnaCard,
                                        labelColor = SomnaTextSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = SomnaBorder,
                                        selectedBorderColor = SomnaPrimaryPurple
                                    )
                                )
                            }
                        }
                    }
                }

                if (metrics.useTwoPane && selectedTab == GymSectionTab.ALL) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                            ) {
                                GymWorkoutSelectorCard(
                                    selectedCategories = gymState.selectedCategories,
                                    onToggleCategory = onToggleWorkoutCategory,
                                    metrics = metrics
                                )
                                GymExercisesChecklistCard(
                                    exercises = gymState.plannedExercises,
                                    checkedIds = gymState.active.checkedExerciseIds,
                                    sessionMinutes = gymState.active.sessionMinutes,
                                    isLogging = gymState.isLoggingWorkout,
                                    onToggleExercise = onToggleExerciseChecked,
                                    onSelectAll = onSelectAllExercises,
                                    onClearAll = onClearExerciseChecks,
                                    onAdjustDuration = onAdjustDurationMinutes,
                                    onCompleteWorkout = onCompleteWorkout,
                                    metrics = metrics
                                )
                                GymHistoryAndReportCard(
                                    logs = gymState.completedWorkouts,
                                    lastMotivation = gymState.active.lastMotivationMessage,
                                    onDeleteLog = onDeleteWorkoutLog,
                                    onOpenReport = { showExportDialog = true },
                                    metrics = metrics
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                            ) {
                                GymHydrationTrackerCard(
                                    waterLiters = gymState.active.todayWaterLiters,
                                    waterTargetLiters = gymState.waterTargetLiters,
                                    bodyWeightKg = gymState.active.bodyWeightKg,
                                    schedule = gymState.waterSchedule,
                                    onAdjustWater = onAdjustWaterLiters,
                                    onAdjustWeight = onAdjustBodyWeightKg,
                                    metrics = metrics
                                )
                                GymRecoveryChecklistCard(
                                    steps = gymState.recoverySteps,
                                    checkedStepIds = gymState.active.checkedRecoveryIds,
                                    latestRecoveryScore = gymState.latestRecoveryScore,
                                    onToggleStep = onToggleRecoveryStep,
                                    metrics = metrics
                                )
                                GymDietPlanCard(
                                    selectedGoal = gymState.active.dietGoal,
                                    meals = gymState.dietMeals,
                                    onSelectGoal = onSelectDietGoal,
                                    metrics = metrics
                                )
                            }
                        }
                    }
                } else {
                    if (selectedTab == GymSectionTab.ALL || selectedTab == GymSectionTab.WORKOUT) {
                        item {
                            GymWorkoutSelectorCard(
                                selectedCategories = gymState.selectedCategories,
                                onToggleCategory = onToggleWorkoutCategory,
                                metrics = metrics
                            )
                        }
                        item {
                            GymExercisesChecklistCard(
                                exercises = gymState.plannedExercises,
                                checkedIds = gymState.active.checkedExerciseIds,
                                sessionMinutes = gymState.active.sessionMinutes,
                                isLogging = gymState.isLoggingWorkout,
                                onToggleExercise = onToggleExerciseChecked,
                                onSelectAll = onSelectAllExercises,
                                onClearAll = onClearExerciseChecks,
                                onAdjustDuration = onAdjustDurationMinutes,
                                onCompleteWorkout = onCompleteWorkout,
                                metrics = metrics
                            )
                        }
                    }

                    if (selectedTab == GymSectionTab.ALL || selectedTab == GymSectionTab.WATER) {
                        item {
                            GymHydrationTrackerCard(
                                waterLiters = gymState.active.todayWaterLiters,
                                waterTargetLiters = gymState.waterTargetLiters,
                                bodyWeightKg = gymState.active.bodyWeightKg,
                                schedule = gymState.waterSchedule,
                                onAdjustWater = onAdjustWaterLiters,
                                onAdjustWeight = onAdjustBodyWeightKg,
                                metrics = metrics
                            )
                        }
                    }

                    if (selectedTab == GymSectionTab.ALL || selectedTab == GymSectionTab.RECOVERY) {
                        item {
                            GymRecoveryChecklistCard(
                                steps = gymState.recoverySteps,
                                checkedStepIds = gymState.active.checkedRecoveryIds,
                                latestRecoveryScore = gymState.latestRecoveryScore,
                                onToggleStep = onToggleRecoveryStep,
                                metrics = metrics
                            )
                        }
                    }

                    if (selectedTab == GymSectionTab.ALL || selectedTab == GymSectionTab.DIET) {
                        item {
                            GymDietPlanCard(
                                selectedGoal = gymState.active.dietGoal,
                                meals = gymState.dietMeals,
                                onSelectGoal = onSelectDietGoal,
                                metrics = metrics
                            )
                        }
                    }

                    if (selectedTab == GymSectionTab.ALL || selectedTab == GymSectionTab.HISTORY) {
                        item {
                            GymHistoryAndReportCard(
                                logs = gymState.completedWorkouts,
                                lastMotivation = gymState.active.lastMotivationMessage,
                                onDeleteLog = onDeleteWorkoutLog,
                                onOpenReport = { showExportDialog = true },
                                metrics = metrics
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }

    gymState.latestCompletionBanner?.let { banner ->
        GymCompletedCelebrationDialog(
            banner = banner,
            onDismiss = onDismissCelebration
        )
    }

    if (showExportDialog) {
        ExportReportDialog(
            bundle = bundle,
            vitals = vitals,
            onDismiss = { showExportDialog = false }
        )
    }
}
