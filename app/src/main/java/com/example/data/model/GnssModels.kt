package com.example.data.model

import android.location.GnssStatus
import kotlin.math.round

enum class GnssConstellation(
    val displayName: String,
    val flag: String,
    val shortCode: String,
    val defaultColorHex: Long,
    val supportedBandsDescription: String,
    val enabledByDefault: Boolean
) {
    GPS("GPS (USA)", "🇺🇸", "GPS", 0xFF38BDF8, "L1 (1575.42 MHz) • L2 (1227.60 MHz) • L5 (1176.45 MHz)", true),
    GLONASS("GLONASS (Russia)", "🇷🇺", "GLO", 0xFFF43F5E, "G1 (1602.00 MHz) • G2 (1246.00 MHz) FDMA", false),
    GALILEO("Galileo (EU)", "🇪🇺", "GAL", 0xFF3B82F6, "E1 (1575.42 MHz) • E5a (1176.45 MHz) • E5b (1207.14 MHz)", true),
    BEIDOU("BeiDou (China)", "🇨🇳", "BDS", 0xFFF59E0B, "B1I (1561.10 MHz) • B1C (1575.42 MHz) • B2a (1176.45 MHz)", false),
    QZSS("QZSS (Japan)", "🇯🇵", "QZS", 0xFFA855F7, "L1 (1575.42 MHz) • L2 (1227.60 MHz) • L5 (1176.45 MHz)", true),
    IRNSS("NavIC / IRNSS (India)", "🇮🇳", "NAV", 0xFF10B981, "L5 (1176.45 MHz) • S-Band (2492.03 MHz)", true),
    SBAS("SBAS (Augmentation)", "🛰️", "SBA", 0xFF94A3B8, "L1 (1575.42 MHz) • L5 (1176.45 MHz)", true),
    UNKNOWN("Unknown", "📡", "UNK", 0xFF64748B, "L1 (1575.42 MHz)", true);

    companion object {
        val CONFIGURABLE_CONSTELLATIONS: List<GnssConstellation> = listOf(
            GPS, GALILEO, GLONASS, BEIDOU, QZSS, IRNSS, SBAS
        )

        val DEFAULT_ENABLED_CONSTELLATIONS: Set<GnssConstellation> =
            CONFIGURABLE_CONSTELLATIONS.filter { it.enabledByDefault }.toSet()

        val ALL_ENABLED_CONSTELLATIONS: Set<GnssConstellation> =
            CONFIGURABLE_CONSTELLATIONS.toSet()

        fun fromType(type: Int): GnssConstellation {
            return when (type) {
                GnssStatus.CONSTELLATION_GPS -> GPS
                GnssStatus.CONSTELLATION_GLONASS -> GLONASS
                GnssStatus.CONSTELLATION_GALILEO -> GALILEO
                GnssStatus.CONSTELLATION_BEIDOU -> BEIDOU
                GnssStatus.CONSTELLATION_QZSS -> QZSS
                GnssStatus.CONSTELLATION_IRNSS -> IRNSS
                GnssStatus.CONSTELLATION_SBAS -> SBAS
                else -> UNKNOWN
            }
        }
    }
}

data class GnssBandSignal(
    val bandLabel: String, // e.g. "L1", "L5", "L2", "E1 (L1)", "E5a (L5)", "B1C (L1)", "B2a (L5)", "G1 (L1)"
    val canonicalBand: String, // "L1", "L5", "L2", "E5b", "B1", "B3", "G1", "G2"
    val frequencyMhz: Double, // e.g. 1575.42, 1176.45, 1227.60, 1602.00, 1561.10
    val cn0DbHz: Float? = null
) {
    val bandwidthMhz: Double
        get() = GnssBandUtils.getGnssChannelBandwidthMhz(bandLabel, frequencyMhz)

    val startFreqMhz: Double
        get() = round((frequencyMhz - bandwidthMhz / 2.0) * 100.0) / 100.0

    val endFreqMhz: Double
        get() = round((frequencyMhz + bandwidthMhz / 2.0) * 100.0) / 100.0
}

data class GnssSatelliteItem(
    val svid: Int,
    val constellation: GnssConstellation,
    val cn0DbHz: Float, // Carrier-to-Noise density ratio in dB-Hz
    val elevationDegrees: Float, // 0 to 90
    val azimuthDegrees: Float, // 0 to 360
    val usedInFix: Boolean,
    val hasEphemeris: Boolean,
    val hasAlmanac: Boolean,
    val carrierFrequencyHz: Long? = null,
    val carrierBand: String? = null, // Summary e.g. "L1 + L5" or "L1"
    val activeBands: List<GnssBandSignal> = emptyList() // Detailed GNSS bands for this space vehicle
) {
    val resolvedBands: List<GnssBandSignal>
        get() = if (activeBands.isNotEmpty()) {
            activeBands
        } else {
            listOf(GnssBandUtils.resolveBandSignal(constellation, carrierFrequencyHz, carrierBand, cn0DbHz))
        }
}

