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
import com.example.ui.components.BackCircle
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

/** Aba Qur'an: ecrã inicial e, a partir dele, PDF, Digital ou MP3. */
@Composable
fun QuranHub(viewModel: IslamicViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    var section by rememberSaveable { mutableStateOf("") }
    var continueFile by rememberSaveable { mutableIntStateOf(0) }
    val reading = state.selectedSurahDetail != null || state.selectedJuzData != null
    // Uma surah aberta de outro ecrã vai direta ao Digital.
    LaunchedEffect(reading) { if (reading) section = "digital" }

    when {
        reading || section == "digital" ->
            QuranScreen(viewModel = viewModel, onBack = { section = "" })
        section == "pdf" ->
            MushafScreen(surahs = state.quranSurahs, initialFile = continueFile, onBack = { section = "" })
        section == "mp3" ->
            Mp3Screen(surahs = state.quranSurahs, onPlay = { viewModel.stopAudio() }, onBack = { section = "" })
        else -> {
            BackHandler(onBack = onBack)
            QuranHome(
                surahs = state.quranSurahs,
                onContinue = { continueFile = it; section = "pdf" },
                onPdf = { continueFile = 0; section = "pdf" },
                onDigital = { section = "digital" },
                onMp3 = { section = "mp3" }
            )
        }
    }
}

@Composable
private fun Mp3Screen(
    surahs: List<SurahMeta>,
    onPlay: () -> Unit,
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
    var toDelete by remember { mutableStateOf<QuranDownload?>(null) }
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
    val reciterName = { id: Int -> QuranDataStore.popularReciters.firstOrNull { it.id == id }?.name ?: "" }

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
            surah = surahs[current - 1],
            reciter = reciterName(who),
            reciterInitial = QuranDataStore.popularReciters.firstOrNull { it.id == who }
                ?.name_arabic?.take(1) ?: "",
            download = item,
            onClose = { fullPlayer = false },
            onToggle = { play(current, who) },
            onPrevious = { if (current > 1) play(current - 1, who) },
            onNext = { if (current < 114) play(current + 1, who) },
            onDownload = { if (item == null) download(current, who) },
            onReciter = { pickReciter = true }
        )
    } else {
        Column(Modifier.fillMaxSize().background(colors.background)) {
            Row(
                Modifier.padding(start = 14.dp, top = 6.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BackCircle(colors.onBackground, onBack)
                Text(
                    "Ouvir MP3", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.onBackground,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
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
                    label = { Text("Baixadas (${downloads.count { it.ready }})") }
                )
            }
            val text = query.trim()
            fun matches(it: SurahMeta) = text.isEmpty() || it.name_english.contains(text, true) ||
                it.name_arabic.contains(text) || it.number.toString() == text
            // "Baixadas" junta o que foi guardado com qualquer recitador; "Todas" segue o recitador escolhido.
            val rows: List<Pair<SurahMeta, Int>> =
                if (onlySaved) downloads.filter { it.ready }.map { surahs[it.surah - 1] to it.reciterId }
                    .filter { matches(it.first) }
                else surahs.filter { matches(it) }.map { it to reciter }
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onlySaved && rows.isEmpty()) item {
                    Text(
                        if (text.isEmpty()) "Ainda não há surahs baixadas." else "Nenhuma surah baixada com esse nome.",
                        color = colors.onSurfaceVariant, modifier = Modifier.padding(12.dp)
                    )
                }
                items(rows, key = { "${it.second}_${it.first.number}" }) { (surah, who) ->
                    val item = downloads.firstOrNull { it.surah == surah.number && it.reciterId == who }
                    val current = Mp3Player.surah == surah.number && Mp3Player.reciter == who
                    Surface(
                        onClick = { play(surah.number, who) },
                        color = if (current) colors.primaryContainer else colors.surface,
                        contentColor = if (current) colors.onPrimaryContainer else colors.onSurface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag(if (onlySaved) "mp3_saved_${who}_${surah.number}" else "mp3_surah_${surah.number}")
                    ) {
                        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(surah.number.toString(), fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp))
                            Column(Modifier.weight(1f)) {
                                Text(surah.name_english, fontWeight = FontWeight.Bold)
                                Text(if (onlySaved) reciterName(who) else "${surah.verses_count} ayahs", fontSize = 11.sp)
                            }
                            Text(surah.name_arabic, fontSize = 18.sp)
                            IconButton(onClick = {
                                if (item == null) download(surah.number, who) else toDelete = item
                            }) {
                                when {
                                    item == null -> Icon(Icons.Default.Download, "Baixar")
                                    item.ready -> Icon(Icons.Default.CheckCircle, "Disponível offline")
                                    else -> Text("${item.percent}%", fontSize = 11.sp)
                                }
                            }
                            IconButton(onClick = { play(surah.number, who) }) {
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

    toDelete?.let { saved ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Apagar download?") },
            text = { Text("${surahs[saved.surah - 1].name_english} · ${reciterName(saved.reciterId)}") },
            confirmButton = {
                TextButton(onClick = {
                    QuranDownloads.delete(context, saved.reciterId, saved.surah)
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

internal fun clock(milliseconds: Int): String {
    val seconds = milliseconds / 1000
    return if (seconds >= 3600) "%d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60)
    else "%d:%02d".format(seconds / 60, seconds % 60)
}
