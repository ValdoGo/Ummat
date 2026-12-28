package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.components.LocalScreenActive
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.ui.IslamicViewModel
import com.example.ui.NavTab
import com.example.ui.components.CalculationMethodDialog
import com.example.ui.components.CitySelectorDialog
import com.example.ui.components.AnimatedSplash
import com.example.ui.components.Immersive
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import com.example.ui.components.EsmeraldaBottomBar
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.QuranHub
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsWithStats
import com.example.ui.screens.TasbihScreen
import com.example.ui.screens.WithDhikrReminders
import com.example.ui.theme.MyApplicationTheme
import com.example.util.AdhanNotifications
import com.example.util.AdhanService
import com.example.util.AdhanState
import com.example.util.DhikrLog
import com.example.util.DhikrReminders
import com.example.util.DhikrService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val viewModel: IslamicViewModel by viewModels()

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openDhikr(intent)
    }

    /** "Começar" no lembrete: abre o Tasbih no dhikr e na meta escolhidos. */
    private fun openDhikr(intent: Intent?) {
        val id = intent?.getIntExtra(DhikrReminders.EXTRA_ID, -1) ?: -1
        if (id < 0) return
        intent?.removeExtra(DhikrReminders.EXTRA_ID)
        stopService(Intent(this, DhikrService::class.java))
        val reminder = DhikrReminders.list(this).firstOrNull { it.id == id } ?: return
        viewModel.selectTab(NavTab.TASBIH)
        viewModel.selectDhikrPreset(viewModel.dhikrPresets.indexOfFirst { it.title == reminder.dhikr })
        viewModel.setTasbihTarget(reminder.target)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        DhikrReminders.scheduleAll(this)
        if (savedInstanceState == null) openDhikr(intent)
        setContent {
            val uiState by viewModel.uiState.collectAsState()

            // Regista cada toque do Tasbih para as estatísticas
            LaunchedEffect(Unit) {
                viewModel.uiState.collect { state ->
                    val preset = viewModel.dhikrPresets[state.selectedDhikrIndex]
                    withContext(Dispatchers.IO) {
                        runCatching {
                            DhikrLog.onTotal(applicationContext, state.sessionTotalCount, preset.title, state.tasbihTarget)
                        }
                    }
                }
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { viewModel.autoDetectUserLocation() }

            // O adhan a tocar passa à frente da animação
            var showSplash by rememberSaveable { mutableStateOf(AdhanState.active.value == null) }

            // Os pedidos de permissão só aparecem depois da animação
            LaunchedEffect(showSplash) {
                if (showSplash) return@LaunchedEffect
                val permissions = buildList {
                    add(Manifest.permission.ACCESS_COARSE_LOCATION)
                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                permissionLauncher.launch(permissions.toTypedArray())
            }

            val view = LocalView.current
            // Lido fora do SideEffect, para os ícones mudarem quando o ecrã muda.
            val immersiveDarkIcons = Immersive.colors?.darkIcons
            SideEffect {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !showSplash && (immersiveDarkIcons ?: !uiState.isDarkMode)
                    isAppearanceLightNavigationBars = !uiState.isDarkMode && !showSplash
                }
            }

            MyApplicationTheme(darkTheme = uiState.isDarkMode) {
                val currentLang = uiState.selectedLanguage

                Box(modifier = Modifier.fillMaxSize()) {
                // Cor por trás da barra de estado e do recorte do menu.
                val immersive = Immersive.colors
                val background = MaterialTheme.colorScheme.background
                Column(Modifier.fillMaxSize()) {
                    val top by animateColorAsState(immersive?.top ?: background, tween(200), label = "top")
                    val bottom by animateColorAsState(immersive?.bottom ?: background, tween(200), label = "bottom")
                    Box(Modifier.fillMaxWidth().weight(1f).background(top))
                    Box(Modifier.fillMaxWidth().weight(1f).background(bottom))
                }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    bottomBar = {
                        EsmeraldaBottomBar(
                            selectedTab = uiState.selectedTab,
                            language = currentLang,
                            onTabSelected = { viewModel.selectTab(it) }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            // Fundo próprio: a cor das barras nunca aparece por trás dos ecrãs.
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        AnimatedContent(
                            targetState = uiState.selectedTab,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(200))
                            },
                            label = "tab_transition"
                        ) { targetTab ->
                            CompositionLocalProvider(LocalScreenActive provides (targetTab == uiState.selectedTab)) {
                            when (targetTab) {
                                NavTab.PRAYER -> HomeScreen(viewModel = viewModel)

                                NavTab.QURAN -> QuranHub(
                                    viewModel = viewModel,
                                    onBack = { viewModel.selectTab(NavTab.PRAYER) }
                                )

                                NavTab.TASBIH -> TasbihScreen(
                                    viewModel = viewModel
                                )

                                NavTab.CALENDAR -> EventsScreen(
                                    viewModel = viewModel
                                )

                                NavTab.SETTINGS -> SettingsWithStats {
                                    WithDhikrReminders(viewModel.dhikrPresets.map { it.title }) {
                                        SettingsScreen(
                                            state = uiState,
                                            viewModel = viewModel,
                                            onBack = { viewModel.selectTab(NavTab.PRAYER) }
                                        )
                                    }
                                }
                            }
                            }
                        }

                        // Floating theme toggle (só no ecrã de configurações)
                        if (uiState.selectedTab == NavTab.SETTINGS) {
                            Surface(
                                onClick = { viewModel.toggleDarkMode() },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                                    .testTag("theme_toggle_button")
                            ) {
                                IconButton(onClick = { viewModel.toggleDarkMode() }) {
                                    Icon(
                                        imageVector = if (uiState.isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = if (uiState.isDarkMode) "Modo claro" else "Modo escuro",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        val activeAdhan by AdhanState.active.collectAsState()
                        activeAdhan?.let { adhan ->
                            AlertDialog(
                                onDismissRequest = {},
                                icon = { Icon(Icons.Default.Mosque, contentDescription = null) },
                                title = { Text(AdhanNotifications.title(this@MainActivity, adhan.prayerKey, adhan.minutesBefore)) },
                                text = { Text("Horário: ${adhan.prayerTime}") },
                                confirmButton = {
                                    Button(onClick = { AdhanService.stop(this@MainActivity) }) {
                                        Text("Parar Adhan")
                                    }
                                }
                            )
                        }

                        if (uiState.showCityDialog) {
                            CitySelectorDialog(
                                cities = viewModel.popularCities,
                                currentCity = uiState.selectedCity,
                                onSelectCity = { viewModel.selectCity(it) },
                                onDismiss = { viewModel.showCityPicker(false) }
                            )
                        }

                        if (uiState.showMethodDialog) {
                            CalculationMethodDialog(
                                currentMethod = uiState.calculationMethod,
                                currentMadhab = uiState.madhab,
                                onSave = { method, madhab -> viewModel.selectCalculationMethod(method, madhab) },
                                onDismiss = { viewModel.showMethodDialog(false) }
                            )
                        }
                    }
                }
                if (showSplash) AnimatedSplash(onFinished = { showSplash = false })
                }
            }
        }
    }
}
