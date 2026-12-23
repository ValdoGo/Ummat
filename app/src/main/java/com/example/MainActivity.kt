package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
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
import com.example.ui.components.EsmeraldaBottomBar
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasbihScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.AdhanNotifications
import com.example.util.AdhanService
import com.example.util.AdhanState

class MainActivity : ComponentActivity() {

    private val viewModel: IslamicViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsState()

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { viewModel.autoDetectUserLocation() }

            LaunchedEffect(Unit) {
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
            SideEffect {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !uiState.isDarkMode
                    isAppearanceLightNavigationBars = !uiState.isDarkMode
                }
            }

            MyApplicationTheme(darkTheme = uiState.isDarkMode) {
                val currentLang = uiState.selectedLanguage

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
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
                    ) {
                        AnimatedContent(
                            targetState = uiState.selectedTab,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(200))
                            },
                            label = "tab_transition"
                        ) { targetTab ->
                            when (targetTab) {
                                NavTab.PRAYER -> PrayerTimesScreen(
                                    city = uiState.selectedCity,
                                    prayerData = uiState.prayerTimes,
                                    isLoading = uiState.isPrayerLoading,
                                    customOverrides = uiState.customPrayerOverrides,
                                    lang = uiState.selectedLanguage,
                                    onUpdateCustomTime = { key, time -> viewModel.updateCustomPrayerTime(key, time) },
                                    onTestAdhan = { prayerKey -> viewModel.triggerTestAdhanNotificationAndAudio(prayerKey) },
                                    onRefresh = { viewModel.fetchPrayerTimes() }
                                )

                                NavTab.QURAN -> QuranScreen(
                                    viewModel = viewModel,
                                    onBack = { viewModel.selectTab(NavTab.PRAYER) }
                                )

                                NavTab.TASBIH -> TasbihScreen(
                                    viewModel = viewModel
                                )

                                NavTab.CALENDAR -> EventsScreen(
                                    viewModel = viewModel
                                )

                                NavTab.SETTINGS -> SettingsScreen(
                                    state = uiState,
                                    viewModel = viewModel,
                                    onBack = { viewModel.selectTab(NavTab.PRAYER) }
                                )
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
                                title = { Text(AdhanNotifications.title(this@MainActivity, adhan.prayerKey)) },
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
            }
        }
    }
}
