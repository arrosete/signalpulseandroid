package com.example.data.model

enum class SignalType(val label: String) {
    WIFI("Wi-Fi"),
    CELLULAR("Cellular"),
    GNSS("GNSS / Satellites"),
    BLUETOOTH("Bluetooth")
}

enum class SignalQuality(val label: String) {
    EXCELLENT("Excellent"),
    GOOD("Good"),
    FAIR("Fair"),
    POOR("Poor"),
    NONE("No Signal");

    companion object {
        fun fromDbm(dbm: Int): SignalQuality {
            return when {
                dbm >= -55 -> EXCELLENT
                dbm >= -68 -> GOOD
                dbm >= -80 -> FAIR
                dbm >= -95 -> POOR
                else -> NONE
            }
        }
    }
}
