package com.example.data.telemetry

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import com.example.data.model.BluetoothDeviceItem
import com.example.data.model.BluetoothState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BluetoothTelemetryProvider(private val context: Context) {
    private val bluetoothManager = context.applicationContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val _bluetoothState = MutableStateFlow(BluetoothState())
    val bluetoothState: StateFlow<BluetoothState> = _bluetoothState.asStateFlow()

    private val discoveredMap = mutableMapOf<String, BluetoothDeviceItem>()
    private val batteryLevelMap = mutableMapOf<String, Int>()

    private val scope = CoroutineScope(Dispatchers.Default)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE).toInt()
                    if (device != null && rssi != Short.MIN_VALUE.toInt()) {
                        addOrUpdateDiscovered(device, rssi)
                    }
                }
                "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED" -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    val battery = intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
                    if (device != null && battery in 0..100) {
                        batteryLevelMap[device.address] = battery
                        refreshBondedDevices()
                    }
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    refreshStatus()
                }
            }
        }
    }

    private val leScanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            result?.let { res ->
                val device = res.device ?: return
                val rssi = res.rssi
                addOrUpdateDiscovered(device, rssi)
            }
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>?) {
            results?.forEach { res ->
                res.device?.let { addOrUpdateDiscovered(it, res.rssi) }
            }
        }

        override fun onScanFailed(errorCode: Int) {
            _bluetoothState.value = _bluetoothState.value.copy(isScanning = false)
        }
    }

    fun start() {
        try {
            val filter = IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED")
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
        } catch (_: Exception) {}

        refreshStatus()
        refreshBondedDevices()
    }

    fun stop() {
        stopScan()
        try {
            context.unregisterReceiver(receiver)
        } catch (_: Exception) {}
    }

    @SuppressLint("MissingPermission")
    fun refreshStatus() {
        val isEnabled = adapter?.isEnabled == true
        val localName = try { adapter?.name ?: "Android Device" } catch (_: SecurityException) { "Android Device" } catch (_: Exception) { "Android Device" }
        _bluetoothState.value = _bluetoothState.value.copy(
            isSupported = adapter != null,
            isEnabled = isEnabled,
            localName = localName
        )
    }

    @SuppressLint("MissingPermission")
    fun refreshBondedDevices() {
        scope.launch {
            if (adapter == null || !adapter.isEnabled) {
                _bluetoothState.value = _bluetoothState.value.copy(bondedDevices = emptyList())
                return@launch
            }

            try {
                val bonded = adapter.bondedDevices ?: emptySet()
                val list = bonded.map { dev ->
                    val name = dev.name ?: "Paired Bluetooth Device"
                    val address = dev.address
                    val battery = batteryLevelMap[address] ?: queryDeviceBatteryLevel(dev)
                    val devType = getDeviceTypeName(dev.type)
                    val devClass = getMajorClassName(dev.bluetoothClass)

                    BluetoothDeviceItem(
                        address = address,
                        name = name,
                        rssi = -58, // Standard nearby bonded estimation
                        batteryLevel = battery,
                        isBonded = true,
                        deviceType = devType,
                        majorClass = devClass
                    )
                }
                _bluetoothState.value = _bluetoothState.value.copy(bondedDevices = list)
            } catch (_: Exception) {}
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan(): Boolean {
        if (adapter == null || !adapter.isEnabled) return false
        _bluetoothState.value = _bluetoothState.value.copy(isScanning = true)
        return try {
            adapter.bluetoothLeScanner?.startScan(leScanCallback)
            adapter.startDiscovery()
            true
        } catch (_: Exception) {
            _bluetoothState.value = _bluetoothState.value.copy(isScanning = false)
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        _bluetoothState.value = _bluetoothState.value.copy(isScanning = false)
        try {
            adapter?.bluetoothLeScanner?.stopScan(leScanCallback)
            adapter?.cancelDiscovery()
        } catch (_: Exception) {}
    }

    @SuppressLint("MissingPermission")
    private fun addOrUpdateDiscovered(device: BluetoothDevice, rssi: Int) {
        scope.launch {
            val addr = device.address ?: return@launch
            val rawName = try { device.name } catch (_: Exception) { null }
            val name = if (rawName.isNullOrBlank()) "BLE Device [${addr.takeLast(5)}]" else rawName
            val battery = batteryLevelMap[addr] ?: queryDeviceBatteryLevel(device)
            val devType = getDeviceTypeName(device.type)
            val devClass = getMajorClassName(device.bluetoothClass)

            val item = BluetoothDeviceItem(
                address = addr,
                name = name,
                rssi = rssi,
                batteryLevel = battery,
                isBonded = device.bondState == BluetoothDevice.BOND_BONDED,
                deviceType = devType,
                majorClass = devClass,
                lastSeenMillis = System.currentTimeMillis()
            )

            discoveredMap[addr] = item
            _bluetoothState.value = _bluetoothState.value.copy(
                discoveredDevices = discoveredMap.values.sortedByDescending { it.rssi }
            )
        }
    }

    @SuppressLint("PrivateApi")
    private fun queryDeviceBatteryLevel(device: BluetoothDevice): Int? {
        return try {
            val method = device.javaClass.getMethod("getBatteryLevel")
            val level = method.invoke(device) as? Int
            if (level != null && level in 0..100) level else null
        } catch (_: Exception) {
            null
        }
    }

    private fun getDeviceTypeName(type: Int): String {
        return when (type) {
            BluetoothDevice.DEVICE_TYPE_CLASSIC -> "Classic (BR/EDR)"
            BluetoothDevice.DEVICE_TYPE_LE -> "Bluetooth LE"
            BluetoothDevice.DEVICE_TYPE_DUAL -> "Dual Mode"
            else -> "BLE / Smart"
        }
    }

    private fun getMajorClassName(btClass: BluetoothClass?): String {
        if (btClass == null) return "Peripheral"
        return when (btClass.majorDeviceClass) {
            BluetoothClass.Device.Major.AUDIO_VIDEO -> "Audio / Headset"
            BluetoothClass.Device.Major.PHONE -> "Smart Phone"
            BluetoothClass.Device.Major.COMPUTER -> "Computer"
            BluetoothClass.Device.Major.WEARABLE -> "Wearable / Watch"
            BluetoothClass.Device.Major.PERIPHERAL -> "Input / Peripheral"
            BluetoothClass.Device.Major.HEALTH -> "Health Sensor"
            BluetoothClass.Device.Major.TOY -> "Smart Toy"
            else -> "Smart Device"
        }
    }
}
