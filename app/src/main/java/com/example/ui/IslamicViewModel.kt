package com.example.ui

import android.app.Application
import android.widget.Toast
import com.example.util.QuranDownload
import com.example.util.QuranDownloads
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import android.media.AudioAttributes
import android.os.VibrationAttributes
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.FavoriteDuaEntity
import com.example.data.local.FavoriteHadithEntity
import com.example.data.local.TasbihEntity
import com.example.data.model.AsmaNameItem
import com.example.data.model.AsmaUlHusnaData
import com.example.data.model.AyahItem
import com.example.data.model.DuaCategory
import com.example.data.model.DuaItem
import com.example.data.model.HadithCollectionInfo
import com.example.data.model.HadithItem
import com.example.data.model.IslamicEventsData
import com.example.data.model.IslamicNameItem
import com.example.data.model.MoonDetailData
import com.example.data.model.MoonSightingData
import com.example.data.model.MutashabihVerseItem
import com.example.data.model.NewMoonItem
import com.example.data.model.PrayerTimesData
import com.example.data.model.QiblaData
import com.example.data.model.QuranJuzData
import com.example.data.model.QuranSurahDetailData
import com.example.data.model.SurahMeta
import com.example.data.model.TafsirDetailItem
import com.example.data.model.TafsirSourceItem
import com.example.data.model.TafsirSurahData
import com.example.data.model.TodayHijriData
import com.example.data.repository.CityLocation
import com.example.data.repository.IslamicRepository
import com.example.data.repository.QuranDataStore
import com.example.util.AppLanguage
import com.example.util.AudioPlayerManager
import com.example.util.AudioTrackInfo
import com.example.util.PlaybackState
import com.example.util.LocationHelper
import com.example.util.AdhanOfflineManager
import com.example.util.AdhanAlarmScheduler
import com.example.util.AdhanAudioData
import com.example.util.AdhanService
import com.example.util.PrayerCalculator
import com.example.data.model.CurrentPrayerStatus
import com.example.data.model.PrayerTimesMap
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class NavTab(val title: String) {
    PRAYER("Salat"),
    QURAN("Qur'an"),
    TASBIH("Tasbih"),
    CALENDAR("Calendário"),
    SETTINGS("Ajustes")
}

enum class GeneralSubScreen {
    HUB,
    QURAN,
    TASBIH,
    EVENTS,
    TAFSIR,
    QIBLA,
    ASMA_UL_HUSNA,
    ISLAMIC_NAMES,
    MOON_CALENDAR,
    SETTINGS
}

enum class QuranViewMode {
    SURAHS,
    JUZ,
    OFFLINE
}

data class DhikrPreset(
    val title: String,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val defaultTarget: Int = 33
)

