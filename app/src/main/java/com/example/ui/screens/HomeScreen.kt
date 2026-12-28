package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.IslamicViewModel
import com.example.ui.NavTab
import com.example.ui.components.AdhanWarningCard
import com.example.ui.components.Immersive
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val HomeGold = Color(0xFFF2C14E)
private val HomeDark = Color(0xFF053B2E)

/** Fotos do Wikimedia Commons, descarregadas na compilação (assets/slides/1.jpg a 7.jpg). */
private val Slides = listOf(
    "Al-Aqsa, Jerusalém" to "Andrew Shiva · CC BY-SA",
    "Cúpula da Rocha, Al-Aqsa" to "Andrew Shiva · CC BY-SA",
    "Cúpula Verde, Madinah" to "Muhammad Mahdi Karim · GFDL 1.2",
    "Masjid an-Nabawi, Madinah" to "Muhammad Mahdi Karim · GFDL 1.2",
    "Kaaba durante o Hajj" to "Wikimedia Commons",
    "Masjid al-Haram, Makkah" to "Al Jazeera English · CC BY-SA 2.0",
    "Kaaba, Makkah" to "Tab59 · CC BY-SA 2.0"
)

private val SalahKeys = listOf("fajr" to "Fajr", "dhuhr" to "Dhuhr", "asr" to "Asr", "maghrib" to "Maghrib", "isha" to "Isha")

