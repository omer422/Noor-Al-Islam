package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.QuranReciterCatalog
import com.example.data.SurahCatalog
import com.example.data.SurahDownloadState
import com.example.ui.NoorViewModel
import com.example.ui.components.SurahMiniPlayerBar
import com.example.ui.screens.HadithBooksListScreen
import com.example.ui.screens.HadithChapterReaderScreen
import com.example.ui.screens.HadithChaptersListScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SurahListScreen
import com.example.ui.screens.SurahReaderScreen
import com.example.ui.theme.NoorAlIslamTheme

object NoorRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val QURAN = "quran"
    const val SURAH_READER = "surah_reader/{surahNumber}"
    const val AHADITH_BOOKS = "hadith_books"
    const val AHADITH_CHAPTERS = "hadith_chapters/{bookId}"
    const val AHADITH_READER = "hadith_reader/{bookId}/{chapterId}"

    fun surahReaderRoute(surahNumber: Int): String = "surah_reader/$surahNumber"
    fun hadithChaptersRoute(bookId: Int): String = "hadith_chapters/$bookId"
    fun hadithReaderRoute(bookId: Int, chapterId: Int): String = "hadith_reader/$bookId/$chapterId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            NoorAlIslamTheme(darkTheme = true) {
                NoorAlIslamApp()
            }
        }
    }
}

