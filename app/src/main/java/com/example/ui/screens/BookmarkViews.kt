package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SurahMeta
import com.example.util.Bookmark
import com.example.util.Bookmarks
import com.example.util.Mushaf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/** Fita de marcador. */
@Composable
internal fun Ribbon(color: Int, modifier: Modifier = Modifier) {
    val paint = Color(Bookmarks.colors[color.coerceIn(0, Bookmarks.colors.lastIndex)])
    Canvas(modifier) {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(size.width / 2, size.height * 0.72f)
            lineTo(0f, size.height)
            close()
        }
        drawPath(path, paint)
    }
}

internal fun surahName(surahs: List<SurahMeta>, file: Int): String {
    val number = Mushaf.surahsOn(file).first()
    return surahs.firstOrNull { it.number == number }?.name_english ?: "Surah $number"
}

/** Barra "Marcador apagado" com Anular. */
@Composable
internal fun UndoBar(removed: Bookmark, onUndo: () -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    LaunchedEffect(removed) {
        delay(5000)
        onDone()
    }
    Surface(color = MaterialTheme.colorScheme.inverseSurface, shape = RoundedCornerShape(14.dp), modifier = modifier.fillMaxWidth().padding(16.dp)) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Marcador apagado", color = MaterialTheme.colorScheme.inverseOnSurface, modifier = Modifier.weight(1f))
            TextButton(onClick = onUndo) { Text("ANULAR", color = MaterialTheme.colorScheme.inversePrimary) }
        }
    }
}

/** Nome (opcional) e cor do marcador. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BookmarkSheet(bookmark: Bookmark, info: String, onDismiss: () -> Unit, onSave: (Bookmark) -> Unit) {
    var name by remember(bookmark.file) { mutableStateOf(bookmark.name) }
    var color by remember(bookmark.file) { mutableIntStateOf(bookmark.color) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            // Com o teclado aberto ou o telefone deitado, o botão Guardar continua acessível.
            Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Guardar marcador", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(info, style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(30) },
                label = { Text("Nome (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Memorizar", "Noite", "Sexta").forEach {
                    FilterChip(selected = name == it, onClick = { name = it }, label = { Text(it) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Bookmarks.colors.forEachIndexed { index, value ->
                    Box(
                        Modifier
                            .size(44.dp)
                            .border(3.dp, if (color == index) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(Color(value))
                            .clickable { color = index }
                    )
                }
            }
            Button(
                onClick = { onSave(bookmark.copy(name = name.trim(), color = color)) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Guardar") }
        }
    }
}

/** Separador Marcadores no índice do Mushaf. */
@Composable
internal fun BookmarkList(surahs: List<SurahMeta>, onOpen: (Int) -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var version by remember { mutableIntStateOf(0) }
    val items = remember(version) { Bookmarks.list(context) }
    var removed by remember { mutableStateOf<Bookmark?>(null) }
    var editing by remember { mutableStateOf<Bookmark?>(null) }
    val date = remember { SimpleDateFormat("d 'de' MMMM", Locale("pt", "PT")) }

    Box(Modifier.fillMaxSize()) {
        if (items.isEmpty()) {
            Text(
                "Ainda não tem marcadores. Ao ler, toque na página e depois em Guardar.",
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(24.dp)
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(items, key = { it.file }) { bookmark ->
                Card(
                    onClick = {
                        Bookmarks.used(context, bookmark.file)
                        onOpen(bookmark.file)
                    },
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    modifier = Modifier.fillMaxWidth().testTag("mushaf_mark_${bookmark.file}")
                ) {
                    Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Ribbon(bookmark.color, Modifier.size(width = 20.dp, height = 32.dp))
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(bookmark.title, fontWeight = FontWeight.Bold, color = colors.onSurface)
                            Text(
                                "${surahName(surahs, bookmark.file)} · p. ${Mushaf.printedPage(bookmark.file)} · Juz ${Bookmarks.juzOf(bookmark.file)}",
                                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                            )
                            Text(date.format(Date(bookmark.created)), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                        IconButton(onClick = { editing = bookmark }) { Icon(Icons.Default.Edit, "Editar", tint = colors.primary) }
                        IconButton(onClick = {
                            Bookmarks.remove(context, bookmark.file)
                            removed = bookmark
                            version++
                        }) { Icon(Icons.Default.Delete, "Apagar", tint = colors.onSurfaceVariant) }
                    }
                }
            }
        }
        removed?.let { bookmark ->
            UndoBar(
                bookmark,
                onUndo = {
                    Bookmarks.save(context, bookmark)
                    removed = null
                    version++
                },
                onDone = { removed = null },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    editing?.let { bookmark ->
        BookmarkSheet(
            bookmark,
            "${surahName(surahs, bookmark.file)} · página ${Mushaf.printedPage(bookmark.file)}",
            onDismiss = { editing = null }
        ) {
            Bookmarks.save(context, it)
            editing = null
            version++
        }
    }
}