data class RawGnssStatusRow(
    val rawIndex: Int,
    val constellationTypeId: Int,
    val constellation: GnssConstellation,
    val svid: Int,
    val cn0DbHz: Float,
    val basebandCn0DbHz: Float? = null,
    val carrierFrequencyMhz: Double? = null,
    val bandLabel: String,
    val elevationDegrees: Float,
    val azimuthDegrees: Float,
    val usedInFix: Boolean,
    val hasEphemeris: Boolean,
    val hasAlmanac: Boolean
)

data class GnssHardwareClockState(
    val hasClockData: Boolean = false,
    val timeNanos: Long = 0L,
    val fullBiasNanos: Long? = null,
    val biasUncertaintyNanos: Double? = null,
    val driftNanosPerSecond: Double? = null,
    val hardwareClockDiscontinuityCount: Int = 0,
    val leapSecond: Int? = null
)

data class RawGnssMeasurementRow(
    val svid: Int,
    val constellation: GnssConstellation,
    val carrierFrequencyMhz: Double? = null,
    val bandLabel: String,
    val cn0DbHz: Float,
    val basebandCn0DbHz: Float? = null,
    val pseudorangeRateMps: Double,
    val pseudorangeRateUncertaintyMps: Double,
    val accumulatedDeltaRangeMeters: Double,
    val accumulatedDeltaRangeStateLabel: String,
    val receivedSvTimeNanos: Long,
    val receivedSvTimeUncertaintyNanos: Long,
    val agcLevelDb: Double? = null,
    val snrInDb: Double? = null,
    val multipathIndicatorLabel: String,
    val trackingStateLabel: String
)

data class GnssCallbackLogEntry(
    val id: Long,
    val timestampFormatted: String,
    val eventType: String, // "ON_STARTED", "ON_FIRST_FIX", "ON_SAT_STATUS", "ON_MEASUREMENT", "ON_STOPPED", "CMD"
    val summary: String
)

data class GnssCallbackDebugState(
    val lifecycleStatus: String = "UNREGISTERED",
    val isCallbackRegistered: Boolean = false,
    val isDebugLogPaused: Boolean = false,
    val onStartedCount: Int = 0,
    val onStoppedCount: Int = 0,
    val onFirstFixCount: Int = 0,
    val statusCallbackCount: Int = 0,
    val measurementCallbackCount: Int = 0,
    val locationFixCount: Int = 0,
    val lastCallbackTimestamp: String = "Never",
    val lastCallbackEpochMs: Long = 0L,
    val callbackIntervalDeltaMs: Long = 0L,
    val rawSignalChannelCount: Int = 0,
    val rawUniqueSvCount: Int = 0,
    val rawUsedInFixChannelCount: Int = 0,
    val rawAvgCn0DbHz: Float = 0f,
    val rawMaxCn0DbHz: Float = 0f,
    val rawMinCn0DbHz: Float = 0f,
    val rawStatusRows: List<RawGnssStatusRow> = emptyList(),
    val clockState: GnssHardwareClockState = GnssHardwareClockState(),
    val rawMeasurements: List<RawGnssMeasurementRow> = emptyList(),
    val callbackLogs: List<GnssCallbackLogEntry> = emptyList()
)

