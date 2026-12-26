package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.BackCircle
import java.util.Calendar

/** Uma ação recomendada e a sua fonte (vazia quando é um conselho geral). */
internal data class EventAction(val text: String, val source: String = "")

internal data class EventVerse(val arabic: String, val translation: String, val reference: String)

internal data class EventInfo(
    val title: String,
    val hijriLabel: String,
    val about: String,
    val history: String,
    val actions: List<EventAction>,
    val source: String = "",
    val verse: EventVerse? = null,
    /** Aviso quando os sábios divergem sobre a data ou a prática. */
    val note: String = ""
)

internal const val WHITE_DAYS = "Dias Brancos"

/** Conteúdo guardado na app, para abrir sem internet. A chave é o nome em HolyDates. */
internal val EventInfos: Map<String, EventInfo> = listOf(
    EventInfo(
        title = "Ano Novo Islâmico",
        hijriLabel = "1 Muharram",
        about = "O primeiro dia de Muharram, o primeiro mês do calendário islâmico e um dos quatro meses sagrados. Não é um Eid.",
        history = "O calendário conta a partir da Hégira, a emigração do Profeta ﷺ de Makkah para Madinah. Foi o califa Umar (ra) quem o adotou, com os Companheiros. A viagem em si aconteceu no mês de Rabi al-Awwal; Muharram ficou como início do ano.",
        source = "Bukhari 3934",
        verse = EventVerse(
            "إِنَّ عِدَّةَ الشُّهُورِ عِندَ اللَّهِ اثْنَا عَشَرَ شَهْرًا",
            "«O número de meses, perante Allah, é de doze meses»", "Qur'an 9:36"
        ),
        actions = listOf(
            EventAction("Jejuar em Muharram: é o melhor jejum depois do Ramadan", "Muslim 1163"),
            EventAction("Rever o ano que passou e pedir perdão"),
            EventAction("Fazer intenções para o novo ano")
        ),
        note = "Não há um ato de adoração próprio estabelecido para este dia."
    ),
    EventInfo(
        title = "Dia de Ashura",
        hijriLabel = "10 Muharram",
        about = "O décimo dia de Muharram, um dos meses sagrados. É um dia de jejum recomendado.",
        history = "Neste dia Allah salvou o Profeta Musa (as) e o seu povo, e afogou o Faraó. Quando o Profeta ﷺ chegou a Madinah e soube que se jejuava por isso, disse que os muçulmanos estão mais próximos de Musa, jejuou e mandou jejuar.\n\nNa história, foi também neste dia, no ano 61 da Hégira, que Husayn (ra), neto do Profeta ﷺ, foi morto em Karbala.",
        source = "Bukhari 2004 · Muslim 1130",
        verse = EventVerse(
            "وَأَنجَيْنَا مُوسَىٰ وَمَن مَّعَهُ أَجْمَعِينَ",
            "«E salvámos Musa e todos os que estavam com ele»", "Qur'an 26:65"
        ),
        actions = listOf(
            EventAction("Jejuar no dia 10: expia os pecados do ano anterior", "Muslim 1162"),
            EventAction("Juntar o dia 9 (Tasu'a)", "Muslim 1134"),
            EventAction("Fazer dhikr, du'a e istighfar"),
            EventAction("Dar sadaqah")
        )
    ),
    EventInfo(
        title = "Mawlid an-Nabi",
        hijriLabel = "12 Rabi al-Awwal",
        about = "A data em que muitos muçulmanos recordam o nascimento do Profeta Muhammad ﷺ.",
        history = "O Profeta ﷺ nasceu em Makkah, numa segunda-feira, no chamado Ano do Elefante. O dia 12 é a data mais conhecida, mas os historiadores divergem sobre o dia exato.",
        source = "Muslim 1162",
        verse = EventVerse(
            "وَمَا أَرْسَلْنَاكَ إِلَّا رَحْمَةً لِّلْعَالَمِينَ",
            "«E não te enviámos senão como misericórdia para os mundos»", "Qur'an 21:107"
        ),
        actions = listOf(
            EventAction("Enviar salawat sobre o Profeta ﷺ", "Qur'an 33:56"),
            EventAction("Estudar a sua vida (sirah) e seguir o seu exemplo", "Qur'an 33:21"),
            EventAction("Jejuar às segundas-feiras, dia em que ele nasceu", "Muslim 1162")
        ),
        note = "Os sábios divergem sobre celebrar o Mawlid: uns permitem, outros consideram uma inovação. Siga a orientação dos sábios em quem confia."
    ),
    EventInfo(
        title = "Laylat al-Miraj",
        hijriLabel = "27 Rajab",
        about = "Recorda a viagem noturna (Isra) de Makkah a Jerusalém e a ascensão (Mi'raj) do Profeta ﷺ aos céus.",
        history = "Numa só noite, o Profeta ﷺ foi levado da Mesquita Sagrada à Mesquita Al-Aqsa e depois elevado aos céus. Nessa viagem foram prescritas as cinco orações diárias e foram-lhe dados os últimos versículos da surah Al-Baqarah.",
        source = "Bukhari 349 · Muslim 162, 173",
        verse = EventVerse(
            "سُبْحَانَ الَّذِي أَسْرَىٰ بِعَبْدِهِ لَيْلًا مِّنَ الْمَسْجِدِ الْحَرَامِ إِلَى الْمَسْجِدِ الْأَقْصَى",
            "«Glorificado seja Quem levou o Seu servo, de noite, da Mesquita Sagrada à Mesquita Al-Aqsa»", "Qur'an 17:1"
        ),
        actions = listOf(
            EventAction("Cuidar das cinco orações a horas", "Qur'an 4:103"),
            EventAction("Recitar os últimos dois versículos de Al-Baqarah à noite", "Bukhari 5009"),
            EventAction("Aprender sobre Al-Aqsa e fazer du'a por ela")
        ),
        note = "A data exata da viagem não é certa, e não há jejum nem oração especial estabelecidos para esta noite."
    ),
    EventInfo(
        title = "Meio de Sha’ban",
        hijriLabel = "15 Sha’ban",
        about = "A noite do meio do mês de Sha'ban, o mês que antecede o Ramadan.",
        history = "Há relatos de que nesta noite Allah perdoa às Suas criaturas, excepto a quem associa parceiros a Ele ou guarda rancor. Os especialistas em hadith divergem sobre a força destes relatos. O certo é que o Profeta ﷺ jejuava muito durante Sha'ban.",
        source = "Ibn Majah 1390 · Bukhari 1969",
        actions = listOf(
            EventAction("Jejuar em Sha'ban e preparar o Ramadan", "Bukhari 1969"),
            EventAction("Pedir perdão e reconciliar-se com as pessoas", "Ibn Majah 1390"),
            EventAction("Repor jejuns em falta do Ramadan passado", "Bukhari 1950")
        ),
        note = "Os sábios divergem sobre dar um destaque especial a esta noite."
    ),
    EventInfo(
        title = "Início do Ramadan",
        hijriLabel = "1 Ramadan",
        about = "O mês do jejum, um dos cinco pilares do Islão. Jejua-se da alvorada (Fajr) ao pôr do sol (Maghrib).",
        history = "O Qur'an começou a ser revelado no Ramadan. O jejum deste mês foi prescrito no segundo ano da Hégira. O Profeta ﷺ disse que, quando chega o Ramadan, as portas do Paraíso se abrem.",
        source = "Bukhari 1899",
        verse = EventVerse(
            "شَهْرُ رَمَضَانَ الَّذِي أُنزِلَ فِيهِ الْقُرْآنُ",
            "«O mês de Ramadan, no qual foi revelado o Qur'an»", "Qur'an 2:185"
        ),
        actions = listOf(
            EventAction("Jejuar com fé e esperança na recompensa", "Bukhari 38"),
            EventAction("Fazer o suhur antes do Fajr", "Bukhari 1923"),
            EventAction("Rezar o Tarawih", "Bukhari 37"),
            EventAction("Ler o Qur'an e ser generoso", "Bukhari 1902")
        ),
        note = "O início do mês depende do avistamento da lua: confirme com a sua mesquita."
    ),
    EventInfo(
        title = "Laylat al-Qadr",
        hijriLabel = "27 Ramadan",
        about = "A Noite do Decreto, melhor do que mil meses.",
        history = "Nesta noite o Qur'an foi enviado e os anjos descem com o decreto de Allah. Há paz até ao romper da alvorada.",
        source = "Bukhari 2017",
        verse = EventVerse(
            "لَيْلَةُ الْقَدْرِ خَيْرٌ مِّنْ أَلْفِ شَهْرٍ",
            "«A Noite do Decreto é melhor do que mil meses»", "Qur'an 97:3"
        ),
        actions = listOf(
            EventAction("Passar a noite em oração", "Bukhari 1901"),
            EventAction("Dizer: Allahumma innaka 'afuwwun tuhibbul-'afwa fa'fu 'anni", "Tirmidhi 3513"),
            EventAction("Procurá-la nas noites ímpares dos últimos dez dias", "Bukhari 2017"),
            EventAction("Ler o Qur'an e fazer i'tikaf, se puder", "Bukhari 2026")
        ),
        note = "A noite não está fixada no dia 27: pode ser qualquer noite ímpar das últimas dez."
    ),
    EventInfo(
        title = "Eid al-Fitr",
        hijriLabel = "1 Shawwal",
        about = "A festa que celebra o fim do jejum do Ramadan.",
        history = "Quando o Profeta ﷺ chegou a Madinah, disse que Allah tinha dado aos muçulmanos dois dias melhores do que os que antes festejavam: o Eid al-Fitr e o Eid al-Adha.",
        source = "Abu Dawud 1134",
        verse = EventVerse(
            "وَلِتُكْمِلُوا الْعِدَّةَ وَلِتُكَبِّرُوا اللَّهَ عَلَىٰ مَا هَدَاكُمْ",
            "«Para que completeis o número de dias e engrandeçais a Allah por vos ter guiado»", "Qur'an 2:185"
        ),
        actions = listOf(
            EventAction("Dar a Zakat al-Fitr antes da oração do Eid", "Bukhari 1503"),
            EventAction("Comer algumas tâmaras antes de sair", "Bukhari 953"),
            EventAction("Rezar o Eid e voltar por outro caminho", "Bukhari 986"),
            EventAction("Não jejuar neste dia", "Bukhari 1990"),
            EventAction("Depois, jejuar seis dias de Shawwal", "Muslim 1164")
        )
    ),
    EventInfo(
        title = "Dia de Arafah",
        hijriLabel = "9 Dhu al-Hijjah",
        about = "O dia principal do Hajj. Os peregrinos permanecem na planície de Arafah.",
        history = "Em Arafah, na peregrinação de despedida, o Profeta ﷺ dirigiu-se aos muçulmanos, e foi revelado o versículo sobre a religião ter sido aperfeiçoada. Não há dia em que Allah liberte mais servos do Fogo.",
        source = "Bukhari 45 · Muslim 1348",
        verse = EventVerse(
            "الْيَوْمَ أَكْمَلْتُ لَكُمْ دِينَكُمْ وَأَتْمَمْتُ عَلَيْكُمْ نِعْمَتِي",
            "«Hoje aperfeiçoei a vossa religião e completei sobre vós a Minha graça»", "Qur'an 5:3"
        ),
        actions = listOf(
            EventAction("Quem não está no Hajj, jejuar: expia o ano anterior e o seguinte", "Muslim 1162"),
            EventAction("Fazer muito du'a", "Tirmidhi 3585"),
            EventAction("Repetir: La ilaha illallah wahdahu la sharika lah", "Tirmidhi 3585")
        )
    ),
    EventInfo(
        title = "Eid al-Adha",
        hijriLabel = "10 Dhu al-Hijjah",
        about = "A Festa do Sacrifício, durante os dias do Hajj.",
        history = "Recorda a obediência do Profeta Ibrahim (as), que se dispôs a sacrificar o filho por ordem de Allah, e Allah resgatou-o com um grande sacrifício.",
        verse = EventVerse(
            "وَفَدَيْنَاهُ بِذِبْحٍ عَظِيمٍ",
            "«E resgatámo-lo com um grandioso sacrifício»", "Qur'an 37:107"
        ),
        actions = listOf(
            EventAction("Rezar a oração do Eid", "Bukhari 951"),
            EventAction("Sacrificar o animal depois da oração, se puder", "Bukhari 5545"),
            EventAction("Partilhar a carne com a família e os pobres", "Qur'an 22:36"),
            EventAction("Fazer takbir até ao dia 13; não se jejua nos dias 11 a 13", "Muslim 1141")
        )
    ),
    EventInfo(
        title = WHITE_DAYS,
        hijriLabel = "13, 14 e 15 de cada mês",
        about = "Os três dias do meio de cada mês lunar, em que a lua está cheia. É recomendado jejuar neles.",
        history = "Chamam-se brancos por causa da claridade das noites de lua cheia. O Profeta ﷺ recomendou jejuar três dias por mês e indicou os dias 13, 14 e 15.",
        source = "Bukhari 1981 · Tirmidhi 761",
        actions = listOf(
            EventAction("Fazer a intenção de jejuar"),
            EventAction("Jejuar os dias 13, 14 e 15", "Tirmidhi 761"),
            EventAction("Fazer du'a ao quebrar o jejum")
        ),
        note = "No Ramadan já se jejua o mês todo, e o 13 de Dhu al-Hijjah não se jejua."
    )
).associateBy { it.title }

