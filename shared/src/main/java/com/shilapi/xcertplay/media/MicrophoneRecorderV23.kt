package com.shilapi.xcertplay.media

import android.media.AudioFormat
import android.media.AudioRecord

/** [AudioRecord.Builder] is API 23. Android 4.4 uses the older constructor. */
internal object MicrophoneRecorderV23 {
    fun create(source: Int, sampleRate: Int, channelMask: Int, bufferSize: Int): AudioRecord =
        AudioRecord.Builder()
            .setAudioSource(source)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(channelMask)
                    .build(),
            )
            .setBufferSizeInBytes(bufferSize)
            .build()
}