data class IslamicUiState(
    val selectedTab: NavTab = NavTab.PRAYER,
    val generalSubScreen: GeneralSubScreen = GeneralSubScreen.HUB,
    val selectedCity: CityLocation = CityLocation("São Paulo", "Brasil", -23.5505, -46.6333, "America/Sao_Paulo"),
    val calculationMethod: String = "MuslimWorldLeague",
    val madhab: String = "Shafi",
    val customPrayerOverrides: Map<String, String> = emptyMap(),

    // Theme, Language & App Settings
    val isDarkMode: Boolean = false,
    val selectedLanguage: AppLanguage = AppLanguage.PORTUGUESE,
    val isAdhanEnabled: Boolean = true,
    val adhanAdvanceMinutes: Int = 0, // 0 (exact time), 5, 10, 15, 30 min before
    val adhanSound: String = "adhan1",
    
    // Prayer
    val prayerTimes: PrayerTimesData? = null,
    val isPrayerLoading: Boolean = false,
    
    // Duas
    val categories: List<DuaCategory> = emptyList(),
    val selectedCategory: String = "all",
    val duas: List<DuaItem> = emptyList(),
    val duaSearchQuery: String = "",
    val isDuasLoading: Boolean = false,
    val duaTapProgress: Map<Int, Int> = emptyMap(),
    
    // Hadith
    val hadithCollections: List<HadithCollectionInfo> = emptyList(),
    val selectedCollectionKey: String? = null,
    val randomHadith: HadithItem? = null,
    val hadithSearchQuery: String = "",
    val searchResults: List<HadithItem> = emptyList(),
    val browseHadiths: List<HadithItem> = emptyList(),
    val browsePage: Int = 1,
    val isHadithLoading: Boolean = false,
    val isBrowsingCollection: Boolean = false,
    
    // Events & Hijri
    val todayHijri: TodayHijriData? = null,
    val islamicEvents: IslamicEventsData? = null,
    val isEventsLoading: Boolean = false,
    
    // Tasbih
    val selectedDhikrIndex: Int = 0,
    val tasbihCount: Int = 0,
    val tasbihTarget: Int = 33,
    val sessionTotalCount: Int = 0,

    // Quran
    val quranSurahs: List<SurahMeta> = emptyList(),
    val quranSearchQuery: String = "",
    val quranViewMode: QuranViewMode = QuranViewMode.SURAHS,
    val selectedSurahNumber: Int? = null,
    val selectedSurahDetail: QuranSurahDetailData? = null,
    val selectedReciterId: Int = 1,
    val selectedJuzNumber: Int? = null,
    val selectedJuzData: QuranJuzData? = null,
    val selectedMutashabihat: List<MutashabihVerseItem> = emptyList(),
    val isQuranLoading: Boolean = false,
    val isMutashabihatLoading: Boolean = false,
    val showMutashabihatDialogForAyah: MutashabihVerseItem? = null,
    val showReciterDialog: Boolean = false,

    // Tafsir
    val tafsirSources: List<TafsirSourceItem> = emptyList(),
    val selectedTafsirKey: String = "ibn_kathir",
    val selectedTafsirSurah: Int = 1,
    val selectedTafsirAyah: Int = 1,
    val currentAyahTafsir: TafsirDetailItem? = null,
    val currentSurahTafsir: TafsirSurahData? = null,
    val isTafsirLoading: Boolean = false,

    // Qibla
    val qiblaData: QiblaData? = null,
    val compassHeading: Float = 0f,
    val isQiblaLoading: Boolean = false,

    // 99 Names of Allah (Asma-ul-Husna)
    val asmaUlHusna: AsmaUlHusnaData? = null,
    val asmaSearchQuery: String = "",
    val selectedAsmaName: AsmaNameItem? = null,
    val isAsmaLoading: Boolean = false,

    // Islamic Names Dictionary
    val islamicNames: List<IslamicNameItem> = emptyList(),
    val selectedGenderFilter: String? = null,
    val namesSearchQuery: String = "",
    val randomIslamicName: IslamicNameItem? = null,
    val isNamesLoading: Boolean = false,

    // Moon Sighting & Phases
    val moonSighting: MoonSightingData? = null,
    val moonPhases: List<NewMoonItem> = emptyList(),
    val isMoonLoading: Boolean = false,
    
    // UI Dialogs
    val showCityDialog: Boolean = false,
    val showFavoritesDialog: Boolean = false,
    val showMethodDialog: Boolean = false,
    val showDuaDetailDialog: DuaItem? = null,
    val showHadithDetailDialog: HadithItem? = null
)

class IslamicViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = IslamicRepository(database, application)
    val audioPlayer = AudioPlayerManager(application)

    val popularCities = repository.popularCities
    val popularReciters = QuranDataStore.popularReciters

    val dhikrPresets = listOf(
        DhikrPreset("SubhanAllah", "سُبْحَانَ اللَّهِ", "SubhanAllah", "Glória a Allah", 33),
        DhikrPreset("Alhamdulillah", "الْحَمْدُ لِلَّهِ", "Alhamdulillah", "Louvado seja Allah", 33),
        DhikrPreset("Allahu Akbar", "اللَّهُ أَكْبَرُ", "Allahu Akbar", "Allah é o Maior", 33),
        DhikrPreset("Astaghfirullah", "أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah", "Peço perdão a Allah", 100),
        DhikrPreset("La ilaha illallah", "لَا إِلَهَ إِلَّا اللَّهُ", "La ilaha illallah", "Não há divindade exceto Allah", 100),
        DhikrPreset("Salawat", "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", "Allahumma salli 'ala Muhammad", "Bênçãos sobre o Profeta", 100),
        DhikrPreset("SubhanAllahi wa bihamdih", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "SubhanAllahi wa bihamdih", "Glória a Allah e com Seu louvor", 100),
        DhikrPreset("Hasbunallahu wa ni'mal-wakil", "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ", "Hasbunallahu wa ni'mal-wakil", "Allah nos basta e é o melhor Protetor", 33),
        DhikrPreset("La hawla wa la quwwata", "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "La hawla wa la quwwata illa billah", "Não há força nem poder senão com Allah", 33)
    )

    private val _uiState = MutableStateFlow(IslamicUiState())
    val uiState: StateFlow<IslamicUiState> = _uiState.asStateFlow()

    val favoriteDuas: StateFlow<List<FavoriteDuaEntity>> = repository.favoriteDuas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteHadiths: StateFlow<List<FavoriteHadithEntity>> = repository.favoriteHadiths
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasbihHistory: StateFlow<List<TasbihEntity>> = repository.tasbihHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playbackState: StateFlow<PlaybackState> = audioPlayer.playbackState
    val currentTrack: StateFlow<AudioTrackInfo?> = audioPlayer.currentTrack

    private val _quranDownloads = MutableStateFlow<List<QuranDownload>>(emptyList())
    val quranDownloads: StateFlow<List<QuranDownload>> = _quranDownloads.asStateFlow()
    private var downloadWatcher: Job? = null

    init {
        loadSavedPreferences()
        loadInitialData()
        autoDetectUserLocation()
        refreshDownloads()
        AdhanOfflineManager.prefetchSelectedAndAllAdhans(getApplication())
        viewModelScope.launch {
            while (true) {
                delay(30_000)
                refreshPrayerTimes()
            }
        }
    }

    private fun loadSavedPreferences() {
        try {
            val prefs = getApplication<Application>().getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE)
            val isDark = prefs.getBoolean("is_dark_mode", false)
            val langStr = prefs.getString("app_language", AppLanguage.PORTUGUESE.name) ?: AppLanguage.PORTUGUESE.name
            val lang = try { AppLanguage.valueOf(langStr) } catch (_: Exception) { AppLanguage.PORTUGUESE }
            val isAdhan = prefs.getBoolean("is_adhan_enabled", true)
            val advanceMins = prefs.getInt("adhan_advance_minutes", 0)
            val adhanSoundKey = prefs.getString("adhan_sound", "adhan1") ?: "adhan1"

            _uiState.update {
                it.copy(
                    isDarkMode = isDark,
                    selectedLanguage = lang,
                    isAdhanEnabled = isAdhan,
                    adhanAdvanceMinutes = advanceMins,
                    adhanSound = adhanSoundKey,
                    selectedCity = savedCity(prefs) ?: LocationHelper.fromTimezone(),
                    calculationMethod = prefs.getString("calc_method", null) ?: it.calculationMethod,
                    madhab = prefs.getString("madhab", null) ?: it.madhab,
                    customPrayerOverrides = PrayerCalculator.KEYS.mapNotNull { key ->
                        prefs.getString("override_$key", null)?.let { time -> key to time }
                    }.toMap()
                )
            }
        } catch (_: Exception) {}
    }

    private fun prefs() =
        getApplication<Application>().getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE)

    private fun savedCity(prefs: android.content.SharedPreferences): CityLocation? {
        val lat = prefs.getString("loc_lat", null)?.toDoubleOrNull() ?: return null
        val lng = prefs.getString("loc_lng", null)?.toDoubleOrNull() ?: return null
        return CityLocation(
            prefs.getString("loc_name", "") ?: "",
            prefs.getString("loc_country", "") ?: "",
            lat, lng,
            // Localização automática segue sempre o fuso do telefone
            prefs.getString("loc_tz", null)?.takeIf { prefs.getBoolean("loc_manual", false) }
                ?: TimeZone.getDefault().id
        )
    }

    /** Volta a detetar a localização, a não ser que o utilizador tenha escolhido uma cidade. */
    fun autoDetectUserLocation() {
        if (prefs().getBoolean("loc_manual", false)) return
        viewModelScope.launch {
            try {
                val detected = LocationHelper.detectFromDevice(getApplication())
                    ?: savedCity(prefs())
                    ?: LocationHelper.fromTimezone()
                _uiState.update { it.copy(selectedCity = detected) }
                fetchPrayerTimes()
            } catch (e: Exception) {
                android.util.Log.w("IslamicViewModel", "Localização indisponível", e)
            }
        }
    }

    private fun loadInitialData() {
        fetchPrayerTimes()
        fetchDuasData()
        fetchHadithData()
        fetchHijriAndEvents()
        fetchQuranSurahs()
    }

    // --- NAVIGATION & DIALOGS ---
    fun selectTab(tab: NavTab) {
        _uiState.update { 
            it.copy(selectedTab = tab) 
        }
    }

    fun showCityPicker(show: Boolean) {
        _uiState.update { it.copy(showCityDialog = show) }
    }

    fun showFavoritesDialog(show: Boolean) {
        _uiState.update { it.copy(showFavoritesDialog = show) }
    }

    fun showMethodDialog(show: Boolean) {
        _uiState.update { it.copy(showMethodDialog = show) }
    }

    fun showDuaDetail(dua: DuaItem?) {
        _uiState.update { it.copy(showDuaDetailDialog = dua) }
    }

    fun showHadithDetail(hadith: HadithItem?) {
        _uiState.update { it.copy(showHadithDetailDialog = hadith) }
    }

    // --- PRAYER TIMES ---
    fun selectCity(city: CityLocation) {
        _uiState.update { it.copy(selectedCity = city, showCityDialog = false) }
        prefs().edit().putBoolean("loc_manual", true).apply()
        fetchPrayerTimes()
    }

    fun selectCalculationMethod(method: String, madhab: String) {
        _uiState.update { it.copy(calculationMethod = method, madhab = madhab, showMethodDialog = false) }
        prefs().edit().putString("calc_method", method).putString("madhab", madhab).apply()
        fetchPrayerTimes()
    }

    fun updateCustomPrayerTime(prayerKey: String, newTime: String) {
        val key = prayerKey.lowercase()
        val time = PrayerCalculator.parse(newTime)?.let { PrayerCalculator.format(it) }
        _uiState.update {
            val overrides = it.customPrayerOverrides.toMutableMap()
            // Texto vazio ou inválido volta à hora calculada
            if (time == null) overrides.remove(key) else overrides[key] = time
            it.copy(customPrayerOverrides = overrides)
        }
        prefs().edit().apply {
            if (time == null) remove("override_$key") else putString("override_$key", time)
        }.apply()
        fetchPrayerTimes()
    }

    fun rescheduleAdhanAlarms() {
        AdhanAlarmScheduler.scheduleAlarms(getApplication())
    }

    fun fetchPrayerTimes() {
        refreshPrayerTimes()
        val city = _uiState.value.selectedCity
        prefs().edit()
            .putString("loc_name", city.name)
            .putString("loc_country", city.country)
            .putString("loc_lat", city.latitude.toString())
            .putString("loc_lng", city.longitude.toString())
            .putString("loc_tz", city.timezone)
            .apply()
        rescheduleAdhanAlarms()
    }

    /** Calcula as horas de hoje e a contagem para a próxima salah. */
    private fun refreshPrayerTimes() {
        val state = _uiState.value
        val city = state.selectedCity
        val tz = TimeZone.getTimeZone(city.timezone)
        val now = System.currentTimeMillis()
        val today = Calendar.getInstance(tz)
        val times = PrayerCalculator.minutesFor(
            today.get(Calendar.YEAR), today.get(Calendar.MONTH) + 1, today.get(Calendar.DAY_OF_MONTH),
            city.latitude, city.longitude, tz, state.calculationMethod, state.madhab
        ).mapValues { PrayerCalculator.format(it.value) }

        val next = PrayerCalculator.SALAH.mapNotNull { key ->
            PrayerCalculator.nextOccurrence(
                key, now, city.latitude, city.longitude, tz,
                state.calculationMethod, state.madhab, state.customPrayerOverrides
            )?.let { key to it }
        }.minByOrNull { it.second }
        val minutesLeft = next?.let { ((it.second - now + 59_999) / 60_000).toInt() }

        _uiState.update {
            it.copy(
                isPrayerLoading = false,
                prayerTimes = PrayerTimesData(
                    prayer_times = PrayerTimesMap(
                        imsak = times["imsak"], fajr = times["fajr"], sunrise = times["sunrise"],
                        dhuhr = times["dhuhr"], asr = times["asr"], maghrib = times["maghrib"],
                        isha = times["isha"]
                    ),
                    current_status = CurrentPrayerStatus(
                        next_prayer = next?.first,
                        time_until_next = minutesLeft?.let { m -> "${m / 60}h ${m % 60}min" }
                    )
                )
            )
        }
    }

    // --- DUAS ---
    fun selectDuaCategory(categoryId: String) {
        _uiState.update { it.copy(selectedCategory = categoryId) }
    }

    fun updateDuaSearchQuery(query: String) {
        _uiState.update { it.copy(duaSearchQuery = query) }
    }

    fun incrementDuaCount(duaId: Int, targetRepeat: Int) {
        val current = _uiState.value.duaTapProgress[duaId] ?: 0
        val next = (current + 1)
        _uiState.update {
            val map = it.duaTapProgress.toMutableMap()
            map[duaId] = if (next > targetRepeat) 1 else next
            it.copy(duaTapProgress = map)
        }
        triggerHapticFeedback()
    }

    fun resetDuaCount(duaId: Int) {
        _uiState.update {
            val map = it.duaTapProgress.toMutableMap()
            map[duaId] = 0
            it.copy(duaTapProgress = map)
        }
    }

    fun toggleFavoriteDua(dua: DuaItem, isFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavoriteDua(dua, isFavorite)
        }
    }

    private fun fetchDuasData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isDuasLoading = true) }
            val cats = repository.getDuasCategories()
            val list = repository.getDuas()
            _uiState.update {
                it.copy(
                    categories = cats,
                    duas = list,
                    isDuasLoading = false
                )
            }
        }
    }

    // --- HADITH ---
    fun fetchHadithData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isHadithLoading = true) }
            val collections = repository.getHadithCollections()
            val random = repository.getRandomHadith()
            _uiState.update {
                it.copy(
                    hadithCollections = collections,
                    randomHadith = random,
                    isHadithLoading = false
                )
            }
        }
    }

    fun refreshRandomHadith(collection: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isHadithLoading = true) }
            val random = repository.getRandomHadith(collection)
            _uiState.update { it.copy(randomHadith = random, isHadithLoading = false) }
        }
    }

    fun updateHadithSearchQuery(query: String) {
        _uiState.update { it.copy(hadithSearchQuery = query) }
    }

    fun searchHadiths(collection: String? = null) {
        val q = _uiState.value.hadithSearchQuery.trim()
        if (q.isEmpty()) return
        val numMatch = Regex("""\d+""").find(q)?.value
        val targetColl = collection ?: _uiState.value.selectedCollectionKey ?: "bukhari"
        viewModelScope.launch {
            _uiState.update { it.copy(isHadithLoading = true) }
            val results = mutableListOf<HadithItem>()
            if (numMatch != null) {
                val directHadith = repository.getSpecificHadith(targetColl, numMatch)
                if (directHadith != null) {
                    results.add(directHadith)
                }
            }
            val searchList = repository.searchHadith(q, collection)
            for (item in searchList) {
                if (results.none { it.id == item.id || (it.hadithnumber != null && it.hadithnumber == item.hadithnumber && it.collection == item.collection) }) {
                    results.add(item)
                }
            }
            _uiState.update {
                it.copy(
                    searchResults = results,
                    isHadithLoading = false,
                    isBrowsingCollection = false
                )
            }
        }
    }

    fun openHadithCollection(collectionKey: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedCollectionKey = collectionKey,
                    isHadithLoading = true,
                    isBrowsingCollection = true,
                    browsePage = 1
                )
            }
            val list = repository.browseHadithCollection(collectionKey, page = 1)
            _uiState.update {
                it.copy(
                    browseHadiths = list,
                    isHadithLoading = false
                )
            }
        }
    }

    fun loadMoreBrowseHadiths() {
        val collection = _uiState.value.selectedCollectionKey ?: return
        val nextPage = _uiState.value.browsePage + 1
        viewModelScope.launch {
            val more = repository.browseHadithCollection(collection, page = nextPage)
            if (more.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        browseHadiths = it.browseHadiths + more,
                        browsePage = nextPage
                    )
                }
            }
        }
    }

    fun closeBrowseCollection() {
        _uiState.update { it.copy(isBrowsingCollection = false, selectedCollectionKey = null) }
    }

    fun toggleFavoriteHadith(hadith: HadithItem, isFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavoriteHadith(hadith, isFavorite)
        }
    }

    // --- HIJRI & EVENTS ---
    private fun fetchHijriAndEvents() {
        viewModelScope.launch {
            _uiState.update { it.copy(isEventsLoading = true) }
            val today = repository.getTodayHijri()
            val events = repository.getIslamicEvents()
            _uiState.update {
                it.copy(
                    todayHijri = today,
                    islamicEvents = events,
                    isEventsLoading = false
                )
            }
        }
    }

    // --- TASBIH ---
    fun selectDhikrPreset(index: Int) {
        if (index in dhikrPresets.indices) {
            val preset = dhikrPresets[index]
            _uiState.update {
                it.copy(
                    selectedDhikrIndex = index,
                    tasbihCount = 0,
                    tasbihTarget = preset.defaultTarget
                )
            }
        }
    }

    fun setTasbihTarget(target: Int) {
        _uiState.update { it.copy(tasbihTarget = target) }
    }

    fun incrementTasbih() {
        val state = _uiState.value
        val newCount = state.tasbihCount + 1
        val newTotal = state.sessionTotalCount + 1

        if (state.tasbihTarget > 0 && newCount >= state.tasbihTarget) {
            triggerTargetReachedHaptic()
            // Auto save record upon completing cycle
            val preset = dhikrPresets[state.selectedDhikrIndex]
            viewModelScope.launch {
                repository.saveTasbihRecord(
                    title = preset.title,
                    arabic = preset.arabic,
                    count = newCount,
                    target = state.tasbihTarget
                )
            }
            _uiState.update {
                it.copy(
                    tasbihCount = 0,
                    sessionTotalCount = newTotal
                )
            }
        } else {
            triggerHapticFeedback()
            _uiState.update {
                it.copy(
                    tasbihCount = newCount,
                    sessionTotalCount = newTotal
                )
            }
        }
    }

    fun resetTasbih() {
        val state = _uiState.value
        if (state.tasbihCount > 0) {
            val preset = dhikrPresets[state.selectedDhikrIndex]
            viewModelScope.launch {
                repository.saveTasbihRecord(
                    title = preset.title,
                    arabic = preset.arabic,
                    count = state.tasbihCount,
                    target = state.tasbihTarget
                )
            }
        }
        _uiState.update { it.copy(tasbihCount = 0) }
    }

    fun deleteTasbihRecord(id: Int) {
        viewModelScope.launch {
            repository.deleteTasbihRecord(id)
        }
    }

    fun clearAllTasbihHistory() {
        viewModelScope.launch {
            repository.clearTasbihRecords()
        }
    }

    // --- QURAN ---
    fun fetchQuranSurahs() {
        viewModelScope.launch {
            _uiState.update { it.copy(isQuranLoading = true) }
            val list = repository.getQuranSurahs()
            _uiState.update {
                it.copy(
                    quranSurahs = list,
                    isQuranLoading = false
                )
            }
        }
    }

    fun updateQuranSearchQuery(query: String) {
        _uiState.update { it.copy(quranSearchQuery = query) }
    }

    fun setQuranViewMode(mode: QuranViewMode) {
        _uiState.update { it.copy(quranViewMode = mode) }
    }

    fun openSurah(surahNumber: Int) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedSurahNumber = surahNumber,
                    isQuranLoading = true
                )
            }
            val detail = repository.getQuranSurahDetail(surahNumber, _uiState.value.selectedReciterId)
            _uiState.update {
                it.copy(
                    selectedSurahDetail = detail,
                    isQuranLoading = false
                )
            }
            fetchMutashabihat(surahNumber)
        }
    }

    fun closeSurah() {
        _uiState.update {
            it.copy(
                selectedSurahNumber = null,
                selectedSurahDetail = null,
                selectedMutashabihat = emptyList()
            )
        }
    }

    fun openJuz(juzNumber: Int) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedJuzNumber = juzNumber,
                    isQuranLoading = true
                )
            }
            val data = repository.getQuranJuz(juzNumber)
            _uiState.update {
                it.copy(
                    selectedJuzData = data,
                    isQuranLoading = false
                )
            }
        }
    }

    fun closeJuz() {
        _uiState.update { it.copy(selectedJuzNumber = null, selectedJuzData = null) }
    }

    fun selectQuranReciter(reciterId: Int) {
        _uiState.update { it.copy(selectedReciterId = reciterId, showReciterDialog = false) }
        val surahNum = _uiState.value.selectedSurahNumber
        if (surahNum != null) {
            openSurah(surahNum)
        }
    }

    fun showReciterPicker(show: Boolean) {
        _uiState.update { it.copy(showReciterDialog = show) }
    }

    fun fetchMutashabihat(surahNumber: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutashabihatLoading = true) }
            val list = repository.getQuranMutashabihat(surahNumber)
            _uiState.update {
                it.copy(
                    selectedMutashabihat = list,
                    isMutashabihatLoading = false
                )
            }
        }
    }

    fun showMutashabihatDialog(item: MutashabihVerseItem?) {
        _uiState.update { it.copy(showMutashabihatDialogForAyah = item) }
    }

    // ==========================================
    // SETTINGS & ADHAN
    // ==========================================

    fun toggleDarkMode() {
        val newMode = !_uiState.value.isDarkMode
        setDarkMode(newMode)
    }

    fun setDarkMode(enabled: Boolean) {
        _uiState.update { it.copy(isDarkMode = enabled) }
        val prefs = getApplication<Application>().getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("is_dark_mode", enabled).apply()
    }

    fun setAdhanEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isAdhanEnabled = enabled) }
        val prefs = getApplication<Application>().getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("is_adhan_enabled", enabled).apply()
        rescheduleAdhanAlarms()
        com.example.util.KeepAliveService.refresh(getApplication())
    }

    fun setAdhanAdvanceMinutes(minutes: Int) {
        _uiState.update { it.copy(adhanAdvanceMinutes = minutes) }
        val prefs = getApplication<Application>().getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE)
        prefs.edit().putInt("adhan_advance_minutes", minutes).apply()
        AdhanAlarmScheduler.applyAdvance(getApplication())?.let {
            Toast.makeText(getApplication(), it, Toast.LENGTH_LONG).show()
        }
    }

    fun setAdhanSound(soundKey: String) {
        _uiState.update { it.copy(adhanSound = soundKey) }
        val prefs = getApplication<Application>().getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("adhan_sound", soundKey).apply()
        viewModelScope.launch {
            AdhanOfflineManager.downloadAdhan(getApplication(), AdhanAudioData.getOptionById(soundKey))
        }
    }

    fun setAppLanguage(lang: AppLanguage) {
        _uiState.update { it.copy(selectedLanguage = lang) }
        val prefs = getApplication<Application>().getSharedPreferences("ummah_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("app_language", lang.name).apply()
    }

    fun playAdhanTestSound() {
        val soundKey = _uiState.value.adhanSound
        val adhanInfo = AdhanAudioData.getOptionById(soundKey)
        playAudio(
            url = adhanInfo.audioUrl,
            title = "Adhan - ${adhanInfo.name}",
            subtitle = adhanInfo.origin,
            id = "adhan_demo"
        )
    }

    fun triggerTestAdhanNotificationAndAudio(prayerKey: String = "dhuhr") {
        val times = _uiState.value.prayerTimes?.prayer_times
        val time = when (prayerKey.lowercase()) {
            "fajr" -> times?.fajr
            "asr" -> times?.asr
            "maghrib" -> times?.maghrib
            "isha" -> times?.isha
            else -> times?.dhuhr
        }
        AdhanService.start(getApplication(), prayerKey.lowercase(), time ?: "")
    }

    fun downloadAllAdhansOffline() {
        AdhanOfflineManager.prefetchSelectedAndAllAdhans(getApplication())
    }

    // ==========================================
    // TAFSIR METHODS
    // ==========================================

    fun fetchTafsirSources() {
        viewModelScope.launch {
            val sources = repository.getTafsirSources()
            _uiState.update { it.copy(tafsirSources = sources) }
        }
    }

    fun selectTafsirKey(key: String) {
        _uiState.update { it.copy(selectedTafsirKey = key) }
        val state = _uiState.value
        loadTafsirForAyah(state.selectedTafsirSurah, state.selectedTafsirAyah)
    }

    fun loadTafsirForAyah(surah: Int, ayah: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTafsirLoading = true, selectedTafsirSurah = surah, selectedTafsirAyah = ayah) }
            val tafsirDetail = repository.getTafsirAyah(_uiState.value.selectedTafsirKey, surah, ayah)
            _uiState.update {
                it.copy(
                    currentAyahTafsir = tafsirDetail,
                    isTafsirLoading = false
                )
            }
        }
    }

    fun loadTafsirForSurah(surah: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTafsirLoading = true, selectedTafsirSurah = surah) }
            val surahTafsir = repository.getTafsirSurah(_uiState.value.selectedTafsirKey, surah)
            _uiState.update {
                it.copy(
                    currentSurahTafsir = surahTafsir,
                    isTafsirLoading = false
                )
            }
        }
    }

    // ==========================================
    // QIBLA METHODS
    // ==========================================

    fun fetchQibla() {
        viewModelScope.launch {
            _uiState.update { it.copy(isQiblaLoading = true) }
            val city = _uiState.value.selectedCity
            val qibla = repository.getQibla(city.latitude, city.longitude)
            _uiState.update {
                it.copy(
                    qiblaData = qibla,
                    isQiblaLoading = false
                )
            }
        }
    }

    fun updateCompassHeading(heading: Float) {
        _uiState.update { it.copy(compassHeading = heading) }
    }

    // ==========================================
    // 99 NAMES OF ALLAH (ASMA-UL-HUSNA)
    // ==========================================

    fun fetchAsmaUlHusna() {
        viewModelScope.launch {
            _uiState.update { it.copy(isAsmaLoading = true) }
            val data = repository.getAsmaUlHusna()
            _uiState.update {
                it.copy(
                    asmaUlHusna = data,
                    isAsmaLoading = false
                )
            }
        }
    }

    fun updateAsmaSearchQuery(query: String) {
        _uiState.update { it.copy(asmaSearchQuery = query) }
    }

    fun selectAsmaName(name: AsmaNameItem?) {
        _uiState.update { it.copy(selectedAsmaName = name) }
    }

    // ==========================================
    // ISLAMIC NAMES
    // ==========================================

    fun fetchIslamicNames(gender: String? = _uiState.value.selectedGenderFilter, origin: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isNamesLoading = true) }
            val data = repository.getIslamicNames(gender = gender, origin = origin)
            _uiState.update {
                it.copy(
                    islamicNames = data.names,
                    isNamesLoading = false
                )
            }
        }
    }

    fun updateNamesSearchQuery(query: String) {
        _uiState.update { it.copy(namesSearchQuery = query) }
    }

    fun setGenderFilter(gender: String?) {
        _uiState.update { it.copy(selectedGenderFilter = gender) }
        fetchIslamicNames(gender = gender)
    }

    fun fetchRandomIslamicName() {
        viewModelScope.launch {
            val name = repository.getRandomIslamicName(_uiState.value.selectedGenderFilter)
            _uiState.update { it.copy(randomIslamicName = name) }
        }
    }

    // ==========================================
    // MOON SIGHTING & LUNAR PHASES
    // ==========================================

    fun fetchMoonData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isMoonLoading = true) }
            val moon = repository.getMoonSighting()
            val phases = repository.getMoonPhases(12)
            _uiState.update {
                it.copy(
                    moonSighting = moon,
                    moonPhases = phases,
                    isMoonLoading = false
                )
            }
        }
    }

    // --- AUDIO CONTROLS ---
    fun playAudio(url: String, title: String, subtitle: String = "", id: String = "") {
        audioPlayer.play(AudioTrackInfo(url, title, subtitle, id))
    }

    fun pauseAudio() {
        audioPlayer.pause()
    }

    fun resumeAudio() {
        audioPlayer.resume()
    }

    fun stopAudio() {
        audioPlayer.stop()
    }

    // --- SURAHS OFFLINE ---
    /** Atualiza a lista e continua a acompanhar enquanto houver downloads a decorrer. */
    fun refreshDownloads() {
        if (downloadWatcher?.isActive == true) return
        downloadWatcher = viewModelScope.launch {
            do {
                val list = withContext(Dispatchers.IO) { QuranDownloads.list(getApplication()) }
                _quranDownloads.value = list
                val pending = list.any { !it.ready }
                if (pending) delay(1_000)
            } while (pending)
        }
    }

    fun downloadSurah(url: String, reciterId: Int, surah: Int, title: String) {
        val started = QuranDownloads.start(getApplication(), url, reciterId, surah, title)
        Toast.makeText(
            getApplication(),
            if (started) "Download iniciado: $title" else "Não foi possível iniciar o download",
            Toast.LENGTH_SHORT
        ).show()
        downloadWatcher?.cancel()
        refreshDownloads()
    }

    fun deleteSurahDownload(reciterId: Int, surah: Int) {
        audioPlayer.stop()
        QuranDownloads.delete(getApplication(), reciterId, surah)
        downloadWatcher?.cancel()
        refreshDownloads()
    }

    /** Toca o ficheiro guardado, se existir; senão toca pela internet. */
    fun playSurah(url: String, reciterId: Int, surah: Int, title: String, subtitle: String) {
        val source = QuranDownloads.localPath(getApplication(), reciterId, surah) ?: url
        playAudio(source, title, subtitle, "surah_${surah}_$reciterId")
    }

    /** Abre uma surah descarregada com o mesmo recitador do ficheiro. */
    fun openDownloadedSurah(reciterId: Int, surah: Int) {
        _uiState.update { it.copy(selectedReciterId = reciterId) }
        openSurah(surah)
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.stop()
    }

    private fun triggerHapticFeedback() {
        try {
            val context = getApplication<Application>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(25)
                }
            }
        } catch (_: Exception) {}
    }

    /**
     * Vibração forte e longa no fim do ciclo, para se sentir sem olhar para o ecrã.
     * É marcada como "alarme" para não ser silenciada quando a vibração ao toque está desligada.
     */
    private fun triggerTargetReachedHaptic() {
        try {
            val context = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val pattern = longArrayOf(0, 500, 150, 500, 150, 700)
            val alarm = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                vibrator.vibrate(
                    VibrationEffect.createWaveform(pattern, -1),
                    VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM)
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                @Suppress("DEPRECATION")
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1), alarm)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1, alarm)
            }
        } catch (e: Exception) {
            android.util.Log.w("IslamicViewModel", "Vibração indisponível", e)
        }
    }
}
