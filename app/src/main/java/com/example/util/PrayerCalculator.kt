package com.example.util

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

/** Cálculo astronómico das horas de salah (algoritmo PrayTimes). Funciona sem internet. */
object PrayerCalculator {

    val KEYS = listOf("imsak", "fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")
    val SALAH = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")

    private data class Method(
        val fajr: Double,
        val isha: Double,
        val ishaMinutes: Int? = null,
        val maghrib: Double? = null
    )

    private fun method(name: String) = when (name) {
        "Egypt" -> Method(19.5, 17.5)
        "Makkah" -> Method(18.5, 0.0, ishaMinutes = 90)
        "ISNA" -> Method(15.0, 15.0)
        "Karachi" -> Method(18.0, 18.0)
        "Tehran" -> Method(17.7, 14.0, maghrib = 4.5)
        else -> Method(18.0, 17.0) // Muslim World League
    }

    /** Minutos desde a meia-noite local para cada salah. [month] começa em 1. */
    fun minutesFor(
        year: Int,
        month: Int,
        day: Int,
        lat: Double,
        lng: Double,
        tz: TimeZone,
        methodName: String = "MuslimWorldLeague",
        madhab: String = "Shafi"
    ): Map<String, Int> {
        val m = method(methodName)
        val noonUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day, 12, 0)
        }.timeInMillis
        val offsetHours = tz.getOffset(noonUtc) / 3_600_000.0
        val julian = noonUtc / 86_400_000.0 + 2440587.5 - 0.5 - lng / 360.0

        fun sun(t: Double): Pair<Double, Double> { // declinação, equação do tempo
            val d = julian + t - 2451545.0
            val g = fix(357.529 + 0.98560028 * d, 360.0)
            val q = fix(280.459 + 0.98564736 * d, 360.0)
            val l = fix(q + 1.915 * sinD(g) + 0.020 * sinD(2 * g), 360.0)
            val e = 23.439 - 0.00000036 * d
            val ra = Math.toDegrees(atan2(cosD(e) * sinD(l), cosD(l))) / 15.0
            return Math.toDegrees(asin(sinD(e) * sinD(l))) to (q / 15.0 - fix(ra, 24.0))
        }

        fun noon(t: Double) = fix(12.0 - sun(t).second, 24.0)

        // Hora em que o sol está [angle] graus abaixo do horizonte (negativo = acima)
        fun atAngle(angle: Double, t: Double, before: Boolean): Double? {
            val decl = sun(t).first
            val cos = (-sinD(angle) - sinD(decl) * sinD(lat)) / (cosD(decl) * cosD(lat))
            if (cos < -1.0 || cos > 1.0) return null
            val diff = Math.toDegrees(acos(cos)) / 15.0
            return noon(t) + if (before) -diff else diff
        }

        val factor = if (madhab.equals("Hanafi", ignoreCase = true)) 2.0 else 1.0
        val asrDecl = sun(13.0 / 24).first
        val asrAngle = -Math.toDegrees(atan(1.0 / (factor + tan(Math.toRadians(abs(lat - asrDecl))))))

        val sunrise = atAngle(0.833, 6.0 / 24, true) ?: 6.0
        val sunset = atAngle(0.833, 18.0 / 24, false) ?: 18.0
        val night = fix(sunrise - sunset, 24.0)

        // Em latitudes altas o ângulo pode não ocorrer: usa uma fração da noite
        val fajrLimit = night * m.fajr / 60.0
        var fajr = atAngle(m.fajr, 5.0 / 24, true) ?: (sunrise - fajrLimit)
        if (sunrise - fajr > fajrLimit) fajr = sunrise - fajrLimit

        val isha = if (m.ishaMinutes != null) {
            sunset + m.ishaMinutes / 60.0
        } else {
            val limit = night * m.isha / 60.0
            val value = atAngle(m.isha, 18.0 / 24, false) ?: (sunset + limit)
            if (value - sunset > limit) sunset + limit else value
        }
        val maghrib = m.maghrib?.let { atAngle(it, 18.0 / 24, false) } ?: sunset

        fun local(hours: Double) = fix((hours + offsetHours - lng / 15.0) * 60.0, 1440.0).roundToInt() % 1440

        return linkedMapOf(
            "imsak" to local(fajr - 10.0 / 60),
            "fajr" to local(fajr),
            "sunrise" to local(sunrise),
            "dhuhr" to local(noon(0.5)),
            "asr" to local(atAngle(asrAngle, 13.0 / 24, false) ?: 15.5),
            "maghrib" to local(maghrib),
            "isha" to local(isha)
        )
    }

    fun format(minutes: Int): String = "%02d:%02d".format(java.util.Locale.US, minutes / 60, minutes % 60)

    /** Aceita "HH:mm"; devolve null se o texto não for uma hora válida. */
    fun parse(text: String?): Int? {
        val match = Regex("""^\s*(\d{1,2}):(\d{2})\s*$""").find(text ?: return null) ?: return null
        val h = match.groupValues[1].toInt()
        val min = match.groupValues[2].toInt()
        return if (h in 0..23 && min in 0..59) h * 60 + min else null
    }

    /** Próximo instante (> [after]) em que [key] acontece, menos [advanceMinutes]. */
    fun nextOccurrence(
        key: String,
        after: Long,
        lat: Double,
        lng: Double,
        tz: TimeZone,
        methodName: String,
        madhab: String,
        overrides: Map<String, String> = emptyMap(),
        advanceMinutes: Int = 0
    ): Long? {
        for (offset in 0..2) {
            val day = Calendar.getInstance(tz).apply {
                timeInMillis = after
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val minutes = parse(overrides[key]) ?: minutesFor(
                day.get(Calendar.YEAR), day.get(Calendar.MONTH) + 1, day.get(Calendar.DAY_OF_MONTH),
                lat, lng, tz, methodName, madhab
            )[key] ?: return null
            day.set(Calendar.HOUR_OF_DAY, minutes / 60)
            day.set(Calendar.MINUTE, minutes % 60)
            day.set(Calendar.SECOND, 0)
            day.set(Calendar.MILLISECOND, 0)
            val trigger = day.timeInMillis - advanceMinutes * 60_000L
            if (trigger > after) return trigger
        }
        return null
    }

    private fun fix(value: Double, max: Double) = ((value % max) + max) % max
    private fun sinD(d: Double) = sin(Math.toRadians(d))
    private fun cosD(d: Double) = cos(Math.toRadians(d))
}
