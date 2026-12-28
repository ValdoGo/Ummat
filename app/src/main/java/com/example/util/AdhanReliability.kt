package com.example.util

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** O que o telefone precisa de permitir para o adhan tocar com a app fechada. */
object AdhanReliability {
    fun notificationsAllowed(context: Context) = NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun batteryUnrestricted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return power.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun exactAlarmsAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
    }

    private fun packageUri(context: Context) = Uri.parse("package:${context.packageName}")

    private fun appDetails(context: Context) =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri(context))

    /** Abre o primeiro ecrã que o telefone aceitar. */
    private fun open(context: Context, vararg intents: Intent) {
        for (intent in intents) {
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (e: Exception) {
                // Este telefone não tem este ecrã: tenta o seguinte
            }
        }
    }

    @SuppressLint("BatteryLife") // Um despertador de salah tem de tocar à hora certa
    fun askBatteryExemption(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        open(
            context,
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri(context)),
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            appDetails(context)
        )
    }

    fun openNotificationSettings(context: Context) {
        val settings = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            appDetails(context)
        }
        open(context, settings, appDetails(context))
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        open(context, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri(context)), appDetails(context))
    }

    /** Ecrãs de "arranque automático" dos fabricantes que fecham as apps em segundo plano. */
    fun openAutoStartSettings(context: Context) {
        val screens = listOf(
            "com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity",
            "com.transsion.phonemanager" to "com.itel.autobootmanager.activity.AutoBootMgrActivity",
            "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
            "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
            "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
        ).map { (pkg, screen) -> Intent().setComponent(ComponentName(pkg, screen)) }
        open(context, *(screens + appDetails(context)).toTypedArray())
    }

    private val names = mapOf(
        "fajr" to "Fajr", "dhuhr" to "Dhuhr", "asr" to "Asr", "maghrib" to "Maghrib", "isha" to "Isha"
    )

    private fun describe(context: Context, atKey: String, prayerKey: String): String? {
        val prefs = context.getSharedPreferences(AdhanAlarmScheduler.PREFS_NAME, Context.MODE_PRIVATE)
        val at = prefs.getLong(atKey, 0L)
        if (at == 0L) return null
        fun day(time: Long) = Calendar.getInstance().run {
            timeInMillis = time
            get(Calendar.YEAR) * 1000 + get(Calendar.DAY_OF_YEAR)
        }
        val pattern = if (day(at) == day(System.currentTimeMillis())) "'hoje às' HH:mm" else "dd/MM 'às' HH:mm"
        val name = names[prefs.getString(prayerKey, null)] ?: return null
        return "$name, ${SimpleDateFormat(pattern, Locale.US).format(Date(at))}"
    }

    fun nextAlarm(context: Context) = describe(context, "adhan_next_at", "adhan_next_key")

    fun lastAlarm(context: Context) = describe(context, "adhan_last_at", "adhan_last_key")
}
