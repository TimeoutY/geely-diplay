package com.shilapi.xcertplay.network

import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor

/**
 * Finishes a [VpnService.Builder]. [VpnService.Builder.setBlocking] and
 * [VpnService.Builder.addAllowedApplication] are API 21. Android 4.4 establishes the
 * tunnel without those calls, so the interface is not limited to this app's UID.
 */
internal object VpnTunnel {
    fun establish(builder: VpnService.Builder, packageName: String): ParcelFileDescriptor? =
        if (Build.VERSION.SDK_INT >= 21) VpnTunnel21.finish(builder, packageName) else builder.establish()
}

private object VpnTunnel21 {
    fun finish(builder: VpnService.Builder, packageName: String): ParcelFileDescriptor? =
        builder.setBlocking(true).addAllowedApplication(packageName).establish()
}
