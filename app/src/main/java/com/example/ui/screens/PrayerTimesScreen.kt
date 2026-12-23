package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PrayerTimesData
import com.example.data.repository.CityLocation
import com.example.ui.theme.IslamicEmeraldPrimary
import com.example.util.AdhanOfflineManager
import com.example.util.AppLanguage
import com.example.util.PrayerCalculator
import com.example.util.TranslationHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val HeroTop = Color(0xFF12906A)
private val HeroBottom = Color(0xFF053B2E)
private val HeroGold = Color(0xFFF2CC74)

data class PrayerRowItem(
    val id: String,
    val arabicName: String,
    val displayName: String,
    val englishName: String,
    val time: String,
    val isCustom: Boolean,
    val icon: ImageVector,
    val isPrimary: Boolean = true
)

/** Parte já passada do intervalo entre a salah anterior e a próxima (0 a 1). */
private fun elapsedFraction(previous: String, next: String, remaining: String): Float {
    val from = PrayerCalculator.parse(previous) ?: return 0f
    val to = PrayerCalculator.parse(next) ?: return 0f
    val match = Regex("""(\d+)h (\d+)min""").find(remaining) ?: return 0f
    val left = match.groupValues[1].toInt() * 60 + match.groupValues[2].toInt()
    val total = (to - from + 1440) % 1440
    if (total == 0) return 0f
    return (1f - left.toFloat() / total).coerceIn(0f, 1f)
}

