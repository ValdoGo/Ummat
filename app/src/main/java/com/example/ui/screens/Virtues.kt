package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.BackCircle
import com.example.util.Mushaf

/** Um benefício e a sua fonte. */
internal data class Benefit(val text: String, val source: String)

/**
 * Uma surah ou um dhikr em destaque na home.
 * As surahs abrem no Mushaf ([mushafFile]); os dhikrs abrem no Tasbih ([dhikrIndex]).
 */
internal data class Virtue(
    val id: String,
    val title: String,
    val arabic: String,
    /** A frase curta que aparece no banner. */
    val highlight: String,
    val benefits: List<Benefit>,
    val mushafFile: Int = 0,
    val dhikrIndex: Int = -1,
    val note: String = ""
)

private const val KAHF = "kahf"

/** Guardado na app, para abrir sem internet. Os dhikrs seguem a ordem do Tasbih. */
internal val Virtues: List<Virtue> = listOf(
    Virtue(
        KAHF, "Surah Al-Kahf", "سُورَةُ الْكَهْف",
        "Quem a lê à sexta tem uma luz até à sexta seguinte.",
        listOf(
            Benefit("Uma luz entre as duas sextas para quem a lê à sexta-feira", "Al-Hakim · Al-Bayhaqi"),
            Benefit("Quem decora os primeiros dez versículos fica protegido do Dajjal", "Muslim 809")
        ),
        mushafFile = Mushaf.startFile(18)
    ),
    Virtue(
        "yasin", "Surah Yasin", "سُورَةُ يٰس",
        "Cada letra do Qur'an que se lê vale dez recompensas.",
        listOf(
            Benefit("Como em todo o Qur'an, cada letra lida vale uma boa ação, multiplicada por dez", "Tirmidhi 2910")
        ),
        mushafFile = Mushaf.startFile(36),
        note = "Os hadiths que atribuem benefícios especiais a Yasin (como ser o \"coração do Qur'an\") são, na maioria, considerados fracos por especialistas."
    ),
    Virtue(
        "kursi", "Ayat al-Kursi", "آيَةُ الْكُرْسِيّ",
        "Antes de dormir: um guardião protege-o até de manhã.",
        listOf(
            Benefit("É o maior versículo do Qur'an", "Muslim 810"),
            Benefit("Quem a recita ao deitar tem um guardião de Allah, e o shaytan não se aproxima até de manhã", "Bukhari 2311"),
            Benefit("Quem a recita depois de cada salah obrigatória, nada o separa do Paraíso senão a morte", "An-Nasa'i, Al-Kubra")
        ),
        mushafFile = 40
    ),
    Virtue(
        "mulk", "Surah Al-Mulk", "سُورَةُ الْمُلْك",
        "Intercede por quem a lê até ser perdoado.",
        listOf(
            Benefit("Trinta versículos que intercedem pela pessoa até ela ser perdoada", "Tirmidhi 2891"),
            Benefit("O Profeta ﷺ não dormia sem recitar As-Sajdah e Al-Mulk", "Tirmidhi 2892")
        ),
        mushafFile = Mushaf.startFile(67)
    ),
    Virtue(
        "ikhlas", "Surah Al-Ikhlas", "سُورَةُ الْإِخْلَاص",
        "Vale um terço do Qur'an.",
        listOf(
            Benefit("Equivale a um terço do Qur'an", "Bukhari 5013"),
            Benefit("O amor por esta surah é motivo de entrada no Paraíso", "Tirmidhi 2901")
        ),
        mushafFile = Mushaf.startFile(112)
    ),
    Virtue(
        "baqarah", "Fim de Al-Baqarah", "آمَنَ الرَّسُولُ",
        "Os dois últimos versículos, à noite, são-lhe suficientes.",
        listOf(
            Benefit("Quem recita os dois últimos versículos à noite, eles bastam-lhe", "Bukhari 5009"),
            Benefit("Foram dados ao Profeta ﷺ na noite do Mi'raj", "Muslim 173")
        ),
        mushafFile = 46
    ),
    Virtue(
        "subhanallah", "SubhanAllah", "سُبْحَانَ اللَّهِ",
        "100 vezes: mil boas ações.",
        listOf(
            Benefit("Cem tasbih registam mil boas ações ou apagam mil faltas", "Muslim 2698"),
            Benefit("33 vezes depois da salah, com Alhamdulillah e Allahu Akbar, traz o perdão das faltas", "Muslim 597")
        ),
        dhikrIndex = 0
    ),
    Virtue(
        "alhamdulillah", "Alhamdulillah", "الْحَمْدُ لِلَّهِ",
        "Enche a Balança das boas ações.",
        listOf(
            Benefit("\"Alhamdulillah\" enche a Balança", "Muslim 223"),
            Benefit("33 vezes depois de cada salah", "Muslim 597")
        ),
        dhikrIndex = 1
    ),
    Virtue(
        "akbar", "Allahu Akbar", "اللَّهُ أَكْبَرُ",
        "Uma das quatro frases mais amadas por Allah.",
        listOf(
            Benefit("Com SubhanAllah, Alhamdulillah e La ilaha illallah, são as palavras mais amadas por Allah", "Muslim 2137"),
            Benefit("Depois de cada salah, no tasbih ensinado pelo Profeta ﷺ", "Muslim 597")
        ),
        dhikrIndex = 2
    ),
    Virtue(
        "istighfar", "Astaghfirullah", "أَسْتَغْفِرُ اللَّهَ",
        "O Profeta ﷺ pedia perdão 100 vezes por dia.",
        listOf(
            Benefit("O Profeta ﷺ pedia perdão a Allah cem vezes por dia", "Muslim 2702"),
            Benefit("O pedido de perdão traz chuva, bens e filhos", "Qur'an 71:10-12")
        ),
        dhikrIndex = 3
    ),
    Virtue(
        "tahlil", "La ilaha illallah", "لَا إِلَهَ إِلَّا اللَّهُ",
        "O melhor dhikr.",
        listOf(
            Benefit("O melhor dhikr é La ilaha illallah", "Tirmidhi 3383"),
            Benefit("Na forma completa (wahdahu la sharika lah, lahul-mulku...), 100 vezes por dia: cem boas ações e proteção até à noite", "Bukhari 6403")
        ),
        dhikrIndex = 4
    ),
    Virtue(
        "salawat", "Salawat", "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ",
        "Uma salawat: Allah abençoa-o dez vezes.",
        listOf(
            Benefit("Por cada salawat sobre o Profeta ﷺ, Allah abençoa dez vezes", "Muslim 408"),
            Benefit("Allah ordena aos crentes que o façam", "Qur'an 33:56")
        ),
        dhikrIndex = 5
    ),
    Virtue(
        "bihamdih", "SubhanAllahi wa bihamdih", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
        "100 vezes por dia apaga as faltas.",
        listOf(
            Benefit("Cem vezes por dia: as faltas são apagadas, mesmo que sejam como a espuma do mar", "Bukhari 6405")
        ),
        dhikrIndex = 6
    ),
    Virtue(
        "hasbunallah", "Hasbunallahu wa ni'mal-wakil", "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ",
        "A palavra de confiança em Allah na dificuldade.",
        listOf(
            Benefit("Disse-a Ibrahim (as) no fogo, e o Profeta ﷺ quando o ameaçaram", "Bukhari 4563"),
            Benefit("Quem a disse voltou com a graça de Allah, sem que o mal o tocasse", "Qur'an 3:173-174")
        ),
        dhikrIndex = 7
    ),
    Virtue(
        "hawqala", "La hawla wa la quwwata", "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
        "Um dos tesouros do Paraíso.",
        listOf(Benefit("É um tesouro dos tesouros do Paraíso", "Bukhari 6384")),
        dhikrIndex = 8
    )
)

