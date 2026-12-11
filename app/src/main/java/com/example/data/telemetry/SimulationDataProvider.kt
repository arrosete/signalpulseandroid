package com.example.data.telemetry

import com.example.data.model.BluetoothDeviceItem
import com.example.data.model.BluetoothState
import com.example.data.model.CellTowerData
import com.example.data.model.CellularCarrierFrequency
import com.example.data.model.CellularConnectionState
import com.example.data.model.GnssBandSignal
import com.example.data.model.GnssConnectionState
import com.example.data.model.GnssConstellation
import com.example.data.model.GnssSatelliteItem
import com.example.data.model.WifiAccessPoint
import com.example.data.model.WifiBandDistribution
import com.example.data.model.WifiConnectionState
import com.example.data.model.WifiUtils

object SimulationDataProvider {

    fun getSampleWifiConnection(): WifiConnectionState {
        val bssid = "3C:52:A1:B8:2D:E4"
        return WifiConnectionState(
            isConnected = true,
            ssid = "Quantum_Lab_5G",
            bssid = bssid,
            manufacturer = WifiUtils.resolveManufacturerFromBssid(bssid),
            rssi = -52,
            snrDb = 43,
            linkSpeedMbps = 866,
            rxLinkSpeedMbps = 866,
            txLinkSpeedMbps = 780,
            frequencyMhz = 5240,
            centerFreqMhz = 5210,
            channel = 48,
            band = "5 GHz",
            channelWidth = "80 MHz",
            channelWidthMhz = 80,
            ipAddress = "192.168.1.145",
            gateway = "192.168.1.1",
            dns = "1.1.1.1",
            wifiStandard = "Wi-Fi 6 (802.11ax)",
            securityProtocol = "WPA3-Personal (SAE)",
            encryption = "GCMP-256",
            supportsRtt = true,
            rttProtocol = "802.11mc Fine Timing (FTM)",
            advertisedCapabilities = listOf(
                "802.11mc RTT (FTM)",
                "802.11r (Fast Roaming)",
                "802.11k (RRM)",
                "802.11v (BSS Trans)",
                "PMF Required (802.11w)",
                "TWT (Power Save)",
                "ESS"
            ),
            signalLevel = 4,
            signalQualityPercent = 94,
            isHidden = false
        )
    }

    private data class SimApSpec(
        val ssid: String,
        val bssid: String,
        val freqMhz: Int,
        val centerFreqMhz: Int,
        val rssi: Int,
        val widthMhz: Int,
        val wifiStandard: String,
        val capabilities: String,
        val is11mcRtt: Boolean,
        val is11azRtt: Boolean = false,
        val isPasspoint: Boolean = false
    )

