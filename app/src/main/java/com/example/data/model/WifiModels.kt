package com.example.data.model

data class WifiConnectionState(
    val isConnected: Boolean = false,
    val ssid: String = "<Not Connected>",
    val bssid: String = "00:00:00:00:00:00",
    val manufacturer: String = "Unknown Vendor",
    val rssi: Int = -100, // dBm
    val snrDb: Int = 0, // Signal-to-Noise Ratio in dB
    val linkSpeedMbps: Int = 0,
    val rxLinkSpeedMbps: Int = 0,
    val txLinkSpeedMbps: Int = 0,
    val frequencyMhz: Int = 0,
    val centerFreqMhz: Int = 0,
    val channel: Int = 0,
    val band: String = "Unknown",
    val channelWidth: String = "20 MHz",
    val channelWidthMhz: Int = 20,
    val ipAddress: String = "0.0.0.0",
    val gateway: String = "0.0.0.0",
    val dns: String = "0.0.0.0",
    val wifiStandard: String = "Unknown", // 802.11be (Wi-Fi 7), 802.11ax (Wi-Fi 6/6E), etc.
    val securityProtocol: String = "Unknown",
    val encryption: String = "Unknown",
    val supportsRtt: Boolean = false,
    val rttProtocol: String = "Not Advertised",
    val advertisedCapabilities: List<String> = emptyList(),
    val signalLevel: Int = 0, // 0 to 4
    val signalQualityPercent: Int = 0, // 0 to 100%
    val isHidden: Boolean = false
) {
    val effectiveCenterFreqMhz: Int
        get() = if (channelWidthMhz > 20 && centerFreqMhz > 0) centerFreqMhz else frequencyMhz

    val startFreqMhz: Int
        get() = if (effectiveCenterFreqMhz > 0) effectiveCenterFreqMhz - (channelWidthMhz / 2) else 0

    val endFreqMhz: Int
        get() = if (effectiveCenterFreqMhz > 0) effectiveCenterFreqMhz + (channelWidthMhz / 2) else 0
}

data class WifiAccessPoint(
    val bssid: String,
    val ssid: String,
    val manufacturer: String,
    val rssi: Int,
    val frequencyMhz: Int,
    val centerFreqMhz: Int,
    val channel: Int,
    val band: String,
    val channelWidth: String,
    val channelWidthMhz: Int,
    val capabilities: String,
    val securityStandard: String, // e.g. "WPA3-SAE", "WPA2-PSK", "OWE", "Open"
    val encryptionStandard: String, // e.g. "CCMP (AES)", "TKIP", "GCMP-256"
    val wifiStandard: String, // e.g. "Wi-Fi 7 (802.11be)", "Wi-Fi 6E (802.11ax)"
    val supportsRtt: Boolean,
    val rttProtocol: String?, // e.g. "802.11mc FTM", "802.11az NTB + 802.11mc"
    val isPasspoint: Boolean = false,
    val advertisedCapabilities: List<String> = emptyList(),
    val wpsSupported: Boolean,
    val snrDb: Int,
    val estimatedDistanceMeters: Double,
    val timestampMillis: Long = System.currentTimeMillis()
) {
    val effectiveCenterFreqMhz: Int
        get() = if (channelWidthMhz > 20 && centerFreqMhz > 0) centerFreqMhz else frequencyMhz

    val startFreqMhz: Int
        get() = if (effectiveCenterFreqMhz > 0) effectiveCenterFreqMhz - (channelWidthMhz / 2) else 0

    val endFreqMhz: Int
        get() = if (effectiveCenterFreqMhz > 0) effectiveCenterFreqMhz + (channelWidthMhz / 2) else 0
}

data class WifiBandDistribution(
    val band24GhzCount: Int = 0,
    val band5GhzCount: Int = 0,
    val band6GhzCount: Int = 0,
    val channelCounts: Map<Int, Int> = emptyMap(),
    val mostCrowdedChannel: Int = 0,
    val recommendedChannel24Ghz: Int = 1,
    val recommendedChannel5Ghz: Int = 36,
    val recommendedChannel6Ghz: Int = 37
)

object WifiUtils {

