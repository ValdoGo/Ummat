package com.example.util

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.ApplicationExitInfo
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.PowerManager
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Registo do que a app faz, guardado no telefone, mesmo quando é acordada em segundo plano. */
object AppLog {
    private const val MAX_BYTES = 400_000L

    private fun file(context: Context) = File(context.applicationContext.filesDir, "adhan_log.txt")

    fun time(at: Long, pattern: String = "dd/MM HH:mm:ss"): String = SimpleDateFormat(pattern, Locale.US).format(Date(at))

    @Synchronized
    fun add(context: Context, message: String) {
        Log.i("UmmahLog", message)
        runCatching {
            val log = file(context)
            if (log.length() > MAX_BYTES) {
                val lines = log.readLines()
                log.writeText(lines.drop(lines.size / 2).joinToString("\n", postfix = "\n"))
            }
            log.appendText("${time(System.currentTimeMillis())}  $message\n")
        }
    }

    @Synchronized
    fun read(context: Context): List<String> = runCatching { file(context).readLines() }.getOrDefault(emptyList())

    @Synchronized
    fun clear(context: Context) {
        file(context).delete()
    }

    /** Estado do telefone que pode calar ou atrasar o adhan. */
    fun phoneState(context: Context): String = runCatching {
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val notifications = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        buildList {
            add("bateria sem restrições=${yes(AdhanReliability.batteryUnrestricted(context))}")
            add("notificações=${yes(AdhanReliability.notificationsAllowed(context))}")
            add("alarmes exatos=${yes(AdhanReliability.exactAlarmsAllowed(context))}")
            add("volume de alarme=${audio.getStreamVolume(AudioManager.STREAM_ALARM)}/${audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)}")
            add("poupança de energia=${yes(power.isPowerSaveMode)}")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                add("repouso=${yes(power.isDeviceIdleMode)}")
                add("não incomodar=${yes(notifications.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL)}")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val activity = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                add("restrita em 2.º plano=${yes(activity.isBackgroundRestricted)}")
                val usage = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
                add("grupo de uso=${usage.appStandbyBucket}")
            }
        }.joinToString(", ")
    }.getOrDefault("estado do telefone indisponível")

    private fun yes(value: Boolean) = if (value) "sim" else "não"

    /** Porque é que o Android fechou a app desde a última vez. */
    fun logExitReasons(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        runCatching {
            val prefs = context.getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE)
            val since = prefs.getLong("log_exit_at", 0L)
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val exits = manager.getHistoricalProcessExitReasons(null, 0, 5).filter { it.timestamp > since }
            exits.reversed().forEach {
                val reason = when (it.reason) {
                    ApplicationExitInfo.REASON_USER_REQUESTED -> "FECHADA À FORÇA (pela pessoa ou pelo telefone)"
                    ApplicationExitInfo.REASON_LOW_MEMORY -> "falta de memória"
                    ApplicationExitInfo.REASON_CRASH, ApplicationExitInfo.REASON_CRASH_NATIVE -> "erro da app"
                    ApplicationExitInfo.REASON_ANR -> "app bloqueada"
                    ApplicationExitInfo.REASON_SIGNALED -> "terminada pelo sistema"
                    ApplicationExitInfo.REASON_PACKAGE_UPDATED -> "app atualizada"
                    else -> "motivo ${it.reason}"
                }
                add(context, "A app tinha sido fechada às ${time(it.timestamp)}: $reason ${it.description.orEmpty()}")
            }
            exits.firstOrNull()?.let { prefs.edit().putLong("log_exit_at", it.timestamp).apply() }
        }
    }
}

/** De 5 em 5 minutos anota quanto falta para o adhan. Buracos no registo mostram quando a app foi parada. */
class LogHeartbeatReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (enabled(context)) beat(context)
        AdhanAlarmScheduler.watchdog(context)
        if (!KeepAliveService.running) KeepAliveService.refresh(context)
        schedule(context)
    }

    companion object {
        private const val CODE = 1400
        private const val INTERVAL = 5 * 60_000L

        private fun prefs(context: Context) = context.getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE)

        fun enabled(context: Context) = prefs(context).getBoolean("log_heartbeat", true)

        fun setEnabled(context: Context, value: Boolean) {
            prefs(context).edit().putBoolean("log_heartbeat", value).remove("log_beat_at").apply()
            AppLog.add(context, if (value) "Registo a cada 5 min ligado" else "Registo a cada 5 min desligado")
            schedule(context)
        }

        private fun pending(context: Context) = PendingIntent.getBroadcast(
            context, CODE, Intent(context, LogHeartbeatReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        fun schedule(context: Context) {
            // Corre mesmo com o registo desligado, porque também repõe alarmes apagados
            val alarms = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val at = System.currentTimeMillis() + INTERVAL
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(context))
                } else {
                    alarms.setExact(AlarmManager.RTC_WAKEUP, at, pending(context))
                }
            } catch (e: SecurityException) {
                AppLog.add(context, "Sem permissão para o registo periódico")
            }
        }

        fun beat(context: Context, now: Long = System.currentTimeMillis()) {
            val prefs = prefs(context)
            val previous = prefs.getLong("log_beat_at", 0L)
            if (previous > 0 && now - previous > 12 * 60_000L) {
                AppLog.add(context, "BURACO: ${(now - previous) / 60_000} min sem registos (repouso profundo, app parada ou telefone desligado)")
            }
            prefs.edit().putLong("log_beat_at", now).apply()

            val at = prefs.getLong("adhan_next_at", 0L)
            val status = when {
                !prefs.getBoolean("is_adhan_enabled", true) -> "adhan desligado em Ajustes"
                at == 0L -> "NENHUM adhan marcado"
                at < now - 60_000L -> "ATENÇÃO: o adhan de ${prefs.getString("adhan_next_key", "?")} das ${AppLog.time(at, "HH:mm")} passou sem disparar"
                else -> "faltam ${(at - now) / 60_000} min para ${prefs.getString("adhan_next_key", "?")} (${AppLog.time(at, "HH:mm")})"
            }
            val set = if (AdhanAlarmScheduler.hasAlarms(context)) "alarmes marcados" else "SEM alarmes marcados"
            val service = if (KeepAliveService.running) "serviço ativo" else "serviço parado"
            AppLog.add(context, "Vivo: $status · $set · $service")
        }
    }
}
