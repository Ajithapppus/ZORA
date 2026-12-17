package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ActivityLevel
import com.example.data.model.UserProfile
import com.example.domain.SleepCalculator
import com.example.health.HealthConnectAvailability
import com.example.health.HealthConnectManager
import com.example.tracking.UsageInactivityTracker
import com.example.ui.components.AdaptivePair
import com.example.ui.components.SomnaGlowCard
import com.example.ui.components.SomnaResponsiveContainer
import com.example.ui.theme.SomnaBackground
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber
import com.example.ui.viewmodel.DevicePermissionSnapshot
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    profile: UserProfile?,
    permissions: DevicePermissionSnapshot,
    usageTracker: UsageInactivityTracker,
    healthConnectManager: HealthConnectManager,
    onRefreshPermissions: () -> Unit,
    onCompleteOnboarding: (
        displayName: String,
        age: Long?,
        preferredBedtimeMinutes: Long,
        preferredWakeMinutes: Long,
        sleepGoalMinutes: Long,
        activityLevel: ActivityLevel,
        morningReportNotifEnabled: Boolean,
        bedtimeReminderEnabled: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    var displayName by remember(profile?.displayName) {
        mutableStateOf(profile?.displayName ?: "Sleeper")
    }
    var ageText by remember { mutableStateOf(profile?.age?.toString() ?: "") }
    var goalSliderHours by remember {
        mutableFloatStateOf(((profile?.sleepGoalMinutes ?: 480L) / 60f).coerceIn(6f, 10f))
    }
    var bedtimeMinutes by remember {
        mutableLongStateOf(profile?.preferredBedtimeMinutes ?: (22L * 60L + 45L))
    }
    var wakeMinutes by remember {
        mutableLongStateOf(profile?.preferredWakeMinutes ?: (6L * 60L + 45L))
    }
    var activityLevel by remember {
        mutableStateOf(ActivityLevel.fromRaw(profile?.activityLevel))
    }
    var morningNotifs by remember { mutableStateOf(profile?.morningReportNotifEnabled ?: true) }
    var bedtimeNotifs by remember { mutableStateOf(profile?.bedtimeReminderEnabled ?: true) }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = HealthConnectManager.createPermissionRequestContract()
    ) { _ ->
        onRefreshPermissions()
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onRefreshPermissions()
    }

    BackHandler(enabled = step > 0) {
        step -= 1
    }

    SomnaResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(SomnaBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) { metrics ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = metrics.maxContentWidth)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = metrics.horizontalPadding, vertical = metrics.verticalPadding)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (step > 0) {
                        IconButton(onClick = { step -= 1 }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Previous step",
                                tint = SomnaTextPrimary
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                    Text(
                        text = "Step ${step + 1} of 3",
                        style = MaterialTheme.typography.labelLarge,
                        color = SomnaPrimaryPurple
                    )
                    Spacer(modifier = Modifier.size(48.dp))
                }

                LinearProgressIndicator(
                    progress = { (step + 1) / 3f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = SomnaPrimaryPurple,
                    trackColor = SomnaBorder
                )

                Spacer(modifier = Modifier.height(if (metrics.isShortHeight) 14.dp else 22.dp))

                when (step) {
                    0 -> {
                        Text(
                            text = "Personalize Your Companion",
                            style = if (metrics.isNarrow) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                            color = SomnaTextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "ZORA tailors your morning greetings, recovery baseline, and sleep goals to you.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SomnaTextSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        AdaptivePair(
                            stackVertically = !metrics.useTwoPane,
                            spacing = 18.dp,
                            first = { mod ->
                                Surface(
                                    modifier = mod,
                                    shape = RoundedCornerShape(22.dp),
                                    border = BorderStroke(1.dp, SomnaBorder),
                                    color = SomnaElevatedCard
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_night_orbit_1795427483788),
                                        contentDescription = "Nocturnal Orbit Artwork",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(metrics.heroBannerHeight.coerceIn(120.dp, 210.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            },
                            second = { mod ->
                                Column(modifier = mod) {
                                    OutlinedTextField(
                                        value = displayName,
                                        onValueChange = { displayName = it },
                                        label = { Text("Preferred Name") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_name_input"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = SomnaPrimaryPurple,
                                            unfocusedBorderColor = SomnaBorder,
                                            focusedTextColor = SomnaTextPrimary,
                                            unfocusedTextColor = SomnaTextPrimary
                                        )
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    OutlinedTextField(
                                        value = ageText,
                                        onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                                        label = { Text("Age (optional)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_age_input"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = SomnaPrimaryPurple,
                                            unfocusedBorderColor = SomnaBorder,
                                            focusedTextColor = SomnaTextPrimary,
                                            unfocusedTextColor = SomnaTextPrimary
                                        )
                                    )

                                    Spacer(modifier = Modifier.height(18.dp))
                                    Text(
                                        text = "Daily Activity Level",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SomnaTextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ActivityLevel.entries.forEach { level ->
                                            val selected = level == activityLevel
                                            FilterChip(
                                                selected = selected,
                                                onClick = { activityLevel = level },
                                                label = { Text(level.label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = SomnaPrimaryPurple.copy(alpha = 0.22f),
                                                    selectedLabelColor = SomnaPrimaryPurple
                                                )
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(24.dp))
                                    Button(
                                        onClick = { step = 1 },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("onboarding_next_1"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SomnaPrimaryPurple,
                                            contentColor = SomnaOnAccent
                                        )
                                    ) {
                                        Text("Continue", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        )
                    }



                1 -> {
                    Text(
                        text = "Set Your Sleep Targets",
                        style = if (metrics.isNarrow) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                        color = SomnaTextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "ZORA tracks rest automatically without a fixed bedtime, and uses your targets to measure sleep consistency.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SomnaTextSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    val goalMinutes = (goalSliderHours * 60f).roundToLong()
                    AdaptivePair(
                        stackVertically = !metrics.useTwoPane,
                        spacing = 14.dp,
                        first = { mod ->
                            Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                SomnaGlowCard(glowColor = SomnaPrimaryPurple, contentPadding = metrics.cardPadding) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Nightly Sleep Goal", style = MaterialTheme.typography.titleMedium, color = SomnaTextPrimary)
                                        Text(
                                            text = SleepCalculator.formatDuration(goalMinutes),
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = SomnaPrimaryPurple
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Slider(
                                        value = goalSliderHours,
                                        onValueChange = { goalSliderHours = it },
                                        valueRange = 6f..10f,
                                        steps = 7,
                                        colors = SliderDefaults.colors(
                                            thumbColor = SomnaPrimaryPurple,
                                            activeTrackColor = SomnaPrimaryPurple
                                        )
                                    )
                                }

                                SomnaGlowCard(glowColor = SomnaRecoveryTeal, glowAlpha = 0.1f, contentPadding = metrics.cardPadding) {
                                    Text("Preferred Schedule (Optional)", style = MaterialTheme.typography.titleMedium, color = SomnaTextPrimary)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    TimeAdjustRow(
                                        label = "Target Bedtime",
                                        minutesOfDay = bedtimeMinutes,
                                        onAdjust = { delta ->
                                            bedtimeMinutes = ((bedtimeMinutes + delta) % 1440L + 1440L) % 1440L
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    TimeAdjustRow(
                                        label = "Target Wake-Up",
                                        minutesOfDay = wakeMinutes,
                                        onAdjust = { delta ->
                                            wakeMinutes = ((wakeMinutes + delta) % 1440L + 1440L) % 1440L
                                        }
                                    )
                                }
                            }
                        },
                        second = { mod ->
                            Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                SomnaGlowCard(glowAlpha = 0.08f, contentPadding = metrics.cardPadding) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text("Morning Sleep Reports", style = MaterialTheme.typography.titleMedium, color = SomnaTextPrimary)
                                            Text("Receive your sleep score & daily motivation each morning", style = MaterialTheme.typography.bodySmall, color = SomnaTextSecondary)
                                        }
                                        Switch(
                                            checked = morningNotifs,
                                            onCheckedChange = { morningNotifs = it },
                                            colors = SwitchDefaults.colors(checkedThumbColor = SomnaPrimaryPurple)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text("Gentle Wind-Down Reminders", style = MaterialTheme.typography.titleMedium, color = SomnaTextPrimary)
                                            Text("Silent during sleep hours", style = MaterialTheme.typography.bodySmall, color = SomnaTextSecondary)
                                        }
                                        Switch(
                                            checked = bedtimeNotifs,
                                            onCheckedChange = { bedtimeNotifs = it },
                                            colors = SwitchDefaults.colors(checkedThumbColor = SomnaPrimaryPurple)
                                        )
                                    }
                                }

                                Button(
                                    onClick = { step = 2 },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("onboarding_next_2"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SomnaPrimaryPurple,
                                        contentColor = SomnaOnAccent
                                    )
                                ) {
                                    Text("Continue to Permissions", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    )
                }

                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Automatic Tracking Setup",
                            style = if (metrics.isNarrow) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                            color = SomnaTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onRefreshPermissions) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh permissions",
                                tint = SomnaPrimaryPurple
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Phone inactivity estimates rest windows and is not proof of biological sleep. Grant permissions individually below:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SomnaTextSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    val hcAvailable = permissions.healthConnectAvailability == HealthConnectAvailability.AVAILABLE
                    AdaptivePair(
                        stackVertically = !metrics.useTwoPane,
                        spacing = 12.dp,
                        first = { mod ->
                            Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                PermissionCard(
                                    icon = Icons.Rounded.PhoneAndroid,
                                    title = "Android Usage Access",
                                    description = "Lets ZORA read screen-off (SCREEN_NON_INTERACTIVE) and morning unlock timestamps automatically without battery drain.",
                                    granted = permissions.hasUsageAccess,
                                    actionLabel = if (permissions.hasUsageAccess) "Granted" else "Open Usage Settings",
                                    onAction = {
                                        context.startActivity(usageTracker.openUsageAccessSettingsIntent())
                                    }
                                )
                                PermissionCard(
                                    icon = Icons.Rounded.Favorite,
                                    title = "Health Connect & Wearables",
                                    description = when (permissions.healthConnectAvailability) {
                                        HealthConnectAvailability.AVAILABLE ->
                                            "Imports verified sleep stages, HRV, resting heart rate, and steps from compatible watches."
                                        HealthConnectAvailability.UPDATE_REQUIRED ->
                                            "Health Connect needs an update from Play Store to sync wearable sleep and HRV."
                                        HealthConnectAvailability.UNAVAILABLE ->
                                            "Health Connect is unavailable on this Android version; ZORA will use automatic phone inactivity."
                                    },
                                    granted = permissions.hasHealthConnectPermissions,
                                    actionLabel = when {
                                        permissions.hasHealthConnectPermissions -> "Connected"
                                        permissions.healthConnectAvailability == HealthConnectAvailability.UPDATE_REQUIRED -> "Update Health Connect"
                                        hcAvailable -> "Grant Health Access"
                                        else -> "Unavailable"
                                    },
                                    enabled = hcAvailable || permissions.healthConnectAvailability == HealthConnectAvailability.UPDATE_REQUIRED,
                                    onAction = {
                                        if (permissions.healthConnectAvailability == HealthConnectAvailability.UPDATE_REQUIRED) {
                                            context.startActivity(healthConnectManager.buildInstallOrUpdateIntent())
                                        } else if (hcAvailable) {
                                            hcPermissionLauncher.launch(healthConnectManager.requiredPermissions)
                                        }
                                    }
                                )
                            }
                        },
                        second = { mod ->
                            Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    PermissionCard(
                                        icon = Icons.Rounded.NotificationsActive,
                                        title = "Morning Report Notifications",
                                        description = "Delivers your morning sleep report and uplifting daily motivation after you wake.",
                                        granted = permissions.hasNotificationPermission,
                                        actionLabel = if (permissions.hasNotificationPermission) "Allowed" else "Allow Notifications",
                                        onAction = {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    )
                                }

                                Button(
                                    onClick = {
                                        val goalMin = (goalSliderHours * 60f).roundToLong()
                                        onCompleteOnboarding(
                                            displayName,
                                            ageText.toLongOrNull(),
                                            bedtimeMinutes,
                                            wakeMinutes,
                                            goalMin,
                                            activityLevel,
                                            morningNotifs,
                                            bedtimeNotifs
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("onboarding_finish_button"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SomnaPrimaryPurple,
                                        contentColor = SomnaOnAccent
                                    )
                                ) {
                                    Text("Enter ZORA Dashboard", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
}

@Composable
fun TimeAdjustRow(
    label: String,
    minutesOfDay: Long,
    onAdjust: (Long) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stackCompact = maxWidth < 310.dp
        if (stackCompact) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = label, style = MaterialTheme.typography.bodyMedium, color = SomnaTextSecondary)
                TimeAdjustControls(minutesOfDay = minutesOfDay, onAdjust = onAdjust)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SomnaTextSecondary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                TimeAdjustControls(minutesOfDay = minutesOfDay, onAdjust = onAdjust)
            }
        }
    }
}

@Composable
private fun TimeAdjustControls(
    minutesOfDay: Long,
    onAdjust: (Long) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedButton(
            onClick = { onAdjust(-15L) },
            modifier = Modifier.height(40.dp),
            contentPadding = PaddingValues(horizontal = 10.dp),
            border = BorderStroke(1.dp, SomnaBorder),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text("-15m", color = SomnaTextPrimary, style = MaterialTheme.typography.labelSmall)
        }
        Text(
            text = SleepCalculator.formatMinutesOfDay(minutesOfDay),
            style = MaterialTheme.typography.titleMedium,
            color = SomnaTextPrimary
        )
        OutlinedButton(
            onClick = { onAdjust(15L) },
            modifier = Modifier.height(40.dp),
            contentPadding = PaddingValues(horizontal = 10.dp),
            border = BorderStroke(1.dp, SomnaBorder),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text("+15m", color = SomnaTextPrimary, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun PermissionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    enabled: Boolean = true,
    onAction: () -> Unit
) {
    val accent = if (granted) SomnaRecoveryTeal else SomnaWarningAmber
    SomnaGlowCard(glowColor = accent, glowAlpha = 0.1f) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent)
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = SomnaTextPrimary)
            }
            if (granted) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Granted",
                    tint = SomnaRecoveryTeal
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = description, style = MaterialTheme.typography.bodySmall, color = SomnaTextSecondary)
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onAction,
            enabled = enabled && !granted,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, if (granted) SomnaRecoveryTeal.copy(alpha = 0.4f) else SomnaPrimaryPurple)
        ) {
            Text(
                text = actionLabel,
                color = if (granted) SomnaRecoveryTeal else SomnaPrimaryPurple,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
