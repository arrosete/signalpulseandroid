package com.example.data.model

import kotlin.math.round

data class CellularCarrierFrequency(
    val componentRole: String, // e.g. "PCC (Primary)", "SCC 1 (Secondary)", "SCC 2 (Secondary)"
    val generation: String, // "2G", "3G", "4G", "5G"
    val rat: String, // "NR", "LTE", "HSPA+", "HSPA", "UMTS", "EDGE", "GSM"
    val bandNumber: String, // e.g. "n77", "B66", "B2", "B13", "n41"
    val bandName: String, // e.g. "3.7 GHz C-Band", "2100 MHz AWS-3", "1900 MHz PCS"
    val frequencyMhz: Double, // Center downlink frequency e.g. 3750.0, 2145.0, 1960.0
    val channelNumber: Int, // NR-ARFCN, EARFCN, UARFCN, or ARFCN
    val channelType: String, // "NR-ARFCN", "EARFCN", "UARFCN", "ARFCN"
    val bandwidthMhz: Int, // e.g. 100, 40, 20, 15, 10, 5, 1
    val pci: Int? = null,
    val signalDbm: Int? = null
) {
    val effectiveBandwidthMhz: Double
        get() = if (rat.equals("GSM", ignoreCase = true) || generation == "2G") 0.2 else bandwidthMhz.toDouble()

    val startFreqMhz: Double
        get() = round((frequencyMhz - effectiveBandwidthMhz / 2.0) * 10.0) / 10.0

    val endFreqMhz: Double
        get() = round((frequencyMhz + effectiveBandwidthMhz / 2.0) * 10.0) / 10.0

    val bandAllocationSpanMhz: Pair<Double, Double>
        get() = CellularUtils.get3gppBandAllocationSpan(bandNumber, frequencyMhz, effectiveBandwidthMhz)
}

enum class VoWifiMode(val label: String, val shortCode: String) {
    WIFI_PREFERRED("Wi-Fi Preferred", "WFC-WiFi"),
    CELLULAR_PREFERRED("Cellular Preferred", "WFC-Cell"),
    WIFI_ONLY("Wi-Fi Only", "WFC-Only")
}

enum class PreferredNetworkMode(val label: String, val shortLabel: String) {
    NR_LTE_3G_AUTO("5G NR / LTE / 3G Auto", "5G/4G/3G"),
    NR_LTE_ONLY("5G NR + LTE Only", "5G/4G"),
    LTE_ONLY("4G LTE Only", "LTE Only"),
    HSPA_3G_ONLY("3G HSPA+ Only", "3G Only")
}

data class CellularCarrierConfig(
    val voWifiProvisioned: Boolean = true,
    val voWifiMode: VoWifiMode = VoWifiMode.WIFI_PREFERRED,
    val e911AddressProvisioned: Boolean = true,
    val voLteProvisioned: Boolean = true,
    val voNrProvisioned: Boolean = true,
    val preferredNetworkMode: PreferredNetworkMode = PreferredNetworkMode.NR_LTE_3G_AUTO,
    val nrStandaloneEnabled: Boolean = true,
    val dataRoamingEnabled: Boolean = false,
    val carrierAggregationEnabled: Boolean = true,
    val osVoWifiDetected: Boolean? = null
)

