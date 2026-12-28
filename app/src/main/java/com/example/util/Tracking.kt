package com.example.util

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class SalahMark(val label: String) {
    ON_TIME("A horas"), LATE("Atrasada"), MISSED("Falhada"), EXCUSED("Dispensada"), NONE("Sem registo")
}

data class DhikrSession(val start: Long, val end: Long, val title: String, val count: Int, val target: Int)

/**
 * Registo das salahs. O "rezada" continua guardado onde o Início já o escreve (prayed_AAAAMMDD);
 * aqui só se acrescenta o estado (atrasada, falhada ou dispensada).
 */
object SalahLog {
    val keys = listOf("fajr" to "Fajr", "dhuhr" to "Dhuhr", "asr" to "Asr", "maghrib" to "Maghrib", "isha" to "Isha")

    private fun prefs(context: Context) = context.getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE)

    fun dayKey(day: Calendar): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(day.time)

    fun read(context: Context, day: Calendar, prayer: String): SalahMark {
        val key = dayKey(day)
        val done = prefs(context).getStringSet("prayed_$key", emptySet()).orEmpty()
        val status = prefs(context).getStringSet("salah_status_$key", emptySet()).orEmpty()
            .firstOrNull { it.startsWith("$prayer:") }?.substringAfter(':')
        return when {
            prayer in done -> if (status == SalahMark.LATE.name) SalahMark.LATE else SalahMark.ON_TIME
            status == SalahMark.MISSED.name -> SalahMark.MISSED
            status == SalahMark.EXCUSED.name -> SalahMark.EXCUSED
            else -> SalahMark.NONE
        }
    }

    fun write(context: Context, day: Calendar, prayer: String, mark: SalahMark) {
        val key = dayKey(day)
        val done = prefs(context).getStringSet("prayed_$key", emptySet()).orEmpty().toMutableSet()
        val status = prefs(context).getStringSet("salah_status_$key", emptySet()).orEmpty()
            .filterNot { it.startsWith("$prayer:") }.toMutableSet()
        if (mark == SalahMark.ON_TIME || mark == SalahMark.LATE) done += prayer else done -= prayer
        if (mark != SalahMark.NONE) status += "$prayer:${mark.name}"
        prefs(context).edit()
            .putStringSet("prayed_$key", done)
            .putStringSet("salah_status_$key", status)
            .apply()
    }

    /** Primeiro dia com algum registo (AAAAMMDD); antes disso nada conta como falhado. */
    fun firstDay(context: Context): String? = prefs(context).all
        .filter { (key, value) ->
            (key.startsWith("prayed_") || key.startsWith("salah_status_")) && (value as? Set<*>)?.isNotEmpty() == true
        }
        .keys.minOfOrNull { it.takeLast(8) }
}

/** Sessões de dhikr numa base de dados própria, sem mexer na dos favoritos. */
object DhikrLog {
    private const val SESSION_GAP = 5 * 60_000L
    private var lastTotal = 0
    private var helper: SQLiteOpenHelper? = null

    @Synchronized
    private fun database(context: Context): SQLiteDatabase {
        val current = helper ?: object : SQLiteOpenHelper(context.applicationContext, "ummah_tracking.db", null, 1) {
            override fun onCreate(db: SQLiteDatabase) = db.execSQL(
                "CREATE TABLE dhikr (id INTEGER PRIMARY KEY AUTOINCREMENT, start INTEGER, last INTEGER, " +
                    "title TEXT, count INTEGER, target INTEGER)"
            )

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }.also { helper = it }
        return current.writableDatabase
    }

    /** Recebe o total da sessão do Tasbih e guarda os toques novos. */
    @Synchronized
    fun onTotal(context: Context, total: Int, title: String, target: Int) {
        val added = total - lastTotal
        lastTotal = total
        if (added > 0) add(context, title, added, target, System.currentTimeMillis())
    }

    fun add(context: Context, title: String, count: Int, target: Int, now: Long) {
        val db = database(context)
        db.rawQuery("SELECT id, last, title, count FROM dhikr ORDER BY id DESC LIMIT 1", null).use {
            if (it.moveToFirst() && it.getString(2) == title && now - it.getLong(1) < SESSION_GAP) {
                val values = ContentValues().apply {
                    put("last", now)
                    put("count", it.getInt(3) + count)
                    put("target", target)
                }
                db.update("dhikr", values, "id = ?", arrayOf(it.getLong(0).toString()))
                return
            }
        }
        db.insert("dhikr", null, ContentValues().apply {
            put("start", now)
            put("last", now)
            put("title", title)
            put("count", count)
            put("target", target)
        })
    }

    fun between(context: Context, from: Long, until: Long): List<DhikrSession> =
        database(context).rawQuery(
            "SELECT start, last, title, count, target FROM dhikr WHERE start >= ? AND start < ? ORDER BY start DESC",
            arrayOf(from.toString(), until.toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(DhikrSession(cursor.getLong(0), cursor.getLong(1), cursor.getString(2), cursor.getInt(3), cursor.getInt(4)))
                }
            }
        }
}
