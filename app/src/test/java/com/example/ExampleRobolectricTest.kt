package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.kernel.getOrElse
import com.example.data.model.CellularUtils
import com.example.data.model.GnssBandUtils
import com.example.data.model.GnssConstellation
import com.example.data.model.WifiUtils
import com.example.data.telemetry.SimulationDataProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("SignalScope", appName)
    }

    @Test
    fun `wifi frequency to channel conversion across 2_4GHz 5GHz and 6GHz`() {
        assertEquals(1, WifiUtils.frequencyToChannel(2412))
        assertEquals(6, WifiUtils.frequencyToChannel(2437))
        assertEquals(11, WifiUtils.frequencyToChannel(2462))
        assertEquals(36, WifiUtils.frequencyToChannel(5180))
        assertEquals(48, WifiUtils.frequencyToChannel(5240))
        // 6 GHz IEEE 802.11ax/be channel mapping
        assertEquals(1, WifiUtils.frequencyToChannel(5955))
        assertEquals(13, WifiUtils.frequencyToChannel(6015))
        assertEquals(37, WifiUtils.frequencyToChannel(6135))
        assertEquals(69, WifiUtils.frequencyToChannel(6295))

        // Channel to center frequency MHz conversion for Spectrum Analyzer X-axis
        assertEquals(2412, WifiUtils.channelToFrequencyMhz(1, "2.4 GHz"))
        assertEquals(5180, WifiUtils.channelToFrequencyMhz(36, "5 GHz"))
        assertEquals(6015, WifiUtils.channelToFrequencyMhz(13, "6 GHz"))
        assertEquals(6135, WifiUtils.channelToFrequencyMhz(37, "6 GHz"))
    }

    @Test
    fun `wifi security parser recognizes WPA3 and WPA2`() {
        val wpa3 = WifiUtils.parseSecurityProtocol("[WPA3-SAE-CCMP][RSN-SAE-CCMP][ESS]")
        assertEquals("WPA3-Personal (SAE)", wpa3)

        val wpa2 = WifiUtils.parseSecurityProtocol("[WPA2-PSK-CCMP][ESS]")
        assertEquals("WPA2-Personal (PSK)", wpa2)

        val owe = WifiUtils.parseSecurityProtocol("[OWE][ESS]")
        assertEquals("OWE (Enhanced Open)", owe)
    }

    @Test
    fun `mac oui resolver identifies enterprise consumer and OEM ODM manufacturers`() {
        assertEquals("Cisco Meraki", WifiUtils.resolveManufacturerFromBssid("3C:52:A1:B8:2D:E4"))
        assertEquals("Ubiquiti Inc.", WifiUtils.resolveManufacturerFromBssid("74:83:C2:59:E1:90"))
        assertEquals("Realtek Semiconductor", WifiUtils.resolveManufacturerFromBssid("00:E0:4C:68:01:22"))
        assertEquals("Aruba (HPE)", WifiUtils.resolveManufacturerFromBssid("A4:2B:B0:11:7C:F2"))

        // OEM / ODM manufacturers
        assertEquals("Sagemcom Broadband", WifiUtils.resolveManufacturerFromBssid("F4:CA:E5:11:22:33"))
        assertEquals("Askey Computer", WifiUtils.resolveManufacturerFromBssid("B8:C7:4A:11:22:33"))
        assertEquals("Sercomm Corp.", WifiUtils.resolveManufacturerFromBssid("E8:F1:B0:11:22:33"))
        assertEquals("HUMAX Co., Ltd.", WifiUtils.resolveManufacturerFromBssid("00:03:78:11:22:33"))
        assertEquals("CIG (Cambridge Ind.)", WifiUtils.resolveManufacturerFromBssid("58:2F:F7:11:22:33"))
        assertEquals("Actiontec Electronics", WifiUtils.resolveManufacturerFromBssid("00:24:7B:11:22:33"))
        assertEquals("Zyxel Communications", WifiUtils.resolveManufacturerFromBssid("50:67:F0:11:22:33"))
        assertEquals("Nokia Solutions", WifiUtils.resolveManufacturerFromBssid("0C:7C:28:11:22:33"))
    }

    @Test
    fun `carrier brand detector identifies LATAM China Taiwan and Europe operators`() {
        // Latin America
        assertEquals(com.example.ui.components.CarrierBrand.CLARO, com.example.ui.components.detectCarrierBrand("Claro BR", "72405"))
        assertEquals(com.example.ui.components.CarrierBrand.TELCEL, com.example.ui.components.detectCarrierBrand("Telcel", "334020"))
        assertEquals(com.example.ui.components.CarrierBrand.MOVISTAR, com.example.ui.components.detectCarrierBrand("Movistar", "73002"))
        assertEquals(com.example.ui.components.CarrierBrand.VIVO, com.example.ui.components.detectCarrierBrand("Vivo", "72406"))
        assertEquals(com.example.ui.components.CarrierBrand.TIM, com.example.ui.components.detectCarrierBrand("TIM Brasil", "72402"))
        assertEquals(com.example.ui.components.CarrierBrand.ENTEL, com.example.ui.components.detectCarrierBrand("Entel PCS", "73001"))
        assertEquals(com.example.ui.components.CarrierBrand.TIGO, com.example.ui.components.detectCarrierBrand("Tigo", "732103"))

        // China
        assertEquals(com.example.ui.components.CarrierBrand.CHINA_MOBILE, com.example.ui.components.detectCarrierBrand("中国移动", "46000"))
        assertEquals(com.example.ui.components.CarrierBrand.CHINA_UNICOM, com.example.ui.components.detectCarrierBrand("China Unicom", "46001"))
        assertEquals(com.example.ui.components.CarrierBrand.CHINA_TELECOM, com.example.ui.components.detectCarrierBrand("China Telecom", "46003"))
        assertEquals(com.example.ui.components.CarrierBrand.CHINA_BROADNET, com.example.ui.components.detectCarrierBrand("中国广电", "46015"))

        // Taiwan
        assertEquals(com.example.ui.components.CarrierBrand.CHUNGHWA, com.example.ui.components.detectCarrierBrand("中華電信", "46692"))
        assertEquals(com.example.ui.components.CarrierBrand.TAIWAN_MOBILE, com.example.ui.components.detectCarrierBrand("台灣大哥大", "46697"))
        assertEquals(com.example.ui.components.CarrierBrand.FAREASTONE, com.example.ui.components.detectCarrierBrand("遠傳電信", "46601"))

        // Europe
        assertEquals(com.example.ui.components.CarrierBrand.VODAFONE, com.example.ui.components.detectCarrierBrand("Vodafone.de", "26202"))
        assertEquals(com.example.ui.components.CarrierBrand.ORANGE, com.example.ui.components.detectCarrierBrand("Orange F", "20801"))
        assertEquals(com.example.ui.components.CarrierBrand.O2, com.example.ui.components.detectCarrierBrand("O2 - UK", "23410"))
        assertEquals(com.example.ui.components.CarrierBrand.SFR, com.example.ui.components.detectCarrierBrand("SFR", "20810"))
        assertEquals(com.example.ui.components.CarrierBrand.SWISSCOM, com.example.ui.components.detectCarrierBrand("Swisscom", "22801"))
        assertEquals(com.example.ui.components.CarrierBrand.KPN, com.example.ui.components.detectCarrierBrand("KPN", "20408"))
        assertEquals(com.example.ui.components.CarrierBrand.TELIA, com.example.ui.components.detectCarrierBrand("Telia SE", "24001"))
        assertEquals(com.example.ui.components.CarrierBrand.TELENOR, com.example.ui.components.detectCarrierBrand("Telenor", "24201"))
        assertEquals(com.example.ui.components.CarrierBrand.THREE, com.example.ui.components.detectCarrierBrand("3 UK", "23420"))
        assertEquals(com.example.ui.components.CarrierBrand.EE, com.example.ui.components.detectCarrierBrand("EE", "23430"))
    }

    @Test
    fun `ap capabilities parser extracts RTT and 6GHz APs report 320 MHz`() {
        val caps = WifiUtils.parseAdvertisedCapabilities(
            capabilities = "[WPA3-SAE-GCMP-256][EHT][MLO][320MHZ][802.11AZ][802.11MC][RRM][BTM][MFPR][TWT][ESS]",
            is80211mcResponder = true,
            is80211azResponder = true
        )
        assertTrue(caps.contains("802.11mc RTT (FTM)"))
        assertTrue(caps.contains("802.11az RTT (NTB)"))
        assertTrue(caps.contains("MLO (Multi-Link)"))

        val sample6GhzAps = SimulationDataProvider.getSampleWifiScanResults().filter { it.band == "6 GHz" }
        assertTrue(sample6GhzAps.isNotEmpty())
        sample6GhzAps.forEach { ap ->
            assertEquals("320 MHz", ap.channelWidth)
            assertEquals(320, ap.channelWidthMhz)
        }
    }

    @Test
    fun `cellular technology generation RAT and carrier aggregation frequencies are populated`() {
        val cell = SimulationDataProvider.getSampleCellular()
        assertEquals("5G", cell.generation)
        assertEquals("NR", cell.radioAccessTechnology)
        assertTrue(cell.isCarrierAggregationActive)
        assertEquals(4, cell.activeFrequencies.size)
        assertEquals(150, cell.totalAggregatedBandwidthMhz)

        val nrBand = CellularUtils.nrArfcnToBandInfo(650000)
        assertEquals("n77", nrBand.bandNumber)
        assertEquals(3750.0, nrBand.downlinkFreqMhz, 0.1)

        val lteBand66 = CellularUtils.earfcnToBandInfo(66786)
        assertEquals("B66", lteBand66.bandNumber)
        assertEquals(2145.0, lteBand66.downlinkFreqMhz, 0.1)
    }

    @Test
    fun `gnss space vehicles expose L1 and L5 bands`() {
        val gnss = SimulationDataProvider.getSampleGnss()
        assertTrue(gnss.satellites.isNotEmpty())

        val gps14 = gnss.satellites.first { it.constellation == GnssConstellation.GPS && it.svid == 14 }
        val bandLabels = gps14.resolvedBands.map { it.bandLabel }
        assertTrue(bandLabels.contains("L1"))
        assertTrue(bandLabels.contains("L5"))

        val l1Sig = GnssBandUtils.resolveBandSignal(GnssConstellation.GPS, 1_575_420_000L)
        assertEquals("L1", l1Sig.bandLabel)
        assertEquals(1575.42, l1Sig.frequencyMhz, 0.01)

        val l5Sig = GnssBandUtils.resolveBandSignal(GnssConstellation.GPS, 1_176_450_000L)
        assertEquals("L5", l5Sig.bandLabel)
        assertEquals(1176.45, l5Sig.frequencyMhz, 0.01)
    }

    @Test
    fun `wifi cellular and gnss channel start and stop frequencies follow RF standards`() {
        // Wi-Fi IEEE 802.11 channel spans
        val wifiConn = SimulationDataProvider.getSampleWifiConnection() // 5GHz Ch 48, center 5210, 80 MHz
        assertEquals(5170, wifiConn.startFreqMhz)
        assertEquals(5250, wifiConn.endFreqMhz)

        val (ch1Start, ch1End) = WifiUtils.channelSpanMhz(2412, 20)
        assertEquals(2402, ch1Start)
        assertEquals(2422, ch1End)

        val ap6g = SimulationDataProvider.getSampleWifiScanResults().first { it.band == "6 GHz" && it.centerFreqMhz == 6105 }
        assertEquals(5945, ap6g.startFreqMhz)
        assertEquals(6265, ap6g.endFreqMhz)

        // Cellular 3GPP channel spans
        val cell = SimulationDataProvider.getSampleCellular()
        val pccN77 = cell.activeFrequencies.first { it.bandNumber == "n77" }
        assertEquals(3700.0, pccN77.startFreqMhz, 0.1)
        assertEquals(3800.0, pccN77.endFreqMhz, 0.1)
        assertEquals(3700.0 to 4200.0, pccN77.bandAllocationSpanMhz)

        val sccB66 = cell.activeFrequencies.first { it.bandNumber == "B66" }
        assertEquals(2135.0, sccB66.startFreqMhz, 0.1)
        assertEquals(2155.0, sccB66.endFreqMhz, 0.1)

        val sccB13 = cell.activeFrequencies.first { it.bandNumber == "B13" }
        assertEquals(746.0, sccB13.startFreqMhz, 0.1)
        assertEquals(756.0, sccB13.endFreqMhz, 0.1)

        // GNSS ICD channel spans
        val l1Sig = GnssBandUtils.resolveBandSignal(GnssConstellation.GPS, 1_575_420_000L)
        assertEquals(24.0, l1Sig.bandwidthMhz, 0.01)
        assertEquals(1563.42, l1Sig.startFreqMhz, 0.01)
        assertEquals(1587.42, l1Sig.endFreqMhz, 0.01)

        val l5Sig = GnssBandUtils.resolveBandSignal(GnssConstellation.GPS, 1_176_450_000L)
        assertEquals(24.0, l5Sig.bandwidthMhz, 0.01)
        assertEquals(1164.45, l5Sig.startFreqMhz, 0.01)
        assertEquals(1188.45, l5Sig.endFreqMhz, 0.01)
    }

    @Test
    fun `gnss constellation configuration disables GLONASS and BeiDou by default and allows enabling them`() {
        val defaultSet = GnssConstellation.DEFAULT_ENABLED_CONSTELLATIONS
        assertTrue(defaultSet.contains(GnssConstellation.GPS))
        assertTrue(defaultSet.contains(GnssConstellation.GALILEO))
        assertTrue(!defaultSet.contains(GnssConstellation.GLONASS))
        assertTrue(!defaultSet.contains(GnssConstellation.BEIDOU))

        val rawGnss = SimulationDataProvider.getSampleGnss()
        val filteredDefault = rawGnss.applyConstellationFilter(defaultSet)
        assertTrue(filteredDefault.satellites.none { it.constellation == GnssConstellation.GLONASS })
        assertTrue(filteredDefault.satellites.none { it.constellation == GnssConstellation.BEIDOU })

        val allEnabled = rawGnss.applyConstellationFilter(GnssConstellation.ALL_ENABLED_CONSTELLATIONS)
        assertTrue(allEnabled.satellites.any { it.constellation == GnssConstellation.GLONASS })
        assertTrue(allEnabled.satellites.any { it.constellation == GnssConstellation.BEIDOU })
    }

    @Test
    fun `all Mexican cellular carriers MNOs and MVNOs resolve to dedicated logos and carrier config applies VoWiFi`() {
        // Mexican MNOs & Wholesale Networks (MCC 334)
        assertEquals(com.example.ui.components.CarrierBrand.TELCEL, com.example.ui.components.detectCarrierBrand("Telcel", "334-020"))
        assertEquals(com.example.ui.components.CarrierBrand.ATT, com.example.ui.components.detectCarrierBrand("AT&T Mexico", "334-050"))
        assertEquals(com.example.ui.components.CarrierBrand.ATT, com.example.ui.components.detectCarrierBrand("Iusacell", "334-090"))
        assertEquals(com.example.ui.components.CarrierBrand.MOVISTAR, com.example.ui.components.detectCarrierBrand("Movistar MX", "334-030"))
        assertEquals(com.example.ui.components.CarrierBrand.ALTAN_REDES, com.example.ui.components.detectCarrierBrand("ALTÁN Redes", "334-140"))
        assertEquals(com.example.ui.components.CarrierBrand.ALTAN_REDES, com.example.ui.components.detectCarrierBrand("Red Compartida", "334140"))

        // Mexican MVNOs (even when sharing Altán 334-140, AT&T 334-050, or Movistar 334-030 PLMNs)
        assertEquals(com.example.ui.components.CarrierBrand.BAIT, com.example.ui.components.detectCarrierBrand("Bait", "334-140"))
        assertEquals(com.example.ui.components.CarrierBrand.IZZI_MOVIL, com.example.ui.components.detectCarrierBrand("izzi móvil", "334-140"))
        assertEquals(com.example.ui.components.CarrierBrand.IZZI_MOVIL, com.example.ui.components.detectCarrierBrand("Unknown", "334180"))
        assertEquals(com.example.ui.components.CarrierBrand.CFE_INTERNET, com.example.ui.components.detectCarrierBrand("CFE Internet TEIT", "334-140"))
        assertEquals(com.example.ui.components.CarrierBrand.UNEFON, com.example.ui.components.detectCarrierBrand("Unefon", "334-050"))
        assertEquals(com.example.ui.components.CarrierBrand.UNEFON, com.example.ui.components.detectCarrierBrand("Operator", "334040"))
        assertEquals(com.example.ui.components.CarrierBrand.VIRGIN_MOBILE, com.example.ui.components.detectCarrierBrand("Virgin Mobile", "334-030"))
        assertEquals(com.example.ui.components.CarrierBrand.PILLOFON, com.example.ui.components.detectCarrierBrand("Pillofon", "334-140"))
        assertEquals(com.example.ui.components.CarrierBrand.WEEX, com.example.ui.components.detectCarrierBrand("Weex", "334-030"))
        assertEquals(com.example.ui.components.CarrierBrand.MEGA_MOVIL, com.example.ui.components.detectCarrierBrand("Mega móvil", "334-140"))

        // Verify CellularCarrierConfig provisioning (VoWiFi and CA policy) + raw GNSS hardware counts
        val rawCell = SimulationDataProvider.getSampleCellular().copy(
            carrierName = "Telcel",
            plmn = "334-020"
        )
        val telcelConfig = com.example.data.model.CellularCarrierConfig(
            voWifiProvisioned = true,
            voWifiMode = com.example.data.model.VoWifiMode.CELLULAR_PREFERRED,
            carrierAggregationEnabled = false
        )
        val configuredCell = rawCell.applyCarrierConfig(telcelConfig)
        assertEquals("Telcel", configuredCell.carrierName)
        assertEquals("334-020", configuredCell.plmn)
        assertEquals("internet.itelcel.com", configuredCell.apnName)
        assertEquals(1, configuredCell.activeFrequencies.size)
        assertTrue(!configuredCell.isCarrierAggregationActive)
        assertTrue(configuredCell.imsStatusLabel.contains("VoWiFi (WFC-Cell)"))

        val rawGnss = SimulationDataProvider.getSampleGnss()
        val filteredGnss = rawGnss.applyConstellationFilter(GnssConstellation.DEFAULT_ENABLED_CONSTELLATIONS)
        assertEquals(rawGnss.satellites.size, filteredGnss.rawHardwareSatelliteCount)
        assertTrue((filteredGnss.rawConstellationCounts[GnssConstellation.GLONASS] ?: 0) > 0)

        // Verify GnssStatus.Callback debug state exposes unfiltered raw rows, measurements, and callback logs alongside filtered view
        val debug = filteredGnss.callbackDebugState
        assertTrue(debug.isCallbackRegistered)
        assertTrue(debug.statusCallbackCount > 0)
        assertTrue(debug.rawStatusRows.size > filteredGnss.satellites.size)
        assertTrue(debug.rawStatusRows.any { it.constellation == GnssConstellation.GLONASS })
        assertTrue(debug.rawStatusRows.any { it.constellation == GnssConstellation.BEIDOU })
        assertTrue(debug.rawMeasurements.isNotEmpty())
        assertTrue(debug.clockState.hasClockData)
        assertTrue(debug.callbackLogs.isNotEmpty())
    }

    @Test
    fun `copeland primitives enforce Option CopeResult and bounded FixedRingBuffer laws`() {
        val someOpt = com.example.data.kernel.Option.fromNullable("Wi-Fi 7")
        val noneOpt = com.example.data.kernel.Option.fromNullable<String>(null)
        assertTrue(someOpt.isSome)
        assertTrue(noneOpt.isNone)
        assertEquals("Wi-Fi 7!", someOpt.map { "$it!" }.getOrNull())
        assertEquals("Fallback", noneOpt.getOrElse { "Fallback" })

        val okRes = com.example.data.kernel.copeCatching("Wi-Fi", "TEST_OK") { 42 }
        assertTrue(okRes.isOk)
        assertEquals(42, okRes.getOrNull())

        val errRes = com.example.data.kernel.copeCatching("Wi-Fi", "TEST_ERR") {
            throw SecurityException("Location permission required")
        }
        assertTrue(errRes.isErr)
        assertEquals("TEST_ERR_PERMISSION", errRes.errorOrNull()?.code)

        val ring = com.example.data.kernel.FixedRingBuffer<Int>(3)
        ring.push(1)
        ring.push(2)
        ring.push(3)
        ring.push(4)
        assertEquals(listOf(4, 3, 2), ring.snapshot())
    }

    @Test
    fun `dominatus AiWorld executes iterator HFSM Push Pop Wait UtilityRule and versioned Blackboard`() {
        val keyCounter = com.example.data.kernel.BbKey<Int>("Test.Counter", "Int", "Test")
        val rootState = com.example.data.kernel.StateId("Root")
        val subState = com.example.data.kernel.StateId("SubTask")
        val urgentState = com.example.data.kernel.StateId("UrgentOverride")

        var triggerUrgent = false
        val bb = com.example.data.kernel.Blackboard()
        bb.register(keyCounter, com.example.data.kernel.Option.Some(0), "TestAgent")

        val agent = com.example.data.kernel.AiAgent(
            id = "TestAgent",
            domain = "Test",
            initialState = rootState,
            stateHandlers = mapOf(
                rootState to { world, _ ->
                    sequence {
                        world.blackboard.set(keyCounter, 1, "TestAgent")
                        yield(com.example.data.kernel.AiStep.Push(subState, "Start sub-routine"))
                        world.blackboard.set(keyCounter, 3, "TestAgent")
                        yield(com.example.data.kernel.AiStep.Yield)
                    }
                },
                subState to { world, _ ->
                    sequence {
                        world.blackboard.set(keyCounter, 2, "TestAgent")
                        yield(com.example.data.kernel.AiStep.Yield)
                        yield(com.example.data.kernel.AiStep.Pop("Done sub-routine"))
                    }
                },
                urgentState to { _, _ ->
                    sequence {
                        while (triggerUrgent) {
                            yield(com.example.data.kernel.AiStep.Yield)
                        }
                        yield(com.example.data.kernel.AiStep.Pop("Urgent cleared"))
                    }
                }
            ),
            utilityRules = listOf(
                com.example.data.kernel.UtilityRule(
                    id = "Test.Urgent",
                    targetState = urgentState,
                    reason = "Urgent flag high",
                    pushAsSubState = true
                ) { _, _ -> if (triggerUrgent) 0.99f else 0f }
            )
        )

        val world = com.example.data.kernel.AiWorld(blackboard = bb)
        world.registerAgent(agent)

        // Tick 1: Boots Root -> sets 1 -> Push(SubTask) -> sets 2 -> Yield
        world.tick(250L)
        assertEquals(subState, agent.activeState)
        assertEquals(listOf(rootState, subState), agent.stateStackIds())
        assertEquals(2, bb.get(keyCounter).getOrNull())
        assertEquals(2L, bb.revisionOf(keyCounter))

        // Tick 2: SubTask Pops -> Root resumes -> sets 3 -> Yield
        world.tick(250L)
        assertEquals(rootState, agent.activeState)
        assertEquals(3, bb.get(keyCounter).getOrNull())

        // Tick 3: UtilityRule preempts with UrgentOverride sub-state
        triggerUrgent = true
        world.tick(250L)
        assertEquals(urgentState, agent.activeState)
        assertEquals(listOf(rootState, urgentState), agent.stateStackIds())

        // Tick 4: Clearing flag lets UrgentOverride pop back to Root
        triggerUrgent = false
        world.tick(250L)
        assertEquals(rootState, agent.activeState)
    }

    @Test
    fun `signalRepository runs all four RF agents on Dominatus kernel and switches Demo Mode via utility preemption`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = com.example.data.repository.SignalRepository(context)

        // Synchronous deterministic boot tick
        repo.kernelWorld.tick(250L)
        val diagBoot = repo.kernelDiagnostics.value
        assertEquals(4, diagBoot.agents.size)
        assertTrue(diagBoot.tickCount >= 1L)

        // Enable Demo Mode -> UtilityRules push DemoSimulation on all 4 RF agents
        repo.setDemoMode(true)
        repo.kernelWorld.tick(250L)

        val diagDemo = repo.kernelDiagnostics.value
        assertTrue(diagDemo.demoModeActive)
        assertTrue(diagDemo.agents.all { it.activeState == "DemoSimulation" })
        assertTrue(repo.wifiConnection.value.isConnected)
        assertTrue(repo.wifiScanResults.value.isNotEmpty())
        assertTrue(repo.cellularState.value.isAvailable)
        assertTrue(repo.gnssState.value.satellitesInView > 0)
        assertTrue(repo.bluetoothState.value.totalCount > 0)
    }
}



