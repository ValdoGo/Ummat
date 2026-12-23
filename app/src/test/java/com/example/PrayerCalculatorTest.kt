package com.example

import com.example.util.PrayerCalculator
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerCalculatorTest {
  private val maputo = TimeZone.getTimeZone("Africa/Maputo")

  // Valores de referência da biblioteca adhan (Batoul Apps), método Muslim World League
  @Test
  fun `horas de Maputo coincidem com a referencia`() {
    val times = PrayerCalculator.minutesFor(2026, 12, 23, -25.9692, 32.5732, maputo)
    val expected = mapOf("fajr" to "03:25", "dhuhr" to "11:49", "asr" to "15:13", "maghrib" to "18:42", "isha" to "20:07")
    expected.forEach { (key, value) ->
      assertTrue(key, abs(times.getValue(key) - PrayerCalculator.parse(value)!!) <= 2)
    }
  }

  @Test
  fun `depois de isha o proximo adhan e o fajr do dia seguinte`() {
    val night = Calendar.getInstance(maputo).apply { clear(); set(2026, Calendar.DECEMBER, 23, 23, 0) }.timeInMillis
    val next = PrayerCalculator.nextOccurrence("fajr", night, -25.9692, 32.5732, maputo, "MuslimWorldLeague", "Shafi")!!
    assertEquals(24, Calendar.getInstance(maputo).apply { timeInMillis = next }.get(Calendar.DAY_OF_MONTH))
  }
}
