package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.SomnaAuthManager
import com.example.data.local.ProfileAvatarStorage
import com.example.data.local.SleepGoalPreferences
import com.example.data.model.ConnectedDevice
import com.example.data.model.DeviceSource
import com.example.data.model.DeviceSyncStatus
import com.example.data.model.UserProfile
import com.example.domain.AppApkDistributor
import com.example.domain.SleepCalculator
import com.example.health.HealthConnectAvailability
import com.example.health.HealthConnectManager
import com.example.health.SmartwatchConnectionState
import com.example.tracking.PendingRestState
import com.example.tracking.UsageInactivityTracker
import com.example.ui.components.CustomColorPickerDialog
import com.example.ui.components.DownloadZoraAppDialog
import com.example.ui.components.ExportReportDialog
import com.example.ui.components.ScoreBarConfig
import com.example.ui.components.ScoreBarModel
import com.example.ui.components.ScoreBarStylePickerDialog
import com.example.ui.components.SleepGoalSetting
import com.example.ui.components.SomnaGlowCard
import com.example.ui.components.SomnaLayoutMetrics
import com.example.ui.components.SomnaResponsiveContainer
import com.example.ui.components.SomnaStatusBadge
import com.example.ui.theme.SomnaBackground
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaThemeOption
import com.example.ui.theme.SomnaWarningAmber
import com.example.ui.theme.formatColorHex
import com.example.ui.theme.palette
import com.example.ui.viewmodel.DevicePermissionSnapshot
import com.example.ui.viewmodel.SomnaDashboardBundle
import com.example.ui.viewmodel.SomnaViewModel
import com.example.ui.viewmodel.VitalsSnapshot
import kotlin.math.roundToLong

