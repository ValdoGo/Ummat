package com.example.data

/** Texto do Alcorão: quran-json (Tanzil). Restantes textos árabes conferidos com coleções publicadas de adhkar. */
data class Dhikr(
    val id: String, val title: String, val arabic: String, val transliteration: String,
    val translation: String, val repeat: Int, val benefit: String, val reference: String
)

private val asbahna = Dhikr(
    "asbahna", "Ao amanhecer",
    "أَصْبَحْنَا وَأَصْبَحَ الْملْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لاَ إِلَهَ إلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْملْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ",
    "Asbahna wa asbahal-mulku lillah, wal-hamdu lillah, la ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa huwa 'ala kulli shay'in qadir. Rabbi as'aluka khayra ma fi hadhal-yawmi wa khayra ma ba'dah, wa a'udhu bika min sharri ma fi hadhal-yawmi wa sharri ma ba'dah. Rabbi a'udhu bika minal-kasali wa su'il-kibar. Rabbi a'udhu bika min 'adhabin fin-nari wa 'adhabin fil-qabr.",
    "Amanhecemos, e todo o reino pertence a Allah. O louvor é de Allah. Não há divindade além de Allah, único, sem parceiro. Dele é o reino e o louvor, e Ele tem poder sobre todas as coisas. Meu Senhor, peço-Te o bem deste dia e o bem que vem depois, e refugio-me em Ti do mal deste dia e do que vem depois. Meu Senhor, refugio-me em Ti da preguiça e dos males da velhice, do castigo do Fogo e do castigo da sepultura.",
    1, "Pede o bem do dia e protecção contra o mal, a preguiça e o castigo.", "Muslim 2723"
)
private val amsayna = Dhikr(
    "amsayna", "Ao entardecer",
    "أَمْسَيْنَا وَأَمْسَى الْملْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لاَ إِلَهَ إلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْملْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ",
    "Amsayna wa amsal-mulku lillah, wal-hamdu lillah, la ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa huwa 'ala kulli shay'in qadir. Rabbi as'aluka khayra ma fi hadhihil-laylati wa khayra ma ba'daha, wa a'udhu bika min sharri ma fi hadhihil-laylati wa sharri ma ba'daha. Rabbi a'udhu bika minal-kasali wa su'il-kibar. Rabbi a'udhu bika min 'adhabin fin-nari wa 'adhabin fil-qabr.",
    "Anoitecemos, e todo o reino pertence a Allah. O louvor é de Allah. Não há divindade além de Allah, único, sem parceiro. Dele é o reino e o louvor, e Ele tem poder sobre todas as coisas. Meu Senhor, peço-Te o bem desta noite e o bem que vem depois, e refugio-me em Ti do mal desta noite e do que vem depois. Meu Senhor, refugio-me em Ti da preguiça e dos males da velhice, do castigo do Fogo e do castigo da sepultura.",
    1, "Pede o bem da noite e protecção contra o mal, a preguiça e o castigo.", "Muslim 2723"
)
private val sayyid = Dhikr(
    "sayyid", "Sayyid al-Istighfar",
    "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلاَّ أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لاَ يَغْفِرُ الذُّنوبَ إِلاَّ أَنْتَ",
    "Allahumma anta rabbi la ilaha illa ant, khalaqtani wa ana 'abduk, wa ana 'ala 'ahdika wa wa'dika mastata't, a'udhu bika min sharri ma sana't, abu'u laka bini'matika 'alayy, wa abu'u bidhanbi, faghfir li, fa innahu la yaghfirudh-dhunuba illa ant.",
    "Ó Allah, Tu és o meu Senhor, não há divindade além de Ti. Criaste-me e sou Teu servo, e cumpro o Teu pacto e a Tua promessa tanto quanto posso. Refugio-me em Ti do mal que fiz. Reconheço a Tua graça sobre mim e reconheço o meu pecado; perdoa-me, pois ninguém perdoa os pecados senão Tu.",
    1, "Quem o disser com convicção e morrer nesse dia ou nessa noite estará entre as pessoas do Paraíso.", "Bukhari 6306"
)
private val bismillah = Dhikr(
    "bismillah", "Protecção contra todo o mal",
    "بِسْمِ اللَّهِ الَّذِي لاَ يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلاَ فِي السّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
    "Bismillahil-ladhi la yadurru ma'asmihi shay'un fil-ardi wa la fis-sama'i wa huwas-sami'ul-'alim.",
    "Em nome de Allah, com cujo nome nada na terra nem no céu pode causar dano. Ele tudo ouve e tudo sabe.",
    3, "Quem o disser 3 vezes, nada o prejudicará.", "Abu Dawud 5088 · Tirmidhi 3388"
)
private val bikaM = Dhikr(
    "bikaM", "Por Ti amanhecemos",
    "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ وَإِلَيْكَ النُّشُورُ",
    "Allahumma bika asbahna, wa bika amsayna, wa bika nahya, wa bika namut, wa ilaykan-nushur.",
    "Ó Allah, por Ti amanhecemos e por Ti anoitecemos, por Ti vivemos e por Ti morremos, e para Ti é a ressurreição.",
    1, "O Profeta ﷺ ensinava os companheiros a dizê-lo.", "Tirmidhi 3391"
)
private val bikaE = Dhikr(
    "bikaE", "Por Ti anoitecemos",
    "اللَّهمَّ بِكَ أمسَينا وبِكَ أصبَحنا وبِكَ نَحيا وبِكَ نموتُ، وإليكَ المصيرُ",
    "Allahumma bika amsayna, wa bika asbahna, wa bika nahya, wa bika namut, wa ilaykal-masir.",
    "Ó Allah, por Ti anoitecemos e por Ti amanhecemos, por Ti vivemos e por Ti morremos, e para Ti é o regresso.",
    1, "O Profeta ﷺ ensinava os companheiros a dizê-lo.", "Tirmidhi 3391"
)
private val kalimat = Dhikr(
    "kalimat", "As palavras perfeitas de Allah",
    "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
    "A'udhu bikalimatil-lahit-tammati min sharri ma khalaq.",
    "Refugio-me nas palavras perfeitas de Allah do mal daquilo que Ele criou.",
    3, "Protege contra picadas e criaturas venenosas durante a noite.", "Muslim 2709 · Tirmidhi 3604"
)
private val ikhlas = Dhikr(
    "ikhlas", "Surah Al-Ikhlas",
    "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\nقُلۡ هُوَ ٱللَّهُ أَحَدٌ ۝ ٱللَّهُ ٱلصَّمَدُ ۝ لَمۡ يَلِدۡ وَلَمۡ يُولَدۡ ۝ وَلَمۡ يَكُن لَّهُۥ كُفُوًا أَحَدُۢ",
    "Qul huwallahu ahad. Allahus-samad. Lam yalid wa lam yulad. Wa lam yakun lahu kufuwan ahad.",
    "Diz: Ele é Allah, o Único. Allah, o Absoluto, de Quem todos dependem. Não gerou nem foi gerado. E ninguém é igual a Ele.",
    3, "Al-Ikhlas, Al-Falaq e An-Nas, três vezes de manhã e à tarde, bastam contra todo o mal.", "Abu Dawud 5082 · Tirmidhi 3575"
)
private val ikhlasN = Dhikr(
    "ikhlasN", "Surah Al-Ikhlas",
    "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\nقُلۡ هُوَ ٱللَّهُ أَحَدٌ ۝ ٱللَّهُ ٱلصَّمَدُ ۝ لَمۡ يَلِدۡ وَلَمۡ يُولَدۡ ۝ وَلَمۡ يَكُن لَّهُۥ كُفُوًا أَحَدُۢ",
    "Qul huwallahu ahad. Allahus-samad. Lam yalid wa lam yulad. Wa lam yakun lahu kufuwan ahad.",
    "Diz: Ele é Allah, o Único. Allah, o Absoluto, de Quem todos dependem. Não gerou nem foi gerado. E ninguém é igual a Ele.",
    3, "Antes de dormir, o Profeta ﷺ juntava as mãos, soprava nelas, recitava Al-Ikhlas, Al-Falaq e An-Nas e passava-as pelo corpo, três vezes.", "Bukhari 5017"
)
private val falaq = Dhikr(
    "falaq", "Surah Al-Falaq",
    "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\nقُلۡ أَعُوذُ بِرَبِّ ٱلۡفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ ٱلنَّفَّـٰثَٰتِ فِي ٱلۡعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ",
    "Qul a'udhu birabbil-falaq. Min sharri ma khalaq. Wa min sharri ghasiqin idha waqab. Wa min sharrin-naffathati fil-'uqad. Wa min sharri hasidin idha hasad.",
    "Diz: Refugio-me no Senhor do amanhecer, do mal daquilo que Ele criou, do mal da escuridão quando se estende, do mal das que sopram nos nós e do mal do invejoso quando inveja.",
    3, "Al-Ikhlas, Al-Falaq e An-Nas, três vezes de manhã e à tarde, bastam contra todo o mal.", "Abu Dawud 5082 · Tirmidhi 3575"
)
private val falaqN = Dhikr(
    "falaqN", "Surah Al-Falaq",
    "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\nقُلۡ أَعُوذُ بِرَبِّ ٱلۡفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ ٱلنَّفَّـٰثَٰتِ فِي ٱلۡعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ",
    "Qul a'udhu birabbil-falaq. Min sharri ma khalaq. Wa min sharri ghasiqin idha waqab. Wa min sharrin-naffathati fil-'uqad. Wa min sharri hasidin idha hasad.",
    "Diz: Refugio-me no Senhor do amanhecer, do mal daquilo que Ele criou, do mal da escuridão quando se estende, do mal das que sopram nos nós e do mal do invejoso quando inveja.",
    3, "Antes de dormir, o Profeta ﷺ juntava as mãos, soprava nelas, recitava Al-Ikhlas, Al-Falaq e An-Nas e passava-as pelo corpo, três vezes.", "Bukhari 5017"
)
private val nas = Dhikr(
    "nas", "Surah An-Nas",
    "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\nقُلۡ أَعُوذُ بِرَبِّ ٱلنَّاسِ ۝ مَلِكِ ٱلنَّاسِ ۝ إِلَٰهِ ٱلنَّاسِ ۝ مِن شَرِّ ٱلۡوَسۡوَاسِ ٱلۡخَنَّاسِ ۝ ٱلَّذِي يُوَسۡوِسُ فِي صُدُورِ ٱلنَّاسِ ۝ مِنَ ٱلۡجِنَّةِ وَٱلنَّاسِ",
    "Qul a'udhu birabbin-nas. Malikin-nas. Ilahin-nas. Min sharril-waswasil-khannas. Alladhi yuwaswisu fi sudurin-nas. Minal-jinnati wan-nas.",
    "Diz: Refugio-me no Senhor das pessoas, o Rei das pessoas, o Deus das pessoas, do mal do sussurrador que se esconde, que sussurra no peito das pessoas, seja ele dos jinn ou das pessoas.",
    3, "Al-Ikhlas, Al-Falaq e An-Nas, três vezes de manhã e à tarde, bastam contra todo o mal.", "Abu Dawud 5082 · Tirmidhi 3575"
)
private val nasN = Dhikr(
    "nasN", "Surah An-Nas",
    "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\nقُلۡ أَعُوذُ بِرَبِّ ٱلنَّاسِ ۝ مَلِكِ ٱلنَّاسِ ۝ إِلَٰهِ ٱلنَّاسِ ۝ مِن شَرِّ ٱلۡوَسۡوَاسِ ٱلۡخَنَّاسِ ۝ ٱلَّذِي يُوَسۡوِسُ فِي صُدُورِ ٱلنَّاسِ ۝ مِنَ ٱلۡجِنَّةِ وَٱلنَّاسِ",
    "Qul a'udhu birabbin-nas. Malikin-nas. Ilahin-nas. Min sharril-waswasil-khannas. Alladhi yuwaswisu fi sudurin-nas. Minal-jinnati wan-nas.",
    "Diz: Refugio-me no Senhor das pessoas, o Rei das pessoas, o Deus das pessoas, do mal do sussurrador que se esconde, que sussurra no peito das pessoas, seja ele dos jinn ou das pessoas.",
    3, "Antes de dormir, o Profeta ﷺ juntava as mãos, soprava nelas, recitava Al-Ikhlas, Al-Falaq e An-Nas e passava-as pelo corpo, três vezes.", "Bukhari 5017"
)
private val kursi = Dhikr(
    "kursi", "Ayat al-Kursi",
    "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلۡحَيُّ ٱلۡقَيُّومُۚ لَا تَأۡخُذُهُۥ سِنَةٞ وَلَا نَوۡمٞۚ لَّهُۥ مَا فِي ٱلسَّمَٰوَٰتِ وَمَا فِي ٱلۡأَرۡضِۗ مَن ذَا ٱلَّذِي يَشۡفَعُ عِندَهُۥٓ إِلَّا بِإِذۡنِهِۦۚ يَعۡلَمُ مَا بَيۡنَ أَيۡدِيهِمۡ وَمَا خَلۡفَهُمۡۖ وَلَا يُحِيطُونَ بِشَيۡءٖ مِّنۡ عِلۡمِهِۦٓ إِلَّا بِمَا شَآءَۚ وَسِعَ كُرۡسِيُّهُ ٱلسَّمَٰوَٰتِ وَٱلۡأَرۡضَۖ وَلَا يَـُٔودُهُۥ حِفۡظُهُمَاۚ وَهُوَ ٱلۡعَلِيُّ ٱلۡعَظِيمُ",
    "Allahu la ilaha illa huwal-hayyul-qayyum, la ta'khudhuhu sinatun wa la nawm…",
    "Allah, não há divindade além d'Ele, o Vivo, o Subsistente. Não O toma nem sonolência nem sono. Dele é o que há nos céus e na terra. Quem intercederá junto d'Ele sem a Sua permissão? Ele sabe o que está diante deles e o que está atrás deles, e nada abarcam do Seu saber, excepto o que Ele quiser. O Seu Trono abrange os céus e a terra, e guardá-los não O fatiga. Ele é o Altíssimo, o Grandioso.",
    1, "É o versículo mais grandioso do Qur'an.", "Al-Baqarah 2:255 · Muslim 810"
)
private val kursiN = Dhikr(
    "kursiN", "Ayat al-Kursi",
    "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلۡحَيُّ ٱلۡقَيُّومُۚ لَا تَأۡخُذُهُۥ سِنَةٞ وَلَا نَوۡمٞۚ لَّهُۥ مَا فِي ٱلسَّمَٰوَٰتِ وَمَا فِي ٱلۡأَرۡضِۗ مَن ذَا ٱلَّذِي يَشۡفَعُ عِندَهُۥٓ إِلَّا بِإِذۡنِهِۦۚ يَعۡلَمُ مَا بَيۡنَ أَيۡدِيهِمۡ وَمَا خَلۡفَهُمۡۖ وَلَا يُحِيطُونَ بِشَيۡءٖ مِّنۡ عِلۡمِهِۦٓ إِلَّا بِمَا شَآءَۚ وَسِعَ كُرۡسِيُّهُ ٱلسَّمَٰوَٰتِ وَٱلۡأَرۡضَۖ وَلَا يَـُٔودُهُۥ حِفۡظُهُمَاۚ وَهُوَ ٱلۡعَلِيُّ ٱلۡعَظِيمُ",
    "Allahu la ilaha illa huwal-hayyul-qayyum, la ta'khudhuhu sinatun wa la nawm…",
    "Allah, não há divindade além d'Ele, o Vivo, o Subsistente. Não O toma nem sonolência nem sono. Dele é o que há nos céus e na terra. Quem intercederá junto d'Ele sem a Sua permissão? Ele sabe o que está diante deles e o que está atrás deles, e nada abarcam do Seu saber, excepto o que Ele quiser. O Seu Trono abrange os céus e a terra, e guardá-los não O fatiga. Ele é o Altíssimo, o Grandioso.",
    1, "Um guardião de Allah fica consigo e Shaytan não se aproxima até de manhã.", "Bukhari 2311"
)
private val baqara = Dhikr(
    "baqara", "Fim da surah Al-Baqarah",
    "ءَامَنَ ٱلرَّسُولُ بِمَآ أُنزِلَ إِلَيۡهِ مِن رَّبِّهِۦ وَٱلۡمُؤۡمِنُونَۚ كُلٌّ ءَامَنَ بِٱللَّهِ وَمَلَـٰٓئِكَتِهِۦ وَكُتُبِهِۦ وَرُسُلِهِۦ لَا نُفَرِّقُ بَيۡنَ أَحَدٖ مِّن رُّسُلِهِۦۚ وَقَالُواْ سَمِعۡنَا وَأَطَعۡنَاۖ غُفۡرَانَكَ رَبَّنَا وَإِلَيۡكَ ٱلۡمَصِيرُ ۝ لَا يُكَلِّفُ ٱللَّهُ نَفۡسًا إِلَّا وُسۡعَهَاۚ لَهَا مَا كَسَبَتۡ وَعَلَيۡهَا مَا ٱكۡتَسَبَتۡۗ رَبَّنَا لَا تُؤَاخِذۡنَآ إِن نَّسِينَآ أَوۡ أَخۡطَأۡنَاۚ رَبَّنَا وَلَا تَحۡمِلۡ عَلَيۡنَآ إِصۡرٗا كَمَا حَمَلۡتَهُۥ عَلَى ٱلَّذِينَ مِن قَبۡلِنَاۚ رَبَّنَا وَلَا تُحَمِّلۡنَا مَا لَا طَاقَةَ لَنَا بِهِۦۖ وَٱعۡفُ عَنَّا وَٱغۡفِرۡ لَنَا وَٱرۡحَمۡنَآۚ أَنتَ مَوۡلَىٰنَا فَٱنصُرۡنَا عَلَى ٱلۡقَوۡمِ ٱلۡكَٰفِرِينَ",
    "Amanar-rasulu bima unzila ilayhi mir-rabbihi wal-mu'minun…",
    "O Mensageiro crê no que lhe foi revelado pelo seu Senhor, e os crentes também… Allah não impõe a nenhuma alma mais do que ela pode suportar… Nosso Senhor, não nos castigues se esquecermos ou errarmos… Perdoa-nos, absolve-nos e tem misericórdia de nós. Tu és o nosso Protector.",
    1, "Quem recitar estes dois versículos à noite, eles bastam-lhe.", "Al-Baqarah 2:285-286 · Bukhari 5009"
)
private val janbi = Dhikr(
    "janbi", "Ao deitar-se",
    "بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي، وَبِكَ أَرْفَعُهُ، فَإِن أَمْسَكْتَ نَفْسِي فارْحَمْهَا، وَإِنْ أَرْسَلْتَهَا فَاحْفَظْهَا، بِمَا تَحْفَظُ بِهِ عِبَادَكَ الصَّالِحِينَ",
    "Bismika rabbi wada'tu janbi, wa bika arfa'uh, fa in amsakta nafsi farhamha, wa in arsaltaha fahfazha bima tahfazu bihi 'ibadakas-salihin.",
    "Em Teu nome, meu Senhor, deito o meu corpo e por Ti o levanto. Se levares a minha alma, tem misericórdia dela; se a devolveres, protege-a como proteges os Teus servos justos.",
    1, "Entrega a alma à protecção de Allah durante o sono.", "Bukhari 6320 · Muslim 2714"
)
private val qini = Dhikr(
    "qini", "Protecção do castigo",
    "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ",
    "Allahumma qini 'adhabaka yawma tab'athu 'ibadak.",
    "Ó Allah, protege-me do Teu castigo no dia em que ressuscitares os Teus servos.",
    3, "O Profeta ﷺ dizia-o ao deitar-se sobre o lado direito.", "Abu Dawud 5045"
)
private val amut = Dhikr(
    "amut", "Antes de fechar os olhos",
    "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
    "Bismikallahumma amutu wa ahya.",
    "Em Teu nome, ó Allah, morro e vivo.",
    1, "Era o que o Profeta ﷺ dizia ao deitar-se.", "Bukhari 6324"
)
private val sub = Dhikr(
    "sub", "SubhanAllah",
    "سُبْحَانَ اللَّهِ",
    "SubhanAllah.",
    "Glória a Allah.",
    33, "Ensinado a Fatimah e Ali: é melhor para vós do que um criado.", "Bukhari 5362 · Muslim 2727"
)
private val ham = Dhikr(
    "ham", "Alhamdulillah",
    "الْحَمْدُ لِلَّهِ",
    "Al-hamdu lillah.",
    "O louvor é de Allah.",
    33, "Ensinado a Fatimah e Ali: é melhor para vós do que um criado.", "Bukhari 5362 · Muslim 2727"
)
private val akb = Dhikr(
    "akb", "Allahu Akbar",
    "اللَّهُ أَكْبَرُ",
    "Allahu akbar.",
    "Allah é o Maior.",
    34, "Ensinado a Fatimah e Ali: é melhor para vós do que um criado.", "Bukhari 5362 · Muslim 2727"
)
private val bihamdih = Dhikr(
    "bihamdih", "SubhanAllahi wa bihamdih",
    "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
    "SubhanAllahi wa bihamdih.",
    "Glória e louvor a Allah.",
    100, "Ninguém chegará no Dia da Ressurreição com algo melhor, excepto quem disse o mesmo ou mais.", "Muslim 2692"
)

enum class AdhkarPeriod(val id: String, val label: String, val time: String, val items: List<Dhikr>) {
    MORNING("morning", "Manhã", "Depois do Fajr", listOf(asbahna, kursi, ikhlas, falaq, nas, sayyid, bismillah, bikaM, bihamdih)),
    EVENING("evening", "Tarde", "Depois do Asr", listOf(amsayna, kursi, ikhlas, falaq, nas, sayyid, bismillah, kalimat, bikaE, bihamdih)),
    NIGHT("night", "Noite", "Antes de dormir", listOf(ikhlasN, falaqN, nasN, kursiN, baqara, janbi, qini, amut, sub, ham, akb))
}
