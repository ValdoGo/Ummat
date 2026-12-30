package com.example.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.AssetFileDescriptor
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.MainActivity
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AdhanReciterOption(
    val id: String,
    val name: String,
    val origin: String,
    val remoteUrl: String,
    val localFileName: String,
    /** Vem dentro do APK (assets/adhan), por isso não precisa de internet. */
    val bundled: Boolean = false
) {
    /** Ficheiro guardado, se já existir; senão o endereço online. */
    val audioUrl: String
        get() = AdhanOfflineManager.directory
            ?.let { File(it, localFileName) }
            ?.takeIf { it.exists() }
            ?.absolutePath ?: remoteUrl

    val assetPath: String get() = localFileName
}

object AdhanAudioData {
    private const val BASE = "https://praytimes.org/audio/sunni"

    private fun option(id: String, name: String, origin: String, remote: String, bundled: Boolean = false) =
        AdhanReciterOption(id, name, origin, "$BASE/$remote.mp3", "$id.mp3", bundled)

    /** "adhan1" é o id por defeito guardado pela app; corresponde a Mecca. */
    const val DEFAULT_ID = "adhan1"

    val options = listOf(
        option(DEFAULT_ID, "Adhan Mecca", "Al-Masjid Al-Haram", "Adhan-Makkah", bundled = true),
        option("adhan_madinah", "Adhan Madinah", "Al-Masjid An-Nabawi", "Adhan-Madinah", bundled = true),
        option("adhan_alaqsa", "Adhan Al-Aqsa", "Jerusalém / Al-Quds", "Adhan-Alaqsa"),
        option("adhan_egypt", "Adhan Egypt", "Cairo / Al-Azhar", "Adhan-Egypt"),
        option("adhan_halab", "Adhan Halab", "Aleppo / Sham", "Adhan-Halab"),
        option("abdul_basit", "Abdul Basit", "Egito / Clássico", "Abdul-Basit"),
        option("abdul_ghaffar", "Abdul Ghaffar", "Makkah / Tradicional", "Abdul-Ghaffar"),
        option("abdul_hakam", "Abdul Hakam", "Egito / Melódico", "Abdul-Hakam"),
        option("al_hussaini", "Al-Hussaini", "Egito / Clássico", "Al-Hussaini"),
        option("bakir_bash", "Bakir Bash", "Turquia / Otomano", "Bakir-Bash"),
        option("hafez", "Hafez", "Turquia / Istambul", "Hafez"),
        option("hafiz_murad", "Hafiz Murad", "Turquia / Melódico", "Hafiz-Murad"),
        option("naghshbandi", "Naghshbandi", "Sayyid Naqshbandi", "Naghshbandi"),
        option("saber", "Saber", "Mustafa Saber", "Saber"),
        option("sharif_doman", "Sharif Doman", "Damasco / Sham", "Sharif-Doman"),
        option("yusuf_islam", "Yusuf Islam", "Cat Stevens / UK", "Yusuf-Islam")
    )

    fun getOptionById(id: String): AdhanReciterOption {
        return options.firstOrNull {
            it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true)
        } ?: options.first()
    }

    /** Abre o áudio guardado: a voz escolhida ou, se faltar, outra já descarregada. */
    fun openAsset(context: Context, option: AdhanReciterOption): AssetFileDescriptor? {
        val file = (listOf(option) + options)
            .map { AdhanOfflineManager.file(context, it) }
            .firstOrNull { it.exists() } ?: return null
        return try {
            AssetFileDescriptor(
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY), 0, file.length()
            )
        } catch (e: Exception) {
            Log.e("AdhanAudioData", "Não foi possível abrir ${file.name}", e)
            null
        }
    }
}

data class AdhanDownload(val done: Int, val total: Int, val running: Boolean)

object AdhanOfflineManager {
    private const val TAG = "AdhanOfflineManager"

    @Volatile
    var directory: File? = null
        private set

    private val _progress = MutableStateFlow(AdhanDownload(0, AdhanAudioData.options.size, false))
    val progress: StateFlow<AdhanDownload> = _progress.asStateFlow()

    private val running = AtomicBoolean(false)
    private var watching = false

    fun file(context: Context, option: AdhanReciterOption): File {
        val dir = File(context.filesDir, "adhans").apply { mkdirs() }
        directory = dir
        val target = File(dir, option.localFileName)
        if (option.bundled && !target.exists()) installBundled(context, option, target)
        return target
    }

