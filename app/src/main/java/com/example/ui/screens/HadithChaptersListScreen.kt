package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.HadithBookMeta
import com.example.data.HadithChapterMeta
import com.example.ui.components.CenteredResponsiveColumn
import com.example.ui.components.CircularBackButton
import com.example.ui.components.NoorBadgePill
import com.example.ui.components.NoorCard
import com.example.ui.theme.ArabicMediumTextStyle

private val RANGE_SPLIT_REGEX = Regex("""\s*[–—-]\s*""")

private fun chapterContainsHadithNumber(chapter: HadithChapterMeta, target: Int): Boolean {
    val rawRange = chapter.hadithRange.trim()
    if (rawRange.isBlank()) return false
    return rawRange.split(',').any { segment ->
        val clean = segment.replace("#", "").trim()
        val parts = clean.split(RANGE_SPLIT_REGEX)
        when (parts.size) {
            1 -> parts[0].filter(Char::isDigit).toIntOrNull() == target
            2 -> {
                val start = parts[0].filter(Char::isDigit).toIntOrNull()
                val end = parts[1].filter(Char::isDigit).toIntOrNull()
                start != null && end != null && target in minOf(start, end)..maxOf(start, end)
            }
            else -> false
        }
    }
}

@Composable
fun HadithChaptersListScreen(
    book: HadithBookMeta,
    onBack: () -> Unit,
    onSelectChapter: (Int) -> Unit,
    onSelectChapterAtHadithNumber: (chapterId: Int, hadithNumber: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable(book.id) { mutableStateOf("") }
    val trimmedQuery = searchQuery.trim()
    val numericTarget = remember(trimmedQuery) {
        trimmedQuery.removePrefix("#").trim().toIntOrNull()?.takeIf { it > 0 }
    }

    val matchedJumpChapter = remember(book.chapters, numericTarget) {
        numericTarget?.let { target ->
            book.chapters.firstOrNull { chapterContainsHadithNumber(it, target) }
        }
    }

    val displayedChapters = remember(book.chapters, trimmedQuery, numericTarget) {
        if (trimmedQuery.isEmpty()) {
            book.chapters
        } else {
            val lower = trimmedQuery.lowercase()
            book.chapters.filter { ch ->
                ch.titleEn.lowercase().contains(lower) ||
                    ch.titleAr.contains(trimmedQuery) ||
                    ch.chapterNumber.toString() == lower ||
                    (numericTarget != null && chapterContainsHadithNumber(ch, numericTarget))
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .testTag("hadith_chapters_list_screen")
    ) {
        // Sticky Header + Search / Number Jump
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
                            contentDescription = "Back to Books",
                            onClick = onBack,
                            testTag = "hadith_chapters_back_button"
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = book.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${book.chapterCount} Chapters · ${book.hadithCount} Hadiths",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    NoorBadgePill(text = book.author)
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = {
                        val hint = if (book.id in 13..14) {
                            "Search volume or number (e.g. 5)"
                        } else {
                            "Search chapter or Hadith # (e.g. 42)"
                        }
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search chapters or Hadith number",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("clear_chapter_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            if (matchedJumpChapter != null && numericTarget != null) {
                                onSelectChapterAtHadithNumber(matchedJumpChapter.id, numericTarget)
                            }
                        }
                    ),
                    shape = RoundedCornerShape(16.dp),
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
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 12.dp)
                        .testTag("hadith_chapter_search_input")
                )

                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }

        if (displayedChapters.isEmpty() && matchedJumpChapter == null) {
            CenteredResponsiveColumn {
                NoorCard(
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 24.dp)
                        .testTag("empty_hadith_chapters_search"),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No Matching Chapter",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Try a chapter title, chapter number, or an international Hadith number from this book.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // Scrollable List of Chapters
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (matchedJumpChapter != null && numericTarget != null) {
                    item(key = "hadith_number_jump_card") {
                        CenteredResponsiveColumn {
                            NoorCard(
                                modifier = Modifier
                                    .padding(bottom = 4.dp)
                                    .testTag("jump_hadith_number_card"),
                                borderColor = MaterialTheme.colorScheme.primary,
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                onClick = {
                                    onSelectChapterAtHadithNumber(matchedJumpChapter.id, numericTarget)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Jump to Hadith #$numericTarget",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = matchedJumpChapter.titleEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "Jump to Hadith",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                items(
                    items = displayedChapters,
                    key = { it.id }
                ) { chapter ->
                    CenteredResponsiveColumn {
                        HadithChapterRowCard(
                            chapter = chapter,
                            onClick = { onSelectChapter(chapter.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HadithChapterRowCard(
    chapter: HadithChapterMeta,
    onClick: () -> Unit
) {
    NoorCard(
        modifier = Modifier.testTag("hadith_chapter_item_${chapter.chapterNumber}"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = chapter.chapterNumber.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = chapter.titleAr,
                            style = ArabicMediumTextStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = chapter.titleEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (chapter.hadithRange.isNotBlank()) {
                    NoorBadgePill(text = "#${chapter.hadithRange}")
                }
                Text(
                    text = "${chapter.hadithCount} Hadiths",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
