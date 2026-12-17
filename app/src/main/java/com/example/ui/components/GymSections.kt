package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.GymWorkoutLog
import com.example.domain.SleepCalculator
import com.example.gym.GymDietGoal
import com.example.gym.GymDietMeal
import com.example.gym.GymExerciseItem
import com.example.gym.GymRecoveryStep
import com.example.gym.GymWorkoutCategory
import com.example.ui.theme.SomnaBackground
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaCard
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber
import com.example.ui.viewmodel.GymCompletionBanner
import java.util.Locale

@Composable
fun GymCompletedCelebrationDialog(
    banner: GymCompletionBanner,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SomnaElevatedCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = SomnaWarningAmber,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        text = "Workout Complete!",
                        style = MaterialTheme.typography.titleLarge,
                        color = SomnaTextPrimary
                    )
                    Text(
                        text = banner.workoutNames.joinToString(" + "),
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaRecoveryTeal
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SomnaPrimaryPurple.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = SomnaPrimaryPurple,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "MOTIVATION FOR YOU",
                                style = MaterialTheme.typography.labelSmall,
                                color = SomnaPrimaryPurple,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = banner.motivationMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SomnaTextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                AdaptiveMetricRow {
                    Column {
                        Text("Exercises Done", style = MaterialTheme.typography.labelSmall, color = SomnaTextSecondary)
                        Text("${banner.exercisesCompletedCount}", style = MaterialTheme.typography.titleMedium, color = SomnaRecoveryTeal)
                    }
                    Column {
                        Text("Duration", style = MaterialTheme.typography.labelSmall, color = SomnaTextSecondary)
                        Text("${banner.durationMinutes} min", style = MaterialTheme.typography.titleMedium, color = SomnaPrimaryPurple)
                    }
                    Column {
                        Text("Water Intake", style = MaterialTheme.typography.labelSmall, color = SomnaTextSecondary)
                        Text(
                            text = String.format(Locale.US, "%.1f / %.1f L", banner.waterLiters, banner.waterTargetLiters),
                            style = MaterialTheme.typography.titleMedium,
                            color = SomnaWarningAmber
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("gym_celebration_ok_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SomnaPrimaryPurple,
                    contentColor = SomnaOnAccent
                )
            ) {
                Text("Keep Crushing It!")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GymWorkoutSelectorCard(
    selectedCategories: Set<GymWorkoutCategory>,
    onToggleCategory: (GymWorkoutCategory) -> Unit,
    metrics: SomnaLayoutMetrics
) {
    SomnaGlowCard(
        glowColor = SomnaPrimaryPurple,
        glowAlpha = 0.16f,
        contentPadding = metrics.cardPadding
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "1. Choose Today's Workout(s)",
                    style = MaterialTheme.typography.titleMedium,
                    color = SomnaTextPrimary
                )
                Text(
                    text = "Multi-select supported — tap 1 or more workouts to combine into today's plan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )
            }
            SomnaStatusBadge(
                text = "${selectedCategories.size} Selected",
                icon = Icons.Rounded.FitnessCenter,
                tint = SomnaPrimaryPurple
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GymWorkoutCategory.entries.forEach { cat ->
                val selected = cat in selectedCategories
                Surface(
                    onClick = { onToggleCategory(cat) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) SomnaPrimaryPurple.copy(alpha = 0.2f) else SomnaElevatedCard,
                    border = BorderStroke(
                        1.dp,
                        if (selected) SomnaPrimaryPurple else SomnaBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth(if (metrics.isUltraNarrow) 1f else 0.48f)
                        .testTag("gym_category_${cat.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (selected) SomnaPrimaryPurple else SomnaTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cat.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) SomnaPrimaryPurple else SomnaTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${cat.subtitle} • ~${cat.estMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = SomnaTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GymExercisesChecklistCard(
    exercises: List<GymExerciseItem>,
    checkedIds: Set<String>,
    sessionMinutes: Int,
    isLogging: Boolean,
    onToggleExercise: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearAll: () -> Unit,
    onAdjustDuration: (Int) -> Unit,
    onCompleteWorkout: () -> Unit,
    metrics: SomnaLayoutMetrics
) {
    val doneCount = exercises.count { it.id in checkedIds }
    SomnaGlowCard(
        glowColor = SomnaRecoveryTeal,
        glowAlpha = 0.14f,
        contentPadding = metrics.cardPadding
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "2. What To Do ($doneCount/${exercises.size} Done)",
                    style = MaterialTheme.typography.titleMedium,
                    color = SomnaTextPrimary
                )
                Text(
                    text = "Tick exercises as you finish sets & rest cleanly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )
            }
            Row {
                TextButton(
                    onClick = onSelectAll,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Check All", color = SomnaRecoveryTeal)
                }
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Clear", color = SomnaTextSecondary)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        exercises.forEach { item ->
            val checked = item.id in checkedIds
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (checked) SomnaRecoveryTeal.copy(alpha = 0.1f) else SomnaElevatedCard,
                border = BorderStroke(
                    1.dp,
                    if (checked) SomnaRecoveryTeal.copy(alpha = 0.5f) else SomnaBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onToggleExercise(item.id) }
                    .testTag("gym_exercise_${item.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleExercise(item.id) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = SomnaRecoveryTeal,
                            uncheckedColor = SomnaTextSecondary,
                            checkmarkColor = SomnaOnAccent
                        )
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = SomnaTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${item.setsAndReps} • ${item.restInfo} • ${item.targetMuscle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SomnaPrimaryPurple
                        )
                        Text(
                            text = "Form tip: ${item.formTip}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SomnaTextSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SomnaBackground,
            border = BorderStroke(1.dp, SomnaBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Workout Duration",
                    style = MaterialTheme.typography.labelLarge,
                    color = SomnaTextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { onAdjustDuration(-5) },
                        modifier = Modifier.height(48.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("-5m", color = SomnaTextPrimary)
                    }
                    Text(
                        text = "$sessionMinutes min",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaPrimaryPurple,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = { onAdjustDuration(5) },
                        modifier = Modifier.height(48.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("+5m", color = SomnaTextPrimary)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onCompleteWorkout,
            enabled = !isLogging,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("complete_gym_workout_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SomnaRecoveryTeal,
                contentColor = SomnaOnAccent
            )
        ) {
            if (isLogging) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = SomnaOnAccent,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text("Logging Workout...")
            } else {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Complete & Log Workout", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun GymHydrationTrackerCard(
    waterLiters: Double,
    waterTargetLiters: Double,
    bodyWeightKg: Int,
    schedule: List<Pair<String, String>>,
    onAdjustWater: (Double) -> Unit,
    onAdjustWeight: (Int) -> Unit,
    metrics: SomnaLayoutMetrics
) {
    val progress = (waterLiters / waterTargetLiters.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
    SomnaGlowCard(
        modifier = Modifier.testTag("gym_water_card"),
        glowColor = SomnaPrimaryPurple,
        glowAlpha = 0.14f,
        contentPadding = metrics.cardPadding
    ) {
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
                Icon(
                    imageVector = Icons.Rounded.WaterDrop,
                    contentDescription = null,
                    tint = SomnaRecoveryTeal,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "3. Water Intake Target (Liters)",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "%.1f L drunk today / %.1f L goal",
                            waterLiters,
                            waterTargetLiters
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (waterLiters >= waterTargetLiters) SomnaRecoveryTeal else SomnaTextSecondary
                    )
                }
            }
            SomnaStatusBadge(
                text = "${(progress * 100).toInt()}%",
                icon = Icons.Rounded.WaterDrop,
                tint = SomnaRecoveryTeal
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = SomnaRecoveryTeal,
            trackColor = SomnaBorder
        )

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onAdjustWater(-0.25) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("gym_water_minus_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("-250 ml", color = SomnaTextPrimary, maxLines = 1)
            }
            Button(
                onClick = { onAdjustWater(0.25) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("gym_water_plus_250_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SomnaRecoveryTeal,
                    contentColor = SomnaOnAccent
                )
            ) {
                Text("+250 ml", maxLines = 1)
            }
            Button(
                onClick = { onAdjustWater(0.5) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("gym_water_plus_500_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SomnaPrimaryPurple,
                    contentColor = SomnaOnAccent
                )
            ) {
                Text("+500 ml", maxLines = 1)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SomnaElevatedCard,
            border = BorderStroke(1.dp, SomnaBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Body Weight: $bodyWeightKg kg",
                    style = MaterialTheme.typography.labelLarge,
                    color = SomnaTextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { onAdjustWeight(-2) },
                        modifier = Modifier.height(48.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) { Text("-2 kg") }
                    OutlinedButton(
                        onClick = { onAdjustWeight(2) },
                        modifier = Modifier.height(48.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) { Text("+2 kg") }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        schedule.forEach { (slot, tip) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("•", color = SomnaRecoveryTeal, style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "$slot: $tip",
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )
            }
        }
    }
}

@Composable
fun GymRecoveryChecklistCard(
    steps: List<GymRecoveryStep>,
    checkedStepIds: Set<String>,
    latestRecoveryScore: Long?,
    onToggleStep: (String) -> Unit,
    metrics: SomnaLayoutMetrics
) {
    SomnaGlowCard(
        glowColor = SomnaWarningAmber,
        glowAlpha = 0.12f,
        contentPadding = metrics.cardPadding
    ) {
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
                Icon(
                    imageVector = Icons.Rounded.SelfImprovement,
                    contentDescription = null,
                    tint = SomnaWarningAmber,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "4. Post-Workout Recovery Plan",
                    style = MaterialTheme.typography.titleMedium,
                    color = SomnaTextPrimary
                )
            }
            if (latestRecoveryScore != null) {
                Text(
                    text = "ZORA $latestRecoveryScore/100",
                    style = MaterialTheme.typography.labelMedium,
                    color = SomnaRecoveryTeal
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        steps.forEach { step ->
            val checked = step.id in checkedStepIds
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (checked) SomnaWarningAmber.copy(alpha = 0.1f) else SomnaElevatedCard,
                border = BorderStroke(
                    1.dp,
                    if (checked) SomnaWarningAmber.copy(alpha = 0.55f) else SomnaBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onToggleStep(step.id) }
                    .testTag("gym_recovery_${step.id}")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleStep(step.id) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = SomnaWarningAmber,
                            uncheckedColor = SomnaTextSecondary,
                            checkmarkColor = SomnaOnAccent
                        )
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = SomnaTextPrimary
                            )
                            Text(
                                text = step.durationLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = SomnaWarningAmber
                            )
                        }
                        Text(
                            text = step.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = SomnaTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GymDietPlanCard(
    selectedGoal: GymDietGoal,
    meals: List<GymDietMeal>,
    onSelectGoal: (GymDietGoal) -> Unit,
    metrics: SomnaLayoutMetrics
) {
    SomnaGlowCard(
        glowColor = SomnaRecoveryTeal,
        glowAlpha = 0.12f,
        contentPadding = metrics.cardPadding
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Restaurant,
                contentDescription = null,
                tint = SomnaRecoveryTeal,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "5. Daily Gym Diet Plan",
                style = MaterialTheme.typography.titleMedium,
                color = SomnaTextPrimary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = selectedGoal.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = SomnaTextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("gym_diet_goal_selector")
        ) {
            GymDietGoal.entries.forEachIndexed { idx, goal ->
                SegmentedButton(
                    selected = selectedGoal == goal,
                    onClick = { onSelectGoal(goal) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = GymDietGoal.entries.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = SomnaPrimaryPurple.copy(alpha = 0.22f),
                        activeContentColor = SomnaPrimaryPurple,
                        inactiveContainerColor = SomnaCard,
                        inactiveContentColor = SomnaTextSecondary
                    )
                ) {
                    Text(goal.label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        meals.forEach { meal ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SomnaElevatedCard,
                border = BorderStroke(1.dp, SomnaBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = meal.timing,
                            style = MaterialTheme.typography.labelMedium,
                            color = SomnaPrimaryPurple
                        )
                        Text(
                            text = meal.macroNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = SomnaRecoveryTeal
                        )
                    }
                    Text(
                        text = meal.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = SomnaTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = meal.menuItems,
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun GymHistoryAndReportCard(
    logs: List<GymWorkoutLog>,
    lastMotivation: String?,
    onDeleteLog: (String) -> Unit,
    onOpenReport: () -> Unit,
    metrics: SomnaLayoutMetrics
) {
    val totalMinutes = logs.sumOf { it.durationMinutes }
    SomnaGlowCard(
        glowColor = SomnaPrimaryPurple,
        glowAlpha = 0.14f,
        contentPadding = metrics.cardPadding
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "6. Completed Workout Tracking (${logs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = SomnaTextPrimary
                )
                Text(
                    text = "Total logged: ${logs.size} sessions • $totalMinutes training min",
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )
            }
            OutlinedButton(
                onClick = onOpenReport,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("gym_export_report_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.55f))
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = SomnaPrimaryPurple, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Report / PDF", color = SomnaPrimaryPurple, maxLines = 1)
            }
        }

        if (!lastMotivation.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SomnaPrimaryPurple.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Latest Motivation: $lastMotivation",
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextPrimary,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        if (logs.isEmpty()) {
            Text(
                text = "No gym sessions logged yet. Check off exercises above and tap 'Complete & Log Workout' to track workouts & add them to your ZORA report!",
                style = MaterialTheme.typography.bodySmall,
                color = SomnaTextSecondary
            )
        } else {
            logs.take(10).forEach { log ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SomnaElevatedCard,
                    border = BorderStroke(1.dp, SomnaBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "${SleepCalculator.formatShortDate(log.workoutDateKey)} • ${log.workoutNames.joinToString(" + ")}",
                                style = MaterialTheme.typography.titleSmall,
                                color = SomnaTextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%d min • %d/%d exercises • %.1f L / %.1f L water",
                                    log.durationMinutes,
                                    log.exercisesCompleted.size,
                                    log.totalExercisesPlanned.coerceAtLeast(1L),
                                    log.waterIntakeLiters,
                                    log.waterTargetLiters
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = SomnaRecoveryTeal
                            )
                            if (log.exercisesCompleted.isNotEmpty()) {
                                Text(
                                    text = "Did: ${log.exercisesCompleted.take(4).joinToString(", ")}${if (log.exercisesCompleted.size > 4) " (+${log.exercisesCompleted.size - 4} more)" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SomnaTextSecondary
                                )
                            }
                            if (log.motivationMessage.isNotBlank()) {
                                Text(
                                    text = "\"${log.motivationMessage}\"",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SomnaPrimaryPurple
                                )
                            }
                        }
                        IconButton(
                            onClick = { onDeleteLog(log.id) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("gym_delete_${log.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete gym workout log",
                                tint = SomnaSoftRose
                            )
                        }
                    }
                }
            }
        }
    }
}
