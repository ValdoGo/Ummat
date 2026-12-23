package com.example.util

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File

data class QuranDownload(
    val reciterId: Int,
    val surah: Int,
    val ready: Boolean,
    val percent: Int = 100,
    val sizeBytes: Long = 0
)

/**
 * Surahs guardadas na pasta privada da app para ouvir sem internet.
 * O DownloadManager do Android continua o download mesmo com a app fechada;
 * o ficheiro só passa a ".mp3" quando chega completo.
 */
object QuranDownloads {
    private const val TAG = "QuranDownloads"
    private const val PREFS = "quran_downloads"
    private const val FOLDER = "quran"
    private val FILE_NAME = Regex("""r(\d+)_s(\d+)\.mp3""")

    /** Pasta de cada recitador (pela ordem dos ids) em download.quranicaudio.com. */
    private val RECITERS = listOf(
        "mishaari_raashid_al_3afaasee", "abdurrahmaan_as-sudays", "abdul_basit_murattal",
        "abdulbaset_mujawwad", "maher_256", "sa3d_al-ghaamidi/complete", "rifai",
        "abu_bakr_ash-shaatree", "yasser_ad-dussary", "sa3ood_al-shuraym",
        "abdullaah_3awwaad_al-juhaynee"
    )

    fun audioUrl(reciterId: Int, surah: Int): String {
        val folder = RECITERS.getOrElse(reciterId - 1) { RECITERS.first() }
        return "https://download.quranicaudio.com/quran/$folder/${surah.toString().padStart(3, '0')}.mp3"
    }

    private fun dir(context: Context) =
        File(context.getExternalFilesDir(null) ?: context.filesDir, FOLDER).apply { mkdirs() }

    private fun key(reciterId: Int, surah: Int) = "r${reciterId}_s$surah"

    fun file(context: Context, reciterId: Int, surah: Int) = File(dir(context), "${key(reciterId, surah)}.mp3")

    private fun part(context: Context, key: String) = File(dir(context), "$key.part")

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun manager(context: Context) =
        context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

    fun localPath(context: Context, reciterId: Int, surah: Int): String? =
        file(context, reciterId, surah).takeIf { it.exists() }?.absolutePath

    /** Devolve false se o sistema não aceitar o download. */
    fun start(context: Context, url: String, reciterId: Int, surah: Int, title: String): Boolean {
        val key = key(reciterId, surah)
        if (file(context, reciterId, surah).exists() || prefs(context).contains(key)) return true
        return try {
            part(context, key).delete()
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(title)
                .setDescription("A baixar recitação para ouvir offline")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
                .setDestinationInExternalFilesDir(context, null, "$FOLDER/$key.part")
            prefs(context).edit().putLong(key, manager(context).enqueue(request)).apply()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Não foi possível iniciar o download", e)
            false
        }
    }

    /** Fecha os downloads terminados e devolve o que está guardado ou em curso. */
    fun list(context: Context): List<QuranDownload> {
        val pending = mutableListOf<QuranDownload>()
        for ((key, value) in prefs(context).all) {
            val id = value as? Long ?: continue
            val percent = finishOrProgress(context, key, id) ?: continue
            val match = FILE_NAME.matchEntire("$key.mp3") ?: continue
            pending.add(QuranDownload(match.groupValues[1].toInt(), match.groupValues[2].toInt(), false, percent))
        }
        val ready = dir(context).listFiles().orEmpty().mapNotNull { file ->
            val match = FILE_NAME.matchEntire(file.name) ?: return@mapNotNull null
            QuranDownload(match.groupValues[1].toInt(), match.groupValues[2].toInt(), true, 100, file.length())
        }
        return (ready + pending).sortedWith(compareBy({ it.surah }, { it.reciterId }))
    }

    /** Percentagem se ainda está a decorrer; null se terminou (bem ou mal). */
    private fun finishOrProgress(context: Context, key: String, id: Long): Int? {
        try {
            manager(context).query(DownloadManager.Query().setFilterById(id))?.use { cursor ->
                if (cursor.moveToFirst()) {
                    fun column(name: String) = cursor.getLong(cursor.getColumnIndexOrThrow(name))
                    when (column(DownloadManager.COLUMN_STATUS).toInt()) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            part(context, key).renameTo(File(dir(context), "$key.mp3"))
                            prefs(context).edit().remove(key).apply()
                            return null
                        }
                        DownloadManager.STATUS_FAILED -> Unit
                        else -> {
                            val total = column(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                            val done = column(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                            return if (total > 0) (done * 100 / total).toInt() else 0
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Não foi possível ler o estado do download", e)
            return 0
        }
        // Falhou ou foi cancelado
        prefs(context).edit().remove(key).apply()
        part(context, key).delete()
        return null
    }

    fun delete(context: Context, reciterId: Int, surah: Int) {
        val key = key(reciterId, surah)
        val id = prefs(context).getLong(key, -1L)
        if (id >= 0) runCatching { manager(context).remove(id) }
        prefs(context).edit().remove(key).apply()
        part(context, key).delete()
        file(context, reciterId, surah).delete()
    }
}