    // Comprehensive IEEE OUI lookup table for Enterprise, Consumer, and ISP/Telecom OEM/ODM AP manufacturers
    private val ouiVendorMap: Map<String, String> = mapOf(
        // Sagemcom Broadband SAS (OEM/ODM)
        "00:19:70" to "Sagemcom Broadband",
        "00:1E:74" to "Sagemcom Broadband",
        "00:1F:9F" to "Sagemcom Broadband",
        "00:26:42" to "Sagemcom Broadband",
        "18:62:2C" to "Sagemcom Broadband",
        "24:95:04" to "Sagemcom Broadband",
        "2C:39:96" to "Sagemcom Broadband",
        "34:8A:AE" to "Sagemcom Broadband",
        "38:3B:C8" to "Sagemcom Broadband",
        "44:CE:7D" to "Sagemcom Broadband",
        "4C:17:EB" to "Sagemcom Broadband",
        "54:64:D9" to "Sagemcom Broadband",
        "60:35:C0" to "Sagemcom Broadband",
        "68:15:90" to "Sagemcom Broadband",
        "68:A3:78" to "Sagemcom Broadband",
        "78:94:B4" to "Sagemcom Broadband",
        "7C:03:4C" to "Sagemcom Broadband",
        "7C:03:D8" to "Sagemcom Broadband",
        "84:A1:D1" to "Sagemcom Broadband",
        "8C:97:EA" to "Sagemcom Broadband",
        "90:01:3B" to "Sagemcom Broadband",
        "98:0D:67" to "Sagemcom Broadband",
        "A0:1B:29" to "Sagemcom Broadband",
        "A8:4E:3F" to "Sagemcom Broadband",
        "B4:EE:B4" to "Sagemcom Broadband",
        "C8:91:F9" to "Sagemcom Broadband",
        "D0:84:B0" to "Sagemcom Broadband",
        "E4:9E:12" to "Sagemcom Broadband",
        "F0:82:61" to "Sagemcom Broadband",
        "F4:6B:EF" to "Sagemcom Broadband",
        "F4:CA:E5" to "Sagemcom Broadband",

        // Askey Computer Corp (OEM/ODM)
        "00:08:D3" to "Askey Computer",
        "00:0F:B5" to "Askey Computer",
        "00:11:E2" to "Askey Computer",
        "00:16:E3" to "Askey Computer",
        "00:1A:2B" to "Askey Computer",
        "00:24:8C" to "Askey Computer",
        "00:90:96" to "Askey Computer",
        "10:0D:7F" to "Askey Computer",
        "1C:B0:44" to "Askey Computer",
        "38:E1:AA" to "Askey Computer",
        "48:8D:36" to "Askey Computer",
        "54:27:1E" to "Askey Computer",
        "6C:14:6E" to "Askey Computer",
        "74:3E:2B" to "Askey Computer",
        "80:B6:86" to "Askey Computer",
        "88:71:B1" to "Askey Computer",
        "90:F6:52" to "Askey Computer",
        "9C:53:22" to "Askey Computer",
        "A8:6B:AD" to "Askey Computer",
        "B8:26:6C" to "Askey Computer",
        "B8:C7:4A" to "Askey Computer",
        "C8:D7:19" to "Askey Computer",
        "E0:60:66" to "Askey Computer",
        "E8:DF:70" to "Askey Computer",
        "F8:E9:03" to "Askey Computer",

        // Sercomm Corporation (OEM/ODM)
        "00:0E:38" to "Sercomm Corp.",
        "00:1C:DF" to "Sercomm Corp.",
        "00:22:3F" to "Sercomm Corp.",
        "00:26:5A" to "Sercomm Corp.",
        "04:75:03" to "Sercomm Corp.",
        "08:36:C9" to "Sercomm Corp.",
        "0C:80:63" to "Sercomm Corp.",
        "14:D6:4D" to "Sercomm Corp.",
        "1C:1B:68" to "Sercomm Corp.",
        "20:4E:7F" to "Sercomm Corp.",
        "2C:30:33" to "Sercomm Corp.",
        "34:4B:50" to "Sercomm Corp.",
        "40:B0:34" to "Sercomm Corp.",
        "4C:60:DE" to "Sercomm Corp.",
        "50:78:B3" to "Sercomm Corp.",
        "60:38:E0" to "Sercomm Corp.",
        "64:CD:02" to "Sercomm Corp.",
        "6C:B0:CE" to "Sercomm Corp.",
        "74:AC:B9" to "Sercomm Corp.",
        "78:8C:54" to "Sercomm Corp.",
        "84:26:15" to "Sercomm Corp.",
        "8C:04:FF" to "Sercomm Corp.",
        "94:4A:0C" to "Sercomm Corp.",
        "9C:C9:EB" to "Sercomm Corp.",
        "A0:63:91" to "Sercomm Corp.",
        "AC:22:05" to "Sercomm Corp.",
        "B4:A5:EF" to "Sercomm Corp.",
        "C8:63:FC" to "Sercomm Corp.",
        "D4:76:EA" to "Sercomm Corp.",
        "D8:6C:E9" to "Sercomm Corp.",
        "E8:37:7A" to "Sercomm Corp.",
        "E8:F1:B0" to "Sercomm Corp.",
        "F0:2F:74" to "Sercomm Corp.",
        "FC:94:E3" to "Sercomm Corp.",

        // HUMAX Co., Ltd. (OEM/ODM)
        "00:03:78" to "HUMAX Co., Ltd.",
        "00:0E:9B" to "HUMAX Co., Ltd.",
        "00:25:AE" to "HUMAX Co., Ltd.",
        "00:27:0E" to "HUMAX Co., Ltd.",
        "08:EB:74" to "HUMAX Co., Ltd.",
        "10:A3:B8" to "HUMAX Co., Ltd.",
        "28:16:2E" to "HUMAX Co., Ltd.",
        "2C:08:8C" to "HUMAX Co., Ltd.",
        "38:68:93" to "HUMAX Co., Ltd.",
        "40:8B:07" to "HUMAX Co., Ltd.",
        "48:D3:43" to "HUMAX Co., Ltd.",
        "54:67:51" to "HUMAX Co., Ltd.",
        "5C:F9:FD" to "HUMAX Co., Ltd.",
        "64:5D:86" to "HUMAX Co., Ltd.",
        "68:FF:7B" to "HUMAX Co., Ltd.",
        "74:54:7D" to "HUMAX Co., Ltd.",
        "84:9C:A6" to "HUMAX Co., Ltd.",
        "8C:59:73" to "HUMAX Co., Ltd.",
        "90:9D:7D" to "HUMAX Co., Ltd.",
        "AC:E2:D3" to "HUMAX Co., Ltd.",
        "B8:16:19" to "HUMAX Co., Ltd.",
        "C0:05:C2" to "HUMAX Co., Ltd.",
        "D4:6E:5C" to "HUMAX Co., Ltd.",
        "DC:71:44" to "HUMAX Co., Ltd.",
        "E4:48:C7" to "HUMAX Co., Ltd.",
        "EC:13:B2" to "HUMAX Co., Ltd.",
        "F4:0E:83" to "HUMAX Co., Ltd.",

        // CIG (Cambridge Industries Group - OEM/ODM ONT/Gateways)
        "00:24:73" to "CIG (Cambridge Ind.)",
        "18:4E:94" to "CIG (Cambridge Ind.)",
        "20:89:86" to "CIG (Cambridge Ind.)",
        "38:17:66" to "CIG (Cambridge Ind.)",
        "4C:9E:80" to "CIG (Cambridge Ind.)",
        "58:2F:F7" to "CIG (Cambridge Ind.)",
        "5C:A4:8A" to "CIG (Cambridge Ind.)",
        "6C:72:20" to "CIG (Cambridge Ind.)",
        "70:54:F5" to "CIG (Cambridge Ind.)",
        "84:74:2A" to "CIG (Cambridge Ind.)",
        "98:35:ED" to "CIG (Cambridge Ind.)",
        "A8:5A:F3" to "CIG (Cambridge Ind.)",
        "B4:4B:D6" to "CIG (Cambridge Ind.)",
        "C4:39:3A" to "CIG (Cambridge Ind.)",
        "D4:35:1D" to "CIG (Cambridge Ind.)",
        "E8:5A:D1" to "CIG (Cambridge Ind.)",
        "F4:8C:EB" to "CIG (Cambridge Ind.)",

        // Actiontec Electronics (OEM/ODM)
        "00:0F:B3" to "Actiontec Electronics",
        "00:15:05" to "Actiontec Electronics",
        "00:18:01" to "Actiontec Electronics",
        "00:1E:A7" to "Actiontec Electronics",
        "00:1F:90" to "Actiontec Electronics",
        "00:20:E0" to "Actiontec Electronics",
        "00:24:7B" to "Actiontec Electronics",
        "00:26:62" to "Actiontec Electronics",
        "00:26:B8" to "Actiontec Electronics",
        "10:5F:06" to "Actiontec Electronics",
        "18:1B:EB" to "Actiontec Electronics",
        "20:76:00" to "Actiontec Electronics",
        "40:8A:9A" to "Actiontec Electronics",
        "4C:8B:30" to "Actiontec Electronics",
        "5C:E3:0E" to "Actiontec Electronics",
        "70:F1:96" to "Actiontec Electronics",
        "9C:1E:95" to "Actiontec Electronics",
        "A8:39:44" to "Actiontec Electronics",
        "E8:6D:52" to "Actiontec Electronics",
        "F8:E4:FB" to "Actiontec Electronics",

        // Zyxel Communications / MitraStar (Unizyx)
        "00:13:49" to "Zyxel Communications",
        "00:19:CB" to "Zyxel Communications",
        "00:1F:A4" to "Zyxel Communications",
        "00:23:F8" to "Zyxel Communications",
        "00:A0:C5" to "Zyxel Communications",
        "08:26:97" to "Zyxel Communications",
        "08:3E:5D" to "MitraStar (Zyxel ODM)",
        "10:7B:EF" to "Zyxel Communications",
        "14:ED:BB" to "Zyxel Communications",
        "1C:74:0D" to "Zyxel Communications",
        "28:28:5D" to "Zyxel Communications",
        "30:D3:2D" to "MitraStar (Zyxel ODM)",
        "34:E7:0B" to "Zyxel Communications",
        "40:4A:03" to "Zyxel Communications",
        "4C:9E:FF" to "Zyxel Communications",
        "50:67:F0" to "Zyxel Communications",
        "54:A6:19" to "MitraStar (Zyxel ODM)",
        "58:8B:F3" to "Zyxel Communications",
        "5C:6A:80" to "Zyxel Communications",
        "60:31:97" to "Zyxel Communications",
        "74:3A:EF" to "MitraStar (Zyxel ODM)",
        "74:DA:88" to "Zyxel Communications",
        "84:AA:9C" to "Zyxel Communications",
        "90:EF:68" to "Zyxel Communications",
        "94:6A:B0" to "MitraStar (Zyxel ODM)",
        "98:0D:51" to "Zyxel Communications",
        "A0:E4:CB" to "Zyxel Communications",
        "B0:B2:DC" to "Zyxel Communications",
        "B8:EC:A3" to "Zyxel Communications",
        "C4:71:54" to "MitraStar (Zyxel ODM)",
        "C8:6C:87" to "Zyxel Communications",
        "D8:EC:E5" to "Zyxel Communications",
        "E4:18:6B" to "Zyxel Communications",
        "E4:6F:13" to "MitraStar (Zyxel ODM)",
        "EC:43:F6" to "Zyxel Communications",
        "F8:F5:32" to "Zyxel Communications",
        "FC:F5:28" to "Zyxel Communications",

        // Nokia / Alcatel-Lucent (Fiber ONT & Beacon Gateways)
        "00:0F:BB" to "Nokia (Alcatel-Lucent)",
        "00:17:CC" to "Nokia (Alcatel-Lucent)",
        "00:19:4F" to "Nokia Solutions",
        "00:1E:5A" to "Nokia Solutions",
        "00:21:05" to "Nokia (Alcatel-Lucent)",
        "00:25:BA" to "Nokia (Alcatel-Lucent)",
        "08:62:66" to "Nokia Solutions",
        "0C:7C:28" to "Nokia Solutions",
        "14:60:80" to "Nokia Solutions",
        "18:80:F5" to "Nokia (Alcatel-Lucent)",
        "24:21:24" to "Nokia Solutions",
        "2C:21:72" to "Nokia Solutions",
        "38:52:47" to "Nokia Solutions",
        "40:6A:8E" to "Nokia Solutions",
        "48:4A:E9" to "Nokia Solutions",
        "54:92:BE" to "Nokia Solutions",
        "68:54:FD" to "Nokia Solutions",
        "70:F3:5A" to "Nokia Solutions",
        "7C:89:56" to "Nokia Solutions",
        "88:A2:5E" to "Nokia Solutions",
        "90:67:1C" to "Nokia Solutions",
        "9C:71:3A" to "Nokia Solutions",
        "A8:6A:BB" to "Nokia Solutions",
        "B4:47:5E" to "Nokia Solutions",
        "C0:3C:04" to "Nokia Solutions",
        "D4:6A:6A" to "Nokia Solutions",
        "E0:37:17" to "Nokia Solutions",
        "EC:3E:F7" to "Nokia Solutions",
        "F8:4D:FC" to "Nokia Solutions",

        // Arcadyan Technology (OEM/ODM)
        "00:12:BF" to "Arcadyan Technology",
        "00:1A:2A" to "Arcadyan Technology",
        "00:23:08" to "Arcadyan Technology",
        "00:26:4D" to "Arcadyan Technology",
        "18:83:BF" to "Arcadyan Technology",
        "34:31:C4" to "Arcadyan Technology",
        "4C:09:D4" to "Arcadyan Technology",
        "74:31:70" to "Arcadyan Technology",
        "7C:FF:4D" to "Arcadyan Technology",
        "88:03:55" to "Arcadyan Technology",
        "9C:80:DF" to "Arcadyan Technology",
        "CC:CE:1E" to "Arcadyan Technology",
        "E4:75:1E" to "Arcadyan Technology",
        "F0:AF:85" to "Arcadyan Technology",

        // Technicolor / Vantiva (OEM/ODM)
        "00:14:7F" to "Technicolor (Vantiva)",
        "00:1D:68" to "Technicolor (Vantiva)",
        "00:24:17" to "Technicolor (Vantiva)",
        "00:26:44" to "Technicolor (Vantiva)",
        "10:13:31" to "Technicolor (Vantiva)",
        "18:35:D1" to "Technicolor (Vantiva)",
        "28:B3:71" to "Technicolor (Vantiva)",
        "30:91:8F" to "Technicolor (Vantiva)",
        "44:32:C8" to "Technicolor (Vantiva)",
        "58:23:8C" to "Technicolor (Vantiva)",
        "78:DD:12" to "Technicolor (Vantiva)",
        "9C:97:26" to "Technicolor (Vantiva)",
        "A4:B1:E9" to "Technicolor (Vantiva)",
        "C4:EA:1D" to "Technicolor (Vantiva)",
        "E0:88:5D" to "Technicolor (Vantiva)",

        // Arris / CommScope (OEM/ODM)
        "00:15:9A" to "ARRIS / CommScope",
        "00:1D:CE" to "ARRIS / CommScope",
        "00:22:10" to "ARRIS / CommScope",
        "00:25:F1" to "ARRIS / CommScope",
        "14:C0:3E" to "ARRIS / CommScope",
        "20:3D:66" to "ARRIS / CommScope",
        "38:C8:5C" to "ARRIS / CommScope",
        "48:00:33" to "ARRIS / CommScope",
        "5C:57:1A" to "ARRIS / CommScope",
        "68:EE:96" to "ARRIS / CommScope",
        "78:23:AE" to "ARRIS / CommScope",
        "84:61:A0" to "ARRIS / CommScope",
        "90:C7:92" to "ARRIS / CommScope",
        "A8:97:CD" to "ARRIS / CommScope",
        "C0:C5:20" to "ARRIS / CommScope",
        "D4:04:CD" to "ARRIS / CommScope",
        "F8:ED:A5" to "ARRIS / CommScope",

        // Calix, Gemtek, Compal, Ubee, Hitron, ZTE, FiberHome, AVM (FRITZ!Box)
        "00:02:35" to "Calix Inc.",
        "00:06:31" to "Calix Inc.",
        "24:76:7D" to "Calix Inc.",
        "48:77:46" to "Calix Inc.",
        "84:D4:7E" to "Calix Inc.",
        "B8:94:E7" to "Calix Inc.",
        "00:03:7A" to "Gemtek Technology",
        "00:14:A5" to "Gemtek Technology",
        "00:19:7D" to "Gemtek Technology",
        "00:22:75" to "Gemtek Technology",
        "00:26:82" to "Gemtek Technology",
        "1C:49:7B" to "Gemtek Technology",
        "94:6A:77" to "Gemtek Technology",
        "00:16:D3" to "Compal Broadband",
        "00:23:BE" to "Compal Broadband",
        "14:5B:D1" to "Compal Broadband",
        "38:43:7D" to "Compal Broadband",
        "5C:35:3B" to "Compal Broadband",
        "68:8F:84" to "Compal Broadband",
        "90:5C:44" to "Compal Broadband",
        "00:1A:92" to "Ubee Interactive",
        "00:22:68" to "Ubee Interactive",
        "00:25:2E" to "Ubee Interactive",
        "10:56:11" to "Ubee Interactive",
        "64:ED:57" to "Ubee Interactive",
        "70:85:C6" to "Ubee Interactive",
        "90:6E:BB" to "Ubee Interactive",
        "C0:3E:0F" to "Ubee Interactive",
        "00:05:CA" to "Hitron Technologies",
        "00:26:5B" to "Hitron Technologies",
        "10:78:5B" to "Hitron Technologies",
        "20:E5:64" to "Hitron Technologies",
        "68:B6:FC" to "Hitron Technologies",
        "94:87:7C" to "Hitron Technologies",
        "BC:14:01" to "Hitron Technologies",
        "EC:A9:40" to "Hitron Technologies",
        "00:19:C6" to "ZTE Corporation",
        "00:1E:73" to "ZTE Corporation",
        "00:22:93" to "ZTE Corporation",
        "00:25:12" to "ZTE Corporation",
        "00:26:ED" to "ZTE Corporation",
        "14:3E:60" to "ZTE Corporation",
        "48:28:2F" to "ZTE Corporation",
        "54:22:F8" to "ZTE Corporation",
        "6C:8B:2F" to "ZTE Corporation",
        "78:96:82" to "ZTE Corporation",
        "8C:68:C8" to "ZTE Corporation",
        "9C:D2:4B" to "ZTE Corporation",
        "B4:98:42" to "ZTE Corporation",
        "CC:7B:35" to "ZTE Corporation",
        "E0:C3:F3" to "ZTE Corporation",
        "F8:DF:A8" to "ZTE Corporation",
        "00:0A:C2" to "FiberHome Telecom",
        "04:8D:38" to "FiberHome Telecom",
        "18:69:D8" to "FiberHome Telecom",
        "2C:57:41" to "FiberHome Telecom",
        "4C:1F:CC" to "FiberHome Telecom",
        "70:7B:E8" to "FiberHome Telecom",
        "98:F5:37" to "FiberHome Telecom",
        "C8:50:CE" to "FiberHome Telecom",
        "EC:82:63" to "FiberHome Telecom",
        "00:04:0E" to "AVM GmbH (FRITZ!Box)",
        "00:15:0C" to "AVM GmbH (FRITZ!Box)",
        "00:1C:4A" to "AVM GmbH (FRITZ!Box)",
        "00:24:FE" to "AVM GmbH (FRITZ!Box)",
        "08:96:D7" to "AVM GmbH (FRITZ!Box)",
        "24:65:11" to "AVM GmbH (FRITZ!Box)",
        "38:10:D5" to "AVM GmbH (FRITZ!Box)",
        "44:4E:6D" to "AVM GmbH (FRITZ!Box)",
        "5C:49:79" to "AVM GmbH (FRITZ!Box)",
        "9C:C7:A6" to "AVM GmbH (FRITZ!Box)",
        "B0:F2:08" to "AVM GmbH (FRITZ!Box)",
        "C8:0E:14" to "AVM GmbH (FRITZ!Box)",
        "DC:39:6F" to "AVM GmbH (FRITZ!Box)",
        "E0:28:6D" to "AVM GmbH (FRITZ!Box)",
        "F0:B0:14" to "AVM GmbH (FRITZ!Box)",

        // Ubiquiti Networks
        "00:15:6D" to "Ubiquiti Inc.",
        "00:27:22" to "Ubiquiti Inc.",
        "04:18:D6" to "Ubiquiti Inc.",
        "18:E8:29" to "Ubiquiti Inc.",
        "24:5A:4C" to "Ubiquiti Inc.",
        "44:D9:E7" to "Ubiquiti Inc.",
        "68:D7:9A" to "Ubiquiti Inc.",
        "74:83:C2" to "Ubiquiti Inc.",
        "78:8A:20" to "Ubiquiti Inc.",
        "80:2A:A8" to "Ubiquiti Inc.",
        "B4:FB:E4" to "Ubiquiti Inc.",
        "DC:9F:DB" to "Ubiquiti Inc.",
        "E0:63:DA" to "Ubiquiti Inc.",
        "F0:9F:C2" to "Ubiquiti Inc.",
        "FC:EC:DA" to "Ubiquiti Inc.",
        // Cisco / Meraki
        "00:18:0A" to "Cisco Meraki",
        "00:1B:54" to "Cisco Systems",
        "00:24:14" to "Cisco Systems",
        "3C:52:A1" to "Cisco Meraki",
        "58:AC:78" to "Cisco Systems",
        "88:15:44" to "Cisco Meraki",
        "AC:17:C8" to "Cisco Meraki",
        "E0:55:3D" to "Cisco Meraki",
        "E0:CB:BC" to "Cisco Meraki",
        // Aruba / Hewlett Packard Enterprise
        "00:0B:86" to "Aruba (HPE)",
        "00:1A:1E" to "Aruba (HPE)",
        "00:24:6C" to "Aruba (HPE)",
        "18:64:72" to "Aruba (HPE)",
        "20:4C:03" to "Aruba (HPE)",
        "24:DE:C6" to "Aruba (HPE)",
        "6C:F3:7F" to "Aruba (HPE)",
        "94:B4:0F" to "Aruba (HPE)",
        "A4:2B:B0" to "Aruba (HPE)",
        "D8:C7:C8" to "Aruba (HPE)",
        // Ruckus Wireless / CommScope
        "00:13:92" to "Ruckus Wireless",
        "00:25:C4" to "Ruckus Wireless",
        "2C:C5:D3" to "Ruckus Wireless",
        "50:A7:33" to "Ruckus Wireless",
        "74:91:1A" to "Ruckus Wireless",
        "C4:10:8A" to "Ruckus Wireless",
        // ASUS (ASUSTek Computer)
        "00:0C:6E" to "ASUSTek Computer",
        "00:1E:8C" to "ASUSTek Computer",
        "04:92:26" to "ASUSTek Computer",
        "04:D4:C4" to "ASUSTek Computer",
        "10:DA:43" to "ASUSTek Computer",
        "1C:87:2C" to "ASUSTek Computer",
        "2C:56:DC" to "ASUSTek Computer",
        "38:D5:47" to "ASUSTek Computer",
        "50:46:5D" to "ASUSTek Computer",
        "AC:9E:17" to "ASUSTek Computer",
        "F0:79:59" to "ASUSTek Computer",
        // Netgear
        "00:09:5B" to "Netgear Inc.",
        "00:14:6C" to "Netgear Inc.",
        "00:1E:2A" to "Netgear Inc.",
        "10:0C:6B" to "Netgear Inc.",
        "20:E5:2A" to "Netgear Inc.",
        "28:C6:8E" to "Netgear Inc.",
        "44:A5:6E" to "Netgear Inc.",
        "84:1B:5E" to "Netgear Inc.",
        "9C:3D:CF" to "Netgear Inc.",
        "A0:40:A0" to "Netgear Inc.",
        "BC:0F:2B" to "Netgear Inc.",
        "C0:3F:0E" to "Netgear Inc.",
        "E0:46:9A" to "Netgear Inc.",
        // TP-Link
        "00:27:19" to "TP-Link Systems",
        "14:CC:20" to "TP-Link Systems",
        "18:A6:F7" to "TP-Link Systems",
        "30:B5:C2" to "TP-Link Systems",
        "50:C7:BF" to "TP-Link Systems",
        "50:D4:F7" to "TP-Link Systems",
        "60:E3:27" to "TP-Link Systems",
        "84:16:F9" to "TP-Link Systems",
        "98:DE:D0" to "TP-Link Systems",
        "B0:4E:26" to "TP-Link Systems",
        "C0:25:E9" to "TP-Link Systems",
        "E8:48:B8" to "TP-Link Systems",
        "F4:F2:6D" to "TP-Link Systems",
        // Google / Nest WiFi
        "00:1A:11" to "Google LLC",
        "3C:5A:B4" to "Google LLC",
        "54:60:09" to "Google LLC",
        "70:3A:CB" to "Google LLC",
        "D4:F5:47" to "Google LLC",
        "F4:F5:D8" to "Google LLC",
        "F8:8F:CA" to "Google LLC",
        // Apple / AirPort / iOS Hotspot
        "00:03:93" to "Apple Inc.",
        "00:17:F2" to "Apple Inc.",
        "00:25:00" to "Apple Inc.",
        "28:CF:E9" to "Apple Inc.",
        "40:CB:C0" to "Apple Inc.",
        "78:28:CA" to "Apple Inc.",
        "A4:83:E7" to "Apple Inc.",
        "BC:52:B7" to "Apple Inc.",
        "F0:18:98" to "Apple Inc.",
        // Eero
        "50:0A:D6" to "eero LLC",
        "68:9E:29" to "eero LLC",
        "74:AD:B7" to "eero LLC",
        "FC:3F:DB" to "eero LLC",
        // Linksys / Belkin
        "00:06:25" to "Linksys",
        "00:14:BF" to "Linksys",
        "00:18:F8" to "Linksys",
        "14:91:82" to "Belkin / Linksys",
        "94:10:3E" to "Belkin / Linksys",
        "C0:56:27" to "Belkin / Linksys",
        // Juniper / Mist Systems
        "2C:6B:F5" to "Juniper / Mist",
        "5C:5B:35" to "Mist Systems",
        "A8:53:7D" to "Mist Systems",
        "D4:20:B0" to "Mist Systems",
        // MikroTik
        "00:0C:42" to "MikroTik",
        "18:FD:74" to "MikroTik",
        "2C:C8:1B" to "MikroTik",
        "4C:5E:0C" to "MikroTik",
        "64:D1:54" to "MikroTik",
        "CC:2D:E0" to "MikroTik",
        "E4:8D:8C" to "MikroTik",
        // Fortinet
        "00:09:0F" to "Fortinet Inc.",
        "70:4C:A5" to "Fortinet Inc.",
        "90:6C:AC" to "Fortinet Inc.",
        // Chipset & Embedded Vendors (Realtek, Intel, Qualcomm, Broadcom, MediaTek, Espressif)
        "00:E0:4C" to "Realtek Semiconductor",
        "00:13:E8" to "Intel Corporate",
        "34:13:E8" to "Intel Corporate",
        "8C:8D:28" to "Intel Corporate",
        "00:03:7F" to "Qualcomm Atheros",
        "64:CC:2E" to "Qualcomm / Tesla",
        "8C:FD:F0" to "Qualcomm Inc.",
        "00:10:18" to "Broadcom Inc.",
        "00:90:4C" to "Broadcom (Epigram)",
        "00:0C:E7" to "MediaTek Inc.",
        "24:0A:C4" to "Espressif Inc.",
        "30:AE:A4" to "Espressif Inc.",
        "84:F3:EB" to "Espressif Inc.",
        "A4:CF:12" to "Espressif Inc.",
        // Huawei, Xiaomi, D-Link, Samsung
        "00:E0:FC" to "Huawei Technologies",
        "48:8E:EF" to "Huawei Technologies",
        "28:6C:07" to "Xiaomi Communications",
        "64:09:80" to "Xiaomi Communications",
        "00:05:5D" to "D-Link Corporation",
        "1C:7E:E5" to "D-Link Corporation",
        "00:16:32" to "Samsung Electronics",
        "50:01:BB" to "Samsung Electronics",
        // Android Emulator / Virtual Wifi
        "00:13:10" to "Cisco-Linksys (Virtual)",
        "02:15:B2" to "Android Virtual Wi-Fi"
    )

