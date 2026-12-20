package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackState
import com.example.audio.SurahAudioPlayer
import com.example.data.AudioPreferences
import com.example.data.AudioPreferencesRepository
import com.example.data.CuratedContent
import com.example.data.DailyAyah
import com.example.data.DailyHadith
import com.example.data.ExtendedHadithRepository
import com.example.data.HadithBookMeta
import com.example.data.HadithBooksCatalog
import com.example.data.HadithChapterMeta
import com.example.data.HadithGrade
import com.example.data.HadithItem
import com.example.data.KutubArbaahRepository
import com.example.data.QuranAudioRepository
import com.example.data.QuranReciter
import com.example.data.QuranReciterCatalog
import com.example.data.QuranRepository
import com.example.data.QuranVerse
import com.example.data.SihahSittahRepository
import com.example.data.SurahCatalog
import com.example.data.SurahDownloadState
import com.example.data.SurahMeta
import com.example.data.TranslationLanguage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SurahReaderContentState {
    data object Loading : SurahReaderContentState
    data class Success(val verses: List<QuranVerse>) : SurahReaderContentState
    data class Error(val message: String) : SurahReaderContentState
}

sealed interface HadithChapterContentState {
    data object Loading : HadithChapterContentState
    data class Success(val hadiths: List<HadithItem>) : HadithChapterContentState
    data class Error(val message: String) : HadithChapterContentState
}

data class HomeUiState(
    val hijriDate: String = CuratedContent.getCurrentHijriDateString(),
    val dailyAyah: DailyAyah = CuratedContent.getTodayAyah(),
    val dailyHadith: DailyHadith = CuratedContent.getTodayHadith()
)

data class SurahReaderUiState(
    val surah: SurahMeta = SurahCatalog.getSurah(1),
    val contentState: SurahReaderContentState = SurahReaderContentState.Loading,
    val selectedLanguage: TranslationLanguage = CuratedContent.translationLanguages.first(),
    val currentPage: Int = 1,
    val versesPerPage: Int = 25,
    val pendingJumpAyah: Int? = null
)

data class HadithBookReaderUiState(
    val book: HadithBookMeta = HadithBooksCatalog.allBooks.first(),
    val chapter: HadithChapterMeta = HadithBooksCatalog.allBooks.first().chapters.first(),
    val contentState: HadithChapterContentState = HadithChapterContentState.Loading,
    val currentPage: Int = 1,
    val hadithsPerPage: Int = 25,
    val selectedGradeFilter: HadithGrade? = null,
    val pendingJumpHadithId: Int? = null,
    val pendingJumpHadithNumber: Int? = null
)

class NoorViewModel(application: Application) : AndroidViewModel(application) {

    private val audioRepository = QuranAudioRepository(application)
    private val audioPrefsRepository = AudioPreferencesRepository(application)

