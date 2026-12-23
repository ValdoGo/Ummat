package com.example.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveAdhan(val prayerKey: String, val prayerTime: String)

/** Permite à interface mostrar o botão "Parar" enquanto o adhan toca. */
object AdhanState {
    internal val current = MutableStateFlow<ActiveAdhan?>(null)
    val active: StateFlow<ActiveAdhan?> = current.asStateFlow()
}

object AdhanNotifications {
    private const val PLAYING_CHANNEL = "adhan_playing"
    private const val INFO_CHANNEL = "adhan_info"
    const val PLAYING_ID = 786
    private const val INFO_ID = 787

    private fun manager(context: Context) =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val playing = NotificationChannel(PLAYING_CHANNEL, "Adhan a tocar", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(null, null) // o som é tocado pelo serviço
            enableVibration(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val info = NotificationChannel(INFO_CHANNEL, "Lembretes de Salah", NotificationManager.IMPORTANCE_HIGH)
        manager(context).createNotificationChannels(listOf(playing, info))
    }

    private fun language(context: Context): AppLanguage {
        val saved = context.getSharedPreferences(AdhanAlarmScheduler.PREFS_NAME, Context.MODE_PRIVATE)
            .getString("app_language", null)
        return AppLanguage.values().firstOrNull { it.name == saved } ?: AppLanguage.PORTUGUESE
    }

    fun title(context: Context, prayerKey: String): String {
        val lang = language(context)
        val name = TranslationHelper.translatePrayerName(prayerKey, lang)
        return when (lang) {
            AppLanguage.PORTUGUESE -> "Está na hora da oração de $name"
            AppLanguage.ENGLISH -> "It is time for $name prayer"
            AppLanguage.FRENCH -> "C'est l'heure de la prière de $name"
            AppLanguage.ARABIC -> "حان الآن موعد صلاة $name"
            AppLanguage.SPANISH -> "Es hora de la oración de $name"
        }
    }

    private fun base(context: Context, channel: String): NotificationCompat.Builder {
        createChannels(context)
        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openApp)
    }

    fun playing(context: Context, prayerKey: String, prayerTime: String): Notification {
        val stop = PendingIntent.getService(
            context, 1,
            Intent(context, AdhanService::class.java).setAction(AdhanService.ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return base(context, PLAYING_CHANNEL)
            .setContentTitle(title(context, prayerKey))
            .setContentText("Horário: $prayerTime • Toque em Parar para silenciar")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(android.R.drawable.ic_media_pause, "Parar", stop)
            .build()
    }

    private fun showInfo(context: Context, title: String, text: String) {
        val notification = base(context, INFO_CHANNEL)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        try {
            manager(context).notify(INFO_ID, notification)
        } catch (e: SecurityException) {
            Log.w("AdhanNotifications", "Notificações não autorizadas", e)
        }
    }

    fun showPrayerTime(context: Context, prayerKey: String, prayerTime: String) =
        showInfo(context, title(context, prayerKey), "Horário: $prayerTime")

    fun showReminder(context: Context, prayerKey: String, prayerTime: String, minutes: Int) {
        val name = TranslationHelper.translatePrayerName(prayerKey, language(context))
        showInfo(context, "Faltam $minutes min para $name", "Horário: $prayerTime")
    }
}

/**
 * Serviço em primeiro plano que toca o adhan. Ao contrário de um BroadcastReceiver,
 * o Android não o mata a meio do áudio quando a app está fechada.
 */
class AdhanService : Service() {
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private val timeout = Runnable { finishWithNotice() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prayerKey = intent?.getStringExtra("prayer_key")
        if (intent?.action == ACTION_STOP || prayerKey == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        val prayerTime = intent.getStringExtra("prayer_time") ?: ""

        val notification = AdhanNotifications.playing(this, prayerKey, prayerTime)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    AdhanNotifications.PLAYING_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(AdhanNotifications.PLAYING_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Não foi possível iniciar o serviço do adhan", e)
            AdhanNotifications.showPrayerTime(this, prayerKey, prayerTime)
            stopSelf()
            return START_NOT_STICKY
        }

        AdhanState.current.value = ActiveAdhan(prayerKey, prayerTime)
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, MAX_DURATION_MS)
        play()
        return START_NOT_STICKY
    }

    private fun play() {
        val soundId = getSharedPreferences(AdhanAlarmScheduler.PREFS_NAME, Context.MODE_PRIVATE)
            .getString("adhan_sound", "adhan_mecca") ?: "adhan_mecca"
        val file = AdhanOfflineManager.getAdhanFile(this, AdhanAudioData.getOptionById(soundId))
        releasePlayer()
        if (file.length() > 5000) {
            try {
                player = newPlayer().apply {
                    setDataSource(file.absolutePath)
                    setOnCompletionListener { finishWithNotice() }
                    setOnErrorListener { _, _, _ ->
                        file.delete() // ficheiro estragado: será descarregado de novo
                        playSystemAlarm()
                        true
                    }
                    prepare()
                    start()
                }
                return
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao tocar o adhan descarregado", e)
                file.delete()
            }
        }
        playSystemAlarm()
    }

    /** Recurso quando o adhan ainda não foi descarregado. */
    private fun playSystemAlarm() {
        releasePlayer()
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            player = newPlayer().apply {
                setDataSource(this@AdhanService, uri)
                isLooping = true
                prepare()
                start()
            }
            // o alarme do sistema repete em ciclo: limita a 1 minuto
            handler.removeCallbacks(timeout)
            handler.postDelayed(timeout, 60_000L)
        } catch (e: Exception) {
            Log.e(TAG, "Falha ao tocar o alarme do sistema", e)
        }
    }

    private fun newPlayer() = MediaPlayer().apply {
        setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
    }

    private fun releasePlayer() {
        player?.release()
        player = null
    }

    private fun finishWithNotice() {
        AdhanState.current.value?.let {
            AdhanNotifications.showPrayerTime(this, it.prayerKey, it.prayerTime)
        }
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(timeout)
        releasePlayer()
        AdhanState.current.value = null
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AdhanService"
        private const val MAX_DURATION_MS = 6 * 60_000L
        const val ACTION_STOP = "com.example.ACTION_STOP_ADHAN"

        fun start(context: Context, prayerKey: String, prayerTime: String) {
            val intent = Intent(context, AdhanService::class.java)
                .putExtra("prayer_key", prayerKey)
                .putExtra("prayer_time", prayerTime)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                Log.e(TAG, "Arranque do adhan bloqueado pelo sistema", e)
                AdhanNotifications.showPrayerTime(context, prayerKey, prayerTime)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AdhanService::class.java))
        }
    }
}