@Composable
private fun NextPrayerHero(
    label: String,
    name: String,
    arabicName: String,
    time: String,
    countdown: String,
    place: String,
    icon: ImageVector,
    fraction: Float
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .shadow(14.dp, shape, spotColor = HeroTop)
            .clip(shape)
            .background(Brush.linearGradient(listOf(HeroTop, HeroBottom)))
            .testTag("next_prayer_hero")
    ) {
        // Círculos decorativos ao fundo
        Canvas(Modifier.matchParentSize()) {
            drawCircle(Color.White.copy(alpha = 0.06f), radius = size.width * 0.38f, center = Offset(size.width * 0.95f, 0f))
            drawCircle(Color.White.copy(alpha = 0.04f), radius = size.width * 0.30f, center = Offset(0f, size.height))
        }
        Column(
            Modifier.fillMaxWidth().padding(vertical = 20.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(place, color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(14.dp))
            Box(Modifier.size(216.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val width = 9.dp.toPx()
                    val arcSize = Size(size.width - width, size.height - width)
                    val topLeft = Offset(width / 2, width / 2)
                    drawArc(Color.White.copy(alpha = 0.15f), -90f, 360f, false, topLeft, arcSize, style = Stroke(width))
                    drawArc(HeroGold, -90f, 360f * fraction, false, topLeft, arcSize, style = Stroke(width, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(icon, null, tint = HeroGold, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                    Text(name, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text(arabicName, color = HeroGold, fontSize = 16.sp)
                    Text(time, color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(Modifier.height(14.dp))
            Surface(color = Color.White.copy(alpha = 0.14f), shape = CircleShape) {
                Text(
                    countdown, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }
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
    onTestAdhan: (String) -> Unit = {},
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    val times = prayerData?.prayer_times
    val nextPrayer = prayerData?.current_status?.next_prayer?.lowercase() ?: "fajr"
    val timeRemaining = prayerData?.current_status?.time_until_next ?: "..."
    val download by AdhanOfflineManager.progress.collectAsState()

    var editingPrayer by remember { mutableStateOf<PrayerRowItem?>(null) }
    var editedTimeText by remember { mutableStateOf("") }

    val rawImsak = customOverrides["imsak"] ?: times?.imsak ?: "04:20"
    val rawFajr = customOverrides["fajr"] ?: times?.fajr ?: "04:35"
    val rawSunrise = customOverrides["sunrise"] ?: times?.sunrise ?: "06:00"
    val rawDhuhr = customOverrides["dhuhr"] ?: times?.dhuhr ?: "12:15"
    val rawAsr = customOverrides["asr"] ?: times?.asr ?: "15:30"
    val rawMaghrib = customOverrides["maghrib"] ?: times?.maghrib ?: "18:25"
    val rawIsha = customOverrides["isha"] ?: times?.isha ?: "19:45"

    val prayerList = listOf(
        PrayerRowItem("imsak", "الإمساك", TranslationHelper.translatePrayerName("Imsak", lang), "Imsak", rawImsak, customOverrides.containsKey("imsak"), Icons.Default.Nightlight, false),
        PrayerRowItem("fajr", "الفجر", TranslationHelper.translatePrayerName("Fajr", lang), "Dawn Prayer", rawFajr, customOverrides.containsKey("fajr"), Icons.Default.Brightness2, true),
        PrayerRowItem("sunrise", "الشروق", TranslationHelper.translatePrayerName("Sunrise", lang), "Sunrise", rawSunrise, customOverrides.containsKey("sunrise"), Icons.Default.WbSunny, false),
        PrayerRowItem("dhuhr", "الظهر", TranslationHelper.translatePrayerName("Dhuhr", lang), "Noon Prayer", rawDhuhr, customOverrides.containsKey("dhuhr"), Icons.Default.Brightness5, true),
        PrayerRowItem("asr", "العصر", TranslationHelper.translatePrayerName("Asr", lang), "Afternoon Prayer", rawAsr, customOverrides.containsKey("asr"), Icons.Default.Brightness6, true),
        PrayerRowItem("maghrib", "المغرب", TranslationHelper.translatePrayerName("Maghrib", lang), "Sunset Prayer", rawMaghrib, customOverrides.containsKey("maghrib"), Icons.Default.Brightness2, true),
        PrayerRowItem("isha", "العشاء", TranslationHelper.translatePrayerName("Isha", lang), "Night Prayer", rawIsha, customOverrides.containsKey("isha"), Icons.Default.Nightlight, true)
    )

    val salah = prayerList.filter { it.isPrimary }
    val nextIndex = salah.indexOfFirst { it.id == nextPrayer }.coerceAtLeast(0)
    val next = salah[nextIndex]
    val previous = salah[(nextIndex + salah.size - 1) % salah.size]
    val dateStr = SimpleDateFormat("d MMM", Locale("pt")).format(Date())
    val localizedNext = next.displayName.replaceFirstChar { it.uppercase() }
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
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp).testTag("prayer_times_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.LocationOn, null, tint = primary, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(city.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                Surface(color = IslamicEmeraldPrimary.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        if (lang == AppLanguage.PORTUGUESE) "Automático" else "Auto",
                                        fontSize = 10.sp, fontWeight = FontWeight.Bold, color = IslamicEmeraldPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text("${city.country} • Muslim World League", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("refresh_prayer_times_btn")) {
                        Icon(Icons.Default.Refresh, "Atualizar", tint = primary)
                    }
                }
            }
        }

        item {
            NextPrayerHero(
                label = nextLabel,
                name = localizedNext,
                arabicName = next.arabicName,
                time = next.time,
                countdown = countdown,
                place = "${city.name} · $dateStr",
                icon = next.icon,
                fraction = elapsedFraction(previous.time, next.time, timeRemaining)
            )
        }

        if (download.done < download.total) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { AdhanOfflineManager.downloadAll(context) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            if (download.running) "A descarregar adhans: ${download.done}/${download.total}"
                            else "Adhans offline: ${download.done}/${download.total}. Toque para tentar de novo",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { download.done.toFloat() / download.total },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                border = BorderStroke(1.dp, primary.copy(alpha = 0.3f))
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(primary.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.NotificationsActive, null, tint = primary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            when (lang) {
                                AppLanguage.PORTUGUESE -> "Testar Horário do Adhan"
                                AppLanguage.ENGLISH -> "Test Adhan Alert & Sound"
                                else -> "Testar Adhan"
                            },
                            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold
                        )
                        Text(
                            when (lang) {
                                AppLanguage.PORTUGUESE -> "Toca o áudio e envia notificação"
                                AppLanguage.ENGLISH -> "Plays sound and sends notification"
                                else -> "Áudio + notificação"
                            },
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            onTestAdhan(nextPrayer)
                            Toast.makeText(context, "🔔 Teste de Adhan acionado!", Toast.LENGTH_LONG).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = primary),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("test_adhan_button")
                    ) {
                        Icon(Icons.Default.VolumeUp, null, tint = onPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (lang == AppLanguage.ENGLISH) "Test" else "Testar", color = onPrimary)
                    }
                }
            }
        }

        items(prayerList, key = { it.id }) { item ->
            val isNext = item.id == nextPrayer
            val shape = RoundedCornerShape(if (isNext) 20.dp else 16.dp)
            val content = if (isNext) Color.White else MaterialTheme.colorScheme.onSurface
            val background = if (isNext) {
                Brush.horizontalGradient(listOf(HeroTop, HeroBottom))
            } else {
                Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surface))
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .shadow(if (isNext) 10.dp else 0.dp, shape, spotColor = HeroTop)
                    .clip(shape)
                    .background(background)
                    .clickable {
                        editingPrayer = item
                        editedTimeText = item.time
                    }
                    .padding(horizontal = 16.dp, vertical = if (isNext) 18.dp else 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isNext) HeroGold else primary.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(item.icon, null, tint = if (isNext) HeroBottom else primary, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(item.displayName, fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold, color = content, fontSize = if (isNext) 18.sp else 16.sp)
                        if (isNext) {
                            Text(countdown, fontSize = 12.sp, color = HeroGold, fontWeight = FontWeight.SemiBold)
                        } else if (item.isCustom) {
                            Text("Personalizado", fontSize = 11.sp, color = primary)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.time, fontWeight = FontWeight.Bold, color = content, fontSize = if (isNext) 22.sp else 16.sp)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Default.Edit, "Editar", tint = content.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                }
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
