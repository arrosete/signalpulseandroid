package com.example.data.kernel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.model.GnssConstellation
import com.example.data.model.applyCarrierConfig
import com.example.data.telemetry.BluetoothTelemetryProvider
import com.example.data.telemetry.CellularTelemetryProvider
import com.example.data.telemetry.GnssTelemetryProvider
import com.example.data.telemetry.SimulationDataProvider
import com.example.data.telemetry.WifiTelemetryProvider

/**
 * Nominal HFSM StateId catalog for all four SignalScope RF agents.
 */
object SignalStateIds {
    val Idle = StateId("Idle")
    val PermissionGate = StateId("PermissionGate")
    val DemoSimulation = StateId("DemoSimulation")

    // Wi-Fi
    val WifiMonitoring = StateId("Monitoring")
    val WifiActiveScan = StateId("ActiveScan")
    val WifiThrottledBackoff = StateId("OsThrottledBackoff")

    // Cellular
    val CellularObserving = StateId("ObservingRadio")
    val CellularCarrierSync = StateId("CarrierConfigSync")

    // GNSS
    val GnssAcquiringFix = StateId("AcquiringFix")
    val GnssTracking3DFix = StateId("Tracking3DFix")
    val GnssXtraRefresh = StateId("XtraRefresh")
    val GnssColdStartReset = StateId("ColdStartReset")

    // Bluetooth
    val BtAdapterUnavailable = StateId("AdapterUnavailable")
    val BtBondedMonitor = StateId("BondedMonitor")
    val BtActiveDiscovery = StateId("ActiveDiscovery")
}

private fun Context.hasPermission(permission: String): Boolean {
    return try {
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    } catch (_: Exception) {
        false
    }
}

private fun Context.hasFineOrCoarseLocation(): Boolean =
    hasPermission(Manifest.permission.ACCESS_FINE_LOCATION) ||
        hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)

private fun Context.hasBluetoothRuntimePermissions(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        hasPermission(Manifest.permission.BLUETOOTH_SCAN) ||
            hasPermission(Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        hasFineOrCoarseLocation()
    }
}

/**
 * Factory creating all four Dominatus HFSM RF agents backed by Copeland strict hardware boundaries.
 */
object SignalRfAgentFactory {

    const val WIFI_AGENT_ID = "WifiAgent"
    const val CELLULAR_AGENT_ID = "CellularAgent"
    const val GNSS_AGENT_ID = "GnssAgent"
    const val BLUETOOTH_AGENT_ID = "BluetoothAgent"

