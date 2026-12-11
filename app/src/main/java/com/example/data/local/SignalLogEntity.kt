package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "signal_logs")
data class SignalLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestampMillis: Long = System.currentTimeMillis(),
    val signalType: String, // "WIFI", "CELLULAR", "GNSS", "BLUETOOTH"
    val identifier: String, // SSID, Carrier, Constellation count, Device Name
    val secondaryId: String, // BSSID, Cell ID, Fix Lat/Lng, MAC Address
    val signalMetric: Int, // dBm, sat count, or RSSI
    val metricUnit: String, // "dBm", "sats", "dB-Hz", "%"
    val statusLabel: String, // "Connected", "Fix Acquired", "Bonded", "Scan Result"
    val details: String // Extended human-readable metrics snapshot
)
