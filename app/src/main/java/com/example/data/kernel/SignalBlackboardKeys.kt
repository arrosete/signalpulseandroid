package com.example.data.kernel

import com.example.data.model.BluetoothState
import com.example.data.model.CellTowerData
import com.example.data.model.CellularCarrierConfig
import com.example.data.model.CellularConnectionState
import com.example.data.model.GnssConnectionState
import com.example.data.model.GnssConstellation
import com.example.data.model.WifiAccessPoint
import com.example.data.model.WifiBandDistribution
import com.example.data.model.WifiConnectionState

/**
 * Centralized typed Dominatus Blackboard key registry for all SignalScope RF domains.
 */
object SignalBbKeys {
    // Kernel / System
    val DemoMode = BbKey<Boolean>(
        name = "System.DemoMode",
        typeTag = "Boolean",
        domain = "System",
        formatter = { if (it) "ACTIVE (Simulated RF)" else "OFF (Live Hardware)" }
    )

    val LastSnapshotSummary = BbKey<String>(
        name = "History.LastSnapshot",
        typeTag = "Option<String>",
        domain = "System",
        formatter = { it }
    )

    // Wi-Fi
    val WifiConnection = BbKey<WifiConnectionState>(
        name = "Wifi.ActiveLink",
        typeTag = "WifiConnectionRecord",
        domain = "Wi-Fi",
        formatter = { w ->
            if (w.isConnected) "${w.ssid} • ${w.rssi} dBm • Ch ${w.channel} (${w.band}, ${w.channelWidth}) • ${w.linkSpeedMbps} Mbps"
            else "Disconnected"
        }
    )

    val WifiScanResults = BbKey<List<WifiAccessPoint>>(
        name = "Wifi.ScanTable",
        typeTag = "ReadOnlyList<WifiAp>",
        domain = "Wi-Fi",
        formatter = { list ->
            val top = list.firstOrNull()
            if (top != null) "${list.size} APs • Strongest: ${top.ssid} (${top.rssi} dBm, ${top.band})"
            else "0 APs cached"
        }
    )

    val WifiBandDist = BbKey<WifiBandDistribution>(
        name = "Wifi.BandDistribution",
        typeTag = "BandDistRecord",
        domain = "Wi-Fi",
        formatter = { d ->
            "2.4G:${d.band24GhzCount} | 5G:${d.band5GhzCount} | 6G:${d.band6GhzCount} • Rec Ch 2.4=${d.recommendedChannel24Ghz}"
        }
    )

    val WifiIsScanning = BbKey<Boolean>(
        name = "Wifi.ScanActive",
        typeTag = "Boolean",
        domain = "Wi-Fi",
        formatter = { if (it) "SCANNING" else "IDLE" }
    )

    // Cellular
    val CellularConnection = BbKey<CellularConnectionState>(
        name = "Cellular.ServingLink",
        typeTag = "CellularLinkRecord",
        domain = "Cellular",
        formatter = { c ->
            if (c.isAvailable) "${c.carrierName} • ${c.generation} ${c.radioAccessTechnology} • ${c.signalDbm} dBm • ${c.carrierAggregationSummary}"
            else "No Serving Cell"
        }
    )

    val CellularTowers = BbKey<List<CellTowerData>>(
        name = "Cellular.NeighborCells",
        typeTag = "ReadOnlyList<CellTower>",
        domain = "Cellular",
        formatter = { list ->
            val serving = list.count { it.isRegistered }
            "${list.size} cells ($serving serving, ${list.size - serving} neighbors)"
        }
    )

    val CellularConfig = BbKey<CellularCarrierConfig>(
        name = "Cellular.CarrierPolicy",
        typeTag = "CarrierConfigRecord",
        domain = "Cellular",
        formatter = { cfg ->
            "VoWiFi=${if (cfg.voWifiProvisioned) "ON" else "OFF"} • VoLTE=${if (cfg.voLteProvisioned) "ON" else "OFF"} • CA=${if (cfg.carrierAggregationEnabled) "ON" else "OFF"}"
        }
    )

