package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SurahMeta
import com.example.ui.components.BackCircle
import com.example.ui.components.Immersive
import com.example.util.Mp3Player
import com.example.util.QuranDownload

private val PlayerGold = Color(0xFFFFC61A)
private val PlayerGreen = Color(0xFF0E6B4F)

private class PlayerColors(
    val top: Color, val bottom: Color, val sheet: Color, val text: Color,
    val arabic: Color, val wave: Color, val waveDone: Color, val soft: Color, val link: Color
)

private val LightPlayer = PlayerColors(
    top = Color(0xFFFBFAF3), bottom = Color(0xFFE3F0E8), sheet = Color.White, text = Color(0xFF063B2D),
    arabic = PlayerGreen, wave = PlayerGreen.copy(alpha = 0.18f), waveDone = Color(0xFFE5A900),
    soft = PlayerGreen.copy(alpha = 0.09f), link = PlayerGreen
)

private val DarkPlayer = PlayerColors(
    top = Color(0xFF05241B), bottom = Color(0xFF020F0B), sheet = Color(0xFF0D2A20), text = Color(0xFFEAF4EF),
    arabic = PlayerGold, wave = Color.White.copy(alpha = 0.21f), waveDone = PlayerGold,
    soft = Color.White.copy(alpha = 0.06f), link = PlayerGold
)

/** Leitor em ecrã inteiro: nome da surah em cima, painel de controlos em baixo. */
@Composable
internal fun FullPlayer(
    surah: SurahMeta,
    reciter: String,
    reciterInitial: String,
    download: QuranDownload?,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDownload: () -> Unit,
    onReciter: () -> Unit
) {
    val colors = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) DarkPlayer else LightPlayer
    Immersive.Apply(colors.top, colors.sheet, darkIcons = colors === LightPlayer)

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.top, colors.bottom)))
            .testTag("mp3_full_player")
    ) {
        val short = maxHeight < 460.dp // telefone deitado ou muito pequeno
        Column(if (short) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier.fillMaxSize()) {
            BackCircle(colors.text, onClose, Modifier.padding(start = 14.dp, top = 6.dp))
            val hero = if (short) Modifier.fillMaxWidth().height(170.dp) else Modifier.fillMaxWidth().weight(1f)
            BoxWithConstraints(hero) {
                Hero(surah, colors, maxHeight)
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(colors.sheet, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 8.dp)
            ) {
                ReciterRow(reciter, reciterInitial, colors, onReciter)
                SeekBar(colors)
                Controls(colors, onToggle, onPrevious, onNext)
                Options(colors, download, onDownload)
            }
        }
    }
}

@Composable
private fun Hero(surah: SurahMeta, colors: PlayerColors, height: Dp) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(surah.name_arabic, color = colors.arabic, fontSize = if (height >= 230.dp) 56.sp else 36.sp, textAlign = TextAlign.Center)
        Text(surah.name_english, color = colors.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        val place = if (surah.revelation_place.lowercase() == "makkah") "Mequense" else "Medinense"
        Text("${surah.verses_count} versículos · $place", color = colors.text.copy(alpha = 0.7f), fontSize = 12.sp)
        if (height >= 260.dp) {
            // Ondas: acompanham o avanço do áudio.
            val done = if (Mp3Player.duration > 0) 36 * Mp3Player.position / Mp3Player.duration else 0
            Row(
                Modifier.padding(top = 16.dp).height(60.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(36) { k ->
                    Box(
                        Modifier
                            .width(4.dp)
                            .height((8 + (k * 37) % 46).dp)
                            .background(if (k < done) colors.waveDone else colors.wave, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReciterRow(reciter: String, initial: String, colors: PlayerColors, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.soft)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("mp3_change_reciter"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(36.dp).background(PlayerGreen, CircleShape), contentAlignment = Alignment.Center) {
            Text(initial, color = Color.White, fontSize = 18.sp)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(reciter, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
            Text("Recitador", color = colors.text.copy(alpha = 0.65f), fontSize = 11.sp)
        }
        Text("Mudar ›", color = colors.link, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeekBar(colors: PlayerColors) {
    val total = Mp3Player.duration.coerceAtLeast(1)
    Slider(
        value = Mp3Player.position.toFloat(),
        onValueChange = { Mp3Player.seek(it.toInt()) },
        valueRange = 0f..total.toFloat(),
        thumb = { Box(Modifier.size(15.dp).background(PlayerGold, CircleShape)) },
        track = {
            Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(colors.text.copy(alpha = 0.18f))) {
                Box(
                    Modifier
                        .fillMaxWidth((Mp3Player.position.toFloat() / total).coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(PlayerGold)
                )
            }
        }
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(clock(Mp3Player.position), color = colors.text.copy(alpha = 0.75f), fontSize = 11.sp)
        Text(clock(Mp3Player.duration), color = colors.text.copy(alpha = 0.75f), fontSize = 11.sp)
    }
}

@Composable
private fun Controls(colors: PlayerColors, onToggle: () -> Unit, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevious) { Icon(Icons.Default.SkipPrevious, "Surah anterior", tint = colors.text) }
        IconButton(onClick = { Mp3Player.seek(Mp3Player.position - 10_000) }) {
            Icon(Icons.Default.Replay10, "Recuar 10 segundos", tint = colors.text, modifier = Modifier.size(34.dp))
        }
        Box(
            Modifier.size(72.dp).clip(CircleShape).background(PlayerGold).clickable { onToggle() },
            contentAlignment = Alignment.Center
        ) {
            if (Mp3Player.loading) {
                CircularProgressIndicator(color = Color(0xFF053B2E))
            } else {
                Icon(
                    if (Mp3Player.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                    "Tocar ou pausar", tint = Color(0xFF053B2E), modifier = Modifier.size(40.dp)
                )
            }
        }
        IconButton(onClick = { Mp3Player.seek(Mp3Player.position + 10_000) }) {
            Icon(Icons.Default.Forward10, "Adiantar 10 segundos", tint = colors.text, modifier = Modifier.size(34.dp))
        }
        IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, "Surah seguinte", tint = colors.text) }
    }
}

@Composable
private fun Options(colors: PlayerColors, download: QuranDownload?, onDownload: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Option(colors, null, "${Mp3Player.speed}x", "Velocidade", false) { Mp3Player.nextSpeed() }
        Option(colors, Icons.Default.Repeat, null, "Repetir", Mp3Player.repeat) { Mp3Player.repeat = !Mp3Player.repeat }
        val sleep = Mp3Player.sleepMinutes
        Option(colors, Icons.Default.Bedtime, null, if (sleep == 0) "Dormir" else "$sleep min", sleep > 0) {
            Mp3Player.nextSleep()
        }
        val label = when {
            download == null -> "Baixar"
            download.ready -> "Baixado"
            else -> "${download.percent}%"
        }
        Option(
            colors, if (download?.ready == true) Icons.Default.Check else Icons.Default.Download, null,
            label, false, onDownload
        )
    }
}

@Composable
private fun RowScope.Option(
    colors: PlayerColors,
    icon: ImageVector?,
    value: String?,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val tint = if (active) colors.waveDone else colors.text
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.soft)
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.height(24.dp), contentAlignment = Alignment.Center) {
            if (icon != null) Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            else Text(value.orEmpty(), color = tint, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Text(label, color = tint, fontSize = 10.sp, maxLines = 1)
    }
}