data class CellularConnectionState(
    val isAvailable: Boolean = false,
    val carrierName: String = "No Service",
    val simOperator: String = "N/A",
    val generation: String = "N/A", // "2G", "3G", "4G", "5G"
    val radioAccessTechnology: String = "None", // "GSM", "HSPA", "HSPA+", "LTE", "NR"
    val networkType: String = "No Connection", // Combined e.g. "5G • NR (SA)" or "4G • LTE-A"
    val isCarrierAggregationActive: Boolean = false,
    val carrierAggregationSummary: String = "Inactive (Single Carrier)",
    val totalAggregatedBandwidthMhz: Int = 0,
    val activeFrequencies: List<CellularCarrierFrequency> = emptyList(),
    val dataState: String = "Disconnected",
    val isRoaming: Boolean = false,
    val signalDbm: Int = -120,
    val signalLevel: Int = 0, // 0 to 4
    val asuLevel: Int = 0,
    val rsrp: Int? = null, // Reference Signal Received Power in dBm
    val rsrq: Int? = null, // Reference Signal Received Quality in dB
    val rssnr: Int? = null, // Reference Signal Signal-to-Noise Ratio in dB
    val cqi: Int? = null, // Channel Quality Indicator
    val pci: Int? = null, // Physical Cell ID
    val tac: Int? = null, // Tracking Area Code
    val cellId: Long? = null, // Cell Identity
    val earfcn: Int? = null, // Absolute RF Channel Number
    val plmn: String? = null, // MCC + MNC
    val carrierConfig: CellularCarrierConfig = CellularCarrierConfig(),
    val apnName: String = "internet",
    val imsStatusLabel: String = "IMS Registered (VoWiFi + VoLTE + VoNR)"
) {
    fun applyCarrierConfig(config: CellularCarrierConfig): CellularConnectionState {
        val resolvedApn = when {
            carrierName.contains("telcel", true) -> "internet.itelcel.com"
            carrierName.contains("movistar", true) -> "internet.movistar.mx"
            carrierName.contains("altan", true) || carrierName.contains("altán", true) -> "internet.altanredes.com"
            carrierName.contains("bait", true) -> "internet.wm.com"
            carrierName.contains("izzi", true) -> "internet.izzimovil.mx"
            carrierName.contains("cfe", true) -> "internet.cfeteit.mx"
            carrierName.contains("unefon", true) -> "web.iusacellgsm.mx"
            carrierName.contains("virgin", true) -> "internet.virginmobile.mx"
            carrierName.contains("at&t", true) -> "nxtgenphone"
            carrierName.contains("verizon", true) -> "vzwinternet"
            carrierName.contains("t-mobile", true) -> "fast.t-mobile.com"
            else -> apnName
        }

        // Apply Preferred Network Mode & 5G SA policy
        val (resolvedGen, resolvedRat) = when (config.preferredNetworkMode) {
            PreferredNetworkMode.HSPA_3G_ONLY -> "3G" to "HSPA+"
            PreferredNetworkMode.LTE_ONLY -> "4G" to "LTE"
            PreferredNetworkMode.NR_LTE_ONLY, PreferredNetworkMode.NR_LTE_3G_AUTO -> {
                if (generation == "5G") {
                    "5G" to if (config.nrStandaloneEnabled) "NR (SA)" else "NR (NSA)"
                } else {
                    generation to radioAccessTechnology
                }
            }
        }

        // Filter frequencies based on Preferred Network Mode & Carrier Aggregation policy
        val modeFilteredFreqs = when (config.preferredNetworkMode) {
            PreferredNetworkMode.HSPA_3G_ONLY -> {
                listOf(
                    CellularCarrierFrequency(
                        componentRole = "PCC (Primary)",
                        generation = "3G",
                        rat = "HSPA+",
                        bandNumber = "UMTS B2",
                        bandName = "1900 MHz PCS",
                        frequencyMhz = 1960.0,
                        channelNumber = 9800,
                        channelType = "UARFCN",
                        bandwidthMhz = 5,
                        pci = pci ?: 104,
                        signalDbm = signalDbm
                    )
                )
            }
            PreferredNetworkMode.LTE_ONLY -> {
                val lteFreqs = activeFrequencies.filter { it.generation == "4G" }
                if (lteFreqs.isNotEmpty()) {
                    lteFreqs.mapIndexed { index, item ->
                        if (index == 0) item.copy(componentRole = "PCC (Primary)")
                        else item.copy(componentRole = "SCC $index (Secondary)")
                    }
                } else {
                    listOf(
                        CellularCarrierFrequency(
                            componentRole = "PCC (Primary)",
                            generation = "4G",
                            rat = "LTE",
                            bandNumber = "B66",
                            bandName = "2100 MHz AWS-3",
                            frequencyMhz = 2145.0,
                            channelNumber = 66786,
                            channelType = "EARFCN",
                            bandwidthMhz = 20,
                            pci = pci ?: 384,
                            signalDbm = signalDbm
                        )
                    )
                }
            }
            else -> activeFrequencies
        }

        val finalFreqs = if (config.carrierAggregationEnabled) {
            modeFilteredFreqs
        } else {
            modeFilteredFreqs.take(1).map { it.copy(componentRole = "PCC (Primary)") }
        }

        val isCaActive = config.carrierAggregationEnabled && finalFreqs.size > 1
        val totalBw = finalFreqs.sumOf { it.bandwidthMhz }
        val caSummary = if (isCaActive) {
            val bandsJoined = finalFreqs.joinToString(" + ") { it.bandNumber }
            "Active (${finalFreqs.size}CC: $bandsJoined • $totalBw MHz)"
        } else if (!config.carrierAggregationEnabled) {
            "Disabled by Policy (1CC Single Carrier • ${totalBw.coerceAtLeast(5)} MHz)"
        } else {
            "Inactive (Single Carrier • $totalBw MHz)"
        }

        val resolvedNetworkType = if (isCaActive && resolvedGen == "4G") {
            "4G • LTE-A (${finalFreqs.size}CC CA)"
        } else if (isCaActive && resolvedGen == "5G") {
            "5G • $resolvedRat (${finalFreqs.size}CC CA)"
        } else {
            "$resolvedGen • $resolvedRat"
        }

        val activeImsFeatures = buildList {
            if (config.voWifiProvisioned) add("VoWiFi (${config.voWifiMode.shortCode})")
            if (config.voLteProvisioned) add("VoLTE")
            if (config.voNrProvisioned && resolvedGen == "5G") add("VoNR")
        }
        val imsLabel = if (activeImsFeatures.isNotEmpty()) {
            "IMS Registered • ${activeImsFeatures.joinToString(" + ")}"
        } else {
            "IMS Unregistered (CS Fallback)"
        }

        return copy(
            generation = resolvedGen,
            radioAccessTechnology = resolvedRat,
            networkType = resolvedNetworkType,
            isCarrierAggregationActive = isCaActive,
            carrierAggregationSummary = caSummary,
            totalAggregatedBandwidthMhz = totalBw,
            activeFrequencies = finalFreqs,
            isRoaming = config.dataRoamingEnabled || isRoaming,
            carrierConfig = config,
            apnName = resolvedApn,
            imsStatusLabel = imsLabel
        )
    }
}

