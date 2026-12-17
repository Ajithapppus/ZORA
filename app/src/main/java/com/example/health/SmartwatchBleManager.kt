package com.example.health

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.companion.AssociationRequest
import android.companion.BluetoothDeviceFilter
import android.companion.BluetoothLeDeviceFilter
import android.companion.CompanionDeviceManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.IntentSender
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.provider.Settings
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

enum class WatchConnectionMode {
    BLE_HEART_RATE,
    BLUETOOTH_COMPANION
}

data class DiscoveredSmartwatch(
    val name: String,
    val address: String,
    val rssi: Int? = null,
    val isBonded: Boolean = false,
    val isOsConnected: Boolean = false,
    val isWearableClass: Boolean = false,
    val supportsHeartRateService: Boolean = false
)

sealed interface SmartwatchConnectionState {
    data object Disconnected : SmartwatchConnectionState
    data class Connecting(val deviceName: String, val address: String) : SmartwatchConnectionState
    data class Connected(
        val deviceName: String,
        val address: String,
        val liveHeartRateBpm: Int? = null,
        val batteryPercent: Int? = null,
        val supportsHeartRateStream: Boolean = false,
        val connectionMode: WatchConnectionMode = WatchConnectionMode.BLE_HEART_RATE,
        val lastUpdatedMs: Long = System.currentTimeMillis()
    ) : SmartwatchConnectionState

    data class Error(val message: String) : SmartwatchConnectionState
}

class SmartwatchBleManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val bluetoothManager: BluetoothManager? =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter
    private val locationManager: LocationManager? =
        appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private val _discoveredWatches = MutableStateFlow<List<DiscoveredSmartwatch>>(emptyList())
    val discoveredWatches: StateFlow<List<DiscoveredSmartwatch>> = _discoveredWatches.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _isBluetoothEnabledFlow = MutableStateFlow(isBluetoothEnabled())
    val isBluetoothEnabledFlow: StateFlow<Boolean> = _isBluetoothEnabledFlow.asStateFlow()

    private val _connectionState = MutableStateFlow<SmartwatchConnectionState>(
        SmartwatchConnectionState.Disconnected
    )
    val connectionState: StateFlow<SmartwatchConnectionState> = _connectionState.asStateFlow()

    private val scannedMap = linkedMapOf<String, DiscoveredSmartwatch>()
    private val osConnectedAddresses = linkedSetOf<String>()
    private var scanCallback: ScanCallback? = null
    private var scanTimeoutJob: Job? = null
    private var connectTimeoutJob: Job? = null
    private var activeGatt: BluetoothGatt? = null
    private var activeDeviceName: String = "Smartwatch"
    private var activeDeviceAddress: String = ""
    private var retriedWithAutoTransport: Boolean = false
    private var pendingHeartRateChar: BluetoothGattCharacteristic? = null

    private val bluetoothBroadcastReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (state != BluetoothAdapter.STATE_ON &&
                        state != BluetoothAdapter.STATE_OFF &&
                        state != BluetoothAdapter.STATE_TURNING_OFF &&
                        state != BluetoothAdapter.STATE_TURNING_ON
                    ) {
                        return
                    }
                    val enabled = state == BluetoothAdapter.STATE_ON && isBluetoothEnabled()
                    _isBluetoothEnabledFlow.value = enabled
                    if (!enabled) {
                        stopScan()
                        osConnectedAddresses.clear()
                        scannedMap.clear()
                        _discoveredWatches.value = emptyList()
                    } else {
                        refreshWatchInventory()
                    }
                }
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val device = extractBluetoothDevice(intent) ?: return
                    val addr = device.address ?: return
                    if (!BluetoothAdapter.checkBluetoothAddress(addr)) return
                    osConnectedAddresses.add(addr)
                    refreshWatchInventory()
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val device = extractBluetoothDevice(intent) ?: return
                    val addr = device.address ?: return
                    if (!BluetoothAdapter.checkBluetoothAddress(addr)) return
                    osConnectedAddresses.remove(addr)
                    refreshWatchInventory()
                    val current = _connectionState.value
                    if (current is SmartwatchConnectionState.Connected &&
                        current.address == addr &&
                        current.connectionMode == WatchConnectionMode.BLUETOOTH_COMPANION
                    ) {
                        _connectionState.value = SmartwatchConnectionState.Disconnected
                    }
                }
            }
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        try {
            ContextCompat.registerReceiver(
                appContext,
                bluetoothBroadcastReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        } catch (e: Exception) {
            Log.w(TAG, "Unable to register Bluetooth state receiver", e)
        }
    }

    fun isBluetoothSupported(): Boolean = bluetoothAdapter != null

    fun isBleSupported(): Boolean =
        appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    fun isCompanionSetupSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O

    /**
     * Android 11 (API 30) and lower require system Location to be turned on for BLE scan callbacks.
     * Android 12+ declares `neverForLocation`, so location toggle is not required.
     */
    fun isLocationEnabledForBleScan(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) return true
        val lm = locationManager ?: return true
        return LocationManagerCompat.isLocationEnabled(lm)
    }

    fun requiredRuntimePermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    fun hasScanAndConnectPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hasPermission(Manifest.permission.BLUETOOTH_SCAN) &&
                hasPermission(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hasPermission(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            true
        }
    }

    fun buildEnableBluetoothIntent(): Intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)

    fun buildBluetoothSettingsIntent(): Intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)

    fun buildLocationSettingsIntent(): Intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)

    @SuppressLint("MissingPermission")
    fun refreshWatchInventory(): List<DiscoveredSmartwatch> {
        _isBluetoothEnabledFlow.value = isBluetoothEnabled()
        val adapter = bluetoothAdapter ?: return emptyList()
        if (!adapter.isEnabled || !hasConnectPermission()) {
            _discoveredWatches.value = emptyList()
            return emptyList()
        }

        // Seed OS GATT connected devices
        try {
            bluetoothManager?.getConnectedDevices(BluetoothProfile.GATT).orEmpty().forEach { dev ->
                dev.address?.let { osConnectedAddresses.add(it) }
            }
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }

        // Also query active Headset & A2DP profiles (many calling/wearable watches connect via Classic BT)
        queryProfileConnectedAddresses(adapter, BluetoothProfile.HEADSET)
        queryProfileConnectedAddresses(adapter, BluetoothProfile.A2DP)

        val bonded = loadBondedDevices()
        bonded.forEach { watch ->
            val existing = scannedMap[watch.address]
            scannedMap[watch.address] = watch.copy(
                rssi = existing?.rssi ?: watch.rssi,
                supportsHeartRateService = existing?.supportsHeartRateService == true || watch.supportsHeartRateService,
                isOsConnected = osConnectedAddresses.contains(watch.address)
            )
        }
        publishDiscoveredList()
        return _discoveredWatches.value
    }

    @SuppressLint("MissingPermission")
    private fun queryProfileConnectedAddresses(adapter: BluetoothAdapter, profile: Int) {
        try {
            if (adapter.getProfileConnectionState(profile) != BluetoothProfile.STATE_CONNECTED) return
            adapter.getProfileProxy(appContext, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(prof: Int, proxy: BluetoothProfile) {
                    try {
                        if (hasConnectPermission()) {
                            var added = false
                            proxy.connectedDevices.forEach { dev ->
                                dev.address?.let { addr ->
                                    if (osConnectedAddresses.add(addr)) {
                                        added = true
                                    }
                                    scannedMap[addr]?.let { prev ->
                                        scannedMap[addr] = prev.copy(isOsConnected = true)
                                    }
                                }
                            }
                            if (added) publishDiscoveredList()
                        }
                    } catch (_: Exception) {
                    } finally {
                        try {
                            adapter.closeProfileProxy(prof, proxy)
                        } catch (_: Exception) {
                        }
                    }
                }

                override fun onServiceDisconnected(prof: Int) = Unit
            }, profile)
        } catch (_: Exception) {
        }
    }

    @SuppressLint("MissingPermission")
    fun loadBondedDevices(): List<DiscoveredSmartwatch> {
        val adapter = bluetoothAdapter ?: return emptyList()
        if (!adapter.isEnabled || !hasConnectPermission()) return emptyList()
        return try {
            adapter.bondedDevices.orEmpty()
                .map { device ->
                    val rawName = device.name?.takeIf { it.isNotBlank() }
                        ?: "Paired Device (${device.address.takeLast(5)})"
                    val majorClass = device.bluetoothClass?.majorDeviceClass
                    val isWearable = majorClass == BluetoothClass.Device.Major.WEARABLE ||
                        looksLikeSmartwatchName(rawName)
                    val isConnectedNow = osConnectedAddresses.contains(device.address)
                    DiscoveredSmartwatch(
                        name = rawName,
                        address = device.address,
                        rssi = null,
                        isBonded = true,
                        isOsConnected = isConnectedNow,
                        isWearableClass = isWearable,
                        supportsHeartRateService = false
                    )
                }
                .sortedWith(
                    compareByDescending<DiscoveredSmartwatch> { it.isOsConnected }
                        .thenByDescending { it.isWearableClass }
                        .thenBy { it.name.lowercase() }
                )
        } catch (se: SecurityException) {
            Log.w(TAG, "Missing permission reading bonded Bluetooth devices", se)
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan(timeoutMs: Long = DEFAULT_SCAN_TIMEOUT_MS): Boolean {
        val adapter = bluetoothAdapter
        if (adapter == null) {
            _connectionState.value = SmartwatchConnectionState.Error("Bluetooth hardware not available on this phone.")
            return false
        }
        if (!adapter.isEnabled) {
            _connectionState.value = SmartwatchConnectionState.Error("Turn on Bluetooth to scan for your smartwatch.")
            return false
        }
        if (!hasScanAndConnectPermissions()) {
            _connectionState.value = SmartwatchConnectionState.Error("Bluetooth scan & connect permissions are required.")
            return false
        }
        if (!isLocationEnabledForBleScan()) {
            _connectionState.value = SmartwatchConnectionState.Error(
                "Turn on phone Location for Bluetooth scanning on Android 11 or lower, or pick a paired watch below."
            )
            refreshWatchInventory()
            return scannedMap.isNotEmpty()
        }

        stopScan()
        scannedMap.clear()
        refreshWatchInventory()

        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _isScanning.value = false
            if (scannedMap.isEmpty()) {
                _connectionState.value = SmartwatchConnectionState.Error(
                    "BLE scanner unavailable right now. Pair your watch in Android Bluetooth settings or use Companion Picker."
                )
            }
            return scannedMap.isNotEmpty()
        }

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                handleScanResult(result)
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                results.forEach { handleScanResult(it) }
            }

            override fun onScanFailed(errorCode: Int) {
                Log.w(TAG, "BLE scan failed with code=$errorCode")
                _isScanning.value = false
                if (scannedMap.isEmpty()) {
                    _connectionState.value = SmartwatchConnectionState.Error(
                        "Unable to scan BLE devices (error $errorCode). Ensure Bluetooth is enabled or use System Watch Picker."
                    )
                }
            }
        }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        return try {
            scanCallback = callback
            _isScanning.value = true
            scanner.startScan(null, settings, callback)
            scanTimeoutJob?.cancel()
            scanTimeoutJob = scope.launch {
                delay(timeoutMs)
                stopScan()
            }
            true
        } catch (se: SecurityException) {
            Log.w(TAG, "BLE scan denied by SecurityException", se)
            _isScanning.value = false
            scanCallback = null
            false
        } catch (e: Exception) {
            Log.w(TAG, "BLE startScan exception", e)
            _isScanning.value = false
            scanCallback = null
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        scanTimeoutJob?.cancel()
        scanTimeoutJob = null
        val cb = scanCallback
        scanCallback = null
        _isScanning.value = false
        if (cb != null) {
            try {
                if (hasScanAndConnectPermissions()) {
                    bluetoothAdapter?.bluetoothLeScanner?.stopScan(cb)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error stopping BLE scan", e)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun connect(address: String, fallbackName: String? = null) {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _connectionState.value = SmartwatchConnectionState.Error("Enable Bluetooth before connecting.")
            return
        }
        if (!hasConnectPermission()) {
            _connectionState.value = SmartwatchConnectionState.Error("Bluetooth Connect permission required.")
            return
        }

        stopScan()
        disconnectInternal(resetStateToDisconnected = false)

        val device = try {
            adapter.getRemoteDevice(address)
        } catch (_: IllegalArgumentException) {
            _connectionState.value = SmartwatchConnectionState.Error("Invalid watch Bluetooth address.")
            return
        }

        val resolvedName = try {
            device.name?.takeIf { it.isNotBlank() }
        } catch (_: SecurityException) {
            null
        } ?: fallbackName?.takeIf { it.isNotBlank() } ?: "Smartwatch"

        activeDeviceName = resolvedName
        activeDeviceAddress = address
        retriedWithAutoTransport = false
        _connectionState.value = SmartwatchConnectionState.Connecting(resolvedName, address)

        val isBonded = try {
            device.bondState == BluetoothDevice.BOND_BONDED
        } catch (_: SecurityException) {
            false
        }
        val alreadyConnectedToOs = osConnectedAddresses.contains(address)

        connectTimeoutJob?.cancel()
        connectTimeoutJob = scope.launch {
            delay(CONNECT_TIMEOUT_MS)
            if (_connectionState.value is SmartwatchConnectionState.Connecting) {
                Log.w(TAG, "GATT connection timed out for $resolvedName (${maskAddress(address)})")
                disconnectInternal(resetStateToDisconnected = false)
                if (alreadyConnectedToOs || (isBonded && looksLikeSmartwatchName(resolvedName))) {
                    _connectionState.value = SmartwatchConnectionState.Connected(
                        deviceName = resolvedName,
                        address = address,
                        supportsHeartRateStream = false,
                        connectionMode = WatchConnectionMode.BLUETOOTH_COMPANION,
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                } else {
                    _connectionState.value = SmartwatchConnectionState.Error(
                        "$resolvedName did not answer direct BLE GATT. Keep watch awake nearby, or sync it via Health Connect below."
                    )
                }
            }
        }

        try {
            val transport = if (isBonded && looksLikeSmartwatchName(resolvedName)) {
                BluetoothDevice.TRANSPORT_AUTO
            } else {
                BluetoothDevice.TRANSPORT_LE
            }
            activeGatt = device.connectGatt(
                appContext,
                false,
                createGattCallback(device),
                transport
            )
        } catch (se: SecurityException) {
            connectTimeoutJob?.cancel()
            _connectionState.value = SmartwatchConnectionState.Error("Permission denied connecting to $resolvedName.")
        } catch (e: Exception) {
            connectTimeoutJob?.cancel()
            if (alreadyConnectedToOs) {
                _connectionState.value = SmartwatchConnectionState.Connected(
                    deviceName = resolvedName,
                    address = address,
                    supportsHeartRateStream = false,
                    connectionMode = WatchConnectionMode.BLUETOOTH_COMPANION
                )
            } else {
                _connectionState.value = SmartwatchConnectionState.Error(
                    "Failed to connect to $resolvedName."
                )
            }
        }
    }

    /**
     * Launches Android's system CompanionDeviceManager watch picker (API 26+) so users can pair
     * smartwatches cleanly without extra Location permission hurdles.
     */
    fun launchCompanionWatchPicker(
        onIntentSenderReady: (IntentSender) -> Unit,
        onDeviceFoundDirectly: (BluetoothDevice) -> Unit,
        onError: (String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            onError("System watch picker requires Android 8.0 or newer.")
            return
        }
        val cdm = appContext.getSystemService(Context.COMPANION_DEVICE_SERVICE) as? CompanionDeviceManager
        if (cdm == null) {
            onError("Companion Device service unavailable on this phone.")
            return
        }

        val bleFilter = BluetoothLeDeviceFilter.Builder()
            .build()
        val classicFilter = BluetoothDeviceFilter.Builder()
            .build()
        val request = AssociationRequest.Builder()
            .addDeviceFilter(bleFilter)
            .addDeviceFilter(classicFilter)
            .setSingleDevice(false)
            .build()

        val callback = object : CompanionDeviceManager.Callback() {
            @Deprecated("Deprecated in API 33")
            override fun onDeviceFound(chooserLauncher: IntentSender) {
                onIntentSenderReady(chooserLauncher)
            }

            override fun onAssociationPending(intentSender: IntentSender) {
                onIntentSenderReady(intentSender)
            }

            override fun onFailure(error: CharSequence?) {
                onError(error?.toString()?.takeIf { it.isNotBlank() } ?: "No watch selected in system picker.")
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                cdm.associate(request, appContext.mainExecutor, callback)
            } else {
                @Suppress("DEPRECATION")
                cdm.associate(request, callback, Handler(Looper.getMainLooper()))
            }
        } catch (e: Exception) {
            Log.w(TAG, "CompanionDeviceManager associate failed: ${e.javaClass.simpleName}")
            onError("Unable to open system smartwatch picker.")
        }
    }

    @SuppressLint("MissingPermission")
    fun handleCompanionPickerResult(resultData: Intent?): Boolean {
        if (resultData == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            resultData.getParcelableExtra(CompanionDeviceManager.EXTRA_DEVICE, BluetoothDevice::class.java)
                ?: resultData.getParcelableExtra(CompanionDeviceManager.EXTRA_DEVICE, ScanResult::class.java)?.device
        } else {
            @Suppress("DEPRECATION")
            val raw = resultData.getParcelableExtra<android.os.Parcelable>(CompanionDeviceManager.EXTRA_DEVICE)
            when (raw) {
                is BluetoothDevice -> raw
                is ScanResult -> raw.device
                else -> null
            }
        }
        val target = device ?: return false
        val name = try {
            target.name?.takeIf { it.isNotBlank() }
        } catch (_: SecurityException) {
            null
        } ?: "Smartwatch (${target.address.takeLast(5)})"

        refreshWatchInventory()
        connect(target.address, name)
        return true
    }

    fun disconnect() {
        stopScan()
        connectTimeoutJob?.cancel()
        disconnectInternal(resetStateToDisconnected = true)
    }

    fun close() {
        stopScan()
        connectTimeoutJob?.cancel()
        disconnectInternal(resetStateToDisconnected = false)
        try {
            appContext.unregisterReceiver(bluetoothBroadcastReceiver)
        } catch (_: Exception) {
        }
        scope.cancel()
    }

    @SuppressLint("MissingPermission")
    private fun disconnectInternal(resetStateToDisconnected: Boolean) {
        connectTimeoutJob?.cancel()
        pendingHeartRateChar = null
        val gatt = activeGatt
        activeGatt = null
        if (gatt != null) {
            try {
                if (hasConnectPermission()) {
                    gatt.disconnect()
                }
                gatt.close()
            } catch (e: Exception) {
                Log.w(TAG, "Error closing GATT", e)
            }
        }
        if (resetStateToDisconnected) {
            _connectionState.value = SmartwatchConnectionState.Disconnected
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleScanResult(result: ScanResult) {
        val device = result.device ?: return
        val address = device.address ?: return

        val serviceUuids = result.scanRecord?.serviceUuids.orEmpty()
        val hasHrService = serviceUuids.any { it == ParcelUuid(HEART_RATE_SERVICE_UUID) }

        val rawName = try {
            result.scanRecord?.deviceName?.takeIf { it.isNotBlank() }
                ?: device.name?.takeIf { it.isNotBlank() }
        } catch (_: SecurityException) {
            null
        }
        val isWearableClassHw = try {
            device.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.WEARABLE
        } catch (_: SecurityException) {
            false
        }

        // Skip unnamed non-watch beacons, but KEEP unnamed wearables/HR monitors
        if (rawName == null && !hasHrService && !isWearableClassHw) return

        val displayName = rawName ?: "BLE Watch (${address.takeLast(5)})"
        val isWearable = isWearableClassHw || hasHrService || looksLikeSmartwatchName(displayName)
        val isBonded = try {
            device.bondState == BluetoothDevice.BOND_BONDED
        } catch (_: SecurityException) {
            false
        }

        val previous = scannedMap[address]
        scannedMap[address] = DiscoveredSmartwatch(
            name = displayName,
            address = address,
            rssi = result.rssi,
            isBonded = isBonded || (previous?.isBonded == true),
            isOsConnected = osConnectedAddresses.contains(address) || (previous?.isOsConnected == true),
            isWearableClass = isWearable || (previous?.isWearableClass == true),
            supportsHeartRateService = hasHrService || (previous?.supportsHeartRateService == true)
        )
        publishDiscoveredList()
    }

    private fun publishDiscoveredList() {
        _discoveredWatches.value = scannedMap.values.sortedWith(
            compareByDescending<DiscoveredSmartwatch> { it.supportsHeartRateService }
                .thenByDescending { it.isOsConnected }
                .thenByDescending { it.isWearableClass }
                .thenByDescending { it.isBonded }
                .thenByDescending { it.rssi ?: -120 }
                .thenBy { it.name.lowercase() }
        )
    }

    private fun createGattCallback(device: BluetoothDevice): BluetoothGattCallback =
        object : BluetoothGattCallback() {
            @SuppressLint("MissingPermission")
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_DISCONNECTED) {
                    Log.w(TAG, "GATT disconnected with status=$status (retry=$retriedWithAutoTransport)")
                    try {
                        gatt.close()
                    } catch (_: Exception) {
                    }
                    if (activeGatt == gatt) activeGatt = null

                    // Retry once with TRANSPORT_AUTO if BLE-only transport hit common Android 133/257 errors
                    if (!retriedWithAutoTransport && (status == 133 || status == 257) && hasConnectPermission()) {
                        retriedWithAutoTransport = true
                        scope.launch {
                            delay(350L)
                            try {
                                activeGatt = device.connectGatt(
                                    appContext,
                                    false,
                                    createGattCallback(device),
                                    BluetoothDevice.TRANSPORT_AUTO
                                )
                            } catch (e: Exception) {
                                connectTimeoutJob?.cancel()
                                _connectionState.value = SmartwatchConnectionState.Error(
                                    "Could not connect to $activeDeviceName (Bluetooth status $status)."
                                )
                            }
                        }
                        return
                    }

                    connectTimeoutJob?.cancel()
                    // If the watch is already paired & connected in Android Bluetooth (e.g., Wear OS / Galaxy / Noise),
                    // treat it as a valid Companion-mode connection that syncs via Health Connect rather than failing!
                    val isBondedNow = try {
                        device.bondState == BluetoothDevice.BOND_BONDED
                    } catch (_: SecurityException) {
                        false
                    }
                    if (osConnectedAddresses.contains(activeDeviceAddress) ||
                        (isBondedNow && looksLikeSmartwatchName(activeDeviceName))
                    ) {
                        _connectionState.value = SmartwatchConnectionState.Connected(
                            deviceName = activeDeviceName,
                            address = activeDeviceAddress,
                            supportsHeartRateStream = false,
                            connectionMode = WatchConnectionMode.BLUETOOTH_COMPANION,
                            lastUpdatedMs = System.currentTimeMillis()
                        )
                    } else {
                        _connectionState.value = SmartwatchConnectionState.Error(
                            "Watch did not accept direct BLE connection (code $status). Ensure watch is nearby & awake, or pair via Health Connect."
                        )
                    }
                    return
                }

                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    connectTimeoutJob?.cancel()
                    _connectionState.value = SmartwatchConnectionState.Connected(
                        deviceName = activeDeviceName,
                        address = activeDeviceAddress,
                        supportsHeartRateStream = false,
                        connectionMode = WatchConnectionMode.BLE_HEART_RATE,
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                    try {
                        if (hasConnectPermission()) {
                            gatt.discoverServices()
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "discoverServices failed", e)
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    connectTimeoutJob?.cancel()
                    try {
                        gatt.close()
                    } catch (_: Exception) {
                    }
                    if (activeGatt == gatt) activeGatt = null
                    _connectionState.value = SmartwatchConnectionState.Disconnected
                }
            }

            @SuppressLint("MissingPermission")
            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) return

                val hrCharacteristic = gatt.getService(HEART_RATE_SERVICE_UUID)
                    ?.getCharacteristic(HEART_RATE_MEASUREMENT_UUID)
                val batteryCharacteristic = gatt.getService(BATTERY_SERVICE_UUID)
                    ?.getCharacteristic(BATTERY_LEVEL_UUID)

                val current = _connectionState.value
                if (current is SmartwatchConnectionState.Connected) {
                    _connectionState.value = current.copy(
                        supportsHeartRateStream = hrCharacteristic != null,
                        connectionMode = if (hrCharacteristic != null) {
                            WatchConnectionMode.BLE_HEART_RATE
                        } else {
                            WatchConnectionMode.BLUETOOTH_COMPANION
                        },
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                }

                pendingHeartRateChar = hrCharacteristic
                if (batteryCharacteristic != null && hasConnectPermission()) {
                    try {
                        @Suppress("DEPRECATION")
                        val started = gatt.readCharacteristic(batteryCharacteristic)
                        if (!started && hrCharacteristic != null) {
                            enableHeartRateNotifications(gatt, hrCharacteristic)
                        }
                    } catch (_: Exception) {
                        if (hrCharacteristic != null) enableHeartRateNotifications(gatt, hrCharacteristic)
                    }
                } else if (hrCharacteristic != null) {
                    enableHeartRateNotifications(gatt, hrCharacteristic)
                }
            }

            @Suppress("DEPRECATION")
            @Deprecated("Deprecated in API 33")
            override fun onCharacteristicRead(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int
            ) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && status == BluetoothGatt.GATT_SUCCESS) {
                    handleCharacteristicBytes(characteristic.uuid, characteristic.value ?: byteArrayOf())
                }
                val nextHr = pendingHeartRateChar
                if (characteristic.uuid == BATTERY_LEVEL_UUID && nextHr != null) {
                    pendingHeartRateChar = null
                    enableHeartRateNotifications(gatt, nextHr)
                }
            }

            override fun onCharacteristicRead(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray,
                status: Int
            ) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    handleCharacteristicBytes(characteristic.uuid, value)
                }
                val nextHr = pendingHeartRateChar
                if (characteristic.uuid == BATTERY_LEVEL_UUID && nextHr != null) {
                    pendingHeartRateChar = null
                    enableHeartRateNotifications(gatt, nextHr)
                }
            }

            @Suppress("DEPRECATION")
            @Deprecated("Deprecated in API 33")
            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic
            ) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    handleCharacteristicBytes(characteristic.uuid, characteristic.value ?: byteArrayOf())
                }
            }

            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray
            ) {
                handleCharacteristicBytes(characteristic.uuid, value)
            }
        }

    @SuppressLint("MissingPermission")
    private fun enableHeartRateNotifications(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic
    ) {
        if (!hasConnectPermission()) return
        try {
            gatt.setCharacteristicNotification(characteristic, true)
            val descriptor = characteristic.getDescriptor(CCCD_UUID) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            } else {
                @Suppress("DEPRECATION")
                descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                gatt.writeDescriptor(descriptor)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed enabling BLE heart rate notifications", e)
        }
    }

    private fun handleCharacteristicBytes(uuid: UUID, bytes: ByteArray) {
        val nowMs = System.currentTimeMillis()
        when (uuid) {
            HEART_RATE_MEASUREMENT_UUID -> {
                val bpm = parseHeartRateMeasurement(bytes) ?: return
                val current = _connectionState.value
                if (current is SmartwatchConnectionState.Connected) {
                    _connectionState.value = current.copy(
                        liveHeartRateBpm = bpm,
                        supportsHeartRateStream = true,
                        connectionMode = WatchConnectionMode.BLE_HEART_RATE,
                        lastUpdatedMs = nowMs
                    )
                }
            }
            BATTERY_LEVEL_UUID -> {
                val battery = parseBatteryLevel(bytes) ?: return
                val current = _connectionState.value
                if (current is SmartwatchConnectionState.Connected) {
                    _connectionState.value = current.copy(
                        batteryPercent = battery,
                        lastUpdatedMs = nowMs
                    )
                }
            }
        }
    }

    private fun extractBluetoothDevice(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    private fun hasPermission(permission: String): Boolean =
        ActivityCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    companion object {
        private const val TAG = "SmartwatchBleMgr"
        private const val DEFAULT_SCAN_TIMEOUT_MS = 12_000L
        private const val CONNECT_TIMEOUT_MS = 10_000L

        val HEART_RATE_SERVICE_UUID: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        val HEART_RATE_MEASUREMENT_UUID: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
        val BATTERY_SERVICE_UUID: UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
        val BATTERY_LEVEL_UUID: UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

        /**
         * Decodes standard Bluetooth SIG Heart Rate Measurement characteristic (UUID 0x2A37).
         * Bit 0 of flags byte: 0 => UINT8 BPM at index 1; 1 => UINT16 little-endian BPM at indices 1..2.
         */
        fun parseHeartRateMeasurement(bytes: ByteArray): Int? {
            if (bytes.size < 2) return null
            val flags = bytes[0].toInt() and 0xFF
            val isUint16 = (flags and 0x01) != 0
            val bpm = if (isUint16) {
                if (bytes.size < 3) return null
                (bytes[1].toInt() and 0xFF) or ((bytes[2].toInt() and 0xFF) shl 8)
            } else {
                bytes[1].toInt() and 0xFF
            }
            return bpm.takeIf { it in 25..240 }
        }

        /**
         * Decodes standard Bluetooth SIG Battery Level characteristic (UUID 0x2A19).
         */
        fun parseBatteryLevel(bytes: ByteArray): Int? {
            if (bytes.isEmpty()) return null
            val level = bytes[0].toInt() and 0xFF
            return level.takeIf { it in 0..100 }
        }

        fun sanitizeDeviceDocId(rawIdentifier: String): String {
            val cleaned = rawIdentifier
                .trim()
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .trim('_')
                .take(100)
            return if (cleaned.isBlank()) "watch_ble" else "watch_$cleaned"
        }

        fun maskAddress(address: String): String {
            val trimmed = address.trim()
            return if (trimmed.length >= 5) "XX:XX:${trimmed.takeLast(5)}" else "XX:XX"
        }

        fun looksLikeSmartwatchName(name: String): Boolean {
            val lower = name.lowercase()
            return WATCH_KEYWORDS.any { lower.contains(it) }
        }

        private val WATCH_KEYWORDS = listOf(
            "watch", "galaxy", "pixel", "garmin", "fitbit", "amazfit", "zepp",
            "mi band", "smart band", "whoop", "oura", "polar", "suunto",
            "coros", "huawei", "oneplus", "ticwatch", "fossil", "noise", "boat", "fire-boltt"
        )
    }
}
