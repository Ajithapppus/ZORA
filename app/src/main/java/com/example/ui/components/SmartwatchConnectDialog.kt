package com.example.ui.components

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.SettingsBluetooth
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ConnectedDevice
import com.example.data.model.DeviceSource
import com.example.data.model.DeviceSyncStatus
import com.example.health.DiscoveredSmartwatch
import com.example.health.HealthConnectAvailability
import com.example.health.HealthConnectManager
import com.example.health.SmartwatchBleManager
import com.example.health.SmartwatchConnectionState
import com.example.health.WatchConnectionMode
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
import com.example.ui.viewmodel.DevicePermissionSnapshot

private val supportedHealthConnectWatches = listOf(
    "Pixel Watch",
    "Galaxy Watch",
    "Wear OS",
    "Garmin Watch",
    "Fitbit / Sense",
    "Amazfit / Zepp",
    "Noise / boAt Watch"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartwatchConnectDialog(
    permissions: DevicePermissionSnapshot,
    smartwatchBleManager: SmartwatchBleManager,
    healthConnectManager: HealthConnectManager,
    discoveredWatches: List<DiscoveredSmartwatch>,
    detectedWatchApps: List<String>,
    dialogFeedback: String?,
    isScanningBle: Boolean,
    connectionState: SmartwatchConnectionState,
    savedConnectedDevices: List<ConnectedDevice>,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onConnectBle: (address: String, displayName: String) -> Unit,
    onLinkHealthConnectWatch: (watchLabel: String) -> Unit,
    onSyncWatchNow: () -> Unit,
    onDisconnectWatch: (deviceId: String?) -> Unit,
    onRefreshPermissions: () -> Unit,
    onSetFeedback: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        onRefreshPermissions()
        if (smartwatchBleManager.hasScanAndConnectPermissions() &&
            smartwatchBleManager.isBluetoothEnabled()
        ) {
            onStartScan()
        }
    }

    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        onRefreshPermissions()
        if (smartwatchBleManager.isBluetoothEnabled() &&
            smartwatchBleManager.hasScanAndConnectPermissions()
        ) {
            onStartScan()
        }
    }

    val companionPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val handled = smartwatchBleManager.handleCompanionPickerResult(result.data)
            if (handled) {
                onSetFeedback("Watch paired — connecting...")
            } else {
                onRefreshPermissions()
                onSetFeedback("Paired watch updated. Tap Connect in the list if needed.")
            }
        }
    }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = HealthConnectManager.createPermissionRequestContract()
    ) { _ ->
        onRefreshPermissions()
        onSyncWatchNow()
    }

    // Load paired & OS-connected watches immediately when dialog opens, and start BLE scan if ready
    LaunchedEffect(Unit) {
        onRefreshPermissions()
        if (smartwatchBleManager.isBluetoothSupported() &&
            smartwatchBleManager.hasScanAndConnectPermissions() &&
            smartwatchBleManager.isBluetoothEnabled() &&
            smartwatchBleManager.isLocationEnabledForBleScan()
        ) {
            onStartScan()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopScan()
            onSetFeedback(null)
        }
    }

    val linkedWearables = savedConnectedDevices.filter {
        it.platformSource == DeviceSource.WEAR_OS.name
    }

    Dialog(
        onDismissRequest = {
            onStopScan()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 560.dp)
                .optionClickSoundObserver(enabled = UiClickSoundPlayer.isEnabled()),
            shape = RoundedCornerShape(26.dp),
            color = SomnaElevatedCard,
            border = BorderStroke(1.dp, SomnaBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 700.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 10.dp, top = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SomnaPrimaryPurple.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.45f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Watch,
                                    contentDescription = "Smartwatch",
                                    tint = SomnaPrimaryPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Connect Smartwatch",
                                style = MaterialTheme.typography.titleLarge,
                                color = SomnaTextPrimary
                            )
                            Text(
                                text = "Bluetooth LE, System Watch Picker & Health Connect",
                                style = MaterialTheme.typography.bodySmall,
                                color = SomnaTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            onStopScan()
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_smartwatch_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = SomnaTextSecondary
                        )
                    }
                }

                HorizontalDivider(color = SomnaBorder, thickness = 1.dp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Inline feedback banner (visible directly inside dialog)
                    if (!dialogFeedback.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("smartwatch_inline_feedback"),
                            shape = RoundedCornerShape(14.dp),
                            color = SomnaCard,
                            border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = SomnaPrimaryPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = dialogFeedback,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SomnaTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Active BLE/Companion watch connection status banner
                    when (connectionState) {
                        is SmartwatchConnectionState.Connected -> {
                            ActiveConnectedWatchCard(
                                state = connectionState,
                                onSyncNow = onSyncWatchNow,
                                onDisconnect = { onDisconnectWatch(null) }
                            )
                        }
                        is SmartwatchConnectionState.Connecting -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = SomnaCard,
                                border = BorderStroke(1.dp, SomnaBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = SomnaPrimaryPurple,
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "Connecting to ${connectionState.deviceName}...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SomnaTextPrimary
                                    )
                                }
                            }
                        }
                        is SmartwatchConnectionState.Error -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = SomnaCard,
                                border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = connectionState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SomnaWarningAmber,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        SmartwatchConnectionState.Disconnected -> Unit
                    }

                    // Section 1: Bluetooth LE & System Watch Pairing
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bluetooth,
                                contentDescription = null,
                                tint = SomnaPrimaryPurple,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Bluetooth Smartwatch Pairing",
                                style = MaterialTheme.typography.titleMedium,
                                color = SomnaTextPrimary
                            )
                        }

                        if (!permissions.isBluetoothSupported) {
                            Text(
                                text = "This device does not report Bluetooth hardware support. Use Health Connect below to sync watches linked on your account.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SomnaTextSecondary
                            )
                        } else if (!permissions.hasBluetoothPermissions) {
                            Text(
                                text = "Allow Nearby Devices / Bluetooth permission to discover your smartwatch and stream live heart rate & battery.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SomnaTextSecondary
                            )
                            Button(
                                onClick = {
                                    btPermissionLauncher.launch(smartwatchBleManager.requiredRuntimePermissions())
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("grant_bluetooth_permission_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SomnaPrimaryPurple,
                                    contentColor = SomnaOnAccent
                                )
                            ) {
                                Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Allow Bluetooth Watch Access", style = MaterialTheme.typography.labelLarge)
                            }
                        } else if (!permissions.isBluetoothEnabled) {
                            Text(
                                text = "Bluetooth is currently turned off. Turn on Bluetooth to connect your smartwatch.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SomnaTextSecondary
                            )
                            Button(
                                onClick = {
                                    try {
                                        enableBtLauncher.launch(smartwatchBleManager.buildEnableBluetoothIntent())
                                    } catch (_: Exception) {
                                        context.startActivity(smartwatchBleManager.buildBluetoothSettingsIntent())
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("turn_on_bluetooth_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SomnaPrimaryPurple,
                                    contentColor = SomnaOnAccent
                                )
                            ) {
                                Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Turn On Bluetooth", style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            if (!permissions.isLocationEnabledForBleScan) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = SomnaCard,
                                    border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.55f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Android 11 or lower requires phone Location to be ON for BLE watch scanning.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SomnaTextPrimary
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                context.startActivity(smartwatchBleManager.buildLocationSettingsIntent())
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, SomnaPrimaryPurple)
                                        ) {
                                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = SomnaPrimaryPurple, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Turn On Location", color = SomnaPrimaryPurple)
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { if (isScanningBle) onStopScan() else onStartScan() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("scan_smartwatch_ble_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SomnaPrimaryPurple,
                                    contentColor = SomnaOnAccent
                                )
                            ) {
                                if (isScanningBle) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = SomnaOnAccent,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Scanning Nearby Watches... (Tap to Stop)")
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.BluetoothSearching,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Scan for Nearby Smartwatch", style = MaterialTheme.typography.labelLarge)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (smartwatchBleManager.isCompanionSetupSupported()) {
                                    OutlinedButton(
                                        onClick = {
                                            onSetFeedback("Opening Android watch picker...")
                                            smartwatchBleManager.launchCompanionWatchPicker(
                                                onIntentSenderReady = { sender ->
                                                    companionPickerLauncher.launch(
                                                        IntentSenderRequest.Builder(sender).build()
                                                    )
                                                },
                                                onDeviceFoundDirectly = { dev ->
                                                    onConnectBle(dev.address, dev.name ?: "Smartwatch")
                                                },
                                                onError = { err ->
                                                    onSetFeedback(err)
                                                }
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("system_watch_picker_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        border = BorderStroke(1.dp, SomnaBorder)
                                    ) {
                                        Icon(Icons.Rounded.Watch, contentDescription = null, tint = SomnaPrimaryPurple, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "System Picker",
                                            color = SomnaTextPrimary,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(smartwatchBleManager.buildBluetoothSettingsIntent())
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("open_bt_settings_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    border = BorderStroke(1.dp, SomnaBorder)
                                ) {
                                    Icon(Icons.Rounded.SettingsBluetooth, contentDescription = null, tint = SomnaPrimaryPurple, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "BT Settings",
                                        color = SomnaTextPrimary,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (discoveredWatches.isEmpty()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = SomnaCard,
                                    border = BorderStroke(1.dp, SomnaBorder)
                                ) {
                                    Text(
                                        text = if (isScanningBle) {
                                            "Looking for nearby Bluetooth smartwatches & heart rate wearables..."
                                        } else {
                                            "No paired or nearby smartwatch found yet. Turn on watch Bluetooth or tap System Picker / BT Settings."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SomnaTextSecondary,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    discoveredWatches.forEach { watch ->
                                        val isThisConnected = connectionState is SmartwatchConnectionState.Connected &&
                                            connectionState.address == watch.address
                                        DiscoveredWatchRow(
                                            watch = watch,
                                            isConnected = isThisConnected,
                                            onConnect = { onConnectBle(watch.address, watch.name) },
                                            onDisconnect = { onDisconnectWatch(null) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = SomnaBorder, thickness = 1.dp)

                    // Section 2: Wear OS / Pixel / Galaxy / Garmin via Health Connect
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Link Watch via Health Connect",
                            style = MaterialTheme.typography.titleMedium,
                            color = SomnaTextPrimary
                        )
                        Text(
                            text = "Galaxy Watch, Pixel Watch, Garmin, Amazfit, Noise & boAt sync sleep stages, steps & heart rate through Health Connect. Select your watch:",
                            style = MaterialTheme.typography.bodySmall,
                            color = SomnaTextSecondary
                        )

                        if (detectedWatchApps.isNotEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = SomnaCard,
                                border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "Detected companion data in Health Connect: ${detectedWatchApps.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SomnaPrimaryPurple,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            supportedHealthConnectWatches.forEach { brand ->
                                val alreadyLinked = linkedWearables.any {
                                    it.deviceName.equals(brand, ignoreCase = true)
                                }
                                FilterChip(
                                    selected = alreadyLinked,
                                    onClick = { onLinkHealthConnectWatch(brand) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("hc_watch_chip_${brand.lowercase().replace(Regex("[^a-z0-9]"), "_")}"),
                                    label = {
                                        Text(
                                            text = if (alreadyLinked) "$brand ✓" else brand,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SomnaPrimaryPurple,
                                        selectedLabelColor = SomnaOnAccent,
                                        containerColor = SomnaCard,
                                        labelColor = SomnaTextPrimary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = alreadyLinked,
                                        borderColor = SomnaBorder,
                                        selectedBorderColor = SomnaPrimaryPurple
                                    )
                                )
                            }
                        }

                        if (!permissions.hasHealthConnectPermissions &&
                            permissions.healthConnectAvailability != HealthConnectAvailability.UNAVAILABLE
                        ) {
                            OutlinedButton(
                                onClick = {
                                    when (permissions.healthConnectAvailability) {
                                        HealthConnectAvailability.AVAILABLE ->
                                            hcPermissionLauncher.launch(healthConnectManager.requiredPermissions)
                                        HealthConnectAvailability.UPDATE_REQUIRED ->
                                            context.startActivity(healthConnectManager.buildInstallOrUpdateIntent())
                                        HealthConnectAvailability.UNAVAILABLE -> Unit
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("grant_hc_watch_permission_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.6f))
                            ) {
                                Text("Grant Health Connect Watch Sync", color = SomnaPrimaryPurple)
                            }
                        } else if (permissions.hasHealthConnectPermissions) {
                            OutlinedButton(
                                onClick = onSyncWatchNow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("sync_watch_hc_now_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, tint = SomnaPrimaryPurple, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Sync Watch Data Now", color = SomnaPrimaryPurple)
                            }
                        }
                    }

                    // Section 3: Saved Smartwatches on Account
                    if (linkedWearables.isNotEmpty()) {
                        HorizontalDivider(color = SomnaBorder, thickness = 1.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Saved Smartwatches",
                                style = MaterialTheme.typography.titleMedium,
                                color = SomnaTextPrimary
                            )
                            linkedWearables.forEach { saved ->
                                val status = DeviceSyncStatus.fromRaw(saved.syncStatus)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = SomnaCard,
                                    border = BorderStroke(1.dp, SomnaBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text(
                                                text = saved.deviceName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = SomnaTextPrimary,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = status.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (status == DeviceSyncStatus.CONNECTED) SomnaRecoveryTeal else SomnaTextSecondary
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onDisconnectWatch(saved.id) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            border = BorderStroke(1.dp, SomnaBorder)
                                        ) {
                                            Text("Remove", color = SomnaTextSecondary, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveConnectedWatchCard(
    state: SmartwatchConnectionState.Connected,
    onSyncNow: () -> Unit,
    onDisconnect: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_connected_watch_banner"),
        shape = RoundedCornerShape(16.dp),
        color = SomnaBackground,
        border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BluetoothConnected,
                        contentDescription = null,
                        tint = SomnaPrimaryPurple,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = state.deviceName,
                            style = MaterialTheme.typography.titleMedium,
                            color = SomnaTextPrimary
                        )
                        Text(
                            text = when {
                                state.supportsHeartRateStream -> "Live BLE Heart Rate Streaming"
                                state.connectionMode == WatchConnectionMode.BLUETOOTH_COMPANION ->
                                    "Bluetooth Connected • Health Connect Sync"
                                else -> "BLE Connected • Syncing via Health Connect"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = SomnaRecoveryTeal
                        )
                    }
                }
                OutlinedButton(
                    onClick = onDisconnect,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("disconnect_active_watch_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SomnaBorder)
                ) {
                    Text("Disconnect", color = SomnaTextPrimary, style = MaterialTheme.typography.labelSmall)
                }
            }

            if (state.liveHeartRateBpm != null || state.batteryPercent != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    state.liveHeartRateBpm?.let { bpm ->
                        SomnaStatusBadge(
                            text = "$bpm BPM",
                            icon = Icons.Rounded.Favorite,
                            tint = SomnaSoftRose
                        )
                    }
                    state.batteryPercent?.let { pct ->
                        SomnaStatusBadge(
                            text = "Battery $pct%",
                            icon = Icons.Rounded.BatteryStd,
                            tint = SomnaRecoveryTeal
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onSyncNow,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = SomnaPrimaryPurple, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sync Health Connect Metrics", color = SomnaPrimaryPurple, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun DiscoveredWatchRow(
    watch: DiscoveredSmartwatch,
    isConnected: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ble_watch_item"),
        shape = RoundedCornerShape(14.dp),
        color = SomnaCard,
        border = BorderStroke(1.dp, if (isConnected) SomnaPrimaryPurple else SomnaBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Icon(
                    imageVector = if (isConnected) Icons.Rounded.CheckCircle else Icons.Rounded.Watch,
                    contentDescription = null,
                    tint = if (isConnected) SomnaPrimaryPurple else SomnaTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = watch.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SomnaTextPrimary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitleParts = buildList {
                        if (watch.isOsConnected) add("Connected to Phone")
                        if (watch.supportsHeartRateService) add("HR Sensor")
                        if (watch.isBonded) add("Paired")
                        watch.rssi?.let { add("${it} dBm") }
                        if (isEmpty()) add(watch.address)
                    }
                    Text(
                        text = subtitleParts.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (watch.isOsConnected) SomnaPrimaryPurple else SomnaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isConnected) {
                OutlinedButton(
                    onClick = onDisconnect,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, SomnaBorder)
                ) {
                    Text("Connected", color = SomnaPrimaryPurple, style = MaterialTheme.typography.labelSmall)
                }
            } else {
                Button(
                    onClick = onConnect,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("connect_ble_watch_button"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SomnaPrimaryPurple,
                        contentColor = SomnaOnAccent
                    )
                ) {
                    Text("Connect", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