    fun getSampleWifiScanResults(): List<WifiAccessPoint> {
        val specs = listOf(
            SimApSpec(
                ssid = "Quantum_Lab_5G",
                bssid = "3C:52:A1:B8:2D:E4",
                freqMhz = 5240,
                centerFreqMhz = 5210,
                rssi = -52,
                widthMhz = 80,
                wifiStandard = "Wi-Fi 6 (802.11ax)",
                capabilities = "[WPA3-SAE-GCMP-256][RSN-SAE-CCMP][FT-SAE][RRM][BTM][MFPR][802.11MC][TWT][ESS]",
                is11mcRtt = true
            ),
            SimApSpec(
                ssid = "AeroLink_Office",
                bssid = "74:83:C2:59:E1:90",
                freqMhz = 2437,
                centerFreqMhz = 2437,
                rssi = -58,
                widthMhz = 20,
                wifiStandard = "Wi-Fi 6 (802.11ax)",
                capabilities = "[WPA2-PSK-CCMP][RRM][BTM][WPS][TWT][ESS]",
                is11mcRtt = true
            ),
            SimApSpec(
                ssid = "UltraWide_6GHz_AP",
                bssid = "00:E0:4C:68:01:22",
                freqMhz = 6015, // 6 GHz Ch 13
                centerFreqMhz = 6105,
                rssi = -59,
                widthMhz = 320,
                wifiStandard = "Wi-Fi 7 (802.11be)",
                capabilities = "[WPA3-SAE-GCMP-256][EHT][MLO][320MHZ][802.11AZ][802.11MC][RRM][BTM][MFPR][TWT][ESS]",
                is11mcRtt = true,
                is11azRtt = true
            ),
            SimApSpec(
                ssid = "Quantum_6G_Mesh_EHT",
                bssid = "F4:F5:D8:44:12:89",
                freqMhz = 6135, // 6 GHz Ch 37 (PSC)
                centerFreqMhz = 6105,
                rssi = -63,
                widthMhz = 320,
                wifiStandard = "Wi-Fi 7 (802.11be)",
                capabilities = "[WPA3-SAE-GCMP-256][EHT][MLO][320MHZ][FT-SAE][802.11AZ][802.11MC][MFPR][TWT][ESS]",
                is11mcRtt = true,
                is11azRtt = true
            ),
            SimApSpec(
                ssid = "SkyNet_Guest_OWE",
                bssid = "10:DA:43:08:9F:3B",
                freqMhz = 5180,
                centerFreqMhz = 5210,
                rssi = -64,
                widthMhz = 80,
                wifiStandard = "Wi-Fi 6 (802.11ax)",
                capabilities = "[OWE-CCMP][MFPR][RRM][ESS]",
                is11mcRtt = false
            ),
            SimApSpec(
                ssid = "Home_Mesh_LivingRoom",
                bssid = "BC:0F:2B:78:33:10",
                freqMhz = 2412,
                centerFreqMhz = 2412,
                rssi = -67,
                widthMhz = 20,
                wifiStandard = "Wi-Fi 6 (802.11ax)",
                capabilities = "[WPA2-PSK-CCMP][WPA3-SAE-CCMP][FT-PSK][RRM][BTM][ESS]",
                is11mcRtt = false
            ),
            SimApSpec(
                ssid = "Vertex_Corp_EAP",
                bssid = "A4:2B:B0:11:7C:F2",
                freqMhz = 5200,
                centerFreqMhz = 5250,
                rssi = -69,
                widthMhz = 160,
                wifiStandard = "Wi-Fi 6 (802.11ax)",
                capabilities = "[WPA3-EAP-SHA256-GCMP-256][FT-EAP][RRM][BTM][MFPR][PASSPOINT][802.11MC][ESS]",
                is11mcRtt = true,
                isPasspoint = true
            ),
            SimApSpec(
                ssid = "Aruba_Enterprise_6G",
                bssid = "24:DE:C6:91:3A:04",
                freqMhz = 6295, // 6 GHz Ch 69 (PSC)
                centerFreqMhz = 6265,
                rssi = -71,
                widthMhz = 320,
                wifiStandard = "Wi-Fi 7 (802.11be)",
                capabilities = "[WPA3-EAP-GCMP-256][EHT][320MHZ][802.11MC][RRM][BTM][PASSPOINT][MFPR][ESS]",
                is11mcRtt = true,
                isPasspoint = true
            ),
            SimApSpec(
                ssid = "Studio_IoT_Device",
                bssid = "E8:48:B8:22:91:AA",
                freqMhz = 2462,
                centerFreqMhz = 2462,
                rssi = -72,
                widthMhz = 20,
                wifiStandard = "Wi-Fi 4 (802.11n)",
                capabilities = "[WPA-PSK-TKIP][WPA2-PSK-CCMP][ESS]",
                is11mcRtt = false
            ),
            SimApSpec(
                ssid = "Coffee_Free_WiFi",
                bssid = "50:D4:F7:99:A3:21",
                freqMhz = 2437,
                centerFreqMhz = 2437,
                rssi = -78,
                widthMhz = 20,
                wifiStandard = "Wi-Fi 5 (802.11ac)",
                capabilities = "[ESS]",
                is11mcRtt = false
            ),
            SimApSpec(
                ssid = "Neighbor_Fiber_5G",
                bssid = "F4:CA:E5:65:42:C8", // Sagemcom Broadband
                freqMhz = 5745,
                centerFreqMhz = 5775,
                rssi = -81,
                widthMhz = 80,
                wifiStandard = "Wi-Fi 6 (802.11ax)",
                capabilities = "[WPA2-PSK-CCMP][WPS][ESS]",
                is11mcRtt = false
            ),
            SimApSpec(
                ssid = "ISP_ONT_Gateway_6G",
                bssid = "0C:7C:28:4B:19:E0", // Nokia Solutions
                freqMhz = 6455, // 6 GHz Ch 101 (PSC)
                centerFreqMhz = 6425,
                rssi = -75,
                widthMhz = 320,
                wifiStandard = "Wi-Fi 7 (802.11be)",
                capabilities = "[WPA3-SAE-GCMP-256][EHT][MLO][320MHZ][802.11MC][RRM][BTM][MFPR][ESS]",
                is11mcRtt = true
            ),
            SimApSpec(
                ssid = "Carrier_FiberBox_2G",
                bssid = "E8:F1:B0:7B:80:55", // Sercomm Corp.
                freqMhz = 2412,
                centerFreqMhz = 2422,
                rssi = -85,
                widthMhz = 40,
                wifiStandard = "Wi-Fi 6 (802.11ax)",
                capabilities = "[WPA2-PSK-CCMP][WPA3-SAE-CCMP][WPS][ESS]",
                is11mcRtt = false
            )
        )

        return specs.map { spec ->
            val ch = WifiUtils.frequencyToChannel(spec.freqMhz)
            val band = WifiUtils.frequencyToBand(spec.freqMhz)
            val snr = WifiUtils.calculateSnr(spec.rssi)
            val dist = WifiUtils.estimateDistance(spec.rssi, spec.freqMhz)
            val secStd = WifiUtils.parseSecurityProtocol(spec.capabilities)
            val encStd = WifiUtils.parseEncryptionStandard(spec.capabilities)
            val manufacturer = WifiUtils.resolveManufacturerFromBssid(spec.bssid)
            val (supportsRtt, rttProto) = WifiUtils.formatRttProtocol(
                capabilities = spec.capabilities,
                is80211mcResponder = spec.is11mcRtt,
                is80211azResponder = spec.is11azRtt
            )
            val advertisedCaps = WifiUtils.parseAdvertisedCapabilities(
                capabilities = spec.capabilities,
                is80211mcResponder = spec.is11mcRtt,
                is80211azResponder = spec.is11azRtt,
                isPasspoint = spec.isPasspoint
            )

            WifiAccessPoint(
                bssid = spec.bssid,
                ssid = spec.ssid,
                manufacturer = manufacturer,
                rssi = spec.rssi,
                frequencyMhz = spec.freqMhz,
                centerFreqMhz = spec.centerFreqMhz,
                channel = ch,
                band = band,
                channelWidth = "${spec.widthMhz} MHz",
                channelWidthMhz = spec.widthMhz,
                capabilities = spec.capabilities,
                securityStandard = secStd,
                encryptionStandard = encStd,
                wifiStandard = spec.wifiStandard,
                supportsRtt = supportsRtt,
                rttProtocol = rttProto,
                isPasspoint = spec.isPasspoint,
                advertisedCapabilities = advertisedCaps,
                wpsSupported = spec.capabilities.contains("WPS"),
                snrDb = snr,
                estimatedDistanceMeters = dist
            )
        }.sortedByDescending { it.rssi }
    }