    val audioPreferences: StateFlow<AudioPreferences> = audioPrefsRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AudioPreferences()
        )

    private val audioPlayer: SurahAudioPlayer = SurahAudioPlayer(
        context = application,
        scope = viewModelScope,
        onSurahEnded = { finishedSurah ->
            handleSurahEnded(finishedSurah)
        }
    )

    val audioState: StateFlow<AudioPlaybackState> = audioPlayer.state
    val downloadStates: StateFlow<Map<Pair<Int, Int>, SurahDownloadState>> =
        audioRepository.downloadStates

    private var loadAudioJob: Job? = null
    private var isSurahReaderVisible: Boolean = false

    private val _showSavedSurahsOnly = MutableStateFlow(false)
    val showSavedSurahsOnly: StateFlow<Boolean> = _showSavedSurahsOnly.asStateFlow()

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    val surahs: List<SurahMeta> = SurahCatalog.allSurahs
    val hadithBooks: List<HadithBookMeta> = HadithBooksCatalog.allBooks
    val languages: List<TranslationLanguage> = CuratedContent.translationLanguages
    val reciters: List<QuranReciter> = QuranReciterCatalog.allReciters

    private val _readerState = MutableStateFlow(SurahReaderUiState())
    val readerState: StateFlow<SurahReaderUiState> = _readerState.asStateFlow()

    private val _hadithBookReaderState = MutableStateFlow(HadithBookReaderUiState())
    val hadithBookReaderState: StateFlow<HadithBookReaderUiState> = _hadithBookReaderState.asStateFlow()

    init {
        viewModelScope.launch {
            audioPrefsRepository.preferences.collect { prefs ->
                audioPlayer.setPlaybackSpeed(prefs.playbackSpeed)
            }
        }
    }

    fun openSurah(surahNumber: Int, targetAyah: Int? = null) {
        val meta = SurahCatalog.getSurah(surahNumber)
        isSurahReaderVisible = true
        val clampedAyah = targetAyah?.coerceIn(1, meta.ayahCount)
        val perPage = _readerState.value.versesPerPage
        val targetPage = clampedAyah?.let { ((it - 1) / perPage) + 1 } ?: 1
        val alreadyViewingSameSurah = _readerState.value.surah.number == surahNumber &&
            _readerState.value.contentState is SurahReaderContentState.Success

        if (!alreadyViewingSameSurah) {
            _readerState.update {
                it.copy(
                    surah = meta,
                    contentState = SurahReaderContentState.Loading,
                    currentPage = targetPage,
                    pendingJumpAyah = clampedAyah
                )
            }
            loadSurahVerses(surahNumber)
        } else {
            val activeSurah = audioState.value.activeSurahNumber
            val activeAyah = audioState.value.activeAyahNumber
            if (clampedAyah != null) {
                _readerState.update {
                    it.copy(
                        currentPage = targetPage,
                        pendingJumpAyah = clampedAyah
                    )
                }
            } else if (activeSurah == surahNumber && activeAyah != null) {
                val activePage = ((activeAyah - 1) / perPage) + 1
                setPage(activePage)
            }
        }

        // Pre-warm audio stream URL and Ayah timestamps for instant playback / Ayah tapping
        val reciter = QuranReciterCatalog.getById(audioPreferences.value.reciterId)
        viewModelScope.launch {
            val result = audioRepository.resolveTrack(reciter, surahNumber)
            val currentAudio = audioState.value
            if (!currentAudio.hasActiveSession) {
                result.getOrNull()?.let { track ->
                    audioPlayer.updateTimestamps(track.timestamps)
                }
            }
        }
    }

    fun clearPendingJumpAyah() {
        _readerState.update { it.copy(pendingJumpAyah = null) }
    }

    fun setSurahListSavedFilter(savedOnly: Boolean) {
        _showSavedSurahsOnly.value = savedOnly
    }

    fun onLeaveSurahReader() {
        isSurahReaderVisible = false
    }

    fun retrySurahLoad() {
        loadSurahVerses(_readerState.value.surah.number)
    }

    private fun loadSurahVerses(surahNumber: Int) {
        viewModelScope.launch {
            _readerState.update { it.copy(contentState = SurahReaderContentState.Loading) }
            val result = QuranRepository.getSurahVerses(getApplication(), surahNumber)
            result.fold(
                onSuccess = { verses ->
                    _readerState.update { current ->
                        if (current.surah.number == surahNumber) {
                            current.copy(contentState = SurahReaderContentState.Success(verses))
                        } else {
                            current
                        }
                    }
                },
                onFailure = { error ->
                    _readerState.update { current ->
                        if (current.surah.number == surahNumber) {
                            current.copy(
                                contentState = SurahReaderContentState.Error(
                                    friendlyOfflineMessage(error)
                                )
                            )
                        } else {
                            current
                        }
                    }
                }
            )
        }
    }

    private fun friendlyOfflineMessage(error: Throwable): String {
        val offline = !com.example.data.NetworkStatus.isInternetAvailable(getApplication()) ||
            error is com.example.data.OfflineUnavailableException ||
            error is java.io.IOException
        return if (offline) {
            "Internet is not available. Please go to your Saved Surahs to read and listen offline."
        } else {
            "Internet connection is unstable right now. Please try again or go to your Saved Surahs."
        }
    }

    fun selectLanguage(language: TranslationLanguage) {
        _readerState.update { it.copy(selectedLanguage = language) }
    }

    fun setPage(page: Int) {
        val content = _readerState.value.contentState
        val totalCount = (content as? SurahReaderContentState.Success)?.verses?.size ?: 0
        val perPage = _readerState.value.versesPerPage
        val totalPages = ((totalCount + perPage - 1) / perPage).coerceAtLeast(1)
        val clamped = page.coerceIn(1, totalPages)
        _readerState.update { it.copy(currentPage = clamped) }
    }

    fun jumpToActiveAyah() {
        val audio = audioState.value
        val activeAyah = audio.activeAyahNumber ?: return
        val viewedSurah = _readerState.value.surah.number
        if (audio.activeSurahNumber != viewedSurah) {
            openSurah(audio.activeSurahNumber)
        }
        val perPage = _readerState.value.versesPerPage
        val targetPage = ((activeAyah - 1) / perPage) + 1
        setPage(targetPage)
    }

    fun togglePlayForSurah(surahNumber: Int) {
        val prefs = audioPreferences.value
        val reciter = QuranReciterCatalog.getById(prefs.reciterId)
        val current = audioPlayer.state.value

        if (current.hasActiveSession &&
            current.activeSurahNumber == surahNumber &&
            current.activeReciterId == reciter.id
        ) {
            audioPlayer.togglePlayPause()
            return
        }

        startSurahPlayback(
            surahNumber = surahNumber,
            reciter = reciter,
            startAyah = null,
            autoPlay = true
        )
    }

    fun toggleMiniPlayerPlayPause() {
        val activeSurah = audioPlayer.state.value.activeSurahNumber
        if (activeSurah > 0) {
            audioPlayer.togglePlayPause()
        }
    }

    fun playFromAyah(surahNumber: Int, ayahNumber: Int) {
        val prefs = audioPreferences.value
        val reciter = QuranReciterCatalog.getById(prefs.reciterId)
        val current = audioPlayer.state.value

        if (current.hasActiveSession &&
            current.activeSurahNumber == surahNumber &&
            current.activeReciterId == reciter.id &&
            current.timestamps.isNotEmpty()
        ) {
            val targetMs = current.timestamps.firstOrNull { it.ayahNumber == ayahNumber }?.fromMs ?: 0L
            audioPlayer.seekTo(targetMs)
            if (!current.isPlaying) {
                audioPlayer.togglePlayPause()
            }
            return
        }

        startSurahPlayback(
            surahNumber = surahNumber,
            reciter = reciter,
            startAyah = ayahNumber,
            autoPlay = true
        )
    }

    fun selectReciter(reciter: QuranReciter) {
        viewModelScope.launch {
            audioPrefsRepository.setReciterId(reciter.id)
        }
        val current = audioPlayer.state.value
        if (current.hasActiveSession && current.activeSurahNumber > 0) {
            startSurahPlayback(
                surahNumber = current.activeSurahNumber,
                reciter = reciter,
                startAyah = current.activeAyahNumber,
                autoPlay = current.isPlaying
            )
        } else {
            val viewedSurah = _readerState.value.surah.number
            viewModelScope.launch {
                audioRepository.resolveTrack(reciter, viewedSurah)
            }
        }
    }

    fun selectPlaybackSpeed(speed: Float) {
        audioPlayer.setPlaybackSpeed(speed)
        viewModelScope.launch {
            audioPrefsRepository.setPlaybackSpeed(speed)
        }
    }

    fun toggleAutoAdvance() {
        val next = !audioPreferences.value.autoAdvanceSurah
        viewModelScope.launch {
            audioPrefsRepository.setAutoAdvanceSurah(next)
        }
    }

    fun toggleDownloadForSurah(surahNumber: Int) {
        val reciter = QuranReciterCatalog.getById(audioPreferences.value.reciterId)
        val key = reciter.id to surahNumber
        when (downloadStates.value[key]) {
            is SurahDownloadState.Downloading -> audioRepository.cancelDownload(reciter.id, surahNumber)
            is SurahDownloadState.Downloaded -> audioRepository.deleteDownload(reciter.id, surahNumber)
            else -> audioRepository.startDownload(reciter, surahNumber, viewModelScope)
        }
    }

    private fun startSurahPlayback(
        surahNumber: Int,
        reciter: QuranReciter,
        startAyah: Int?,
        autoPlay: Boolean
    ) {
        loadAudioJob?.cancel()
        loadAudioJob = viewModelScope.launch {
            audioPlayer.setBuffering(true)
            val trackResult = audioRepository.resolveTrack(reciter, surahNumber)
            trackResult.fold(
                onSuccess = { track ->
                    val startMs = if (startAyah != null) {
                        track.timestamps.firstOrNull { it.ayahNumber == startAyah }?.fromMs ?: 0L
                    } else {
                        0L
                    }
                    audioPlayer.loadAndPlay(
                        track = track,
                        surah = SurahCatalog.getSurah(surahNumber),
                        reciter = reciter,
                        startPositionMs = startMs,
                        speed = audioPreferences.value.playbackSpeed,
                        autoPlay = autoPlay
                    )
                },
                onFailure = { err ->
                    audioPlayer.setLoadingError(
                        friendlyOfflineMessage(err)
                    )
                }
            )
        }
    }

    private fun handleSurahEnded(finishedSurahNumber: Int) {
        if (!audioPreferences.value.autoAdvanceSurah) return
        if (finishedSurahNumber >= 114) return
        val nextSurahNumber = finishedSurahNumber + 1
        val reciter = QuranReciterCatalog.getById(audioPreferences.value.reciterId)

        if (isSurahReaderVisible && _readerState.value.surah.number == finishedSurahNumber) {
            val nextMeta = SurahCatalog.getSurah(nextSurahNumber)
            _readerState.update {
                it.copy(
                    surah = nextMeta,
                    contentState = SurahReaderContentState.Loading,
                    currentPage = 1
                )
            }
            loadSurahVerses(nextSurahNumber)
        }

        startSurahPlayback(
            surahNumber = nextSurahNumber,
            reciter = reciter,
            startAyah = null,
            autoPlay = true
        )
    }

    fun stopAudio() {
        loadAudioJob?.cancel()
        audioPlayer.stop()
    }

    fun rewindAudio() {
        audioPlayer.seekBy(-10_000L)
    }

    fun forwardAudio() {
        audioPlayer.seekBy(10_000L)
    }

    fun seekAudioToFraction(fraction: Float) {
        audioPlayer.seekToFraction(fraction)
    }

    fun openHadithBook(bookId: Int) {
        val book = HadithBooksCatalog.getBook(bookId)
        _hadithBookReaderState.update {
            it.copy(
                book = book,
                chapter = book.chapters.first()
            )
        }
        if (SihahSittahRepository.isSupportedBook(bookId)) {
            viewModelScope.launch {
                val synced = SihahSittahRepository.getSyncedBookMetadata(book)
                _hadithBookReaderState.update { current ->
                    if (current.book.id == bookId) {
                        current.copy(book = synced)
                    } else {
                        current
                    }
                }
            }
        } else if (KutubArbaahRepository.isSupportedBook(bookId)) {
            viewModelScope.launch {
                val synced = KutubArbaahRepository.getSyncedBookMetadata(book)
                _hadithBookReaderState.update { current ->
                    if (current.book.id == bookId) {
                        current.copy(book = synced)
                    } else {
                        current
                    }
                }
            }
        }
    }

    fun openHadithChapter(
        bookId: Int,
        chapterId: Int,
        targetHadithNumber: Int? = null
    ) {
        val book = _hadithBookReaderState.value.book.takeIf { it.id == bookId }
            ?: HadithBooksCatalog.getBook(bookId)
        val chapter = book.chapters.firstOrNull { it.id == chapterId } ?: book.chapters.first()
        val isLiveBook = SihahSittahRepository.isSupportedBook(book.id) ||
            KutubArbaahRepository.isSupportedBook(book.id) ||
            ExtendedHadithRepository.isSupportedBook(book.id)

        _hadithBookReaderState.update {
            it.copy(
                book = book,
                chapter = chapter,
                currentPage = 1,
                selectedGradeFilter = null,
                pendingJumpHadithId = null,
                pendingJumpHadithNumber = targetHadithNumber,
                contentState = if (isLiveBook) {
                    HadithChapterContentState.Loading
                } else {
                    HadithChapterContentState.Success(chapter.hadiths)
                }
            )
        }
        if (isLiveBook) {
            loadLiveHadithChapter(book, chapter, targetHadithNumber)
        } else if (targetHadithNumber != null) {
            applyHadithNumberJump(targetHadithNumber)
        }
    }

    fun retryHadithChapter() {
        val state = _hadithBookReaderState.value
        if (SihahSittahRepository.isSupportedBook(state.book.id) ||
            KutubArbaahRepository.isSupportedBook(state.book.id) ||
            ExtendedHadithRepository.isSupportedBook(state.book.id)
        ) {
            loadLiveHadithChapter(state.book, state.chapter, state.pendingJumpHadithNumber)
        }
    }

    fun setHadithGradeFilter(grade: HadithGrade?) {
        _hadithBookReaderState.update {
            it.copy(
                selectedGradeFilter = grade,
                currentPage = 1,
                pendingJumpHadithId = null
            )
        }
    }

    fun setHadithPage(page: Int) {
        val state = _hadithBookReaderState.value
        val content = state.contentState
        val allHadiths = (content as? HadithChapterContentState.Success)?.hadiths.orEmpty()
        val filtered = if (state.selectedGradeFilter != null) {
            allHadiths.filter { it.grade == state.selectedGradeFilter }
        } else {
            allHadiths
        }
        val perPage = state.hadithsPerPage
        val totalPages = ((filtered.size + perPage - 1) / perPage).coerceAtLeast(1)
        val clamped = page.coerceIn(1, totalPages)
        _hadithBookReaderState.update { it.copy(currentPage = clamped) }
    }

    fun jumpToHadithNumber(targetNumber: Int): Boolean {
        return applyHadithNumberJump(targetNumber)
    }

    fun clearPendingHadithJump() {
        _hadithBookReaderState.update {
            it.copy(
                pendingJumpHadithId = null,
                pendingJumpHadithNumber = null
            )
        }
    }

    private fun applyHadithNumberJump(targetNumber: Int): Boolean {
        val state = _hadithBookReaderState.value
        val hadiths = (state.contentState as? HadithChapterContentState.Success)?.hadiths
            ?: return false
        val matchIndex = hadiths.indexOfFirst { hadith ->
            extractHadithNumber(hadith.reference) == targetNumber
        }
        if (matchIndex < 0) return false
        val matchHadith = hadiths[matchIndex]
        val perPage = state.hadithsPerPage
        val targetPage = (matchIndex / perPage) + 1
        _hadithBookReaderState.update {
            it.copy(
                selectedGradeFilter = null,
                currentPage = targetPage,
                pendingJumpHadithId = matchHadith.id,
                pendingJumpHadithNumber = null
            )
        }
        return true
    }

    private fun extractHadithNumber(reference: String): Int? {
        val hashMatch = Regex("""#(\d+)""").find(reference)
        if (hashMatch != null) return hashMatch.groupValues[1].toIntOrNull()
        val trailingMatch = Regex("""(\d+)\s*$""").find(reference.trim())
        return trailingMatch?.groupValues?.get(1)?.toIntOrNull()
    }

    private fun loadLiveHadithChapter(
        book: HadithBookMeta,
        chapter: HadithChapterMeta,
        targetHadithNumber: Int? = null
    ) {
        viewModelScope.launch {
            _hadithBookReaderState.update { it.copy(contentState = HadithChapterContentState.Loading) }
            val result = when {
                ExtendedHadithRepository.isSupportedBook(book.id) -> {
                    ExtendedHadithRepository.getChapterHadiths(
                        context = getApplication(),
                        bookId = book.id,
                        chapterNumber = chapter.chapterNumber,
                        chapterTitleEn = chapter.titleEn
                    )
                }
                KutubArbaahRepository.isSupportedBook(book.id) -> {
                    KutubArbaahRepository.getChapterHadiths(
                        bookId = book.id,
                        chapterNumber = chapter.chapterNumber,
                        chapterTitleEn = chapter.titleEn,
                        chapterTitleAr = chapter.titleAr
                    )
                }
                else -> {
                    SihahSittahRepository.getChapterHadiths(
                        bookId = book.id,
                        chapterNumber = chapter.chapterNumber,
                        chapterTitleEn = chapter.titleEn
                    )
                }
            }
            result.fold(
                onSuccess = { hadiths ->
                    _hadithBookReaderState.update { current ->
                        if (current.book.id == book.id && current.chapter.id == chapter.id) {
                            val jumpTarget = targetHadithNumber ?: current.pendingJumpHadithNumber
                            val matchIndex = if (jumpTarget != null) {
                                hadiths.indexOfFirst { extractHadithNumber(it.reference) == jumpTarget }
                            } else {
                                -1
                            }
                            if (matchIndex >= 0) {
                                val targetPage = (matchIndex / current.hadithsPerPage) + 1
                                current.copy(
                                    contentState = HadithChapterContentState.Success(hadiths),
                                    currentPage = targetPage,
                                    selectedGradeFilter = null,
                                    pendingJumpHadithId = hadiths[matchIndex].id,
                                    pendingJumpHadithNumber = null
                                )
                            } else {
                                current.copy(
                                    contentState = HadithChapterContentState.Success(hadiths),
                                    pendingJumpHadithNumber = null
                                )
                            }
                        } else {
                            current
                        }
                    }
                },
                onFailure = { error ->
                    _hadithBookReaderState.update { current ->
                        if (current.book.id == book.id && current.chapter.id == chapter.id) {
                            current.copy(
                                contentState = HadithChapterContentState.Error(
                                    error.localizedMessage
                                        ?: "Unable to load ${book.title} narrations. Please check your connection."
                                )
                            )
                        } else {
                            current
                        }
                    }
                }
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}