data class GnssConnectionState(
    val isEnabled: Boolean = false,
    val hasFix: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitudeMeters: Double? = null,
    val accuracyMeters: Float? = null,
    val speedMps: Float? = null,
    val bearingDegrees: Float? = null,
    val satellitesInView: Int = 0,
    val satellitesUsedInFix: Int = 0,
    val avgCn0DbHz: Float = 0f,
    val maxCn0DbHz: Float = 0f,
    val ttffMs: Long? = null,
    val satellites: List<GnssSatelliteItem> = emptyList(),
    val enabledConstellations: Set<GnssConstellation> = GnssConstellation.DEFAULT_ENABLED_CONSTELLATIONS,
    val hardwareModelName: String = "Multi-Constellation GNSS RF Receiver",
    val rawHardwareSatelliteCount: Int = 0,
    val rawConstellationCounts: Map<GnssConstellation, Int> = emptyMap(),
    val hasFineLocationPermission: Boolean = true,
    val isGpsProviderEnabled: Boolean = true,
    val isFullTrackingActive: Boolean = false,
    val osForceFullGnssMeasurements: Boolean = false,
    val deviceModelInfo: String = "Android Multi-Band GNSS",
    val receiverStatusMessage: String = "GNSS RF Receiver Active",
    val callbackDebugState: GnssCallbackDebugState = GnssCallbackDebugState()
) {
    val constellationCounts: Map<GnssConstellation, Int>
        get() = satellites.groupBy { it.constellation }.mapValues { it.value.size }

    val bandDistributionCounts: Map<String, Int>
        get() {
            val counts = linkedMapOf<String, Int>()
            satellites.forEach { sat ->
                sat.resolvedBands.forEach { sig ->
                    counts[sig.canonicalBand] = (counts[sig.canonicalBand] ?: 0) + 1
                }
            }
            return counts
        }

    fun applyConstellationFilter(enabled: Set<GnssConstellation>): GnssConnectionState {
        val rawCounts = if (rawConstellationCounts.isNotEmpty()) {
            rawConstellationCounts
        } else {
            satellites.groupBy { it.constellation }.mapValues { it.value.size }
        }
        val rawTotal = if (rawHardwareSatelliteCount > 0) rawHardwareSatelliteCount else satellites.size
        val activeSats = satellites.filter { it.constellation in enabled || it.constellation == GnssConstellation.UNKNOWN }
        val inView = activeSats.size
        val used = activeSats.count { it.usedInFix }
        val avg = if (inView > 0) activeSats.sumOf { it.cn0DbHz.toDouble() }.toFloat() / inView else 0f
        val max = activeSats.maxOfOrNull { it.cn0DbHz } ?: 0f
        return copy(
            satellitesInView = inView,
            satellitesUsedInFix = used,
            avgCn0DbHz = avg,
            maxCn0DbHz = max,
            satellites = activeSats,
            enabledConstellations = enabled,
            rawHardwareSatelliteCount = rawTotal,
            rawConstellationCounts = rawCounts
        )
    }
}

object GnssBandUtils {

    /**
     * Returns the official GNSS ICD signal passband width in MHz for each carrier band.
     * - L5 / E5a / B2a (1176.45 MHz): 24.0 MHz (1164.45 – 1188.45 MHz)
     * - E5b / B2b (1207.14 MHz): 24.0 MHz (1195.14 – 1219.14 MHz)
     * - L2 (1227.60 MHz): 20.46 MHz (1217.37 – 1237.83 MHz)
     * - G2 (1246.00 MHz): 14.0 MHz (1239.00 – 1253.00 MHz)
     * - B3I (1268.52 MHz): 20.46 MHz (1258.29 – 1278.75 MHz)
     * - E6 / L6 (1278.75 MHz): 40.0 MHz (1258.75 – 1298.75 MHz)
     * - B1I (1561.10 MHz): 4.10 MHz (1559.05 – 1563.15 MHz)
     * - L1 / E1 / B1C (1575.42 MHz): 24.0 MHz (1563.42 – 1587.42 MHz)
     * - G1 (1602.00 MHz): 16.0 MHz (1594.00 – 1610.00 MHz)
     * - S-Band (2492.03 MHz): 16.50 MHz (2483.78 – 2500.28 MHz)
     */
    fun getGnssChannelBandwidthMhz(bandLabel: String, frequencyMhz: Double): Double {
        val label = bandLabel.uppercase()
        return when {
            label.contains("B1I") || frequencyMhz in 1558.0..1565.0 -> 4.10
            label.contains("G2") || frequencyMhz in 1240.0..1255.0 -> 14.00
            label.contains("G1") || frequencyMhz in 1594.0..1612.0 -> 16.00
            label.contains("S-BAND") || frequencyMhz >= 2480.0 -> 16.50
            label.contains("L2") || label.contains("B3") || frequencyMhz in 1220.0..1238.0 -> 20.46
            label.contains("E6") || label.contains("L6") -> 40.00
            else -> 24.00 // L1, E1, B1C, L5, E5a, B2a, E5b
        }
    }

