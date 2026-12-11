package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.kernel.KernelDiagnosticsSnapshot
import com.example.data.local.SignalLogEntity
import com.example.data.model.BluetoothState
import com.example.data.model.CellularCarrierConfig
import com.example.data.model.CellularConnectionState
import com.example.data.model.GnssConnectionState
import com.example.data.model.GnssConstellation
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
    val kernelDiagnostics: StateFlow<KernelDiagnosticsSnapshot> = repository.kernelDiagnostics

    // Kernel Inspector visibility
    private val _showKernelInspector = MutableStateFlow(false)
    val showKernelInspector: StateFlow<Boolean> = _showKernelInspector.asStateFlow()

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
                repository.refreshWifi()
            }
            NavigationTab.GNSS -> {
                repository.startOrRefreshGnssAgent()
            }
            NavigationTab.CELLULAR -> {
                repository.refreshCellular()
            }
            else -> {}
        }
    }

    fun openKernelInspector() {
        _showKernelInspector.value = true
    }

    fun closeKernelInspector() {
        _showKernelInspector.value = false
    }

    fun toggleKernelPaused() {
        val paused = repository.toggleKernelPaused()
        viewModelScope.launch {
            _userMessage.emit(if (paused) "Dominatus kernel paused (use Step +1 to inspect ticks)" else "Dominatus kernel resumed")
        }
    }

    fun stepKernelOnce() {
        repository.stepKernelOnce()
    }

    fun resyncAllAgents() {
        repository.resyncAllAgents()
        viewModelScope.launch {
            _userMessage.emit("Resync command queued for all 4 RF agents")
        }
    }

    fun clearKernelTransitions() {
        repository.clearKernelTransitions()
    }

    fun clearKernelFaults() {
        repository.clearKernelFaults()
    }

    fun toggleDemoMode() {
        repository.toggleDemoMode()
        val newState = repository.isDemoMode.value
        viewModelScope.launch {
            _userMessage.emit(if (newState) "Demo Simulation Sub-State Active" else "Live Hardware Telemetry Active")
        }
    }

    fun triggerWifiScan() {
        repository.triggerWifiScan()
        viewModelScope.launch {
            _userMessage.emit("WifiAgent pushed ActiveScan...")
        }
    }

    fun toggleBluetoothScan() {
        val current = bluetoothState.value.isScanning
        if (current) {
            repository.stopBluetoothScan()
            viewModelScope.launch { _userMessage.emit("BluetoothAgent popped ActiveDiscovery") }
        } else {
            repository.triggerBluetoothScan()
            viewModelScope.launch {
                _userMessage.emit("BluetoothAgent pushed ActiveDiscovery...")
            }
        }
    }

    fun takeSnapshot() {
        viewModelScope.launch {
            repository.recordAllCurrentSignals()
            _userMessage.emit("Blackboard snapshot recorded to connection history")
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

    fun toggleGnssConstellation(constellation: GnssConstellation) {
        repository.toggleGnssConstellation(constellation)
        val willBeEnabled = constellation !in repository.enabledGnssConstellations.value
        viewModelScope.launch {
            _userMessage.emit(
                if (willBeEnabled) "${constellation.displayName} enabled in analyzer + full tracking requested"
                else "${constellation.displayName} filtered from analyzer view"
            )
        }
    }

    fun enableAllGnssConstellations() {
        repository.setGnssConstellations(GnssConstellation.ALL_ENABLED_CONSTELLATIONS)
        viewModelScope.launch {
            _userMessage.emit("All 7 GNSS constellations enabled + XTRA ephemeris injected")
        }
    }

    fun resetDefaultGnssConstellations() {
        repository.setGnssConstellations(GnssConstellation.DEFAULT_ENABLED_CONSTELLATIONS)
        viewModelScope.launch {
            _userMessage.emit("Reset to default GNSS constellation filter (GLONASS & BeiDou off)")
        }
    }

    fun refreshGnssReceiver() {
        repository.refreshGnssReceiver()
        viewModelScope.launch {
            _userMessage.emit("GnssAgent pushed XtraRefresh + time assistance injection")
        }
    }

    fun coldStartGnssReceiver() {
        repository.coldStartGnssReceiver()
        viewModelScope.launch {
            _userMessage.emit("GnssAgent pushed ColdStartReset (delete_aiding_data + XTRA)")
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
        transform: (CellularCarrierConfig) -> CellularCarrierConfig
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
