package com.example.ui.admin

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.I18n
import com.example.model.ClassLevel
import com.example.model.Language
import com.example.model.QuizMode
import com.example.model.QuizQuestion
import com.example.model.QuizRoom
import com.example.model.SyllabusChapter
import com.example.repository.QuizRepository
import com.example.ui.theme.CrimsonLive
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.MonoFontFamily

@Composable
fun QuizBuilderModal(
    initialRoom: QuizRoom?,
    lang: Language,
    busy: Boolean,
    onSave: (QuizRoom, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val isEdit = initialRoom != null

    var roomCode by remember { mutableStateOf(initialRoom?.roomCode ?: "UP10NEW01") }
    var classLevel by remember { mutableStateOf(initialRoom?.classLevelEnum() ?: ClassLevel.TEN) }
    var subject by remember { mutableStateOf(initialRoom?.subject ?: "Science") }
    var chapterNumber by remember { mutableIntStateOf(initialRoom?.chapterNumber ?: 1) }
    var titleHi by remember { mutableStateOf(initialRoom?.title_hi ?: "रासायनिक अभिक्रियाएँ एवं समीकरण") }
    var titleEn by remember { mutableStateOf(initialRoom?.title_en ?: "Chemical Reactions and Equations") }
    var mode by remember { mutableStateOf(initialRoom?.modeEnum() ?: QuizMode.LIVE) }
    var scheduledDate by remember { mutableStateOf(initialRoom?.scheduledDate?.ifBlank { I18n.todayIso() } ?: I18n.todayIso()) }
    var scheduledTime by remember { mutableStateOf(initialRoom?.scheduledTime?.ifBlank { "18:00" } ?: "18:00") }
    var timePerQ by remember { mutableIntStateOf(initialRoom?.timePerQuestion ?: 30) }
    var active by remember { mutableStateOf(initialRoom?.active ?: true) }

    val questions = remember {
        mutableStateListOf<QuizQuestion>().apply {
            val base = initialRoom?.questions.orEmpty()
            if (base.isNotEmpty()) {
                addAll(base)
            } else {
                add(
                    QuizQuestion(
                        id = "q_1",
                        question_hi = "प्रकाश का वेग निर्वात में कितना होता है?",
                        question_en = "What is the speed of light in vacuum?",
                        options_hi = listOf("3×10⁸ m/s", "3×10⁶ m/s", "3×10⁵ m/s", "3×10⁷ m/s"),
                        options_en = listOf("3×10⁸ m/s", "3×10⁶ m/s", "3×10⁵ m/s", "3×10⁷ m/s"),
                        correctIndex = 0,
                        explanation_hi = "निर्वात में प्रकाश की चाल 3×10⁸ m/s होती है।",
                        explanation_en = "Speed of light in vacuum is 3×10⁸ m/s."
                    )
                )
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isEdit) "Edit Room ${initialRoom.roomCode}" else "Create Live Quiz Room",
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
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
                OutlinedTextField(
                    value = roomCode,
                    onValueChange = { if (!isEdit) roomCode = I18n.sanitizeRoomCode(it) },
                    enabled = !isEdit,
                    label = { Text("Room Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClassLevel.entries.forEach { cls ->
                        val selected = classLevel == cls
                        Surface(
                            onClick = { classLevel = cls },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) IndigoPrimary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(modifier = Modifier.height(48.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Class ${cls.value}",
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = chapterNumber.toString(),
                        onValueChange = { chapterNumber = it.toIntOrNull()?.coerceIn(1, 50) ?: 1 },
                        label = { Text("Chapter #") },
                        singleLine = true,
                        modifier = Modifier.width(100.dp)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = titleHi,
                    onValueChange = { titleHi = it },
                    label = { Text("Title (Hindi)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                OutlinedTextField(
                    value = titleEn,
                    onValueChange = { titleEn = it },
                    label = { Text("Title (English)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = scheduledDate,
                        onValueChange = { scheduledDate = it.take(10) },
                        label = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = scheduledTime,
                        onValueChange = { scheduledTime = it.take(5) },
                        label = { Text("HH:mm") },
                        singleLine = true,
                        modifier = Modifier.width(110.dp)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(I18n.t(lang, "लाइव सक्रिय", "Room Active"))
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }

            itemsIndexed(questions) { idx, q ->
                QuestionInlineEditorCard(
                    index = idx,
                    question = q,
                    onChange = { questions[idx] = it },
                    onRemove = if (questions.size > 1) {
                        { questions.removeAt(idx) }
                    } else null
                )
            }

            item {
                OutlinedButton(
                    onClick = {
                        questions.add(
                            QuizQuestion(
                                id = "q_${System.currentTimeMillis()}_${questions.size + 1}",
                                question_hi = "नया प्रश्न ${questions.size + 1}",
                                question_en = "New Question ${questions.size + 1}",
                                options_hi = listOf("विकल्प A", "विकल्प B", "विकल्प C", "विकल्प D"),
                                options_en = listOf("Option A", "Option B", "Option C", "Option D"),
                                correctIndex = 0
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add MCQ")
                }
            }

            item {
                Button(
                    onClick = {
                        onSave(
                            QuizRoom(
                                roomCode = I18n.sanitizeRoomCode(roomCode),
                                classLevel = classLevel.value,
                                subject = subject,
                                chapterNumber = chapterNumber,
                                title_hi = titleHi,
                                title_en = titleEn,
                                mode = mode.value,
                                scheduledDate = scheduledDate,
                                scheduledTime = scheduledTime,
                                timePerQuestion = timePerQ,
                                active = active,
                                questionCount = questions.size,
                                questions = questions.toList()
                            ),
                            isEdit
                        )
                    },
                    enabled = !busy && roomCode.length >= 3 && questions.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("quiz_builder_save")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isEdit) "Save Changes" else "Create Quiz Room")
                }
            }
        }
    }
}

@Composable
fun ChapterBankEditorModal(
    chapter: SyllabusChapter,
    initialQuestions: List<QuizQuestion>,
    lang: Language,
    busy: Boolean,
    onSave: (List<QuizQuestion>) -> Unit,
    onAppendAi: (List<QuizQuestion>, (List<QuizQuestion>) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val questions = remember(chapter.chapterKey, initialQuestions) {
        mutableStateListOf<QuizQuestion>().apply { addAll(initialQuestions) }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chapter Bank (${questions.size} Qs)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (lang == Language.HI) chapter.title_hi else chapter.title_en,
                            style = MaterialTheme.typography.bodySmall,
                            color = IndigoPrimary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onAppendAi(questions.toList()) { merged ->
                                questions.clear()
                                questions.addAll(merged)
                            }
                        },
                        enabled = !busy && questions.size < 150,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("+20 AI Qs")
                    }
                    Button(
                        onClick = { onSave(questions.toList()) },
                        enabled = !busy && questions.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("chapter_bank_save")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save (${questions.size})")
                    }
                }
            }

            itemsIndexed(questions) { idx, q ->
                QuestionInlineEditorCard(
                    index = idx,
                    question = q,
                    onChange = { questions[idx] = it },
                    onRemove = if (questions.size > 1) {
                        { questions.removeAt(idx) }
                    } else null
                )
            }
        }
    }
}

@Composable
fun LaunchLiveRoomModal(
    chapter: SyllabusChapter,
    lang: Language,
    busy: Boolean,
    onLaunch: (String, String, String, Int, Int, QuizMode) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val prefix = I18n.SUBJECT_PREFIX[chapter.subject] ?: "GEN"
    val clsNum = if (chapter.classLevel == "10th") "10" else "12"
    var roomCode by remember(chapter.chapterKey) {
        mutableStateOf("UP$clsNum$prefix${chapter.chapterNumber.toString().padStart(2, '0')}")
    }
    var scheduledDate by remember { mutableStateOf(I18n.todayIso()) }
    var scheduledTime by remember { mutableStateOf("18:00") }
    var timePerQ by remember { mutableIntStateOf(30) }
    var questionLimit by remember { mutableIntStateOf(20) }
    var mode by remember { mutableStateOf(QuizMode.LIVE) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = I18n.t(lang, "1-क्लिक लाइव रूम लॉन्च", "1-Click Launch Live Room"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (lang == Language.HI) chapter.title_hi else chapter.title_en,
                style = MaterialTheme.typography.titleSmall,
                color = IndigoPrimary
            )
            OutlinedTextField(
                value = roomCode,
                onValueChange = { roomCode = I18n.sanitizeRoomCode(it) },
                label = { Text("Room Code") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = scheduledDate,
                    onValueChange = { scheduledDate = it.take(10) },
                    label = { Text("YYYY-MM-DD") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = scheduledTime,
                    onValueChange = { scheduledTime = it.take(5) },
                    label = { Text("HH:mm") },
                    singleLine = true,
                    modifier = Modifier.width(110.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 45, 60).forEach { sec ->
                    val active = timePerQ == sec
                    Surface(
                        onClick = { timePerQ = sec },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) IndigoPrimary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(modifier = Modifier.height(48.dp), contentAlignment = Alignment.Center) {
                            Text("${sec}s", color = if (active) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
            OutlinedTextField(
                value = questionLimit.toString(),
                onValueChange = { questionLimit = it.toIntOrNull()?.coerceIn(5, 60) ?: 20 },
                label = { Text("Questions to pick (5-60)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onLaunch(roomCode, scheduledDate, scheduledTime, timePerQ, questionLimit, mode) },
                enabled = !busy && roomCode.length >= 3,
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("launch_live_confirm")
            ) {
                Text(I18n.t(lang, "लाइव रूम प्रकाशित करें", "Publish Live Room"))
            }
        }
    }
}

@Composable
fun RoomScoresModal(
    room: QuizRoom,
    lang: Language,
    quizRepo: QuizRepository,
    onResetLeaderboard: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    val attempts by remember(room.roomCode) {
        quizRepo.observeLeaderboard(room.roomCode)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Leaderboard · ${room.roomCode}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${attempts.size} submissions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val csv = buildString {
                                appendLine("Rank,Student,RollNumber,Score,Accuracy,TimeSec")
                                attempts.forEachIndexed { idx, a ->
                                    appendLine("${idx + 1},\"${a.studentName}\",\"${a.rollNumber}\",${a.score},${a.accuracy}%,${a.timeTaken}")
                                }
                            }
                            runCatching {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export CSV"))
                            }
                        },
                        enabled = attempts.isNotEmpty(),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export CSV")
                    }
                    OutlinedButton(
                        onClick = onResetLeaderboard,
                        enabled = attempts.isNotEmpty(),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CrimsonLive, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", color = CrimsonLive)
                    }
                }
            }

            if (attempts.isEmpty()) {
                item {
                    Text(
                        text = I18n.t(lang, "अभी तक कोई स्कोर नहीं है।", "No student attempts submitted yet."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                itemsIndexed(attempts) { idx, a ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("#${idx + 1} · ${a.studentName}", fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${a.rollNumber} · ${a.correctCount}/${a.totalQuestions} (${a.accuracy}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${a.score}",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = IndigoPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionInlineEditorCard(
    index: Int,
    question: QuizQuestion,
    onChange: (QuizQuestion) -> Unit,
    onRemove: (() -> Unit)?
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MCQ #${index + 1}",
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = IndigoPrimary
                )
                if (onRemove != null) {
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remove MCQ", tint = CrimsonLive)
                    }
                }
            }
            OutlinedTextField(
                value = question.question_hi,
                onValueChange = { onChange(question.copy(question_hi = it)) },
                label = { Text("Question (Hindi)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = question.question_en,
                onValueChange = { onChange(question.copy(question_en = it)) },
                label = { Text("Question (English)") },
                modifier = Modifier.fillMaxWidth()
            )
            (0 until 4).forEach { optIdx ->
                val isCorrect = question.correctIndex == optIdx
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = { onChange(question.copy(correctIndex = optIdx)) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isCorrect) IndigoPrimary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = listOf("A", "B", "C", "D")[optIdx],
                                color = if (isCorrect) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    OutlinedTextField(
                        value = question.options_hi.getOrElse(optIdx) { "" },
                        onValueChange = { v ->
                            val next = question.options_hi.toMutableList()
                            while (next.size < 4) next.add("")
                            next[optIdx] = v
                            onChange(question.copy(options_hi = next))
                        },
                        label = { Text("Opt ${optIdx + 1} (HI)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            OutlinedTextField(
                value = question.explanation_hi,
                onValueChange = { onChange(question.copy(explanation_hi = it)) },
                label = { Text("Explanation (Hindi)") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
