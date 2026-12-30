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
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity

/**
 * Serviço com notificação fixa. Alguns telefones (ex.: ZTE) fecham à força as apps retiradas das
 * recentes e apagam os alarmes; com um serviço visível isso é menos provável.
 */
class KeepAliveService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    /** A cada minuto com o telefone acordado, e ao ligar o ecrã, confirma que os alarmes existem. */
    private val watcher = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) = AdhanAlarmScheduler.watchdog(context)
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, watcher, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(ID, notification(this), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(ID, notification(this))
            }
        } catch (e: Exception) {
            AppLog.add(this, "ERRO ao manter o adhan ativo: $e")
            stopSelf()
            return START_NOT_STICKY
        }
        if (!running) AppLog.add(this, "Serviço \"Adhan ativo\" ligado")
        running = true
        // Se o sistema o reiniciou depois de falta de memória, volta a marcar os alarmes
        if (intent == null) AdhanAlarmScheduler.scheduleAlarms(this)
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        AppLog.add(this, "App retirada das recentes (o serviço continua)")
        AdhanAlarmScheduler.scheduleAlarms(this)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(watcher) }
        running = false
        AppLog.add(this, "Serviço \"Adhan ativo\" desligado")
        super.onDestroy()
    }

    companion object {
        private const val ID = 790
        private const val CHANNEL = "adhan_ativo"

        @Volatile
        var running = false
            private set

        private fun prefs(context: Context) =
            context.getSharedPreferences(AdhanAlarmScheduler.PREFS_NAME, Context.MODE_PRIVATE)

        fun enabled(context: Context) = prefs(context).getBoolean("keep_alive", true)

        fun setEnabled(context: Context, value: Boolean) {
            prefs(context).edit().putBoolean("keep_alive", value).apply()
            refresh(context)
        }

        /** Liga ou desliga o serviço conforme as definições. */
        fun refresh(context: Context) {
            val intent = Intent(context, KeepAliveService::class.java)
            if (!enabled(context) || !prefs(context).getBoolean("is_adhan_enabled", true)) {
                context.stopService(intent)
                return
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                AppLog.add(context, "O sistema não deixou ligar o serviço agora: $e")
            }
        }

        /** Atualiza o texto da notificação depois de marcar os alarmes. */
        fun update(context: Context) {
            if (!running) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            runCatching { manager.notify(ID, notification(context)) }
        }

        private fun notification(context: Context): Notification {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(CHANNEL, "Adhan ativo", NotificationManager.IMPORTANCE_LOW)
                channel.setShowBadge(false)
                (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                    .createNotificationChannel(channel)
            }
            val at = prefs(context).getLong("adhan_next_at", 0L)
            val key = prefs(context).getString("adhan_next_key", null)
            val text = if (at > 0 && key != null) {
                "Próximo: ${key.replaceFirstChar { it.uppercase() }} às ${AppLog.time(at, "HH:mm")}"
            } else {
                "À espera da próxima salah"
            }
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
            )
            return NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Adhan ativo")
                .setContentText(text)
                .setContentIntent(open)
                .setOngoing(true)
                .setShowWhen(false)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .build()
        }
    }
}
