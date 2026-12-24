package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.SurahMeta
import com.example.data.repository.QuranDataStore
import com.example.ui.IslamicViewModel
import com.example.util.Mp3Player
import com.example.util.QuranDownload
import com.example.util.QuranDownloads
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val Gold = Color(0xFFFFC61A)

@Composable
private fun playerColor() =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFF02150F) else Color(0xFF053B2E)

/** Entrada da aba Qur'an: leitura (Digital e PDF) ou MP3. */
@Composable
fun QuranHub(viewModel: IslamicViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    var mp3 by rememberSaveable { mutableStateOf(false) }
    val reading = state.selectedSurahDetail != null || state.selectedJuzData != null
    // Dentro de uma página (PDF, Digital ou leitor MP3) o seletor esconde-se para dar espaço.
    var insideReading by remember { mutableStateOf(false) }
    var insidePlayer by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize().background(colors.background)) {
        if (!reading && !(if (mp3) insidePlayer else insideReading)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .padding(4.dp)
            ) {
                listOf("PDF e Digital" to false, "MP3" to true).forEach { (label, value) ->
                    val selected = mp3 == value
                    Text(
                        label,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (selected) colors.primary else Color.Transparent)
                            .clickable { mp3 = value }
                            .padding(vertical = 10.dp)
                            .testTag(if (value) "quran_tab_mp3" else "quran_tab_read")
                    )
                }
            }
        }
        Box(Modifier.weight(1f)) {
            if (mp3 && !reading) {
                Mp3Screen(
                    surahs = state.quranSurahs,
                    onPlay = { viewModel.stopAudio() },
                    onFullPlayer = { insidePlayer = it },
                    onBack = { mp3 = false }
                )
            } else {
                QuranScreen(viewModel = viewModel, onBack = onBack, onInside = { insideReading = it })
            }
        }
    }
}