/** À sexta começa em Al-Kahf; nos outros dias começa noutro banner, diferente a cada dia. */
internal fun firstBanner(friday: Boolean, dayOfYear: Int): Int =
    if (friday) 0 else 1 + dayOfYear % (Virtues.size - 1)

private val Gold = Color(0xFFF2C14E)
private val ArabicGold = Color(0xFFE9C46A)

private val Virtue.actionLabel get() = if (dhikrIndex >= 0) "Recitar" else "▶ Ler agora"

@Composable
private fun Virtue.tagLabel(friday: Boolean) = when {
    id == KAHF -> if (friday) "SEXTA-FEIRA" else "TODAS AS SEXTAS"
    dhikrIndex >= 0 -> "DHIKR"
    else -> "QUR'AN"
}

@Composable
internal fun VirtueBanners(friday: Boolean, dayOfYear: Int, onAction: (Virtue) -> Unit, onDetails: (Virtue) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val pager = rememberPagerState(initialPage = firstBanner(friday, dayOfYear)) { Virtues.size }
    // Cresce com o tamanho da letra do telefone, para o texto não ficar cortado.
    val height = 224.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pager,
            pageSpacing = 10.dp,
            modifier = Modifier.fillMaxWidth().height(height).testTag("virtue_banners")
        ) { page ->
            val virtue = Virtues[page]
            Column(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF12805C), Color(0xFF04281E))))
                    .border(1.dp, ArabicGold.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                    .clickable { onDetails(virtue) }
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .testTag("virtue_banner_${virtue.id}")
            ) {
                Text(
                    virtue.tagLabel(friday), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2A1F14),
                    modifier = Modifier.clip(CircleShape).background(Gold).padding(horizontal = 10.dp, vertical = 2.dp)
                )
                Text(
                    virtue.arabic, fontSize = 22.sp, color = ArabicGold, textAlign = TextAlign.End, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth()
                )
                Text(
                    virtue.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    virtue.highlight, color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp, lineHeight = 18.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Text(virtue.benefits.first().source, color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp, maxLines = 1)
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        virtue.actionLabel, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2A1F14),
                        modifier = Modifier
                            .clip(CircleShape).background(Gold)
                            .clickable { onAction(virtue) }
                            .padding(horizontal = 18.dp, vertical = 9.dp)
                            .testTag("virtue_action_${virtue.id}")
                    )
                    Text(
                        "Benefícios", fontSize = 12.5.sp, color = Color.White,
                        modifier = Modifier
                            .clip(CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                            .clickable { onDetails(virtue) }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                            .testTag("virtue_details_${virtue.id}")
                    )
                }
            }
        }
        Row(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(Virtues.size) {
                val current = it == pager.currentPage
                Box(
                    Modifier
                        .size(width = if (current) 14.dp else 5.dp, height = 5.dp)
                        .clip(CircleShape)
                        .background(if (current) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.3f))
                )
            }
        }
    }
}

