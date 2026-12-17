package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.I18n
import com.example.model.ClassLevel
import com.example.model.Language
import com.example.model.StudentRecord
import com.example.model.SyllabusChapter
import com.example.ui.components.StudentProgressChart
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CrimsonLive
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MonoFontFamily

@Composable
fun StudentProfileModal(
    lang: Language,
    isOnboarding: Boolean,
    profile: StudentRecord?,
    defaultName: String,
    defaultEmail: String,
    selectedClass: ClassLevel,
    syllabus: List<SyllabusChapter>,
    onSaveProfile: (String, String, ClassLevel) -> Unit,
    onPracticeChapter: (SyllabusChapter) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }

    var nameInput by remember(profile?.studentName, defaultName) {
        mutableStateOf(profile?.studentName?.ifBlank { defaultName } ?: defaultName)
    }
    var rollInput by remember(profile?.rollNumber) {
        mutableStateOf(profile?.rollNumber.orEmpty())
    }
    var classChoice by remember(profile?.classLevel, selectedClass) {
        mutableStateOf(profile?.classLevelEnum() ?: selectedClass)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val historyDates = remember(profile?.recentHistory) {
        profile?.recentHistory?.mapNotNull { it.playedAt.take(10).takeIf { d -> d.length == 10 } }?.toSet()
            ?: emptySet()
    }
    val sevenDays = remember(historyDates, profile?.lastStudyDate, lang) {
        I18n.getLast7DaysActivity(historyDates, profile?.lastStudyDate.orEmpty(), lang)
    }
    val bookmarkedChapters = remember(profile?.bookmarkedChapters, syllabus) {
        val keys = profile?.bookmarkedChapters.orEmpty()
        keys.mapNotNull { k -> syllabus.firstOrNull { it.chapterKey == k } }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isOnboarding) {
                                I18n.t(lang, "स्वागत है! अपनी प्रोफ़ाइल सेट करें", "Welcome! Complete Your Profile")
                            } else {
                                I18n.t(lang, "छात्र प्रोफ़ाइल व प्रगति", "Student Profile & Analytics")
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (defaultEmail.isNotBlank()) {
                            Text(
                                text = defaultEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("profile_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = I18n.t(lang, "बंद करें", "Close")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Daily Study Streak Card
            if (!isOnboarding || (profile?.currentStreak ?: 0) > 0) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = AmberSoft,
                        border = BorderStroke(1.dp, AmberStreak.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = AmberStreak,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column {
                                        Text(
                                            text = I18n.t(
                                                lang,
                                                "${profile?.currentStreak ?: 0} दिन की अध्ययन स्ट्रीक",
                                                "${profile?.currentStreak ?: 0}-Day Study Streak"
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF92400E)
                                        )
                                        Text(
                                            text = I18n.t(
                                                lang,
                                                "सर्वश्रेष्ठ: ${profile?.longestStreak ?: 0} दिन",
                                                "Best streak: ${profile?.longestStreak ?: 0} days"
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFB45309)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                sevenDays.forEach { day ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        day.completed -> AmberStreak
                                                        day.isToday -> Color.White
                                                        else -> Color.White.copy(alpha = 0.65f)
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = day.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (day.completed) Color.White else Color(0xFF92400E)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3 KPI Cards
            if (profile != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileStatBox(
                            label = I18n.t(lang, "क्विज़", "Quizzes"),
                            value = "${profile.totalQuizzesTaken}",
                            modifier = Modifier.weight(1f)
                        )
                        ProfileStatBox(
                            label = I18n.t(lang, "सटीकता", "Accuracy"),
                            value = "${profile.overallAccuracy()}%",
                            modifier = Modifier.weight(1f)
                        )
                        ProfileStatBox(
                            label = I18n.t(lang, "सर्वश्रेष्ठ", "Best"),
                            value = "${profile.bestScore}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Progress Chart
                item {
                    StudentProgressChart(
                        history = profile.recentHistory,
                        lang = lang
                    )
                }
            }

            // Editable Profile Form
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = I18n.t(lang, "व्यक्तिगत विवरण", "Student Details"),
                            style = MaterialTheme.typography.titleMedium
                        )

                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = {
                                nameInput = it.take(80)
                                validationError = null
                            },
                            label = { Text(I18n.t(lang, "पूरा नाम", "Full Name")) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input")
                        )

                        OutlinedTextField(
                            value = rollInput,
                            onValueChange = { rollInput = it.take(40) },
                            label = { Text(I18n.t(lang, "रोल नंबर / कक्षा ID (वैकल्पिक)", "Roll Number / ID (Optional)")) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_roll_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClassLevel.entries.forEach { cls ->
                                val selected = classChoice == cls
                                Surface(
                                    onClick = { classChoice = cls },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) IndigoPrimary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_class_${cls.value}")
                                ) {
                                    Box(
                                        modifier = Modifier.height(48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (cls == ClassLevel.TEN) {
                                                I18n.t(lang, "कक्षा 10वीं", "Class 10th")
                                            } else {
                                                I18n.t(lang, "कक्षा 12वीं", "Class 12th")
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        if (!validationError.isNullOrBlank()) {
                            Text(
                                text = validationError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonLive
                            )
                        }

                        Button(
                            onClick = {
                                val trimmed = nameInput.trim()
                                if (trimmed.isEmpty()) {
                                    validationError = I18n.t(lang, "कृपया अपना नाम दर्ज करें।", "Please enter your name.")
                                } else {
                                    onSaveProfile(trimmed, rollInput.trim(), classChoice)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("profile_save_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = I18n.t(lang, "प्रोफ़ाइल सहेजें", "Save Profile"),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Bookmarked Chapters
            if (bookmarkedChapters.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = AmberStreak)
                        Text(
                            text = I18n.t(lang, "बुकमार्क किए गए अध्याय (${bookmarkedChapters.size})", "Bookmarked Chapters (${bookmarkedChapters.size})"),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                items(bookmarkedChapters, key = { "bk_${it.chapterKey}" }) { ch ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPracticeChapter(ch) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${I18n.subjectLabel(ch.subject, lang)} · Ch ${ch.chapterNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IndigoPrimary
                                )
                                Text(
                                    text = if (lang == Language.HI) ch.title_hi else ch.title_en,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = EmeraldSuccess
                            )
                        }
                    }
                }
            }

            // Recent History
            val history = profile?.recentHistory.orEmpty()
            if (history.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = IndigoPrimary)
                        Text(
                            text = I18n.t(lang, "हाल का अभ्यास (${history.size})", "Recent History (${history.size})"),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                items(history.take(20)) { entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (lang == Language.HI) entry.title_hi else entry.title_en,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${I18n.subjectLabel(entry.subject, lang)} · ${entry.correctCount}/${entry.totalQuestions} (${entry.accuracy}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = EmeraldSoft) {
                                Text(
                                    text = "${entry.score}",
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF047857),
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Sign Out / Switch Google Account
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CrimsonLive.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("profile_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = CrimsonLive,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = I18n.t(lang, "Google खाता बदलें / साइन आउट", "Switch Account / Sign Out"),
                        color = CrimsonLive,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleMedium,
                color = IndigoPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