    // GNSS
    val GnssTelemetry = BbKey<GnssConnectionState>(
        name = "Gnss.ConstellationState",
        typeTag = "GnssFixRecord",
        domain = "GNSS",
        formatter = { g ->
            val fix = if (g.hasFix) "3D FIX" else "SEARCHING"
            "$fix • Used ${g.satellitesUsedInFix}/${g.satellitesInView} (Raw ${g.rawHardwareSatelliteCount}) • Avg ${g.avgCn0DbHz.toInt()} dB-Hz"
        }
    )

    val GnssEnabledConstellations = BbKey<Set<GnssConstellation>>(
        name = "Gnss.ConstellationMask",
        typeTag = "Set<GnssConstellation>",
        domain = "GNSS",
        formatter = { set -> set.joinToString(",") { it.shortCode } }
    )

    // Bluetooth
    val BluetoothTelemetry = BbKey<BluetoothState>(
        name = "Bluetooth.RadioState",
        typeTag = "BluetoothRadioRecord",
        domain = "Bluetooth",
        formatter = { bt ->
            val radio = if (!bt.isSupported) "UNSUPPORTED" else if (bt.isEnabled) "ON" else "OFF"
            "$radio • ${bt.bondedDevices.size} paired, ${bt.discoveredDevices.size} discovered • Scan=${if (bt.isScanning) "ACTIVE" else "IDLE"}"
        }
    )

    fun registerAll(blackboard: Blackboard) {
        blackboard.register(DemoMode, Option.Some(false), "Kernel")
        blackboard.register(LastSnapshotSummary, Option.None, "Kernel")
        blackboard.register(WifiConnection, Option.Some(WifiConnectionState()), "WifiAgent")
        blackboard.register(WifiScanResults, Option.Some(emptyList()), "WifiAgent")
        blackboard.register(WifiBandDist, Option.Some(WifiBandDistribution()), "WifiAgent")
        blackboard.register(WifiIsScanning, Option.Some(false), "WifiAgent")
        blackboard.register(CellularConnection, Option.Some(CellularConnectionState()), "CellularAgent")
        blackboard.register(CellularTowers, Option.Some(emptyList()), "CellularAgent")
        blackboard.register(CellularConfig, Option.Some(CellularCarrierConfig()), "CellularAgent")
        blackboard.register(GnssTelemetry, Option.Some(GnssConnectionState()), "GnssAgent")
        blackboard.register(GnssEnabledConstellations, Option.Some(GnssConstellation.DEFAULT_ENABLED_CONSTELLATIONS), "GnssAgent")
        blackboard.register(BluetoothTelemetry, Option.Some(BluetoothState()), "BluetoothAgent")
    }
}

/**
 * Typed command envelopes enqueued into Dominatus agents from UI/Repository actions.
 */
sealed interface WifiCommand {
    data object RequestScan : WifiCommand
    data object RefreshNow : WifiCommand
    data object ForceResync : WifiCommand
}

sealed interface CellularCommand {
    data object RefreshNow : CellularCommand
    data class UpdateConfig(val transform: (CellularCarrierConfig) -> CellularCarrierConfig) : CellularCommand
    data object ResetConfig : CellularCommand
}

sealed interface GnssCommand {
    data object RefreshXtra : GnssCommand
    data object ColdStartReset : GnssCommand
    data class ToggleConstellation(val constellation: GnssConstellation) : GnssCommand
    data class SetConstellations(val constellations: Set<GnssConstellation>) : GnssCommand
    data class SetFullTracking(val enabled: Boolean) : GnssCommand
    data class SetDebugLogPaused(val paused: Boolean) : GnssCommand
    data object ClearDebugLog : GnssCommand
    data object ForceResync : GnssCommand
}

sealed interface BluetoothCommand {
    data object StartDiscovery : BluetoothCommand
    data object StopDiscovery : BluetoothCommand
    data object ForceResync : BluetoothCommand
}
