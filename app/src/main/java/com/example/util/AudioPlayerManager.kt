package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PlaybackState {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    ERROR
}

data class AudioTrackInfo(
    val url: String,
    val title: String,
    val subtitle: String = "",
    val id: String = ""
)

class AudioPlayerManager(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null

    private val focus = AudioManager.OnAudioFocusChangeListener { if (it < 0) pause() }

    /** Pausa o MP3 e pede o áudio; o adhan ou uma chamada voltam a pausar este leitor. */
    private fun takeAudio() {
        Mp3Player.pause()
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        @Suppress("DEPRECATION")
        audio.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
    }

    private val _playbackState = MutableStateFlow(PlaybackState.IDLE)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _currentTrack = MutableStateFlow<AudioTrackInfo?>(null)
    val currentTrack: StateFlow<AudioTrackInfo?> = _currentTrack.asStateFlow()

    fun play(track: AudioTrackInfo) {
        if (_currentTrack.value?.url == track.url && mediaPlayer != null) {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
                _playbackState.value = PlaybackState.PAUSED
                return
            } else if (_playbackState.value == PlaybackState.PAUSED) {
                takeAudio()
                mediaPlayer?.start()
                _playbackState.value = PlaybackState.PLAYING
                return
            }
        }

        stop()
        takeAudio()
        _currentTrack.value = track
        _playbackState.value = PlaybackState.BUFFERING

        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                if (track.url.startsWith("asset:///")) {
                    context.assets.openFd(track.url.removePrefix("asset:///")).use {
                        setDataSource(it.fileDescriptor, it.startOffset, it.length)
                    }
                } else {
                    setDataSource(track.url)
                }
                setOnPreparedListener { mp ->
                    // Pode ter sido pausado enquanto carregava.
                    if (_playbackState.value != PlaybackState.PAUSED) {
                        mp.start()
                        _playbackState.value = PlaybackState.PLAYING
                    }
                }
                setOnCompletionListener {
                    _playbackState.value = PlaybackState.IDLE
                }
                setOnErrorListener { _, _, _ ->
                    _playbackState.value = PlaybackState.ERROR
                    Toast.makeText(context, "Erro ao reproduzir áudio", Toast.LENGTH_SHORT).show()
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            _playbackState.value = PlaybackState.ERROR
            Toast.makeText(context, "Não foi possível carregar o áudio", Toast.LENGTH_SHORT).show()
        }
    }

    fun pause() {
        try {
            if (_playbackState.value == PlaybackState.BUFFERING) {
                _playbackState.value = PlaybackState.PAUSED
            } else if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
                _playbackState.value = PlaybackState.PAUSED
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun resume() {
        try {
            if (mediaPlayer != null && _playbackState.value == PlaybackState.PAUSED) {
                takeAudio()
                mediaPlayer?.start()
                _playbackState.value = PlaybackState.PLAYING
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stop() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.reset()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            _playbackState.value = PlaybackState.IDLE
        }
    }
}