    fun resolveManufacturerFromBssid(bssid: String?): String {
        if (bssid.isNullOrBlank() || bssid == "00:00:00:00:00:00" || bssid == "02:00:00:00:00:00") {
            return "Unknown Vendor"
        }
        val clean = bssid.trim().uppercase().replace("-", ":")
        val parts = clean.split(":")
        if (parts.size < 3) return "Unknown Vendor"

        val oui = "${parts[0].padStart(2, '0')}:${parts[1].padStart(2, '0')}:${parts[2].padStart(2, '0')}"
        ouiVendorMap[oui]?.let { return it }

        // Check if Locally Administered Address (LAA) bit is set (bit 1 of first octet)
        val firstOctet = parts[0].toIntOrNull(16) ?: 0
        return if ((firstOctet and 0x02) != 0) {
            "Randomized / Virtual OUI ($oui)"
        } else {
            "IEEE OUI ($oui)"
        }
    }

    fun frequencyToChannel(freqMhz: Int): Int {
        return when {
            freqMhz == 2484 -> 14
            freqMhz in 2412..2472 -> (freqMhz - 2412) / 5 + 1
            freqMhz in 5170..5885 -> (freqMhz - 5000) / 5
            freqMhz == 5935 -> 2
            freqMhz in 5955..7115 -> (freqMhz - 5950) / 5 // IEEE 802.11ax/be 6 GHz channels (1..233)
            freqMhz in 5925..7125 -> ((freqMhz - 5950) / 5).coerceAtLeast(1)
            else -> 0
        }
    }