@Composable
fun NoorAlIslamApp(viewModel: NoorViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val readerState by viewModel.readerState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val audioPreferences by viewModel.audioPreferences.collectAsStateWithLifecycle()
    val downloadStates by viewModel.downloadStates.collectAsStateWithLifecycle()
    val showSavedSurahsOnly by viewModel.showSavedSurahsOnly.collectAsStateWithLifecycle()
    val hadithBookReaderState by viewModel.hadithBookReaderState.collectAsStateWithLifecycle()

    val selectedReciter = remember(audioPreferences.reciterId) {
        QuranReciterCatalog.getById(audioPreferences.reciterId)
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute != NoorRoutes.SURAH_READER) {
            viewModel.onLeaveSurahReader()
        }
    }

    val showMiniPlayer = audioState.hasActiveSession &&
        audioState.activeSurahNumber in 1..114 &&
        currentRoute != NoorRoutes.SPLASH &&
        currentRoute != NoorRoutes.SURAH_READER

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showMiniPlayer) {
                val activeSurah = SurahCatalog.getSurah(audioState.activeSurahNumber)
                val activeReciter = QuranReciterCatalog.getById(audioState.activeReciterId)
                SurahMiniPlayerBar(
                    audioState = audioState,
                    surah = activeSurah,
                    reciter = activeReciter,
                    onOpenSurah = { surahNum ->
                        viewModel.openSurah(surahNum)
                        navController.navigate(NoorRoutes.surahReaderRoute(surahNum)) {
                            launchSingleTop = true
                        }
                    },
                    onTogglePlayPause = viewModel::toggleMiniPlayerPlayPause,
                    onStop = viewModel::stopAudio
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NoorRoutes.SPLASH,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
            enterTransition = { fadeIn(animationSpec = tween(350)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) }
        ) {
            composable(NoorRoutes.SPLASH) {
                SplashScreen(
                    onSplashComplete = {
                        navController.navigate(NoorRoutes.HOME) {
                            popUpTo(NoorRoutes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(NoorRoutes.HOME) {
                HomeScreen(
                    uiState = homeState,
                    onOpenQuran = {
                        viewModel.setSurahListSavedFilter(false)
                        navController.navigate(NoorRoutes.QURAN)
                    },
                    onOpenAhadith = {
                        navController.navigate(NoorRoutes.AHADITH_BOOKS)
                    }
                )
            }

            composable(NoorRoutes.QURAN) {
                val downloadedSurahs = remember(downloadStates, selectedReciter.id) {
                    downloadStates.entries
                        .filter { (key, value) ->
                            key.first == selectedReciter.id && value is SurahDownloadState.Downloaded
                        }
                        .map { it.key.second }
                        .toSet()
                }
                SurahListScreen(
                    surahs = viewModel.surahs,
                    activePlayingSurahNumber = if (audioState.hasActiveSession && audioState.isPlaying) {
                        audioState.activeSurahNumber
                    } else {
                        null
                    },
                    downloadedSurahNumbers = downloadedSurahs,
                    showSavedOnly = showSavedSurahsOnly,
                    onToggleSavedFilter = viewModel::setSurahListSavedFilter,
                    onBack = { navController.popBackStack() },
                    onSelectSurah = { surahNumber ->
                        viewModel.openSurah(surahNumber)
                        navController.navigate(NoorRoutes.surahReaderRoute(surahNumber))
                    },
                    onSelectSurahAtAyah = { surahNumber, ayahNumber ->
                        viewModel.openSurah(surahNumber, targetAyah = ayahNumber)
                        navController.navigate(NoorRoutes.surahReaderRoute(surahNumber))
                    }
                )
            }

            composable(
                route = NoorRoutes.SURAH_READER,
                arguments = listOf(
                    navArgument("surahNumber") { type = NavType.IntType }
                )
            ) {
                val currentDownloadState = downloadStates[selectedReciter.id to readerState.surah.number]
                    ?: SurahDownloadState.NotDownloaded

                SurahReaderScreen(
                    uiState = readerState,
                    audioState = audioState,
                    reciters = viewModel.reciters,
                    selectedReciter = selectedReciter,
                    playbackSpeed = audioPreferences.playbackSpeed,
                    autoAdvanceEnabled = audioPreferences.autoAdvanceSurah,
                    downloadState = currentDownloadState,
                    languages = viewModel.languages,
                    onBack = {
                        viewModel.onLeaveSurahReader()
                        navController.popBackStack()
                    },
                    onRetry = viewModel::retrySurahLoad,
                    onSelectLanguage = viewModel::selectLanguage,
                    onPageChange = viewModel::setPage,
                    onTogglePlayPause = {
                        viewModel.togglePlayForSurah(readerState.surah.number)
                    },
                    onPlayAyah = { ayahNum ->
                        viewModel.playFromAyah(readerState.surah.number, ayahNum)
                    },
                    onRewind = viewModel::rewindAudio,
                    onForward = viewModel::forwardAudio,
                    onSeekFraction = viewModel::seekAudioToFraction,
                    onSelectReciter = viewModel::selectReciter,
                    onSelectSpeed = viewModel::selectPlaybackSpeed,
                    onToggleAutoAdvance = viewModel::toggleAutoAdvance,
                    onToggleDownload = {
                        viewModel.toggleDownloadForSurah(readerState.surah.number)
                    },
                    onJumpToActiveAyah = viewModel::jumpToActiveAyah,
                    onClearPendingJumpAyah = viewModel::clearPendingJumpAyah,
                    onOpenSavedSurahs = {
                        viewModel.onLeaveSurahReader()
                        viewModel.setSurahListSavedFilter(true)
                        navController.popBackStack()
                    }
                )
            }

            composable(NoorRoutes.AHADITH_BOOKS) {
                HadithBooksListScreen(
                    books = viewModel.hadithBooks,
                    onBack = { navController.popBackStack() },
                    onSelectBook = { bookId ->
                        viewModel.openHadithBook(bookId)
                        navController.navigate(NoorRoutes.hadithChaptersRoute(bookId))
                    }
                )
            }

            composable(
                route = NoorRoutes.AHADITH_CHAPTERS,
                arguments = listOf(
                    navArgument("bookId") { type = NavType.IntType }
                )
            ) { backStack ->
                val bookId = backStack.arguments?.getInt("bookId") ?: 1
                val book = if (hadithBookReaderState.book.id == bookId) {
                    hadithBookReaderState.book
                } else {
                    viewModel.hadithBooks.firstOrNull { it.id == bookId } ?: viewModel.hadithBooks.first()
                }
                HadithChaptersListScreen(
                    book = book,
                    onBack = { navController.popBackStack() },
                    onSelectChapter = { chapterId ->
                        viewModel.openHadithChapter(bookId, chapterId)
                        navController.navigate(NoorRoutes.hadithReaderRoute(bookId, chapterId))
                    },
                    onSelectChapterAtHadithNumber = { chapterId, hadithNumber ->
                        viewModel.openHadithChapter(
                            bookId = bookId,
                            chapterId = chapterId,
                            targetHadithNumber = hadithNumber
                        )
                        navController.navigate(NoorRoutes.hadithReaderRoute(bookId, chapterId))
                    }
                )
            }

            composable(
                route = NoorRoutes.AHADITH_READER,
                arguments = listOf(
                    navArgument("bookId") { type = NavType.IntType },
                    navArgument("chapterId") { type = NavType.IntType }
                )
            ) {
                HadithChapterReaderScreen(
                    uiState = hadithBookReaderState,
                    onBack = { navController.popBackStack() },
                    onRetry = viewModel::retryHadithChapter,
                    onPageChange = viewModel::setHadithPage,
                    onSelectGradeFilter = viewModel::setHadithGradeFilter,
                    onJumpToHadithNumber = viewModel::jumpToHadithNumber,
                    onClearPendingHadithJump = viewModel::clearPendingHadithJump
                )
            }
        }
    }
}
