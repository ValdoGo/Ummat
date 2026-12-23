package com.example.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.util.TimeZone

data class AdhanReciterOption(
    val id: String,
    val name: String,
    val origin: String,
    val audioUrl: String,
    val localFileName: String
)

object AdhanAudioData {
    val options = listOf(
        AdhanReciterOption("abdul_basit", "Abdul Basit", "Egito / Clássico", "https://praytimes.org/audio/sunni/Abdul-Basit.mp3", "adhan_abdul_basit.mp3"),
        AdhanReciterOption("abdul_ghaffar", "Abdul Ghaffar", "Makkah / Tradicional", "https://praytimes.org/audio/sunni/Abdul-Ghaffar.mp3", "adhan_abdul_ghaffar.mp3"),
        AdhanReciterOption("abdul_hakam", "Abdul Hakam", "Egito / Melódico", "https://praytimes.org/audio/sunni/Abdul-Hakam.mp3", "adhan_abdul_hakam.mp3"),
        AdhanReciterOption("adhan_alaqsa", "Adhan Al-Aqsa", "Jerusalém / Al-Quds", "https://praytimes.org/audio/sunni/Adhan-Alaqsa.mp3", "adhan_alaqsa.mp3"),
        AdhanReciterOption("adhan_egypt", "Adhan Egypt", "Cairo / Al-Azhar", "https://praytimes.org/audio/sunni/Adhan-Egypt.mp3", "adhan_egypt.mp3"),
        AdhanReciterOption("adhan_halab", "Adhan Halab", "Aleppo / Sham", "https://praytimes.org/audio/sunni/Adhan-Halab.mp3", "adhan_halab.mp3"),
        AdhanReciterOption("adhan_madinah", "Adhan Madinah", "Al-Masjid An-Nabawi", "https://praytimes.org/audio/sunni/Adhan-Madinah.mp3", "adhan_madinah.mp3"),
        AdhanReciterOption("adhan_mecca", "Adhan Mecca", "Al-Masjid Al-Haram", "https://praytimes.org/audio/sunni/Adhan-Makkah.mp3", "adhan_mecca.mp3"),
        AdhanReciterOption("al_hussaini", "Al-Hussaini", "Egito / Clássico", "https://praytimes.org/audio/sunni/Al-Hussaini.mp3", "adhan_al_hussaini.mp3"),
        AdhanReciterOption("bakir_bash", "Bakir Bash", "Turquia / Otomano", "https://praytimes.org/audio/sunni/Bakir-Bash.mp3", "adhan_bakir_bash.mp3"),
        AdhanReciterOption("hafez", "Hafez", "Turquia / Istambul", "https://praytimes.org/audio/sunni/Hafez.mp3", "adhan_hafez.mp3"),
        AdhanReciterOption("hafiz_murad", "Hafiz Murad", "Turquia / Melódico", "https://praytimes.org/audio/sunni/Hafiz-Murad.mp3", "adhan_hafiz_murad.mp3"),
        AdhanReciterOption("minshawi", "Minshawi", "Muhammad Siddiq Al-Minshawi", "https://praytimes.org/audio/sunni/Menshawi.mp3", "adhan_minshawi.mp3"),
        AdhanReciterOption("naghshbandi", "Naghshbandi", "Sayyid Naqshbandi", "https://praytimes.org/audio/sunni/Naghshbandi.mp3", "adhan_naghshbandi.mp3"),
        AdhanReciterOption("saber", "Saber", "Mustafa Saber", "https://praytimes.org/audio/sunni/Saber.mp3", "adhan_saber.mp3"),
        AdhanReciterOption("sharif_doman", "Sharif Doman", "Damasco / Sham", "https://praytimes.org/audio/sunni/Sharif-Doman.mp3", "adhan_sharif_doman.mp3"),
        AdhanReciterOption("yusuf_islam", "Yusuf Islam", "Cat Stevens / UK", "https://praytimes.org/audio/sunni/Yusuf-Islam.mp3", "adhan_yusuf_islam.mp3")
    )