    fun createWifiAgent(
        context: Context,
        provider: WifiTelemetryProvider
    ): AiAgent {
        fun syncHardwareToBlackboard(world: AiWorld) {
            world.blackboard.set(SignalBbKeys.WifiConnection, provider.connectionState.value, WIFI_AGENT_ID)
            world.blackboard.set(SignalBbKeys.WifiScanResults, provider.scanResults.value, WIFI_AGENT_ID)
            world.blackboard.set(SignalBbKeys.WifiBandDist, provider.bandDistribution.value, WIFI_AGENT_ID)
            world.blackboard.set(SignalBbKeys.WifiIsScanning, provider.isScanning.value, WIFI_AGENT_ID)
        }

        val handlers: Map<StateId, StateHandler> = mapOf(
            SignalStateIds.Idle to { world, _ ->
                sequence {
                    yield(AiStep.Goto(SignalStateIds.PermissionGate, "Boot Wi-Fi radio boundary"))
                }
            },
            SignalStateIds.PermissionGate to { world, agent ->
                sequence {
                    if (!context.hasFineOrCoarseLocation()) {
                        val fault = BoundaryFault(
                            domain = "Wi-Fi",
                            code = "WIFI_LOC_PERM_MISSING",
                            message = "Location permission needed for unredacted SSID/BSSID & scan results"
                        )
                        yield(AiStep.Fail(fault))
                        // Still allow connectivity monitoring via WifiTelemetryProvider
                        copeCatching("Wi-Fi", "WIFI_START") { provider.start() }
                        syncHardwareToBlackboard(world)
                        yield(AiStep.Wait(1500L))
                        if (context.hasFineOrCoarseLocation()) {
                            agent.clearFault()
                            yield(AiStep.Goto(SignalStateIds.WifiMonitoring, "Location permission granted"))
                        }
                    } else {
                        agent.clearFault()
                        val res = copeCatching("Wi-Fi", "WIFI_START") { provider.start() }
                        if (res is CopeResult.Err) {
                            yield(AiStep.Fail(res.error))
                        }
                        syncHardwareToBlackboard(world)
                        yield(AiStep.Goto(SignalStateIds.WifiMonitoring, "Hardware Wi-Fi boundary active"))
                    }
                }
            },
            SignalStateIds.WifiMonitoring to { world, agent ->
                sequence {
                    var tickCounter = 0
                    while (true) {
                        when (val cmdOpt = agent.pollCommandOfType<WifiCommand>()) {
                            is Option.Some -> when (cmdOpt.value) {
                                WifiCommand.RequestScan -> {
                                    yield(AiStep.Push(SignalStateIds.WifiActiveScan, "User requested Wi-Fi scan"))
                                    continue
                                }
                                WifiCommand.RefreshNow, WifiCommand.ForceResync -> {
                                    copeCatching("Wi-Fi", "WIFI_REFRESH") { provider.refreshCurrentConnection() }
                                }
                            }
                            Option.None -> Unit
                        }

                        if (tickCounter % 8 == 0) {
                            copeCatching("Wi-Fi", "WIFI_POLL") { provider.refreshCurrentConnection() }
                        }
                        syncHardwareToBlackboard(world)
                        tickCounter++
                        yield(AiStep.Yield)
                    }
                }
            },
            SignalStateIds.WifiActiveScan to { world, agent ->
                sequence {
                    val scanResult = copeCatching("Wi-Fi", "WIFI_SCAN") { provider.triggerScan() }
                    when (scanResult) {
                        is CopeResult.Err -> {
                            yield(AiStep.Fail(scanResult.error))
                            yield(AiStep.Pop("Scan failed at OS boundary"))
                        }
                        is CopeResult.Ok -> {
                            if (!scanResult.value) {
                                val throttleFault = BoundaryFault(
                                    domain = "Wi-Fi",
                                    code = "OS_SCAN_THROTTLED",
                                    message = "Android throttled WifiManager.startScan() (4 scans / 2 min limit)"
                                )
                                yield(AiStep.Fail(throttleFault))
                                syncHardwareToBlackboard(world)
                                yield(AiStep.Goto(SignalStateIds.WifiThrottledBackoff, "Entered OS throttle cooldown"))
                            } else {
                                agent.clearFault()
                                syncHardwareToBlackboard(world)
                                yield(AiStep.Wait(1000L))
                                syncHardwareToBlackboard(world)
                                yield(AiStep.Pop("Wi-Fi scan completed"))
                            }
                        }
                    }
                }
            },
            SignalStateIds.WifiThrottledBackoff to { world, agent ->
                sequence {
                    syncHardwareToBlackboard(world)
                    yield(AiStep.Wait(3500L))
                    agent.clearFault()
                    yield(AiStep.Pop("OS scan throttle cooldown complete"))
                }
            },
            SignalStateIds.DemoSimulation to { world, agent ->
                sequence {
                    val sampleConn = SimulationDataProvider.getSampleWifiConnection()
                    val sampleAps = SimulationDataProvider.getSampleWifiScanResults()
                    val sampleDist = SimulationDataProvider.getSampleBandDistribution(sampleAps)
                    world.blackboard.set(SignalBbKeys.WifiConnection, sampleConn, WIFI_AGENT_ID)
                    world.blackboard.set(SignalBbKeys.WifiScanResults, sampleAps, WIFI_AGENT_ID)
                    world.blackboard.set(SignalBbKeys.WifiBandDist, sampleDist, WIFI_AGENT_ID)
                    world.blackboard.set(SignalBbKeys.WifiIsScanning, false, WIFI_AGENT_ID)
                    agent.clearFault()
                    while (world.isDemoMode()) {
                        // Drain queued scan commands in demo mode
                        agent.pollCommandOfType<WifiCommand>()
                        yield(AiStep.Yield)
                    }
                    yield(AiStep.Pop("Exited Demo Mode -> returning to live Wi-Fi"))
                }
            }
        )

        val utilityRules = listOf(
            UtilityRule(
                id = "Wifi.DemoOverride",
                targetState = SignalStateIds.DemoSimulation,
                reason = "Demo Mode enabled",
                pushAsSubState = true,
                minScoreToTrigger = 0.90f
            ) { world, _ -> if (world.isDemoMode()) 0.98f else 0.0f }
        )

        return AiAgent(
            id = WIFI_AGENT_ID,
            domain = "Wi-Fi",
            initialState = SignalStateIds.Idle,
            stateHandlers = handlers,
            utilityRules = utilityRules
        )
    }

