package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.DhikrLog
import com.example.util.DhikrSession
import com.example.util.SalahLog
import com.example.util.SalahMark
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val StatsGold = Color(0xFFF2C14E)
private val StatsRed = Color(0xFFD9604C)
private val Periods = listOf("Hoje", "Semana", "Mês", "Ano", "Mês hijri", "Ramadan", "Datas")

private fun noon(): Calendar = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 12)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}

private fun Calendar.shift(days: Int) = (clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, days) }

private fun days(from: Calendar, to: Calendar): List<Calendar> =
    generateSequence(from) { it.shift(1) }
        .takeWhile { SalahLog.dayKey(it) <= SalahLog.dayKey(to) }
        .take(3660)
        .toList()

private fun show(millis: Long, pattern: String) = SimpleDateFormat(pattern, Locale("pt", "PT")).format(Date(millis))

/** O DateRangePicker devolve a data em UTC. */
private fun fromPicker(millis: Long): Calendar {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
    return noon().apply { set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH)) }
}

private fun range(period: Int, today: Calendar, start: Calendar?, end: Calendar?): Pair<Calendar, Calendar> = when (period) {
    0 -> today to today
    1 -> today.shift(-6) to today
    2 -> today.shift(1 - today.get(Calendar.DAY_OF_MONTH)) to today
    3 -> today.shift(1 - today.get(Calendar.DAY_OF_YEAR)) to today
    4 -> today.shift(1 - hijriOf(today).day) to today
    5 -> {
        // O Ramadan mais recente (o actual, se estivermos nele)
        var last = today
        var guard = 0
        while (hijriOf(last).month != 9 && guard++ < 400) last = last.shift(-1)
        last.shift(1 - hijriOf(last).day) to last
    }
    else -> (start ?: today) to (end ?: start ?: today)
}

/** Configurações com a entrada "Controlo e Estatísticas" no topo. */
@Composable
fun SettingsWithStats(settings: @Composable () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    if (open) {
        BackHandler { open = false }
        StatsScreen { open = false }
    } else {
        Column(Modifier.fillMaxSize()) {
            Surface(
                onClick = { open = true },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 76.dp, top = 10.dp, bottom = 6.dp)
                    .testTag("settings_stats")
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.BarChart, null, tint = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(10.dp))
                    Text("Controlo e Estatísticas", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Box(Modifier.weight(1f)) { settings() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatsScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var dhikr by rememberSaveable { mutableStateOf(false) }
    var period by rememberSaveable { mutableIntStateOf(2) }
    var startMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var endMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var picking by remember { mutableStateOf(false) }
    val today = noon()
    val (from, to) = range(period, today, startMillis?.let(::fromPicker), endMillis?.let(::fromPicker))

    Column(Modifier.fillMaxSize().background(colors.background)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = colors.primary) }
            Text("Controlo e Estatísticas", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.onBackground)
        }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Salah" to false, "Dhikr" to true).forEach { (label, value) ->
                Button(
                    onClick = { dhikr = value },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (dhikr == value) colors.primary else colors.surface,
                        contentColor = if (dhikr == value) colors.onPrimary else colors.onSurface
                    ),
                    modifier = Modifier.weight(1f).testTag(if (value) "stats_dhikr" else "stats_salah")
                ) { Text(label) }
            }
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Periods.forEachIndexed { index, label ->
                FilterChip(
                    selected = period == index,
                    onClick = {
                        period = index
                        if (index == 6) picking = true
                    },
                    label = { Text(label) }
                )
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "${show(from.timeInMillis, "d MMM yyyy")} a ${show(to.timeInMillis, "d MMM yyyy")}",
                fontSize = 12.sp, color = colors.onSurfaceVariant
            )
            if (dhikr) DhikrStats(from, to) else SalahStats(from, to, today)
        }
    }

    if (picking) {
        val picker = rememberDateRangePickerState(startMillis, endMillis)
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    startMillis = picker.selectedStartDateMillis
                    endMillis = picker.selectedEndDateMillis
                    picking = false
                }) { Text("Aplicar") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Cancelar") } }
        ) {
            DateRangePicker(picker, Modifier.height(460.dp), title = { Text("Início e fim", Modifier.padding(16.dp)) })
        }
    }
}

@Composable
private fun StatsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun Line(label: String, value: String, fraction: Float? = null) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 14.sp)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
    fraction?.let { LinearProgressIndicator(progress = { it.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth()) }
}

