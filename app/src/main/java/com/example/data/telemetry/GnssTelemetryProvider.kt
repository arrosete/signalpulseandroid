package com.example.data.telemetry

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.GnssMeasurement
import android.location.GnssMeasurementRequest
import android.location.GnssMeasurementsEvent
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.model.GnssBandUtils
import com.example.data.model.GnssCallbackDebugState
import com.example.data.model.GnssCallbackLogEntry
import com.example.data.model.GnssConnectionState
import com.example.data.model.GnssConstellation
import com.example.data.model.GnssHardwareClockState
import com.example.data.model.GnssSatelliteItem
import com.example.data.model.RawGnssMeasurementRow
import com.example.data.model.RawGnssStatusRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.round

class GnssTelemetryProvider(private val context: Context) {
    private val locationManager = context.applicationContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val timeFormatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    private val _enabledConstellations = MutableStateFlow(GnssConstellation.DEFAULT_ENABLED_CONSTELLATIONS)
    val enabledConstellations: StateFlow<Set<GnssConstellation>> = _enabledConstellations.asStateFlow()

    private var allRawSatellites: List<GnssSatelliteItem> = emptyList()
    private var latestRawStatusRows: List<RawGnssStatusRow> = emptyList()
    private var latestClockState: GnssHardwareClockState = GnssHardwareClockState()
    private var latestRawMeasurements: List<RawGnssMeasurementRow> = emptyList()
    private val callbackLogBuffer = ArrayDeque<GnssCallbackLogEntry>()
    private var nextLogId = 1L

    private var lifecycleStatus = "UNREGISTERED"
    private var isDebugLogPaused = false
    private var onStartedCount = 0
    private var onStoppedCount = 0
    private var onFirstFixCount = 0
    private var statusCallbackCount = 0
    private var measurementCallbackCount = 0
    private var locationFixCount = 0
    private var lastCallbackTimestamp = "Never"
    private var lastCallbackEpochMs = 0L
    private var callbackIntervalDeltaMs = 0L

    private val _gnssState = MutableStateFlow(GnssConnectionState())
    val gnssState: StateFlow<GnssConnectionState> = _gnssState.asStateFlow()

    private var isRegistered = false
    private var isFullTrackingRegistered = false
    private var fullTrackingDesired = true

    @Synchronized
    private fun formatNowTimestamp(epochMs: Long = System.currentTimeMillis()): String {
        return try {
            timeFormatter.format(Date(epochMs))
        } catch (_: Exception) {
            epochMs.toString()
        }
    }

    @Synchronized
    private fun appendCallbackLog(eventType: String, summary: String, forceRecord: Boolean = false) {
        if (isDebugLogPaused && !forceRecord) return
        val nowMs = System.currentTimeMillis()
        val entry = GnssCallbackLogEntry(
            id = nextLogId++,
            timestampFormatted = formatNowTimestamp(nowMs),
            eventType = eventType,
            summary = summary
        )
        callbackLogBuffer.addFirst(entry)
        while (callbackLogBuffer.size > 60) {
            callbackLogBuffer.removeLast()
        }
    }

