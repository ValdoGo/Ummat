package com.example

import android.app.Application
import android.os.Build
import com.example.util.AdhanAlarmScheduler
import com.example.util.AppLog
import com.example.util.KeepAliveService
import com.example.util.LogHeartbeatReceiver

/** Corre sempre que o processo arranca: ao abrir a app ou quando um alarme a acorda. */
class UmmahApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            AppLog.add(this, "ERRO que fechou a app: ${error.stackTraceToString().take(1500)}")
            previous?.uncaughtException(thread, error)
        }
        val version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull()
        AppLog.add(this, "── App iniciada · v$version · ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}")
        AppLog.logExitReasons(this)
        val prefs = getSharedPreferences(AdhanAlarmScheduler.PREFS_NAME, MODE_PRIVATE)
        val nextAt = prefs.getLong("adhan_next_at", 0L)
        if (nextAt > 0 && !AdhanAlarmScheduler.hasAlarms(this)) {
            AppLog.add(this, "ATENÇÃO: os alarmes do adhan tinham sido apagados (app forçada a parar ou telefone reiniciado)")
            if (nextAt < System.currentTimeMillis() - 60_000L && prefs.getLong("adhan_last_at", 0L) < nextAt) {
                AppLog.add(this, "ATENÇÃO: o adhan das ${AppLog.time(nextAt, "HH:mm")} não tocou")
            }
        }
        AppLog.add(this, AppLog.phoneState(this))
        LogHeartbeatReceiver.schedule(this)
        KeepAliveService.refresh(this)
    }
}
