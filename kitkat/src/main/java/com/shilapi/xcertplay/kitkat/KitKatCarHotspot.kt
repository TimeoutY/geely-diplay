package com.shilapi.xcertplay.kitkat

import android.content.Context
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiManager
import android.os.Build
import com.shilapi.xcertplay.orchestration.ManualHotspotSecurity
import java.io.IOException
import java.security.SecureRandom

/**
 * Android 4.4 car hotspot. The app can switch the radio to an access point on API 19 and 20.
 * Later releases only read a hotspot the system has already started.
 */
internal object KitKatCarHotspot {
    class Credentials(
        val ssid: String,
        val passphrase: String,
        val security: ManualHotspotSecurity,
    )

    fun prepare(context: Context, onStatus: (String) -> Unit): Credentials {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: throw IOException("这台车机没有 Wi-Fi")
        onStatus("正在读取车机热点")
        val written = if (isApEnabled(wifi) != true && Build.VERSION.SDK_INT < 21) {
            onStatus("正在把车机 Wi-Fi 切换为热点")
            enableAccessPoint(wifi)
        } else {
            null
        }
        if (isApEnabled(wifi) != true) {
            throw IOException("车机热点还没打开，请先在系统设置里打开热点")
        }
        return resolve(read(wifi), written).also { ready ->
            onStatus("车机热点已打开：" + ready.ssid)
        }
    }

    private fun resolve(read: Credentials?, written: Credentials?): Credentials {
        if (read != null && (read.security == ManualHotspotSecurity.OPEN || read.passphrase.length in 8..63)) {
            return read
        }
        if (written != null && (read == null || read.ssid == written.ssid)) return written
        if (read?.security == ManualHotspotSecurity.WPA2) {
            throw IOException("热点密码长度不对，请在系统热点设置里改成 8 到 63 位")
        }
        throw IOException("读不到已打开热点的名称和密码，请在系统热点设置里确认")
    }

    private fun enableAccessPoint(wifi: WifiManager): Credentials {
        val passphrase = randomPassphrase()
        val configuration = WifiConfiguration().apply {
            SSID = "\"$SSID_NAME\""
            preSharedKey = "\"$passphrase\""
            allowedKeyManagement.set(WifiConfiguration.KeyMgmt.WPA_PSK)
            allowedAuthAlgorithms.set(WifiConfiguration.AuthAlgorithm.OPEN)
        }
        wifi.setWifiEnabled(false)
        val started = try {
            wifi.javaClass
                .getMethod("setWifiApEnabled", WifiConfiguration::class.java, java.lang.Boolean.TYPE)
                .invoke(wifi, configuration, true) as? Boolean ?: false
        } catch (_: ReflectiveOperationException) {
            throw IOException("这台车机没有开放热点开关，请在系统设置里手动打开")
        }
        if (!started) throw IOException("车机没有允许打开热点，请在系统设置里手动打开")
        val deadline = System.nanoTime() + ENABLE_TIMEOUT_NANOS
        while (System.nanoTime() < deadline) {
            if (Thread.interrupted()) throw IOException("热点准备已取消")
            if (isApEnabled(wifi) == true) {
                return Credentials(SSID_NAME, passphrase, ManualHotspotSecurity.WPA2)
            }
            Thread.sleep(250)
        }
        throw IOException("热点打开超时，请在系统设置里检查 Wi-Fi 热点")
    }

    private fun read(wifi: WifiManager): Credentials? {
        val configuration = try {
            wifi.javaClass.getMethod("getWifiApConfiguration").invoke(wifi) as? WifiConfiguration
        } catch (_: ReflectiveOperationException) {
            null
        } ?: return null
        val ssid = unquote(configuration.SSID) ?: return null
        if (ssid.isBlank()) return null
        val passphrase = unquote(configuration.preSharedKey).orEmpty()
        val open = configuration.allowedKeyManagement?.get(WifiConfiguration.KeyMgmt.NONE) == true &&
            passphrase.isEmpty()
        if (open) return Credentials(ssid, "", ManualHotspotSecurity.OPEN)
        if (passphrase.isEmpty()) return null
        return Credentials(ssid, passphrase, ManualHotspotSecurity.WPA2)
    }

    private fun isApEnabled(wifi: WifiManager): Boolean? = try {
        val state = wifi.javaClass.getMethod("getWifiApState").invoke(wifi) as Int
        state == WIFI_AP_STATE_ENABLED
    } catch (_: ReflectiveOperationException) {
        try {
            wifi.javaClass.getMethod("isWifiApEnabled").invoke(wifi) as Boolean
        } catch (_: ReflectiveOperationException) {
            null
        }
    }

    private fun unquote(value: String?): String? {
        if (value == null) return null
        return if (value.length >= 2 && value.first() == '"' && value.last() == '"') {
            value.substring(1, value.length - 1)
        } else {
            value
        }
    }

    private fun randomPassphrase(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
        val random = SecureRandom()
        return CharArray(12) { alphabet[random.nextInt(alphabet.length)] }.concatToString()
    }

    private const val SSID_NAME = "DiPlay-GL"
    private const val WIFI_AP_STATE_ENABLED = 13
    private const val ENABLE_TIMEOUT_NANOS = 20_000_000_000L
}