    fun channelToFrequencyMhz(channel: Int, band: String): Int {
        return when (band) {
            "2.4 GHz" -> if (channel == 14) 2484 else 2407 + (channel * 5)
            "5 GHz" -> 5000 + (channel * 5)
            "6 GHz" -> if (channel == 2) 5935 else 5950 + (channel * 5)
            else -> 0
        }
    }

    /**
     * Returns the exact IEEE 802.11 start and stop frequencies (in MHz) for a given channel/center frequency and bandwidth.
     */
    fun channelSpanMhz(centerFreqMhz: Int, widthMhz: Int = 20): Pair<Int, Int> {
        val half = (widthMhz.coerceAtLeast(20)) / 2
        return (centerFreqMhz - half) to (centerFreqMhz + half)
    }

    fun frequencyToBand(freqMhz: Int): String {
        return when {
            freqMhz in 2400..2499 -> "2.4 GHz"
            freqMhz in 5000..5900 -> "5 GHz"
            freqMhz in 5925..7200 -> "6 GHz"
            else -> "Unknown"
        }
    }

    fun calculateSnr(rssiDbm: Int, noiseFloorDbm: Int = -95): Int {
        val snr = rssiDbm - noiseFloorDbm
        return snr.coerceIn(0, 60)
    }

    fun estimateDistance(rssiDbm: Int, freqMhz: Int): Double {
        // Log-distance path loss model: distance = 10 ^ ((27.55 - (20 * log10(f)) + abs(rssi)) / 20)
        return try {
            val exp = (27.55 - (20 * kotlin.math.log10(freqMhz.toDouble().coerceAtLeast(2400.0))) + kotlin.math.abs(rssiDbm)) / 20.0
            val dist = Math.pow(10.0, exp)
            (kotlin.math.round(dist * 10) / 10.0).coerceIn(0.1, 999.0)
        } catch (_: Exception) {
            1.0
        }
    }

