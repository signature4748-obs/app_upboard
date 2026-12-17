package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.I18n
import com.example.model.CompletedQuizResult
import com.example.model.Language
import com.example.model.LeaderboardAttempt
import com.example.repository.QuizRepository
import com.example.ui.components.MathText
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CrimsonLive
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MonoFontFamily

@Composable
fun ScorecardLeaderboardScreen(
    result: CompletedQuizResult,
    lang: Language,
    currentUid: String,
    quizRepo: QuizRepository,
    onReplayPractice: () -> Unit,
    onBackToArena: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackToArena() }

    val leaderboard by remember(result.session.quiz.roomCode) {
        quizRepo.observeLeaderboard(result.session.quiz.roomCode)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var reviewExpanded by remember { mutableStateOf(false) }

    val rankLabel = when {
        result.accuracy >= 90 -> I18n.t(lang, "स्वर्ण रैंक · उत्कृष्ट!", "Gold Rank · Outstanding!")
        result.accuracy >= 70 -> I18n.t(lang, "रजत रैंक · शाबाश!", "Silver Rank · Great Work!")
        result.accuracy >= 45 -> I18n.t(lang, "अच्छा प्रयास · अभ्यास जारी रखें", "Good Effort · Keep Going!")
        else -> I18n.t(lang, "पुनः अभ्यास करें", "Practice Again & Master It!")
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackToArena,
                        modifier = Modifier.testTag("scorecard_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = I18n.t(lang, "वापस", "Back")
                        )
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                        Text(
                            text = I18n.t(lang, "क्विज़ परिणाम व लीडरबोर्ड", "Scorecard & Leaderboard"),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (lang == Language.HI) result.session.quiz.title_hi else result.session.quiz.title_en,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
            // Hero Rank Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 4.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(listOf(IndigoDeep, IndigoPrimary))
                            )
                            .padding(20.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = Color(0xFFFDE047),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = rankLabel,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${result.score} pts",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color(0xFFFDE047)
                            )
                            if (result.speedBonus > 0) {
                                Text(
                                    text = "${result.baseScore} + ${result.speedBonus} ${I18n.t(lang, "स्पीड बोनस", "speed bonus")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            // 4 KPI Cards
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiMetricCard(
                            label = I18n.t(lang, "सटीकता", "Accuracy"),
                            value = "${result.accuracy}%",
                            accent = if (result.accuracy >= 70) EmeraldSuccess else IndigoPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            label = I18n.t(lang, "सही उत्तर", "Correct"),
                            value = "${result.correctCount}/${result.totalQuestions}",
                            accent = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiMetricCard(
                            label = I18n.t(lang, "समय", "Time Taken"),
                            value = I18n.formatDuration(result.timeTaken),
                            accent = IndigoPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            label = I18n.t(lang, "रूम / मोड", "Room / Mode"),
                            value = result.session.quiz.roomCode.take(14),
                            accent = IndigoDeep,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReplayPractice,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("scorecard_replay_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(I18n.t(lang, "पुनः अभ्यास", "Play Again"))
                    }
                    Button(
                        onClick = onBackToArena,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("scorecard_arena_button")
                    ) {
                        Text(I18n.t(lang, "होम पर जाएँ", "Back to Arena"))
                    }
                }
            }

            // Answer Review Accordion
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { reviewExpanded = !reviewExpanded }
                        .testTag("scorecard_review_toggle"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = IndigoPrimary
                            )
                            Text(
                                text = I18n.t(lang, "उत्तर समीक्षा (${result.totalQuestions} प्रश्न)", "Answer Review (${result.totalQuestions} Qs)"),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Icon(
                            imageVector = if (reviewExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null
                        )
                    }
                }
            }

            if (reviewExpanded) {
                itemsIndexed(result.session.quiz.questions) { idx, q ->
                    val picked = result.selectedAnswers[idx]
                    val isRight = picked == q.correctIndex
                    val qText = if (lang == Language.HI) q.question_hi else q.question_en
                    val opts = if (lang == Language.HI) q.options_hi else q.options_en
                    val exp = if (lang == Language.HI) q.explanation_hi else q.explanation_en

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isRight) EmeraldSuccess.copy(alpha = 0.45f) else CrimsonLive.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Q${idx + 1} · ${if (isRight) I18n.t(lang, "सही", "Correct") else I18n.t(lang, "गलत / छूटा", "Incorrect")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isRight) EmeraldSuccess else CrimsonLive
                            )
                            MathText(
                                text = qText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (picked != null && picked >= 0 && picked != q.correctIndex) {
                                Text(
                                    text = "${I18n.t(lang, "आपका उत्तर:", "Yours:")} ${opts.getOrNull(picked).orEmpty()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrimsonLive
                                )
                            }
                            Text(
                                text = "${I18n.t(lang, "सही उत्तर:", "Correct:")} ${opts.getOrNull(q.correctIndex).orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccess
                            )
                            if (exp.isNotBlank()) {
                                MathText(
                                    text = exp,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Live Firestore Leaderboard Section (for official rooms)
            if (result.session.officialAttempt || leaderboard.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Leaderboard,
                            contentDescription = null,
                            tint = IndigoPrimary
                        )
                        Text(
                            text = I18n.t(lang, "लाइव रूम लीडरबोर्ड", "Real-Time Room Leaderboard"),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                if (leaderboard.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = I18n.t(
                                    lang,
                                    "लीडरबोर्ड अपडेट हो रहा है...",
                                    "Waiting for live room submissions..."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(leaderboard, key = { _, item -> item.id.ifBlank { "${item.userId}_${item.rollNumber}" } }) { idx, attempt ->
                        LeaderboardRowCard(
                            rank = idx + 1,
                            attempt = attempt,
                            isCurrentUser = attempt.userId == currentUid
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMetricCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LeaderboardRowCard(
    rank: Int,
    attempt: LeaderboardAttempt,
    isCurrentUser: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrentUser) IndigoSoft else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isCurrentUser) IndigoPrimary else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (rank <= 3) AmberSoft else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#$rank",
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (rank <= 3) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurface
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attempt.studentName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${attempt.rollNumber} · ${attempt.accuracy}% · ${I18n.formatDuration(attempt.timeTaken)}",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${attempt.score}",
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleMedium,
                color = IndigoPrimary
            )
        }
    }
}
