package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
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
import com.example.util.AppLanguage
import com.example.util.TranslationHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    val nextTime = when (nextPrayer) {
        "fajr" -> rawFajr; "dhuhr" -> rawDhuhr; "asr" -> rawAsr
        "maghrib" -> rawMaghrib; "isha" -> rawIsha; else -> rawDhuhr
    }
    val dateStr = SimpleDateFormat("d MMM", Locale("pt")).format(Date())
    val localizedNext = TranslationHelper.translatePrayerName(nextPrayer, lang).replaceFirstChar { it.uppercase() }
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
            Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(200.dp).clip(CircleShape).background(primary),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${city.name} · $dateStr", color = onPrimary.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            when (lang) {
                                AppLanguage.ENGLISH -> "Next prayer"
                                AppLanguage.FRENCH -> "Prochaine prière"
                                AppLanguage.SPANISH -> "Próxima oración"
                                AppLanguage.ARABIC -> "الصلاة القادمة"
                                else -> "Próxima oração"
                            },
                            color = onPrimary.copy(alpha = 0.9f), fontSize = 13.sp
                        )
                        Text(localizedNext, color = onPrimary, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                        Text(nextTime, color = onPrimary, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            when (lang) {
                                AppLanguage.ENGLISH -> "in $timeRemaining"
                                AppLanguage.FRENCH -> "dans $timeRemaining"
                                AppLanguage.SPANISH -> "en $timeRemaining"
                                AppLanguage.ARABIC -> "بعد $timeRemaining"
                                else -> "faltam $timeRemaining"
                            },
                            color = onPrimary.copy(alpha = 0.9f), fontSize = 13.sp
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
            Surface(
                modifier = Modifier.fillMaxWidth().clickable {
                    editingPrayer = item
                    editedTimeText = item.time
                },
                shape = RoundedCornerShape(16.dp),
                color = if (isNext) primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                border = if (isNext) BorderStroke(1.5.dp, primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                shadowElevation = if (isNext) 2.dp else 0.dp
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(item.icon, null, tint = if (isNext) primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(item.displayName, fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold, color = if (isNext) primary else MaterialTheme.colorScheme.onSurface)
                            if (item.isCustom) {
                                Text("Personalizado", fontSize = 11.sp, color = primary)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.time, fontWeight = FontWeight.Bold, color = if (isNext) primary else MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.Edit, "Editar", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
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
