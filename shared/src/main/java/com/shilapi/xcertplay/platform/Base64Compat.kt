package com.shilapi.xcertplay.platform

/**
 * java.util.Base64 is API 26. Android 4.4 has android.util.Base64. The two calls live in
 * separate classes so Dalvik does not reject the Android path while JVM unit tests keep the JDK one.
 */
internal object Base64Compat {
    fun encode(bytes: ByteArray): String =
        if (System.getProperty("java.vm.name") == "Dalvik") AndroidBase64.encode(bytes)
        else JvmBase64.encode(bytes)

    /** PEM lines of 64 characters. Java's MIME encoder inserts the separator between chunks. */
    fun encodeMime64(bytes: ByteArray): String =
        if (System.getProperty("java.vm.name") == "Dalvik") AndroidBase64.encodeMime64(bytes)
        else JvmBase64.encodeMime64(bytes)

    fun decode(text: String): ByteArray =
        if (System.getProperty("java.vm.name") == "Dalvik") AndroidBase64.decode(text)
        else JvmBase64.decode(text)

    fun decodeMime(bytes: ByteArray): ByteArray =
        if (System.getProperty("java.vm.name") == "Dalvik") AndroidBase64.decode(bytes)
        else JvmBase64.decodeMime(bytes)
}

private object AndroidBase64 {
    fun encode(bytes: ByteArray): String =
        android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)

    fun encodeMime64(bytes: ByteArray): String {
        val raw = encode(bytes)
        if (raw.length <= 64) return raw
        val out = StringBuilder(raw.length + raw.length / 64)
        var index = 0
        while (index < raw.length) {
            if (index > 0) out.append('\n')
            val end = minOf(index + 64, raw.length)
            out.append(raw, index, end)
            index = end
        }
        return out.toString()
    }

    fun decode(text: String): ByteArray =
        android.util.Base64.decode(text, android.util.Base64.DEFAULT)

    fun decode(bytes: ByteArray): ByteArray =
        android.util.Base64.decode(bytes, android.util.Base64.DEFAULT)
}

private object JvmBase64 {
    fun encode(bytes: ByteArray): String = java.util.Base64.getEncoder().encodeToString(bytes)

    fun encodeMime64(bytes: ByteArray): String =
        java.util.Base64.getMimeEncoder(64, byteArrayOf('\n'.code.toByte())).encodeToString(bytes)

    fun decode(text: String): ByteArray = java.util.Base64.getDecoder().decode(text)

    fun decodeMime(bytes: ByteArray): ByteArray = java.util.Base64.getMimeDecoder().decode(bytes)
}