    fun createCellularAgent(
        context: Context,
        provider: CellularTelemetryProvider
    ): AiAgent {
        fun syncHardwareToBlackboard(world: AiWorld) {
            val config = provider.carrierConfig.value
            val configuredConn = provider.connectionState.value.applyCarrierConfig(config)
            val configuredTowers = provider.cellTowers.value.applyCarrierConfig(config)
            world.blackboard.set(SignalBbKeys.CellularConfig, config, CELLULAR_AGENT_ID)
            world.blackboard.set(SignalBbKeys.CellularConnection, configuredConn, CELLULAR_AGENT_ID)
            world.blackboard.set(SignalBbKeys.CellularTowers, configuredTowers, CELLULAR_AGENT_ID)
        }

        val handlers: Map<StateId, StateHandler> = mapOf(
            SignalStateIds.Idle to { _, _ ->
                sequence {
                    yield(AiStep.Goto(SignalStateIds.PermissionGate, "Boot Cellular telephony boundary"))
                }
            },
            SignalStateIds.PermissionGate to { world, agent ->
                sequence {
                    val hasPhone = context.hasPermission(Manifest.permission.READ_PHONE_STATE)
                    val hasLoc = context.hasFineOrCoarseLocation()
                    if (!hasPhone && !hasLoc) {
                        yield(
                            AiStep.Fail(
                                BoundaryFault(
                                    domain = "Cellular",
                                    code = "CELL_PERM_PARTIAL",
                                    message = "READ_PHONE_STATE / Location needed for full 5G NR/LTE cell tower telemetry"
                                )
                            )
                        )
                    } else {
                        agent.clearFault()
                    }
                    val startRes = copeCatching("Cellular", "CELL_START") { provider.start() }
                    if (startRes is CopeResult.Err) {
                        yield(AiStep.Fail(startRes.error))
                    }
                    syncHardwareToBlackboard(world)
                    yield(AiStep.Goto(SignalStateIds.CellularObserving, "Telephony callbacks registered"))
                }
            },
            SignalStateIds.CellularObserving to { world, agent ->
                sequence {
                    var tickCounter = 0
                    while (true) {
                        when (val cmdOpt = agent.pollCommandOfType<CellularCommand>()) {
                            is Option.Some -> when (val cmd = cmdOpt.value) {
                                CellularCommand.RefreshNow -> {
                                    copeCatching("Cellular", "CELL_REFRESH") { provider.refreshCellularInfo() }
                                }
                                is CellularCommand.UpdateConfig -> {
                                    copeCatching("Cellular", "CELL_CFG") { provider.updateCarrierConfig(cmd.transform) }
                                    yield(AiStep.Push(SignalStateIds.CellularCarrierSync, "Apply carrier provisioning policy"))
                                    continue
                                }
                                CellularCommand.ResetConfig -> {
                                    copeCatching("Cellular", "CELL_CFG_RESET") { provider.resetCarrierConfig() }
                                    yield(AiStep.Push(SignalStateIds.CellularCarrierSync, "Reset carrier provisioning policy"))
                                    continue
                                }
                            }
                            Option.None -> Unit
                        }

                        if (tickCounter % 12 == 0) {
                            copeCatching("Cellular", "CELL_POLL") { provider.refreshCellularInfo() }
                        }
                        syncHardwareToBlackboard(world)
                        tickCounter++
                        yield(AiStep.Yield)
                    }
                }
            },
            SignalStateIds.CellularCarrierSync to { world, _ ->
                sequence {
                    syncHardwareToBlackboard(world)
                    yield(AiStep.Wait(350L))
                    yield(AiStep.Pop("Carrier policy synchronized"))
                }
            },
            SignalStateIds.DemoSimulation to { world, agent ->
                sequence {
                    agent.clearFault()
                    while (world.isDemoMode()) {
                        when (val cmdOpt = agent.pollCommandOfType<CellularCommand>()) {
                            is Option.Some -> when (val cmd = cmdOpt.value) {
                                is CellularCommand.UpdateConfig -> provider.updateCarrierConfig(cmd.transform)
                                CellularCommand.ResetConfig -> provider.resetCarrierConfig()
                                CellularCommand.RefreshNow -> Unit
                            }
                            Option.None -> Unit
                        }
                        val cfg = provider.carrierConfig.value
                        val simConn = SimulationDataProvider.getSampleCellular().applyCarrierConfig(cfg)
                        val simTowers = SimulationDataProvider.getSampleCellTowers().applyCarrierConfig(cfg)
                        world.blackboard.set(SignalBbKeys.CellularConfig, cfg, CELLULAR_AGENT_ID)
                        world.blackboard.set(SignalBbKeys.CellularConnection, simConn, CELLULAR_AGENT_ID)
                        world.blackboard.set(SignalBbKeys.CellularTowers, simTowers, CELLULAR_AGENT_ID)
                        yield(AiStep.Yield)
                    }
                    yield(AiStep.Pop("Exited Demo Mode -> returning to live Cellular"))
                }
            }
        )

        val utilityRules = listOf(
            UtilityRule(
                id = "Cellular.DemoOverride",
                targetState = SignalStateIds.DemoSimulation,
                reason = "Demo Mode enabled",
                pushAsSubState = true,
                minScoreToTrigger = 0.90f
            ) { world, _ -> if (world.isDemoMode()) 0.98f else 0.0f }
        )

        return AiAgent(
            id = CELLULAR_AGENT_ID,
            domain = "Cellular",
            initialState = SignalStateIds.Idle,
            stateHandlers = handlers,
            utilityRules = utilityRules
        )
    }

