package com.safarigroup.mtwara.util

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow


class AudioPlayer {
    data class State(val messageId: String? = null, val playing: Boolean = false, val positionMs: Int = 0, val durationMs: Int = 0, val speed: Float = 1f)

    private var player: MediaPlayer? = null
    private var speed = 1f
    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state

    fun toggle(messageId: String, url: String) {
        val current = _state.value
        if (current.messageId == messageId && player != null) {
            val p = player!!
            if (p.isPlaying) {
                p.pause()
                _state.value = current.copy(playing = false)
            } else {
                p.start()
                _state.value = current.copy(playing = true)
            }
            return
        }
        stop()
        val p = MediaPlayer()
        player = p
        _state.value = State(messageId = messageId, playing = false, speed = speed)
        p.setAudioAttributes(AudioAttributes.Builder().setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
        runCatching {
            p.setDataSource(url)
            p.setOnPreparedListener {
                it.playbackParams = PlaybackParams().setSpeed(speed)
                it.start()
                _state.value = State(messageId, true, 0, it.duration, speed)
            }
            p.setOnCompletionListener { stop() }
            p.setOnErrorListener { _, _, _ -> stop(); true }
            p.prepareAsync()
        }.onFailure { stop() }
    }

    fun cycleSpeed() {
        val order = listOf(1f, 1.5f, 2f)
        val index = order.indexOf(speed).let { if (it < 0) 0 else it }
        speed = order[(index + 1) % order.size]
        runCatching { player?.playbackParams = PlaybackParams().setSpeed(speed) }
        _state.value = _state.value.copy(speed = speed)
    }

    
    fun tick() {
        val p = player ?: return
        if (p.isPlaying) _state.value = _state.value.copy(positionMs = p.currentPosition, durationMs = p.duration)
    }

    fun stop() {
        runCatching { player?.release() }
        player = null
        speed = 1f
        _state.value = State()
    }
}
