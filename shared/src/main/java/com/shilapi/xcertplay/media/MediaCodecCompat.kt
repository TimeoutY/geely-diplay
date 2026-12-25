package com.shilapi.xcertplay.media

import android.media.MediaCodec
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import android.view.Surface
import java.nio.ByteBuffer

/** MediaCodec buffer access. The single-argument getters were added in API 21. */
internal object MediaCodecBuffers {
    fun input(codec: MediaCodec, index: Int): ByteBuffer? =
        if (Build.VERSION.SDK_INT >= 21) MediaCodecBuffersV21.input(codec, index)
        else codec.inputBuffers.getOrNull(index)

    fun output(codec: MediaCodec, index: Int): ByteBuffer? =
        if (Build.VERSION.SDK_INT >= 21) MediaCodecBuffersV21.output(codec, index)
        else codec.outputBuffers.getOrNull(index)
}

private object MediaCodecBuffersV21 {
    fun input(codec: MediaCodec, index: Int): ByteBuffer? = codec.getInputBuffer(index)
    fun output(codec: MediaCodec, index: Int): ByteBuffer? = codec.getOutputBuffer(index)
}

/** [MediaCodec.setOutputSurface] is API 23. Returns false when the platform cannot do it. */
internal object MediaCodecSurfaces {
    fun setOutputSurface(codec: MediaCodec, surface: Surface): Boolean {
        if (Build.VERSION.SDK_INT < 23) return false
        MediaCodecSurfacesV23.set(codec, surface)
        return true
    }
}

private object MediaCodecSurfacesV23 {
    fun set(codec: MediaCodec, surface: Surface) {
        codec.setOutputSurface(surface)
    }
}

/** Software decoder lookup uses [MediaCodecList] constructors and flags from API 29. */
internal object MediaCodecListV29 {
    fun softwareDecoderName(mime: String): String? =
        MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.firstOrNull {
            !it.isEncoder && it.isSoftwareOnly && mime in it.supportedTypes
        }?.name
}

/** Low-latency decoder hints use [MediaCodec.getCodecInfo], which is API 29. */
internal object MediaCodecFeaturesV30 {
    fun applyLowLatency(codec: MediaCodec, format: MediaFormat, mime: String) {
        if (codec.codecInfo.getCapabilitiesForType(mime).isFeatureSupported("low-latency")) {
            format.setInteger("low-latency", 1)
        }
    }
}