    fun parseSecurityProtocol(capabilities: String): String {
        val caps = capabilities.uppercase()
        return when {
            caps.contains("WPA3-SAE") || caps.contains("SAE") -> "WPA3-Personal (SAE)"
            caps.contains("WPA3-ENTERPRISE") || (caps.contains("WPA3") && caps.contains("EAP")) -> "WPA3-Enterprise"
            caps.contains("OWE") -> "OWE (Enhanced Open)"
            caps.contains("WPA2-PSK") || caps.contains("RSN-PSK") -> "WPA2-Personal (PSK)"
            caps.contains("WPA2-ENTERPRISE") || (caps.contains("RSN") && caps.contains("EAP")) -> "WPA2-Enterprise"
            caps.contains("WPA-PSK") -> "WPA-Personal (PSK)"
            caps.contains("WEP") -> "WEP (Legacy/Insecure)"
            caps.contains("PSK") -> "WPA/WPA2-PSK"
            !caps.contains("WPA") && !caps.contains("WEP") -> "Open / None"
            else -> "Secured (${caps.take(15)})"
        }
    }

    fun parseEncryptionStandard(capabilities: String): String {
        val caps = capabilities.uppercase()
        val ciphers = mutableListOf<String>()
        if (caps.contains("CCMP-256") || caps.contains("GCMP-256")) ciphers.add("GCMP-256")
        else if (caps.contains("GCMP")) ciphers.add("GCMP-128")
        else if (caps.contains("CCMP")) ciphers.add("CCMP (AES)")
        if (caps.contains("TKIP")) ciphers.add("TKIP")
        if (caps.contains("WEP")) ciphers.add("WEP-40/104")
        return if (ciphers.isEmpty()) {
            if (caps.contains("WPA") || caps.contains("RSN")) "AES" else "None"
        } else {
            ciphers.joinToString(" + ")
        }
    }