    fun getSampleBandDistribution(aps: List<WifiAccessPoint>): WifiBandDistribution {
        val band24 = aps.count { it.band == "2.4 GHz" }
        val band5 = aps.count { it.band == "5 GHz" }
        val band6 = aps.count { it.band == "6 GHz" }
        val chCounts = aps.groupBy { it.channel }.mapValues { it.value.size }
        return WifiBandDistribution(
            band24GhzCount = band24,
            band5GhzCount = band5,
            band6GhzCount = band6,
            channelCounts = chCounts,
            mostCrowdedChannel = 6,
            recommendedChannel24Ghz = 11,
            recommendedChannel5Ghz = 44,
            recommendedChannel6Ghz = 5
        )
    }

    fun getSampleCellular(): CellularConnectionState {
        val caCarriers = listOf(
            CellularCarrierFrequency(
                componentRole = "PCC (Primary)",
                generation = "5G",
                rat = "NR",
                bandNumber = "n77",
                bandName = "3.7 GHz C-Band",
                frequencyMhz = 3750.0,
                channelNumber = 650000,
                channelType = "NR-ARFCN",
                bandwidthMhz = 100,
                pci = 384,
                signalDbm = -84
            ),
            CellularCarrierFrequency(
                componentRole = "SCC 1 (Secondary)",
                generation = "4G",
                rat = "LTE",
                bandNumber = "B66",
                bandName = "2100 MHz AWS-3",
                frequencyMhz = 2145.0,
                channelNumber = 66786,
                channelType = "EARFCN",
                bandwidthMhz = 20,
                pci = 142,
                signalDbm = -90
            ),
            CellularCarrierFrequency(
                componentRole = "SCC 2 (Secondary)",
                generation = "4G",
                rat = "LTE",
                bandNumber = "B2",
                bandName = "1900 MHz PCS",
                frequencyMhz = 1960.0,
                channelNumber = 900,
                channelType = "EARFCN",
                bandwidthMhz = 20,
                pci = 410,
                signalDbm = -92
            ),
            CellularCarrierFrequency(
                componentRole = "SCC 3 (Secondary)",
                generation = "4G",
                rat = "LTE",
                bandNumber = "B13",
                bandName = "700 MHz Upper C",
                frequencyMhz = 751.0,
                channelNumber = 5230,
                channelType = "EARFCN",
                bandwidthMhz = 10,
                pci = 88,
                signalDbm = -81
            )
        )

        return CellularConnectionState(
            isAvailable = true,
            carrierName = "Verizon Wireless",
            simOperator = "311480",
            generation = "5G",
            radioAccessTechnology = "NR",
            networkType = "5G • NR",
            isCarrierAggregationActive = true,
            carrierAggregationSummary = "Active (4CC: n77 + B66 + B2 + B13 • 150 MHz Total)",
            totalAggregatedBandwidthMhz = 150,
            activeFrequencies = caCarriers,
            dataState = "Connected",
            isRoaming = false,
            signalDbm = -84,
            signalLevel = 4,
            asuLevel = 56,
            rsrp = -84,
            rsrq = -11,
            rssnr = 24,
            cqi = 14,
            pci = 384,
            tac = 18290,
            cellId = 29481923L,
            earfcn = 650000,
            plmn = "311480"
        )
    }

