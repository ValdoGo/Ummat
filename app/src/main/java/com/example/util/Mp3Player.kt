package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/** Leitor da aba MP3. Continua a tocar ao mudar de ecrã. */
object Mp3Player {
    var surah by mutableIntStateOf(0)
        private set
    var reciter by mutableIntStateOf(1)
        private set
    var playing by mutableStateOf(false)
        private set
    var loading by mutableStateOf(false)
        private set
    var position by mutableIntStateOf(0)
    var duration by mutableIntStateOf(0)
        private set
    var speed by mutableFloatStateOf(1f)
        private set
    var repeat by mutableStateOf(false)
    var sleepMinutes by mutableIntStateOf(0)
        private set

    private var player: MediaPlayer? = null
    private var prepared = false
    private val handler = Handler(Looper.getMainLooper())
    private val sleep = Runnable {
        pause()
        sleepMinutes = 0
    }
    private val focus = AudioManager.OnAudioFocusChangeListener { if (it < 0) pause() }

    fun isOnline(context: Context): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return network.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** Copia a Al-Fatiha do 1.º reciter, que vem dentro do APK, para a pasta dos downloads. */
    fun installBundled(context: Context) {
        val target = QuranDownloads.file(context, 1, 1)
        if (target.exists()) return
        runCatching {
            val temp = File(target.parentFile, "bundled.tmp")
            context.assets.open("mp3/r1_s1.mp3").use { input -> temp.outputStream().use { input.copyTo(it) } }
            temp.renameTo(target)
        }
    }

    /** Devolve false quando a surah não está guardada e não há internet. */
    fun open(context: Context, newSurah: Int, newReciter: Int): Boolean {
        val app = context.applicationContext
        val local = QuranDownloads.localPath(app, newReciter, newSurah)
        if (local == null && !isOnline(app)) return false
        release()
        surah = newSurah
        reciter = newReciter
        loading = true
        val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        @Suppress("DEPRECATION")
        audio.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        try {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(local ?: QuranDownloads.audioUrl(newReciter, newSurah))
                setOnPreparedListener {
                    prepared = true
                    loading = false
                    Mp3Player.duration = it.duration
                    Mp3Player.resume()
                }
                setOnCompletionListener {
                    if (repeat) {
                        Mp3Player.seek(0)
                        Mp3Player.resume()
                    } else {
                        playing = false
                        if (surah < 114) Mp3Player.open(app, surah + 1, reciter)
                    }
                }
                setOnErrorListener { _, _, _ ->
                    Mp3Player.release()
                    Toast.makeText(app, "Não foi possível reproduzir o áudio", Toast.LENGTH_SHORT).show()
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            release()
            Toast.makeText(app, "Não foi possível reproduzir o áudio", Toast.LENGTH_SHORT).show()
        }
        return true
    }

    private fun resume() {
        val current = player ?: return
        if (!prepared) return
        current.start()
        runCatching { current.playbackParams = current.playbackParams.setSpeed(speed) }
        playing = true
    }

    fun pause() {
        if (prepared && player?.isPlaying == true) player?.pause()
        playing = false
    }

    fun toggle() {
        if (playing) pause() else resume()
    }

    fun seek(milliseconds: Int) {
        if (!prepared) return
        position = milliseconds.coerceIn(0, duration)
        player?.seekTo(position)
    }

    fun refreshPosition() {
        if (prepared) position = player?.currentPosition ?: 0
    }

    fun nextSpeed() {
        speed = when (speed) {
            1f -> 1.25f
            1.25f -> 1.5f
            1.5f -> 0.75f
            else -> 1f
        }
        if (playing) resume()
    }

    fun nextSleep() {
        sleepMinutes = when (sleepMinutes) {
            0 -> 15
            15 -> 30
            30 -> 60
            else -> 0
        }
        handler.removeCallbacks(sleep)
        if (sleepMinutes > 0) handler.postDelayed(sleep, sleepMinutes * 60_000L)
    }

    private fun release() {
        player?.release()
        player = null
        prepared = false
        playing = false
        loading = false
        position = 0
        duration = 0
    }
}