    fun createGnssAgent(
        context: Context,
        provider: GnssTelemetryProvider
    ): AiAgent {
        fun syncHardwareToBlackboard(world: AiWorld) {
            val enabledMask = provider.enabledConstellations.value
            val filtered = provider.gnssState.value.applyConstellationFilter(enabledMask)
            world.blackboard.set(SignalBbKeys.GnssEnabledConstellations, enabledMask, GNSS_AGENT_ID)
            world.blackboard.set(SignalBbKeys.GnssTelemetry, filtered, GNSS_AGENT_ID)
        }

        fun drainNonBlockingCommands(agent: AiAgent, world: AiWorld): Option<StateId> {
            while (true) {
                when (val cmdOpt = agent.pollCommandOfType<GnssCommand>()) {
                    is Option.Some -> when (val cmd = cmdOpt.value) {
                        is GnssCommand.ToggleConstellation -> {
                            provider.toggleConstellation(cmd.constellation)
                            syncHardwareToBlackboard(world)
                        }
                        is GnssCommand.SetConstellations -> {
                            provider.setEnabledConstellations(cmd.constellations)
                            syncHardwareToBlackboard(world)
                        }
                        is GnssCommand.SetFullTracking -> {
                            provider.setFullTrackingEnabled(cmd.enabled)
                            syncHardwareToBlackboard(world)
                        }
                        is GnssCommand.SetDebugLogPaused -> {
                            provider.setDebugLogPaused(cmd.paused)
                            syncHardwareToBlackboard(world)
                        }
                        GnssCommand.ClearDebugLog -> {
                            provider.clearDebugLog()
                            syncHardwareToBlackboard(world)
                        }
                        GnssCommand.ForceResync -> {
                            copeCatching("GNSS", "GNSS_START") { provider.start() }
                            syncHardwareToBlackboard(world)
                        }
                        GnssCommand.RefreshXtra -> return Option.Some(SignalStateIds.GnssXtraRefresh)
                        GnssCommand.ColdStartReset -> return Option.Some(SignalStateIds.GnssColdStartReset)
                    }
                    Option.None -> return Option.None
                }
            }
        }

        val handlers: Map<StateId, StateHandler> = mapOf(
            SignalStateIds.Idle to { _, _ ->
                sequence {
                    yield(AiStep.Goto(SignalStateIds.PermissionGate, "Boot GNSS hardware receiver"))
                }
            },
            SignalStateIds.PermissionGate to { world, agent ->
                sequence {
                    if (!context.hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) {
                        yield(
                            AiStep.Fail(
                                BoundaryFault(
                                    domain = "GNSS",
                                    code = "GNSS_FINE_LOC_MISSING",
                                    message = "ACCESS_FINE_LOCATION required for GnssStatus.Callback & raw measurements"
                                )
                            )
                        )
                        syncHardwareToBlackboard(world)
                        yield(AiStep.Wait(1500L))
                    } else {
                        agent.clearFault()
                        val res = copeCatching("GNSS", "GNSS_START") { provider.start() }
                        if (res is CopeResult.Err) {
                            yield(AiStep.Fail(res.error))
                        }
                        syncHardwareToBlackboard(world)
                        yield(AiStep.Goto(SignalStateIds.GnssAcquiringFix, "GnssStatus & GnssMeasurements registered"))
                    }
                }
            },
            SignalStateIds.GnssAcquiringFix to { world, agent ->
                sequence {
                    while (true) {
                        when (val pushTarget = drainNonBlockingCommands(agent, world)) {
                            is Option.Some -> {
                                yield(AiStep.Push(pushTarget.value, "User triggered GNSS baseband procedure"))
                                continue
                            }
                            Option.None -> Unit
                        }
                        syncHardwareToBlackboard(world)
                        if (provider.gnssState.value.hasFix) {
                            yield(AiStep.Goto(SignalStateIds.GnssTracking3DFix, "3D GNSS position fix acquired"))
                        }
                        yield(AiStep.Yield)
                    }
                }
            },
            SignalStateIds.GnssTracking3DFix to { world, agent ->
                sequence {
                    while (true) {
                        when (val pushTarget = drainNonBlockingCommands(agent, world)) {
                            is Option.Some -> {
                                yield(AiStep.Push(pushTarget.value, "User triggered GNSS baseband procedure"))
                                continue
                            }
                            Option.None -> Unit
                        }
                        syncHardwareToBlackboard(world)
                        if (!provider.gnssState.value.hasFix) {
                            yield(AiStep.Goto(SignalStateIds.GnssAcquiringFix, "Lost 3D lock -> re-acquiring satellites"))
                        }
                        yield(AiStep.Yield)
                    }
                }
            },
            SignalStateIds.GnssXtraRefresh to { world, agent ->
                sequence {
                    val res = copeCatching("GNSS", "GNSS_XTRA_REFRESH") { provider.refreshGnss() }
                    when (res) {
                        is CopeResult.Err -> yield(AiStep.Fail(res.error))
                        is CopeResult.Ok -> {
                            if (!res.value) {
                                yield(
                                    AiStep.Fail(
                                        BoundaryFault(
                                            domain = "GNSS",
                                            code = "GNSS_XTRA_UNCONFIRMED",
                                            message = "OS returned false for force_xtra_injection / time injection"
                                        )
                                    )
                                )
                            } else {
                                agent.clearFault()
                            }
                        }
                    }
                    syncHardwareToBlackboard(world)
                    yield(AiStep.Wait(750L))
                    yield(AiStep.Pop("XTRA ephemeris refresh complete"))
                }
            },
            SignalStateIds.GnssColdStartReset to { world, agent ->
                sequence {
                    val res = copeCatching("GNSS", "GNSS_COLD_START") { provider.coldStartAndReacquireGnss() }
                    when (res) {
                        is CopeResult.Err -> yield(AiStep.Fail(res.error))
                        is CopeResult.Ok -> {
                            if (!res.value) {
                                yield(
                                    AiStep.Fail(
                                        BoundaryFault(
                                            domain = "GNSS",
                                            code = "GNSS_COLD_START_REJECTED",
                                            message = "OS ignored delete_aiding_data command"
                                        )
                                    )
                                )
                            } else {
                                agent.clearFault()
                            }
                        }
                    }
                    syncHardwareToBlackboard(world)
                    yield(AiStep.Wait(1000L))
                    yield(AiStep.Pop("A-GPS cold reset complete"))
                }
            },
            SignalStateIds.DemoSimulation to { world, agent ->
                sequence {
                    agent.clearFault()
                    while (world.isDemoMode()) {
                        when (val cmdOpt = agent.pollCommandOfType<GnssCommand>()) {
                            is Option.Some -> when (val cmd = cmdOpt.value) {
                                is GnssCommand.ToggleConstellation -> provider.toggleConstellation(cmd.constellation)
                                is GnssCommand.SetConstellations -> provider.setEnabledConstellations(cmd.constellations)
                                is GnssCommand.SetDebugLogPaused -> provider.setDebugLogPaused(cmd.paused)
                                GnssCommand.ClearDebugLog -> provider.clearDebugLog()
                                else -> Unit
                            }
                            Option.None -> Unit
                        }
                        val mask = provider.enabledConstellations.value
                        val simGnss = SimulationDataProvider.getSampleGnss().applyConstellationFilter(mask)
                        world.blackboard.set(SignalBbKeys.GnssEnabledConstellations, mask, GNSS_AGENT_ID)
                        world.blackboard.set(SignalBbKeys.GnssTelemetry, simGnss, GNSS_AGENT_ID)
                        yield(AiStep.Yield)
                    }
                    yield(AiStep.Pop("Exited Demo Mode -> returning to live GNSS"))
                }
            }
        )

        val utilityRules = listOf(
            UtilityRule(
                id = "Gnss.DemoOverride",
                targetState = SignalStateIds.DemoSimulation,
                reason = "Demo Mode enabled",
                pushAsSubState = true,
                minScoreToTrigger = 0.90f
            ) { world, _ -> if (world.isDemoMode()) 0.98f else 0.0f }
        )

        return AiAgent(
            id = GNSS_AGENT_ID,
            domain = "GNSS",
            initialState = SignalStateIds.Idle,
            stateHandlers = handlers,
            utilityRules = utilityRules
        )
    }