@Composable
private fun Mp3Screen(
    surahs: List<SurahMeta>,
    onPlay: () -> Unit,
    onFullPlayer: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val prefs = remember { context.getSharedPreferences("ummah_prefs", 0) }
    var reciter by rememberSaveable { mutableIntStateOf(prefs.getInt("mp3_reciter", 1)) }
    var query by rememberSaveable { mutableStateOf("") }
    var onlySaved by rememberSaveable { mutableStateOf(false) }
    var fullPlayer by rememberSaveable { mutableStateOf(false) }
    var pickReciter by remember { mutableStateOf(false) }
    var offline by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Int?>(null) }
    var downloads by remember { mutableStateOf(emptyList<QuranDownload>()) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(refresh) {
        withContext(Dispatchers.IO) { Mp3Player.installBundled(context) }
        while (true) {
            downloads = withContext(Dispatchers.IO) { QuranDownloads.list(context) }
            delay(1000)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            Mp3Player.refreshPosition()
            delay(500)
        }
    }

    if (surahs.size < 114) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val showPlayer = fullPlayer && Mp3Player.surah > 0
    LaunchedEffect(showPlayer) { onFullPlayer(showPlayer) }
    val reciterName = { id: Int -> QuranDataStore.popularReciters.firstOrNull { it.id == id }?.name ?: "" }
    val saved = downloads.filter { it.reciterId == reciter }.associateBy { it.surah }

    fun play(surah: Int, who: Int) {
        if (Mp3Player.surah == surah && Mp3Player.reciter == who && Mp3Player.duration > 0) {
            Mp3Player.toggle()
        } else if (Mp3Player.open(context, surah, who)) {
            onPlay()
        } else {
            offline = true
        }
    }

    fun download(surah: Int, who: Int) {
        if (!Mp3Player.isOnline(context)) {
            offline = true
            return
        }
        QuranDownloads.start(context, QuranDownloads.audioUrl(who, surah), who, surah, surahs[surah - 1].name_english)
        refresh++
    }

    BackHandler { if (fullPlayer) fullPlayer = false else onBack() }

    if (showPlayer) {
        val current = Mp3Player.surah
        val who = Mp3Player.reciter
        val item = downloads.firstOrNull { it.surah == current && it.reciterId == who }
        FullPlayer(
            title = surahs[current - 1].name_english,
            arabic = surahs[current - 1].name_arabic,
            reciter = reciterName(who),
            download = item,
            onClose = { fullPlayer = false },
            onToggle = { play(current, who) },
            onPrevious = { if (current > 1) play(current - 1, who) },
            onNext = { if (current < 114) play(current + 1, who) },
            onDownload = { if (item == null) download(current, who) },
            onReciter = { pickReciter = true }
        )
    } else {
        Column(Modifier.fillMaxSize()) {
            Surface(
                onClick = { pickReciter = true },
                color = colors.primary,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Headphones, null, tint = colors.onPrimary, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Reciter", color = colors.onPrimary, fontSize = 12.sp)
                        Text(reciterName(reciter), color = colors.onPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("Toque para mudar", color = colors.onPrimary, fontSize = 11.sp)
                    }
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Procurar surah") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !onlySaved, onClick = { onlySaved = false }, label = { Text("Todas") })
                FilterChip(
                    selected = onlySaved,
                    onClick = { onlySaved = true },
                    label = { Text("Baixadas (${saved.values.count { it.ready }})") }
                )
            }
            val text = query.trim()
            val shown = surahs.filter {
                (!onlySaved || saved[it.number]?.ready == true) &&
                    (text.isEmpty() || it.name_english.contains(text, true) ||
                        it.name_arabic.contains(text) || it.number.toString() == text)
            }
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(shown, key = { it.number }) { surah ->
                    val item = saved[surah.number]
                    val current = Mp3Player.surah == surah.number && Mp3Player.reciter == reciter
                    Surface(
                        onClick = { play(surah.number, reciter) },
                        color = if (current) colors.primaryContainer else colors.surface,
                        contentColor = if (current) colors.onPrimaryContainer else colors.onSurface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("mp3_surah_${surah.number}")
                    ) {
                        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(surah.number.toString(), fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp))
                            Column(Modifier.weight(1f)) {
                                Text(surah.name_english, fontWeight = FontWeight.Bold)
                                Text("${surah.verses_count} ayahs", fontSize = 11.sp)
                            }
                            Text(surah.name_arabic, fontSize = 18.sp)
                            IconButton(onClick = {
                                if (item == null) download(surah.number, reciter) else toDelete = surah.number
                            }) {
                                when {
                                    item == null -> Icon(Icons.Default.Download, "Baixar")
                                    item.ready -> Icon(Icons.Default.CheckCircle, "Disponível offline")
                                    else -> Text("${item.percent}%", fontSize = 11.sp)
                                }
                            }
                            IconButton(onClick = { play(surah.number, reciter) }) {
                                Icon(
                                    if (current && Mp3Player.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    "Ouvir"
                                )
                            }
                        }
                    }
                }
            }
            if (Mp3Player.surah > 0) {
                Surface(
                    onClick = { fullPlayer = true },
                    color = playerColor(),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().padding(8.dp).testTag("mp3_mini_player")
                ) {
                    Column {
                        Row(Modifier.padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(surahs[Mp3Player.surah - 1].name_english, fontWeight = FontWeight.Bold)
                                Text(reciterName(Mp3Player.reciter), fontSize = 11.sp)
                            }
                            IconButton(onClick = { Mp3Player.toggle() }) {
                                Icon(if (Mp3Player.playing) Icons.Default.Pause else Icons.Default.PlayArrow, "Tocar ou pausar")
                            }
                            IconButton(onClick = { if (Mp3Player.surah < 114) play(Mp3Player.surah + 1, Mp3Player.reciter) }) {
                                Icon(Icons.Default.SkipNext, "Seguinte")
                            }
                        }
                        LinearProgressIndicator(
                            progress = { if (Mp3Player.duration > 0) Mp3Player.position.toFloat() / Mp3Player.duration else 0f },
                            color = Gold,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }

    if (pickReciter) {
        AlertDialog(
            onDismissRequest = { pickReciter = false },
            title = { Text("Escolher reciter") },
            text = {
                LazyColumn {
                    items(QuranDataStore.popularReciters) { option ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                reciter = option.id
                                prefs.edit().putInt("mp3_reciter", option.id).apply()
                                pickReciter = false
                                // No leitor, a mesma surah passa para o novo reciter
                                if (fullPlayer) play(Mp3Player.surah, option.id)
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = option.id == reciter, onClick = null, modifier = Modifier.padding(12.dp))
                            Text(option.name)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickReciter = false }) { Text("Fechar") } }
        )
    }

    toDelete?.let { surah ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Apagar download?") },
            text = { Text(surahs[surah - 1].name_english) },
            confirmButton = {
                TextButton(onClick = {
                    QuranDownloads.delete(context, reciter, surah)
                    toDelete = null
                    refresh++
                }) { Text("Apagar") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancelar") } }
        )
    }

    if (offline) {
        OfflineDialog(
            onDismiss = { offline = false },
            onSaved = {
                offline = false
                fullPlayer = false
                onlySaved = true
                query = ""
            }
        )
    }
}

@Composable
private fun OfflineDialog(onDismiss: () -> Unit, onSaved: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(30.dp), color = colors.surface, modifier = Modifier.testTag("mp3_offline")) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(96.dp).clip(CircleShape).background(Gold.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.WifiOff, null, tint = colors.primary, modifier = Modifier.size(52.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text("Está offline", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Este surah ainda não foi baixado. Ligue os dados ou o Wi-Fi para o ouvir.",
                    textAlign = TextAlign.Center,
                    color = colors.onSurfaceVariant
                )
                Spacer(Modifier.height(18.dp))
                Button(onClick = onSaved, modifier = Modifier.fillMaxWidth()) { Text("Ouvir os baixados") }
                TextButton(onClick = onDismiss) { Text("Fechar") }
            }
        }
    }
}