    fun getOptionById(id: String): AdhanReciterOption {
        return options.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) }
            ?: options[7] // Default to Mecca
    }
}

object AdhanOfflineManager {
    private const val TAG = "AdhanOfflineManager"

    fun getAdhanFile(context: Context, option: AdhanReciterOption): File {
        val dir = File(context.filesDir, "adhans")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, option.localFileName)
    }

    fun isAdhanCached(context: Context, option: AdhanReciterOption): Boolean {
        val file = getAdhanFile(context, option)
        return file.exists() && file.length() > 5000
    }

    suspend fun downloadAdhan(context: Context, option: AdhanReciterOption): Boolean = withContext(Dispatchers.IO) {
        try {
            val destFile = getAdhanFile(context, option)
            if (destFile.exists() && destFile.length() > 5000) {
                return@withContext true
            }
            val tempFile = File(destFile.parentFile, "${destFile.name}.tmp")
            val url = URL(option.audioUrl)
            val connection = url.openConnection()
            connection.connectTimeout = 15000
            connection.readTimeout = 25000
            connection.getInputStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (tempFile.length() > 5000) {
                if (destFile.exists()) destFile.delete()
                tempFile.renameTo(destFile)
                Log.d(TAG, "Adhan downloaded successfully: ${option.name}")
                true
            } else {
                tempFile.delete()
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to download adhan: ${option.name}", e)
            false
        }
    }

    fun prefetchSelectedAndAllAdhans(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            val prefReciter = context.getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE)
                .getString("adhan_sound", "adhan_mecca") ?: "adhan_mecca"
            val selectedOption = AdhanAudioData.getOptionById(prefReciter)
            downloadAdhan(context, selectedOption)

            // Download remaining adhans in background so all 17 become available offline
            for (option in AdhanAudioData.options) {
                if (option.id != selectedOption.id && !isAdhanCached(context, option)) {
                    downloadAdhan(context, option)
                }
            }
        }
    }
}

object AdhanAlarmScheduler {
    private const val TAG = "AdhanAlarmScheduler"
    const val PREFS_NAME = "ummah_prefs"
    const val ACTION_ADHAN = "com.example.ACTION_PRAYER_ALARM"
    const val ACTION_REMINDER = "com.example.ACTION_PRAYER_REMINDER"
    private const val ADHAN_CODE = 1000
    private const val REMINDER_CODE = 1100

    /**
     * Agenda o próximo adhan de cada salah a partir das preferências guardadas,
     * por isso funciona sem a app aberta (após tocar, reiniciar, mudar de fuso, etc).
     */
    fun scheduleAlarms(context: Context, after: Long = System.currentTimeMillis()) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        cancelAllAlarms(context)
        if (!prefs.getBoolean("is_adhan_enabled", true)) return

        // Sem localização guardada ainda: a app agenda assim que for aberta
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
            // setAlarmClock dispara na hora exata, mesmo em modo de poupança (Doze)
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

        if (intent.action == AdhanAlarmScheduler.ACTION_REMINDER) {
            AdhanNotifications.showReminder(
                context, prayerKey, prayerTime, intent.getIntExtra("advance_minutes", 0)
            )
        } else {
            AdhanService.start(context, prayerKey, prayerTime)
        }

        // Agenda já o dia seguinte, sem depender de a app ser aberta
        val triggerAt = intent.getLongExtra("trigger_at", 0L)
        AdhanAlarmScheduler.scheduleAlarms(context, maxOf(triggerAt, System.currentTimeMillis()) + 60_000L)
    }
}

/** Reagenda após reiniciar o telefone, atualizar a app ou mudar a hora/fuso. */
class AdhanBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        AdhanAlarmScheduler.scheduleAlarms(context)
    }
}
