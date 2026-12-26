package com.example.ui.screens

import android.icu.util.IslamicCalendar
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.IslamicViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Gold = Color(0xFFF2C14E)
private val Portuguese = Locale("pt", "PT")

private val HijriMonths = listOf(
    "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada I", "Jumada II",
    "Rajab", "Sha’ban", "Ramadan", "Shawwal", "Dhu al-Qi’dah", "Dhu al-Hijjah"
)

internal data class HijriDay(val day: Int, val month: Int, val year: Int) {
    val monthName get() = HijriMonths[month - 1]

    /** Dias 13 a 15 de cada mês lunar (sem o Ramadan nem o 13 de Dhu al-Hijjah). */
    val isWhiteDay get() = day in 13..15 && month != 9 && !(month == 12 && day == 13)
}

/** Data hijri (Umm al-Qura), calculada no telefone, sem internet. */
internal fun hijriOf(date: Calendar): HijriDay {
    val islamic = IslamicCalendar()
    islamic.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
    islamic.timeInMillis = date.timeInMillis
    return HijriDay(
        islamic.get(android.icu.util.Calendar.DAY_OF_MONTH),
        islamic.get(android.icu.util.Calendar.MONTH) + 1,
        islamic.get(android.icu.util.Calendar.YEAR)
    )
}

internal data class HolyDate(val month: Int, val day: Int, val name: String)

internal val HolyDates = listOf(
    HolyDate(1, 1, "Ano Novo Islâmico"),
    HolyDate(1, 10, "Dia de Ashura"),
    HolyDate(3, 12, "Mawlid an-Nabi"),
    HolyDate(7, 27, "Laylat al-Miraj"),
    HolyDate(8, 15, "Meio de Sha’ban"),
    HolyDate(9, 1, "Início do Ramadan"),
    HolyDate(9, 27, "Laylat al-Qadr"),
    HolyDate(10, 1, "Eid al-Fitr"),
    HolyDate(12, 9, "Dia de Arafah"),
    HolyDate(12, 10, "Eid al-Adha")
)

internal data class Upcoming(val holy: HolyDate, val date: Calendar, val daysLeft: Int)

internal fun Calendar.plusDays(days: Int) = (clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, days) }

internal fun Calendar.format(pattern: String) =
    SimpleDateFormat(pattern, Portuguese).format(Date(timeInMillis))
        .replaceFirstChar { it.uppercase() }

internal fun upcomingDates(today: Calendar): List<Upcoming> =
    (0..385).flatMap { offset ->
        val date = today.plusDays(offset)
        val hijri = hijriOf(date)
        HolyDates.filter { it.month == hijri.month && it.day == hijri.day }
            .map { Upcoming(it, date, offset) }
    }.distinctBy { it.holy }

private fun countdown(days: Int) = when (days) {
    0 -> "Hoje"
    1 -> "Amanhã"
    else -> "Em $days dias"
}

@Composable
fun EventsScreen(viewModel: IslamicViewModel) {
    val today = remember {
        Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 12) }
    }
    val upcoming = remember(today) { upcomingDates(today) }
    var monthTab by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val hijri = hijriOf(today)
    // Evento aberto ("" = nenhum); o conteúdo está em EventDetails.kt
    var opened by rememberSaveable { mutableStateOf("") }
    val info = EventInfos[opened]
    if (info != null) {
        BackHandler { opened = "" }
        EventDetailScreen(info, today, upcoming) { opened = "" }
        return
    }

    Column(Modifier.fillMaxSize().background(colors.background).testTag("events_screen")) {
        if (!monthTab) {
            Column(Modifier.padding(start = 20.dp, top = 10.dp)) {
                Text("${hijri.monthName} ${hijri.year}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = colors.onBackground)
                Text(today.format("MMMM yyyy"), fontSize = 13.sp, color = colors.onSurfaceVariant)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(CircleShape)
                .background(colors.surface)
                .padding(4.dp)
        ) {
            listOf("Eventos" to false, "Mês" to true).forEach { (label, value) ->
                val selected = monthTab == value
                Text(
                    label,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (selected) colors.primary else Color.Transparent)
                        .clickable { monthTab = value }
                        .padding(vertical = 9.dp)
                        .testTag(if (value) "calendar_tab_month" else "calendar_tab_events")
                )
            }
        }
        if (monthTab) MonthView(today, upcoming) { opened = it } else EventsView(today, upcoming) { opened = it }
    }
}