@Composable
private fun SalahStats(from: Calendar, to: Calendar, today: Calendar) {
    val context = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Calendar?>(null) }
    val todayKey = SalahLog.dayKey(today)
    val first = remember(version) { SalahLog.firstDay(context) }

    fun marks(day: Calendar) = SalahLog.keys.map { it.first to SalahLog.read(context, day, it.first) }

    // Dias que contam: depois do primeiro registo e não no futuro. Hoje, o que falta marcar fica pendente.
    fun counted(list: List<Calendar>) = list
        .filter { first != null && SalahLog.dayKey(it) >= first && SalahLog.dayKey(it) <= todayKey }
        .flatMap { day ->
            marks(day).filterNot { SalahLog.dayKey(day) == todayKey && it.second == SalahMark.NONE }
        }

    fun percent(entries: List<Pair<String, SalahMark>>): Int? {
        val required = entries.filter { it.second != SalahMark.EXCUSED }
        if (required.isEmpty()) return null
        return required.count { it.second == SalahMark.ON_TIME || it.second == SalahMark.LATE } * 100 / required.size
    }

    val period = remember(from.timeInMillis, to.timeInMillis) { days(from, to) }
    val entries = remember(version, period) { counted(period) }
    val before = remember(version, period) { percent(counted(days(from.shift(-period.size), from.shift(-1)))) }
    val now = percent(entries)
    val streak = remember(version) {
        fun complete(day: Calendar) = marks(day).map { it.second }.let { list ->
            list.all { it == SalahMark.ON_TIME || it == SalahMark.LATE || it == SalahMark.EXCUSED } &&
                list.any { it != SalahMark.EXCUSED }
        }
        var day = if (complete(today)) today else today.shift(-1)
        var total = 0
        while (complete(day) && total < 3660) {
            total++
            day = day.shift(-1)
        }
        total
    }

    StatsCard("Cumprimento") {
        Text(now?.let { "$it%" } ?: "Sem registos", fontSize = 40.sp, fontWeight = FontWeight.Bold)
        if (now != null && before != null) {
            val difference = now - before
            Text("${if (difference >= 0) "+" else ""}$difference% em relação ao período anterior", fontSize = 12.sp)
        }
        SalahMark.entries.forEach { mark -> Line(mark.label, entries.count { it.second == mark }.toString()) }
        Line("Dias completos seguidos", streak.toString())
    }
    StatsCard("Por salah") {
        SalahLog.keys.forEach { (key, name) ->
            val value = percent(entries.filter { it.first == key })
            Line(name, value?.let { "$it%" } ?: "-", (value ?: 0) / 100f)
        }
        val worst = entries.filter { it.second == SalahMark.MISSED || it.second == SalahMark.NONE }
            .groupingBy { it.first }.eachCount().maxByOrNull { it.value }
        worst?.let { entry ->
            Line("A que mais falha", SalahLog.keys.first { it.first == entry.key }.second)
        }
    }
    StatsCard("Dias (toque para corrigir)") {
        period.filter { SalahLog.dayKey(it) <= todayKey }.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { day ->
                    val list = remember(version, SalahLog.dayKey(day)) { marks(day).map { it.second } }
                    val done = list.count { it == SalahMark.ON_TIME || it == SalahMark.LATE }
                    val color = when {
                        done == 5 -> MaterialTheme.colorScheme.primary
                        done > 0 -> StatsGold
                        SalahMark.MISSED in list -> StatsRed
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    Box(
                        Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(8.dp)).background(color)
                            .clickable { editing = day },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            day.get(Calendar.DAY_OF_MONTH).toString(), fontSize = 12.sp,
                            color = if (done == 5) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

    editing?.let { day ->
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(show(day.timeInMillis, "EEEE, d MMMM")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SalahLog.keys.forEach { (key, name) ->
                        val current = remember(version, key) { SalahLog.read(context, day, key) }
                        Text(name, fontWeight = FontWeight.Bold)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SalahMark.entries.forEach { mark ->
                                FilterChip(
                                    selected = current == mark,
                                    onClick = {
                                        SalahLog.write(context, day, key, mark)
                                        version++
                                    },
                                    label = { Text(mark.label) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { editing = null }) { Text("Fechar") } }
        )
    }
}

private fun duration(millis: Long): String {
    val seconds = millis / 1000
    return if (seconds >= 3600) "${seconds / 3600}h ${seconds % 3600 / 60}min" else "${seconds / 60}min ${seconds % 60}s"
}

@Composable
private fun DhikrStats(from: Calendar, to: Calendar) {
    val context = LocalContext.current
    val sessions: List<DhikrSession> = remember(from.timeInMillis, to.timeInMillis) {
        val halfDay = 12 * 3_600_000L
        DhikrLog.between(context, from.timeInMillis - halfDay, to.timeInMillis + halfDay)
    }
    if (sessions.isEmpty()) {
        StatsCard("Dhikr") { Text("Sem registos neste período. Cada toque no Tasbih passa a contar.") }
        return
    }
    StatsCard("Resumo") {
        Text("${sessions.sumOf { it.count }} repetições", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Line("Tempo", duration(sessions.sumOf { it.end - it.start }))
        Line("Sessões", sessions.size.toString())
        Line("Metas cumpridas", sessions.sumOf { if (it.target > 0) it.count / it.target else 0 }.toString())
        val hour = sessions.groupBy { show(it.start, "HH") }.maxByOrNull { group -> group.value.sumOf { it.count } }
        hour?.let { Line("Hora em que mais faz", "${it.key}:00") }
    }
    StatsCard("Por dhikr") {
        val total = sessions.sumOf { it.count }.coerceAtLeast(1)
        sessions.groupBy { it.title }.forEach { (title, list) ->
            val count = list.sumOf { it.count }
            Line(title, count.toString(), count.toFloat() / total)
        }
    }
    StatsCard("Por dia") {
        val byDay = sessions.groupBy { show(it.start, "d MMM yyyy") }.entries.take(31)
        val most = byDay.maxOf { day -> day.value.sumOf { it.count } }.coerceAtLeast(1)
        byDay.forEach { (day, list) ->
            val count = list.sumOf { it.count }
            Line(day, count.toString(), count.toFloat() / most)
        }
    }
    StatsCard("Sessões") {
        sessions.take(100).forEach {
            Line("${show(it.start, "d MMM, HH:mm")} a ${show(it.end, "HH:mm")}\n${it.title}", "${it.count}x")
        }
    }
}
