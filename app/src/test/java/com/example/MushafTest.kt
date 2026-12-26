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
}
