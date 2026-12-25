package com.shilapi.xcertplay.transport

import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbRequest
import android.os.Build
import java.nio.ByteBuffer

/**
 * USB request helpers whose newer overloads do not exist on Android 4.4.
 * [UsbRequest.queue] with one argument and [UsbDeviceConnection.requestWait] with a timeout
 * were added in API 26. Calling them from a class Dalvik loads fails verification.
 */
internal object UsbRequests {
    fun queue(request: UsbRequest, buffer: ByteBuffer): Boolean =
        request.queue(buffer, buffer.remaining())

    fun requestWait(connection: UsbDeviceConnection, timeoutMillis: Long): UsbRequest? =
        if (Build.VERSION.SDK_INT >= 26) UsbRequests26.wait(connection, timeoutMillis)
        else connection.requestWait()
}

private object UsbRequests26 {
    fun wait(connection: UsbDeviceConnection, timeoutMillis: Long): UsbRequest? =
        connection.requestWait(timeoutMillis)
}