    fun createBluetoothAgent(
        context: Context,
        provider: BluetoothTelemetryProvider
    ): AiAgent {
        fun syncHardwareToBlackboard(world: AiWorld) {
            world.blackboard.set(SignalBbKeys.BluetoothTelemetry, provider.bluetoothState.value, BLUETOOTH_AGENT_ID)
        }

        val handlers: Map<StateId, StateHandler> = mapOf(
            SignalStateIds.Idle to { _, _ ->
                sequence {
                    yield(AiStep.Goto(SignalStateIds.PermissionGate, "Boot Bluetooth/BLE boundary"))
                }
            },
            SignalStateIds.PermissionGate to { world, agent ->
                sequence {
                    if (!context.hasBluetoothRuntimePermissions()) {
                        yield(
                            AiStep.Fail(
                                BoundaryFault(
                                    domain = "Bluetooth",
                                    code = "BT_PERM_MISSING",
                                    message = "BLUETOOTH_SCAN / BLUETOOTH_CONNECT permission required for BLE discovery"
                                )
                            )
                        )
                    } else {
                        agent.clearFault()
                    }
                    val res = copeCatching("Bluetooth", "BT_START") { provider.start() }
                    if (res is CopeResult.Err) {
                        yield(AiStep.Fail(res.error))
                    }
                    syncHardwareToBlackboard(world)
                    val st = provider.bluetoothState.value
                    if (!st.isSupported || !st.isEnabled) {
                        yield(AiStep.Goto(SignalStateIds.BtAdapterUnavailable, "Bluetooth adapter off or unavailable"))
                    } else {
                        yield(AiStep.Goto(SignalStateIds.BtBondedMonitor, "Bluetooth adapter ready"))
                    }
                }
            },
            SignalStateIds.BtAdapterUnavailable to { world, agent ->
                sequence {
                    while (true) {
                        agent.pollCommandOfType<BluetoothCommand>()
                        copeCatching("Bluetooth", "BT_STATUS") { provider.refreshStatus() }
                        syncHardwareToBlackboard(world)
                        val st = provider.bluetoothState.value
                        if (st.isSupported && st.isEnabled) {
                            agent.clearFault()
                            copeCatching("Bluetooth", "BT_BONDED") { provider.refreshBondedDevices() }
                            yield(AiStep.Goto(SignalStateIds.BtBondedMonitor, "Bluetooth adapter enabled"))
                        }
                        yield(AiStep.Wait(1500L))
                    }
                }
            },
            SignalStateIds.BtBondedMonitor to { world, agent ->
                sequence {
                    var tickCounter = 0
                    while (true) {
                        when (val cmdOpt = agent.pollCommandOfType<BluetoothCommand>()) {
                            is Option.Some -> when (cmdOpt.value) {
                                BluetoothCommand.StartDiscovery -> {
                                    yield(AiStep.Push(SignalStateIds.BtActiveDiscovery, "User started BLE + Classic discovery"))
                                    continue
                                }
                                BluetoothCommand.StopDiscovery -> {
                                    copeCatching("Bluetooth", "BT_STOP_SCAN") { provider.stopScan() }
                                }
                                BluetoothCommand.ForceResync -> {
                                    copeCatching("Bluetooth", "BT_RESYNC") {
                                        provider.refreshStatus()
                                        provider.refreshBondedDevices()
                                    }
                                }
                            }
                            Option.None -> Unit
                        }
                        if (tickCounter % 16 == 0) {
                            copeCatching("Bluetooth", "BT_STATUS") { provider.refreshStatus() }
                        }
                        syncHardwareToBlackboard(world)
                        val st = provider.bluetoothState.value
                        if (!st.isSupported || !st.isEnabled) {
                            yield(AiStep.Goto(SignalStateIds.BtAdapterUnavailable, "Bluetooth adapter disabled"))
                        }
                        tickCounter++
                        yield(AiStep.Yield)
                    }
                }
            },
            SignalStateIds.BtActiveDiscovery to { world, agent ->
                sequence {
                    val startRes = copeCatching("Bluetooth", "BT_SCAN_START") { provider.startScan() }
                    when (startRes) {
                        is CopeResult.Err -> {
                            yield(AiStep.Fail(startRes.error))
                            yield(AiStep.Pop("Bluetooth scan failed at OS boundary"))
                        }
                        is CopeResult.Ok -> {
                            if (!startRes.value) {
                                yield(
                                    AiStep.Fail(
                                        BoundaryFault(
                                            domain = "Bluetooth",
                                            code = "BT_SCAN_REJECTED",
                                            message = "Bluetooth adapter rejected scan start (check radio/permissions)"
                                        )
                                    )
                                )
                                yield(AiStep.Pop("Bluetooth scan rejected"))
                            } else {
                                agent.clearFault()
                                while (true) {
                                    when (val cmdOpt = agent.pollCommandOfType<BluetoothCommand>()) {
                                        is Option.Some -> when (cmdOpt.value) {
                                            BluetoothCommand.StopDiscovery -> {
                                                copeCatching("Bluetooth", "BT_SCAN_STOP") { provider.stopScan() }
                                                syncHardwareToBlackboard(world)
                                                yield(AiStep.Pop("User stopped Bluetooth discovery"))
                                            }
                                            else -> Unit
                                        }
                                        Option.None -> Unit
                                    }
                                    syncHardwareToBlackboard(world)
                                    if (!provider.bluetoothState.value.isScanning) {
                                        yield(AiStep.Pop("Bluetooth discovery finished"))
                                    }
                                    yield(AiStep.Yield)
                                }
                            }
                        }
                    }
                }
            },
            SignalStateIds.DemoSimulation to { world, agent ->
                sequence {
                    val simBt = SimulationDataProvider.getSampleBluetooth()
                    world.blackboard.set(SignalBbKeys.BluetoothTelemetry, simBt, BLUETOOTH_AGENT_ID)
                    agent.clearFault()
                    while (world.isDemoMode()) {
                        agent.pollCommandOfType<BluetoothCommand>()
                        yield(AiStep.Yield)
                    }
                    yield(AiStep.Pop("Exited Demo Mode -> returning to live Bluetooth"))
                }
            }
        )

        val utilityRules = listOf(
            UtilityRule(
                id = "Bluetooth.DemoOverride",
                targetState = SignalStateIds.DemoSimulation,
                reason = "Demo Mode enabled",
                pushAsSubState = true,
                minScoreToTrigger = 0.90f
            ) { world, _ -> if (world.isDemoMode()) 0.98f else 0.0f }
        )

        return AiAgent(
            id = BLUETOOTH_AGENT_ID,
            domain = "Bluetooth",
            initialState = SignalStateIds.Idle,
            stateHandlers = handlers,
            utilityRules = utilityRules
        )
    }
}