private val TabNames = listOf("O que é", "História", "O que fazer")
private val Ring = Color(0xFFF2C14E)

@Composable
internal fun EventDetailScreen(info: EventInfo, today: Calendar, upcoming: List<Upcoming>, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    var tab by rememberSaveable(info.title) { mutableIntStateOf(0) }

    val next = remember(info.title, upcoming) {
        if (info.title == WHITE_DAYS) {
            (0..90).firstOrNull { hijriOf(today.plusDays(it)).isWhiteDay }?.let { it to today.plusDays(it) }
        } else {
            upcoming.firstOrNull { it.holy.name == info.title }?.let { it.daysLeft to it.date }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
            .testTag("event_detail")
    ) {
        Row(Modifier.padding(top = 8.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            BackCircle(colors.onBackground, onBack)
            Spacer(Modifier.width(12.dp))
            Text("Calendário", color = colors.onBackground, fontSize = 15.sp)
        }

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(if (dark) Color(0xFF0F2A20) else Color(0xFF06382A))
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(info.title, color = Color.White, fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                val year = next?.takeIf { info.title != WHITE_DAYS }?.let { " ${hijriOf(it.second).year}" } ?: ""
                Text(info.hijriLabel + year, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                next?.let {
                    Text(it.second.format("EEEE, d MMM yyyy"), color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                }
            }
            next?.let { (days, _) ->
                Spacer(Modifier.width(10.dp))
                Column(
                    Modifier.size(78.dp).border(5.dp, Ring, CircleShape),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        if (days == 0) "Hoje" else days.toString(),
                        color = Color.White, fontSize = if (days == 0) 16.sp else 21.sp, fontWeight = FontWeight.Bold
                    )
                    if (days > 0) Text(if (days == 1) "dia" else "dias", color = Color.White, fontSize = 10.sp)
                }
            }
        }

        Row(
            Modifier
                .padding(vertical = 12.dp)
                .fillMaxWidth()
                .clip(CircleShape)
                .background(colors.surface)
                .padding(4.dp)
        ) {
            TabNames.forEachIndexed { index, name ->
                Text(
                    name,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (tab == index) colors.onPrimary else colors.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (tab == index) colors.primary else Color.Transparent)
                        .clickable { tab = index }
                        .padding(vertical = 9.dp)
                        .testTag("event_tab_$index")
                )
            }
        }

        when (tab) {
            0 -> EventCard("O que é") {
                Body(info.about)
                if (info.note.isNotEmpty()) Note(info.note)
            }
            1 -> EventCard("O que aconteceu nesta data") {
                Body(info.history)
                info.verse?.let { verse ->
                    Column(
                        Modifier
                            .padding(top = 14.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Ring.copy(alpha = 0.15f))
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(verse.arabic, fontSize = 20.sp, lineHeight = 34.sp, textAlign = TextAlign.Center, color = colors.onSurface)
                        Text(verse.translation, fontSize = 13.sp, textAlign = TextAlign.Center, color = colors.onSurface)
                        Source(verse.reference)
                    }
                }
                Source(info.source)
            }
            else -> EventCard("Ações recomendadas") {
                info.actions.forEach { action ->
                    Row(Modifier.padding(vertical = 6.dp)) {
                        Text("✓", color = colors.primary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Body(action.text)
                            Source(action.source)
                        }
                    }
                }
                if (info.note.isNotEmpty()) Note(info.note)
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun EventCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(18.dp), color = colors.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colors.primary)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun Body(text: String) =
    Text(text, fontSize = 14.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurface)

@Composable
private fun Source(text: String) {
    if (text.isNotEmpty()) {
        Text(
            text, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text, fontSize = 12.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .padding(top = 14.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Ring.copy(alpha = 0.15f))
            .padding(12.dp)
    )
}