private fun clock(milliseconds: Int): String {
    val seconds = milliseconds / 1000
    return if (seconds >= 3600) "%d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60)
    else "%d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
private fun FullPlayer(
    title: String,
    arabic: String,
    reciter: String,
    download: QuranDownload?,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDownload: () -> Unit,
    onReciter: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(playerColor())
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .testTag("mp3_full_player"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(onClick = onClose, modifier = Modifier.align(Alignment.Start)) {
            Icon(Icons.Default.KeyboardArrowDown, "Fechar leitor", tint = Color.White)
        }
        Box(Modifier.size(210.dp).clip(CircleShape).background(Color(0xFF0B6E4F)), contentAlignment = Alignment.Center) {
            Text(arabic, color = Color.White, fontSize = 40.sp, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(18.dp))
        Text(title, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text(reciter, color = Color.White.copy(alpha = 0.7f))
        Slider(
            value = Mp3Player.position.toFloat(),
            onValueChange = { Mp3Player.seek(it.toInt()) },
            valueRange = 0f..Mp3Player.duration.coerceAtLeast(1).toFloat(),
            colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Gold)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(clock(Mp3Player.position), color = Color.White, fontSize = 12.sp)
            Text(clock(Mp3Player.duration), color = Color.White, fontSize = 12.sp)
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrevious) { Icon(Icons.Default.SkipPrevious, "Surah anterior", tint = Color.White) }
            IconButton(onClick = { Mp3Player.seek(Mp3Player.position - 10_000) }) {
                Icon(Icons.Default.Replay10, "Recuar 10 segundos", tint = Color.White, modifier = Modifier.size(36.dp))
            }
            Box(Modifier.size(76.dp).clip(CircleShape).background(Gold).clickable { onToggle() }, contentAlignment = Alignment.Center) {
                if (Mp3Player.loading) {
                    CircularProgressIndicator(color = Color(0xFF053B2E))
                } else {
                    Icon(
                        if (Mp3Player.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                        "Tocar ou pausar", tint = Color(0xFF053B2E), modifier = Modifier.size(42.dp)
                    )
                }
            }
            IconButton(onClick = { Mp3Player.seek(Mp3Player.position + 10_000) }) {
                Icon(Icons.Default.Forward10, "Adiantar 10 segundos", tint = Color.White, modifier = Modifier.size(36.dp))
            }
            IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, "Surah seguinte", tint = Color.White) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Option(Icons.Default.Speed, "${Mp3Player.speed}x", false) { Mp3Player.nextSpeed() }
            Option(Icons.Default.Repeat, "Repetir", Mp3Player.repeat) { Mp3Player.repeat = !Mp3Player.repeat }
            val sleep = Mp3Player.sleepMinutes
            Option(Icons.Default.Bedtime, if (sleep == 0) "Temporizador" else "$sleep min", sleep > 0) { Mp3Player.nextSleep() }
            val label = when {
                download == null -> "Baixar"
                download.ready -> "Baixado"
                else -> "${download.percent}%"
            }
            Option(if (download?.ready == true) Icons.Default.CheckCircle else Icons.Default.Download, label, download?.ready == true, onDownload)
        }
        TextButton(onClick = onReciter) { Text("Mudar de reciter", color = Color.White) }
    }
}

@Composable
private fun Option(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .width(76.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = if (active) Gold else Color.White)
        Text(label, color = if (active) Gold else Color.White, fontSize = 10.sp, maxLines = 1)
    }
}
