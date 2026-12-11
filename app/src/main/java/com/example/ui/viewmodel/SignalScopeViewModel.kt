package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SignalLogEntity
import com.example.data.model.BluetoothState
import com.example.data.model.CellularConnectionState
import com.example.data.model.GnssConnectionState
import com.example.data.model.SignalType
import com.example.data.model.WifiAccessPoint
import com.example.data.model.WifiBandDistribution
import com.example.data.model.WifiConnectionState
import com.example.data.repository.SignalRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class NavigationTab(val label: String) {
    DASHBOARD("Dashboard"),
    WIFI("Wi-Fi"),
    CELLULAR("Cellular"),
    GNSS("GNSS"),
    BLUETOOTH("Bluetooth"),
    HISTORY("History")
}

class SignalScopeViewModel(application: Application) : AndroidViewModel(application) {
    val repository = SignalRepository(application.applicationContext)

    private val _currentTab = MutableStateFlow(NavigationTab.DASHBOARD)
    val currentTab: StateFlow<NavigationTab> = _currentTab.asStateFlow()

    val isDemoMode: StateFlow<Boolean> = repository.isDemoMode
    val wifiConnection: StateFlow<WifiConnectionState> = repository.wifiConnection
    val wifiScanResults: StateFlow<List<WifiAccessPoint>> = repository.wifiScanResults
    val wifiBandDistribution: StateFlow<WifiBandDistribution> = repository.wifiBandDistribution
    val cellularState: StateFlow<CellularConnectionState> = repository.cellularState
    val cellTowers = repository.cellTowers
    val gnssState: StateFlow<GnssConnectionState> = repository.gnssState
    val bluetoothState: StateFlow<BluetoothState> = repository.bluetoothState

    // Wi-Fi Filters
    val wifiSearchQuery = MutableStateFlow("")
    val wifiBandFilter = MutableStateFlow("All") // "All", "2.4 GHz", "5 GHz", "6 GHz"

