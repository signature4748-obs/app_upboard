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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.I18n
import com.example.model.ClassLevel
import com.example.model.Language
import com.example.model.NcertChapterDoc
import com.example.model.NcertChapterMeta
import com.example.model.NcertIndexMeta
import com.example.model.NcertQuestion
import com.example.model.SyllabusChapter
import com.example.ui.components.MathText
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HindiFontFamily
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MonoFontFamily

fun LazyListScope.ncertBankItems(
    lang: Language,
    selectedClass: ClassLevel,
    selectedSubject: String,
    syllabus: List<SyllabusChapter>,
    ncertMeta: Map<String, NcertChapterMeta>,
    preloadedNcertIndex: Map<String, NcertIndexMeta>,
    onSelectSubject: (String) -> Unit,
    onOpenNcertChapter: (SyllabusChapter) -> Unit
) {
    val subjects = I18n.classSubjects(selectedClass.value)
    val chapters = syllabus.filter { ch ->
        ch.classLevel == selectedClass.value && (selectedSubject == "All" || ch.subject == selectedSubject)
    }

    item {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(subjects, key = { "ncert_$it" }) { subj ->
                val active = selectedSubject == subj
                Surface(
                    onClick = { onSelectSubject(subj) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) IndigoPrimary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (active) IndigoPrimary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.testTag("ncert_subject_chip_${subj.lowercase().replace(" ", "_")}")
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

    items(chapters, key = { "ncert_${it.chapterKey}" }) { chapter ->
        val cloud = ncertMeta[chapter.chapterKey]
        val local = preloadedNcertIndex[chapter.chapterKey]
        val intextCount = maxOf(cloud?.intextCount ?: 0, local?.intextCount ?: 0)
        val exerciseCount = maxOf(cloud?.exerciseCount ?: 0, local?.exerciseCount ?: 0)
        val ready = exerciseCount > 0

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ncert_card_${chapter.chapterKey}"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(shape = RoundedCornerShape(8.dp), color = IndigoSoft) {
                        Text(
                            text = "${I18n.subjectLabel(chapter.subject, lang)} · Ch ${chapter.chapterNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = IndigoDeep,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (ready) {
                        Surface(shape = RoundedCornerShape(8.dp), color = EmeraldSoft) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = I18n.t(
                                        lang,
                                        "$intextCount पाठ · $exerciseCount अभ्यास",
                                        "$intextCount In-Text · $exerciseCount Ex"
                                    ),
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF047857)
                                )
                            }
                        }
                    } else {
                        Surface(shape = RoundedCornerShape(8.dp), color = AmberSoft) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = AmberStreak,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = I18n.t(lang, "AI NCERT समाधान", "AI Solutions"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFB45309)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (lang == Language.HI) chapter.title_hi else chapter.title_en,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onOpenNcertChapter(chapter) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_ncert_${chapter.chapterKey}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = I18n.t(lang, "NCERT प्रश्न व उत्तर खोलें", "Open NCERT Questions & Answers"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun NcertChapterReaderScreen(
    doc: NcertChapterDoc,
    lang: Language,
    onToggleLanguage: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var filter by remember { mutableStateOf("all") } // "all" | "intext" | "exercise"
    var showAllAnswers by remember { mutableStateOf(true) }
    val expandedState = remember(doc.chapterKey, showAllAnswers) {
        mutableStateMapOf<String, Boolean>().apply {
            (doc.intextQuestions + doc.exerciseQuestions).forEach { q ->
                put(q.id, showAllAnswers)
            }
        }
    }

    val displayed = remember(doc, filter) {
        when (filter) {
            "intext" -> doc.intextQuestions.map { it to true }
            "exercise" -> doc.exerciseQuestions.map { it to false }
            else -> doc.intextQuestions.map { it to true } + doc.exerciseQuestions.map { it to false }
        }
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
                        onClick = onBack,
                        modifier = Modifier.testTag("ncert_reader_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = I18n.t(lang, "वापस", "Back")
                        )
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                        Text(
                            text = "${I18n.subjectLabel(doc.subject, lang)} · Ch ${doc.chapterNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            color = IndigoPrimary
                        )
                        Text(
                            text = if (lang == Language.HI) doc.title_hi else doc.title_en,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onToggleLanguage,
                        modifier = Modifier.testTag("ncert_reader_lang_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = I18n.t(lang, "भाषा बदलें", "Switch Language"),
                            tint = IndigoPrimary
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val allCount = doc.intextQuestions.size + doc.exerciseQuestions.size
                        listOf(
                            "all" to I18n.t(lang, "सभी ($allCount)", "All ($allCount)"),
                            "intext" to I18n.t(lang, "पाठ के भीतर (${doc.intextQuestions.size})", "In-Text (${doc.intextQuestions.size})"),
                            "exercise" to I18n.t(lang, "अभ्यास (${doc.exerciseQuestions.size})", "Exercise (${doc.exerciseQuestions.size})")
                        ).forEach { (key, label) ->
                            val active = filter == key
                            Surface(
                                onClick = { filter = key },
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) IndigoPrimary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (active) IndigoPrimary else MaterialTheme.colorScheme.outline),
                                modifier = Modifier.testTag("ncert_filter_$key")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = { showAllAnswers = !showAllAnswers },
                        modifier = Modifier.testTag("ncert_toggle_all_answers")
                    ) {
                        Icon(
                            imageVector = if (showAllAnswers) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = I18n.t(lang, "उत्तर दिखाएं/छिपाएं", "Toggle All Answers"),
                            tint = IndigoPrimary
                        )
                    }
                }
            }

            itemsIndexed(displayed, key = { idx, pair -> "${pair.first.id}_$idx" }) { idx, (q, isIntext) ->
                val expanded = expandedState[q.id] ?: showAllAnswers
                NcertQuestionCard(
                    index = idx + 1,
                    question = q,
                    isIntext = isIntext,
                    lang = lang,
                    expanded = expanded,
                    onToggle = { expandedState[q.id] = !expanded }
                )
            }
        }
    }
}

@Composable
private fun NcertQuestionCard(
    index: Int,
    question: NcertQuestion,
    isIntext: Boolean,
    lang: Language,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val label = if (lang == Language.HI) question.label_hi else question.label_en
    val qText = if (lang == Language.HI) question.question_hi else question.question_en
    val aText = if (lang == Language.HI) question.answer_hi else question.answer_en

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag("ncert_q_card_${question.id}"),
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
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isIntext) AmberSoft else IndigoSoft
                ) {
                    Text(
                        text = "$index · $label",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isIntext) Color(0xFFB45309) else IndigoDeep,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = I18n.t(lang, "विस्तार करें", "Expand"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            MathText(
                text = qText,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = if (lang == Language.HI) HindiFontFamily else MaterialTheme.typography.titleSmall.fontFamily
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldSoft,
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.25f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = I18n.t(lang, "उत्तर / हल:", "Solution:"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF047857)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            MathText(
                                text = aText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = if (lang == Language.HI) HindiFontFamily else MaterialTheme.typography.bodyMedium.fontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