    /**
     * Parses advertised AP capabilities from the ScanResult capability string, flags, and IEs.
     */
    fun parseAdvertisedCapabilities(
        capabilities: String,
        is80211mcResponder: Boolean = false,
        is80211azResponder: Boolean = false,
        isPasspoint: Boolean = false,
        has11kRrm: Boolean = false,
        has11vBtm: Boolean = false,
        has11rFt: Boolean = false,
        hasMlo: Boolean = false,
        hasTwt: Boolean = false
    ): List<String> {
        val caps = capabilities.uppercase()
        val list = mutableListOf<String>()

        // RTT / Ranging capabilities
        val mc = is80211mcResponder || caps.contains("802.11MC") || caps.contains("FTM") || caps.contains("RTT")
        val az = is80211azResponder || caps.contains("802.11AZ") || caps.contains("NTB")
        if (az) list.add("802.11az RTT (NTB)")
        if (mc) list.add("802.11mc RTT (FTM)")

        // Fast Roaming / Mesh / Radio Management (802.11k/v/r)
        if (has11rFt || caps.contains("FT-") || caps.contains("[FT]")) list.add("802.11r (Fast Roaming)")
        if (has11kRrm || caps.contains("RRM") || caps.contains("11K")) list.add("802.11k (RRM)")
        if (has11vBtm || caps.contains("BTM") || caps.contains("11V")) list.add("802.11v (BSS Trans)")

        // Protected Management Frames (802.11w)
        if (caps.contains("MFPR")) list.add("PMF Required (802.11w)")
        else if (caps.contains("MFPC") || caps.contains("SAE") || caps.contains("OWE")) list.add("PMF Capable (802.11w)")

        // Passpoint / Hotspot 2.0
        if (isPasspoint || caps.contains("PASSPOINT") || caps.contains("HS20")) list.add("Passpoint (HS2.0)")

        // Multi-Link Operation & Target Wake Time
        if (hasMlo || caps.contains("MLO") || caps.contains("EHT")) list.add("MLO (Multi-Link)")
        if (hasTwt || caps.contains("TWT")) list.add("TWT (Power Save)")

        // WPS / ESS / IBSS
        if (caps.contains("WPS")) list.add("WPS")
        if (caps.contains("TDLS")) list.add("TDLS")
        if (caps.contains("ESS")) list.add("ESS")
        else if (caps.contains("IBSS")) list.add("IBSS (Ad-Hoc)")

        return list.distinct()
    }

