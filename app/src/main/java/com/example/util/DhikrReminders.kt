package com.example.util

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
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
import java.util.Calendar

data class DhikrReminder(
    val id: Int,
    val hour: Int,
    val minute: Int,
    /** Um bit por dia da semana, a começar no domingo. */
    val days: Int = 127,
    val dhikr: String,
    val target: Int = 33,
    val adhan: Boolean = true,
    val enabled: Boolean = true
) {
    val time get() = "%02d:%02d".format(hour, minute)

    /** Próxima hora marcada depois de [now], ou null se não houver dias escolhidos. */
    fun next(now: Long): Long? = (0..7).firstNotNullOfOrNull { offset ->
        val at = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_MONTH, offset)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        at.timeInMillis.takeIf { it > now && days and (1 shl (at.get(Calendar.DAY_OF_WEEK) - 1)) != 0 }
    }
}

object DhikrReminders {
    const val ACTION_FIRE = "com.example.ACTION_DHIKR"
    const val ACTION_SNOOZE = "com.example.ACTION_DHIKR_SNOOZE"
    const val EXTRA_ID = "dhikr_reminder_id"
    private const val KEY = "dhikr_reminders"

    private fun prefs(context: Context) =
        context.getSharedPreferences(AdhanAlarmScheduler.PREFS_NAME, Context.MODE_PRIVATE)

    fun list(context: Context): List<DhikrReminder> = prefs(context).getStringSet(KEY, emptySet()).orEmpty()
        .mapNotNull { line ->
            val p = line.split("|")
            runCatching {
                DhikrReminder(
                    p[0].toInt(), p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4], p[5].toInt(),
                    p[6].toBoolean(), p[7].toBoolean()
                )
            }.getOrNull()
        }
        .sortedBy { it.hour * 60 + it.minute }

    private fun store(context: Context, items: List<DhikrReminder>) {
        val lines = items.map {
            listOf(it.id, it.hour, it.minute, it.days, it.dhikr, it.target, it.adhan, it.enabled).joinToString("|")
        }
        prefs(context).edit().putStringSet(KEY, lines.toSet()).apply()
    }

    fun save(context: Context, reminder: DhikrReminder) {
        store(context, list(context).filterNot { it.id == reminder.id } + reminder)
        schedule(context, reminder)
    }

    fun delete(context: Context, reminder: DhikrReminder) {
        store(context, list(context).filterNot { it.id == reminder.id })
        schedule(context, reminder.copy(enabled = false))
    }

    fun scheduleAll(context: Context) = list(context).forEach { schedule(context, it) }

    private fun pending(context: Context, id: Int, snooze: Boolean): PendingIntent = PendingIntent.getBroadcast(
        context,
        (if (snooze) 3500 else 3000) + id,
        Intent(context, DhikrReminderReceiver::class.java).setAction(ACTION_FIRE).putExtra(EXTRA_ID, id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun schedule(context: Context, reminder: DhikrReminder) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = pending(context, reminder.id, false)
        val at = reminder.next(System.currentTimeMillis())
        if (!reminder.enabled || at == null) {
            manager.cancel(intent)
            manager.cancel(pending(context, reminder.id, true))
        } else {
            setAlarm(context, manager, at, intent)
        }
    }

    fun snooze(context: Context, id: Int) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        setAlarm(context, manager, System.currentTimeMillis() + 10 * 60_000L, pending(context, id, true))
    }

    private fun setAlarm(context: Context, manager: AlarmManager, at: Long, intent: PendingIntent) {
        try {
            val show = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
            )
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), intent)
        } catch (e: SecurityException) {
            manager.set(AlarmManager.RTC_WAKEUP, at, intent)
        }
    }
}

/** Toca o lembrete e volta a marcar os alarmes depois de reiniciar ou mudar a hora. */
class DhikrReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val id = intent?.getIntExtra(DhikrReminders.EXTRA_ID, -1) ?: -1
        when (intent?.action) {
            DhikrReminders.ACTION_SNOOZE -> {
                context.stopService(Intent(context, DhikrService::class.java))
                DhikrReminders.snooze(context, id)
            }
            DhikrReminders.ACTION_FIRE -> {
                DhikrReminders.scheduleAll(context)
                val prefs = context.getSharedPreferences(AdhanAlarmScheduler.PREFS_NAME, Context.MODE_PRIVATE)
                val now = System.currentTimeMillis()
                // A salah tem prioridade: o lembrete passa para 10 minutos depois
                val nearSalah = AdhanState.current.value != null ||
                    kotlin.math.abs(prefs.getLong("adhan_next_at", 0L) - now) < 5 * 60_000L ||
                    now - prefs.getLong("adhan_last_at", 0L) < 5 * 60_000L
                if (nearSalah) DhikrReminders.snooze(context, id) else DhikrService.start(context, id)
            }
            else -> DhikrReminders.scheduleAll(context)
        }
    }
}

