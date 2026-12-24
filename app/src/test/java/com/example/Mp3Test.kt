package com.example

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.util.AdhanService
import com.example.util.Mp3Player
import com.example.util.Mp3Service
import com.example.util.QuranDownloads
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class Mp3Test {
  private val app = ApplicationProvider.getApplicationContext<Application>()

  @Before
  fun audio() {
    ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(60_000, 0) }
    QuranDownloads.file(app, 1, 114).writeBytes(ByteArray(2048))
  }

  @After
  fun close() = Mp3Player.stop()

  private fun playNas() {
    assertTrue(Mp3Player.open(app, 114, 1))
    shadowOf(Looper.getMainLooper()).idle()
    assertTrue(Mp3Player.playing)
  }

  @Test
  fun `toca em segundo plano com controlos na notificacao`() {
    playNas()
    assertEquals(Mp3Service::class.java.name, shadowOf(app).nextStartedService.component!!.className)

    val service = Robolectric.buildService(Mp3Service::class.java, Mp3Service.intent(app)).create().startCommand(0, 1)
    val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val notification = shadowOf(manager).allNotifications.single()
    assertEquals(4, notification.actions.size)
    assertEquals("An-Nas", notification.extras.getString("android.title"))

    Mp3Player.pause()
    assertEquals("Tocar", shadowOf(manager).allNotifications.single().actions[1].title)
    service.destroy()
  }

  @Test
  fun `o adhan pausa o MP3`() {
    playNas()
    val adhan = Intent(app, AdhanService::class.java).putExtra("prayer_key", "asr").putExtra("prayer_time", "15:13")
    val service = Robolectric.buildService(AdhanService::class.java, adhan).create().startCommand(0, 1)
    assertFalse(Mp3Player.playing)
    service.destroy()
  }

  @Test
  fun `a Al-Fatiha apagada nao volta a aparecer`() {
    Mp3Player.installBundled(app)
    assertTrue(QuranDownloads.localPath(app, 1, 1) != null)
    QuranDownloads.delete(app, 1, 1)
    Mp3Player.installBundled(app)
    assertEquals(null, QuranDownloads.localPath(app, 1, 1))
  }
}
