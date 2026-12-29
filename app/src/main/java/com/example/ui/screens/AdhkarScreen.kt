package com.example.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdhkarPeriod
import com.example.util.AdhkarProgress

private val icons = mapOf(AdhkarPeriod.MORNING to "🌅", AdhkarPeriod.EVENING to "🌇", AdhkarPeriod.NIGHT to "🌙")

private fun vibrate(context: Context, long: Boolean) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
    val millis = if (long) 450L else 30L
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(millis)
    }
}

/** Adhkar da manhã, da tarde e da noite: ecrã próprio, sem ligação ao contador do Tasbih. */
@Composable
fun AdhkarScreen(suggested: AdhkarPeriod, onBack: () -> Unit) {
    var openId by rememberSaveable { mutableStateOf("") }
    val open = AdhkarPeriod.entries.firstOrNull { it.id == openId }
    BackHandler { if (open != null) openId = "" else onBack() }

    if (open == null) {
        PeriodList(suggested, onOpen = { openId = it.id }, onBack = onBack)
    } else {
        Recitation(open) { openId = "" }
    }
}

@Composable
private fun TopBar(title: String, onBack: () -> Unit, end: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("adhkar_back")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = MaterialTheme.colorScheme.primary)
        }
        Text(title, Modifier.weight(1f), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        end()
    }
}

@Composable
private fun PeriodList(suggested: AdhkarPeriod, onOpen: (AdhkarPeriod) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().background(colors.background).verticalScroll(rememberScrollState()).testTag("adhkar_screen")) {
        TopBar("Adhkar", onBack)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Escolha o período. O indicado para esta hora está realçado.", fontSize = 12.sp, color = colors.onSurfaceVariant)
            AdhkarPeriod.entries.forEach { period ->
                val done = AdhkarProgress.load(context, period).index
                Surface(
                    onClick = { onOpen(period) },
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surface,
                    border = if (period == suggested) BorderStroke(2.dp, colors.primary) else null,
                    modifier = Modifier.fillMaxWidth().testTag("adhkar_${period.id}")
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(icons.getValue(period), fontSize = 32.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Adhkar da ${period.label.lowercase()}", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                            Text("${period.time} · ${period.items.size} adhkar", fontSize = 12.sp, color = colors.onSurfaceVariant)
                        }
                        Text(
                            when {
                                done >= period.items.size -> "✓"
                                done > 0 -> "$done/${period.items.size}"
                                else -> "›"
                            },
                            fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Recitation(period: AdhkarPeriod, onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val prefs = remember { context.getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE) }
    var state by remember(period) { mutableStateOf(AdhkarProgress.load(context, period)) }
    var size by remember { mutableIntStateOf(prefs.getInt("adhkar_font", 24)) }
    val total = period.items.size

    fun set(new: AdhkarProgress.State) {
        state = new
        AdhkarProgress.save(context, period, new)
    }
    fun resize(step: Int) {
        size = (size + step).coerceIn(18, 40)
        prefs.edit().putInt("adhkar_font", size).apply()
    }

    Column(Modifier.fillMaxSize().background(colors.background).testTag("adhkar_recitation")) {
        TopBar(period.label, onBack) {
            TextButton(onClick = { resize(-2) }) { Text("A−") }
            TextButton(onClick = { resize(2) }) { Text("A+", fontSize = 17.sp) }
            Text("${minOf(state.index + 1, total)} de $total", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.primary)
            Spacer(Modifier.width(10.dp))
        }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(total) {
                Box(
                    Modifier.weight(1f).height(5.dp).clip(CircleShape)
                        .background(if (it < state.index) colors.primary else colors.outlineVariant)
                )
            }
        }

        if (state.index >= total) {
            Finished(period, onBack) { set(AdhkarProgress.State()) }
            return@Column
        }
        val dhikr = period.items[state.index]
        val scroll = remember(period, state.index) { androidx.compose.foundation.ScrollState(0) }
        Surface(
            shape = RoundedCornerShape(22.dp), color = colors.surface,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp)
        ) {
            Column(
                Modifier.verticalScroll(scroll).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "${dhikr.title} · ${if (dhikr.repeat == 1) "1 vez" else "${dhikr.repeat} vezes"}",
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.primary, textAlign = TextAlign.Center
                )
                Text(
                    dhikr.arabic, fontSize = size.sp, lineHeight = (size * 1.8f).sp,
                    color = colors.onSurface, textAlign = TextAlign.Center,
                    style = TextStyle(textDirection = TextDirection.Rtl),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(dhikr.transliteration, fontSize = 13.sp, fontStyle = FontStyle.Italic, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                Text(dhikr.translation, fontSize = 14.sp, color = colors.onSurface, textAlign = TextAlign.Center)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.primaryContainer).padding(12.dp)) {
                    Text("Benefício", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer)
                    Text(dhikr.benefit, fontSize = 13.sp, color = colors.onPrimaryContainer)
                    Text(dhikr.reference, fontSize = 11.sp, color = colors.onPrimaryContainer.copy(alpha = 0.75f))
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = { set(AdhkarProgress.State(state.index - 1)) },
                enabled = state.index > 0, modifier = Modifier.weight(1f)
            ) { Text("‹ Anterior") }
            Box(
                Modifier.size(124.dp).clip(CircleShape).background(colors.surface)
                    .clickable {
                        val next = AdhkarProgress.count(period, state)
                        vibrate(context, long = next.index != state.index)
                        set(next)
                    }
                    .testTag("adhkar_count"),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = { state.count / dhikr.repeat.toFloat() },
                    modifier = Modifier.fillMaxSize(), strokeWidth = 9.dp,
                    color = colors.primary, trackColor = colors.primaryContainer, gapSize = 0.dp
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${state.count}", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                    Text("de ${dhikr.repeat}", fontSize = 12.sp, color = colors.onSurfaceVariant)
                }
            }
            TextButton(
                onClick = { set(AdhkarProgress.State(state.index + 1)) },
                modifier = Modifier.weight(1f)
            ) { Text("Saltar ›") }
        }
        Text(
            "Toque no círculo para contar", fontSize = 11.sp, color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        )
    }
}

@Composable
private fun Finished(period: AdhkarPeriod, onBack: () -> Unit, onRestart: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().padding(24.dp).testTag("adhkar_finished"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
    ) {
        Text("🤲", fontSize = 56.sp)
        Text("Adhkar da ${period.label.lowercase()} concluídos", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = colors.onBackground, textAlign = TextAlign.Center)
        Text("تَقَبَّلَ اللَّهُ مِنَّا وَمِنْكُمْ", fontSize = 26.sp, color = colors.primary)
        Text("Que Allah aceite de nós e de vós.", fontSize = 13.sp, color = colors.onSurfaceVariant)
        Button(onClick = onBack, Modifier.fillMaxWidth()) { Text("Voltar aos Adhkar") }
        OutlinedButton(onClick = onRestart, Modifier.fillMaxWidth()) { Text("Recomeçar") }
    }
}