fun List<CellTowerData>.applyCarrierConfig(config: CellularCarrierConfig): List<CellTowerData> {
    val modeFiltered = when (config.preferredNetworkMode) {
        PreferredNetworkMode.HSPA_3G_ONLY -> filter { it.generation in listOf("3G", "2G") }
        PreferredNetworkMode.LTE_ONLY -> filter { it.generation != "5G" }.mapIndexed { idx, tower ->
            if (idx == 0 && tower.generation == "4G") {
                tower.copy(isRegistered = true, componentRole = "PCC (Primary)")
            } else tower
        }
        else -> this
    }
    return if (config.carrierAggregationEnabled) {
        modeFiltered
    } else {
        modeFiltered.map { tower ->
            if (tower.componentRole.startsWith("SCC")) {
                tower.copy(isRegistered = false, componentRole = "Neighbor (CA Disabled)")
            } else tower
        }
    }
}

data class CellTowerData(
    val type: String, // "5G NR", "4G LTE", "3G HSPA+", "2G GSM"
    val generation: String = "4G", // "2G", "3G", "4G", "5G"
    val rat: String = "LTE", // "NR", "LTE", "HSPA+", "GSM"
    val isRegistered: Boolean,
    val componentRole: String = "Neighbor", // "PCC (Primary)", "SCC (CA Secondary)", "Neighbor"
    val signalDbm: Int,
    val signalLevel: Int,
    val pci: Int?,
    val tac: Int?,
    val cellId: Long?,
    val earfcn: Int?,
    val frequencyMhz: Double? = null,
    val bandLabel: String? = null,
    val bandwidthMhz: Int? = null,
    val rsrp: Int?,
    val rsrq: Int?,
    val rssnr: Int?
) {
    val effectiveBandwidthMhz: Double
        get() = if (rat.equals("GSM", ignoreCase = true) || generation == "2G") 0.2 else (bandwidthMhz ?: 20).toDouble()

    val startFreqMhz: Double?
        get() = frequencyMhz?.let { round((it - effectiveBandwidthMhz / 2.0) * 10.0) / 10.0 }

    val endFreqMhz: Double?
        get() = frequencyMhz?.let { round((it + effectiveBandwidthMhz / 2.0) * 10.0) / 10.0 }
}

object CellularUtils {

