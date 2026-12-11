package com.example.data.model

data class BluetoothDeviceItem(
    val address: String, // MAC Address
    val name: String,
    val rssi: Int, // dBm
    val batteryLevel: Int?, // Battery percentage e.g. 85%, or null if unavailable
    val isBonded: Boolean,
    val deviceType: String, // BLE, Classic, Dual
    val majorClass: String, // Audio/Video, Phone, Wearable, Computer, Peripheral, Beacon
    val lastSeenMillis: Long = System.currentTimeMillis()
) {
    val proximityLabel: String
        get() = when {
            rssi >= -60 -> "Immediate (< 1m)"
            rssi >= -75 -> "Near (1 - 3m)"
            rssi >= -90 -> "Far (> 3m)"
            else -> "Very Distant"
        }
}

data class BluetoothState(
    val isSupported: Boolean = true,
    val isEnabled: Boolean = false,
    val isScanning: Boolean = false,
    val localName: String = "This Device",
    val bondedDevices: List<BluetoothDeviceItem> = emptyList(),
    val discoveredDevices: List<BluetoothDeviceItem> = emptyList()
) {
    val totalCount: Int
        get() = bondedDevices.size + discoveredDevices.size
}
