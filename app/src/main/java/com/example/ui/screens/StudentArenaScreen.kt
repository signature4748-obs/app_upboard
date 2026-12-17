package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.I18n
import com.example.model.ArenaTab
import com.example.model.ChapterBankMeta
import com.example.model.ClassLevel
import com.example.model.Language
import com.example.model.ModelPaperCatalogItem
import com.example.model.NcertChapterMeta
import com.example.model.NcertIndexMeta
import com.example.model.QuizRoom
import com.example.model.QuizStatus
import com.example.model.StudentRecord
import com.example.model.SyllabusChapter
import com.example.model.UiState
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CrimsonLive
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MonoFontFamily

@Composable
fun StudentArenaScreen(
    lang: Language,
    selectedClass: ClassLevel,
    selectedSubject: String,
    bookmarksOnly: Boolean,
    activeTab: ArenaTab,
    isAdmin: Boolean,
    studentProfileState: UiState<StudentRecord?>,
    activeQuizzesState: UiState<List<QuizRoom>>,
    syllabus: List<SyllabusChapter>,
    chapterBankMeta: Map<String, ChapterBankMeta>,
    preloadedBankIndex: Map<String, Int>,
    ncertMeta: Map<String, NcertChapterMeta>,
    preloadedNcertIndex: Map<String, NcertIndexMeta>,
    modelPapers: List<ModelPaperCatalogItem>,
    busyMessage: String?,
    bannerError: String?,
    onToggleLanguage: () -> Unit,
    onSelectClass: (ClassLevel) -> Unit,
    onSelectSubject: (String) -> Unit,
    onToggleBookmarksOnly: () -> Unit,
    onSelectTab: (ArenaTab) -> Unit,
    onJoinRoomCode: (String) -> Unit,
    onLaunchRoom: (QuizRoom, Boolean) -> Unit,
    onStartChapterPractice: (SyllabusChapter) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onOpenNcertChapter: (SyllabusChapter) -> Unit,
    onOpenModelPaper: (ModelPaperCatalogItem) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAdminStudio: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (studentProfileState as? UiState.Success)?.data
    val activeQuizzes = (activeQuizzesState as? UiState.Success)?.data.orEmpty()
    val bookmarkedSet = profile?.bookmarkedChapters?.toSet().orEmpty()

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                StudentHeader(
                    lang = lang,
                    studentProfile = profile,
                    isAdmin = isAdmin,
                    onToggleLanguage = onToggleLanguage,
                    onJoinRoomCode = onJoinRoomCode,
                    onOpenProfile = onOpenProfile,
                    onOpenAdminStudio = onOpenAdminStudio
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Error Banner
                if (!bannerError.isNullOrBlank()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = CrimsonSoft,
                            border = BorderStroke(1.dp, CrimsonLive.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = CrimsonLive,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = bannerError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrimsonLive,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onClearError) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = I18n.t(lang, "बंद करें", "Dismiss"),
                                        tint = CrimsonLive,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Class Selector + Quick Streak Pill
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ClassLevel.entries.forEach { cls ->
                                val selected = selectedClass == cls
                                Surface(
                                    onClick = { onSelectClass(cls) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) IndigoPrimary else Color.Transparent,
                                    modifier = Modifier.testTag("class_selector_${cls.value}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(48.dp)
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (cls == ClassLevel.TEN) {
                                                I18n.t(lang, "कक्षा 10वीं", "Class 10th")
                                            } else {
                                                I18n.t(lang, "कक्षा 12वीं", "Class 12th")
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if ((profile?.currentStreak ?: 0) > 0) {
                            Surface(
                                onClick = onOpenProfile,
                                shape = RoundedCornerShape(14.dp),
                                color = AmberSoft,
                                border = BorderStroke(1.dp, AmberStreak.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("arena_streak_pill")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = AmberStreak,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${profile?.currentStreak ?: 0}d",
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFFB45309)
                                    )
                                }
                            }
                        }
                    }
                }

                // Live & Scheduled Rooms Carousel / Hero Banner
                if (activeQuizzes.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = I18n.t(lang, "लाइव व निर्धारित क्विज़ रूम", "Live & Scheduled Rooms"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${activeQuizzes.size}",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IndigoPrimary
                                )
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(activeQuizzes, key = { it.roomCode }) { room ->
                                    LiveRoomHeroCard(
                                        room = room,
                                        lang = lang,
                                        onJoinLive = { onLaunchRoom(room, true) },
                                        onQuickPractice = { onLaunchRoom(room, false) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 3 Mode Tabs: Chapter Practice | NCERT | Model Papers 2027
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ArenaModeTabButton(
                                selected = activeTab == ArenaTab.CHAPTERS,
                                icon = Icons.Rounded.AutoStories,
                                label = I18n.t(lang, "अध्याय अभ्यास", "Chapters"),
                                tag = "arena_tab_chapters",
                                onClick = { onSelectTab(ArenaTab.CHAPTERS) },
                                modifier = Modifier.weight(1f)
                            )
                            ArenaModeTabButton(
                                selected = activeTab == ArenaTab.NCERT,
                                icon = Icons.AutoMirrored.Rounded.MenuBook,
                                label = "NCERT",
                                tag = "arena_tab_ncert",
                                onClick = { onSelectTab(ArenaTab.NCERT) },
                                modifier = Modifier.weight(1f)
                            )
                            ArenaModeTabButton(
                                selected = activeTab == ArenaTab.MODEL_PAPERS,
                                icon = Icons.Rounded.Description,
                                label = I18n.t(lang, "मॉडल पेपर", "Papers '27"),
                                tag = "arena_tab_papers",
                                onClick = { onSelectTab(ArenaTab.MODEL_PAPERS) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Active Tab Content
                when (activeTab) {
                    ArenaTab.CHAPTERS -> {
                        syllabusBankItems(
                            lang = lang,
                            selectedClass = selectedClass,
                            selectedSubject = selectedSubject,
                            bookmarksOnly = bookmarksOnly,
                            syllabus = syllabus,
                            chapterBankMeta = chapterBankMeta,
                            preloadedBankIndex = preloadedBankIndex,
                            bookmarkedSet = bookmarkedSet,
                            onSelectSubject = onSelectSubject,
                            onToggleBookmarksOnly = onToggleBookmarksOnly,
                            onToggleBookmark = onToggleBookmark,
                            onStartPractice = onStartChapterPractice
                        )
                    }
                    ArenaTab.NCERT -> {
                        ncertBankItems(
                            lang = lang,
                            selectedClass = selectedClass,
                            selectedSubject = selectedSubject,
                            syllabus = syllabus,
                            ncertMeta = ncertMeta,
                            preloadedNcertIndex = preloadedNcertIndex,
                            onSelectSubject = onSelectSubject,
                            onOpenNcertChapter = onOpenNcertChapter
                        )
                    }
                    ArenaTab.MODEL_PAPERS -> {
                        modelPapersItems(
                            lang = lang,
                            selectedClass = selectedClass,
                            papers = modelPapers,
                            onOpenPaper = onOpenModelPaper
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }

        // Busy AI / Loading Modal Overlay
        AnimatedVisibility(visible = !busyMessage.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 360.dp)
                        .testTag("busy_loading_dialog")
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(
                            color = IndigoPrimary,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = busyMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArenaModeTabButton(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) IndigoPrimary else Color.Transparent,
        modifier = modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .height(48.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LiveRoomHeroCard(
    room: QuizRoom,
    lang: Language,
    onJoinLive: () -> Unit,
    onQuickPractice: () -> Unit
) {
    val status = I18n.getQuizStatus(room)
    val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "pulse_alpha"
    )

    Surface(
        modifier = Modifier
            .width(305.dp)
            .testTag("live_room_card_${room.roomCode}"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (status == QuizStatus.LIVE) IndigoPrimary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline
        ),
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = when (status) {
                        QuizStatus.LIVE -> CrimsonSoft
                        QuizStatus.UPCOMING -> AmberSoft
                        QuizStatus.COMPLETED -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (status == QuizStatus.LIVE) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .alpha(pulseAlpha)
                                    .clip(CircleShape)
                                    .background(CrimsonLive)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = AmberStreak,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = when (status) {
                                QuizStatus.LIVE -> "LIVE NOW"
                                QuizStatus.UPCOMING -> "SCHEDULED ${room.scheduledTime}"
                                QuizStatus.COMPLETED -> I18n.t(lang, "पूर्ण", "PRACTICE")
                            },
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = when (status) {
                                QuizStatus.LIVE -> CrimsonLive
                                QuizStatus.UPCOMING -> Color(0xFFB45309)
                                QuizStatus.COMPLETED -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = IndigoSoft
                ) {
                    Text(
                        text = room.roomCode,
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = IndigoDeep,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = I18n.subjectLabel(room.subject, lang) + " · Ch ${room.chapterNumber}",
                style = MaterialTheme.typography.labelMedium,
                color = IndigoPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (lang == Language.HI) room.title_hi else room.title_en,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${room.questionCount} Qs · ${room.timePerQuestion}s/Q",
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onJoinLive,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("join_live_${room.roomCode}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = I18n.t(lang, "लाइव जुड़ें", "Join Live"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                OutlinedButton(
                    onClick = onQuickPractice,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("quick_practice_${room.roomCode}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = I18n.t(lang, "अभ्यास", "Practice"),
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = I18n.t(lang, "अभ्यास", "Practice"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