    data class FrequencyBandInfo(
        val bandNumber: String,
        val bandName: String,
        val downlinkFreqMhz: Double,
        val defaultBandwidthMhz: Int,
        val bandStartMhz: Double = downlinkFreqMhz - defaultBandwidthMhz / 2.0,
        val bandEndMhz: Double = downlinkFreqMhz + defaultBandwidthMhz / 2.0
    ) {
        val channelStartMhz: Double
            get() = round((downlinkFreqMhz - defaultBandwidthMhz / 2.0) * 10.0) / 10.0

        val channelEndMhz: Double
            get() = round((downlinkFreqMhz + defaultBandwidthMhz / 2.0) * 10.0) / 10.0
    }

    /**
     * Returns the 3GPP standard Downlink frequency allocation span (startMhz to endMhz) for known bands.
     */
    fun get3gppBandAllocationSpan(
        bandNumber: String,
        fallbackCenterMhz: Double = 2145.0,
        fallbackBwMhz: Double = 20.0
    ): Pair<Double, Double> {
        val clean = bandNumber.trim()
        return when {
            clean.equals("n71", true) || clean.equals("B71", true) -> 617.0 to 652.0
            clean.equals("B12", true) || clean.equals("n12", true) -> 729.0 to 746.0
            clean.equals("B13", true) -> 746.0 to 756.0
            clean.equals("B14", true) -> 758.0 to 768.0
            clean.equals("B17", true) -> 734.0 to 746.0
            clean.contains("28") -> 758.0 to 803.0
            clean.equals("B20", true) || clean.equals("n20", true) -> 791.0 to 821.0
            clean.equals("B5", true) || clean.equals("n5", true) || clean.contains("UMTS B5", true) || clean.contains("GSM 850", true) -> 869.0 to 894.0
            clean.equals("B8", true) || clean.equals("n8", true) || clean.contains("UMTS B8", true) || clean.contains("GSM 900", true) -> 925.0 to 960.0
            clean.equals("B3", true) || clean.equals("n3", true) || clean.contains("DCS 1800", true) -> 1805.0 to 1880.0
            clean.equals("B2", true) || clean.equals("n2", true) || clean.contains("UMTS B2", true) || clean.contains("PCS 1900", true) -> 1930.0 to 1990.0
            clean.contains("25") -> 1930.0 to 1995.0
            clean.equals("B1", true) || clean.equals("n1", true) || clean.contains("UMTS B1", true) -> 2110.0 to 2170.0
            clean.equals("B4", true) -> 2110.0 to 2155.0
            clean.contains("66") -> 2110.0 to 2200.0
            clean.equals("B30", true) -> 2350.0 to 2360.0
            clean.contains("41") -> 2496.0 to 2690.0
            clean.equals("B7", true) || clean.equals("n7", true) -> 2620.0 to 2690.0
            clean.equals("n78", true) -> 3300.0 to 3800.0
            clean.equals("B48", true) -> 3550.0 to 3700.0
            clean.equals("n77", true) -> 3700.0 to 4200.0
            else -> {
                val start = round((fallbackCenterMhz - fallbackBwMhz / 2.0) * 10.0) / 10.0
                val end = round((fallbackCenterMhz + fallbackBwMhz / 2.0) * 10.0) / 10.0
                start to end
            }
        }
    }