    fun getGnssChannelSpanMhz(bandLabel: String, frequencyMhz: Double): Pair<Double, Double> {
        val bw = getGnssChannelBandwidthMhz(bandLabel, frequencyMhz)
        val start = round((frequencyMhz - bw / 2.0) * 100.0) / 100.0
        val end = round((frequencyMhz + bw / 2.0) * 100.0) / 100.0
        return start to end
    }
    fun resolveBandSignal(
        constellation: GnssConstellation,
        carrierFrequencyHz: Long?,
        explicitBand: String? = null,
        cn0DbHz: Float? = null
    ): GnssBandSignal {
        if (carrierFrequencyHz != null && carrierFrequencyHz > 0L) {
            val freqMhz = round((carrierFrequencyHz / 1_000_000.0) * 100.0) / 100.0
            return when {
                // 1575.42 MHz (L1 / E1 / B1C)
                carrierFrequencyHz in 1_570_000_000L..1_580_000_000L -> {
                    when (constellation) {
                        GnssConstellation.GALILEO -> GnssBandSignal("E1 (L1)", "L1 / E1", freqMhz, cn0DbHz)
                        GnssConstellation.BEIDOU -> GnssBandSignal("B1C (L1)", "L1 / E1", freqMhz, cn0DbHz)
                        else -> GnssBandSignal("L1", "L1 / E1", freqMhz, cn0DbHz)
                    }
                }
                // 1176.45 MHz (L5 / E5a / B2a)
                carrierFrequencyHz in 1_170_000_000L..1_185_000_000L -> {
                    when (constellation) {
                        GnssConstellation.GALILEO -> GnssBandSignal("E5a (L5)", "L5 / E5a", freqMhz, cn0DbHz)
                        GnssConstellation.BEIDOU -> GnssBandSignal("B2a (L5)", "L5 / E5a", freqMhz, cn0DbHz)
                        else -> GnssBandSignal("L5", "L5 / E5a", freqMhz, cn0DbHz)
                    }
                }
                // 1227.60 MHz (GPS/QZSS L2)
                carrierFrequencyHz in 1_220_000_000L..1_235_000_000L -> {
                    GnssBandSignal("L2", "L2 / G2", freqMhz, cn0DbHz)
                }
                // 1207.14 MHz (Galileo E5b / BeiDou B2I/B2b)
                carrierFrequencyHz in 1_200_000_000L..1_215_000_000L -> {
                    when (constellation) {
                        GnssConstellation.GALILEO -> GnssBandSignal("E5b", "E5b / B2b", freqMhz, cn0DbHz)
                        GnssConstellation.BEIDOU -> GnssBandSignal("B2b", "E5b / B2b", freqMhz, cn0DbHz)
                        else -> GnssBandSignal("G3 (L3)", "L5 / E5a", freqMhz, cn0DbHz)
                    }
                }
                // 1561.098 MHz (BeiDou B1I)
                carrierFrequencyHz in 1_555_000_000L..1_568_000_000L -> {
                    GnssBandSignal("B1I", "B1I", freqMhz, cn0DbHz)
                }
                // 1268.52 MHz (BeiDou B3I) / 1278.75 MHz (Galileo E6 / QZSS L6)
                carrierFrequencyHz in 1_260_000_000L..1_285_000_000L -> {
                    when (constellation) {
                        GnssConstellation.BEIDOU -> GnssBandSignal("B3I", "B3 / E6", freqMhz, cn0DbHz)
                        GnssConstellation.GALILEO -> GnssBandSignal("E6", "B3 / E6", freqMhz, cn0DbHz)
                        else -> GnssBandSignal("L6", "B3 / E6", freqMhz, cn0DbHz)
                    }
                }
                // 1598 - 1610 MHz (GLONASS G1)
                carrierFrequencyHz in 1_595_000_000L..1_615_000_000L -> {
                    GnssBandSignal("G1 (L1)", "G1 / L1", freqMhz, cn0DbHz)
                }
                // 1242 - 1252 MHz (GLONASS G2)
                carrierFrequencyHz in 1_240_000_000L..1_255_000_000L -> {
                    GnssBandSignal("G2 (L2)", "L2 / G2", freqMhz, cn0DbHz)
                }
                // 2492.028 MHz (NavIC S-Band)
                carrierFrequencyHz >= 2_480_000_000L -> {
                    GnssBandSignal("S-Band", "S-Band", freqMhz, cn0DbHz)
                }
                else -> GnssBandSignal(explicitBand ?: "L1", "L1 / E1", freqMhz, cn0DbHz)
            }
        }

        return when (constellation) {
            GnssConstellation.GPS -> GnssBandSignal("L1", "L1 / E1", 1575.42, cn0DbHz)
            GnssConstellation.GALILEO -> GnssBandSignal("E1 (L1)", "L1 / E1", 1575.42, cn0DbHz)
            GnssConstellation.GLONASS -> GnssBandSignal("G1 (L1)", "G1 / L1", 1602.00, cn0DbHz)
            GnssConstellation.BEIDOU -> GnssBandSignal("B1I", "B1I", 1561.10, cn0DbHz)
            GnssConstellation.QZSS -> GnssBandSignal("L1", "L1 / E1", 1575.42, cn0DbHz)
            GnssConstellation.IRNSS -> GnssBandSignal("L5", "L5 / E5a", 1176.45, cn0DbHz)
            GnssConstellation.SBAS -> GnssBandSignal("L1", "L1 / E1", 1575.42, cn0DbHz)
            GnssConstellation.UNKNOWN -> GnssBandSignal("L1", "L1 / E1", 1575.42, cn0DbHz)
        }
    }
}
