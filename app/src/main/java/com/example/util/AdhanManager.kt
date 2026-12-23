package com.example.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.AssetFileDescriptor
import android.os.Build
import android.util.Log
import com.example.MainActivity
import java.util.TimeZone

data class AdhanReciterOption(
    val id: String,
    val name: String,
    val origin: String,
    /** Asset path relative to assets/, e.g. adhans/adhan1.mp3 */
    val assetPath: String
) {
    /** Compat: old UI used audioUrl — agora offline via assetPath */
    val audioUrl: String get() = "asset:///$assetPath"
    val localFileName: String get() = assetPath.substringAfterLast('/')
}

object AdhanAudioData {
    /**
     * Áudios embutidos no APK (assets/adhans/).
     * adhan1 = ficheiro 8e9025f379f2 (default)
     */
    val options = listOf(
        AdhanReciterOption("adhan1", "Adhan 1", "Offline", "adhans/adhan1.mp3"),
        AdhanReciterOption("adhan2", "Adhan 2", "Offline", "adhans/adhan2.mp3"),
        AdhanReciterOption("adhan3", "Adhan 3", "Offline", "adhans/adhan3.mp3"),
        AdhanReciterOption("adhan4", "Adhan 4", "Offline", "adhans/adhan4.mp3"),
        AdhanReciterOption("adhan5", "Adhan 5", "Offline", "adhans/adhan5.mp3"),
        AdhanReciterOption("adhan6", "Adhan 6", "Offline", "adhans/adhan6.mp3"),
        AdhanReciterOption("adhan7", "Adhan 7", "Offline", "adhans/adhan7.mp3"),
        AdhanReciterOption("adhan8", "Adhan 8", "Offline", "adhans/adhan8.mp3"),
        AdhanReciterOption("adhan9", "Adhan 9", "Offline", "adhans/adhan9.mp3"),
        AdhanReciterOption("adhan10", "Adhan 10", "Offline", "adhans/adhan10.mp3"),
        AdhanReciterOption("adhan11", "Adhan 11", "Offline", "adhans/adhan11.mp3"),
        AdhanReciterOption("adhan12", "Adhan 12", "Offline", "adhans/adhan12.mp3"),
        AdhanReciterOption("adhan13", "Adhan 13", "Offline", "adhans/adhan13.mp3")
    )

    const val DEFAULT_ID = "adhan1"

    fun getOptionById(id: String): AdhanReciterOption {
        return options.firstOrNull {
            it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true)
        } ?: options.first()
    }

    fun openAsset(context: Context, option: AdhanReciterOption): AssetFileDescriptor? {
        return try {
            context.assets.openFd(option.assetPath)
        } catch (e: Exception) {
            Log.e("AdhanAudioData", "Asset em falta: ${option.assetPath}", e)
            null
        }
    }

    fun isAssetAvailable(context: Context, option: AdhanReciterOption): Boolean {
        return try {
            context.assets.openFd(option.assetPath).use { true }
        } catch (_: Exception) {
            false
        }
    }
}

object AdhanOfflineManager {
    fun prefetchSelectedAndAllAdhans(context: Context) {
        Log.d("AdhanOfflineManager", "Adhans offline via assets (sem download)")
    }

    /** Compat: já não descarrega — áudio está no APK */
    suspend fun downloadAdhan(context: Context, option: AdhanReciterOption): Boolean {
        return AdhanAudioData.isAssetAvailable(context, option)
    }
}

object AdhanAlarmScheduler {
    private const val TAG = "AdhanAlarmScheduler"
    const val PREFS_NAME = "ummah_prefs"
    const val ACTION_ADHAN = "com.example.ACTION_PRAYER_ALARM"
    const val ACTION_REMINDER = "com.example.ACTION_PRAYER_REMINDER"
    private const val ADHAN_CODE = 1000
    private const val REMINDER_CODE = 1100

    fun scheduleAlarms(context: Context, after: Long = System.currentTimeMillis()) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        cancelAllAlarms(context)
        if (!prefs.getBoolean("is_adhan_enabled", true)) return