    /**
     * Converts 5G NR-ARFCN to exact downlink frequency in MHz and 3GPP NR band.
     * Per 3GPP TS 38.104:
     * - 0 .. 599999: F_REF = 0 + 0.005 * N_REF (MHz)
     * - 600000 .. 2016666: F_REF = 3000.0 + 0.015 * (N_REF - 600000) (MHz)
     * - 2016667 .. 3279165: F_REF = 24250.08 + 0.060 * (N_REF - 2016667) (MHz)
     */
    fun nrArfcnToBandInfo(nrarfcn: Int): FrequencyBandInfo {
        val rawMhz = when {
            nrarfcn in 1..599999 -> nrarfcn * 0.005
            nrarfcn in 600000..2016666 -> 3000.0 + 0.015 * (nrarfcn - 600000)
            nrarfcn >= 2016667 -> 24250.08 + 0.060 * (nrarfcn - 2016667)
            else -> 3700.0
        }
        val freqMhz = round(rawMhz * 10.0) / 10.0

        return when {
            freqMhz in 617.0..652.0 -> FrequencyBandInfo("n71", "600 MHz Extended", freqMhz, 20, 617.0, 652.0)
            freqMhz in 728.0..768.0 -> FrequencyBandInfo("n12/n28", "700 MHz Low-Band", freqMhz, 20, 728.0, 803.0)
            freqMhz in 859.0..894.0 -> FrequencyBandInfo("n5", "850 MHz Cellular", freqMhz, 25, 869.0, 894.0)
            freqMhz in 1805.0..1880.0 -> FrequencyBandInfo("n3", "1800 MHz DCS", freqMhz, 40, 1805.0, 1880.0)
            freqMhz in 1930.0..1995.0 -> FrequencyBandInfo("n2/n25", "1900 MHz PCS", freqMhz, 40, 1930.0, 1995.0)
            freqMhz in 2110.0..2200.0 -> FrequencyBandInfo("n66/n1", "2100 MHz AWS", freqMhz, 40, 2110.0, 2200.0)
            freqMhz in 2496.0..2690.0 -> FrequencyBandInfo("n41", "2.5 GHz TDD Mid-Band", freqMhz, 100, 2496.0, 2690.0)
            freqMhz in 3700.0..4200.0 -> FrequencyBandInfo("n77", "3.7 GHz C-Band", freqMhz, 100, 3700.0, 4200.0)
            freqMhz in 3300.0..3699.9 -> FrequencyBandInfo("n78", "3.5 GHz C-Band", freqMhz, 100, 3300.0, 3800.0)
            freqMhz >= 24250.0 -> FrequencyBandInfo("n260/n261", "mmWave (28/39 GHz)", freqMhz, 400, 24250.0, 29500.0)
            else -> FrequencyBandInfo("n77", "5G Sub-6 GHz", freqMhz, 100, 3300.0, 4200.0)
        }
    }

    /**
     * Converts 4G LTE EARFCN to exact downlink frequency in MHz and 3GPP E-UTRA band.
     * Per 3GPP TS 36.101.
     */
    fun earfcnToBandInfo(earfcn: Int, reportedBandwidthKhz: Int? = null): FrequencyBandInfo {
        val bwMhz = if (reportedBandwidthKhz != null && reportedBandwidthKhz in 1400..100000) {
            (reportedBandwidthKhz / 1000).coerceAtLeast(5)
        } else null

        val info = when (earfcn) {
            in 0..599 -> FrequencyBandInfo("B1", "2100 MHz IMT", 2110.0 + 0.1 * (earfcn - 0), 20, 2110.0, 2170.0)
            in 600..1199 -> FrequencyBandInfo("B2", "1900 MHz PCS", 1930.0 + 0.1 * (earfcn - 600), 20, 1930.0, 1990.0)
            in 1200..1949 -> FrequencyBandInfo("B3", "1800 MHz DCS", 1805.0 + 0.1 * (earfcn - 1200), 20, 1805.0, 1880.0)
            in 1950..2399 -> FrequencyBandInfo("B4", "2100 MHz AWS-1", 2110.0 + 0.1 * (earfcn - 1950), 20, 2110.0, 2155.0)
            in 2400..2649 -> FrequencyBandInfo("B5", "850 MHz CLR", 869.0 + 0.1 * (earfcn - 2400), 10, 869.0, 894.0)
            in 2750..3449 -> FrequencyBandInfo("B7", "2600 MHz IMT-E", 2620.0 + 0.1 * (earfcn - 2750), 20, 2620.0, 2690.0)
            in 3450..3799 -> FrequencyBandInfo("B8", "900 MHz E-GSM", 925.0 + 0.1 * (earfcn - 3450), 10, 925.0, 960.0)
            in 5010..5179 -> FrequencyBandInfo("B12", "700 MHz Lower A/B/C", 729.0 + 0.1 * (earfcn - 5010), 10, 729.0, 746.0)
            in 5180..5279 -> FrequencyBandInfo("B13", "700 MHz Upper C", 746.0 + 0.1 * (earfcn - 5180), 10, 746.0, 756.0)
            in 5280..5379 -> FrequencyBandInfo("B14", "700 MHz FirstNet", 758.0 + 0.1 * (earfcn - 5280), 10, 758.0, 768.0)
            in 5730..5849 -> FrequencyBandInfo("B17", "700 MHz Lower B/C", 734.0 + 0.1 * (earfcn - 5730), 10, 734.0, 746.0)
            in 6150..6449 -> FrequencyBandInfo("B20", "800 MHz Digital Dividend", 791.0 + 0.1 * (earfcn - 6150), 20, 791.0, 821.0)
            in 8040..8689 -> FrequencyBandInfo("B25", "1900 MHz PCS-G", 1930.0 + 0.1 * (earfcn - 8040), 20, 1930.0, 1995.0)
            in 9210..9659 -> FrequencyBandInfo("B28", "700 MHz APT", 758.0 + 0.1 * (earfcn - 9210), 20, 758.0, 803.0)
            in 9870..9919 -> FrequencyBandInfo("B30", "2300 MHz WCS", 2350.0 + 0.1 * (earfcn - 9870), 10, 2350.0, 2360.0)
            in 39650..41589 -> FrequencyBandInfo("B41", "2500 MHz BRS/EBS", 2496.0 + 0.1 * (earfcn - 39650), 20, 2496.0, 2690.0)
            in 55240..56739 -> FrequencyBandInfo("B48", "3550 MHz CBRS", 3550.0 + 0.1 * (earfcn - 55240), 20, 3550.0, 3700.0)
            in 66436..67335 -> FrequencyBandInfo("B66", "2100 MHz AWS-3", 2110.0 + 0.1 * (earfcn - 66436), 20, 2110.0, 2200.0)
            in 68586..68935 -> FrequencyBandInfo("B71", "600 MHz Digital Dividend", 617.0 + 0.1 * (earfcn - 68586), 20, 617.0, 652.0)
            else -> FrequencyBandInfo("B4", "LTE Cellular Band", 2132.5, 20, 2110.0, 2155.0)
        }
        val roundedFreq = round(info.downlinkFreqMhz * 10.0) / 10.0
        return info.copy(
            downlinkFreqMhz = roundedFreq,
            defaultBandwidthMhz = bwMhz ?: info.defaultBandwidthMhz
        )
    }

