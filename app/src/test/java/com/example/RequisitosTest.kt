package com.example

import android.app.AlarmManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Vibrator
import android.os.VibratorManager
import androidx.test.core.app.ApplicationProvider
import com.example.ui.IslamicViewModel
import com.example.util.AdhanAlarmReceiver
import com.example.data.AdhkarPeriod
import com.example.util.AdhanAlarmScheduler
import com.example.util.AppLog
import com.example.util.KeepAliveService
import com.example.util.LogHeartbeatReceiver
import com.example.util.AdhkarProgress
import com.example.util.AdhanService
import com.example.util.PrayerCalculator
import com.example.util.QuranDownloads
import java.util.TimeZone
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class RequisitosTest {
  private val app = ApplicationProvider.getApplicationContext<Application>()
  private val prefs get() = app.getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE)

  @Before
  fun maputo() {
    TimeZone.setDefault(TimeZone.getTimeZone("Africa/Maputo"))
    prefs.edit().clear().putString("loc_lat", "-25.9692").putString("loc_lng", "32.5732")
      .putString("loc_tz", "Asia/Tokyo").commit() // fuso antigo: deve ganhar o do telefone
  }

  private fun alarms() = shadowOf(app.getSystemService(Context.ALARM_SERVICE) as AlarmManager).scheduledAlarms

  private fun intentOf(alarm: org.robolectric.shadows.ShadowAlarmManager.ScheduledAlarm) =
    shadowOf(alarm.operation).savedIntent

  @Test
  fun `agenda o adhan n minutos antes e na hora, como despertador`() {
    prefs.edit().putInt("adhan_advance_minutes", 10).commit()
    val now = System.currentTimeMillis()
    AdhanAlarmScheduler.scheduleAlarms(app, now)

    assertEquals(10 * AdhanAlarmScheduler.DAYS_AHEAD, alarms().size)
    for (key in PrayerCalculator.SALAH) {
      val expected = PrayerCalculator.nextOccurrence(
        key, now, -25.9692, 32.5732, TimeZone.getDefault(), "MuslimWorldLeague", "Shafi", emptyMap(), 10
      )!!
      val reminder = alarms().first {
        intentOf(it).action == AdhanAlarmScheduler.ACTION_REMINDER && intentOf(it).getStringExtra("prayer_key") == key
      }
      assertEquals(expected, reminder.triggerAtTime)
      assertNotNull("tem de ser setAlarmClock", reminder.alarmClockInfo)
    }
  }

  @Test
  fun `sem abrir a app durante dias o adhan continua marcado`() {
    val now = System.currentTimeMillis()
    AdhanAlarmScheduler.scheduleAlarms(app, now)

    val day = 24 * 3600_000L
    for (key in PrayerCalculator.SALAH) {
      val times = alarms().filter { intentOf(it).getStringExtra("prayer_key") == key }.map { it.triggerAtTime }.sorted()
      assertEquals(AdhanAlarmScheduler.DAYS_AHEAD, times.distinct().size)
      assertTrue(times.first() in now..now + day + 3600_000L)
      assertTrue("tem de haver adhan daqui a 6 dias", times.last() > now + 6 * day - 3600_000L)
    }

    AdhanAlarmScheduler.cancelAllAlarms(app)
    assertTrue(alarms().isEmpty())
  }

  @Test
  fun `os adhkar contam ate ao numero certo, passam ao seguinte e recomecam no dia seguinte`() {
    for (period in AdhkarPeriod.entries) {
      var state = AdhkarProgress.State()
      var taps = 0
      while (state.index < period.items.size) {
        state = AdhkarProgress.count(period, state)
        taps++
      }
      assertEquals(period.items.sumOf { it.repeat }, taps)
      period.items.forEach { assertTrue(it.arabic.isNotBlank() && it.translation.isNotBlank() && it.reference.isNotBlank()) }
    }

    fun at(day: Int, hour: Int) = java.util.Calendar.getInstance().apply { clear(); set(2027, 0, day, hour, 0) }
    AdhkarProgress.save(app, AdhkarPeriod.NIGHT, AdhkarProgress.State(2, 1), at(1, 23))
    assertEquals(AdhkarProgress.State(2, 1), AdhkarProgress.load(app, AdhkarPeriod.NIGHT, at(2, 1)))
    assertEquals(AdhkarProgress.State(), AdhkarProgress.load(app, AdhkarPeriod.NIGHT, at(2, 22)))

    fun period(hour: Int) = AdhkarProgress.suggested("04:00", "15:30", "19:45", at(1, hour))
    assertEquals(listOf(AdhkarPeriod.NIGHT, AdhkarPeriod.MORNING, AdhkarPeriod.EVENING, AdhkarPeriod.NIGHT),
      listOf(2, 8, 17, 21).map { period(it) })
  }

  @Test
  fun `os logs anotam quanto falta, os buracos e o alarme recebido`() {
    AppLog.clear(app)
    val now = System.currentTimeMillis()
    AdhanAlarmScheduler.scheduleAlarms(app, now)
    assertTrue(AdhanAlarmScheduler.hasAlarms(app))
    LogHeartbeatReceiver.beat(app, now)
    LogHeartbeatReceiver.beat(app, now + 40 * 60_000L)
    fire(AdhanAlarmScheduler.ACTION_TEST, 0, now)

    val log = AppLog.read(app).joinToString("\n")
    for (part in listOf("Adhans marcados", "faltam ", "BURACO: 40 min", "ALARME RECEBIDO: asr")) {
      assertTrue("falta '$part' em:\n$log", part in log)
    }
    AdhanAlarmScheduler.cancelAllAlarms(app)
    assertFalse(AdhanAlarmScheduler.hasAlarms(app))
  }

  @Test
  fun `antecedencia personalizada de 90 minutos toca, mesmo escolhida em cima da hora`() {
    prefs.edit().putInt("adhan_advance_minutes", 90).commit()
    fun next(after: Long) = PrayerCalculator.SALAH.mapNotNull {
      PrayerCalculator.nextOccurrence(it, after, -25.9692, 32.5732, TimeZone.getDefault(), "MuslimWorldLeague", "Shafi")
    }.min()
    val prayerAt = next(System.currentTimeMillis())
    fun reminders() = alarms().filter { intentOf(it).action == AdhanAlarmScheduler.ACTION_REMINDER }
    fun minutesBefore(minutes: Int, seconds: Int = 0) = prayerAt - minutes * 60_000L + seconds * 1000L

    // Com tempo: fica marcado 90 minutos antes
    AdhanAlarmScheduler.applyAdvance(app, minutesBefore(120))
    assertEquals(prayerAt - 90 * 60_000L, reminders().minOf { it.triggerAtTime })

    // Escolhido quando o ecrã mostra "faltam 1h 30min": toca já
    val now = minutesBefore(90, 30)
    assertTrue("toca agora" in AdhanAlarmScheduler.applyAdvance(app, now)!!)
    assertEquals(90, shadowOf(app).nextStartedService.getIntExtra("minutes_before", 0))

    // Já muito tarde: explica que toca à hora e não toca antes
    assertTrue("toca à hora" in AdhanAlarmScheduler.applyAdvance(app, minutesBefore(40))!!)
    assertNull(shadowOf(app).nextStartedService)
    assertTrue(reminders().none { it.triggerAtTime + 90 * 60_000L == prayerAt })
    assertTrue(alarms().any { it.triggerAtTime == prayerAt })
  }

  @Test
  fun `o servico que mantem o adhan liga por defeito e respeita as definicoes`() {
    KeepAliveService.refresh(app)
    assertEquals(KeepAliveService::class.java.name, shadowOf(app).nextStartedService.component!!.className)
    KeepAliveService.setEnabled(app, false)
    assertNull(shadowOf(app).nextStartedService)
    prefs.edit().putBoolean("keep_alive", true).putBoolean("is_adhan_enabled", false).commit()
    KeepAliveService.refresh(app)
    assertNull(shadowOf(app).nextStartedService)

    val service = org.robolectric.Robolectric.buildService(KeepAliveService::class.java).create().startCommand(0, 1)
    assertTrue(KeepAliveService.running)
    assertNotNull(shadowOf(service.get()).lastForegroundNotification)
    service.destroy()
    assertFalse(KeepAliveService.running)
  }

  private fun fire(action: String, advance: Int, triggerAt: Long) = AdhanAlarmReceiver().onReceive(
    app,
    Intent(action).putExtra("prayer_key", "asr").putExtra("prayer_time", "15:13")
      .putExtra("advance_minutes", advance).putExtra("trigger_at", triggerAt)
  )

  @Test
  fun `se o telefone apagar os alarmes a app repoe-nos e toca o que falhou`() {
    val now = System.currentTimeMillis()
    AdhanAlarmScheduler.scheduleAlarms(app, now)
    val first = prefs.getLong("adhan_next_at", 0L)
    val total = alarms().size

    // O alarme não chegou: toca uma só vez e marca os seguintes
    AdhanAlarmScheduler.watchdog(app, first + 60_000L)
    assertEquals(AdhanService::class.java.name, shadowOf(app).nextStartedService.component!!.className)
    assertTrue(prefs.getLong("adhan_next_at", 0L) > first)
    AdhanAlarmScheduler.watchdog(app, first + 120_000L)
    assertNull(shadowOf(app).nextStartedService)

    // Alarmes apagados antes da hora: são repostos sem tocar
    AdhanAlarmScheduler.cancelAllAlarms(app)
    AdhanAlarmScheduler.watchdog(app, now)
    assertTrue(AdhanAlarmScheduler.hasAlarms(app))
    assertEquals(total, alarms().size)
    assertNull(shadowOf(app).nextStartedService)

    // Muito atrasado: não toca fora de horas
    AdhanAlarmScheduler.watchdog(app, prefs.getLong("adhan_next_at", 0L) + 30 * 60_000L)
    assertNull(shadowOf(app).nextStartedService)
  }

  @Test
  fun `o adhan antecipado toca uma vez e nao repete na hora`() {
    val prayerAt = System.currentTimeMillis() + 600_000L
    fire(AdhanAlarmScheduler.ACTION_REMINDER, 10, prayerAt - 600_000L)
    val started = shadowOf(app).nextStartedService
    assertEquals(AdhanService::class.java.name, started.component!!.className)
    assertEquals(10, started.getIntExtra("minutes_before", 0))

    fire(AdhanAlarmScheduler.ACTION_ADHAN, 0, prayerAt)
    assertNull(shadowOf(app).nextStartedService)
  }

  @Test
  fun `adhan de Makkah e Madinah vem no APK e funciona sem internet`() {
    for (id in listOf("adhan1", "adhan_madinah")) {
      val option = com.example.util.AdhanAudioData.getOptionById(id)
      assertTrue(option.bundled)
      val file = com.example.util.AdhanOfflineManager.file(app, option)
      assertTrue(file.exists() && file.length() > 20_000)
      assertEquals(file.absolutePath, option.audioUrl)
    }
  }

  @Test
  fun `a hora editada a mao vale para o alarme e pode ser reposta`() {
    val viewModel = IslamicViewModel(app)
    viewModel.updateCustomPrayerTime("fajr", "04:07")
    assertEquals("04:07", prefs.getString("override_fajr", null))
    assertEquals("04:07", viewModel.uiState.value.customPrayerOverrides["fajr"])
    viewModel.updateCustomPrayerTime("fajr", "")
    assertNull(prefs.getString("override_fajr", null))
  }

  @Test
  fun `sem antecedencia toca na hora`() {
    fire(AdhanAlarmScheduler.ACTION_ADHAN, 0, System.currentTimeMillis())
    assertNotNull(shadowOf(app).nextStartedService)
  }

  @Test
  fun `vibra ao terminar o ciclo do tasbih e o tema inicial e claro`() {
    val viewModel = IslamicViewModel(app)
    assertFalse(viewModel.uiState.value.isDarkMode)

    repeat(33) { viewModel.incrementTasbih() }

    val vibrator: Vibrator = (app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    assertArrayEquals(longArrayOf(0, 500, 150, 500, 150, 700), shadowOf(vibrator).pattern)
    assertEquals(0, viewModel.uiState.value.tasbihCount)
  }

  @Test
  fun `surah guardada aparece em offline e toca do ficheiro`() {
    assertNull(QuranDownloads.localPath(app, 1, 36))
    val file = QuranDownloads.file(app, 1, 36).apply { writeBytes(ByteArray(2048)) }

    assertEquals(file.absolutePath, QuranDownloads.localPath(app, 1, 36))
    assertTrue(QuranDownloads.list(app).single().let { it.ready && it.surah == 36 && it.reciterId == 1 })

    QuranDownloads.delete(app, 1, 36)
    assertTrue(QuranDownloads.list(app).isEmpty())
  }

  @Test
  fun `download em curso nao conta como disponivel`() {
    assertTrue(QuranDownloads.start(app, "https://example.com/a.mp3", 2, 1, "Al-Fatihah"))
    val item = QuranDownloads.list(app).single()
    assertFalse(item.ready)
    assertNull(QuranDownloads.localPath(app, 2, 1))
  }
}
