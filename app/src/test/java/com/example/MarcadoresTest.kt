package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.Bookmark
import com.example.util.Bookmarks
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class MarcadoresTest {
  private val app get() = ApplicationProvider.getApplicationContext<Context>()

  @Test
  fun `guardar substituir usar e apagar marcadores`() {
    Bookmarks.save(app, Bookmark(266, "Sexta", 1, created = 1))
    Bookmarks.save(app, Bookmark(510, created = 2))
    Bookmarks.save(app, Bookmark(266, "Sexta-feira", 2, created = 1))
    assertEquals(listOf(510, 266), Bookmarks.list(app).map { it.file })
    assertEquals("Sexta-feira", Bookmarks.list(app).last().title)
    assertEquals("Página 509", Bookmarks.list(app).first().title)
    Bookmarks.used(app, 266)
    assertEquals(266, Bookmarks.mostUsed(app).first().file)
    Bookmarks.remove(app, 266)
    assertEquals(listOf(510), Bookmarks.list(app).map { it.file })
    assertEquals(15, Bookmarks.juzOf(266))
    assertEquals(29, Bookmarks.juzOf(510))
  }
}
