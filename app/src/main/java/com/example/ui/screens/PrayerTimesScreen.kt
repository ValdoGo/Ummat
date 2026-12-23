package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness2
import androidx.compose.material.icons.filled.Brightness5
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PrayerTimesData
import com.example.data.repository.CityLocation
import com.example.util.AppLanguage
import com.example.util.TranslationHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PrayerRowItem(
    val id: String,
    val displayName: String,
    val time: String,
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
    val times = prayerData?.prayer_times
    val nextPrayerKey = prayerData?.current_status?.next_prayer?.lowercase() ?: "dhuhr"
    val timeRemaining = prayerData?.current_status?.time_until_next ?: "..."

    val rawFajr = customOverrides["fajr"] ?: times?.fajr ?: "03:25"
    val rawDhuhr = customOverrides["dhuhr"] ?: times?.dhuhr ?: "11:49"
    val rawAsr = customOverrides["asr"] ?: times?.asr ?: "15:13"
    val rawMaghrib = customOverrides["maghrib"] ?: times?.maghrib ?: "18:42"
    val rawIsha = customOverrides["isha"] ?: times?.isha ?: "20:07"

    val nextTime = when (nextPrayerKey) {
        "fajr" -> rawFajr
        "dhuhr" -> rawDhuhr
        "asr" -> rawAsr
        "maghrib" -> rawMaghrib
        "isha" -> rawIsha
        else -> rawDhuhr
    }

    val prayerList = listOf(
        PrayerRowItem("fajr", TranslationHelper.translatePrayerName("Fajr", lang), rawFajr, Icons.Default.Brightness2),
        PrayerRowItem("dhuhr", TranslationHelper.translatePrayerName("Dhuhr", lang), rawDhuhr, Icons.Default.Brightness5),
        PrayerRowItem("asr", TranslationHelper.translatePrayerName("Asr", lang), rawAsr, Icons.Default.Brightness6),
        PrayerRowItem("maghrib", TranslationHelper.translatePrayerName("Maghrib", lang), rawMaghrib, Icons.Default.Brightness2),
        PrayerRowItem("isha", TranslationHelper.translatePrayerName("Isha", lang), rawIsha, Icons.Default.Nightlight)
    )

    val dateStr = SimpleDateFormat("d MMM", Locale("pt")).format(Date())
    val localizedNext = TranslationHelper.translatePrayerName(nextPrayerKey, lang)
        .replaceFirstChar { it.uppercase() }

    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .testTag("prayer_times_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clip(CircleShape)
                        .background(primary),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${city.name} · $dateStr",
                            color = onPrimary.copy(alpha = 0.85f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when (lang) {
                                AppLanguage.ENGLISH -> "Next prayer"
                                AppLanguage.FRENCH -> "Prochaine prière"
                                AppLanguage.SPANISH -> "Próxima oración"
                                AppLanguage.ARABIC -> "الصلاة القادمة"
                                else -> "Próxima oração"
                            },
                            color = onPrimary.copy(alpha = 0.9f),
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = localizedNext,
                            color = onPrimary,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = nextTime,
                            color = onPrimary,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when (lang) {
                                AppLanguage.ENGLISH -> "in $timeRemaining"
                                AppLanguage.FRENCH -> "dans $timeRemaining"
                                AppLanguage.SPANISH -> "en $timeRemaining"
                                AppLanguage.ARABIC -> "بعد $timeRemaining"
                                else -> "faltam $timeRemaining"
                            },
                            color = onPrimary.copy(alpha = 0.9f),
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        items(prayerList.size) { index ->
            val item = prayerList[index]
            val isNext = item.id == nextPrayerKey

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = if (isNext) primary.copy(alpha = 0.12f) else surface,
                border = if (isNext) BorderStroke(1.5.dp, primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                shadowElevation = if (isNext) 2.dp else 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isNext) primary else onSurface
                    )
                    Text(
                        text = item.time,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isNext) primary else onSurface
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