@Composable
fun ProfileDevicesScreen(
    bundle: SomnaDashboardBundle,
    pendingState: PendingRestState = PendingRestState(),
    permissions: DevicePermissionSnapshot,
    vitals: VitalsSnapshot,
    sleepGoalPreferences: SleepGoalPreferences = SleepGoalPreferences(),
    smartwatchState: SmartwatchConnectionState,
    usageTracker: UsageInactivityTracker,
    healthConnectManager: HealthConnectManager,
    onRefreshPermissions: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenConnectSmartwatch: () -> Unit,
    onDisconnectSmartwatch: (deviceId: String?) -> Unit,
    onSaveSleepGoalPreferences: (Long, Long) -> Unit = { _, _ -> },
    onUpdateGoals: (Long, Long, Long, Long, Long) -> Unit,
    onUpdateNotifications: (Boolean, Boolean) -> Unit,
    onOpenSleepSettings: () -> Unit = {},
    isNightMode: Boolean = pendingState.nightModeEnabled,
    onToggleNightMode: (Boolean) -> Unit = {},
    clickSoundsEnabled: Boolean = pendingState.clickSoundsEnabled,
    onToggleClickSounds: (Boolean) -> Unit = {},
    selectedThemeOption: SomnaThemeOption = SomnaThemeOption.fromRaw(pendingState.themeOption),
    onSelectThemeOption: (SomnaThemeOption) -> Unit = {},
    customAccentArgb: Long? = pendingState.customAccentArgb,
    onSetCustomAccentArgb: (Long?) -> Unit = {},
    scoreBarModel: ScoreBarModel = ScoreBarModel.fromRaw(pendingState.scoreBarModel),
    scoreBarConfig: ScoreBarConfig = pendingState.toScoreBarConfig().copy(model = scoreBarModel),
    onSelectScoreBarModel: (ScoreBarModel) -> Unit = {},
    onUpdateScoreBarConfig: (ScoreBarConfig) -> Unit = { onSelectScoreBarModel(it.model) },
    onResetScoreBarConfig: () -> Unit = { onUpdateScoreBarConfig(ScoreBarConfig()) },
    githubDownloadUrl: String = pendingState.githubDownloadUrl,
    onSaveGithubDownloadUrl: (String) -> Unit = {},
    avatarPath: String? = null,
    onPickProfileImage: (Uri) -> Unit = {},
    onRemoveProfileImage: () -> Unit = {},
    onUpdateDisplayName: (String) -> Unit = {},
    onSignOut: (performAuthSignOut: () -> Unit) -> Unit = { perform -> perform() },
    onDeleteAccountData: (onComplete: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val profile = bundle.profile

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showAvatarOptionsDialog by remember { mutableStateOf(false) }
    var showCustomColorPicker by remember { mutableStateOf(false) }
    var showGoalsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showDownloadAppDialog by remember { mutableStateOf(false) }
    var showScoreBarPicker by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        if (pickedUri != null) {
            onPickProfileImage(pickedUri)
        }
    }

    val launchPhotoPicker: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = HealthConnectManager.createPermissionRequestContract()
    ) { _ ->
        onRefreshPermissions()
    }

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
                if (metrics.useTwoPane) {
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
                                ProfileHeaderCard(
                                    profile = profile,
                                    avatarPath = avatarPath,
                                    metrics = metrics,
                                    onEditNameClick = { showEditNameDialog = true },
                                    onAvatarClick = {
                                        if (ProfileAvatarStorage.resolveConfinedAvatarFile(context, avatarPath) != null) {
                                            showAvatarOptionsDialog = true
                                        } else {
                                            launchPhotoPicker()
                                        }
                                    }
                                )
                                ConnectedDevicesCard(
                                    connectedDevices = bundle.connectedDevices,
                                    permissions = permissions,
                                    smartwatchState = smartwatchState,
                                    usageTracker = usageTracker,
                                    healthConnectManager = healthConnectManager,
                                    metrics = metrics,
                                    onSyncNow = onSyncNow,
                                    onOpenConnectSmartwatch = onOpenConnectSmartwatch,
                                    onDisconnectSmartwatch = onDisconnectSmartwatch,
                                    onLaunchHcPermissions = {
                                        hcPermissionLauncher.launch(healthConnectManager.requiredPermissions)
                                    }
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                            ) {
                                SleepGoalSetting(
                                    preferences = sleepGoalPreferences,
                                    latestSession = bundle.sessions.firstOrNull(),
                                    onSavePreferences = onSaveSleepGoalPreferences,
                                    onEditNightWindow = { showGoalsDialog = true },
                                    contentPadding = metrics.cardPadding
                                )
                                SleepControlSettingsEntryCard(
                                    profile = profile,
                                    pendingState = pendingState,
                                    metrics = metrics,
                                    onOpenSleepSettings = onOpenSleepSettings
                                )
                                DisplayComfortCard(
                                    isNightMode = isNightMode,
                                    clickSoundsEnabled = clickSoundsEnabled,
                                    selectedThemeOption = selectedThemeOption,
                                    customAccentArgb = customAccentArgb,
                                    scoreBarConfig = scoreBarConfig,
                                    metrics = metrics,
                                    onToggleNightMode = onToggleNightMode,
                                    onToggleClickSounds = onToggleClickSounds,
                                    onSelectThemeOption = onSelectThemeOption,
                                    onOpenCustomColorPicker = { showCustomColorPicker = true },
                                    onOpenScoreBarPicker = { showScoreBarPicker = true }
                                )
                                NotificationsSettingsCard(
                                    profile = profile,
                                    metrics = metrics,
                                    onUpdateNotifications = onUpdateNotifications
                                )
                                DownloadShareAppCard(
                                    githubDownloadUrl = githubDownloadUrl,
                                    metrics = metrics,
                                    onOpenDownloadDialog = { showDownloadAppDialog = true }
                                )
                                PrivacyAndAccountCard(
                                    metrics = metrics,
                                    onOpenExportDialog = { showExportDialog = true },
                                    onShowPrivacy = { showPrivacyDialog = true },
                                    onSignOut = {
                                        onSignOut {
                                            SomnaAuthManager.signOut(credentialManager, scope)
                                        }
                                    },
                                    onRequestDelete = { showDeleteConfirm = true }
                                )
                            }
                        }
                    }
                } else {
                    item {
                        ProfileHeaderCard(
                            profile = profile,
                            avatarPath = avatarPath,
                            metrics = metrics,
                            onEditNameClick = { showEditNameDialog = true },
                            onAvatarClick = {
                                if (ProfileAvatarStorage.resolveConfinedAvatarFile(context, avatarPath) != null) {
                                    showAvatarOptionsDialog = true
                                } else {
                                    launchPhotoPicker()
                                }
                            }
                        )
                    }
                    item {
                        ConnectedDevicesCard(
                            connectedDevices = bundle.connectedDevices,
                            permissions = permissions,
                            smartwatchState = smartwatchState,
                            usageTracker = usageTracker,
                            healthConnectManager = healthConnectManager,
                            metrics = metrics,
                            onSyncNow = onSyncNow,
                            onOpenConnectSmartwatch = onOpenConnectSmartwatch,
                            onDisconnectSmartwatch = onDisconnectSmartwatch,
                            onLaunchHcPermissions = {
                                hcPermissionLauncher.launch(healthConnectManager.requiredPermissions)
                            }
                        )
                    }
                    item {
                        SleepGoalSetting(
                            preferences = sleepGoalPreferences,
                            latestSession = bundle.sessions.firstOrNull(),
                            onSavePreferences = onSaveSleepGoalPreferences,
                            onEditNightWindow = { showGoalsDialog = true },
                            contentPadding = metrics.cardPadding
                        )
                    }
                    item {
                        SleepControlSettingsEntryCard(
                            profile = profile,
                            pendingState = pendingState,
                            metrics = metrics,
                            onOpenSleepSettings = onOpenSleepSettings
                        )
                    }
                    item {
                        DisplayComfortCard(
                            isNightMode = isNightMode,
                            clickSoundsEnabled = clickSoundsEnabled,
                            selectedThemeOption = selectedThemeOption,
                            customAccentArgb = customAccentArgb,
                            scoreBarConfig = scoreBarConfig,
                            metrics = metrics,
                            onToggleNightMode = onToggleNightMode,
                            onToggleClickSounds = onToggleClickSounds,
                            onSelectThemeOption = onSelectThemeOption,
                            onOpenCustomColorPicker = { showCustomColorPicker = true },
                            onOpenScoreBarPicker = { showScoreBarPicker = true }
                        )
                    }
                    item {
                        NotificationsSettingsCard(
                            profile = profile,
                            metrics = metrics,
                            onUpdateNotifications = onUpdateNotifications
                        )
                    }
                    item {
                        DownloadShareAppCard(
                            githubDownloadUrl = githubDownloadUrl,
                            metrics = metrics,
                            onOpenDownloadDialog = { showDownloadAppDialog = true }
                        )
                    }
                    item {
                        PrivacyAndAccountCard(
                            metrics = metrics,
                            onOpenExportDialog = { showExportDialog = true },
                            onShowPrivacy = { showPrivacyDialog = true },
                            onSignOut = {
                                onSignOut {
                                    SomnaAuthManager.signOut(credentialManager, scope)
                                }
                            },
                            onRequestDelete = { showDeleteConfirm = true }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }

    if (showEditNameDialog) {
        EditProfileNameDialog(
            initialName = profile?.displayName ?: "Sleeper",
            onDismiss = { showEditNameDialog = false },
            onSave = { updatedName ->
                onUpdateDisplayName(updatedName)
                showEditNameDialog = false
            }
        )
    }

    if (showAvatarOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showAvatarOptionsDialog = false },
            containerColor = SomnaElevatedCard,
            title = {
                Text(
                    text = "Profile Photo",
                    color = SomnaTextPrimary,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose a new photo from your gallery or remove the current photo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary
                    )
                    Button(
                        onClick = {
                            showAvatarOptionsDialog = false
                            launchPhotoPicker()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("profile_avatar_choose_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SomnaPrimaryPurple,
                            contentColor = SomnaOnAccent
                        )
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Choose New Photo")
                    }
                    OutlinedButton(
                        onClick = {
                            showAvatarOptionsDialog = false
                            onRemoveProfileImage()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("profile_avatar_remove_button"),
                        border = BorderStroke(1.dp, SomnaSoftRose.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = SomnaSoftRose, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Remove Photo", color = SomnaSoftRose)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showAvatarOptionsDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close", color = SomnaTextSecondary)
                }
            }
        )
    }

    if (showCustomColorPicker) {
        val currentPrimaryArgb = 0xFF000000L or (SomnaPrimaryPurple.toArgb().toLong() and 0xFFFFFFL)
        CustomColorPickerDialog(
            initialAccentArgb = customAccentArgb ?: currentPrimaryArgb,
            hasActiveCustomColor = customAccentArgb != null,
            onDismiss = { showCustomColorPicker = false },
            onApplyColor = { argb ->
                onSetCustomAccentArgb(argb)
                showCustomColorPicker = false
            },
            onResetDefault = {
                onSetCustomAccentArgb(null)
            }
        )
    }

    if (showScoreBarPicker) {
        ScoreBarStylePickerDialog(
            selectedConfig = scoreBarConfig,
            previewSleepScore = bundle.sessions.firstOrNull()?.sleepScore,
            previewRecoveryScore = bundle.recoveryRecords.firstOrNull()?.recoveryScore,
            onUpdateConfig = onUpdateScoreBarConfig,
            onResetDefault = onResetScoreBarConfig,
            onDismiss = { showScoreBarPicker = false }
        )
    }

    if (showDownloadAppDialog) {
        DownloadZoraAppDialog(
            savedGithubUrl = githubDownloadUrl,
            onSaveGithubUrl = onSaveGithubDownloadUrl,
            onDismiss = { showDownloadAppDialog = false }
        )
    }

    if (showGoalsDialog) {
        GoalsEditorDialog(
            initialGoalMin = sleepGoalPreferences.targetSleepDurationMinutes,
            initialBedtimeMin = sleepGoalPreferences.targetBedtimeMinutes,
            initialWakeMin = profile?.preferredWakeMinutes ?: sleepGoalPreferences.suggestedWakeTimeMinutes,
            initialWindowStartMin = profile?.nightWindowStartMinutes ?: (22L * 60L),
            initialWindowEndMin = profile?.nightWindowEndMinutes ?: (11L * 60L),
            onDismiss = { showGoalsDialog = false },
            onSave = { goal, bed, wake, wStart, wEnd ->
                onUpdateGoals(goal, bed, wake, wStart, wEnd)
                showGoalsDialog = false
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = SomnaElevatedCard,
            title = { Text("ZORA Privacy & Terms", color = SomnaTextPrimary) },
            text = {
                Text(
                    "1. Transparent Inactivity Tracking: ZORA reads Android UsageEvents (screen on/off & foreground transitions) strictly within your nighttime window when Usage Access is granted. ZORA never records audio, video, or keystrokes.\n\n" +
                        "2. Honest Measurements: Phone inactivity estimates rest windows and is clearly labeled separately from Health Connect wearable sleep stages.\n\n" +
                        "3. Cloud Isolation: Your sleep and recovery records are encrypted in transit and isolated strictly to your Google account. You may export or delete all cloud data at any time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close", color = SomnaPrimaryPurple)
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = SomnaElevatedCard,
            title = { Text("Delete All Cloud Sleep Data?", color = SomnaSoftRose) },
            text = {
                Text(
                    "This permanently deletes your ZORA profile, sleep sessions, recovery records, motivation history, and achievements, then signs you out.",
                    color = SomnaTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccountData {
                            SomnaAuthManager.signOut(credentialManager, scope)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SomnaSoftRose, contentColor = SomnaOnAccent)
                ) {
                    Text("Delete Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = SomnaTextSecondary)
                }
            }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileHeaderCard(
    profile: UserProfile?,
    avatarPath: String?,
    metrics: SomnaLayoutMetrics,
    onEditNameClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val context = LocalContext.current
    val avatarBitmap = remember(avatarPath) {
        ProfileAvatarStorage.resolveConfinedAvatarFile(context, avatarPath)?.let { confinedFile ->
            runCatching { BitmapFactory.decodeFile(confinedFile.absolutePath)?.asImageBitmap() }.getOrNull()
        }
    }

    SomnaGlowCard(glowColor = SomnaPrimaryPurple, glowAlpha = 0.16f, contentPadding = metrics.cardPadding) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (metrics.isNarrow) 56.dp else 64.dp)
                        .testTag("profile_avatar_edit_button")
                        .clip(CircleShape)
                        .clickable(
                            onClickLabel = if (avatarBitmap != null) "Change profile photo" else "Add profile photo",
                            onClick = onAvatarClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SomnaPrimaryPurple.copy(alpha = 0.2f),
                        border = BorderStroke(1.5.dp, SomnaPrimaryPurple),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap,
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "Add profile photo",
                                    tint = SomnaPrimaryPurple,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = SomnaPrimaryPurple,
                        border = BorderStroke(1.5.dp, SomnaElevatedCard),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AddAPhoto,
                                contentDescription = if (avatarBitmap != null) "Change profile photo" else "Add profile photo",
                                tint = SomnaOnAccent,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = profile?.displayName ?: "Sleeper",
                            style = MaterialTheme.typography.titleLarge,
                            color = SomnaTextPrimary
                        )
                        IconButton(
                            onClick = onEditNameClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("profile_edit_name_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit profile name",
                                tint = SomnaPrimaryPurple,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = profile?.email ?: "Google Cloud Synced",
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary
                    )
                }
            }
            SomnaStatusBadge(
                text = "${profile?.streakCount ?: 0L}d Streak",
                icon = Icons.Rounded.Schedule,
                tint = SomnaRecoveryTeal
            )
        }
    }
}

@Composable
private fun ConnectedDevicesCard(
    connectedDevices: List<ConnectedDevice>,
    permissions: DevicePermissionSnapshot,
    smartwatchState: SmartwatchConnectionState,
    usageTracker: UsageInactivityTracker,
    healthConnectManager: HealthConnectManager,
    metrics: SomnaLayoutMetrics,
    onSyncNow: () -> Unit,
    onOpenConnectSmartwatch: () -> Unit,
    onDisconnectSmartwatch: (deviceId: String?) -> Unit,
    onLaunchHcPermissions: () -> Unit
) {
    val context = LocalContext.current
    val savedWatches = connectedDevices.filter { it.platformSource == DeviceSource.WEAR_OS.name }
    val activeBle = smartwatchState as? SmartwatchConnectionState.Connected

    SomnaGlowCard(glowColor = SomnaRecoveryTeal, glowAlpha = 0.12f, contentPadding = metrics.cardPadding) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Connected Devices & Sensors",
                style = MaterialTheme.typography.titleMedium,
                color = SomnaTextPrimary,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onSyncNow) {
                Icon(Icons.Rounded.Sync, contentDescription = null, tint = SomnaRecoveryTeal, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Sync", color = SomnaRecoveryTeal)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        DeviceIntegrationRow(
            icon = Icons.Rounded.PhoneAndroid,
            title = "Android Phone Activity (UsageStats)",
            statusText = if (permissions.hasUsageAccess) "Connected" else "Permission Needed",
            isConnected = permissions.hasUsageAccess,
            actionText = if (permissions.hasUsageAccess) "Settings" else "Grant",
            onAction = { runCatching { context.startActivity(usageTracker.openUsageAccessSettingsIntent()) } }
        )

        Spacer(modifier = Modifier.height(12.dp))

        val hcConnected = permissions.hasHealthConnectPermissions
        val hcAvailable = permissions.healthConnectAvailability == HealthConnectAvailability.AVAILABLE
        DeviceIntegrationRow(
            icon = Icons.Rounded.Favorite,
            title = "Android Health Connect",
            statusText = when {
                hcConnected -> "Connected"
                permissions.healthConnectAvailability == HealthConnectAvailability.UPDATE_REQUIRED -> "Update Required"
                hcAvailable -> "Permission Needed"
                else -> "Unavailable on API < 28"
            },
            isConnected = hcConnected,
            actionText = if (hcConnected) "Manage" else if (hcAvailable) "Connect" else "Info",
            onAction = {
                when {
                    hcConnected -> runCatching { context.startActivity(healthConnectManager.buildHealthConnectSettingsIntent()) }
                    permissions.healthConnectAvailability == HealthConnectAvailability.UPDATE_REQUIRED ->
                        runCatching { context.startActivity(healthConnectManager.buildInstallOrUpdateIntent()) }
                    hcAvailable -> onLaunchHcPermissions()
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        val watchSummaryText = when {
            activeBle != null -> buildList {
                activeBle.liveHeartRateBpm?.let { add("$it BPM") }
                activeBle.batteryPercent?.let { add("Battery $it%") }
                if (isEmpty()) add("BLE Connected")
            }.joinToString(" • ")
            savedWatches.isNotEmpty() -> {
                val first = savedWatches.first()
                "${first.deviceName} (${DeviceSyncStatus.fromRaw(first.syncStatus).label})"
            }
            hcConnected -> "Ready to pair via Bluetooth or Health Connect"
            else -> "Tap Connect to pair your smartwatch"
        }

        DeviceIntegrationRow(
            icon = Icons.Rounded.Watch,
            title = activeBle?.deviceName ?: "Smartwatch (BLE / Wear OS)",
            statusText = watchSummaryText,
            isConnected = activeBle != null || savedWatches.any { it.syncStatus == DeviceSyncStatus.CONNECTED.name },
            actionText = if (activeBle != null) "Manage" else "Connect",
            buttonTestTag = "profile_connect_smartwatch_button",
            onAction = onOpenConnectSmartwatch
        )

        if (savedWatches.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            savedWatches.forEach { watch ->
                val status = DeviceSyncStatus.fromRaw(watch.syncStatus)
                DeviceIntegrationRow(
                    icon = Icons.Rounded.Watch,
                    title = watch.deviceName,
                    statusText = status.label,
                    isConnected = status == DeviceSyncStatus.CONNECTED,
                    actionText = "Remove",
                    onAction = { onDisconnectSmartwatch(watch.id) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}


@Composable
private fun SleepControlSettingsEntryCard(
    profile: UserProfile?,
    pendingState: PendingRestState,
    metrics: SomnaLayoutMetrics,
    onOpenSleepSettings: () -> Unit
) {
    val startMin = (profile?.nightWindowStartMinutes ?: pendingState.nightWindowStartMinutes)
        .coerceIn(0L, 1439L)
    val endMin = (profile?.nightWindowEndMinutes ?: pendingState.nightWindowEndMinutes)
        .coerceIn(0L, 1439L)
    val durationMin = pendingState.minScreenOffMinutes.coerceIn(30L, 360L)
    val startLabel = SleepCalculator.formatMinutesOfDay(startMin)
    val endLabel = SleepCalculator.formatMinutesOfDay(endMin)
    val durationLabel = SleepCalculator.formatDuration(durationMin)

    SomnaGlowCard(
        glowColor = SomnaPrimaryPurple,
        glowAlpha = 0.12f,
        contentPadding = metrics.cardPadding,
        onClick = onOpenSleepSettings
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = SomnaPrimaryPurple
                )
                Column {
                    Text(
                        text = "Sleep Window & Inactivity Settings",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$startLabel – $endLabel • $durationLabel screen-off trigger" +
                            if (!pendingState.monitoringEnabled) " (Paused)" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenSleepSettings,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("profile_open_sleep_settings_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.55f))
            ) {
                Text("Customize", color = SomnaPrimaryPurple, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DisplayComfortCard(
    isNightMode: Boolean,
    clickSoundsEnabled: Boolean,
    selectedThemeOption: SomnaThemeOption,
    customAccentArgb: Long?,
    scoreBarConfig: ScoreBarConfig,
    metrics: SomnaLayoutMetrics,
    onToggleNightMode: (Boolean) -> Unit,
    onToggleClickSounds: (Boolean) -> Unit,
    onSelectThemeOption: (SomnaThemeOption) -> Unit,
    onOpenCustomColorPicker: () -> Unit,
    onOpenScoreBarPicker: () -> Unit
) {
    SomnaGlowCard(
        glowColor = SomnaPrimaryPurple,
        glowAlpha = if (isNightMode) 0.18f else 0.10f,
        contentPadding = metrics.cardPadding
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DarkMode,
                    contentDescription = null,
                    tint = SomnaPrimaryPurple
                )
                Column {
                    Text(
                        text = "Night Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isNightMode) {
                            "High-contrast warm dark theme active app-wide for late-night eye comfort"
                        } else {
                            "Force a high-contrast low-glare dark theme during late-night checks"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary
                    )
                }
            }
            Switch(
                checked = isNightMode,
                onCheckedChange = onToggleNightMode,
                modifier = Modifier.testTag("profile_night_mode_switch"),
                colors = SwitchDefaults.colors(checkedThumbColor = SomnaPrimaryPurple)
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 14.dp),
            color = SomnaBorder
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = SomnaRecoveryTeal
                )
                Column {
                    Text(
                        text = "Option Click Sounds",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (clickSoundsEnabled) {
                            "Plays a gentle sound whenever you tap any option, card, or tab"
                        } else {
                            "Sound effects on button & option clicks are muted"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary
                    )
                }
            }
            Switch(
                checked = clickSoundsEnabled,
                onCheckedChange = onToggleClickSounds,
                modifier = Modifier.testTag("profile_click_sounds_switch"),
                colors = SwitchDefaults.colors(checkedThumbColor = SomnaRecoveryTeal)
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 14.dp),
            color = SomnaBorder
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = SomnaPrimaryPurple,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = "App Theme & Custom Color",
                    style = MaterialTheme.typography.titleMedium,
                    color = SomnaTextPrimary
                )
                Text(
                    text = when {
                        isNightMode -> "Night Mode is active — tap any theme or custom color to switch"
                        customAccentArgb != null ->
                            "Active: ${selectedThemeOption.displayName} • Custom ${formatColorHex(customAccentArgb)}"
                        else -> "Active: ${selectedThemeOption.displayName} • ${selectedThemeOption.subtitle}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SomnaThemeOption.entries.forEach { option ->
                val isSelected = !isNightMode && selectedThemeOption == option && customAccentArgb == null
                val previewColors = option.palette()
                Surface(
                    onClick = { onSelectThemeOption(option) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) SomnaPrimaryPurple.copy(alpha = 0.16f) else SomnaElevatedCard,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) SomnaPrimaryPurple else SomnaBorder
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("theme_option_${option.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(previewColors.background)
                                .border(1.5.dp, previewColors.primaryPurple, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(previewColors.primaryPurple)
                            )
                        }
                        Text(
                            text = option.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) SomnaPrimaryPurple else SomnaTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "${option.displayName} selected",
                                tint = SomnaPrimaryPurple,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            val isCustomActive = !isNightMode && customAccentArgb != null
            val customChipColor = customAccentArgb?.let { Color(it.toInt()) }
            Surface(
                onClick = onOpenCustomColorPicker,
                shape = RoundedCornerShape(14.dp),
                color = if (isCustomActive) SomnaPrimaryPurple.copy(alpha = 0.16f) else SomnaElevatedCard,
                border = BorderStroke(
                    width = if (isCustomActive) 1.5.dp else 1.dp,
                    color = if (isCustomActive) SomnaPrimaryPurple else SomnaBorder
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("custom_color_picker_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (customChipColor != null) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(customChipColor)
                                .border(1.5.dp, SomnaTextPrimary.copy(alpha = 0.7f), CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.sweepGradient(
                                        listOf(
                                            Color(0xFFFF3B30),
                                            Color(0xFFFACC15),
                                            Color(0xFF2EE6A8),
                                            Color(0xFF3B82F6),
                                            Color(0xFFE879F9),
                                            Color(0xFFFF3B30)
                                        )
                                    )
                                )
                        )
                    }
                    Text(
                        text = if (isCustomActive) "Custom (${formatColorHex(customAccentArgb!!)})" else "Custom Color",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isCustomActive) FontWeight.Bold else FontWeight.Medium,
                        color = if (isCustomActive) SomnaPrimaryPurple else SomnaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.ColorLens,
                        contentDescription = "Customize accent color",
                        tint = if (isCustomActive) SomnaPrimaryPurple else SomnaTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = SomnaBorder)
        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            onClick = onOpenScoreBarPicker,
            shape = RoundedCornerShape(14.dp),
            color = SomnaElevatedCard,
            border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("profile_score_bar_picker_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = SomnaPrimaryPurple,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Score Bar Customizer (10 Models)",
                            style = MaterialTheme.typography.titleSmall,
                            color = SomnaTextPrimary
                        )
                        Text(
                            text = "${scoreBarConfig.model.displayName} • ${scoreBarConfig.sizeScale.label} • ${scoreBarConfig.thickness.label} • ${scoreBarConfig.colorStyle.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SomnaTextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Choose score bar model",
                    tint = SomnaRecoveryTeal,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun EditProfileNameDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draftName by remember(initialName) { mutableStateOf(initialName) }
    val sanitizedPreview = SomnaViewModel.sanitizeDisplayName(draftName)
    val isValid = sanitizedPreview != null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SomnaElevatedCard,
        title = {
            Text(
                text = "Edit Profile Name",
                color = SomnaTextPrimary,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Update the display name shown across your ZORA profile and sleep reports.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { next ->
                        if (next.length <= SomnaViewModel.MAX_DISPLAY_NAME_LENGTH) {
                            draftName = next
                        }
                    },
                    singleLine = true,
                    label = { Text("Display Name") },
                    placeholder = { Text("Enter your name") },
                    isError = !isValid,
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isValid) "Synced to your account" else "Name cannot be empty",
                                color = if (isValid) SomnaTextSecondary else SomnaSoftRose
                            )
                            Text(
                                text = "${draftName.length}/${SomnaViewModel.MAX_DISPLAY_NAME_LENGTH}",
                                color = SomnaTextSecondary
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SomnaTextPrimary,
                        unfocusedTextColor = SomnaTextPrimary,
                        focusedBorderColor = SomnaPrimaryPurple,
                        unfocusedBorderColor = SomnaBorder,
                        focusedLabelColor = SomnaPrimaryPurple,
                        unfocusedLabelColor = SomnaTextSecondary,
                        cursorColor = SomnaPrimaryPurple
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draftName) },
                enabled = isValid,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_profile_name_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SomnaPrimaryPurple,
                    contentColor = SomnaOnAccent
                )
            ) {
                Text("Save Name")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", color = SomnaTextSecondary)
            }
        }
    )
}

@Composable
private fun NotificationsSettingsCard(
    profile: UserProfile?,
    metrics: SomnaLayoutMetrics,
    onUpdateNotifications: (Boolean, Boolean) -> Unit
) {
    SomnaGlowCard(glowAlpha = 0.08f, contentPadding = metrics.cardPadding) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Notifications, contentDescription = null, tint = SomnaPrimaryPurple)
            Text("Notifications", style = MaterialTheme.typography.titleMedium, color = SomnaTextPrimary)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Morning Sleep Reports & Motivation",
                style = MaterialTheme.typography.bodyMedium,
                color = SomnaTextPrimary,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Switch(
                checked = profile?.morningReportNotifEnabled ?: true,
                onCheckedChange = { enabled ->
                    onUpdateNotifications(enabled, profile?.bedtimeReminderEnabled ?: true)
                },
                colors = SwitchDefaults.colors(checkedThumbColor = SomnaPrimaryPurple)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val windowStartMin = profile?.nightWindowStartMinutes ?: UsageInactivityTracker.DEFAULT_NIGHT_START_MINUTES
            val reminderTimeLabel = SleepCalculator.formatMinutesOfDay(
                ((windowStartMin - 30L) % 1440L + 1440L) % 1440L
            )
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    "Sleep Window Wind-Down Reminder",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SomnaTextPrimary
                )
                Text(
                    "Gentle alert at $reminderTimeLabel (30m before sleep window)",
                    style = MaterialTheme.typography.labelSmall,
                    color = SomnaTextSecondary
                )
            }
            Switch(
                checked = profile?.bedtimeReminderEnabled ?: true,
                onCheckedChange = { enabled ->
                    onUpdateNotifications(profile?.morningReportNotifEnabled ?: true, enabled)
                },
                colors = SwitchDefaults.colors(checkedThumbColor = SomnaPrimaryPurple)
            )
        }
    }
}

@Composable
private fun DownloadShareAppCard(
    githubDownloadUrl: String,
    metrics: SomnaLayoutMetrics,
    onOpenDownloadDialog: () -> Unit
) {
    val context = LocalContext.current
    val apkSizeLabel = remember(context) {
        AppApkDistributor.formatApkSizeLabel(AppApkDistributor.getInstalledApkSizeBytes(context))
    }
    val hasGithubLink = githubDownloadUrl.isNotBlank()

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Android,
                    contentDescription = null,
                    tint = SomnaRecoveryTeal
                )
                Column {
                    Text(
                        text = "Mobile App Download (.apk)",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary
                    )
                    Text(
                        text = "Save or share installable ZORA.apk instead of source code files",
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary
                    )
                }
            }
            SomnaStatusBadge(
                text = apkSizeLabel,
                icon = Icons.Rounded.Download,
                tint = SomnaRecoveryTeal
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onOpenDownloadDialog,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("profile_download_share_apk_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SomnaRecoveryTeal,
                contentColor = SomnaOnAccent
            )
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Download / Share ZORA App (.apk)", maxLines = 1)
        }

        if (hasGithubLink) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    AppApkDistributor.buildOpenGithubIntent(githubDownloadUrl)?.let { intent ->
                        runCatching { context.startActivity(intent) }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("profile_open_github_apk_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.55f))
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = SomnaPrimaryPurple, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open GitHub APK Releases", color = SomnaPrimaryPurple, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PrivacyAndAccountCard(
    metrics: SomnaLayoutMetrics,
    onOpenExportDialog: () -> Unit,
    onShowPrivacy: () -> Unit,
    onSignOut: () -> Unit,
    onRequestDelete: () -> Unit
) {
    SomnaGlowCard(glowAlpha = 0.06f, contentPadding = metrics.cardPadding) {
        Text("Privacy & Account", style = MaterialTheme.typography.titleMedium, color = SomnaTextPrimary)
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onOpenExportDialog,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("export_data_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.5f))
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, tint = SomnaPrimaryPurple, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Export Report (PDF / WhatsApp)", color = SomnaTextPrimary)
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onShowPrivacy,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("privacy_policy_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, SomnaBorder)
        ) {
            Icon(Icons.Rounded.Policy, contentDescription = null, tint = SomnaTextPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Privacy Policy & Tracking Disclosure", color = SomnaTextPrimary)
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sign_out_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.5f))
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = SomnaPrimaryPurple, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sign Out", color = SomnaPrimaryPurple)
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onRequestDelete,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("delete_account_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, SomnaSoftRose.copy(alpha = 0.5f))
        ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = SomnaSoftRose, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Delete Cloud Data & Sign Out", color = SomnaSoftRose)
        }
    }
}

@Composable
private fun DeviceIntegrationRow(
    icon: ImageVector,
    title: String,
    statusText: String,
    isConnected: Boolean,
    actionText: String,
    buttonTestTag: String? = null,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isConnected) SomnaRecoveryTeal else SomnaWarningAmber
            )
            Column {
                Text(text = title, style = MaterialTheme.typography.bodyMedium, color = SomnaTextPrimary)
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isConnected) SomnaRecoveryTeal else SomnaWarningAmber
                )
            }
        }
        OutlinedButton(
            onClick = onAction,
            modifier = if (buttonTestTag != null) Modifier.testTag(buttonTestTag) else Modifier,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            border = BorderStroke(1.dp, SomnaBorder)
        ) {
            Text(actionText, color = SomnaTextPrimary, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun GoalsEditorDialog(
    initialGoalMin: Long,
    initialBedtimeMin: Long,
    initialWakeMin: Long,
    initialWindowStartMin: Long,
    initialWindowEndMin: Long,
    onDismiss: () -> Unit,
    onSave: (Long, Long, Long, Long, Long) -> Unit
) {
    var goalHours by remember { mutableFloatStateOf((initialGoalMin / 60f).coerceIn(6f, 10f)) }
    var bedMin by remember { mutableLongStateOf(initialBedtimeMin) }
    var wakeMin by remember { mutableLongStateOf(initialWakeMin) }
    var winStart by remember { mutableLongStateOf(initialWindowStartMin) }
    var winEnd by remember { mutableLongStateOf(initialWindowEndMin) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SomnaElevatedCard,
        title = { Text("Sleep Goals & Night Window", color = SomnaTextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val goalMin = (goalHours * 60f).roundToLong()
                Text(
                    text = "Sleep Goal: ${SleepCalculator.formatDuration(goalMin)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = SomnaPrimaryPurple
                )
                Slider(
                    value = goalHours,
                    onValueChange = { goalHours = it },
                    valueRange = 6f..10f,
                    steps = 7,
                    colors = SliderDefaults.colors(thumbColor = SomnaPrimaryPurple, activeTrackColor = SomnaPrimaryPurple)
                )
                TimeAdjustRow("Target Bedtime", bedMin) { d -> bedMin = ((bedMin + d) % 1440L + 1440L) % 1440L }
                TimeAdjustRow("Target Wake-Up", wakeMin) { d -> wakeMin = ((wakeMin + d) % 1440L + 1440L) % 1440L }
                TimeAdjustRow("Night Start", winStart) { d -> winStart = ((winStart + d) % 1440L + 1440L) % 1440L }
                TimeAdjustRow("Morning End", winEnd) { d -> winEnd = ((winEnd + d) % 1440L + 1440L) % 1440L }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave((goalHours * 60f).roundToLong(), bedMin, wakeMin, winStart, winEnd) },
                colors = ButtonDefaults.buttonColors(containerColor = SomnaPrimaryPurple, contentColor = SomnaOnAccent)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SomnaTextSecondary)
            }
        }
    )
}
