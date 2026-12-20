package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HadithGrade
import com.example.data.HadithItem
import com.example.ui.HadithBookReaderUiState
import com.example.ui.HadithChapterContentState
import com.example.ui.components.CenteredResponsiveColumn
import com.example.ui.components.CircularBackButton
import com.example.ui.components.HadithGradeBadge
import com.example.ui.components.NoorBadgePill
import com.example.ui.components.NoorCard
import com.example.ui.theme.ArabicMediumTextStyle
import com.example.ui.theme.UrduBodyTextStyle
import kotlinx.coroutines.delay

@Composable
fun HadithChapterReaderScreen(
    uiState: HadithBookReaderUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPageChange: (Int) -> Unit,
    onSelectGradeFilter: (HadithGrade?) -> Unit,
    onJumpToHadithNumber: (Int) -> Boolean,
    onClearPendingHadithJump: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val book = uiState.book
    val chapter = uiState.chapter
    var selectedHadithForGrade by remember { mutableStateOf<HadithItem?>(null) }
    var showGradesLegend by remember { mutableStateOf(false) }
    var findNumberQuery by remember(chapter.id) { mutableStateOf("") }
    var findErrorMessage by remember(chapter.id) { mutableStateOf<String?>(null) }
    var highlightedHadithId by remember(chapter.id) { mutableStateOf<Int?>(null) }

    val loadedHadiths = (uiState.contentState as? HadithChapterContentState.Success)?.hadiths
    val hasAnyGrades = remember(loadedHadiths) {
        loadedHadiths?.any { it.grade != null } == true
    }
    val gradeCounts = remember(loadedHadiths) {
        if (loadedHadiths == null) emptyMap()
        else HadithGrade.entries.associateWith { grade ->
            loadedHadiths.count { it.grade == grade }
        }
    }
    val filteredHadiths = remember(loadedHadiths, uiState.selectedGradeFilter) {
        when {
            loadedHadiths == null -> emptyList()
            uiState.selectedGradeFilter == null -> loadedHadiths
            else -> loadedHadiths.filter { it.grade == uiState.selectedGradeFilter }
        }
    }
    val perPage = uiState.hadithsPerPage
    val totalPages = ((filteredHadiths.size + perPage - 1) / perPage).coerceAtLeast(1)
    val safePage = uiState.currentPage.coerceIn(1, totalPages)
    val startIndex = (safePage - 1) * perPage
    val endIndex = (startIndex + perPage).coerceAtMost(filteredHadiths.size)
    val pageHadiths = remember(filteredHadiths, startIndex, endIndex) {
        if (startIndex < filteredHadiths.size) {
            filteredHadiths.subList(startIndex, endIndex)
        } else {
            emptyList()
        }
    }

    LaunchedEffect(uiState.currentPage, chapter.id, uiState.selectedGradeFilter) {
        if (uiState.pendingJumpHadithId == null) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(uiState.pendingJumpHadithId, pageHadiths) {
        val targetId = uiState.pendingJumpHadithId ?: return@LaunchedEffect
        val indexOnPage = pageHadiths.indexOfFirst { it.id == targetId }
        if (indexOnPage >= 0) {
            val headerOffset = if (loadedHadiths != null && loadedHadiths.size > 1) 1 else 0
            listState.animateScrollToItem(indexOnPage + headerOffset)
            highlightedHadithId = targetId
            onClearPendingHadithJump()
        }
    }

    LaunchedEffect(highlightedHadithId) {
        if (highlightedHadithId != null) {
            delay(3500L)
            highlightedHadithId = null
        }
    }

    fun triggerFindNumber() {
        val num = findNumberQuery.removePrefix("#").trim().toIntOrNull()
        if (num == null || num <= 0) {
            findErrorMessage = "Enter a valid Hadith number."
            return
        }
        val found = onJumpToHadithNumber(num)
        findErrorMessage = if (found) null else "Hadith #$num is not in this chapter."
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .testTag("hadith_chapter_reader_screen")
    ) {
        // Sticky Header + Grade Filter Chips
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
                            contentDescription = "Back to Chapters",
                            onClick = onBack,
                            testTag = "hadith_reader_back_button"
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = chapter.titleEn,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val langTag = when {
                                loadedHadiths != null -> {
                                    val hasAr = loadedHadiths.any { it.arabic.isNotBlank() }
                                    val hasEn = loadedHadiths.any { it.text.isNotBlank() }
                                    val hasUr = loadedHadiths.any { it.textUrdu.isNotBlank() }
                                    when {
                                        hasAr && hasEn && hasUr -> "Trilingual"
                                        hasAr && hasEn -> "Arabic · English"
                                        hasAr -> "Original Arabic"
                                        else -> "Authentic Text"
                                    }
                                }
                                book.id in 1..6 || book.id == 11 -> "Trilingual"
                                book.id == 7 || book.id == 12 || book.id == 15 -> "Arabic · English"
                                book.id in 8..10 || book.id in 13..14 -> "Original Arabic"
                                else -> "Arabic · English"
                            }
                            Text(
                                text = "${book.title} · Chapter ${chapter.chapterNumber} ($langTag)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { showGradesLegend = true },
                            modifier = Modifier.testTag("hadith_grades_guide_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Hadith Authenticity Grades Guide",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        val badgeCount = if (uiState.selectedGradeFilter != null && loadedHadiths != null) {
                            "${filteredHadiths.size} / ${loadedHadiths.size}"
                        } else {
                            "${loadedHadiths?.size ?: chapter.hadithCount} Hadiths"
                        }
                        NoorBadgePill(text = badgeCount)
                    }
                }

                if (hasAnyGrades && loadedHadiths != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp)
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HadithGradeFilterChip(
                            label = "All (${loadedHadiths.size})",
                            selected = uiState.selectedGradeFilter == null,
                            onClick = { onSelectGradeFilter(null) },
                            testTag = "grade_filter_all"
                        )
                        HadithGrade.entries.forEach { grade ->
                            val count = gradeCounts[grade] ?: 0
                            if (count > 0 || uiState.selectedGradeFilter == grade) {
                                HadithGradeFilterChip(
                                    label = "${grade.labelEn} ($count)",
                                    selected = uiState.selectedGradeFilter == grade,
                                    onClick = {
                                        onSelectGradeFilter(
                                            if (uiState.selectedGradeFilter == grade) null else grade
                                        )
                                    },
                                    testTag = "grade_filter_${grade.name.lowercase()}"
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }

        // Scrollable Narrations List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (val content = uiState.contentState) {
                is HadithChapterContentState.Loading -> {
                    item(key = "hadith_loading") {
                        CenteredResponsiveColumn {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(32.dp)
                                )
                                val loadingDesc = when {
                                    book.id in 1..6 || book.id == 11 ->
                                        "Loading authentic ${book.title} narrations (Arabic, English, Urdu)…"
                                    book.id in 13..14 ->
                                        "Loading verbatim Arabic ${book.title} volume (first load may take a moment)…"
                                    else ->
                                        "Loading authentic ${book.title} narrations…"
                                }
                                Text(
                                    text = loadingDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                is HadithChapterContentState.Error -> {
                    item(key = "hadith_error") {
                        CenteredResponsiveColumn {
                            NoorCard(contentPadding = PaddingValues(20.dp)) {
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
                                    Button(
                                        onClick = onRetry,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.testTag("retry_hadith_chapter_button")
                                    ) {
                                        Text(text = stringResource(R.string.retry))
                                    }
                                }
                            }
                        }
                    }
                }

                is HadithChapterContentState.Success -> {
                    if (content.hadiths.size > 1) {
                        item(key = "hadith_find_number_bar") {
                            CenteredResponsiveColumn {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = findNumberQuery,
                                            onValueChange = {
                                                findNumberQuery = it
                                                findErrorMessage = null
                                            },
                                            singleLine = true,
                                            placeholder = {
                                                Text(
                                                    text = "Find Hadith # in this chapter",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.Search,
                                                    contentDescription = "Find Hadith number",
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            trailingIcon = {
                                                if (findNumberQuery.isNotEmpty()) {
                                                    IconButton(
                                                        onClick = {
                                                            findNumberQuery = ""
                                                            findErrorMessage = null
                                                        },
                                                        modifier = Modifier.testTag("clear_find_hadith_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Close,
                                                            contentDescription = "Clear number",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            },
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Number,
                                                imeAction = ImeAction.Go
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onGo = { triggerFindNumber() }
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                                cursorColor = MaterialTheme.colorScheme.primary
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("find_hadith_number_input")
                                        )
                                        Button(
                                            onClick = { triggerFindNumber() },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                            modifier = Modifier.testTag("find_hadith_go_button")
                                        ) {
                                            Text(
                                                text = "Jump",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                    findErrorMessage?.let { msg ->
                                        Text(
                                            text = msg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.padding(start = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (pageHadiths.isEmpty()) {
                        item(key = "hadith_filter_empty") {
                            CenteredResponsiveColumn {
                                NoorCard(
                                    modifier = Modifier.testTag("hadith_grade_empty_state"),
                                    contentPadding = PaddingValues(24.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "No matching narrations",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Try selecting All grades to view every narration in this chapter.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = pageHadiths,
                            key = { it.id }
                        ) { hadith ->
                            CenteredResponsiveColumn {
                                TrilingualHadithCard(
                                    hadith = hadith,
                                    isJumpHighlighted = highlightedHadithId == hadith.id,
                                    onGradeClick = { selectedHadithForGrade = it }
                                )
                            }
                        }

                        if (totalPages > 1) {
                            item(key = "hadith_pagination") {
                                CenteredResponsiveColumn {
                                    HadithPaginationFooter(
                                        currentPage = safePage,
                                        totalPages = totalPages,
                                        firstIndex = startIndex + 1,
                                        lastIndex = endIndex,
                                        totalCount = filteredHadiths.size,
                                        onPrevious = { onPageChange(safePage - 1) },
                                        onNext = { onPageChange(safePage + 1) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedHadithForGrade?.let { hadith ->
        val grade = hadith.grade
        if (grade != null) {
            HadithGradeDetailDialog(
                grade = grade,
                reference = hadith.reference,
                attribution = hadith.gradeAttribution,
                onDismiss = { selectedHadithForGrade = null },
                onViewAllGrades = {
                    selectedHadithForGrade = null
                    showGradesLegend = true
                }
            )
        }
    }

    if (showGradesLegend) {
        HadithGradesLegendDialog(
            onDismiss = { showGradesLegend = false }
        )
    }
}

@Composable
private fun HadithPaginationFooter(
    currentPage: Int,
    totalPages: Int,
    firstIndex: Int,
    lastIndex: Int,
    totalCount: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )

        Text(
            text = "Showing $firstIndex–$lastIndex of $totalCount Hadiths",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary
        )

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
                modifier = Modifier.testTag("hadith_prev_page_button")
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
                modifier = Modifier.testTag("hadith_next_page_button")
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

@Composable
private fun HadithGradeFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = CircleShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrilingualHadithCard(
    hadith: HadithItem,
    isJumpHighlighted: Boolean,
    onGradeClick: (HadithItem) -> Unit,
    modifier: Modifier = Modifier
) {
    NoorCard(
        modifier = modifier.testTag("hadith_narration_${hadith.id}"),
        borderColor = if (isJumpHighlighted) {
            MaterialTheme.colorScheme.secondary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        containerColor = if (isJumpHighlighted) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        contentPadding = PaddingValues(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = hadith.collection,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                Row(
                    modifier = Modifier.align(Alignment.CenterVertically),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    hadith.grade?.let { grade ->
                        HadithGradeBadge(
                            grade = grade,
                            onClick = { onGradeClick(hadith) }
                        )
                    }
                    NoorBadgePill(text = hadith.reference)
                }
            }

            // 1. Arabic Text
            if (hadith.arabic.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = hadith.arabic,
                        style = ArabicMediumTextStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.alpha(0.5f),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }

            // 2. English Translation
            if (hadith.text.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "English Translation",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = hadith.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3. Urdu Translation
            if (hadith.textUrdu.isNotBlank()) {
                HorizontalDivider(
                    modifier = Modifier.alpha(0.3f),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "اردو ترجمہ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = hadith.textUrdu,
                            style = UrduBodyTextStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.alpha(0.5f),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = hadith.narrator,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HadithGradeDetailDialog(
    grade: HadithGrade,
    reference: String,
    attribution: String,
    onDismiss: () -> Unit,
    onViewAllGrades: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(20.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HadithGradeBadge(grade = grade)
                Text(
                    text = reference,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = grade.meaning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (attribution.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Scholarly Grading Source",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = attribution,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        dismissButton = {
            TextButton(onClick = onViewAllGrades) {
                Text("All 4 Grades")
            }
        }
    )
}

@Composable
private fun HadithGradesLegendDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "Hadith Authenticity Grades",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Badges reflect verified scholarly gradings from classical and contemporary Hadith authorities. Ungraded narrations remain unmarked.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HadithGrade.entries.forEach { grade ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        HadithGradeBadge(grade = grade)
                        Text(
                            text = grade.meaning,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
