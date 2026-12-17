package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.I18n
import com.example.model.ChapterBankMeta
import com.example.model.ClassLevel
import com.example.model.Language
import com.example.model.SyllabusChapter
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MonoFontFamily

fun LazyListScope.syllabusBankItems(
    lang: Language,
    selectedClass: ClassLevel,
    selectedSubject: String,
    bookmarksOnly: Boolean,
    syllabus: List<SyllabusChapter>,
    chapterBankMeta: Map<String, ChapterBankMeta>,
    preloadedBankIndex: Map<String, Int>,
    bookmarkedSet: Set<String>,
    onSelectSubject: (String) -> Unit,
    onToggleBookmarksOnly: () -> Unit,
    onToggleBookmark: (String) -> Unit,
    onStartPractice: (SyllabusChapter) -> Unit
) {
    val subjects = I18n.classSubjects(selectedClass.value)
    val classChapters = syllabus.filter { it.classLevel == selectedClass.value }
    val filteredChapters = classChapters.filter { ch ->
        val subjectMatch = selectedSubject == "All" || ch.subject == selectedSubject
        val bookmarkMatch = !bookmarksOnly || (ch.chapterKey in bookmarkedSet)
        subjectMatch && bookmarkMatch
    }

    item {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                val bkCount = classChapters.count { it.chapterKey in bookmarkedSet }
                Surface(
                    onClick = onToggleBookmarksOnly,
                    shape = RoundedCornerShape(14.dp),
                    color = if (bookmarksOnly) AmberStreak else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (bookmarksOnly) AmberStreak else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.testTag("filter_bookmarks_only")
                ) {
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = null,
                            tint = if (bookmarksOnly) Color.White else AmberStreak,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = I18n.t(lang, "सहेजे गए ($bkCount)", "Saved ($bkCount)"),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (bookmarksOnly) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            items(subjects, key = { it }) { subj ->
                val active = !bookmarksOnly && selectedSubject == subj
                Surface(
                    onClick = { onSelectSubject(subj) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) IndigoPrimary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (active) IndigoPrimary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.testTag("subject_chip_${subj.lowercase().replace(" ", "_")}")
                ) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = I18n.subjectLabel(subj, lang),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    if (filteredChapters.isEmpty()) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (bookmarksOnly) {
                            I18n.t(lang, "कोई बुकमार्क अध्याय नहीं है", "No bookmarked chapters yet")
                        } else {
                            I18n.t(lang, "कोई अध्याय नहीं मिला", "No chapters found")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (bookmarksOnly) {
                            I18n.t(lang, "परीक्षा रिवीज़न के लिए अध्याय के तारे पर टैप करें।", "Tap the bookmark icon on any chapter to save it for quick revision.")
                        } else {
                            I18n.t(lang, "कृपया दूसरा विषय चुनें।", "Try switching to another subject filter.")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else {
        items(filteredChapters, key = { it.chapterKey }) { chapter ->
            val cloudCount = chapterBankMeta[chapter.chapterKey]?.questionCount ?: 0
            val bundledCount = preloadedBankIndex[chapter.chapterKey] ?: 0
            val readyCount = maxOf(cloudCount, bundledCount)
            val isBookmarked = chapter.chapterKey in bookmarkedSet

            SyllabusChapterCard(
                chapter = chapter,
                lang = lang,
                readyQuestionCount = readyCount,
                isBookmarked = isBookmarked,
                onToggleBookmark = { onToggleBookmark(chapter.chapterKey) },
                onStartPractice = { onStartPractice(chapter) }
            )
        }
    }
}

@Composable
private fun SyllabusChapterCard(
    chapter: SyllabusChapter,
    lang: Language,
    readyQuestionCount: Int,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onStartPractice: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chapter_card_${chapter.chapterKey}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = IndigoSoft
                    ) {
                        Text(
                            text = "${I18n.subjectLabel(chapter.subject, lang)} · Ch ${chapter.chapterNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = IndigoDeep,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    val unit = if (lang == Language.HI) chapter.unit_hi else chapter.unit_en
                    if (!unit.isNullOrBlank()) {
                        Text(
                            text = unit,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("bookmark_chapter_${chapter.chapterKey}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = I18n.t(lang, "बुकमार्क", "Bookmark"),
                        tint = if (isBookmarked) AmberStreak else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Text(
                text = if (lang == Language.HI) chapter.title_hi else chapter.title_en,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            val secondaryTitle = if (lang == Language.HI) chapter.title_en else chapter.title_hi
            if (secondaryTitle.isNotBlank() && secondaryTitle != (if (lang == Language.HI) chapter.title_hi else chapter.title_en)) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = secondaryTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (readyQuestionCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = I18n.t(lang, "तैयार ($readyQuestionCount प्रश्न)", "Ready ($readyQuestionCount Qs)"),
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF047857)
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AmberSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = AmberStreak,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = I18n.t(lang, "AI निर्माण (~38 प्रश्न)", "AI Generate (38 Qs)"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB45309)
                            )
                        }
                    }
                }

                Button(
                    onClick = onStartPractice,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("start_practice_${chapter.chapterKey}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = I18n.t(lang, "अभ्यास शुरू करें", "Practice"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
