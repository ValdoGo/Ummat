package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SurahMeta
import com.example.data.repository.QuranDataStore
import com.example.ui.components.Immersive
import com.example.util.Bookmarks
import com.example.util.Mushaf

private val ArchGold = Color(0xFFE9C46A)

private class HomeColors(
    val page: Color, val card: Color, val text: Color, val sub: Color, val track: Color,
    val header: List<Color>, val arch: Color, val kicker: Color
)

private val LightHome = HomeColors(
    page = Color(0xFFFBF3E4), card = Color.White, text = Color(0xFF2A1F14), sub = Color(0xFF8A7B66),
    track = Color(0xFFF1E6CF), header = listOf(Color(0xFF12805C), Color(0xFF06382A)),
    arch = Color(0xCC04281E), kicker = Color(0xFFB46F0E)
)

private val DarkHome = HomeColors(
    page = Color(0xFF071A14), card = Color(0xFF0F2A20), text = Color(0xFFF6EEDC), sub = Color(0xFF9FB1A6),
    track = Color(0xFF1D3D30), header = listOf(Color(0xFF0E5A41), Color(0xFF03201A)),
    arch = Color(0xCC021A13), kicker = Color(0xFFF2B544)
)

/** Ecrã inicial da aba Qur'an: continuar a ler, Mushaf PDF, Digital ou MP3. */
@Composable
internal fun QuranHome(
    surahs: List<SurahMeta>,
    onContinue: (Int) -> Unit,
    onPdf: () -> Unit,
    onDigital: () -> Unit,
    onMp3: () -> Unit
) {
    val context = LocalContext.current
    val colors = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) DarkHome else LightHome
    Immersive.Apply(colors.header.first(), colors.page, darkIcons = false)
    val saved = remember {
        context.getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE).getInt("mushaf_last_page", 0)
    }
    val marks = remember { Bookmarks.mostUsed(context) }
    val file = if (saved == 0) Mushaf.FIRST_FILE else saved
    val surah = Mushaf.surahsOn(file).first()
    val name = surahs.firstOrNull { it.number == surah }?.name_english ?: "Surah $surah"

    Column(Modifier.fillMaxSize().background(colors.page).verticalScroll(rememberScrollState())) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(282.dp)
                .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                .background(Brush.verticalGradient(colors.header))
        ) {
            StarPattern(Modifier.matchParentSize())
            Arch(colors, Modifier.fillMaxSize().padding(start = 44.dp, end = 44.dp, top = 14.dp))
        }

        // O cartão "Continuar" sobrepõe-se ao fundo do arco.
        Row(
            Modifier
                .padding(horizontal = 22.dp)
                .offset(y = (-30).dp)
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(20.dp))
                .background(colors.card, RoundedCornerShape(20.dp))
                .clickable { onContinue(file) }
                .padding(horizontal = 16.dp, vertical = 13.dp)
                .testTag("quran_continue"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    if (saved == 0) "COMEÇAR A LER" else "CONTINUAR A LER",
                    color = colors.kicker, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "$name · página ${Mushaf.printedPage(file)}",
                    color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1
                )
                Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(5.dp).clip(CircleShape).background(colors.track)) {
                    Box(
                        Modifier
                            .fillMaxWidth(Mushaf.printedPage(file).toFloat() / Mushaf.printedPage(Mushaf.LAST_FILE))
                            .fillMaxHeight()
                            .background(Color(0xFFE9A93A))
                    )
                }
            }
            Box(Modifier.size(44.dp).background(Color(0xFFF2B544), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.PlayArrow, "Continuar", tint = Color(0xFF3A2600))
            }
        }

        Column(
            Modifier.padding(horizontal = 22.dp).offset(y = (-16).dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Os 3 marcadores mais usados, a um toque.
            if (marks.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Os meus marcadores", color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Ver todos ›", color = colors.kicker, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            Bookmarks.openTab = true
                            onPdf()
                        }.testTag("quran_all_marks")
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    marks.forEach { mark ->
                        Column(
                            Modifier
                                .weight(1f)
                                .shadow(3.dp, RoundedCornerShape(18.dp))
                                .background(colors.card, RoundedCornerShape(18.dp))
                                .clickable {
                                    Bookmarks.used(context, mark.file)
                                    onContinue(mark.file)
                                }
                                .padding(10.dp)
                                .testTag("quran_mark_${mark.file}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Ribbon(mark.color, Modifier.size(width = 16.dp, height = 24.dp))
                            Text(
                                mark.title, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Text("p. ${Mushaf.printedPage(mark.file)}", color = colors.sub, fontSize = 11.sp)
                        }
                    }
                    repeat(3 - marks.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            ModeRow(
                colors, Icons.AutoMirrored.Filled.MenuBook, listOf(Color(0xFF1C9A70), Color(0xFF0B5B41)),
                "Mushaf PDF", "Como no livro", "quran_pdf", onPdf
            )
            ModeRow(
                colors, Icons.Default.Translate, listOf(Color(0xFFF2B544), Color(0xFFD9821B)),
                "Digital", "Texto e tradução", "quran_digital", onDigital
            )
            ModeRow(
                colors, Icons.Default.Headphones, listOf(Color(0xFFE27457), Color(0xFFB4432F)),
                "Ouvir MP3", "${QuranDataStore.popularReciters.size} recitadores", "quran_mp3", onMp3
            )
        }
    }
}

/** Estrelas de oito pontas em linhas douradas. */
@Composable
private fun StarPattern(modifier: Modifier) {
    Canvas(modifier.clipToBounds()) {
        val tile = 56.dp.toPx()
        val line = Stroke(1.dp.toPx())
        val color = ArchGold.copy(alpha = 0.17f)
        val half = 12.dp.toPx()
        val tip = 17.dp.toPx()
        var y = 0f
        while (y < size.height) {
            var x = 0f
            while (x < size.width) {
                val c = Offset(x + tile / 2, y + tile / 2)
                val square = Path().apply {
                    moveTo(c.x - half, c.y - half); lineTo(c.x + half, c.y - half)
                    lineTo(c.x + half, c.y + half); lineTo(c.x - half, c.y + half); close()
                }
                val diamond = Path().apply {
                    moveTo(c.x, c.y - tip); lineTo(c.x + tip, c.y)
                    lineTo(c.x, c.y + tip); lineTo(c.x - tip, c.y); close()
                }
                drawPath(square, color, style = line)
                drawPath(diamond, color, style = line)
                drawLine(color, Offset(x, c.y), Offset(c.x - tip, c.y))
                drawLine(color, Offset(c.x + tip, c.y), Offset(x + tile, c.y))
                drawLine(color, Offset(c.x, y), Offset(c.x, c.y - tip))
                drawLine(color, Offset(c.x, c.y + tip), Offset(c.x, y + tile))
                x += tile
            }
            y += tile
        }
    }
}

@Composable
private fun Arch(colors: HomeColors, modifier: Modifier) {
    Box(modifier) {
        Canvas(Modifier.matchParentSize()) {
            val r = minOf(size.width / 2, 140.dp.toPx())
            fun arch(closed: Boolean) = Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, r)
                arcTo(androidx.compose.ui.geometry.Rect(0f, 0f, r * 2, r * 2), 180f, 90f, false)
                lineTo(size.width - r, 0f)
                arcTo(androidx.compose.ui.geometry.Rect(size.width - r * 2, 0f, size.width, r * 2), 270f, 90f, false)
                lineTo(size.width, size.height)
                if (closed) close()
            }
            drawPath(arch(true), colors.arch)
            drawPath(arch(false), ArchGold, style = Stroke(2.dp.toPx()))
        }
        Column(Modifier.fillMaxWidth().padding(top = 52.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("القرآن الكريم", color = Color(0xFFF4D27A), fontSize = 38.sp)
            Text("Al-Qur'an", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("Como quer continuar hoje?", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun ModeRow(
    colors: HomeColors,
    icon: ImageVector,
    gradient: List<Color>,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(22.dp))
            .background(colors.card, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(52.dp).background(Brush.linearGradient(gradient), RoundedCornerShape(17.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = colors.sub, fontSize = 12.sp)
        }
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = colors.sub.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
    }
}