    /**
     * Converts 3G WCDMA/HSPA UARFCN to frequency in MHz and 3GPP UMTS band.
     */
    fun uarfcnToBandInfo(uarfcn: Int): FrequencyBandInfo {
        val rawMhz = uarfcn * 0.2
        val freqMhz = round(rawMhz * 10.0) / 10.0
        return when (uarfcn) {
            in 10562..10838 -> FrequencyBandInfo("UMTS B1", "2100 MHz WCDMA", freqMhz, 5, 2110.0, 2170.0)
            in 9662..9938 -> FrequencyBandInfo("UMTS B2", "1900 MHz PCS", freqMhz, 5, 1930.0, 1990.0)
            in 4357..4458 -> FrequencyBandInfo("UMTS B5", "850 MHz CLR", freqMhz, 5, 869.0, 894.0)
            in 2937..3088 -> FrequencyBandInfo("UMTS B8", "900 MHz GSM", freqMhz, 5, 925.0, 960.0)
            else -> FrequencyBandInfo("UMTS B2", "1900 MHz HSPA+", 1960.0, 5, 1930.0, 1990.0)
        }
    }

    /**
     * Converts 2G GSM ARFCN to frequency in MHz and GSM band.
     */
    fun arfcnToBandInfo(arfcn: Int): FrequencyBandInfo {
        return when (arfcn) {
            in 1..124 -> {
                val freq = round((935.0 + 0.2 * arfcn) * 10.0) / 10.0
                FrequencyBandInfo("GSM 900", "900 MHz 2G GSM", freq, 1, 935.0, 960.0)
            }
            in 128..251 -> {
                val freq = round((869.2 + 0.2 * (arfcn - 128)) * 10.0) / 10.0
                FrequencyBandInfo("GSM 850", "850 MHz 2G GSM", freq, 1, 869.0, 894.0)
            }
            in 512..885 -> {
                val freq = round((1805.2 + 0.2 * (arfcn - 512)) * 10.0) / 10.0
                FrequencyBandInfo("DCS 1800", "1800 MHz 2G GSM", freq, 1, 1805.0, 1880.0)
            }
            else -> FrequencyBandInfo("PCS 1900", "1900 MHz 2G GSM", 1960.0, 1, 1930.0, 1990.0)
        }
    }
}