@Composable
private fun EventsView(today: Calendar, upcoming: List<Upcoming>, onOpen: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val hijri = hijriOf(today)
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                (-3..3).forEach { offset ->
                    val date = today.plusDays(offset)
                    val selected = offset == 0
                    val content = if (selected) colors.onPrimary else colors.onSurface
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) colors.primary else colors.surface)
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("DSTQQSS"[date.get(Calendar.DAY_OF_WEEK) - 1].toString(), fontSize = 10.sp, color = content)
                        Text(hijriOf(date).day.toString(), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = content)
                        Text(date.get(Calendar.DAY_OF_MONTH).toString(), fontSize = 10.sp, color = content)
                    }
                }
            }
        }
        item {
            val wait = (0..90).firstOrNull { hijriOf(today.plusDays(it)).isWhiteDay }
            if (wait != null) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Gold.copy(alpha = 0.18f))
                        .clickable { onOpen(WHITE_DAYS) }
                        .testTag("event_white_days")
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(Gold))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Dias Brancos (13–15)", fontWeight = FontWeight.Bold, color = colors.onBackground)
                        Text(
                            if (wait > 0) "Jejum recomendado · ${countdown(wait).lowercase()}"
                            else if (hijri.day == 15) "Jejum recomendado · termina hoje"
                            else "Jejum recomendado · hoje",
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item {
            Text("Próximos", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.onBackground)
        }
        items(upcoming, key = { it.holy.name }) { event ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (event == upcoming.first()) Gold else colors.primary)
                )
                Spacer(Modifier.width(12.dp))
                Surface(
                    onClick = { onOpen(event.holy.name) },
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    modifier = Modifier.weight(1f).testTag("event_${event.holy.month}_${event.holy.day}")
                ) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(countdown(event.daysLeft).uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                        Text(event.holy.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                        Text(
                            "${event.holy.day} ${HijriMonths[event.holy.month - 1]} · ${event.date.format("EEE, d MMM yyyy")}",
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthView(today: Calendar, upcoming: List<Upcoming>, onOpen: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    var selectedDay by rememberSaveable { mutableIntStateOf(today.get(Calendar.DAY_OF_MONTH)) }
    val first = (today.clone() as Calendar).apply {
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, monthOffset)
    }
    val length = first.getActualMaximum(Calendar.DAY_OF_MONTH)
    val blanks = first.get(Calendar.DAY_OF_WEEK) - 1
    val selected = first.plusDays(selectedDay.coerceAtMost(length) - 1)
    val start = hijriOf(first)
    val end = hijriOf(first.plusDays(length - 1))
    val range = if (start.month == end.month) "${end.monthName} ${end.year}"
    else "${start.monthName} – ${end.monthName} ${end.year}"

    fun move(step: Int) {
        monthOffset += step
        selectedDay = if (monthOffset == 0) today.get(Calendar.DAY_OF_MONTH) else 1
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = colors.surface) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(first.format("MMMM yyyy"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                            Text(range, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                        }
                        IconButton(onClick = { move(-1) }) { Icon(Icons.Default.ChevronLeft, "Mês anterior", tint = colors.primary) }
                        IconButton(onClick = { move(1) }) { Icon(Icons.Default.ChevronRight, "Mês seguinte", tint = colors.primary) }
                    }
                    Row(Modifier.padding(vertical = 8.dp)) {
                        "DSTQQSS".forEach {
                            Text(it.toString(), Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp, color = colors.onSurfaceVariant)
                        }
                    }
                    (0 until (blanks + length + 6) / 7).forEach { week ->
                        Row {
                            (0..6).forEach { column ->
                                val number = week * 7 + column - blanks + 1
                                Box(Modifier.weight(1f).height(50.dp), contentAlignment = Alignment.Center) {
                                    if (number in 1..length) {
                                        val date = first.plusDays(number - 1)
                                        val hijri = hijriOf(date)
                                        val chosen = number == selected.get(Calendar.DAY_OF_MONTH)
                                        val isToday = monthOffset == 0 && number == today.get(Calendar.DAY_OF_MONTH)
                                        val background = when {
                                            chosen -> colors.primary
                                            isToday -> Gold.copy(alpha = 0.4f)
                                            hijri.isWhiteDay -> colors.primaryContainer
                                            else -> Color.Transparent
                                        }
                                        val content = when {
                                            chosen -> colors.onPrimary
                                            hijri.isWhiteDay && !isToday -> colors.onPrimaryContainer
                                            else -> colors.onSurface
                                        }
                                        Column(
                                            Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(background)
                                                .clickable { selectedDay = number },
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(number.toString(), fontSize = 15.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = content)
                                            Text(hijri.day.toString(), fontSize = 10.sp, lineHeight = 11.sp, color = content)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            val hijri = hijriOf(selected)
            val holy = HolyDates.firstOrNull { it.month == hijri.month && it.day == hijri.day }
            val dark = colors.background.luminance() < 0.5f
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (dark) Color(0xFF02150F) else Color(0xFF053B2E))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "${selected.format("d MMMM")} · ${hijri.day} ${hijri.monthName}",
                    color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold
                )
                Text(selected.format("EEEE"), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                holy?.let {
                    Text(
                        "★ ${it.name} · ver detalhes ›", color = Gold, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onOpen(it.name) }.padding(vertical = 4.dp)
                    )
                }
                if (hijri.isWhiteDay) Text(
                    "☾ Dia Branco: jejum recomendado ›", color = Color.White, fontSize = 13.sp,
                    modifier = Modifier.clickable { onOpen(WHITE_DAYS) }.padding(vertical = 4.dp)
                )
                upcoming.firstOrNull { it.daysLeft > 0 }?.let {
                    Text(
                        "Faltam ${it.daysLeft} dias para ${it.holy.name}",
                        color = Color.White, fontSize = 13.sp
                    )
                }
            }
        }
    }
}
