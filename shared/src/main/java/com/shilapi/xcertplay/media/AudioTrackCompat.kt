package com.shilapi.xcertplay.media

import android.content.Context
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.util.Log

internal data class OpenedAudioTrack(
    val track: AudioTrack,
    val routeLabel: String,
    val usage: Int?,
    val contentType: Int?,
)

/**
 * AudioTrack queries added after Android 4.4. The calling class must not reference the missing
 * fields, or Dalvik rejects the whole class at load time.
 */
internal object AudioTrackInfo {
    fun bufferFrames(track: AudioTrack, fallbackBytes: Int, frameBytes: Int): Int =
        if (Build.VERSION.SDK_INT >= 23) AudioTrackInfo23.bufferFrames(track)
        else (fallbackBytes / frameBytes).coerceAtLeast(1)

    fun underrunCount(track: AudioTrack): Int =
        if (Build.VERSION.SDK_INT >= 24) AudioTrackInfo24.underruns(track) else 0

    fun routeType(track: AudioTrack): Int =
        if (Build.VERSION.SDK_INT >= 23) AudioTrackInfo23.routeType(track) else -1
}

private object AudioTrackInfo23 {
    fun bufferFrames(track: AudioTrack): Int = track.bufferSizeInFrames
    fun routeType(track: AudioTrack): Int = track.routedDevice?.type ?: -1
}

private object AudioTrackInfo24 {
    fun underruns(track: AudioTrack): Int = track.underrunCount
}

/** [AudioTrack.write] with [AudioTrack.WRITE_BLOCKING] is API 21. The 3-argument write blocks on 4.4. */
internal object AudioTrackWriter {
    fun write(track: AudioTrack, data: ByteArray, offset: Int, length: Int): Int =
        if (Build.VERSION.SDK_INT >= 21) AudioTrackWriterV21.write(track, data, offset, length)
        else track.write(data, offset, length)
}

private object AudioTrackWriterV21 {
    fun write(track: AudioTrack, data: ByteArray, offset: Int, length: Int): Int =
        track.write(data, offset, length, AudioTrack.WRITE_BLOCKING)
}

internal interface AudioFocusControl {
    fun acquire(track: AudioTrack, selection: AudioChannelSelection, streamOverride: Int)
    fun release(track: AudioTrack)
}

/** Stream-type focus from API 8. Used below API 26, where [android.media.AudioFocusRequest] does not exist. */
internal class LegacyAudioFocusControl(
    context: Context?,
    private val enabled: Boolean,
    private val report: (String) -> Unit,
) : AudioFocusControl {
    private val manager = context?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val active = LinkedHashMap<AudioTrack, AudioChannel>()
    private var requestedChannel: AudioChannel? = null
    private val listener = AudioManager.OnAudioFocusChangeListener { change ->
        synchronized(this) {
            runCatching { report("Audio: focus change=$change activeTracks=${active.size}") }
            when (change) {
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> setVolume(DUCKED_VOLUME)
                AudioManager.AUDIOFOCUS_GAIN -> setVolume(FULL_VOLUME)
            }
        }
    }

    @Synchronized
    override fun acquire(track: AudioTrack, selection: AudioChannelSelection, streamOverride: Int) {
        val channel = selection.channel
        if (!enabled || manager == null || channel == AudioChannel.NAVIGATION) return
        active[track] = channel
        val primary = active.values.maxByOrNull { it.focusPriority() } ?: return
        if (requestedChannel == primary) return
        val gain = gainFor(primary) ?: return
        val stream = if (streamOverride != 0) streamOverride else selection.streamType
        val result = manager.requestAudioFocus(listener, stream, gain)
        requestedChannel = primary
        val line = "Audio: focus requested channel=$primary gain=$gain stream=$stream granted=$result activeTracks=${active.size}"
        Log.i(TAG, line)
        runCatching { report(line) }
    }

    @Synchronized
    override fun release(track: AudioTrack) {
        if (active.remove(track) == null) return
        if (active.isEmpty()) {
            manager?.abandonAudioFocus(listener)
            requestedChannel = null
        }
    }

    private fun setVolume(volume: Float) {
        active.keys.forEach { track -> runCatching { track.setStereoVolume(volume, volume) } }
    }

    private companion object {
        const val TAG = "DiPlay-AudioFocus"
        const val FULL_VOLUME = 1f
        const val DUCKED_VOLUME = 0.2f
    }
}

private fun gainFor(channel: AudioChannel): Int? = when (channel) {
    AudioChannel.MEDIA -> AudioManager.AUDIOFOCUS_GAIN
    AudioChannel.PHONE -> AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
    AudioChannel.ASSISTANT -> AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
    AudioChannel.NAVIGATION -> null
}

private fun AudioChannel.focusPriority(): Int = when (this) {
    AudioChannel.MEDIA -> 3
    AudioChannel.PHONE -> 2
    AudioChannel.ASSISTANT -> 1
    AudioChannel.NAVIGATION -> 0
}
