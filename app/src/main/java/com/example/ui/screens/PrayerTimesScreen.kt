package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PrayerTimesData
import com.example.data.repository.CityLocation
import com.example.util.AdhanOfflineManager
import com.example.util.AppLanguage
import com.example.util.TranslationHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class PrayerRowItem(val id: String, val displayName: String, val time: String, val isCustom: Boolean)

/** Arco igual ao de um mihrab: topo arredondado e base com cantos suaves. */
private val ArchShape = GenericShape { size, _ ->
    val corner = size.width * 0.07f
    val rise = minOf(size.width / 2f, size.height - corner)
    moveTo(0f, rise)
    arcTo(Rect(0f, 0f, size.width, rise * 2f), 180f, 180f, false)
    lineTo(size.width, size.height - corner)
    quadraticTo(size.width, size.height, size.width - corner, size.height)
    lineTo(corner, size.height)
    quadraticTo(0f, size.height, 0f, size.height - corner)
    close()
}

@Composable
private fun ArchHeader(place: String, label: String, name: String, time: String, countdown: String, onPlaceClick: () -> Unit) {
    val content = MaterialTheme.colorScheme.onPrimary
    Column(
        Modifier
            .fillMaxWidth()
            .clip(ArchShape)
            .background(MaterialTheme.colorScheme.primary)
            .padding(top = 44.dp, bottom = 24.dp)
            .testTag("next_prayer_hero"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            place, fontSize = 13.sp, color = content.copy(alpha = 0.8f),
            modifier = Modifier.clickable(onClick = onPlaceClick).padding(horizontal = 12.dp, vertical = 4.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(label, fontSize = 13.sp, color = content)
        Text(name, fontSize = 56.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = content)
        Text(time, fontSize = 27.sp, fontWeight = FontWeight.Medium, color = content)
        Text(countdown, fontSize = 14.sp, color = content)
    }
}

@Composable
private fun PrayerRow(item: PrayerRowItem, isNext: Boolean, countdown: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val gold = if (dark) Color(0xFFD9B35B) else Color(0xFFB68A2E)
    val shape = RoundedCornerShape(16.dp)

    // Brilho suave que "respira" à volta da próxima salah
    val glow by rememberInfiniteTransition(label = "next").animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "glow"
    )

    val decoration = if (isNext) {
        Modifier
            .shadow(10.dp, shape, spotColor = gold, ambientColor = gold)
            .clip(shape)
            .background(colors.surface)
            .background(Brush.horizontalGradient(listOf(colors.primaryContainer, gold.copy(alpha = 0.20f))))
            .border(BorderStroke(2.dp, gold), shape)
    } else {
        Modifier.clip(shape).background(colors.surface).border(BorderStroke(1.dp, colors.outline), shape)
    }

    Row(
        Modifier
            .fillMaxWidth()
            .then(decoration)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = if (isNext) 16.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isNext) {
            Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(18.dp).clip(CircleShape).background(gold.copy(alpha = 0.35f * glow)))
                Box(Modifier.size(8.dp).clip(CircleShape).background(gold))
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                item.displayName, color = colors.onSurface, fontSize = if (isNext) 18.sp else 16.sp,
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal
            )
            if (isNext) Text(countdown, fontSize = 12.sp, color = colors.primary, fontWeight = FontWeight.SemiBold)
        }
        Text(
            item.time, color = if (isNext) colors.primary else colors.onSurface,
            fontSize = if (isNext) 22.sp else 16.sp, fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun PrayerTimesScreen(
    city: CityLocation,
    prayerData: PrayerTimesData?,
    isLoading: Boolean,
    customOverrides: Map<String, String> = emptyMap(),
    lang: AppLanguage = AppLanguage.PORTUGUESE,
    onUpdateCustomTime: (String, String) -> Unit = { _, _ -> },
    onPlaceClick: () -> Unit = {}
) {
    val times = prayerData?.prayer_times
    val nextPrayer = prayerData?.current_status?.next_prayer?.lowercase() ?: "fajr"
    val timeRemaining = prayerData?.current_status?.time_until_next ?: "..."
    val download by AdhanOfflineManager.progress.collectAsState()

    var editingPrayer by remember { mutableStateOf<PrayerRowItem?>(null) }
    var editedTimeText by remember { mutableStateOf("") }

    fun row(id: String, key: String, calculated: String?) = PrayerRowItem(
        id,
        TranslationHelper.translatePrayerName(key, lang).replaceFirstChar { it.uppercase() },
        customOverrides[id] ?: calculated ?: "--:--",
        customOverrides.containsKey(id)
    )

    val salah = listOf(
        row("fajr", "Fajr", times?.fajr),
        row("dhuhr", "Dhuhr", times?.dhuhr),
        row("asr", "Asr", times?.asr),
        row("maghrib", "Maghrib", times?.maghrib),
        row("isha", "Isha", times?.isha)
    )
    val extras = listOf(row("imsak", "Imsak", times?.imsak), row("sunrise", "Sunrise", times?.sunrise))
    val next = salah.firstOrNull { it.id == nextPrayer } ?: salah.first()
    val dateStr = SimpleDateFormat("d MMM", Locale("pt")).format(Date())
    val nextLabel = when (lang) {
        AppLanguage.ENGLISH -> "Next prayer"
        AppLanguage.FRENCH -> "Prochaine prière"
        AppLanguage.SPANISH -> "Próxima oración"
        AppLanguage.ARABIC -> "الصلاة القادمة"
        else -> "Próxima oração"
    }
    val countdown = when (lang) {
        AppLanguage.ENGLISH -> "in $timeRemaining"
        AppLanguage.FRENCH -> "dans $timeRemaining"
        AppLanguage.SPANISH -> "en $timeRemaining"
        AppLanguage.ARABIC -> "بعد $timeRemaining"
        else -> "faltam $timeRemaining"
    }
    fun edit(item: PrayerRowItem) {
        editingPrayer = item
        editedTimeText = item.time
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp).testTag("prayer_times_screen"),
        verticalArrangement = Arrangement.spacedBy(9.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp)
    ) {
        item {
            ArchHeader("${city.name} · $dateStr", nextLabel, next.displayName, next.time, countdown, onPlaceClick)
            Spacer(Modifier.height(5.dp))
        }
        items(salah, key = { it.id }) { item ->
            PrayerRow(item, item.id == next.id, countdown) { edit(item) }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                extras.forEach { item ->
                    Text(
                        "${item.displayName} ${item.time}", fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable { edit(item) }.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
        if (download.running) {
            item {
                Text(
                    "A descarregar adhans para uso offline: ${download.done}/${download.total}",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    editingPrayer?.let { prayer ->
        AlertDialog(
            onDismissRequest = { editingPrayer = null },
            title = { Text(prayer.displayName) },
            text = {
                Column {
                    Text(
                        when (lang) {
                            AppLanguage.ENGLISH -> "Edit time (HH:mm)"
                            else -> "Editar hora (HH:mm)"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editedTimeText,
                        onValueChange = { editedTimeText = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("edit_prayer_time_field")
                    )
                    TextButton(onClick = {
                        onUpdateCustomTime(prayer.id, "")
                        editingPrayer = null
                    }) {
                        Text(if (lang == AppLanguage.ENGLISH) "Reset to calculated" else "Repor hora calculada")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateCustomTime(prayer.id, editedTimeText)
                    editingPrayer = null
                }) { Text(if (lang == AppLanguage.ENGLISH) "Save" else "Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { editingPrayer = null }) {
                    Text(if (lang == AppLanguage.ENGLISH) "Cancel" else "Cancelar")
                }
            }
        )
    }
}
