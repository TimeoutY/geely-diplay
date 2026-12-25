package com.shilapi.xcertplay.network

import android.content.Context
import android.net.ConnectivityManager
import android.os.Build

/** The station interface name, so the hotspot search can skip it. API 21+ only. */
internal object ActiveNetworkName {
    fun interfaceName(context: Context): String? {
        if (Build.VERSION.SDK_INT < 21) return null
        return ActiveNetworkName21.interfaceName(context)
    }
}

private object ActiveNetworkName21 {
    fun interfaceName(context: Context): String? {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return null
        val network = manager.activeNetwork ?: return null
        return manager.getLinkProperties(network)?.interfaceName
    }
}