    fun formatRttProtocol(
        capabilities: String,
        is80211mcResponder: Boolean = false,
        is80211azResponder: Boolean = false
    ): Pair<Boolean, String?> {
        val caps = capabilities.uppercase()
        val mc = is80211mcResponder || caps.contains("802.11MC") || caps.contains("FTM") || caps.contains("RTT")
        val az = is80211azResponder || caps.contains("802.11AZ") || caps.contains("NTB")
        return when {
            az && mc -> true to "802.11az NTB + 802.11mc FTM"
            az -> true to "802.11az Next-Gen RTT"
            mc -> true to "802.11mc Fine Timing (FTM)"
            else -> false to null
        }
    }

    fun shortGenerationLabel(wifiStandard: String): String {
        val u = wifiStandard.uppercase()
        return when {
            u.contains("WI-FI 7") || u.contains("802.11BE") -> "Wi-Fi 7"
            u.contains("WI-FI 6E") -> "Wi-Fi 6E"
            u.contains("WI-FI 6") || u.contains("802.11AX") -> "Wi-Fi 6"
            u.contains("WI-FI 5") || u.contains("802.11AC") -> "Wi-Fi 5"
            u.contains("WI-FI 4") || u.contains("802.11N") -> "Wi-Fi 4"
            else -> wifiStandard.substringBefore(" (").ifEmpty { "802.11" }
        }
    }

    fun explainCapability(capability: String): String {
        val c = capability.uppercase()
        return when {
            c.contains("802.11AZ") -> "Next-Gen sub-meter indoor distance ranging (802.11az NTB)"
            c.contains("802.11MC") || c.contains("FTM") -> "Fine Timing Measurement indoor positioning (1–2m accuracy)"
            c.contains("802.11R") || c.contains("FAST ROAM") -> "Seamless fast handoff (<50ms) between mesh/enterprise APs"
            c.contains("802.11K") || c.contains("RRM") -> "Neighbor AP reports help your phone find the best node faster"
            c.contains("802.11V") || c.contains("BTM") || c.contains("BSS") -> "Band & mesh steering guides your phone away from congested radios"
            c.contains("MLO") || c.contains("MULTI-LINK") -> "Wi-Fi 7 Multi-Link aggregates 2.4/5/6 GHz bands simultaneously"
            c.contains("TWT") -> "Target Wake Time schedules radio sleep to save phone battery"
            c.contains("PMF") || c.contains("802.11W") -> "Encrypts management frames to block Wi-Fi deauthentication attacks"
            c.contains("PASSPOINT") || c.contains("HS2.0") -> "Automatic SIM/certificate sign-in (Hotspot 2.0)"
            c.contains("320") -> "Ultra-wide 320 MHz 6 GHz channel for multi-gigabit speed"
            c.contains("160") -> "Wide 160 MHz channel doubling standard 80 MHz capacity"
            c.contains("WPS") -> "Wi-Fi Protected Setup push-button pairing enabled"
            c.contains("TDLS") -> "Tunneled Direct Link Setup for peer-to-peer device streaming"
            c.contains("ESS") -> "Standard Infrastructure Access Point network"
            else -> "Advertised 802.11 radio management feature"
        }
    }