        val lat = prefs.getString("loc_lat", null)?.toDoubleOrNull() ?: return
        val lng = prefs.getString("loc_lng", null)?.toDoubleOrNull() ?: return
        val tz = TimeZone.getTimeZone(prefs.getString("loc_tz", null) ?: TimeZone.getDefault().id)
        val method = prefs.getString("calc_method", "MuslimWorldLeague") ?: "MuslimWorldLeague"
        val madhab = prefs.getString("madhab", "Shafi") ?: "Shafi"
        val advance = prefs.getInt("adhan_advance_minutes", 0)
        val overrides = PrayerCalculator.KEYS.mapNotNull { key ->
            prefs.getString("override_$key", null)?.let { key to it }
        }.toMap()

        PrayerCalculator.SALAH.forEachIndexed { index, key ->
            PrayerCalculator.nextOccurrence(key, after, lat, lng, tz, method, madhab, overrides)?.let {
                setAlarm(context, alarmManager, ADHAN_CODE + index, ACTION_ADHAN, key, it, tz, 0)
            }
            if (advance > 0) {
                PrayerCalculator.nextOccurrence(key, after, lat, lng, tz, method, madhab, overrides, advance)?.let {
                    setAlarm(context, alarmManager, REMINDER_CODE + index, ACTION_REMINDER, key, it, tz, advance)
                }
            }
        }
    }

    private fun setAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        alarmAction: String,
        prayerKey: String,
        triggerAt: Long,
        tz: TimeZone,
        advance: Int
    ) {
        val prayerAt = java.util.Calendar.getInstance(tz).apply { timeInMillis = triggerAt + advance * 60_000L }
        val prayerTime = PrayerCalculator.format(
            prayerAt.get(java.util.Calendar.HOUR_OF_DAY) * 60 + prayerAt.get(java.util.Calendar.MINUTE)
        )
        val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
            action = alarmAction
            putExtra("prayer_key", prayerKey)
            putExtra("prayer_time", prayerTime)
            putExtra("advance_minutes", advance)
            putExtra("trigger_at", triggerAt)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            val showApp = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showApp), pendingIntent)
        } catch (e: SecurityException) {
            Log.e(TAG, "Sem permissão para alarmes exatos", e)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        }
    }

    fun cancelAllAlarms(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        for (code in (ADHAN_CODE..ADHAN_CODE + 6) + (REMINDER_CODE..REMINDER_CODE + 6)) {
            val pendingIntent = PendingIntent.getBroadcast(
                context, code, Intent(context, AdhanAlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            ) ?: continue
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}

class AdhanAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prayerKey = intent?.getStringExtra("prayer_key") ?: return
        val prayerTime = intent.getStringExtra("prayer_time") ?: ""

        val advance = intent.getIntExtra("advance_minutes", 0)
        val prayerAt = intent.getLongExtra("trigger_at", 0L) + advance * 60_000L
        val prefs = context.getSharedPreferences(AdhanAlarmScheduler.PREFS_NAME, Context.MODE_PRIVATE)
        val playedKey = "adhan_played_$prayerKey"

        if (intent.action == AdhanAlarmScheduler.ACTION_REMINDER) {
            // O adhan toca N minutos antes da salah
            prefs.edit().putLong(playedKey, prayerAt).apply()
            AdhanService.start(context, prayerKey, prayerTime)
        } else if (kotlin.math.abs(prefs.getLong(playedKey, 0L) - prayerAt) < 90_000L) {
            // Já tocou com antecedência: na hora certa só notifica
            AdhanNotifications.showPrayerTime(context, prayerKey, prayerTime)
        } else {
            AdhanService.start(context, prayerKey, prayerTime)
        }

        val triggerAt = intent.getLongExtra("trigger_at", 0L)
        AdhanAlarmScheduler.scheduleAlarms(context, maxOf(triggerAt, System.currentTimeMillis()) + 60_000L)
    }
}

class AdhanBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        AdhanAlarmScheduler.scheduleAlarms(context)
    }
}
