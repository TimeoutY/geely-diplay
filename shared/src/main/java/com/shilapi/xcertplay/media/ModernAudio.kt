package com.shilapi.xcertplay.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.LinkedHashMap

/** AudioTrack's attributes getter is only available from Android 10. */
internal fun audioTrackAttributesForFocus(track: AudioTrack, configured: AudioAttributes): AudioAttributes =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) track.audioAttributes else configured

/** Owns one focus request for all eligible tracks in a CarPlay sink. API 26+. */
internal class AudioFocusCoordinator(
    context: Context?,
    private val enabled: Boolean,
    private val report: (String) -> Unit = {},
) {
    private data class Entry(val channel: AudioChannel, val attributes: AudioAttributes)

    private val manager = context?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val active = LinkedHashMap<AudioTrack, Entry>()
    private var request: AudioFocusRequest? = null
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
    fun acquire(track: AudioTrack, channel: AudioChannel, attributes: AudioAttributes) {
        if (!enabled || manager == null || channel == AudioChannel.NAVIGATION) return
        active[track] = Entry(channel, attributes)
        refreshRequest()
    }

    @Synchronized
    fun release(track: AudioTrack) {
        if (active.remove(track) != null) refreshRequest()
    }

    private fun refreshRequest() {
        val primary = active.values.maxByOrNull { it.channel.focusPriority() }
        if (primary == null) {
            request?.let { manager?.abandonAudioFocusRequest(it) }
            request = null
            requestedChannel = null
            return
        }
        if (request != null && requestedChannel == primary.channel) return
        request?.let { manager?.abandonAudioFocusRequest(it) }
        val gain = when (primary.channel) {
            AudioChannel.MEDIA -> AudioManager.AUDIOFOCUS_GAIN
            AudioChannel.PHONE -> AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
            AudioChannel.ASSISTANT -> AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            AudioChannel.NAVIGATION -> return
        }
        val next = AudioFocusRequest.Builder(gain)
            .setAudioAttributes(primary.attributes)
            .setOnAudioFocusChangeListener(listener, Handler(Looper.getMainLooper()))
            .build()
        request = next
        requestedChannel = primary.channel
        val result = manager?.requestAudioFocus(next)
        val line = "Audio: focus requested channel=${primary.channel} gain=$gain granted=$result activeTracks=${active.size}"
        Log.i(TAG, line)
        runCatching { report(line) }
    }

    private fun setVolume(volume: Float) {
        active.keys.forEach { track -> runCatching { track.setStereoVolume(volume, volume) } }
    }

    private fun AudioChannel.focusPriority(): Int = when (this) {
        AudioChannel.MEDIA -> 3
        AudioChannel.PHONE -> 2
        AudioChannel.ASSISTANT -> 1
        AudioChannel.NAVIGATION -> 0
    }

    private companion object {
        const val TAG = "DiPlay-AudioFocus"
        const val FULL_VOLUME = 1f
        const val DUCKED_VOLUME = 0.2f
    }
}

/** Usage-based focus. Only constructed on API 26+, which has AudioFocusRequest. */
internal class ModernAudioFocusControl(
    context: Context?,
    enabled: Boolean,
    report: (String) -> Unit,
) : AudioFocusControl {
    private val coordinator = AudioFocusCoordinator(context, enabled, report)

    override fun acquire(track: AudioTrack, selection: AudioChannelSelection, streamOverride: Int) {
        val attributes = audioAttributesFor(selection, streamOverride)
        coordinator.acquire(track, selection.channel, audioTrackAttributesForFocus(track, attributes))
    }

    override fun release(track: AudioTrack) {
        coordinator.release(track)
    }
}

/**
 * [AudioTrack.Builder] is API 23. Android 4.4 uses the stream-type constructor in the renderer.
 * This class is loaded only when that Builder path runs.
 */
internal object ModernAudioTrack {
    fun open(
        format: com.shilapi.xcertplay.airplay.AudioFormat,
        selection: AudioChannelSelection,
        streamOverride: Int,
        encoding: Int,
        channelMask: Int,
        bufferBytes: Int,
        onFallback: () -> Unit,
    ): OpenedAudioTrack {
        var attributes = audioAttributesFor(selection, streamOverride)
        var routeLabel: String
        val built = if (streamOverride == 0) {
            attributes = audioAttributesFor(selection)
            routeLabel = "usage"
            build(attributes, format, encoding, channelMask, bufferBytes)
        } else {
            routeLabel = "streamType=$streamOverride"
            LegacyAudioFallback.build(
                createLegacy = {
                    AudioTrack(
                        streamOverride,
                        format.sampleRate,
                        channelMask,
                        encoding,
                        bufferBytes,
                        AudioTrack.MODE_STREAM,
                    )
                },
                isInitialized = { it.state == AudioTrack.STATE_INITIALIZED },
                release = { it.release() },
                createFallback = {
                    onFallback()
                    routeLabel = "streamType=$streamOverride(fallback=usage)"
                    Log.w(TAG, "streamType=$streamOverride rejected by this ROM; falling back to usage-based track")
                    attributes = audioAttributesFor(selection)
                    build(attributes, format, encoding, channelMask, bufferBytes)
                },
            )
        }
        val focused = audioTrackAttributesForFocus(built, attributes)
        return OpenedAudioTrack(built, routeLabel, focused.usage, focused.contentType)
    }

    private fun build(
        attributes: AudioAttributes,
        format: com.shilapi.xcertplay.airplay.AudioFormat,
        encoding: Int,
        channelMask: Int,
        bufferBytes: Int,
    ): AudioTrack = AudioTrack.Builder()
        .setAudioAttributes(attributes)
        .setAudioFormat(
            AudioFormat.Builder()
                .setSampleRate(format.sampleRate)
                .setChannelMask(channelMask)
                .setEncoding(encoding)
                .build(),
        )
        .setTransferMode(AudioTrack.MODE_STREAM)
        .setBufferSizeInBytes(bufferBytes)
        .build()

    private const val TAG = "xcertplay-usb"
}

private fun audioAttributesFor(selection: AudioChannelSelection, streamOverride: Int): AudioAttributes {
    if (streamOverride in AudioManager.STREAM_SYSTEM..AudioManager.STREAM_ACCESSIBILITY) {
        try {
            return AudioAttributes.Builder().setLegacyStreamType(streamOverride).build()
        } catch (error: Exception) {
            Log.w("xcertplay-usb", "legacy audio stream $streamOverride rejected; keeping usage routing", error)
        }
    }
    return audioAttributesFor(selection)
}

private fun audioAttributesFor(selection: AudioChannelSelection): AudioAttributes =
    AudioAttributes.Builder()
        .setUsage(usageFor(selection.channel))
        .setContentType(contentTypeFor(selection.contentType))
        .build()

private fun usageFor(channel: AudioChannel): Int = when (channel) {
    AudioChannel.MEDIA -> AudioAttributes.USAGE_MEDIA
    AudioChannel.PHONE -> AudioAttributes.USAGE_VOICE_COMMUNICATION
    AudioChannel.ASSISTANT -> AudioAttributes.USAGE_ASSISTANT
    AudioChannel.NAVIGATION -> AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE
}

private fun contentTypeFor(contentType: AudioContentType): Int = when (contentType) {
    AudioContentType.MUSIC -> AudioAttributes.CONTENT_TYPE_MUSIC
    AudioContentType.SPEECH -> AudioAttributes.CONTENT_TYPE_SPEECH
}
