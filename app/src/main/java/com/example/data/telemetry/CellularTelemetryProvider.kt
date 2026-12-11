package com.example.data.telemetry

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.telephony.CellInfo
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellInfoWcdma
import android.telephony.CellSignalStrengthNr
import android.telephony.SignalStrength
import android.telephony.TelephonyCallback
import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager
import com.example.data.model.CellTowerData
import com.example.data.model.CellularCarrierConfig
import com.example.data.model.CellularCarrierFrequency
import com.example.data.model.CellularConnectionState
import com.example.data.model.CellularUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CellularTelemetryProvider(private val context: Context) {
    private val telephonyManager = context.applicationContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    private val _connectionState = MutableStateFlow(CellularConnectionState())
    val connectionState: StateFlow<CellularConnectionState> = _connectionState.asStateFlow()

    private val _cellTowers = MutableStateFlow<List<CellTowerData>>(emptyList())
    val cellTowers: StateFlow<List<CellTowerData>> = _cellTowers.asStateFlow()

    private val _carrierConfig = MutableStateFlow(CellularCarrierConfig())
    val carrierConfig: StateFlow<CellularCarrierConfig> = _carrierConfig.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.Default)

    private var telephonyCallback: Any? = null
    private var overrideNetType: Int = 0

    fun updateCarrierConfig(transform: (CellularCarrierConfig) -> CellularCarrierConfig) {
        _carrierConfig.value = transform(_carrierConfig.value)
    }

    fun resetCarrierConfig() {
        _carrierConfig.value = CellularCarrierConfig()
        syncWithSystemRadioSettings()
    }

    fun start() {
        syncWithSystemRadioSettings()
        refreshCellularInfo()
        registerCallbacks()
    }

    fun stop() {
        unregisterCallbacks()
    }

    @SuppressLint("MissingPermission")
    private fun syncWithSystemRadioSettings() {
        try {
            val resolver = context.contentResolver
            val wfcIms = android.provider.Settings.Global.getInt(resolver, "wfc_ims_enabled", -1)
            val wifiCallingOn = android.provider.Settings.Global.getInt(resolver, "wifi_calling_on", -1)
            val wfcModeInt = android.provider.Settings.Global.getInt(resolver, "wfc_ims_mode", -1)
            val volteInt = android.provider.Settings.Global.getInt(resolver, "volte_vt_enabled", -1)
            val roamingGlobal = android.provider.Settings.Global.getInt(
                resolver,
                android.provider.Settings.Global.DATA_ROAMING,
                -1
            )

            val osWfcEnabled: Boolean? = when {
                wfcIms == 1 || wifiCallingOn == 1 -> true
                wfcIms == 0 || wifiCallingOn == 0 -> false
                else -> null
            }

            val osWfcMode = when (wfcModeInt) {
                0 -> com.example.data.model.VoWifiMode.WIFI_ONLY
                1 -> com.example.data.model.VoWifiMode.CELLULAR_PREFERRED
                2 -> com.example.data.model.VoWifiMode.WIFI_PREFERRED
                else -> _carrierConfig.value.voWifiMode
            }

            val osRoaming = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && telephonyManager != null) {
                try {
                    telephonyManager.isDataRoamingEnabled
                } catch (_: Exception) {
                    roamingGlobal == 1
                }
            } else {
                roamingGlobal == 1
            }

            _carrierConfig.value = _carrierConfig.value.copy(
                voWifiProvisioned = osWfcEnabled ?: _carrierConfig.value.voWifiProvisioned,
                voWifiMode = osWfcMode,
                voLteProvisioned = if (volteInt != -1) (volteInt == 1) else _carrierConfig.value.voLteProvisioned,
                dataRoamingEnabled = osRoaming || (telephonyManager?.isNetworkRoaming == true),
                osVoWifiDetected = osWfcEnabled
            )
        } catch (_: Exception) {}
    }

    private fun registerCallbacks() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val callback = object : TelephonyCallback(),
                    TelephonyCallback.SignalStrengthsListener,
                    TelephonyCallback.CellInfoListener,
                    TelephonyCallback.DisplayInfoListener {
                    override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
                        refreshCellularInfo()
                    }

                    override fun onCellInfoChanged(cellInfo: MutableList<CellInfo>) {
                        processCellInfoList(cellInfo)
                    }

                    override fun onDisplayInfoChanged(telephonyDisplayInfo: TelephonyDisplayInfo) {
                        overrideNetType = telephonyDisplayInfo.overrideNetworkType
                        refreshCellularInfo()
                    }
                }
                telephonyCallback = callback
                telephonyManager?.registerTelephonyCallback(context.mainExecutor, callback)
            } catch (_: Exception) {}
        }
    }

    private fun unregisterCallbacks() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val callback = telephonyCallback as? TelephonyCallback
            if (callback != null) {
                try {
                    telephonyManager?.unregisterTelephonyCallback(callback)
                } catch (_: Exception) {}
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshCellularInfo() {
        scope.launch {
            syncWithSystemRadioSettings()
            if (telephonyManager == null) {
                _connectionState.value = CellularConnectionState()
                return@launch
            }

            val carrier = telephonyManager.networkOperatorName.ifBlank {
                telephonyManager.simOperatorName.ifBlank { "Mobile Network" }
            }
            val simOp = telephonyManager.simOperator.ifBlank { "N/A" }
            val isRoaming = telephonyManager.isNetworkRoaming

            val rawNetType = try {
                @Suppress("DEPRECATION")
                val dt = telephonyManager.dataNetworkType
                if (dt != TelephonyManager.NETWORK_TYPE_UNKNOWN) dt else telephonyManager.networkType
            } catch (_: Exception) {
                TelephonyManager.NETWORK_TYPE_UNKNOWN
            }

            val (gen, rat) = resolveGenerationAndRat(rawNetType, overrideNetType)

            val cells = try {
                telephonyManager.allCellInfo ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }

            processCellInfoList(
                cells = cells,
                carrier = carrier,
                simOp = simOp,
                reportedGen = gen,
                reportedRat = rat,
                isRoaming = isRoaming
            )
        }
    }

    private fun resolveGenerationAndRat(networkType: Int, overrideType: Int): Pair<String, String> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            when (overrideType) {
                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED -> return "5G" to "NR (mmWave / UWB)"
                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA -> return "5G" to "NR (NSA)"
                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA -> return "4G" to "LTE (LTE+)"
                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_ADVANCED_PRO -> return "4G" to "LTE-A Pro"
            }
        }
        @Suppress("DEPRECATION")
        return when (networkType) {
            TelephonyManager.NETWORK_TYPE_NR -> "5G" to "NR"
            TelephonyManager.NETWORK_TYPE_LTE -> "4G" to "LTE"
            19 /* NETWORK_TYPE_LTE_CA */ -> "4G" to "LTE (LTE+)"
            TelephonyManager.NETWORK_TYPE_HSPAP -> "3G" to "HSPA+"
            TelephonyManager.NETWORK_TYPE_HSPA,
            TelephonyManager.NETWORK_TYPE_HSDPA,
            TelephonyManager.NETWORK_TYPE_HSUPA -> "3G" to "HSPA"
            TelephonyManager.NETWORK_TYPE_UMTS,
            TelephonyManager.NETWORK_TYPE_TD_SCDMA -> "3G" to "UMTS"
            TelephonyManager.NETWORK_TYPE_EVDO_0,
            TelephonyManager.NETWORK_TYPE_EVDO_A,
            TelephonyManager.NETWORK_TYPE_EVDO_B,
            TelephonyManager.NETWORK_TYPE_EHRPD -> "3G" to "EVDO"
            TelephonyManager.NETWORK_TYPE_EDGE -> "2G" to "EDGE"
            TelephonyManager.NETWORK_TYPE_GPRS -> "2G" to "GPRS"
            TelephonyManager.NETWORK_TYPE_GSM,
            TelephonyManager.NETWORK_TYPE_CDMA,
            TelephonyManager.NETWORK_TYPE_1xRTT,
            TelephonyManager.NETWORK_TYPE_IDEN -> "2G" to "GSM"
            else -> "4G" to "LTE"
        }
    }

    private fun processCellInfoList(
        cells: List<CellInfo>,
        carrier: String = _connectionState.value.carrierName,
        simOp: String = _connectionState.value.simOperator,
        reportedGen: String = _connectionState.value.generation,
        reportedRat: String = _connectionState.value.radioAccessTechnology,
        isRoaming: Boolean = _connectionState.value.isRoaming
    ) {
        val towerList = mutableListOf<CellTowerData>()
        val activeCarrierFreqs = mutableListOf<CellularCarrierFrequency>()

        var primaryDbm = -110
        var primaryLevel = 1
        var primaryRsrp: Int? = null
        var primaryRsrq: Int? = null
        var primaryRssnr: Int? = null
        var primaryCqi: Int? = null
        var primaryPci: Int? = null
        var primaryTac: Int? = null
        var primaryCellId: Long? = null
        var primaryEarfcn: Int? = null
        var primaryPlmn: String? = null
        var detectedGen = reportedGen
        var detectedRat = reportedRat
        var sccCounter = 0

        for (info in cells) {
            val connStatus = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.cellConnectionStatus else 0
            val isPrimaryServing = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && connStatus == CellInfo.CONNECTION_PRIMARY_SERVING) ||
                (info.isRegistered && activeCarrierFreqs.none { it.componentRole.startsWith("PCC") })
            val isSecondaryServing = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && connStatus == CellInfo.CONNECTION_SECONDARY_SERVING) ||
                (info.isRegistered && !isPrimaryServing)

            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && info is CellInfoNr -> {
                    run {
                        val ss = info.cellSignalStrength as? CellSignalStrengthNr
                        val id = info.cellIdentity as? android.telephony.CellIdentityNr
                        val dbm = ss?.dbm ?: -105
                        val level = ss?.level ?: 2
                        val pci = id?.pci?.takeIf { it != CellInfo.UNAVAILABLE }
                        val tac = id?.tac?.takeIf { it != CellInfo.UNAVAILABLE }
                        val nci = id?.nci?.takeIf { it != CellInfo.UNAVAILABLE_LONG }
                        val nrarfcn = id?.nrarfcn?.takeIf { it != CellInfo.UNAVAILABLE }
                        val bandInfo = nrarfcn?.let { CellularUtils.nrArfcnToBandInfo(it) }

                        val roleLabel = when {
                            isPrimaryServing -> "PCC (Primary)"
                            isSecondaryServing -> {
                                sccCounter++
                                "SCC $sccCounter (Secondary)"
                            }
                            else -> "Neighbor"
                        }

                        towerList.add(
                            CellTowerData(
                                type = "5G NR",
                                generation = "5G",
                                rat = "NR",
                                isRegistered = info.isRegistered || isSecondaryServing,
                                componentRole = roleLabel,
                                signalDbm = dbm,
                                signalLevel = level,
                                pci = pci,
                                tac = tac,
                                cellId = nci,
                                earfcn = nrarfcn,
                                frequencyMhz = bandInfo?.downlinkFreqMhz,
                                bandLabel = bandInfo?.let { "${it.bandNumber} (${it.bandName})" },
                                bandwidthMhz = bandInfo?.defaultBandwidthMhz,
                                rsrp = ss?.csiRsrp?.takeIf { it != CellInfo.UNAVAILABLE }
                                    ?: ss?.ssRsrp?.takeIf { it != CellInfo.UNAVAILABLE },
                                rsrq = ss?.csiRsrq?.takeIf { it != CellInfo.UNAVAILABLE }
                                    ?: ss?.ssRsrq?.takeIf { it != CellInfo.UNAVAILABLE },
                                rssnr = ss?.csiSinr?.takeIf { it != CellInfo.UNAVAILABLE }
                                    ?: ss?.ssSinr?.takeIf { it != CellInfo.UNAVAILABLE }
                            )
                        )

                        if (isPrimaryServing || isSecondaryServing) {
                            if (bandInfo != null && nrarfcn != null) {
                                activeCarrierFreqs.add(
                                    CellularCarrierFrequency(
                                        componentRole = roleLabel,
                                        generation = "5G",
                                        rat = "NR",
                                        bandNumber = bandInfo.bandNumber,
                                        bandName = bandInfo.bandName,
                                        frequencyMhz = bandInfo.downlinkFreqMhz,
                                        channelNumber = nrarfcn,
                                        channelType = "NR-ARFCN",
                                        bandwidthMhz = bandInfo.defaultBandwidthMhz,
                                        pci = pci,
                                        signalDbm = dbm
                                    )
                                )
                            }
                        }

                        if (isPrimaryServing) {
                            detectedGen = "5G"
                            detectedRat = "NR"
                            primaryDbm = dbm
                            primaryLevel = level
                            primaryPci = pci
                            primaryTac = tac
                            primaryCellId = nci
                            primaryEarfcn = nrarfcn
                            primaryRsrp = ss?.ssRsrp?.takeIf { it != CellInfo.UNAVAILABLE }
                                ?: ss?.csiRsrp?.takeIf { it != CellInfo.UNAVAILABLE }
                            primaryRsrq = ss?.ssRsrq?.takeIf { it != CellInfo.UNAVAILABLE }
                                ?: ss?.csiRsrq?.takeIf { it != CellInfo.UNAVAILABLE }
                            primaryRssnr = ss?.ssSinr?.takeIf { it != CellInfo.UNAVAILABLE }
                                ?: ss?.csiSinr?.takeIf { it != CellInfo.UNAVAILABLE }
                            primaryPlmn = "${id?.mccString ?: ""}${id?.mncString ?: ""}".ifBlank { null }
                        }
                    }
                }
                info is CellInfoLte -> {
                    val ss = info.cellSignalStrength
                    val id = info.cellIdentity
                    val dbm = ss.dbm
                    val level = ss.level
                    val rsrp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ss.rsrp.takeIf { it != CellInfo.UNAVAILABLE } else null
                    val rsrq = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ss.rsrq.takeIf { it != CellInfo.UNAVAILABLE } else null
                    val rssnr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ss.rssnr.takeIf { it != CellInfo.UNAVAILABLE } else null
                    val cqi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ss.cqi.takeIf { it != CellInfo.UNAVAILABLE } else null
                    val pci = id.pci.takeIf { it != CellInfo.UNAVAILABLE }
                    val tac = id.tac.takeIf { it != CellInfo.UNAVAILABLE }
                    val ci = id.ci.takeIf { it != CellInfo.UNAVAILABLE }?.toLong()
                    val earfcn = id.earfcn.takeIf { it != CellInfo.UNAVAILABLE }
                    val bwKhz = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) id.bandwidth.takeIf { it != CellInfo.UNAVAILABLE } else null
                    val bandInfo = earfcn?.let { CellularUtils.earfcnToBandInfo(it, bwKhz) }

                    val roleLabel = when {
                        isPrimaryServing -> "PCC (Primary)"
                        isSecondaryServing -> {
                            sccCounter++
                            "SCC $sccCounter (Secondary)"
                        }
                        else -> "Neighbor"
                    }

                    towerList.add(
                        CellTowerData(
                            type = "4G LTE",
                            generation = "4G",
                            rat = "LTE",
                            isRegistered = info.isRegistered || isSecondaryServing,
                            componentRole = roleLabel,
                            signalDbm = dbm,
                            signalLevel = level,
                            pci = pci,
                            tac = tac,
                            cellId = ci,
                            earfcn = earfcn,
                            frequencyMhz = bandInfo?.downlinkFreqMhz,
                            bandLabel = bandInfo?.let { "${it.bandNumber} (${it.bandName})" },
                            bandwidthMhz = bandInfo?.defaultBandwidthMhz,
                            rsrp = rsrp,
                            rsrq = rsrq,
                            rssnr = rssnr
                        )
                    )

                    if (isPrimaryServing || isSecondaryServing) {
                        if (bandInfo != null && earfcn != null) {
                            activeCarrierFreqs.add(
                                CellularCarrierFrequency(
                                    componentRole = roleLabel,
                                    generation = "4G",
                                    rat = "LTE",
                                    bandNumber = bandInfo.bandNumber,
                                    bandName = bandInfo.bandName,
                                    frequencyMhz = bandInfo.downlinkFreqMhz,
                                    channelNumber = earfcn,
                                    channelType = "EARFCN",
                                    bandwidthMhz = bandInfo.defaultBandwidthMhz,
                                    pci = pci,
                                    signalDbm = dbm
                                )
                            )
                        }
                    }

                    if (isPrimaryServing || towerList.size == 1) {
                        if (detectedGen != "5G") {
                            detectedGen = "4G"
                            detectedRat = "LTE"
                        }
                        primaryDbm = dbm
                        primaryLevel = level
                        primaryRsrp = rsrp
                        primaryRsrq = rsrq
                        primaryRssnr = rssnr
                        primaryCqi = cqi
                        primaryPci = pci
                        primaryTac = tac
                        primaryCellId = ci
                        primaryEarfcn = earfcn
                        primaryPlmn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            "${id.mccString ?: ""}${id.mncString ?: ""}".ifBlank { null }
                        } else {
                            null
                        }
                    }
                }
                info is CellInfoWcdma -> {
                    val ss = info.cellSignalStrength
                    val id = info.cellIdentity
                    val dbm = ss.dbm
                    val uarfcn = id.uarfcn.takeIf { it != CellInfo.UNAVAILABLE }
                    val bandInfo = uarfcn?.let { CellularUtils.uarfcnToBandInfo(it) }
                    val ratLabel = if (reportedRat == "HSPA+" || reportedRat == "HSPA") reportedRat else "HSPA+"
                    val roleLabel = if (isPrimaryServing) "PCC (Primary)" else "Neighbor"

                    towerList.add(
                        CellTowerData(
                            type = "3G $ratLabel",
                            generation = "3G",
                            rat = ratLabel,
                            isRegistered = info.isRegistered,
                            componentRole = roleLabel,
                            signalDbm = dbm,
                            signalLevel = ss.level,
                            pci = id.psc.takeIf { it != CellInfo.UNAVAILABLE },
                            tac = id.lac.takeIf { it != CellInfo.UNAVAILABLE },
                            cellId = id.cid.takeIf { it != CellInfo.UNAVAILABLE }?.toLong(),
                            earfcn = uarfcn,
                            frequencyMhz = bandInfo?.downlinkFreqMhz,
                            bandLabel = bandInfo?.let { "${it.bandNumber} (${it.bandName})" },
                            bandwidthMhz = bandInfo?.defaultBandwidthMhz,
                            rsrp = null,
                            rsrq = null,
                            rssnr = null
                        )
                    )

                    if (isPrimaryServing && bandInfo != null && uarfcn != null) {
                        if (detectedGen != "5G" && detectedGen != "4G") {
                            detectedGen = "3G"
                            detectedRat = ratLabel
                        }
                        activeCarrierFreqs.add(
                            CellularCarrierFrequency(
                                componentRole = "PCC (Primary)",
                                generation = "3G",
                                rat = ratLabel,
                                bandNumber = bandInfo.bandNumber,
                                bandName = bandInfo.bandName,
                                frequencyMhz = bandInfo.downlinkFreqMhz,
                                channelNumber = uarfcn,
                                channelType = "UARFCN",
                                bandwidthMhz = bandInfo.defaultBandwidthMhz,
                                pci = id.psc.takeIf { it != CellInfo.UNAVAILABLE },
                                signalDbm = dbm
                            )
                        )
                    }
                }
                info is CellInfoGsm -> {
                    val ss = info.cellSignalStrength
                    val id = info.cellIdentity
                    val arfcn = id.arfcn.takeIf { it != CellInfo.UNAVAILABLE }
                    val bandInfo = arfcn?.let { CellularUtils.arfcnToBandInfo(it) }
                    val roleLabel = if (isPrimaryServing) "PCC (Primary)" else "Neighbor"

                    towerList.add(
                        CellTowerData(
                            type = "2G GSM",
                            generation = "2G",
                            rat = "GSM",
                            isRegistered = info.isRegistered,
                            componentRole = roleLabel,
                            signalDbm = ss.dbm,
                            signalLevel = ss.level,
                            pci = null,
                            tac = id.lac.takeIf { it != CellInfo.UNAVAILABLE },
                            cellId = id.cid.takeIf { it != CellInfo.UNAVAILABLE }?.toLong(),
                            earfcn = arfcn,
                            frequencyMhz = bandInfo?.downlinkFreqMhz,
                            bandLabel = bandInfo?.let { "${it.bandNumber} (${it.bandName})" },
                            bandwidthMhz = bandInfo?.defaultBandwidthMhz,
                            rsrp = null,
                            rsrq = null,
                            rssnr = null
                        )
                    )

                    if (isPrimaryServing && bandInfo != null && arfcn != null) {
                        activeCarrierFreqs.add(
                            CellularCarrierFrequency(
                                componentRole = "PCC (Primary)",
                                generation = "2G",
                                rat = "GSM",
                                bandNumber = bandInfo.bandNumber,
                                bandName = bandInfo.bandName,
                                frequencyMhz = bandInfo.downlinkFreqMhz,
                                channelNumber = arfcn,
                                channelType = "ARFCN",
                                bandwidthMhz = bandInfo.defaultBandwidthMhz,
                                pci = null,
                                signalDbm = ss.dbm
                            )
                        )
                    }
                }
            }
        }

        // Also check if neighbor towers share the same TAC and distinct frequency (secondary CA carriers when driver doesn't set CONNECTION_SECONDARY_SERVING)
        if (activeCarrierFreqs.size == 1 && towerList.size > 1) {
            val primaryFreq = activeCarrierFreqs.first().frequencyMhz
            val extraCarriers = towerList.filter {
                !it.isRegistered &&
                    it.tac != null &&
                    it.tac == primaryTac &&
                    it.frequencyMhz != null &&
                    it.frequencyMhz != primaryFreq &&
                    it.signalDbm >= -105
            }.distinctBy { it.frequencyMhz }

            extraCarriers.forEachIndexed { idx, extra ->
                val chNum = extra.earfcn ?: return@forEachIndexed
                val bandInfo = if (extra.rat == "NR") {
                    CellularUtils.nrArfcnToBandInfo(chNum)
                } else {
                    CellularUtils.earfcnToBandInfo(chNum)
                }
                activeCarrierFreqs.add(
                    CellularCarrierFrequency(
                        componentRole = "SCC ${idx + 1} (Secondary)",
                        generation = extra.generation,
                        rat = extra.rat,
                        bandNumber = bandInfo.bandNumber,
                        bandName = bandInfo.bandName,
                        frequencyMhz = bandInfo.downlinkFreqMhz,
                        channelNumber = chNum,
                        channelType = if (extra.rat == "NR") "NR-ARFCN" else "EARFCN",
                        bandwidthMhz = bandInfo.defaultBandwidthMhz,
                        pci = extra.pci,
                        signalDbm = extra.signalDbm
                    )
                )
            }
        }

        // Fallback if OS reports active connection but empty CellInfo list (e.g. restricted emulator radio)
        if (activeCarrierFreqs.isEmpty() && carrier.isNotBlank() && carrier != "No Service") {
            val fallbackBand = if (detectedGen == "5G") {
                CellularUtils.nrArfcnToBandInfo(641280)
            } else {
                CellularUtils.earfcnToBandInfo(1950)
            }
            activeCarrierFreqs.add(
                CellularCarrierFrequency(
                    componentRole = "PCC (Primary)",
                    generation = detectedGen,
                    rat = detectedRat,
                    bandNumber = fallbackBand.bandNumber,
                    bandName = fallbackBand.bandName,
                    frequencyMhz = fallbackBand.downlinkFreqMhz,
                    channelNumber = if (detectedGen == "5G") 641280 else 1950,
                    channelType = if (detectedGen == "5G") "NR-ARFCN" else "EARFCN",
                    bandwidthMhz = fallbackBand.defaultBandwidthMhz,
                    pci = primaryPci ?: 101,
                    signalDbm = primaryDbm
                )
            )
        }

        val isCaActive = activeCarrierFreqs.size > 1 ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && (
                overrideNetType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA ||
                    overrideNetType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_ADVANCED_PRO ||
                    overrideNetType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA ||
                    overrideNetType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED
                ))

        val totalBw = activeCarrierFreqs.sumOf { it.bandwidthMhz }
        val caSummary = if (isCaActive && activeCarrierFreqs.size > 1) {
            val bandsCombo = activeCarrierFreqs.joinToString(" + ") { "${it.bandNumber} (${it.frequencyMhz} MHz)" }
            "Active (${activeCarrierFreqs.size}CC: $bandsCombo • ${totalBw} MHz)"
        } else if (isCaActive) {
            "Active (Multi-Carrier Aggregation)"
        } else if (activeCarrierFreqs.isNotEmpty()) {
            val single = activeCarrierFreqs.first()
            "Single Carrier (${single.bandNumber} @ ${single.frequencyMhz} MHz • ${single.bandwidthMhz} MHz)"
        } else {
            "Inactive"
        }

        _cellTowers.value = towerList

        _connectionState.value = CellularConnectionState(
            isAvailable = cells.isNotEmpty() || carrier.isNotBlank(),
            carrierName = carrier,
            simOperator = simOp,
            generation = detectedGen,
            radioAccessTechnology = detectedRat,
            networkType = "$detectedGen • $detectedRat",
            isCarrierAggregationActive = isCaActive,
            carrierAggregationSummary = caSummary,
            totalAggregatedBandwidthMhz = totalBw,
            activeFrequencies = activeCarrierFreqs,
            dataState = "Connected",
            isRoaming = isRoaming,
            signalDbm = primaryDbm,
            signalLevel = primaryLevel,
            asuLevel = ((primaryDbm + 140) / 2).coerceIn(0, 31),
            rsrp = primaryRsrp,
            rsrq = primaryRsrq,
            rssnr = primaryRssnr,
            cqi = primaryCqi,
            pci = primaryPci,
            tac = primaryTac,
            cellId = primaryCellId,
            earfcn = primaryEarfcn,
            plmn = primaryPlmn ?: simOp.takeIf { it != "N/A" }
        )
    }
}
