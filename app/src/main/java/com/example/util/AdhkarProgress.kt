package com.example.util

import android.content.Context
import com.example.data.AdhkarPeriod
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Contagem dos Adhkar, separada da do Tasbih. Recomeça a cada dia. */
object AdhkarProgress {
    /** [index] = dhikr atual (igual ao tamanho da lista quando acabou); [count] = repetições feitas nele. */
    data class State(val index: Int = 0, val count: Int = 0)

    private fun prefs(context: Context) = context.getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE)

    // O dia muda às 4h, para os adhkar da noite não recomeçarem à meia-noite
    private fun day(now: Calendar) = SimpleDateFormat("yyyyMMdd", Locale.US)
        .format((now.clone() as Calendar).apply { add(Calendar.HOUR_OF_DAY, -4) }.time)

    fun load(context: Context, period: AdhkarPeriod, now: Calendar = Calendar.getInstance()): State {
        val parts = prefs(context).getString("adhkar_${period.id}", null)?.split("|")
        if (parts == null || parts.size != 3 || parts[0] != day(now)) return State()
        return State(parts[1].toInt().coerceIn(0, period.items.size), parts[2].toInt())
    }

    fun save(context: Context, period: AdhkarPeriod, state: State, now: Calendar = Calendar.getInstance()) {
        prefs(context).edit().putString("adhkar_${period.id}", "${day(now)}|${state.index}|${state.count}").apply()
    }

    /** Conta uma repetição; ao completar, passa ao dhikr seguinte. */
    fun count(period: AdhkarPeriod, state: State): State {
        if (state.index >= period.items.size) return state
        val next = state.count + 1
        return if (next >= period.items[state.index].repeat) State(state.index + 1, 0) else state.copy(count = next)
    }

    /** Período certo para a hora: manhã do Fajr ao Asr, tarde até à Isha, noite depois. Horas em "HH:mm". */
    fun suggested(fajr: String?, asr: String?, isha: String?, now: Calendar = Calendar.getInstance()): AdhkarPeriod {
        fun minutes(time: String?, fallback: Int) = time?.split(":")?.takeIf { it.size >= 2 }?.let {
            val h = it[0].toIntOrNull()
            val m = it[1].take(2).toIntOrNull()
            if (h != null && m != null) h * 60 + m else null
        } ?: fallback
        val current = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        return when {
            current >= minutes(isha, 20 * 60) || current < minutes(fajr, 4 * 60) -> AdhkarPeriod.NIGHT
            current >= minutes(asr, 15 * 60) -> AdhkarPeriod.EVENING
            else -> AdhkarPeriod.MORNING
        }
    }
}