    fun analyzeLinkHealth(
        connection: WifiConnectionState,
        accessPoints: List<WifiAccessPoint>,
        bandDistribution: WifiBandDistribution
    ): WifiLinkDiagnosticReport {
        if (!connection.isConnected) {
            return WifiLinkDiagnosticReport(
                overallVerdict = "Wi-Fi Disconnected",
                severity = "WARNING",
                headlineSummary = "Your phone is not currently associated with a Wi-Fi access point. Browse the scanned networks below to inspect available channels.",
                overlappingApCount = 0,
                coChannelApCount = 0,
                betterSameSsidBandAp = null,
                diagnosticBullets = emptyList()
            )
        }

        val connStart = connection.startFreqMhz
        val connEnd = connection.endFreqMhz

        // Find other APs in the same band whose spectral mask overlaps [connStart, connEnd]
        val neighborsInBand = accessPoints.filter {
            it.band == connection.band && !it.bssid.equals(connection.bssid, ignoreCase = true)
        }
        val overlappingNeighbors = neighborsInBand.filter { ap ->
            connStart > 0 && ap.startFreqMhz < connEnd && ap.endFreqMhz > connStart
        }
        val coChannelNeighbors = neighborsInBand.filter { ap ->
            ap.channel == connection.channel
        }

        // Check if the same SSID (or same network prefix) offers a faster band (5 GHz or 6 GHz) with good signal
        val fasterBandCandidate = if (connection.band == "2.4 GHz") {
            accessPoints
                .filter {
                    it.ssid.equals(connection.ssid, ignoreCase = true) &&
                        (it.band == "6 GHz" || it.band == "5 GHz") &&
                        it.rssi >= -74
                }
                .maxByOrNull { it.rssi }
        } else if (connection.band == "5 GHz") {
            accessPoints
                .filter {
                    it.ssid.equals(connection.ssid, ignoreCase = true) &&
                        it.band == "6 GHz" &&
                        it.rssi >= -74
                }
                .maxByOrNull { it.rssi }
        } else {
            null
        }

        val recChannel = when (connection.band) {
            "2.4 GHz" -> bandDistribution.recommendedChannel24Ghz
            "5 GHz" -> bandDistribution.recommendedChannel5Ghz
            "6 GHz" -> bandDistribution.recommendedChannel6Ghz
            else -> connection.channel
        }

        // 1. Signal & Modulation Bullet
        val signalBullet = when {
            connection.rssi >= -55 -> "Signal & Speed: Strong signal (${connection.rssi} dBm, SNR ${connection.snrDb} dB) supporting top modulation (${connection.linkSpeedMbps} Mbps link)."
            connection.rssi >= -67 -> "Signal & Speed: Reliable signal (${connection.rssi} dBm, SNR ${connection.snrDb} dB) suitable for low-latency streaming and calls (${connection.linkSpeedMbps} Mbps)."
            connection.rssi >= -75 -> "Signal & Speed: Moderate signal (${connection.rssi} dBm, SNR ${connection.snrDb} dB); walls or distance are reducing peak PHY rate (${connection.linkSpeedMbps} Mbps)."
            else -> "Signal Bottleneck: Weak signal (${connection.rssi} dBm, SNR ${connection.snrDb} dB) near cell edge — expect packet retries and reduced throughput (${connection.linkSpeedMbps} Mbps)."
        }

        // 2. Channel Contention Bullet
        val contentionBullet = when {
            overlappingNeighbors.isEmpty() ->
                "Clean Spectrum: 0 neighboring APs overlap your ${connection.channelWidth} span on Ch ${connection.channel} (${connStart}–${connEnd} MHz)."
            overlappingNeighbors.size <= 2 ->
                "Low Contention: Sharing ${connStart}–${connEnd} MHz with ${overlappingNeighbors.size} overlapping AP(s) (${coChannelNeighbors.size} on Ch ${connection.channel})."
            else ->
                "Channel Congestion: ${overlappingNeighbors.size} neighboring APs overlap your ${connection.channelWidth} span (${connStart}–${connEnd} MHz). Switching router to Ch $recChannel can reduce airtime contention."
        }

        // 3. Band-Steering / Width / Security Bullet
        val capabilityBullet = when {
            fasterBandCandidate != null ->
                "Band-Steering Opportunity: You are on ${connection.band}, but '${fasterBandCandidate.ssid}' also broadcasts on ${fasterBandCandidate.band} (Ch ${fasterBandCandidate.channel}, ${fasterBandCandidate.channelWidth}) at ${fasterBandCandidate.rssi} dBm."
            connection.band == "2.4 GHz" ->
                "2.4 GHz Range Mode: 2.4 GHz penetrates walls well but maxes out at ${connection.channelWidth} (${connection.linkSpeedMbps} Mbps) and shares airtime with Bluetooth/IoT."
            connection.channelWidthMhz >= 160 ->
                "Ultra-Wide Channel: Using a ${connection.channelWidth} wideband channel (${shortGenerationLabel(connection.wifiStandard)}) for multi-gigabit capacity."
            else ->
                "Protocol & Security: ${shortGenerationLabel(connection.wifiStandard)} on ${connection.channelWidth} channel • Protected by ${connection.securityProtocol}."
        }

        val (verdict, severity, headline) = when {
            connection.rssi < -75 -> Triple(
                "Weak Signal Bottleneck",
                "WARNING",
                "Signal strength (${connection.rssi} dBm) is the primary bottleneck. Move closer to the AP (${connection.manufacturer}) or switch to a closer mesh node."
            )
            fasterBandCandidate != null -> Triple(
                "Band-Steering Candidate",
                "ADVISORY",
                "Connected to ${connection.band} (${connection.channelWidth}), while the same network has a faster ${fasterBandCandidate.band} (${fasterBandCandidate.channelWidth}) radio nearby at ${fasterBandCandidate.rssi} dBm."
            )
            overlappingNeighbors.size >= 3 -> Triple(
                "Co-Channel Interference",
                "ADVISORY",
                "Your signal is ${connection.rssi} dBm, but ${overlappingNeighbors.size} nearby APs overlap Ch ${connection.channel} (${connStart}–${connEnd} MHz). Ch $recChannel is cleaner."
            )
            else -> Triple(
                "Optimal High-Capacity Link",
                "OPTIMAL",
                "Healthy ${connection.band} ${shortGenerationLabel(connection.wifiStandard)} connection (${connection.rssi} dBm, ${connection.linkSpeedMbps} Mbps) on Ch ${connection.channel} (${connection.channelWidth}) with minimal interference."
            )
        }

        return WifiLinkDiagnosticReport(
            overallVerdict = verdict,
            severity = severity,
            headlineSummary = headline,
            overlappingApCount = overlappingNeighbors.size,
            coChannelApCount = coChannelNeighbors.size,
            betterSameSsidBandAp = fasterBandCandidate,
            diagnosticBullets = listOf(signalBullet, contentionBullet, capabilityBullet)
        )
    }
}

data class WifiLinkDiagnosticReport(
    val overallVerdict: String,
    val severity: String, // "OPTIMAL", "ADVISORY", "WARNING"
    val headlineSummary: String,
    val overlappingApCount: Int,
    val coChannelApCount: Int,
    val betterSameSsidBandAp: WifiAccessPoint? = null,
    val diagnosticBullets: List<String> = emptyList()
)