    fun getSampleCellTowers(): List<CellTowerData> {
        return listOf(
            CellTowerData(
                type = "5G NR",
                generation = "5G",
                rat = "NR",
                isRegistered = true,
                componentRole = "PCC (Primary)",
                signalDbm = -84,
                signalLevel = 4,
                pci = 384,
                tac = 18290,
                cellId = 29481923L,
                earfcn = 650000,
                frequencyMhz = 3750.0,
                bandLabel = "n77 (3.7 GHz C-Band)",
                bandwidthMhz = 100,
                rsrp = -84,
                rsrq = -11,
                rssnr = 24
            ),
            CellTowerData(
                type = "4G LTE",
                generation = "4G",
                rat = "LTE",
                isRegistered = true,
                componentRole = "SCC 1 (CA Secondary)",
                signalDbm = -90,
                signalLevel = 3,
                pci = 142,
                tac = 18290,
                cellId = 10294851L,
                earfcn = 66786,
                frequencyMhz = 2145.0,
                bandLabel = "B66 (2100 MHz AWS-3)",
                bandwidthMhz = 20,
                rsrp = -90,
                rsrq = -12,
                rssnr = 18
            ),
            CellTowerData(
                type = "4G LTE",
                generation = "4G",
                rat = "LTE",
                isRegistered = true,
                componentRole = "SCC 2 (CA Secondary)",
                signalDbm = -92,
                signalLevel = 3,
                pci = 410,
                tac = 18290,
                cellId = 10294852L,
                earfcn = 900,
                frequencyMhz = 1960.0,
                bandLabel = "B2 (1900 MHz PCS)",
                bandwidthMhz = 20,
                rsrp = -92,
                rsrq = -13,
                rssnr = 16
            ),
            CellTowerData(
                type = "4G LTE",
                generation = "4G",
                rat = "LTE",
                isRegistered = true,
                componentRole = "SCC 3 (CA Secondary)",
                signalDbm = -81,
                signalLevel = 4,
                pci = 88,
                tac = 18290,
                cellId = 10294853L,
                earfcn = 5230,
                frequencyMhz = 751.0,
                bandLabel = "B13 (700 MHz Upper C)",
                bandwidthMhz = 10,
                rsrp = -81,
                rsrq = -10,
                rssnr = 22
            ),
            CellTowerData(
                type = "3G HSPA+",
                generation = "3G",
                rat = "HSPA+",
                isRegistered = false,
                componentRole = "Neighbor",
                signalDbm = -99,
                signalLevel = 2,
                pci = 212,
                tac = 18290,
                cellId = 448192L,
                earfcn = 9800,
                frequencyMhz = 1960.0,
                bandLabel = "UMTS B2 (1900 MHz PCS)",
                bandwidthMhz = 5,
                rsrp = null,
                rsrq = null,
                rssnr = null
            ),
            CellTowerData(
                type = "2G GSM",
                generation = "2G",
                rat = "GSM",
                isRegistered = false,
                componentRole = "Neighbor",
                signalDbm = -105,
                signalLevel = 1,
                pci = null,
                tac = 18290,
                cellId = 51029L,
                earfcn = 190,
                frequencyMhz = 881.6,
                bandLabel = "GSM 850 (850 MHz)",
                bandwidthMhz = 1,
                rsrp = null,
                rsrq = null,
                rssnr = null
            )
        )
    }

