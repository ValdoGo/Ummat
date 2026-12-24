package com.example.util

/**
 * Mushaf em imagens (16 linhas), guardado em assets/mushaf/.
 * O número do ficheiro é o número impresso na página + 1 (page03 = página 2).
 */
object Mushaf {
    const val FIRST_FILE = 3
    const val LAST_FILE = 550
    const val PAGE_COUNT = LAST_FILE - FIRST_FILE + 1

    /** Ficheiro onde começa cada surah (índice 0 = surah 1), conferido nos cabeçalhos das imagens. */
    private val STARTS = intArrayOf(
        3, 4, 47, 71, 98, 117, 138, 161, 170, 189, 201, 214, 226, 232, 237, 242, 256, 266, 277,
        283, 292, 301, 310, 317, 326, 332, 341, 349, 359, 366, 372, 375, 378, 387, 393, 398, 403,
        410, 414, 422, 431, 436, 442, 448, 450, 454, 458, 462, 465, 468, 470, 473, 475, 477, 480,
        483, 486, 490, 493, 497, 499, 501, 502, 504, 506, 508, 510, 512, 514, 516, 518, 520, 522,
        523, 525, 526, 528, 530, 531, 532, 534, 534, 535, 536, 537, 538, 539, 539, 540, 541, 542,
        542, 543, 543, 544, 544, 545, 545, 546, 546, 546, 547, 547, 547, 548, 548, 548, 548, 549,
        549, 549, 549, 550, 550
    )

    fun startFile(surah: Int): Int = STARTS[surah - 1]

    fun printedPage(file: Int): Int = file - 1

    fun fileForPrintedPage(page: Int): Int = (page + 1).coerceIn(FIRST_FILE, LAST_FILE)

    fun asset(file: Int): String = "mushaf/page%02d.webp".format(java.util.Locale.US, file)

    /** Surahs que começam na página; se nenhuma, a surah que continua nela. */
    fun surahsOn(file: Int): List<Int> {
        val starting = (1..114).filter { startFile(it) == file }
        return starting.ifEmpty { listOf((1..114).last { startFile(it) < file }) }
    }
}
