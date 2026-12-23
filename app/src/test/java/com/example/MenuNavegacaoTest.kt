package com.example

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Scaffold
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.ui.NavTab
import com.example.ui.components.EsmeraldaBottomBar
import com.example.ui.theme.MyApplicationTheme
import com.example.util.AppLanguage
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi", application = Application::class)
class MenuNavegacaoTest {
  @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun `menu fica acima dos 3 botoes do telefone`() {
    rule.activityRule.scenario.onActivity { it.enableEdgeToEdge() }
    rule.setContent {
      MyApplicationTheme(darkTheme = false) {
        Scaffold(bottomBar = { EsmeraldaBottomBar(NavTab.PRAYER, AppLanguage.PORTUGUESE, {}) }) { it }
      }
    }
    val buttons = 96 // 48dp a xhdpi
    rule.runOnUiThread {
      val insets = WindowInsetsCompat.Builder()
        .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, buttons))
        .build()
      ViewCompat.dispatchApplyWindowInsets(rule.activity.window.decorView, insets)
    }
    rule.waitForIdle()

    val height = rule.activity.window.decorView.height
    for (tag in listOf("nav_tab_prayer", "nav_tab_quran", "nav_tab_settings")) {
      val bottom = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.bottom
      assertTrue("$tag termina em $bottom de $height", bottom <= height - buttons)
    }
  }
}
