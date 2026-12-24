package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.example.data.repository.OfflineQuran
import com.example.data.repository.QuranDataStore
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

    /** Nomes mostrados na notificação. */
    var title = ""
        private set
    var subtitle = ""
        private set

    /** O serviço em segundo plano acompanha as mudanças por aqui. */
    var onChange: (() -> Unit)? = null

    private var player: MediaPlayer? = null
    private var prepared = false
    private var wantPlay = false
    private var appContext: Context? = null
    private var names: List<String> = emptyList()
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
        // Só uma vez: se o utilizador a apagar, não volta a aparecer.
        val prefs = context.getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("mp3_fatiha_installed", false)) return
        val target = QuranDownloads.file(context, 1, 1)
        if (target.exists()) {
            prefs.edit().putBoolean("mp3_fatiha_installed", true).apply()
            return
        }
        runCatching {
            val temp = File(target.parentFile, "bundled.tmp")
            context.assets.open("mp3/r1_s1.mp3").use { input -> temp.outputStream().use { input.copyTo(it) } }
            if (temp.renameTo(target)) prefs.edit().putBoolean("mp3_fatiha_installed", true).apply()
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
        wantPlay = true
        appContext = app
        if (names.isEmpty()) names = OfflineQuran(app).surahs().map { it.name_english }
        title = names[newSurah - 1]
        subtitle = QuranDataStore.popularReciters.firstOrNull { it.id == newReciter }?.name ?: ""
        startService(app)
        try {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setWakeMode(app, PowerManager.PARTIAL_WAKE_LOCK)
                setDataSource(local ?: QuranDownloads.audioUrl(newReciter, newSurah))
                setOnPreparedListener {
                    prepared = true
                    loading = false
                    Mp3Player.duration = it.duration
                    if (wantPlay) Mp3Player.resume() else changed()
                }
                setOnCompletionListener {
                    if (repeat) {
                        Mp3Player.seek(0)
                        Mp3Player.resume()
                    } else {
                        playing = false
                        changed()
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
        changed()
        return true
    }

    fun resume() {
        val current = player ?: return
        wantPlay = true
        if (!prepared) return
        val app = appContext ?: return
        val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        @Suppress("DEPRECATION")
        audio.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        startService(app)
        current.start()
        runCatching { current.playbackParams = current.playbackParams.setSpeed(speed) }
        playing = true
        changed()
    }

    fun pause() {
        wantPlay = false
        if (prepared && player?.isPlaying == true) player?.pause()
        playing = false
        changed()
    }

    /** Fecha o leitor (botão da notificação). */
    fun stop() {
        release()
        surah = 0
        changed()
    }

    private fun startService(context: Context) {
        if (Mp3Service.running) return
        // Falha se a app estiver em segundo plano; o áudio toca na mesma.
        runCatching { ContextCompat.startForegroundService(context, Mp3Service.intent(context)) }
    }

    private fun changed() {
        onChange?.invoke()
    }

    fun toggle() {
        if (playing) pause() else resume()
    }

    fun seek(milliseconds: Int) {
        if (!prepared) return
        position = milliseconds.coerceIn(0, duration)
        player?.seekTo(position)
        changed()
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
        changed()
    }
}
