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

    /** Ficheiro onde começa cada juz, conferido nos cabeçalhos das imagens. */
    private val JUZ_STARTS = intArrayOf(
        3, 22, 40, 58, 76, 94, 112, 130, 148, 166, 184, 202, 220, 238, 256,
        274, 292, 310, 328, 346, 364, 382, 400, 418, 436, 454, 472, 490, 510, 530
    )

    /** Nome de cada juz (as primeiras palavras), em árabe e em letras latinas. */
    val JUZ_NAMES = listOf(
        "الم" to "Alif Lam Mim", "سيقول" to "Sayaqul", "تلك الرسل" to "Tilkar-Rusul",
        "لن تنالوا" to "Lan Tanalu", "والمحصنات" to "Wal-Muhsanat", "لا يحب الله" to "La Yuhibbullah",
        "وإذا سمعوا" to "Wa Idha Sami'u", "ولو أننا" to "Wa Law Annana", "قال الملأ" to "Qalal-Mala'",
        "واعلموا" to "Wa'lamu", "يعتذرون" to "Ya'tadhirun", "وما من دابة" to "Wa Ma Min Dabbah",
        "وما أبرئ" to "Wa Ma Ubarri'u", "ربما" to "Rubama", "سبحان الذي" to "Subhanalladhi",
        "قال ألم" to "Qala Alam", "اقترب للناس" to "Iqtaraba", "قد أفلح" to "Qad Aflaha",
        "وقال الذين" to "Wa Qalalladhina", "أمن خلق" to "Amman Khalaqa", "اتل ما أوحي" to "Utlu Ma Uhiya",
        "ومن يقنت" to "Wa Man Yaqnut", "وما لي" to "Wa Mali", "فمن أظلم" to "Faman Azlam",
        "إليه يرد" to "Ilayhi Yuraddu", "حم" to "Ha Mim", "قال فما خطبكم" to "Qala Fama Khatbukum",
        "قد سمع الله" to "Qad Sami'Allah", "تبارك الذي" to "Tabarakalladhi", "عم" to "'Amma"
    )

    fun juzStartFile(juz: Int): Int = JUZ_STARTS[juz - 1]

    fun printedPage(file: Int): Int = file - 1

    fun fileForPrintedPage(page: Int): Int = (page + 1).coerceIn(FIRST_FILE, LAST_FILE)

    fun asset(file: Int): String = "mushaf/page%02d.webp".format(java.util.Locale.US, file)

    /** Surahs que começam na página; se nenhuma, a surah que continua nela. */
    fun surahsOn(file: Int): List<Int> {
        val starting = (1..114).filter { startFile(it) == file }
        return starting.ifEmpty { listOf((1..114).last { startFile(it) < file }) }
    }
}