    fun getSampleGnss(): GnssConnectionState {
        val sats = listOf(
            GnssSatelliteItem(
                svid = 14,
                constellation = GnssConstellation.GPS,
                cn0DbHz = 44.5f,
                elevationDegrees = 68f,
                azimuthDegrees = 134f,
                usedInFix = true,
                hasEphemeris = true,
                hasAlmanac = true,
                carrierFrequencyHz = 1575420000L,
                carrierBand = "L1 + L5",
                activeBands = listOf(
                    GnssBandSignal("L1", "L1 / E1", 1575.42, 44.5f),
                    GnssBandSignal("L5", "L5 / E5a", 1176.45, 42.8f)
                )
            ),
            GnssSatelliteItem(
                svid = 22,
                constellation = GnssConstellation.GPS,
                cn0DbHz = 41.2f,
                elevationDegrees = 52f,
                azimuthDegrees = 215f,
                usedInFix = true,
                hasEphemeris = true,
                hasAlmanac = true,
                carrierFrequencyHz = 1176450000L,
                carrierBand = "L1 + L2 + L5",
                activeBands = listOf(
                    GnssBandSignal("L1", "L1 / E1", 1575.42, 40.6f),
                    GnssBandSignal("L2", "L2 / G2", 1227.60, 38.4f),
                    GnssBandSignal("L5", "L5 / E5a", 1176.45, 41.2f)
                )
            ),
            GnssSatelliteItem(
                svid = 3,
                constellation = GnssConstellation.GPS,
                cn0DbHz = 37.8f,
                elevationDegrees = 34f,
                azimuthDegrees = 48f,
                usedInFix = true,
                hasEphemeris = true,
                hasAlmanac = true,
                carrierFrequencyHz = 1575420000L,
                carrierBand = "L1 + L5",
                activeBands = listOf(
                    GnssBandSignal("L1", "L1 / E1", 1575.42, 37.8f),
                    GnssBandSignal("L5", "L5 / E5a", 1176.45, 36.1f)
                )
            ),
            GnssSatelliteItem(
                svid = 11,
                constellation = GnssConstellation.GPS,
                cn0DbHz = 29.4f,
                elevationDegrees = 18f,
                azimuthDegrees = 310f,
                usedInFix = false,
                hasEphemeris = true,
                hasAlmanac = true,
                carrierFrequencyHz = 1575420000L,
                carrierBand = "L1",
                activeBands = listOf(
                    GnssBandSignal("L1", "L1 / E1", 1575.42, 29.4f)
                )
            ),
            GnssSatelliteItem(
                svid = 7,
                constellation = GnssConstellation.GLONASS,
                cn0DbHz = 42.0f,
                elevationDegrees = 61f,
                azimuthDegrees = 85f,
                usedInFix = true,
                hasEphemeris = true,
                hasAlmanac = true,
                carrierFrequencyHz = 1602000000L,
                carrierBand = "G1 (L1) + G2 (L2)",
                activeBands = listOf(
                    GnssBandSignal("G1 (L1)", "G1 / L1", 1602.00, 42.0f),
                    GnssBandSignal("G2 (L2)", "L2 / G2", 1246.00, 39.5f)
                )
            ),
            GnssSatelliteItem(
                svid = 18,
                constellation = GnssConstellation.GLONASS,
                cn0DbHz = 35.6f,
                elevationDegrees = 43f,
                azimuthDegrees = 172f,
                usedInFix = true,
                hasEphemeris = true,
                hasAlmanac = true,
                carrierFrequencyHz = 1602000000L,
                carrierBand = "G1 (L1)",
                activeBands = listOf(
                    GnssBandSignal("G1 (L1)", "G1 / L1", 1602.00, 35.6f)
                )
            ),
            GnssSatelliteItem(
                svid = 24,
                constellation = GnssConstellation.GLONASS,
                cn0DbHz = 28.1f,
                elevationDegrees = 22f,
                azimuthDegrees = 290f,
                usedInFix = false,
                hasEphemeris = true,
                hasAlmanac = true,
                carrierFrequencyHz = 1602000000L,
                carrierBand = "G1 (L1)",
                activeBands = listOf(
                    GnssBandSignal("G1 (L1)", "G1 / L1", 1602.00, 28.1f)
                )
            ),
            GnssSatelliteItem(
                svid = 2,
                constellation = GnssConstellation.GALILEO,
                cn0DbHz = 43.8f,
                elevationDegrees = 74f,
                azimuthDegrees = 190f,
                usedInFix = true,
                hasEphemeris = true,
                hasAlmanac = true,
                carrierFrequencyHz = 1575420000L,
                carrierBand = "E1 (L1) + E5a (L5) + E5b",
                activeBands = listOf(
                    GnssBandSignal("E1 (L1)", "L1 / E1", 1575.42, 43.8f),
                    GnssBandSignal("E5a (L5)", "L5 / E5a", 1176.45, 42.4f),
                    GnssBandSignal("E5b", "E5b / B2b", 1207.14, 41.0f)
                )
            ),
            GnssSatelliteItem(
                svid = 19,
                constellation = GnssConstellation.GALILEO,
                cn0DbHz = 39.2f,
                elevationDegrees = 49f,
                azimuthDegrees = 320f,
                usedInFix = true,
                hasEphemeris = true,
                hasAlmanac = true,
                carrierFrequencyHz = 1176450000L,
                carrierBand = "E1 (L1) + E5a (L5)",
                activeBands = listOf(
                    GnssBandSignal("E1 (L1)", "L1 / E1", 1575.42, 38.5f),
                    GnssBandSignal("E5a (L5)", "L5 / E5a", 1176.45, 39.2f)
                )
            ),
            GnssSatelliteItem(
                svid = 31,
                constellation = GnssConstellation.GALILEO,
                cn0DbHz = 32.5f,
                elevationDegrees = 27f,
                azimuthDegrees = 110f,
                usedInFix = false,
                hasEphemeris = true,
                hasAlmanac = true,
                carrierFrequencyHz = 1575420000L,
                carrierBand = "E1 (L1)",
                activeBands = listOf(
                    GnssBandSignal("E1 (L1)", "L1 / E1", 1575.42, 32.5f)
                )
            ),
            GnssSatelliteItem(
                svid = 6,
                constellation = GnssConstellation.BEIDOU,
                cn0DbHz = 40.4f,
                elevationDegrees = 56f,
                azimuthDegrees = 240f,
                usedInFix = true,
                hasEphemeris = true,
                hasAlmanac = true,
                carrierFrequencyHz = 1561098000L,
                carrierBand = "B1I + B1C (L1) + B2a (L5)",
                activeBands = listOf(
                    GnssBandSignal("B1I", "B1I", 1561.10, 40.4f),
                    GnssBandSignal("B1C (L1)", "L1 / E1", 1575.42, 39.8f),
                    GnssBandSignal("B2a (L5)", "L5 / E5a", 1176.45, 38.9f)
                )
            ),
            GnssSatelliteItem(
                svid = 12,
                constellation = GnssConstellation.BEIDOU,
                cn0DbHz = 36.1f,
                elevationDegrees = 38f,
                azimuthDegrees = 70f,
                usedInFix = true,
                hasEphemeris = true,
                hasAlmanac = true,
                carrierFrequencyHz = 1561098000L,
                carrierBand = "B1I + B2a (L5)",
                activeBands = listOf(
                    GnssBandSignal("B1I", "B1I", 1561.10, 36.1f),
                    GnssBandSignal("B2a (L5)", "L5 / E5a", 1176.45, 35.0f)
                )
            ),
            GnssSatelliteItem(
                svid = 25,
                constellation = GnssConstellation.BEIDOU,
                cn0DbHz = 26.8f,
                elevationDegrees = 15f,
                azimuthDegrees = 160f,
                usedInFix = false,
                hasEphemeris = true,
                hasAlmanac = false,
                carrierFrequencyHz = 1561098000L,
                carrierBand = "B1I",
                activeBands = listOf(
                    GnssBandSignal("B1I", "B1I", 1561.10, 26.8f)
                )
            ),
            GnssSatelliteItem(
                svid = 1,
                constellation = GnssConstellation.QZSS,
                cn0DbHz = 38.0f,
                elevationDegrees = 45f,
                azimuthDegrees = 180f,
                usedInFix = true,
                hasEphemeris = true,
                hasAlmanac = true,
                carrierFrequencyHz = 1575420000L,
                carrierBand = "L1 + L5",
                activeBands = listOf(
                    GnssBandSignal("L1", "L1 / E1", 1575.42, 38.0f),
                    GnssBandSignal("L5", "L5 / E5a", 1176.45, 37.2f)
                )
            ),
            GnssSatelliteItem(
                svid = 4,
                constellation = GnssConstellation.IRNSS,
                cn0DbHz = 34.2f,
                elevationDegrees = 41f,
                azimuthDegrees = 142f,
                usedInFix = true,
                hasEphemeris = true,
                hasAlmanac = true,
                carrierFrequencyHz = 1176450000L,
                carrierBand = "L5 + S-Band",
                activeBands = listOf(
                    GnssBandSignal("L5", "L5 / E5a", 1176.45, 34.2f),
                    GnssBandSignal("S-Band", "S-Band", 2492.03, 32.8f)
                )
            ),
            GnssSatelliteItem(
                svid = 131,
                constellation = GnssConstellation.SBAS,
                cn0DbHz = 31.0f,
                elevationDegrees = 25f,
                azimuthDegrees = 195f,
                usedInFix = false,
                hasEphemeris = false,
                hasAlmanac = false,
                carrierFrequencyHz = 1575420000L,
                carrierBand = "L1 + L5",
                activeBands = listOf(
                    GnssBandSignal("L1", "L1 / E1", 1575.42, 31.0f),
                    GnssBandSignal("L5", "L5 / E5a", 1176.45, 29.8f)
                )
            )
        )

        var rawIdx = 0
        val rawStatusRows = sats.flatMap { sat ->
            sat.resolvedBands.map { band ->
                val sigCn0 = band.cn0DbHz ?: sat.cn0DbHz
                com.example.data.model.RawGnssStatusRow(
                    rawIndex = rawIdx++,
                    constellationTypeId = sat.constellation.ordinal + 1,
                    constellation = sat.constellation,
                    svid = sat.svid,
                    cn0DbHz = sigCn0,
                    basebandCn0DbHz = (sigCn0 - 1.4f).coerceAtLeast(15f),
                    carrierFrequencyMhz = band.frequencyMhz,
                    bandLabel = band.bandLabel,
                    elevationDegrees = sat.elevationDegrees,
                    azimuthDegrees = sat.azimuthDegrees,
                    usedInFix = sat.usedInFix,
                    hasEphemeris = sat.hasEphemeris,
                    hasAlmanac = sat.hasAlmanac
                )
            }
        }

        val sampleMeasurements = rawStatusRows.take(12).mapIndexed { idx, row ->
            com.example.data.model.RawGnssMeasurementRow(
                svid = row.svid,
                constellation = row.constellation,
                carrierFrequencyMhz = row.carrierFrequencyMhz,
                bandLabel = row.bandLabel,
                cn0DbHz = row.cn0DbHz,
                basebandCn0DbHz = row.basebandCn0DbHz,
                pseudorangeRateMps = -412.6 + (idx * 68.4),
                pseudorangeRateUncertaintyMps = 0.04,
                accumulatedDeltaRangeMeters = -12845.32 + (idx * 940.15),
                accumulatedDeltaRangeStateLabel = if (row.usedInFix) "VALID|HALF_CYC_OK" else "VALID",
                receivedSvTimeNanos = 418294019284100L + (idx * 12500L),
                receivedSvTimeUncertaintyNanos = 12L,
                agcLevelDb = 2.4 - (idx * 0.1),
                snrInDb = (row.cn0DbHz - 14.0),
                multipathIndicatorLabel = if (row.elevationDegrees < 22f) "DETECTED" else "NONE",
                trackingStateLabel = "CODE_LOCK|BIT_SYNC|TOW_DEC"
            )
        }

        val sampleLogs = listOf(
            com.example.data.model.GnssCallbackLogEntry(
                id = 6L,
                timestampFormatted = "18:14:05.502",
                eventType = "ON_SAT_STATUS",
                summary = "Tick #42 (Δ500ms): rawCh=${rawStatusRows.size}, uniqueSV=${sats.size}, inFix=${rawStatusRows.count { it.usedInFix }}, maxCn0=44.5 dB-Hz [GPS:4, GLO:3, GAL:3, BDS:3, QZS:1, NAV:1, SBA:1]"
            ),
            com.example.data.model.GnssCallbackLogEntry(
                id = 5L,
                timestampFormatted = "18:14:05.002",
                eventType = "ON_MEASUREMENT",
                summary = "GnssMeasurementsEvent #40: ${sampleMeasurements.size} raw carrier channels • clkDiscont=0"
            ),
            com.example.data.model.GnssCallbackLogEntry(
                id = 4L,
                timestampFormatted = "18:14:04.501",
                eventType = "ON_SAT_STATUS",
                summary = "Tick #41 (Δ501ms): rawCh=${rawStatusRows.size}, uniqueSV=${sats.size}, inFix=${rawStatusRows.count { it.usedInFix }}, maxCn0=44.4 dB-Hz [GPS:4, GLO:3, GAL:3, BDS:3, QZS:1, NAV:1, SBA:1]"
            ),
            com.example.data.model.GnssCallbackLogEntry(
                id = 3L,
                timestampFormatted = "18:13:45.240",
                eventType = "ON_FIRST_FIX",
                summary = "GnssStatus.Callback.onFirstFix(1240 ms) — 3D Navigation Fix Locked"
            ),
            com.example.data.model.GnssCallbackLogEntry(
                id = 2L,
                timestampFormatted = "18:13:44.000",
                eventType = "ON_STARTED",
                summary = "GnssStatus.Callback.onStarted() (#1) — RF Baseband Engine Powered On"
            ),
            com.example.data.model.GnssCallbackLogEntry(
                id = 1L,
                timestampFormatted = "18:13:43.980",
                eventType = "CMD",
                summary = "Registered GnssStatus.Callback & GnssMeasurementRequest(fullTracking=true)"
            )
        )

        val rawCounts = sats.groupBy { it.constellation }.mapValues { it.value.size }

        return GnssConnectionState(
            isEnabled = true,
            hasFix = true,
            latitude = 37.774929,
            longitude = -122.419418,
            altitudeMeters = 34.2,
            accuracyMeters = 1.8f,
            speedMps = 0.4f,
            bearingDegrees = 112f,
            satellitesInView = sats.size,
            satellitesUsedInFix = sats.count { it.usedInFix },
            avgCn0DbHz = 36.4f,
            maxCn0DbHz = 44.5f,
            ttffMs = 1240L,
            satellites = sats,
            rawHardwareSatelliteCount = sats.size,
            rawConstellationCounts = rawCounts,
            isFullTrackingActive = true,
            osForceFullGnssMeasurements = true,
            receiverStatusMessage = "Simulated Multi-Band GNSS Baseband Tracking ${sats.size} SVs (${rawStatusRows.size} raw channels)",
            callbackDebugState = com.example.data.model.GnssCallbackDebugState(
                lifecycleStatus = "STREAMING (${rawStatusRows.size} CH)",
                isCallbackRegistered = true,
                isDebugLogPaused = false,
                onStartedCount = 1,
                onStoppedCount = 0,
                onFirstFixCount = 1,
                statusCallbackCount = 42,
                measurementCallbackCount = 40,
                locationFixCount = 38,
                lastCallbackTimestamp = "18:14:05.502",
                lastCallbackEpochMs = System.currentTimeMillis(),
                callbackIntervalDeltaMs = 500L,
                rawSignalChannelCount = rawStatusRows.size,
                rawUniqueSvCount = sats.size,
                rawUsedInFixChannelCount = rawStatusRows.count { it.usedInFix },
                rawAvgCn0DbHz = 37.8f,
                rawMaxCn0DbHz = 44.5f,
                rawMinCn0DbHz = 26.8f,
                rawStatusRows = rawStatusRows,
                clockState = com.example.data.model.GnssHardwareClockState(
                    hasClockData = true,
                    timeNanos = 1415124845502000000L,
                    fullBiasNanos = -1415124845000000000L,
                    biasUncertaintyNanos = 4.25,
                    driftNanosPerSecond = -1.18,
                    hardwareClockDiscontinuityCount = 0,
                    leapSecond = 18
                ),
                rawMeasurements = sampleMeasurements,
                callbackLogs = sampleLogs
            )
        )
    }

