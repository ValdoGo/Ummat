package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.Mushaf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class MushafTest {
  @Test
  fun `todas as paginas estao dentro da app`() {
    val app = ApplicationProvider.getApplicationContext<Context>()
    for (file in Mushaf.FIRST_FILE..Mushaf.LAST_FILE) {
      app.assets.open(Mushaf.asset(file)).use { assertTrue(it.read() >= 0) }
    }
  }

  @Test
  fun `cada surah abre numa pagina valida e por ordem`() {
    val starts = (1..114).map { Mushaf.startFile(it) }
    assertEquals(starts.sorted(), starts)
    assertEquals(Mushaf.FIRST_FILE, starts.first())
    assertEquals(Mushaf.LAST_FILE, starts.last())
    assertEquals(listOf(2), Mushaf.surahsOn(5))
    assertEquals(listOf(113, 114), Mushaf.surahsOn(550))
  }

  @Test
  fun `cada juz abre na sua pagina`() {
    val starts = (1..30).map { Mushaf.juzStartFile(it) }
    assertEquals(starts.sorted().distinct(), starts)
    assertEquals(Mushaf.FIRST_FILE, starts.first())
    assertEquals(530, starts.last())
    assertEquals(30, Mushaf.JUZ_NAMES.size)
  }

  @Test
  fun `os banners da home cobrem os dhikrs do tasbih e abrem paginas validas`() {
    val virtues = com.example.ui.screens.Virtues
    assertEquals((0..8).toList(), virtues.map { it.dhikrIndex }.filter { it >= 0 })
    virtues.filter { it.dhikrIndex < 0 }.forEach {
      assertTrue(it.id, it.mushafFile in Mushaf.FIRST_FILE..Mushaf.LAST_FILE)
    }
    assertTrue(virtues.all { v -> v.benefits.isNotEmpty() && v.benefits.all { it.source.isNotBlank() } })
    assertEquals(0, com.example.ui.screens.firstBanner(friday = true, dayOfYear = 100))
    for (day in 1..366) assertTrue(com.example.ui.screens.firstBanner(false, day) in 1 until virtues.size)
  }
}