class DhikrService : Service() {
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private val timeout = Runnable { finish() }
    private var current: DhikrReminder? = null
    private val focus = AudioManager.OnAudioFocusChangeListener { if (it < 0) finish() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            finish()
            return START_NOT_STICKY
        }
        val id = intent?.getIntExtra(DhikrReminders.EXTRA_ID, -1) ?: -1
        val reminder = DhikrReminders.list(this).firstOrNull { it.id == id }
        if (reminder == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        current = reminder
        try {
            val notification = notification(reminder, true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(PLAYING_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(PLAYING_ID, notification)
            }
        } catch (e: Exception) {
            Log.e("DhikrService", "Não foi possível iniciar o lembrete", e)
            stopSelf()
            return START_NOT_STICKY
        }
        play(reminder)
        return START_NOT_STICKY
    }

    private fun play(reminder: DhikrReminder) {
        @Suppress("DEPRECATION")
        (getSystemService(Context.AUDIO_SERVICE) as AudioManager)
            .requestAudioFocus(focus, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        player?.release()
        try {
            val next = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
            }
            player = next
            val sound = getSharedPreferences(AdhanAlarmScheduler.PREFS_NAME, Context.MODE_PRIVATE)
                .getString("adhan_sound", AdhanAudioData.DEFAULT_ID) ?: AdhanAudioData.DEFAULT_ID
            val asset = if (reminder.adhan) {
                AdhanAudioData.openAsset(this, AdhanAudioData.getOptionById(sound))
            } else {
                null
            }
            if (asset != null) {
                asset.use { next.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            } else {
                next.setDataSource(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            }
            next.setOnCompletionListener { finish() }
            next.prepare()
            next.start()
            handler.removeCallbacks(timeout)
            handler.postDelayed(timeout, 6 * 60_000L)
        } catch (e: Exception) {
            Log.e("DhikrService", "Falha ao tocar o lembrete", e)
            finish()
        }
    }

    /** Pára o som e deixa a notificação, para se poder começar o dhikr depois. */
    private fun finish() {
        val reminder = current
        stopForeground(STOP_FOREGROUND_REMOVE)
        if (reminder != null) {
            runCatching {
                getSystemService(NotificationManager::class.java).notify(DONE_ID, notification(reminder, false))
            }
        }
        stopSelf()
    }

    private fun notification(reminder: DhikrReminder, playing: Boolean): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL, "Lembretes de dhikr", NotificationManager.IMPORTANCE_HIGH)
            channel.setSound(null, null)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val open = PendingIntent.getActivity(
            this, 4000 + reminder.id,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(DhikrReminders.EXTRA_ID, reminder.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(applicationInfo.icon)
            .setContentTitle("Hora do dhikr")
            .setContentText("${reminder.dhikr} · meta ${reminder.target}")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open)
            .setAutoCancel(true)
            .addAction(0, "Começar", open)
        if (playing) {
            val snooze = PendingIntent.getBroadcast(
                this, 4200 + reminder.id,
                Intent(this, DhikrReminderReceiver::class.java)
                    .setAction(DhikrReminders.ACTION_SNOOZE)
                    .putExtra(DhikrReminders.EXTRA_ID, reminder.id),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val stop = PendingIntent.getService(
                this, 4400, Intent(this, DhikrService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setOngoing(true).addAction(0, "Adiar 10 min", snooze).addAction(0, "Parar", stop)
        }
        return builder.build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(timeout)
        player?.release()
        player = null
        @Suppress("DEPRECATION")
        (getSystemService(Context.AUDIO_SERVICE) as AudioManager).abandonAudioFocus(focus)
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "dhikr_reminders"
        private const val PLAYING_ID = 4001
        private const val DONE_ID = 4002
        const val ACTION_STOP = "com.example.ACTION_STOP_DHIKR"

        fun start(context: Context, id: Int) {
            val intent = Intent(context, DhikrService::class.java).putExtra(DhikrReminders.EXTRA_ID, id)
            runCatching { ContextCompat.startForegroundService(context, intent) }
                .onFailure { Log.e("DhikrService", "Arranque bloqueado pelo sistema", it) }
        }
    }
}