    val filteredWifiAccessPoints: StateFlow<List<WifiAccessPoint>> = combine(
        wifiScanResults,
        wifiSearchQuery,
        wifiBandFilter
    ) { aps, query, band ->
        aps.filter { ap ->
            (query.isBlank() ||
                ap.ssid.contains(query, ignoreCase = true) ||
                ap.bssid.contains(query, ignoreCase = true) ||
                ap.manufacturer.contains(query, ignoreCase = true) ||
                ap.channelWidth.contains(query, ignoreCase = true) ||
                (ap.rttProtocol?.contains(query, ignoreCase = true) == true) ||
                ap.advertisedCapabilities.any { it.contains(query, ignoreCase = true) }) &&
            (band == "All" || ap.band == band)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Bluetooth Filters
    val btSearchQuery = MutableStateFlow("")
    val btFilterWithBatteryOnly = MutableStateFlow(false)

    // History Log filters
    val historyFilterType = MutableStateFlow<SignalType?>(null)
    val historySearchQuery = MutableStateFlow("")

    val filteredLogs: StateFlow<List<SignalLogEntity>> = combine(
        repository.allLogs,
        historyFilterType,
        historySearchQuery
    ) { logs, filterType, query ->
        logs.filter { log ->
            (filterType == null || log.signalType == filterType.name) &&
            (query.isBlank() || log.identifier.contains(query, ignoreCase = true) ||
             log.secondaryId.contains(query, ignoreCase = true) ||
             log.details.contains(query, ignoreCase = true))
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Snackbars / Feedback events
    private val _userMessage = MutableSharedFlow<String>()
    val userMessage: SharedFlow<String> = _userMessage.asSharedFlow()

    init {
        repository.startAllTelemetry()
    }

    override fun onCleared() {
        super.onCleared()
        repository.stopAllTelemetry()
    }

    fun setTab(tab: NavigationTab) {
        _currentTab.value = tab
        when (tab) {
            NavigationTab.WIFI, NavigationTab.DASHBOARD -> {
                repository.wifiProvider.refreshCurrentConnection()
            }
            NavigationTab.GNSS -> {
                repository.gnssProvider.start()
            }
            NavigationTab.CELLULAR -> {
                repository.cellularProvider.refreshCellularInfo()
            }
            else -> {}
        }
    }

    fun toggleDemoMode() {
        repository.toggleDemoMode()
        val newState = repository.isDemoMode.value
        viewModelScope.launch {
            _userMessage.emit(if (newState) "Demo Telemetry Mode Enabled" else "Live Hardware Telemetry Enabled")
        }
    }

    fun triggerWifiScan() {
        val triggered = repository.triggerWifiScan()
        viewModelScope.launch {
            _userMessage.emit(if (triggered) "Wi-Fi scan initiated..." else "Wi-Fi scan throttled by OS")
        }
    }

    fun toggleBluetoothScan() {
        val current = bluetoothState.value.isScanning
        if (current) {
            repository.stopBluetoothScan()
            viewModelScope.launch { _userMessage.emit("Bluetooth scan stopped") }
        } else {
            val success = repository.triggerBluetoothScan()
            viewModelScope.launch {
                _userMessage.emit(if (success) "Scanning for BLE & Classic devices..." else "Bluetooth scan failed to start")
            }
        }
    }

    fun takeSnapshot() {
        viewModelScope.launch {
            repository.recordAllCurrentSignals()
            _userMessage.emit("Signals snapshot recorded to connection history")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearAllLogs()
            _userMessage.emit("Connection history cleared")
        }
    }

    fun deleteLog(id: Long) {
        viewModelScope.launch {
            repository.deleteLog(id)
            _userMessage.emit("Log entry removed")
        }
    }

    fun toggleGnssConstellation(constellation: com.example.data.model.GnssConstellation) {
        repository.toggleGnssConstellation(constellation)
        val isNowEnabled = constellation in repository.enabledGnssConstellations.value
        viewModelScope.launch {
            _userMessage.emit(
                if (isNowEnabled) "${constellation.displayName} enabled in analyzer + full tracking requested"
                else "${constellation.displayName} filtered from analyzer view"
            )
        }
    }

    fun enableAllGnssConstellations() {
        repository.setGnssConstellations(com.example.data.model.GnssConstellation.ALL_ENABLED_CONSTELLATIONS)
        viewModelScope.launch {
            _userMessage.emit("All 7 GNSS constellations enabled + XTRA ephemeris injected")
        }
    }

    fun resetDefaultGnssConstellations() {
        repository.setGnssConstellations(com.example.data.model.GnssConstellation.DEFAULT_ENABLED_CONSTELLATIONS)
        viewModelScope.launch {
            _userMessage.emit("Reset to default GNSS constellation filter (GLONASS & BeiDou off)")
        }
    }

    fun refreshGnssReceiver() {
        val injected = repository.refreshGnssReceiver()
        viewModelScope.launch {
            _userMessage.emit(
                if (injected) "GNSS receiver restarted + XTRA ephemeris & time assistance injected"
                else "GNSS receiver restarted (Verify Precise Location & GPS are enabled)"
            )
        }
    }

    fun coldStartGnssReceiver() {
        val reset = repository.coldStartGnssReceiver()
        viewModelScope.launch {
            _userMessage.emit(
                if (reset) "Qualcomm A-GPS Cold Reset (delete_aiding_data) + Fresh XTRA Ephemeris Injected"
                else "GNSS Cold Reset triggered (Verify Precise Location permission)"
            )
        }
    }

    fun setGnssFullTracking(enabled: Boolean) {
        repository.setGnssFullTracking(enabled)
        viewModelScope.launch {
            _userMessage.emit(
                if (enabled) "Hardware Full-Tracking Mode enabled (baseband duty-cycling off)"
                else "Hardware Full-Tracking Mode disabled (standard duty-cycling)"
            )
        }
    }

    fun setGnssDebugLogPaused(paused: Boolean) {
        repository.setGnssDebugLogPaused(paused)
    }

    fun clearGnssDebugLog() {
        repository.clearGnssDebugLog()
        viewModelScope.launch {
            _userMessage.emit("GnssStatus.Callback debug event log cleared")
        }
    }

    fun updateCellularCarrierConfig(
        feedbackMessage: String? = null,
        transform: (com.example.data.model.CellularCarrierConfig) -> com.example.data.model.CellularCarrierConfig
    ) {
        repository.updateCellularCarrierConfig(transform)
        if (feedbackMessage != null) {
            viewModelScope.launch {
                _userMessage.emit(feedbackMessage)
            }
        }
    }

    fun resetCellularCarrierConfig() {
        repository.resetCellularCarrierConfig()
        viewModelScope.launch {
            _userMessage.emit("Carrier & IMS provisioning reset to default")
        }
    }

    fun exportLogsToCsv(): String {
        val logs = filteredLogs.value
        val sb = StringBuilder()
        sb.append("Timestamp,SignalType,Identifier,SecondaryID,Metric,Unit,Status,Details\n")
        logs.forEach { log ->
            val cleanDetails = log.details.replace("\"", "\"\"")
            sb.append("${log.timestampMillis},${log.signalType},\"${log.identifier}\",\"${log.secondaryId}\",${log.signalMetric},${log.metricUnit},\"${log.statusLabel}\",\"$cleanDetails\"\n")
        }
        return sb.toString()
    }
}
