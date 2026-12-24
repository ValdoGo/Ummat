package com.example.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.MainActivity

/**
 * Mantém o MP3 a tocar com o ecrã desligado ou a app em segundo plano,
 * com os controlos na notificação e no ecrã bloqueado.
 */
class Mp3Service : Service() {

    private lateinit var session: MediaSession
    private var wifiLock: WifiManager.WifiLock? = null

    /** Auscultadores desligados: pausa em vez de passar para o altifalante. */
    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = Mp3Player.pause()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "Qur'an MP3", NotificationManager.IMPORTANCE_LOW)
            )
        }
        session = MediaSession(this, "ummah_mp3").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = Mp3Player.resume()
                override fun onPause() = Mp3Player.pause()
                override fun onSkipToNext() = skip(1)
                override fun onSkipToPrevious() = skip(-1)
                override fun onSeekTo(pos: Long) = Mp3Player.seek(pos.toInt())
                override fun onStop() = Mp3Player.stop()
            })
            isActive = true
        }
        @Suppress("DEPRECATION")
        wifiLock = (applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)
            ?.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "ummah:mp3")
            ?.apply { setReferenceCounted(false) }
        ContextCompat.registerReceiver(
            this, noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        Mp3Player.onChange = { refresh() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // O Android exige startForeground logo após o arranque do serviço.
        val notification = notification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(ID, notification)
        }
        when (intent?.action) {
            ACTION_TOGGLE -> Mp3Player.toggle()
            ACTION_NEXT -> skip(1)
            ACTION_PREVIOUS -> skip(-1)
            ACTION_CLOSE -> Mp3Player.stop()
        }
        refresh()
        return START_NOT_STICKY
    }

    private fun skip(step: Int) {
        val next = Mp3Player.surah + step
        if (next in 1..114) Mp3Player.open(this, next, Mp3Player.reciter)
    }

    private fun refresh() {
        if (Mp3Player.surah == 0) {
            stopSelf()
            return
        }
        if (Mp3Player.playing || Mp3Player.loading) wifiLock?.acquire() else wifiLock?.release()
        val state = when {
            Mp3Player.loading -> PlaybackState.STATE_BUFFERING
            Mp3Player.playing -> PlaybackState.STATE_PLAYING
            else -> PlaybackState.STATE_PAUSED
        }
        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackState.ACTION_SEEK_TO or PlaybackState.ACTION_STOP
                )
                .setState(state, Mp3Player.position.toLong(), if (Mp3Player.playing) Mp3Player.speed else 0f)
                .build()
        )
        session.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, Mp3Player.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, Mp3Player.subtitle)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, Mp3Player.duration.toLong())
                .build()
        )
        getSystemService(NotificationManager::class.java).notify(ID, notification())
    }

    @Suppress("DEPRECATION")
    private fun notification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL)
        } else {
            Notification.Builder(this)
        }
        fun action(icon: Int, title: String, action: String) = Notification.Action.Builder(
            icon, title,
            PendingIntent.getService(
                this, action.hashCode(), intent(this).setAction(action),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        ).build()
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        return builder
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(Mp3Player.title)
            .setContentText(Mp3Player.subtitle)
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(action(android.R.drawable.ic_media_previous, "Anterior", ACTION_PREVIOUS))
            .addAction(
                action(
                    if (Mp3Player.playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                    if (Mp3Player.playing) "Pausar" else "Tocar", ACTION_TOGGLE
                )
            )
            .addAction(action(android.R.drawable.ic_media_next, "Seguinte", ACTION_NEXT))
            .addAction(action(android.R.drawable.ic_menu_close_clear_cancel, "Fechar", ACTION_CLOSE))
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(session.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!Mp3Player.playing) Mp3Player.stop()
    }

    override fun onDestroy() {
        running = false
        Mp3Player.onChange = null
        wifiLock?.release()
        unregisterReceiver(noisy)
        session.release()
        super.onDestroy()
    }

    companion object {
        var running = false
            private set
        private const val CHANNEL = "quran_mp3"
        private const val ID = 4201
        private const val ACTION_TOGGLE = "com.example.mp3.TOGGLE"
        private const val ACTION_NEXT = "com.example.mp3.NEXT"
        private const val ACTION_PREVIOUS = "com.example.mp3.PREVIOUS"
        private const val ACTION_CLOSE = "com.example.mp3.CLOSE"

        fun intent(context: Context) = Intent(context, Mp3Service::class.java)
    }
}