    /** Copia o adhan que vem no APK para a pasta dos adhans. */
    @Synchronized
    private fun installBundled(context: Context, option: AdhanReciterOption, target: File) {
        if (target.exists()) return
        val temp = File(target.parentFile, "${target.name}.apk.tmp")
        try {
            context.assets.open("adhan/${option.localFileName}").use { input ->
                temp.outputStream().use { input.copyTo(it) }
            }
            temp.renameTo(target)
        } catch (e: Exception) {
            Log.w(TAG, "Adhan incluído indisponível: ${option.name}", e)
        } finally {
            temp.delete()
        }
    }

    /** Fica à espera de internet (dados ou Wi-Fi) e descarrega o que faltar. */
    @Synchronized
    fun prefetchSelectedAndAllAdhans(context: Context) {
        val app = context.applicationContext
        publish(app, running.get())
        if (watching) return
        val connectivity = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            connectivity.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = downloadAll(app)
            })
            watching = true
        } catch (e: Exception) {
            Log.w(TAG, "Não foi possível vigiar a ligação", e)
            downloadAll(app)
        }
    }

    fun downloadAll(context: Context) {
        val app = context.applicationContext
        if (!running.compareAndSet(false, true)) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                publish(app, true)
                val selected = AdhanAudioData.getOptionById(
                    app.getSharedPreferences(AdhanAlarmScheduler.PREFS_NAME, Context.MODE_PRIVATE)
                        .getString("adhan_sound", AdhanAudioData.DEFAULT_ID) ?: AdhanAudioData.DEFAULT_ID
                )
                for (option in (listOf(selected) + AdhanAudioData.options).distinct()) {
                    fetch(app, option)
                    publish(app, true)
                }
            } finally {
                running.set(false)
                publish(app, false)
            }
        }
    }

    suspend fun downloadAdhan(context: Context, option: AdhanReciterOption): Boolean =
        withContext(Dispatchers.IO) {
            fetch(context.applicationContext, option).also { publish(context, running.get()) }
        }

    private fun publish(context: Context, isRunning: Boolean) {
        val done = AdhanAudioData.options.count { file(context, it).exists() }
        _progress.value = AdhanDownload(done, AdhanAudioData.options.size, isRunning)
    }

    /** Só dá o nome final ao ficheiro quando o download chega completo. */
    @Synchronized
    private fun fetch(context: Context, option: AdhanReciterOption): Boolean {
        val target = file(context, option)
        if (target.exists()) return true
        val temp = File(target.parentFile, "${target.name}.tmp")
        var connection: HttpURLConnection? = null
        return try {
            connection = URL(option.remoteUrl).openConnection() as HttpURLConnection
            connection.connectTimeout = 15_000
            connection.readTimeout = 25_000
            if (connection.responseCode != 200) return false
            if (connection.contentType?.startsWith("text") == true) return false
            val expected = connection.contentLength.toLong()
            connection.inputStream.use { input -> temp.outputStream().use { input.copyTo(it) } }
            val complete = temp.length() > 5000 && (expected <= 0 || temp.length() == expected)
            complete && temp.renameTo(target)
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao descarregar ${option.name}", e)
            false
        } finally {
            connection?.disconnect()
            temp.delete()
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
    const val ACTION_TEST = "com.example.ACTION_TEST_ALARM"
    private const val TEST_CODE = 1300

    /** Dias marcados de uma vez: o adhan continua a tocar mesmo que a app não seja aberta. */
    const val DAYS_AHEAD = 7

    fun scheduleAlarms(context: Context, after: Long = System.currentTimeMillis()) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        cancelAllAlarms(context)
        if (!prefs.getBoolean("is_adhan_enabled", true)) AppLog.add(context, "Adhan desligado em Ajustes: nada marcado")
        if (!prefs.getBoolean("is_adhan_enabled", true)) return

        val lat = prefs.getString("loc_lat", null)?.toDoubleOrNull()
        if (lat == null) {
            AppLog.add(context, "Sem localização guardada: nenhum adhan marcado")
            return
        }
        val lng = prefs.getString("loc_lng", null)?.toDoubleOrNull() ?: return
        // Localização automática segue o relógio/fuso do telefone
        val savedTz = prefs.getString("loc_tz", null)?.takeIf { prefs.getBoolean("loc_manual", false) }
        val tz = savedTz?.let { TimeZone.getTimeZone(it) } ?: TimeZone.getDefault()
        val method = prefs.getString("calc_method", "MuslimWorldLeague") ?: "MuslimWorldLeague"
        val madhab = prefs.getString("madhab", "Shafi") ?: "Shafi"
        val advance = prefs.getInt("adhan_advance_minutes", 0)
        val overrides = PrayerCalculator.KEYS.mapNotNull { key ->
            prefs.getString("override_$key", null)?.let { key to it }
        }.toMap()

        var nextAt = Long.MAX_VALUE
        var nextKey = ""
        PrayerCalculator.SALAH.forEachIndexed { index, key ->
            // Devolve as próximas DAYS_AHEAD ocorrências desta salah
            fun occurrences(minutesBefore: Int) = generateSequence(
                PrayerCalculator.nextOccurrence(key, after, lat, lng, tz, method, madhab, overrides, minutesBefore)
            ) { PrayerCalculator.nextOccurrence(key, it, lat, lng, tz, method, madhab, overrides, minutesBefore) }
                .take(DAYS_AHEAD)

            occurrences(0).forEachIndexed { day, at ->
                setAlarm(context, alarmManager, ADHAN_CODE + day * 10 + index, ACTION_ADHAN, key, at, tz, 0)
            }
            if (advance > 0) {
                occurrences(advance).forEachIndexed { day, at ->
                    setAlarm(context, alarmManager, REMINDER_CODE + day * 10 + index, ACTION_REMINDER, key, at, tz, advance)
                }
            }
            // O adhan toca na primeira hora marcada (antecipada, se houver antecedência)
            occurrences(advance).firstOrNull()?.let {
                if (it < nextAt) {
                    nextAt = it
                    nextKey = key
                }
            }
        }
        if (nextKey.isNotEmpty()) {
            prefs.edit().putLong("adhan_next_at", nextAt).putString("adhan_next_key", nextKey).apply()
            AppLog.add(context, "Adhans marcados para $DAYS_AHEAD dias. Próximo: $nextKey ${AppLog.time(nextAt)}")
            KeepAliveService.update(context)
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
            AppLog.add(context, "Sem permissão para alarmes exatos: o adhan pode atrasar")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        }
    }

    /** Diz se o Android ainda guarda algum alarme de adhan (são apagados se a app for forçada a parar). */
    fun hasAlarms(context: Context): Boolean =
        listOf(ADHAN_CODE to ACTION_ADHAN, REMINDER_CODE to ACTION_REMINDER).any { (base, alarmAction) ->
            (base until base + DAYS_AHEAD * 10).any { code ->
                PendingIntent.getBroadcast(
                    context, code,
                    Intent(context, AdhanAlarmReceiver::class.java).setAction(alarmAction),
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                ) != null
            }
        }

    private const val LATE_AFTER = 20_000L
    private const val STILL_VALID = 10 * 60_000L

    /**
     * Rede de segurança, chamada enquanto a app está viva: alguns telefones apagam os alarmes sem
     * fechar a app. Se o alarme não chegou, toca o adhan; se os alarmes desapareceram, repõe-nos.
     */
    fun watchdog(context: Context, now: Long = System.currentTimeMillis()) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("is_adhan_enabled", true) || prefs.getString("loc_lat", null) == null) return
        val nextAt = prefs.getLong("adhan_next_at", 0L)
        val key = prefs.getString("adhan_next_key", null)
        // Acabou de chegar a hora: dá tempo ao alarme do Android
        if (nextAt > 0 && now >= nextAt && now - nextAt <= LATE_AFTER) return

        if (nextAt > 0 && key != null && now > nextAt) {
            if (prefs.getLong("adhan_last_at", 0L) < nextAt) {
                if (now - nextAt <= STILL_VALID) {
                    val advance = prefs.getInt("adhan_advance_minutes", 0)
                    val prayerAt = nextAt + advance * 60_000L
                    prefs.edit().putLong("adhan_played_$key", prayerAt)
                        .putLong("adhan_last_at", now).putString("adhan_last_key", key).apply()
                    AppLog.add(context, "O alarme de $key não chegou: a app toca o adhan agora")
                    AdhanService.start(context, key, AppLog.time(prayerAt, "HH:mm"), advance)
                } else {
                    AppLog.add(context, "O adhan de $key das ${AppLog.time(nextAt, "HH:mm")} ficou por tocar")
                }
            }
            scheduleAlarms(context, now)
        } else if (nextAt == 0L || !hasAlarms(context)) {
            if (nextAt > 0) AppLog.add(context, "Os alarmes tinham sido apagados: a repor")
            scheduleAlarms(context, now)
        }
    }

    private const val JUST_PASSED = 75_000L
    private val names = mapOf("fajr" to "Fajr", "dhuhr" to "Dhuhr", "asr" to "Asr", "maghrib" to "Maghrib", "isha" to "Isha")

    /**
     * Chamado quando a pessoa escolhe a antecedência: marca os alarmes e diz quando toca.
     * Se a hora do aviso acabou de passar (ex.: "faltam 1h 30min" e escolheu 90), toca já.
     */
    fun applyAdvance(context: Context, now: Long = System.currentTimeMillis()): String? {
        scheduleAlarms(context, now)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val advance = prefs.getInt("adhan_advance_minutes", 0)
        if (!prefs.getBoolean("is_adhan_enabled", true)) return null
        val lat = prefs.getString("loc_lat", null)?.toDoubleOrNull() ?: return null
        val lng = prefs.getString("loc_lng", null)?.toDoubleOrNull() ?: return null
        val tz = prefs.getString("loc_tz", null)?.takeIf { prefs.getBoolean("loc_manual", false) }
            ?.let { TimeZone.getTimeZone(it) } ?: TimeZone.getDefault()
        val overrides = PrayerCalculator.KEYS.mapNotNull { key ->
            prefs.getString("override_$key", null)?.let { key to it }
        }.toMap()
        val (key, prayerAt) = PrayerCalculator.SALAH.mapNotNull { salah ->
            PrayerCalculator.nextOccurrence(
                salah, now, lat, lng, tz, prefs.getString("calc_method", "MuslimWorldLeague") ?: "MuslimWorldLeague",
                prefs.getString("madhab", "Shafi") ?: "Shafi", overrides
            )?.let { salah to it }
        }.minByOrNull { it.second } ?: return null

        fun clock(at: Long) = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US)
            .apply { timeZone = tz }.format(java.util.Date(at))
        val name = names[key] ?: key
        val triggerAt = prayerAt - advance * 60_000L
        val message = when {
            triggerAt > now -> "O adhan do $name toca às ${clock(triggerAt)}" +
                if (advance > 0) " ($advance min antes)." else "."
            now - triggerAt <= JUST_PASSED -> {
                // A app está aberta: toca diretamente, e à hora certa só avisa
                prefs.edit().putLong("adhan_played_$key", prayerAt).apply()
                AdhanService.start(context, key, clock(prayerAt), advance)
                "Faltam $advance min para o $name: o adhan toca agora."
            }
            else -> "Para o $name já faltam menos de $advance min, por isso toca à hora, ${clock(prayerAt)}."
        }
        AppLog.add(context, "Antecedência: $advance min. $message")
        return message
    }

    /** Alarme de experiência, igual ao do adhan, daqui a [minutes] minutos. */
    fun scheduleTest(context: Context, minutes: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val at = System.currentTimeMillis() + minutes * 60_000L
        setAlarm(context, alarmManager, TEST_CODE, ACTION_TEST, "dhuhr", at, TimeZone.getDefault(), 0)
        AppLog.add(context, "Teste marcado para ${AppLog.time(at)}. Feche a app e espere.")
    }

    fun cancelAllAlarms(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .remove("adhan_next_at").remove("adhan_next_key").apply()
        val codes = DAYS_AHEAD * 10
        // A ação tem de ser igual à do alarme marcado, senão o Android não o encontra
        for ((base, alarmAction) in listOf(ADHAN_CODE to ACTION_ADHAN, REMINDER_CODE to ACTION_REMINDER)) {
            for (code in base until base + DAYS_AHEAD * 10) {
                val pendingIntent = PendingIntent.getBroadcast(
                    context, code,
                    Intent(context, AdhanAlarmReceiver::class.java).setAction(alarmAction),
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                ) ?: continue
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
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
        val expected = intent.getLongExtra("trigger_at", 0L)
        val delay = (System.currentTimeMillis() - expected) / 1000
        AppLog.add(context, "ALARME RECEBIDO: $prayerKey (previsto ${AppLog.time(expected)}, atraso ${delay}s)")
        AppLog.add(context, AppLog.phoneState(context))
        if (intent.action == AdhanAlarmScheduler.ACTION_TEST) {
            AdhanService.start(context, prayerKey, prayerTime)
            return
        }
        val playedKey = "adhan_played_$prayerKey"
        // Mostrado em Definições, para confirmar que o telefone deixou o alarme chegar
        prefs.edit().putLong("adhan_last_at", System.currentTimeMillis()).putString("adhan_last_key", prayerKey).apply()

        if (intent.action == AdhanAlarmScheduler.ACTION_REMINDER &&
            kotlin.math.abs(prefs.getLong(playedKey, 0L) - prayerAt) < 90_000L
        ) {
            AppLog.add(context, "O adhan de $prayerKey já tinha tocado: não repete")
        } else if (intent.action == AdhanAlarmScheduler.ACTION_REMINDER) {
            // O adhan toca N minutos antes da salah
            prefs.edit().putLong(playedKey, prayerAt).apply()
            AdhanService.start(context, prayerKey, prayerTime, advance)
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
        AppLog.add(context, "Aviso do sistema: ${intent?.action?.substringAfterLast('.')}")
        AdhanAlarmScheduler.scheduleAlarms(context)
        KeepAliveService.refresh(context)
    }
}
