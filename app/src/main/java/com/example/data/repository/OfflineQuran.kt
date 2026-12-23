package com.example.data.repository

import android.content.Context
import com.example.data.model.AyahAudioInfo
import com.example.data.model.AyahItem
import com.example.data.model.SurahMeta
import org.json.JSONArray

/** Alcorão completo incluído em assets/quran_pt.json (ver assets/quran_fontes.txt). */
class OfflineQuran(private val context: Context) {

    private val data: JSONArray by lazy {
        JSONArray(context.assets.open("quran_pt.json").bufferedReader().use { it.readText() })
    }

    private val meta: List<SurahMeta> by lazy {
        val known = QuranDataStore.surahsList.associateBy { it.number }
        (1..114).map { number ->
            val surah = data.getJSONObject(number - 1)
            known[number] ?: SurahMeta(
                number = number,
                name_arabic = surah.getString("ar"),
                name_english = surah.getString("name"),
                revelation_place = if (surah.getBoolean("meccan")) "makkah" else "madinah",
                verses_count = surah.getJSONArray("verses").length()
            )
        }
    }

    fun surahs(): List<SurahMeta> = meta

    fun surahVerses(surah: Int): List<AyahItem> =
        (1..data.getJSONObject(surah - 1).getJSONArray("verses").length()).map { verse(surah, it) }

    fun juzVerses(juz: Int): List<AyahItem> {
        val (firstSurah, firstAyah) = JUZ_STARTS[juz - 1]
        val end = JUZ_STARTS.getOrNull(juz) ?: (115 to 1)
        val result = mutableListOf<AyahItem>()
        for (surah in firstSurah..minOf(end.first, 114)) {
            val count = data.getJSONObject(surah - 1).getJSONArray("verses").length()
            val from = if (surah == firstSurah) firstAyah else 1
            val to = if (surah == end.first) end.second - 1 else count
            for (ayah in from..to) result.add(verse(surah, ayah))
        }
        return result
    }

    /** Acrescenta a tradução portuguesa a um versículo recebido da API. */
    fun withPortuguese(surah: Int, item: AyahItem): AyahItem {
        val verses = data.getJSONObject(surah - 1).getJSONArray("verses")
        if (item.ayah !in 1..verses.length()) return item
        val portuguese = verses.getJSONArray(item.ayah - 1).getString(2)
        return item.copy(translations = item.translations.orEmpty() + ("portuguese" to portuguese))
    }

    private fun verse(surah: Int, ayah: Int): AyahItem {
        val json = data.getJSONObject(surah - 1).getJSONArray("verses").getJSONArray(ayah - 1)
        val file = "%03d%03d".format(java.util.Locale.US, surah, ayah)
        return AyahItem(
            verse_key = "$surah:$ayah",
            surah_name = data.getJSONObject(surah - 1).getString("name"),
            ayah = ayah,
            arabic = json.getString(0),
            transliteration = json.getString(1),
            translations = mapOf("portuguese" to json.getString(2)),
            audio = AyahAudioInfo("https://everyayah.com/data/Alafasy_128kbps/$file.mp3")
        )
    }

    private companion object {
        /** Primeiro versículo (surata a ayah) de cada um dos 30 juz. */
        val JUZ_STARTS = listOf(
            1 to 1, 2 to 142, 2 to 253, 3 to 93, 4 to 24, 4 to 148, 5 to 82, 6 to 111, 7 to 88, 8 to 41,
            9 to 93, 11 to 6, 12 to 53, 15 to 1, 17 to 1, 18 to 75, 21 to 1, 23 to 1, 25 to 21, 27 to 56,
            29 to 46, 33 to 31, 36 to 28, 39 to 32, 41 to 47, 46 to 1, 51 to 31, 58 to 1, 67 to 1, 78 to 1
        )
    }
}
