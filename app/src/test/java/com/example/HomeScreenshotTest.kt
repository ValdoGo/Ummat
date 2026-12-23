package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.data.model.CurrentPrayerStatus
import com.example.data.model.PrayerTimesData
import com.example.data.model.PrayerTimesMap
import com.example.data.repository.CityLocation
import com.example.ui.NavTab
import com.example.ui.components.EsmeraldaBottomBar
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.AppLanguage
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi", application = android.app.Application::class)
class HomeScreenshotTest {
  @get:Rule val rule = createComposeRule()

  private fun shot(dark: Boolean) {
    rule.mainClock.autoAdvance = false
    rule.setContent {
      MyApplicationTheme(darkTheme = dark) {
        Scaffold(
          containerColor = MaterialTheme.colorScheme.background,
          bottomBar = { EsmeraldaBottomBar(NavTab.PRAYER, AppLanguage.PORTUGUESE, {}) }
        ) { inner ->
          Box(Modifier.padding(inner)) {
            PrayerTimesScreen(
              city = CityLocation("Maputo", "Moçambique", -25.9692, 32.5732, "Africa/Maputo"),
              prayerData = PrayerTimesData(
                prayer_times = PrayerTimesMap(imsak = "03:15", fajr = "03:25", sunrise = "04:56",
                  dhuhr = "11:49", asr = "15:13", maghrib = "18:42", isha = "20:07"),
                current_status = CurrentPrayerStatus(next_prayer = "dhuhr", time_until_next = "1h 15min")
              ),
              isLoading = false
            )
          }
        }
      }
    }
    rule.mainClock.advanceTimeBy(1000)
    rule.onRoot().captureRoboImage("../shots/home_${if (dark) "escuro" else "claro"}.png")
  }

  @Test fun claro() = shot(false)

  @Test fun escuro() = shot(true)
}
