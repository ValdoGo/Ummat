package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import com.example.ui.components.BackCircle
import com.example.ui.components.Immersive
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SurahMeta
import com.example.util.Bookmarks
import com.example.util.Mushaf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.util.Bookmark as Mark

private const val PREF_LAST = "mushaf_last_page"
private const val PREF_NIGHT = "mushaf_night"

/** Alcorão em PDF (imagens das páginas): lista de surahs e leitor. */
@Composable
fun MushafScreen(surahs: List<SurahMeta>, onBack: () -> Unit, initialFile: Int = 0) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE) }
    var openFile by rememberSaveable { mutableIntStateOf(initialFile) } // 0 = lista
    var query by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    // 0 = Surah, 1 = Juz, 2 = Marcadores. Fica aqui para se manter ao voltar do leitor.
    var tab by rememberSaveable { mutableIntStateOf(if (Bookmarks.openTab) 2 else 0) }
    LaunchedEffect(Unit) { Bookmarks.openTab = false }

    // Quem veio de "Continuar" volta ao ecrã inicial; quem veio da lista volta à lista.
    val closeReader = { if (initialFile != 0) onBack() else openFile = 0 }
    BackHandler { if (openFile != 0) closeReader() else onBack() }

    if (openFile == 0) {
        MushafIndex(
            surahs = surahs,
            query = query,
            onQuery = { query = it },
            listState = listState,
            tab = tab,
            onTab = { tab = it },
            lastFile = prefs.getInt(PREF_LAST, 0),
            onOpen = { openFile = it },
            onBack = onBack
        )
    } else {
        MushafReader(surahs = surahs, startFile = openFile, onPage = { prefs.edit().putInt(PREF_LAST, it).apply() }) {
            closeReader()
        }
    }
}

@Composable
private fun MushafTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surface, shadowElevation = 2.dp) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = colors.primary)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            actions()
        }
    }
}

@Composable
private fun MushafIndex(
    surahs: List<SurahMeta>,
    query: String,
    onQuery: (String) -> Unit,
    listState: LazyListState,
    tab: Int,
    onTab: (Int) -> Unit,
    lastFile: Int,
    onOpen: (Int) -> Unit,
    onBack: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var askPage by rememberSaveable { mutableStateOf(false) }
    val juzState = rememberLazyListState()
    val text = query.trim()
    val filtered = surahs.filter {
        text.isEmpty() || it.name_english.contains(text, ignoreCase = true) ||
            it.name_arabic.contains(text) || it.number.toString() == text
    }

    Column(Modifier.fillMaxSize().background(colors.background)) {
        MushafTopBar(
            "Qur'an em PDF",
            listOf("Escolha a surah", "Escolha o juz", "As suas páginas guardadas")[tab],
            onBack
        )

        // A procura é de surahs e juz; não se aplica aos marcadores.
        if (tab != 2) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (lastFile != 0) {
                    Button(onClick = { onOpen(lastFile) }, modifier = Modifier.weight(1f)) {
                        Text("Continuar p. ${Mushaf.printedPage(lastFile)}", maxLines = 1)
                    }
                }
                OutlinedButton(onClick = { askPage = true }, modifier = Modifier.weight(1f)) {
                    Text("Ir para a página", maxLines = 1)
                }
            }
        }

        TabRow(selectedTabIndex = tab, containerColor = colors.background, modifier = Modifier.padding(top = 8.dp)) {
            listOf("Surah" to "mushaf_tab_surah", "Juz" to "mushaf_tab_juz", "Marcadores" to "mushaf_tab_marks")
                .forEachIndexed { index, (label, tag) ->
                    Tab(
                        selected = tab == index,
                        onClick = { onTab(index) },
                        text = { Text(label, fontWeight = FontWeight.Bold, maxLines = 1) },
                        modifier = Modifier.testTag(tag)
                    )
                }
        }

        if (tab == 2) {
            BookmarkList(surahs, onOpen)
        } else if (tab == 1) {
            LazyColumn(
                state = juzState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items((1..30).toList(), key = { it }) { juz ->
                    val (arabic, latin) = Mushaf.JUZ_NAMES[juz - 1]
                    Card(
                        onClick = { onOpen(Mushaf.juzStartFile(juz)) },
                        modifier = Modifier.fillMaxWidth().testTag("mushaf_juz_$juz"),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(juz.toString(), color = colors.primary, fontWeight = FontWeight.Bold, modifier = Modifier.width(40.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Juz $juz · $latin", fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                                Text(
                                    "Página ${Mushaf.printedPage(Mushaf.juzStartFile(juz))}",
                                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                                )
                            }
                            Text(arabic, style = MaterialTheme.typography.titleLarge, color = colors.primary)
                        }
                    }
                }
            }
        } else {
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            placeholder = { Text("Nome ou número da surah") },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = colors.primary) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.number }) { surah ->
                Card(
                    onClick = { onOpen(Mushaf.startFile(surah.number)) },
                    modifier = Modifier.fillMaxWidth().testTag("mushaf_surah_${surah.number}"),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            surah.number.toString(), color = colors.primary, fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(40.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(surah.name_english, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                            Text(
                                "Página ${Mushaf.printedPage(Mushaf.startFile(surah.number))}",
                                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                            )
                        }
                        Text(surah.name_arabic, style = MaterialTheme.typography.titleLarge, color = colors.primary)
                    }
                }
            }
        }
        }
    }

    if (askPage) {
        PageDialog(onDismiss = { askPage = false }) {
            askPage = false
            onOpen(it)
        }
    }
}

