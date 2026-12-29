package com.example.util

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Bookmark(
    val file: Int,
    val name: String = "",
    val color: Int = 0,
    val created: Long = System.currentTimeMillis(),
    val uses: Int = 0
) {
    val title get() = name.ifBlank { "Página ${Mushaf.printedPage(file)}" }
}

/** Marcadores do Qur'an em PDF. Ficam nas preferências, por isso mantêm-se ao atualizar a app. */
object Bookmarks {
    /** Cores ARGB: verde, dourado, vermelho e azul. */
    val colors = listOf(0xFF0F6B50L, 0xFFF2C14EL, 0xFFC4483AL, 0xFF3565A8L)

    /** "Ver todos" no ecrã do Qur'an pede que o índice abra no separador Marcadores. */
    var openTab = false

    private const val KEY = "mushaf_bookmarks"

    private fun prefs(context: Context) = context.getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE)

    fun list(context: Context): List<Bookmark> = runCatching {
        val array = JSONArray(prefs(context).getString(KEY, "[]"))
        List(array.length()) {
            val item = array.getJSONObject(it)
            Bookmark(
                item.getInt("file"), item.optString("name"), item.optInt("color"),
                item.optLong("created"), item.optInt("uses")
            )
        }.sortedByDescending { it.created }
    }.getOrDefault(emptyList())

    private fun store(context: Context, items: List<Bookmark>) {
        val array = JSONArray()
        items.forEach {
            array.put(
                JSONObject().put("file", it.file).put("name", it.name).put("color", it.color)
                    .put("created", it.created).put("uses", it.uses)
            )
        }
        prefs(context).edit().putString(KEY, array.toString()).apply()
    }

    /** Guarda ou substitui o marcador da página. */
    fun save(context: Context, bookmark: Bookmark) =
        store(context, list(context).filterNot { it.file == bookmark.file } + bookmark)

    fun remove(context: Context, file: Int) = store(context, list(context).filterNot { it.file == file })

    fun used(context: Context, file: Int) =
        store(context, list(context).map { if (it.file == file) it.copy(uses = it.uses + 1) else it })

    fun mostUsed(context: Context, count: Int = 3) =
        list(context).sortedByDescending { it.uses }.take(count)

    fun juzOf(file: Int): Int = (1..30).lastOrNull { Mushaf.juzStartFile(it) <= file } ?: 1
}