@Composable
fun HomeScreen(viewModel: IslamicViewModel) {
    val state by viewModel.uiState.collectAsState()
    var allTimes by rememberSaveable { mutableStateOf(false) }
    var details by rememberSaveable { mutableStateOf("") } // id do benefício aberto
    var reading by rememberSaveable { mutableIntStateOf(0) } // página do Mushaf aberta daqui
    val homeScroll = rememberScrollState()

    fun act(virtue: Virtue) {
        if (virtue.dhikrIndex < 0) {
            reading = virtue.mushafFile
            return
        }
        // Não repõe a contagem se o dhikr já estiver escolhido
        if (state.selectedDhikrIndex != virtue.dhikrIndex) viewModel.selectDhikrPreset(virtue.dhikrIndex)
        details = ""
        viewModel.selectTab(NavTab.TASBIH)
    }

    if (reading != 0) {
        MushafScreen(surahs = state.quranSurahs, initialFile = reading, onBack = { reading = 0 })
        return
    }
    Virtues.firstOrNull { it.id == details }?.let { virtue ->
        BackHandler { details = "" }
        VirtueScreen(virtue, ::act) { details = "" }
        return
    }

    if (allTimes) {
        BackHandler { allTimes = false }
        PrayerTimesScreen(
            city = state.selectedCity,
            prayerData = state.prayerTimes,
            isLoading = state.isPrayerLoading,
            customOverrides = state.customPrayerOverrides,
            lang = state.selectedLanguage,
            onUpdateCustomTime = { key, time -> viewModel.updateCustomPrayerTime(key, time) },
            onPlaceClick = { viewModel.showCityPicker(true) }
        )
        return
    }

    val colors = MaterialTheme.colorScheme
    Immersive.Apply(HomeDark, colors.background, darkIcons = false)

    val times = state.prayerTimes?.prayer_times
    val overrides = state.customPrayerOverrides
    val salah = SalahKeys.map { (key, name) ->
        val calculated = when (key) {
            "fajr" -> times?.fajr
            "dhuhr" -> times?.dhuhr
            "asr" -> times?.asr
            "maghrib" -> times?.maghrib
            else -> times?.isha
        }
        Triple(key, name, overrides[key] ?: calculated ?: "--:--")
    }
    val nextKey = state.prayerTimes?.current_status?.next_prayer?.lowercase()
    val next = salah.firstOrNull { it.first == nextKey } ?: salah.first()
    val remaining = state.prayerTimes?.current_status?.time_until_next

    val today = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 12) }
    val hijri = hijriOf(today)
    val friday = today.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(homeScroll)
            .testTag("home_screen")
    ) {
        Box(Modifier.fillMaxWidth().height(310.dp).background(HomeDark)) {
            MosqueSlides()
            Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(
                    if (friday) "Jumu'ah Mubarak" else "Assalamu alaikum",
                    color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold
                )
                Text(
                    "${hijri.day} ${hijri.monthName} ${hijri.year} · ${state.selectedCity.name}",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { viewModel.showCityPicker(true) }.padding(vertical = 4.dp)
                )
                Spacer(Modifier.height(26.dp))
                Text("${next.second} · ${next.third}", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                remaining?.let {
                    Text("faltam $it", color = HomeGold, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences("ummah_prefs", 0) }
            val dayKey = remember { SimpleDateFormat("yyyyMMdd", Locale.US) }
            var version by remember { mutableIntStateOf(0) }
            fun prayed(date: Calendar): Set<String> =
                prefs.getStringSet("prayed_${dayKey.format(date.time)}", emptySet()) ?: emptySet()
            val done = remember(version) { prayed(today) }

            AdhanWarningCard(state.isAdhanEnabled)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                salah.forEach { (key, name, time) ->
                    val isNext = key == next.first
                    val content = if (isNext) colors.onPrimary else colors.onSurface
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(30.dp))
                            .background(if (isNext) colors.primary else colors.surface)
                            .clickable {
                                val updated = if (key in done) done - key else done + key
                                prefs.edit().putStringSet("prayed_${dayKey.format(today.time)}", updated).apply()
                                version++
                            }
                            .padding(vertical = 10.dp)
                            .testTag("home_prayer_$key"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            if (key in done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            if (key in done) "Rezada" else "Por rezar",
                            tint = content, modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(name, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = content, maxLines = 1)
                        Text(time, fontSize = 11.sp, color = content)
                    }
                }
            }

            TextButton(
                onClick = { allTimes = true },
                modifier = Modifier.align(Alignment.CenterHorizontally).testTag("home_edit_times")
            ) {
                Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Editar horários de salah")
            }

            VirtueBanners(friday, today.get(Calendar.DAY_OF_YEAR), ::act) { details = it.id }

            Surface(shape = RoundedCornerShape(24.dp), color = colors.surface) {
                Column(Modifier.padding(16.dp)) {
                    Text("As minhas orações", fontWeight = FontWeight.Bold, color = colors.onSurface)
                    Text("Últimos 7 dias · toque numa salah para marcar", fontSize = 11.sp, color = colors.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        (-6..0).forEach { offset ->
                            val date = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, offset) }
                            val count = remember(version) { prayed(date).size }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(
                                        progress = { count / 5f },
                                        color = if (offset == 0) HomeGold else colors.primary,
                                        trackColor = colors.primaryContainer,
                                        strokeWidth = 4.dp
                                    )
                                    Text(count.toString(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                                }
                                Text(
                                    "DSTQQSS"[date.get(Calendar.DAY_OF_WEEK) - 1].toString(),
                                    fontSize = 10.sp, color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Shortcut("Horários", Icons.Default.Schedule, "home_times") { allTimes = true }
                Shortcut("Qur'an", Icons.AutoMirrored.Filled.MenuBook, "home_quran") { viewModel.selectTab(NavTab.QURAN) }
                Shortcut("Tasbih", Icons.Default.Fingerprint, "home_tasbih") { viewModel.selectTab(NavTab.TASBIH) }
                Shortcut("Calendário", Icons.Default.CalendarMonth, "home_calendar") { viewModel.selectTab(NavTab.CALENDAR) }
            }
        }
    }
}

@Composable
private fun RowScope.Shortcut(label: String, icon: ImageVector, tag: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        modifier = Modifier.weight(1f).testTag(tag)
    ) {
        Column(Modifier.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(colors.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = colors.onPrimaryContainer)
            }
            Spacer(Modifier.height(8.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.onSurface, maxLines = 1)
        }
    }
}

@Composable
private fun MosqueSlides() {
    val context = LocalContext.current
    val pager = rememberPagerState { Slides.size }
    LaunchedEffect(pager.settledPage) {
        delay(5000)
        pager.animateScrollToPage((pager.settledPage + 1) % Slides.size)
    }
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            val image by produceState<ImageBitmap?>(null, page) {
                value = withContext(Dispatchers.IO) {
                    runCatching {
                        context.assets.open("slides/${page + 1}.jpg").use {
                            BitmapFactory.decodeStream(it)?.asImageBitmap()
                        }
                    }.getOrNull()
                }
            }
            Box(Modifier.fillMaxSize()) {
                image?.let {
                    Image(it, Slides[page].first, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
                // Escurece a foto para o texto se ler bem
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.7f))
                        )
                    )
                )
                Column(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 24.dp)) {
                    Text(Slides[page].first, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Foto: ${Slides[page].second}", color = Color.White.copy(alpha = 0.75f), fontSize = 9.sp)
                }
            }
        }
        Row(
            Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(Slides.size) {
                Box(
                    Modifier
                        .size(if (it == pager.currentPage) 8.dp else 5.dp)
                        .clip(CircleShape)
                        .background(if (it == pager.currentPage) HomeGold else Color.White.copy(alpha = 0.6f))
                )
            }
        }
        // Borda arredondada da folha de baixo
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(MaterialTheme.colorScheme.background)
        )
    }
}
