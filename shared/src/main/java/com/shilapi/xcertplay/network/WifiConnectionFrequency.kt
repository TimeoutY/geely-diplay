package com.shilapi.xcertplay.network

import android.net.wifi.WifiManager

/** [android.net.wifi.WifiInfo.getFrequency] is API 21. This class must not load on Dalvik. */
internal object WifiConnectionFrequency {
    fun mhz(wifiManager: WifiManager, expectedSsid: String): Int? {
        val connectionInfo = try {
            wifiManager.connectionInfo
        } catch (_: SecurityException) {
            null
        } ?: return null
        val ssid = connectionInfo.ssid
        val readable = if (ssid != null && ssid.length >= 2 && ssid.first() == '"' && ssid.last() == '"') {
            ssid.substring(1, ssid.length - 1)
        } else {
            ssid
        }
        if (readable != expectedSsid) return null
        return connectionInfo.frequency.takeIf { it > 0 }
    }
}
