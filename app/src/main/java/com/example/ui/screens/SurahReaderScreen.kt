package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.data.QuranReciter
import com.example.data.QuranVerse
import com.example.data.SurahDownloadState
import com.example.data.TranslationLanguage
import com.example.ui.SurahReaderContentState
import com.example.ui.SurahReaderUiState
import com.example.ui.components.CenteredResponsiveColumn
import com.example.ui.components.CircularBackButton
import com.example.ui.components.NoorBadgePill
import com.example.ui.components.NoorCard
import com.example.ui.components.PlaybackSpeedBottomSheet
import com.example.ui.components.ReciterPickerBottomSheet
import com.example.ui.components.SurahAudioCard
import com.example.ui.theme.ArabicMediumTextStyle
import com.example.ui.theme.QuranArabicTextStyle
import com.example.ui.theme.UrduBodyTextStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SurahReaderScreen(
    uiState: SurahReaderUiState,
    audioState: AudioPlaybackState,
    reciters: List<QuranReciter>,
    selectedReciter: QuranReciter,
    playbackSpeed: Float,
    autoAdvanceEnabled: Boolean,
    downloadState: SurahDownloadState,
    languages: List<TranslationLanguage>,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelectLanguage: (TranslationLanguage) -> Unit,
    onPageChange: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayAyah: (Int) -> Unit,
    onRewind: () -> Unit,
    onForward: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onSelectReciter: (QuranReciter) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onToggleAutoAdvance: () -> Unit,
    onToggleDownload: () -> Unit,
    onJumpToActiveAyah: () -> Unit,
    onClearPendingJumpAyah: () -> Unit,
    onOpenSavedSurahs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var showReciterSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var askedNotificationPermission by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Playback proceeds regardless of notification permission grant */ }

    fun requestNotificationsOnceIfNeeded() {
        if (askedNotificationPermission) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotificationPermission = true
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val isThisSurahActive = audioState.hasActiveSession && audioState.activeSurahNumber == uiState.surah.number
    val activeAyahNum = if (isThisSurahActive && (audioState.isPlaying || audioState.currentPositionMs > 0L)) {
        audioState.activeAyahNumber
    } else {
        null
    }

    var lastTrackedAyah by remember(uiState.surah.number) { mutableIntStateOf(-1) }
    var jumpedAyahHighlight by remember(uiState.surah.number) { mutableStateOf<Int?>(null) }

    BackHandler(onBack = onBack)

    LaunchedEffect(uiState.currentPage, uiState.surah.number) {
        if (uiState.pendingJumpAyah == null) {
            listState.scrollToItem(0)
        }
    }

    val hasBismillahBanner = uiState.currentPage == 1 &&
        uiState.surah.number != 1 &&
        uiState.surah.number != 9
    val headerItemCount = if (hasBismillahBanner) 2 else 1

    LaunchedEffect(
        uiState.pendingJumpAyah,
        uiState.contentState,
        uiState.currentPage,
        headerItemCount
    ) {
        val targetAyah = uiState.pendingJumpAyah ?: return@LaunchedEffect
        val content = uiState.contentState as? SurahReaderContentState.Success ?: return@LaunchedEffect
        val targetPage = ((targetAyah - 1) / uiState.versesPerPage) + 1
        if (uiState.currentPage != targetPage) {
            onPageChange(targetPage)
            return@LaunchedEffect
        }
        val exists = content.verses.any { it.ayahNumber == targetAyah }
        if (exists) {
            val indexOnPage = (targetAyah - 1) % uiState.versesPerPage
            val listItemIndex = indexOnPage + headerItemCount
            listState.animateScrollToItem(listItemIndex)
            jumpedAyahHighlight = targetAyah
        }
        onClearPendingJumpAyah()
    }

    LaunchedEffect(jumpedAyahHighlight) {
        if (jumpedAyahHighlight != null) {
            delay(3500L)
            jumpedAyahHighlight = null
        }
    }

    // Automatically advance pagination and scroll when active Ayah progresses naturally
    LaunchedEffect(activeAyahNum, isThisSurahActive, audioState.isPlaying, headerItemCount) {
        if (!isThisSurahActive || !audioState.isPlaying || activeAyahNum == null) return@LaunchedEffect
        val perPage = uiState.versesPerPage
        val targetPage = ((activeAyahNum - 1) / perPage) + 1
        val prevPage = if (lastTrackedAyah > 0) ((lastTrackedAyah - 1) / perPage) + 1 else targetPage

        if (targetPage != uiState.currentPage && uiState.currentPage == prevPage) {
            onPageChange(targetPage)
        } else if (targetPage == uiState.currentPage && activeAyahNum != lastTrackedAyah) {
            val indexOnPage = (activeAyahNum - 1) % perPage
            val listItemIndex = indexOnPage + headerItemCount
            if (!listState.isScrollInProgress) {
                listState.animateScrollToItem(listItemIndex)
            }
        }
        lastTrackedAyah = activeAyahNum
    }

    val showJumpToAyahPill by remember(
        activeAyahNum,
        isThisSurahActive,
        uiState.currentPage,
        uiState.versesPerPage,
        headerItemCount,
        listState.firstVisibleItemIndex
    ) {
        derivedStateOf {
            if (!isThisSurahActive || activeAyahNum == null) return@derivedStateOf false
            val targetPage = ((activeAyahNum - 1) / uiState.versesPerPage) + 1
            if (targetPage != uiState.currentPage) return@derivedStateOf true
            val listItemIndex = ((activeAyahNum - 1) % uiState.versesPerPage) + headerItemCount
            val visible = listState.layoutInfo.visibleItemsInfo.any { it.index == listItemIndex }
            !visible
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .testTag("surah_reader_screen")
    ) {
        // Contextual Sticky Header
        CenteredResponsiveColumn {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularBackButton(
                            contentDescription = stringResource(R.string.cd_back_surahs),
                            onClick = onBack,
                            testTag = "reader_back_button"
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.surah.englishName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${uiState.surah.ayahCount} Ayahs · ${uiState.surah.revelationType}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = uiState.surah.arabicName,
                            style = ArabicMediumTextStyle,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                }
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }

        // Scrollable Content + Optional Floating Jump Pill
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "audio_player") {
                    CenteredResponsiveColumn {
                        SurahAudioCard(
                            surahNumber = uiState.surah.number,
                            audioState = audioState,
                            selectedReciter = selectedReciter,
                            playbackSpeed = playbackSpeed,
                            autoAdvanceEnabled = autoAdvanceEnabled,
                            downloadState = downloadState,
                            onTogglePlayPause = {
                                requestNotificationsOnceIfNeeded()
                                onTogglePlayPause()
                            },
                            onRewind = onRewind,
                            onForward = onForward,
                            onSeekFraction = onSeekFraction,
                            onOpenReciterPicker = { showReciterSheet = true },
                            onOpenSpeedPicker = { showSpeedSheet = true },
                            onToggleAutoAdvance = onToggleAutoAdvance,
                            onToggleDownload = onToggleDownload,
                            onOpenSavedSurahs = onOpenSavedSurahs
                        )
                    }
                }

                when (val content = uiState.contentState) {
                    is SurahReaderContentState.Loading -> {
                        item(key = "loading_state") {
                            CenteredResponsiveColumn {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.loading_quran_text),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    is SurahReaderContentState.Error -> {
                        item(key = "error_state") {
                            CenteredResponsiveColumn {
                                NoorCard(
                                    contentPadding = PaddingValues(20.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = content.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error,
                                            textAlign = TextAlign.Center
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedButton(
                                                onClick = onOpenSavedSurahs,
                                                shape = CircleShape,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = MaterialTheme.colorScheme.primary
                                                ),
                                                modifier = Modifier.testTag("saved_surahs_error_button")
                                            ) {
                                                Text(text = "Saved Surahs")
                                            }
                                            Button(
                                                onClick = onRetry,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                modifier = Modifier.testTag("retry_surah_button")
                                            ) {
                                                Text(text = stringResource(R.string.retry))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    is SurahReaderContentState.Success -> {
                        val allVerses = content.verses
                        val perPage = uiState.versesPerPage
                        val totalPages = ((allVerses.size + perPage - 1) / perPage).coerceAtLeast(1)
                        val safePage = uiState.currentPage.coerceIn(1, totalPages)
                        val startIndex = (safePage - 1) * perPage
                        val endIndex = (startIndex + perPage).coerceAtMost(allVerses.size)
                        val pageVerses = if (startIndex < allVerses.size) {
                            allVerses.subList(startIndex, endIndex)
                        } else {
                            emptyList()
                        }

                        if (safePage == 1 && uiState.surah.number != 1 && uiState.surah.number != 9) {
                            item(key = "bismillah_banner") {
                                CenteredResponsiveColumn {
                                    BismillahBannerCard()
                                }
                            }
                        }

                        items(
                            items = pageVerses,
                            key = { verse -> verse.ayahNumber }
                        ) { verse ->
                            val isPlayingHighlighted = activeAyahNum != null && verse.ayahNumber == activeAyahNum
                            val isJumpHighlighted = jumpedAyahHighlight == verse.ayahNumber
                            CenteredResponsiveColumn {
                                VerseCard(
                                    surahNumber = uiState.surah.number,
                                    verse = verse,
                                    selectedLanguage = uiState.selectedLanguage,
                                    languages = languages,
                                    isHighlighted = isPlayingHighlighted,
                                    isJumpHighlighted = isJumpHighlighted && !isPlayingHighlighted,
                                    isPlayingThisAyah = isPlayingHighlighted && audioState.isPlaying,
                                    onPlayAyah = {
                                        requestNotificationsOnceIfNeeded()
                                        onPlayAyah(verse.ayahNumber)
                                    },
                                    onSelectLanguage = onSelectLanguage
                                )
                            }
                        }

                        if (pageVerses.isNotEmpty()) {
                            item(key = "pagination_bar") {
                                val firstAyah = pageVerses.first().ayahNumber
                                val lastAyah = pageVerses.last().ayahNumber
                                CenteredResponsiveColumn {
                                    PaginationFooter(
                                        currentPage = safePage,
                                        totalPages = totalPages,
                                        firstAyah = firstAyah,
                                        lastAyah = lastAyah,
                                        onPrevious = { onPageChange(safePage - 1) },
                                        onNext = { onPageChange(safePage + 1) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showJumpToAyahPill && activeAyahNum != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            val ayah = activeAyahNum ?: return@clickable
                            val targetPage = ((ayah - 1) / uiState.versesPerPage) + 1
                            if (targetPage != uiState.currentPage) {
                                onJumpToActiveAyah()
                            } else {
                                val listItemIndex = ((ayah - 1) % uiState.versesPerPage) + headerItemCount
                                coroutineScope.launch {
                                    listState.animateScrollToItem(listItemIndex)
                                }
                            }
                        }
                        .testTag("jump_to_playing_ayah")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${stringResource(R.string.jump_to_playing_ayah)} ($activeAyahNum)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }

    if (showReciterSheet) {
        ReciterPickerBottomSheet(
            reciters = reciters,
            selectedReciter = selectedReciter,
            onSelectReciter = onSelectReciter,
            onDismiss = { showReciterSheet = false }
        )
    }

    if (showSpeedSheet) {
        PlaybackSpeedBottomSheet(
            currentSpeed = playbackSpeed,
            onSelectSpeed = onSelectSpeed,
            onDismiss = { showSpeedSheet = false }
        )
    }
}

@Composable
private fun VerseCard(
    surahNumber: Int,
    verse: QuranVerse,
    selectedLanguage: TranslationLanguage,
    languages: List<TranslationLanguage>,
    isHighlighted: Boolean,
    isJumpHighlighted: Boolean,
    isPlayingThisAyah: Boolean,
    onPlayAyah: () -> Unit,
    onSelectLanguage: (TranslationLanguage) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    NoorCard(
        modifier = Modifier.testTag("verse_card_${verse.ayahNumber}"),
        borderColor = when {
            isHighlighted -> MaterialTheme.colorScheme.primary
            isJumpHighlighted -> MaterialTheme.colorScheme.secondary
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        containerColor = if (isHighlighted || isJumpHighlighted) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Ayah number pill + tap-to-play button on left, Arabic verse on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NoorBadgePill(
                        text = "$surahNumber:${verse.ayahNumber}",
                        textColor = if (isHighlighted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondary
                        }
                    )

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                if (isHighlighted) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                }
                            )
                            .border(
                                1.dp,
                                if (isHighlighted) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                CircleShape
                            )
                            .clickable(onClick = onPlayAyah)
                            .testTag("play_ayah_${verse.ayahNumber}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlayingThisAyah) {
                                Icons.Outlined.GraphicEq
                            } else {
                                Icons.Filled.PlayArrow
                            },
                            contentDescription = stringResource(R.string.cd_play_ayah),
                            tint = if (isHighlighted) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = verse.arabic,
                        style = QuranArabicTextStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.alpha(0.5f),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // Bottom Row: Translation on left + Language dropdown on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val translatedText = verse.translations[selectedLanguage.code]
                    ?: verse.translations["en"]
                    ?: ""

                CompositionLocalProvider(
                    LocalLayoutDirection provides if (selectedLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Text(
                        text = translatedText,
                        style = if (selectedLanguage.isRtl) {
                            UrduBodyTextStyle
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = if (selectedLanguage.isRtl) TextAlign.Right else TextAlign.Left,
                        modifier = Modifier.weight(1f)
                    )
                }

                Box {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { menuExpanded = true }
                            .testTag("language_selector_${verse.ayahNumber}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = selectedLanguage.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = stringResource(R.string.cd_select_language),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        languages.forEach { lang ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = lang.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (lang.code == selectedLanguage.code) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onSelectLanguage(lang)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BismillahBannerCard() {
    NoorCard(
        modifier = Modifier.testTag("bismillah_banner_card"),
        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                    style = QuranArabicTextStyle,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text(
                text = "In the name of Allah, the Entirely Merciful, the Especially Merciful.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PaginationFooter(
    currentPage: Int,
    totalPages: Int,
    firstAyah: Int,
    lastAyah: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HorizontalDivider(
                modifier = Modifier
                    .weight(1f)
                    .alpha(0.5f),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Text(
                text = "End of Page $currentPage · Verses $firstAyah–$lastAyah",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            HorizontalDivider(
                modifier = Modifier
                    .weight(1f)
                    .alpha(0.5f),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                onClick = onPrevious,
                enabled = currentPage > 1,
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("prev_page_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Previous",
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Text(
                text = "Page $currentPage of $totalPages",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )

            OutlinedButton(
                onClick = onNext,
                enabled = currentPage < totalPages,
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("next_page_button")
            ) {
                Text(
                    text = "Next",
                    style = MaterialTheme.typography.labelMedium
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