@Composable
private fun PageDialog(onDismiss: () -> Unit, onOpen: (Int) -> Unit) {
    var value by remember { mutableStateOf("") }
    val first = Mushaf.printedPage(Mushaf.FIRST_FILE)
    val last = Mushaf.printedPage(Mushaf.LAST_FILE)
    val page = value.toIntOrNull()?.takeIf { it in first..last }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ir para a página") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { new -> value = new.filter { it.isDigit() }.take(3) },
                label = { Text("De $first a $last") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        },
        confirmButton = {
            TextButton(enabled = page != null, onClick = { page?.let { onOpen(Mushaf.fileForPrintedPage(it)) } }) {
                Text("Abrir")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun MushafReader(surahs: List<SurahMeta>, startFile: Int, onPage: (Int) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE) }
    var zoomed by remember { mutableStateOf(false) }
    var askPage by rememberSaveable { mutableStateOf(false) }
    // Guardado para não voltar à primeira página ao rodar o telefone.
    var current by rememberSaveable(startFile) { mutableIntStateOf(startFile) }
    val pager = rememberPagerState(initialPage = current - Mushaf.FIRST_FILE) { Mushaf.PAGE_COUNT }

    var version by remember { mutableIntStateOf(0) }
    val saved = remember(version, current) { Bookmarks.list(context).firstOrNull { it.file == current } }
    var editing by remember { mutableStateOf<Mark?>(null) }
    var removed by remember { mutableStateOf<Mark?>(null) }

    LaunchedEffect(pager.currentPage) {
        current = pager.currentPage + Mushaf.FIRST_FILE
        zoomed = false
        onPage(current)
    }
    LaunchedEffect(askPage) { if (askPage) zoomed = false }

    val scope = rememberCoroutineScope()
    // Sem escolha do utilizador, a página segue o tema da app (claro ou escuro).
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var night by remember(dark) { mutableStateOf(prefs.getBoolean("$PREF_NIGHT$dark", dark)) }
    var controls by remember { mutableStateOf(false) }
    val paper = if (night) Color.Black else Color.White
    val ink = if (night) Color.White else Color(0xFF14231D)
    Immersive.Apply(paper, paper, darkIcons = !night)

    Box(Modifier.fillMaxSize().background(paper)) {
    Column(Modifier.fillMaxSize()) {
        BackCircle(ink, onClose, Modifier.padding(start = 14.dp, top = 6.dp, bottom = 4.dp))
        // reverseLayout: a página seguinte fica à esquerda, como no livro árabe.
        HorizontalPager(
            state = pager,
            reverseLayout = true,
            userScrollEnabled = !zoomed,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { index ->
            ZoomablePage(
                file = index + Mushaf.FIRST_FILE,
                night = night,
                active = index == pager.currentPage,
                onZoom = { zoomed = it },
                onTap = { controls = !controls }
            )
        }
    }
        // Fita no canto das páginas guardadas.
        saved?.let {
            Ribbon(
                it.color,
                Modifier.align(Alignment.TopEnd).padding(end = 28.dp).size(width = 24.dp, height = 44.dp)
                    .testTag("mushaf_ribbon")
            )
        }
        // Um toque na página mostra ou esconde estas opções.
        if (controls) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 6.dp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
            ) {
                Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "p. ${Mushaf.printedPage(current)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    TextButton(onClick = { askPage = true }) { Text("Ir para") }
                    IconButton(onClick = {
                        night = !night
                        prefs.edit().putBoolean("$PREF_NIGHT$dark", night).apply()
                    }) {
                        Icon(
                            if (night) Icons.Default.LightMode else Icons.Default.DarkMode,
                            if (night) "Modo claro" else "Modo noturno",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    // Um toque guarda a página; outro toque retira-a.
                    TextButton(
                        onClick = {
                            val mark = saved
                            if (mark == null) {
                                val new = Mark(current)
                                Bookmarks.save(context, new)
                                removed = null
                                editing = new
                            } else {
                                Bookmarks.remove(context, current)
                                removed = mark
                            }
                            version++
                        },
                        modifier = Modifier.testTag("mushaf_bookmark")
                    ) {
                        Icon(if (saved != null) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, null)
                        Text(if (saved != null) "Guardada" else "Guardar")
                    }
                }
            }
        }
        removed?.let { mark ->
            UndoBar(
                mark,
                onUndo = {
                    Bookmarks.save(context, mark)
                    removed = null
                    version++
                },
                onDone = { removed = null },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }

    editing?.let { mark ->
        BookmarkSheet(
            mark,
            "${surahName(surahs, mark.file)} · página ${Mushaf.printedPage(mark.file)} · Juz ${Bookmarks.juzOf(mark.file)}",
            onDismiss = { editing = null }
        ) {
            Bookmarks.save(context, it)
            editing = null
            version++
        }
    }

    if (askPage) {
        PageDialog(onDismiss = { askPage = false }) { file ->
            askPage = false
            scope.launch { pager.scrollToPage(file - Mushaf.FIRST_FILE) }
        }
    }
}

@Composable
private fun ZoomablePage(file: Int, night: Boolean, active: Boolean, onZoom: (Boolean) -> Unit, onTap: () -> Unit) {
    val context = LocalContext.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val bitmap by produceState<Bitmap?>(null, file) {
        value = withContext(Dispatchers.IO) {
            context.assets.open(Mushaf.asset(file)).use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 })
            }
        }
    }

    fun set(newScale: Float, pan: Offset, width: Int, height: Int) {
        scale = newScale.coerceIn(1f, 4f)
        val maxX = width * (scale - 1f) / 2f
        val maxY = height * (scale - 1f) / 2f
        offset = if (scale == 1f) Offset.Zero
        else Offset(pan.x.coerceIn(-maxX, maxX), pan.y.coerceIn(-maxY, maxY))
        onZoom(scale > 1f)
    }

    LaunchedEffect(active) {
        if (!active) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(file) {
                detectTapGestures(onTap = { onTap() }, onDoubleTap = { set(if (scale > 1f) 1f else 2.2f, Offset.Zero, size.width, size.height) })
            }
            .pointerInput(file) {
                // Só consome o gesto com dois dedos ou com zoom; assim o deslizar muda de página.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } > 1 || scale > 1f) {
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            if (zoom != 1f || pan != Offset.Zero) {
                                set(scale * zoom, offset * zoom + pan, size.width, size.height)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val image = bitmap
        if (image == null) {
            CircularProgressIndicator()
        } else {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = "Página ${Mushaf.printedPage(file)}",
                contentScale = ContentScale.Fit,
                colorFilter = if (night) INVERT else null,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("mushaf_page_$file")
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
        }
    }
}

private val INVERT = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)