    fun getSampleBluetooth(): BluetoothState {
        val bonded = listOf(
            BluetoothDeviceItem(
                address = "9C:64:8B:1A:F3:02",
                name = "Sony WH-1000XM5",
                rssi = -52,
                batteryLevel = 85,
                isBonded = true,
                deviceType = "Classic (BR/EDR)",
                majorClass = "Audio / Headset"
            ),
            BluetoothDeviceItem(
                address = "D4:F5:47:82:19:6C",
                name = "Garmin Fenix 7X Pro",
                rssi = -58,
                batteryLevel = 74,
                isBonded = true,
                deviceType = "Dual Mode",
                majorClass = "Wearable / Watch"
            ),
            BluetoothDeviceItem(
                address = "40:4E:36:A2:81:70",
                name = "Logitech MX Master 3S",
                rssi = -64,
                batteryLevel = 90,
                isBonded = true,
                deviceType = "Bluetooth LE",
                majorClass = "Input / Peripheral"
            )
        )

        val discovered = listOf(
            BluetoothDeviceItem(
                address = "78:28:CA:91:04:1E",
                name = "Apple AirPods Pro #2",
                rssi = -54,
                batteryLevel = 92,
                isBonded = false,
                deviceType = "Bluetooth LE",
                majorClass = "Audio / Headset"
            ),
            BluetoothDeviceItem(
                address = "60:AB:14:38:FE:91",
                name = "Polar H10 Heart Rate",
                rssi = -68,
                batteryLevel = 60,
                isBonded = false,
                deviceType = "Bluetooth LE",
                majorClass = "Health Sensor"
            ),
            BluetoothDeviceItem(
                address = "E0:D5:5E:2B:67:3A",
                name = "Nordic nRF52840 Beacon",
                rssi = -72,
                batteryLevel = 45,
                isBonded = false,
                deviceType = "Bluetooth LE",
                majorClass = "Beacon"
            ),
            BluetoothDeviceItem(
                address = "2C:FD:A1:70:99:B8",
                name = "Smart Air Quality Monitor",
                rssi = -79,
                batteryLevel = null,
                isBonded = false,
                deviceType = "Bluetooth LE",
                majorClass = "Smart Device"
            ),
            BluetoothDeviceItem(
                address = "AC:37:43:55:12:88",
                name = "BLE Peripheral [55:12:88]",
                rssi = -87,
                batteryLevel = null,
                isBonded = false,
                deviceType = "Bluetooth LE",
                majorClass = "Peripheral"
            )
        )

        return BluetoothState(
            isSupported = true,
            isEnabled = true,
            isScanning = true,
            localName = "Pixel 9 Pro Telemetry",
            bondedDevices = bonded,
            discoveredDevices = discovered
        )
    }
}