    private fun decodeAdrState(state: Int): String {
        val flags = mutableListOf<String>()
        if ((state and GnssMeasurement.ADR_STATE_VALID) != 0) flags.add("VALID")
        if ((state and GnssMeasurement.ADR_STATE_RESET) != 0) flags.add("RESET")
        if ((state and GnssMeasurement.ADR_STATE_CYCLE_SLIP) != 0) flags.add("CYCLE_SLIP")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if ((state and GnssMeasurement.ADR_STATE_HALF_CYCLE_RESOLVED) != 0) flags.add("HALF_CYC_OK")
            if ((state and GnssMeasurement.ADR_STATE_HALF_CYCLE_REPORTED) != 0) flags.add("HALF_CYC_REP")
        }
        return if (flags.isEmpty()) "UNKNOWN($state)" else flags.joinToString("|")
    }

    private fun decodeMultipathIndicator(indicator: Int): String {
        return when (indicator) {
            GnssMeasurement.MULTIPATH_INDICATOR_DETECTED -> "DETECTED"
            GnssMeasurement.MULTIPATH_INDICATOR_NOT_DETECTED -> "NONE"
            else -> "UNKNOWN"
        }
    }

    private fun decodeMeasurementState(state: Int): String {
        val flags = mutableListOf<String>()
        if ((state and GnssMeasurement.STATE_CODE_LOCK) != 0) flags.add("CODE_LOCK")
        if ((state and GnssMeasurement.STATE_BIT_SYNC) != 0) flags.add("BIT_SYNC")
        if ((state and GnssMeasurement.STATE_SUBFRAME_SYNC) != 0) flags.add("SUBFRAME")
        if ((state and GnssMeasurement.STATE_TOW_DECODED) != 0) flags.add("TOW_DEC")
        if ((state and GnssMeasurement.STATE_MSEC_AMBIGUOUS) != 0) flags.add("MSEC_AMB")
        if ((state and GnssMeasurement.STATE_SYMBOL_SYNC) != 0) flags.add("SYM_SYNC")
        if ((state and GnssMeasurement.STATE_GAL_E1BC_CODE_LOCK) != 0) flags.add("E1BC_LOCK")
        if ((state and GnssMeasurement.STATE_BDS_D2_BIT_SYNC) != 0) flags.add("BDS_D2")
        return if (flags.isEmpty()) "STATE:0x${state.toString(16)}" else flags.take(3).joinToString("|")
    }

    private val gnssMeasurementsCallback = object : GnssMeasurementsEvent.Callback() {
        override fun onGnssMeasurementsReceived(eventArgs: GnssMeasurementsEvent) {
            measurementCallbackCount++
            val clock = eventArgs.clock
            latestClockState = GnssHardwareClockState(
                hasClockData = true,
                timeNanos = clock.timeNanos,
                fullBiasNanos = if (clock.hasFullBiasNanos()) clock.fullBiasNanos else null,
                biasUncertaintyNanos = if (clock.hasBiasUncertaintyNanos()) clock.biasUncertaintyNanos else null,
                driftNanosPerSecond = if (clock.hasDriftNanosPerSecond()) clock.driftNanosPerSecond else null,
                hardwareClockDiscontinuityCount = clock.hardwareClockDiscontinuityCount,
                leapSecond = if (clock.hasLeapSecond()) clock.leapSecond else null
            )

            val rows = eventArgs.measurements.map { meas ->
                val constellation = GnssConstellation.fromType(meas.constellationType)
                val carrierHz = if (meas.hasCarrierFrequencyHz()) meas.carrierFrequencyHz.toLong() else null
                val bandSig = GnssBandUtils.resolveBandSignal(
                    constellation = constellation,
                    carrierFrequencyHz = carrierHz,
                    cn0DbHz = meas.cn0DbHz.toFloat()
                )
                val basebandCn0 = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && meas.hasBasebandCn0DbHz()) {
                    meas.basebandCn0DbHz.toFloat()
                } else {
                    null
                }
                val agcDb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && meas.hasAutomaticGainControlLevelDb()) {
                    round(meas.automaticGainControlLevelDb * 10.0) / 10.0
                } else {
                    null
                }
                val snr = if (meas.hasSnrInDb()) round(meas.snrInDb * 10.0) / 10.0 else null

                RawGnssMeasurementRow(
                    svid = meas.svid,
                    constellation = constellation,
                    carrierFrequencyMhz = bandSig.frequencyMhz,
                    bandLabel = bandSig.bandLabel,
                    cn0DbHz = meas.cn0DbHz.toFloat(),
                    basebandCn0DbHz = basebandCn0,
                    pseudorangeRateMps = round(meas.pseudorangeRateMetersPerSecond * 100.0) / 100.0,
                    pseudorangeRateUncertaintyMps = round(meas.pseudorangeRateUncertaintyMetersPerSecond * 100.0) / 100.0,
                    accumulatedDeltaRangeMeters = round(meas.accumulatedDeltaRangeMeters * 100.0) / 100.0,
                    accumulatedDeltaRangeStateLabel = decodeAdrState(meas.accumulatedDeltaRangeState),
                    receivedSvTimeNanos = meas.receivedSvTimeNanos,
                    receivedSvTimeUncertaintyNanos = meas.receivedSvTimeUncertaintyNanos,
                    agcLevelDb = agcDb,
                    snrInDb = snr,
                    multipathIndicatorLabel = decodeMultipathIndicator(meas.multipathIndicator),
                    trackingStateLabel = decodeMeasurementState(meas.state)
                )
            }.sortedByDescending { it.cn0DbHz }

            latestRawMeasurements = rows
            if (measurementCallbackCount == 1 || measurementCallbackCount % 5 == 0) {
                appendCallbackLog(
                    eventType = "ON_MEASUREMENT",
                    summary = "GnssMeasurementsEvent #$measurementCallbackCount: ${rows.size} raw carrier channels • clkDiscont=${clock.hardwareClockDiscontinuityCount}"
                )
            }
            publishFilteredGnssState()
        }
    }

    private val gnssStatusCallback = object : GnssStatus.Callback() {
        override fun onStarted() {
            onStartedCount++
            val now = System.currentTimeMillis()
            lastCallbackEpochMs = now
            lastCallbackTimestamp = formatNowTimestamp(now)
            lifecycleStatus = "ON_STARTED"
            appendCallbackLog(
                eventType = "ON_STARTED",
                summary = "GnssStatus.Callback.onStarted() (#$onStartedCount) — RF Baseband Engine Powered On"
            )
            _gnssState.value = _gnssState.value.copy(
                isEnabled = true,
                receiverStatusMessage = "GNSS RF Baseband Active — Searching Sky..."
            )
            publishFilteredGnssState()
        }

        override fun onStopped() {
            onStoppedCount++
            val now = System.currentTimeMillis()
            lastCallbackEpochMs = now
            lastCallbackTimestamp = formatNowTimestamp(now)
            lifecycleStatus = "ON_STOPPED"
            appendCallbackLog(
                eventType = "ON_STOPPED",
                summary = "GnssStatus.Callback.onStopped() (#$onStoppedCount) — RF Baseband Engine Halted"
            )
            _gnssState.value = _gnssState.value.copy(
                isEnabled = false,
                receiverStatusMessage = "GNSS RF Baseband Stopped"
            )
            publishFilteredGnssState()
        }

        override fun onFirstFix(ttffMillis: Int) {
            onFirstFixCount++
            val now = System.currentTimeMillis()
            lastCallbackEpochMs = now
            lastCallbackTimestamp = formatNowTimestamp(now)
            lifecycleStatus = "ON_FIRST_FIX (${ttffMillis}ms)"
            appendCallbackLog(
                eventType = "ON_FIRST_FIX",
                summary = "GnssStatus.Callback.onFirstFix(${ttffMillis} ms) — 3D Navigation Fix Locked"
            )
            _gnssState.value = _gnssState.value.copy(
                hasFix = true,
                ttffMs = ttffMillis.toLong(),
                receiverStatusMessage = "3D Satellite Lock Acquired (TTFF ${ttffMillis} ms)"
            )
            publishFilteredGnssState()
        }

        override fun onSatelliteStatusChanged(status: GnssStatus) {
            statusCallbackCount++
            val now = System.currentTimeMillis()
            if (lastCallbackEpochMs > 0L) {
                callbackIntervalDeltaMs = (now - lastCallbackEpochMs).coerceAtLeast(0L)
            }
            lastCallbackEpochMs = now
            lastCallbackTimestamp = formatNowTimestamp(now)

            val count = status.satelliteCount
            lifecycleStatus = if (count > 0) "STREAMING ($count CH)" else "WAITING_SKY (0 CH)"

            val rawSignals = mutableListOf<GnssSatelliteItem>()
            val rawRows = mutableListOf<RawGnssStatusRow>()

            for (i in 0 until count) {
                val constellationType = status.getConstellationType(i)
                val constellation = GnssConstellation.fromType(constellationType)
                val svid = status.getSvid(i)
                val cn0 = status.getCn0DbHz(i)
                val elevation = status.getElevationDegrees(i)
                val azimuth = status.getAzimuthDegrees(i)
                val used = status.usedInFix(i)
                val hasEph = status.hasEphemerisData(i)
                val hasAlm = status.hasAlmanacData(i)

                var carrierHz: Long? = null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && status.hasCarrierFrequencyHz(i)) {
                    carrierHz = status.getCarrierFrequencyHz(i).toLong()
                }

                val basebandCn0: Float? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && status.hasBasebandCn0DbHz(i)) {
                    status.getBasebandCn0DbHz(i)
                } else {
                    null
                }

                val bandSignal = GnssBandUtils.resolveBandSignal(
                    constellation = constellation,
                    carrierFrequencyHz = carrierHz,
                    cn0DbHz = cn0
                )

                rawRows.add(
                    RawGnssStatusRow(
                        rawIndex = i,
                        constellationTypeId = constellationType,
                        constellation = constellation,
                        svid = svid,
                        cn0DbHz = cn0,
                        basebandCn0DbHz = basebandCn0,
                        carrierFrequencyMhz = bandSignal.frequencyMhz,
                        bandLabel = bandSignal.bandLabel,
                        elevationDegrees = elevation,
                        azimuthDegrees = azimuth,
                        usedInFix = used,
                        hasEphemeris = hasEph,
                        hasAlmanac = hasAlm
                    )
                )

                rawSignals.add(
                    GnssSatelliteItem(
                        svid = svid,
                        constellation = constellation,
                        cn0DbHz = cn0,
                        elevationDegrees = elevation,
                        azimuthDegrees = azimuth,
                        usedInFix = used,
                        hasEphemeris = hasEph,
                        hasAlmanac = hasAlm,
                        carrierFrequencyHz = carrierHz,
                        carrierBand = bandSignal.bandLabel,
                        activeBands = listOf(bandSignal)
                    )
                )
            }

            latestRawStatusRows = rawRows

            // Group multi-frequency signals (e.g., L1 + L5 on the same space vehicle) into a single space vehicle entry with all its bands
            val groupedSatellites = rawSignals
                .groupBy { "${it.constellation.name}_${it.svid}" }
                .map { (_, signalsForSv) ->
                    val primary = signalsForSv.maxByOrNull { it.cn0DbHz } ?: signalsForSv.first()
                    val allBands = signalsForSv
                        .flatMap { it.activeBands }
                        .distinctBy { it.bandLabel }
                    val used = signalsForSv.any { it.usedInFix }
                    val eph = signalsForSv.any { it.hasEphemeris }
                    val alm = signalsForSv.any { it.hasAlmanac }
                    val combinedBandLabel = allBands.joinToString(" + ") { it.bandLabel }

                    primary.copy(
                        usedInFix = used,
                        hasEphemeris = eph,
                        hasAlmanac = alm,
                        carrierBand = combinedBandLabel,
                        activeBands = allBands
                    )
                }
                .sortedByDescending { it.cn0DbHz }

            val rawUsedChannels = rawRows.count { it.usedInFix }
            val maxRawCn0 = rawRows.maxOfOrNull { it.cn0DbHz } ?: 0f
            val constellationSummary = groupedSatellites
                .groupBy { it.constellation.shortCode }
                .entries
                .joinToString(", ") { "${it.key}:${it.value.size}" }
                .ifEmpty { "none" }

            appendCallbackLog(
                eventType = "ON_SAT_STATUS",
                summary = "Tick #$statusCallbackCount (Δ${callbackIntervalDeltaMs}ms): rawCh=$count, uniqueSV=${groupedSatellites.size}, inFix=$rawUsedChannels, maxCn0=${String.format(Locale.US, "%.1f", maxRawCn0)} dB-Hz [$constellationSummary]"
            )

            allRawSatellites = groupedSatellites
            publishFilteredGnssState()
        }
    }

    private fun hasFineLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun isGpsEnabled(): Boolean {
        return try {
            locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
        } catch (_: Exception) {
            false
        }
    }

    private fun isOsForceFullGnssEnabled(): Boolean {
        return try {
            android.provider.Settings.Global.getInt(
                context.contentResolver,
                "enable_gnss_raw_meas_full_tracking",
                0
            ) == 1
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveDeviceModelInfo(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}".trim()
        } else {
            Build.HARDWARE.orEmpty().trim()
        }
        val base = listOf(manufacturer, model).filter { it.isNotEmpty() }.joinToString(" ")
        return if (soc.isNotEmpty() && soc != "unknown") "$base ($soc)" else base.ifEmpty { "Android Multi-Band GNSS" }
    }

    @Synchronized
    private fun buildDebugState(): GnssCallbackDebugState {
        val rawChCount = latestRawStatusRows.size
        val rawUsedCount = latestRawStatusRows.count { it.usedInFix }
        val nonZeroRows = latestRawStatusRows.filter { it.cn0DbHz > 0f }
        val rawAvg = if (nonZeroRows.isNotEmpty()) {
            nonZeroRows.sumOf { it.cn0DbHz.toDouble() }.toFloat() / nonZeroRows.size
        } else {
            0f
        }
        val rawMax = latestRawStatusRows.maxOfOrNull { it.cn0DbHz } ?: 0f
        val rawMin = nonZeroRows.minOfOrNull { it.cn0DbHz } ?: 0f

        return GnssCallbackDebugState(
            lifecycleStatus = lifecycleStatus,
            isCallbackRegistered = isRegistered,
            isDebugLogPaused = isDebugLogPaused,
            onStartedCount = onStartedCount,
            onStoppedCount = onStoppedCount,
            onFirstFixCount = onFirstFixCount,
            statusCallbackCount = statusCallbackCount,
            measurementCallbackCount = measurementCallbackCount,
            locationFixCount = locationFixCount,
            lastCallbackTimestamp = lastCallbackTimestamp,
            lastCallbackEpochMs = lastCallbackEpochMs,
            callbackIntervalDeltaMs = callbackIntervalDeltaMs,
            rawSignalChannelCount = rawChCount,
            rawUniqueSvCount = allRawSatellites.size,
            rawUsedInFixChannelCount = rawUsedCount,
            rawAvgCn0DbHz = rawAvg,
            rawMaxCn0DbHz = rawMax,
            rawMinCn0DbHz = rawMin,
            rawStatusRows = latestRawStatusRows,
            clockState = latestClockState,
            rawMeasurements = latestRawMeasurements,
            callbackLogs = callbackLogBuffer.toList()
        )
    }

    fun setDebugLogPaused(paused: Boolean) {
        isDebugLogPaused = paused
        publishFilteredGnssState()
    }

    @Synchronized
    fun clearDebugLog() {
        callbackLogBuffer.clear()
        appendCallbackLog(
            eventType = "CMD",
            summary = "Callback event log cleared by user",
            forceRecord = true
        )
        publishFilteredGnssState()
    }

    private fun publishFilteredGnssState() {
        val enabledSet = _enabledConstellations.value
        val rawCounts = allRawSatellites.groupBy { it.constellation }.mapValues { it.value.size }
        val rawTotal = allRawSatellites.size
        val filtered = allRawSatellites.filter {
            it.constellation in enabledSet || it.constellation == GnssConstellation.UNKNOWN
        }
        val svCount = filtered.size
        val usedCount = filtered.count { it.usedInFix }
        val sumCn0 = filtered.sumOf { it.cn0DbHz.toDouble() }.toFloat()
        val maxCn0 = filtered.maxOfOrNull { it.cn0DbHz } ?: 0f
        val avgCn0 = if (svCount > 0) sumCn0 / svCount else 0f

        val hasPerm = hasFineLocationPermission()
        val gpsOn = isGpsEnabled()
        val osForceFull = isOsForceFullGnssEnabled()
        val devModel = resolveDeviceModelInfo()
        val statusMsg = when {
            !hasPerm -> "Precise Location (ACCESS_FINE_LOCATION) required for GNSS satellites"
            !gpsOn -> "Android Location / GPS Provider is turned off in System Settings"
            rawTotal == 0 -> "GNSS RF Receiver Active — Acquiring Sky Signals (0 raw SVs yet; check HyperOS Precise Location or Cold-Reset A-GPS)"
            svCount < rawTotal -> "HW Receiver tracking $rawTotal SVs ($svCount shown after constellation filter)"
            else -> "HW Receiver tracking $rawTotal SVs across ${rawCounts.size} constellations"
        }

        _gnssState.value = _gnssState.value.copy(
            isEnabled = isRegistered && gpsOn,
            satellitesInView = svCount,
            satellitesUsedInFix = usedCount,
            avgCn0DbHz = avgCn0,
            maxCn0DbHz = maxCn0,
            satellites = filtered,
            enabledConstellations = enabledSet,
            rawHardwareSatelliteCount = rawTotal,
            rawConstellationCounts = rawCounts,
            hasFineLocationPermission = hasPerm,
            isGpsProviderEnabled = gpsOn,
            isFullTrackingActive = isFullTrackingRegistered || osForceFull,
            osForceFullGnssMeasurements = osForceFull,
            deviceModelInfo = devModel,
            receiverStatusMessage = statusMsg,
            callbackDebugState = buildDebugState()
        )
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            locationFixCount++
            val isGpsFix = location.provider == LocationManager.GPS_PROVIDER
            _gnssState.value = _gnssState.value.copy(
                hasFix = isGpsFix || _gnssState.value.hasFix || _gnssState.value.satellitesUsedInFix > 0,
                latitude = location.latitude,
                longitude = location.longitude,
                altitudeMeters = if (location.hasAltitude()) location.altitude else _gnssState.value.altitudeMeters,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else _gnssState.value.accuracyMeters,
                speedMps = if (location.hasSpeed()) location.speed else _gnssState.value.speedMps,
                bearingDegrees = if (location.hasBearing()) location.bearing else _gnssState.value.bearingDegrees,
                callbackDebugState = buildDebugState()
            )
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {
            appendCallbackLog("CMD", "LocationListener.onProviderEnabled($provider)")
            publishFilteredGnssState()
        }
        override fun onProviderDisabled(provider: String) {
            appendCallbackLog("CMD", "LocationListener.onProviderDisabled($provider)")
            publishFilteredGnssState()
        }
    }

    fun toggleConstellation(constellation: GnssConstellation) {
        val current = _enabledConstellations.value.toMutableSet()
        if (constellation in current) {
            if (current.size > 1) {
                current.remove(constellation)
            }
        } else {
            current.add(constellation)
        }
        setEnabledConstellations(current)
    }

    @SuppressLint("MissingPermission")
    fun setEnabledConstellations(constellations: Set<GnssConstellation>) {
        if (constellations.isEmpty()) return
        _enabledConstellations.value = constellations

        // Ensure GNSS receiver is actively started if not yet registered
        if (!isRegistered) {
            start()
        }

        // Configure Android GNSS hardware receiver full-tracking (disables duty-cycling so all constellations & bands are tracked continuously)
        updateHardwareFullTracking(
            enable = fullTrackingDesired ||
                GnssConstellation.GLONASS in constellations ||
                GnssConstellation.BEIDOU in constellations
        )

        injectGnssAssistanceData()
        publishFilteredGnssState()
    }

    @SuppressLint("MissingPermission")
    fun setFullTrackingEnabled(enabled: Boolean) {
        fullTrackingDesired = enabled
        if (!isRegistered) {
            start()
        }
        updateHardwareFullTracking(enabled)
        publishFilteredGnssState()
    }

    @SuppressLint("MissingPermission")
    private fun updateHardwareFullTracking(enable: Boolean) {
        if (locationManager == null || !hasFineLocationPermission()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (enable && !isFullTrackingRegistered) {
                    val req = GnssMeasurementRequest.Builder()
                        .setFullTracking(true)
                        .build()
                    locationManager.registerGnssMeasurementsCallback(
                        req,
                        ContextCompat.getMainExecutor(context),
                        gnssMeasurementsCallback
                    )
                    isFullTrackingRegistered = true
                    appendCallbackLog("CMD", "GnssMeasurementRequest(fullTracking=true) registered")
                } else if (!enable && isFullTrackingRegistered) {
                    locationManager.unregisterGnssMeasurementsCallback(gnssMeasurementsCallback)
                    isFullTrackingRegistered = false
                    appendCallbackLog("CMD", "GnssMeasurementsCallback unregistered")
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (enable && !isFullTrackingRegistered) {
                    locationManager.registerGnssMeasurementsCallback(
                        ContextCompat.getMainExecutor(context),
                        gnssMeasurementsCallback
                    )
                    isFullTrackingRegistered = true
                    appendCallbackLog("CMD", "GnssMeasurementsCallback registered (API 30)")
                } else if (!enable && isFullTrackingRegistered) {
                    locationManager.unregisterGnssMeasurementsCallback(gnssMeasurementsCallback)
                    isFullTrackingRegistered = false
                    appendCallbackLog("CMD", "GnssMeasurementsCallback unregistered")
                }
            }
        } catch (_: Exception) {
            // Some OEMs restrict GnssMeasurementRequest; keep GnssStatus active regardless
        }
    }

    fun injectGnssAssistanceData(): Boolean {
        if (locationManager == null || !hasFineLocationPermission()) return false
        return try {
            locationManager.sendExtraCommand(LocationManager.GPS_PROVIDER, "force_xtra_injection", Bundle())
            locationManager.sendExtraCommand(LocationManager.GPS_PROVIDER, "force_time_injection", Bundle())
            appendCallbackLog("CMD", "Injected force_xtra_injection + force_time_injection to GPS_PROVIDER")
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Performs a Qualcomm / Android GNSS Cold Start Reset ("delete_aiding_data") followed by
     * fresh XTRA ephemeris + NTP time injection and High-Accuracy receiver restart.
     * On Xiaomi 15 Ultra (Snapdragon 8 Elite / HyperOS 2), this flushes any cached regional
     * NVRAM constellation mask so GLONASS (G1), BeiDou (B1I/B1C/B2a), Galileo (E1/E5a/E5b),
     * QZSS, and NavIC are searched fresh across all bands.
     */
    @SuppressLint("MissingPermission")
    fun coldStartAndReacquireGnss(): Boolean {
        if (locationManager == null || !hasFineLocationPermission()) return false
        return try {
            stop()
            allRawSatellites = emptyList()
            latestRawStatusRows = emptyList()
            locationManager.sendExtraCommand(LocationManager.GPS_PROVIDER, "delete_aiding_data", null)
            locationManager.sendExtraCommand(LocationManager.GPS_PROVIDER, "force_time_injection", Bundle())
            locationManager.sendExtraCommand(LocationManager.GPS_PROVIDER, "force_xtra_injection", Bundle())
            appendCallbackLog("CMD", "Cold Reset: delete_aiding_data + force_time_injection + force_xtra_injection", forceRecord = true)
            start()
            true
        } catch (_: Exception) {
            start()
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshGnss(): Boolean {
        appendCallbackLog("CMD", "Re-registering GnssStatus.Callback & LocationRequest(QUALITY_HIGH_ACCURACY)", forceRecord = true)
        stop()
        start()
        return injectGnssAssistanceData()
    }

    @SuppressLint("MissingPermission")
    fun start() {
        val hasPerm = hasFineLocationPermission()
        val gpsOn = isGpsEnabled()
        val osForceFull = isOsForceFullGnssEnabled()
        val devModel = resolveDeviceModelInfo()
        val hwName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && locationManager != null) {
            try {
                locationManager.gnssHardwareModelName ?: "Qualcomm / Multi-Constellation GNSS Baseband"
            } catch (_: Exception) {
                "Qualcomm / Multi-Constellation GNSS Baseband"
            }
        } else {
            "Qualcomm / Multi-Constellation GNSS Baseband"
        }

        if (locationManager == null || !hasPerm) {
            lifecycleStatus = if (!hasPerm) "NO_FINE_LOCATION_PERM" else "NO_LOCATION_MANAGER"
            appendCallbackLog("CMD", "GNSS start blocked: $lifecycleStatus")
            _gnssState.value = _gnssState.value.copy(
                isEnabled = false,
                hardwareModelName = hwName,
                deviceModelInfo = devModel,
                hasFineLocationPermission = hasPerm,
                isGpsProviderEnabled = gpsOn,
                osForceFullGnssMeasurements = osForceFull,
                enabledConstellations = _enabledConstellations.value,
                receiverStatusMessage = if (!hasPerm) {
                    "Precise Location (ACCESS_FINE_LOCATION) required for hardware GNSS"
                } else {
                    "LocationManager unavailable"
                },
                callbackDebugState = buildDebugState()
            )
            return
        }

        if (isRegistered) {
            publishFilteredGnssState()
            return
        }

        mainHandler.post {
            try {
                val executor = ContextCompat.getMainExecutor(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    locationManager.registerGnssStatusCallback(executor, gnssStatusCallback)
                } else {
                    @Suppress("DEPRECATION")
                    locationManager.registerGnssStatusCallback(gnssStatusCallback, mainHandler)
                }
                lifecycleStatus = "REGISTERED_WAITING"
                appendCallbackLog("CMD", "Registered GnssStatus.Callback on MainExecutor")

                // Request High-Accuracy 500ms GPS_PROVIDER updates to force the Qualcomm GNSS HAL
                // into multi-constellation / multi-frequency tracking (GPS, GLONASS, BeiDou, Galileo, QZSS, NavIC)
                if (locationManager.allProviders.contains(LocationManager.GPS_PROVIDER)) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val highAccuracyRequest = android.location.LocationRequest.Builder(500L)
                            .setQuality(android.location.LocationRequest.QUALITY_HIGH_ACCURACY)
                            .setMinUpdateDistanceMeters(0f)
                            .setMinUpdateIntervalMillis(500L)
                            .build()
                        locationManager.requestLocationUpdates(
                            LocationManager.GPS_PROVIDER,
                            highAccuracyRequest,
                            executor,
                            locationListener
                        )
                    } else {
                        locationManager.requestLocationUpdates(
                            LocationManager.GPS_PROVIDER,
                            500L,
                            0f,
                            locationListener,
                            Looper.getMainLooper()
                        )
                    }
                }

                // Also seed initial coordinates from last known GPS/Network location if available
                val lastGps = try {
                    locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                } catch (_: Exception) {
                    null
                }
                val lastNet = try {
                    locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                } catch (_: Exception) {
                    null
                }
                val seedLoc = lastGps ?: lastNet
                if (seedLoc != null && _gnssState.value.latitude == null) {
                    _gnssState.value = _gnssState.value.copy(
                        latitude = seedLoc.latitude,
                        longitude = seedLoc.longitude,
                        altitudeMeters = if (seedLoc.hasAltitude()) seedLoc.altitude else null,
                        accuracyMeters = if (seedLoc.hasAccuracy()) seedLoc.accuracy else null
                    )
                }

                isRegistered = true
                updateHardwareFullTracking(fullTrackingDesired)
                injectGnssAssistanceData()

                _gnssState.value = _gnssState.value.copy(
                    isEnabled = gpsOn,
                    hardwareModelName = hwName,
                    deviceModelInfo = devModel,
                    hasFineLocationPermission = true,
                    isGpsProviderEnabled = gpsOn,
                    isFullTrackingActive = isFullTrackingRegistered || osForceFull,
                    osForceFullGnssMeasurements = osForceFull,
                    enabledConstellations = _enabledConstellations.value,
                    receiverStatusMessage = if (gpsOn) {
                        "GNSS RF Baseband Active (QUALITY_HIGH_ACCURACY) — Acquiring Sky Signals..."
                    } else {
                        "Android Location / GPS Provider is turned off in System Settings"
                    },
                    callbackDebugState = buildDebugState()
                )
            } catch (e: Exception) {
                isRegistered = false
                lifecycleStatus = "REGISTER_ERROR"
                appendCallbackLog("CMD", "Error registering GnssStatus.Callback: ${e.javaClass.simpleName}")
                publishFilteredGnssState()
            }
        }
    }

    fun stop() {
        if (locationManager == null) return
        try {
            locationManager.unregisterGnssStatusCallback(gnssStatusCallback)
        } catch (_: Exception) {}
        try {
            if (isFullTrackingRegistered) {
                locationManager.unregisterGnssMeasurementsCallback(gnssMeasurementsCallback)
                isFullTrackingRegistered = false
            }
        } catch (_: Exception) {}
        try {
            locationManager.removeUpdates(locationListener)
        } catch (_: Exception) {}
        isRegistered = false
        lifecycleStatus = "UNREGISTERED"
    }
}
