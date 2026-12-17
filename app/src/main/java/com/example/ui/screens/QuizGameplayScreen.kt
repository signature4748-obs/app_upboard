package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.I18n
import com.example.data.QuizAudioPlayer
import com.example.model.ActiveQuizSession
import com.example.model.CompletedQuizResult
import com.example.model.Language
import com.example.model.QuizMode
import com.example.ui.components.MathText
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CrimsonLive
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HindiFontFamily
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizGameplayScreen(
    session: ActiveQuizSession,
    lang: Language,
    soundEnabled: Boolean,
    isChapterBookmarked: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleBookmark: ((String) -> Unit)?,
    onFinish: (CompletedQuizResult) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onExit() }

    val context = LocalContext.current
    val questions = session.quiz.questions
    val totalCount = questions.size.coerceAtLeast(1)
    val isLiveTimed = session.quiz.modeEnum() == QuizMode.LIVE
    val perQuestionSeconds = session.quiz.timePerQuestion.coerceIn(15, 60)

    var currentIndex by remember(session) { mutableIntStateOf(0) }
    val selectedAnswers = remember(session) { mutableStateMapOf<Int, Int>() }
    val speedBonuses = remember(session) { mutableStateMapOf<Int, Int>() }
    val questionRatings = remember(session) { mutableStateMapOf<Int, Boolean>() }

    var showNavigator by remember { mutableStateOf(false) }
    var showHint by remember(currentIndex) { mutableStateOf(false) }
    var questionRemainingSec by remember(session, currentIndex) { mutableIntStateOf(perQuestionSeconds) }
    var totalElapsedSec by remember(session) { mutableIntStateOf(0) }

    val currentQ = questions.getOrNull(currentIndex)
    val chosenIdx = selectedAnswers[currentIndex]
    val hasAnsweredCurrent = chosenIdx != null

    // Total elapsed stopwatch
    LaunchedEffect(session) {
        while (true) {
            delay(1000L)
            totalElapsedSec += 1
        }
    }

    // Per-question countdown when in timed live mode and current question unanswered
    LaunchedEffect(session, currentIndex, hasAnsweredCurrent) {
        if (!isLiveTimed || hasAnsweredCurrent || currentQ == null) return@LaunchedEffect
        questionRemainingSec = perQuestionSeconds
        while (questionRemainingSec > 0 && selectedAnswers[currentIndex] == null) {
            delay(1000L)
            questionRemainingSec -= 1
        }
        if (questionRemainingSec <= 0 && selectedAnswers[currentIndex] == null) {
            // Mark timed-out with -1 so explanation reveals and advances cleanly
            selectedAnswers[currentIndex] = -1
            if (soundEnabled) QuizAudioPlayer.playIncorrect()
        }
    }

    fun submitQuiz() {
        var correct = 0
        var base = 0
        var bonus = 0
        questions.forEachIndexed { idx, q ->
            val picked = selectedAnswers[idx]
            if (picked != null && picked == q.correctIndex) {
                correct += 1
                base += if (isLiveTimed) 100 else 25
                bonus += speedBonuses[idx] ?: 0
            }
        }
        val accuracy = ((correct.toFloat() / totalCount.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        onFinish(
            CompletedQuizResult(
                session = session,
                score = base + bonus,
                baseScore = base,
                speedBonus = bonus,
                correctCount = correct,
                totalQuestions = totalCount,
                accuracy = accuracy,
                timeTaken = totalElapsedSec,
                selectedAnswers = selectedAnswers.toMap()
            )
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onExit,
                            modifier = Modifier.testTag("quiz_exit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = I18n.t(lang, "बाहर निकलें", "Exit")
                            )
                        }
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (session.officialAttempt) CrimsonSoft else IndigoSoft
                                ) {
                                    Text(
                                        text = if (session.officialAttempt) {
                                            I18n.t(lang, "आधिकारिक लाइव", "OFFICIAL LIVE")
                                        } else {
                                            I18n.t(lang, "अभ्यास मोड", "PRACTICE")
                                        },
                                        fontFamily = MonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (session.officialAttempt) CrimsonLive else IndigoDeep,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "${currentIndex + 1}/$totalCount",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (lang == Language.HI) session.quiz.title_hi else session.quiz.title_en,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (session.chapterKey != null && onToggleBookmark != null) {
                            IconButton(
                                onClick = { onToggleBookmark(session.chapterKey) },
                                modifier = Modifier.testTag("quiz_bookmark_button")
                            ) {
                                Icon(
                                    imageVector = if (isChapterBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = I18n.t(lang, "बुकमार्क", "Bookmark"),
                                    tint = if (isChapterBookmarked) AmberStreak else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("quiz_sound_toggle")
                        ) {
                            Icon(
                                imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = I18n.t(lang, "ध्वनि", "Sound"),
                                tint = IndigoPrimary
                            )
                        }

                        IconButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("quiz_lang_toggle")
                        ) {
                            Text(
                                text = if (lang == Language.HI) "अ/A" else "A/अ",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = IndigoPrimary
                            )
                        }

                        IconButton(
                            onClick = {
                                val title = if (lang == Language.HI) session.quiz.title_hi else session.quiz.title_en
                                val shareText = "UP Board Arena: $title (${session.quiz.roomCode}) — Class ${session.quiz.classLevel} ${session.quiz.subject}"
                                runCatching {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, null))
                                }
                            },
                            modifier = Modifier.testTag("quiz_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = I18n.t(lang, "साझा करें", "Share"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Progress + Timer Bar
                    val progressFrac by animateFloatAsState(
                        targetValue = if (isLiveTimed) {
                            (questionRemainingSec.toFloat() / perQuestionSeconds.toFloat()).coerceIn(0f, 1f)
                        } else {
                            ((currentIndex + 1).toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
                        },
                        animationSpec = tween(250),
                        label = "quiz_progress"
                    )
                    LinearProgressIndicator(
                        progress = { progressFrac },
                        color = if (isLiveTimed && questionRemainingSec <= 5) CrimsonLive else IndigoPrimary,
                        trackColor = IndigoSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        if (currentQ == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(I18n.t(lang, "कोई प्रश्न उपलब्ध नहीं है।", "No questions available."))
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Timer & Navigator Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isLiveTimed && questionRemainingSec <= 5) CrimsonSoft else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = if (isLiveTimed && questionRemainingSec <= 5) CrimsonLive else IndigoPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isLiveTimed) {
                                "${questionRemainingSec}s"
                            } else {
                                I18n.formatDuration(totalElapsedSec)
                            },
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isLiveTimed && questionRemainingSec <= 5) CrimsonLive else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    onClick = { showNavigator = !showNavigator },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.testTag("quiz_navigator_toggle")
                ) {
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = null,
                            tint = IndigoPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = I18n.t(lang, "प्रश्न ${currentIndex + 1}/$totalCount", "Q ${currentIndex + 1}/$totalCount"),
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Collapsible Question Navigator Grid
            AnimatedVisibility(visible = showNavigator) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    FlowRow(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        questions.forEachIndexed { idx, q ->
                            val ans = selectedAnswers[idx]
                            val bg = when {
                                idx == currentIndex -> IndigoPrimary
                                ans == null -> MaterialTheme.colorScheme.surfaceVariant
                                ans == q.correctIndex -> EmeraldSoft
                                else -> CrimsonSoft
                            }
                            val fg = when {
                                idx == currentIndex -> Color.White
                                ans == null -> MaterialTheme.colorScheme.onSurface
                                ans == q.correctIndex -> Color(0xFF047857)
                                else -> CrimsonLive
                            }
                            Surface(
                                onClick = {
                                    currentIndex = idx
                                    showNavigator = false
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = bg,
                                modifier = Modifier.size(48.dp).testTag("nav_q_$idx")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = fg,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Question Card
            val qPrompt = if (lang == Language.HI) {
                currentQ.question_hi.ifBlank { currentQ.question_en }
            } else {
                currentQ.question_en.ifBlank { currentQ.question_hi }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = I18n.t(lang, "प्रश्न ${currentIndex + 1}", "Question ${currentIndex + 1}"),
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = IndigoPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MathText(
                        text = qPrompt,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = if (lang == Language.HI) HindiFontFamily else MaterialTheme.typography.titleLarge.fontFamily
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Collapsible Non-Spoiler Hint
            if (!hasAnsweredCurrent) {
                Surface(
                    onClick = { showHint = !showHint },
                    shape = RoundedCornerShape(14.dp),
                    color = AmberSoft,
                    border = BorderStroke(1.dp, AmberStreak.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().testTag("quiz_hint_toggle")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = AmberStreak,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (showHint) {
                                    I18n.t(lang, "संकेत छिपाएँ", "Hide Hint")
                                } else {
                                    I18n.t(lang, "संकेत देखें (बिना उत्तर बताए)", "Need a Hint?")
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFB45309)
                            )
                        }
                        AnimatedVisibility(visible = showHint) {
                            MathText(
                                text = I18n.buildQuestionHint(currentQ, lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }

            // Options A-D
            val options = if (lang == Language.HI) currentQ.options_hi else currentQ.options_en
            val letters = listOf("A", "B", "C", "D")
            options.take(4).forEachIndexed { optIdx, rawText ->
                val isSelected = chosenIdx == optIdx
                val isCorrect = optIdx == currentQ.correctIndex
                val showResult = hasAnsweredCurrent

                val cardBg = when {
                    !showResult -> MaterialTheme.colorScheme.surface
                    isCorrect -> EmeraldSoft
                    isSelected -> CrimsonSoft
                    else -> MaterialTheme.colorScheme.surface
                }
                val cardBorder = when {
                    !showResult -> MaterialTheme.colorScheme.outline
                    isCorrect -> EmeraldSuccess
                    isSelected -> CrimsonLive
                    else -> MaterialTheme.colorScheme.outline
                }
                val badgeBg = when {
                    !showResult -> IndigoSoft
                    isCorrect -> EmeraldSuccess
                    isSelected -> CrimsonLive
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val badgeText = when {
                    !showResult -> IndigoDeep
                    isCorrect || isSelected -> Color.White
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !hasAnsweredCurrent) {
                            selectedAnswers[currentIndex] = optIdx
                            if (optIdx == currentQ.correctIndex) {
                                if (isLiveTimed) {
                                    val bonus = ((questionRemainingSec.toFloat() / perQuestionSeconds.toFloat()) * 50f)
                                        .roundToInt().coerceIn(0, 50)
                                    speedBonuses[currentIndex] = bonus
                                }
                                if (soundEnabled) QuizAudioPlayer.playCorrect()
                            } else {
                                if (soundEnabled) QuizAudioPlayer.playIncorrect()
                            }
                        }
                        .testTag("quiz_option_$optIdx"),
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(if (showResult && (isCorrect || isSelected)) 2.dp else 1.dp, cardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(badgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letters.getOrElse(optIdx) { "${optIdx + 1}" },
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeText
                                )
                            }
                            MathText(
                                text = rawText,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = if (lang == Language.HI) HindiFontFamily else MaterialTheme.typography.bodyLarge.fontFamily
                                ),
                                fontWeight = if (showResult && isCorrect) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (showResult && isCorrect) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Explanation inside the correct option card once answered
                        if (showResult && isCorrect) {
                            val exp = (if (lang == Language.HI) currentQ.explanation_hi else currentQ.explanation_en)
                                .ifBlank { if (lang == Language.HI) currentQ.explanation_en else currentQ.explanation_hi }
                            if (exp.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    MathText(
                                        text = exp,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = if (lang == Language.HI) HindiFontFamily else MaterialTheme.typography.bodySmall.fontFamily
                                        ),
                                        color = Color(0xFF065F46),
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quality Rating Bar after answering
            AnimatedVisibility(visible = hasAnsweredCurrent) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = I18n.t(lang, "क्या यह प्रश्न उपयोगी था?", "Was this question helpful?"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val rating = questionRatings[currentIndex]
                        IconButton(
                            onClick = { questionRatings[currentIndex] = true },
                            modifier = Modifier.testTag("rate_up_$currentIndex")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ThumbUp,
                                contentDescription = "Helpful",
                                tint = if (rating == true) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { questionRatings[currentIndex] = false },
                            modifier = Modifier.testTag("rate_down_$currentIndex")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ThumbDown,
                                contentDescription = "Needs improvement",
                                tint = if (rating == false) CrimsonLive else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Navigation Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (currentIndex > 0) {
                    OutlinedButton(
                        onClick = { currentIndex -= 1 },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("quiz_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(I18n.t(lang, "पिछला", "Prev"))
                    }
                }

                val isLast = currentIndex >= totalCount - 1
                Button(
                    onClick = {
                        if (isLast) submitQuiz() else currentIndex += 1
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLast) EmeraldSuccess else IndigoPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag(if (isLast) "quiz_finish_button" else "quiz_next_button")
                ) {
                    Text(
                        text = if (isLast) {
                            I18n.t(lang, "परिणाम देखें", "Finish & See Score")
                        } else {
                            I18n.t(lang, "अगला प्रश्न", "Next Question")
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (isLast) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