@Composable
internal fun VirtueScreen(virtue: Virtue, onAction: (Virtue) -> Unit, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
            .testTag("virtue_screen")
    ) {
        Row(Modifier.padding(top = 8.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            BackCircle(colors.onBackground, onBack)
            Spacer(Modifier.width(12.dp))
            Text("Início", color = colors.onBackground, fontSize = 15.sp)
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF06382A))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(virtue.arabic, fontSize = 28.sp, lineHeight = 46.sp, color = ArabicGold, textAlign = TextAlign.Center)
            Text(virtue.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(12.dp))
        Surface(shape = RoundedCornerShape(18.dp), color = colors.surface, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("Benefícios", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                virtue.benefits.forEach { benefit ->
                    Row(Modifier.padding(top = 10.dp)) {
                        Text("✓", color = colors.primary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(benefit.text, fontSize = 14.sp, lineHeight = 21.sp, color = colors.onSurface)
                            Text(benefit.source, fontSize = 11.sp, color = colors.onSurfaceVariant)
                        }
                    }
                }
                if (virtue.note.isNotEmpty()) {
                    Text(
                        virtue.note, fontSize = 12.sp, lineHeight = 18.sp, color = colors.onSurface,
                        modifier = Modifier
                            .padding(top = 14.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Gold.copy(alpha = 0.15f))
                            .padding(12.dp)
                    )
                }
            }
        }
        Text(
            if (virtue.dhikrIndex >= 0) "Recitar no Tasbih" else "Ler agora",
            textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.onPrimary,
            modifier = Modifier
                .padding(vertical = 14.dp)
                .fillMaxWidth()
                .clip(CircleShape)
                .background(colors.primary)
                .clickable { onAction(virtue) }
                .padding(vertical = 13.dp)
                .testTag("virtue_screen_action")
        )
    }
}
