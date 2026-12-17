package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.I18n
import com.example.model.AdminTab
import com.example.model.ClassLevel
import com.example.model.Language
import com.example.model.QuizQuestion
import com.example.model.QuizRoom
import com.example.model.SyllabusChapter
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
import kotlinx.coroutines.launch

@Composable
fun AdminStudioScreen(
    isAdmin: Boolean,
    userEmail: String,
    lang: Language,
    syllabus: List<SyllabusChapter>,
    preloadedBankIndex: Map<String, Int>,
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    if (!isAdmin) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = CrimsonLive,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = I18n.t(lang, "शिक्षक एडमिन एक्सेस प्रतिबंधित", "Teacher Admin Access Restricted"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = I18n.t(
                                lang,
                                "वर्तमान खाता ($userEmail) एडमिन सूची में नहीं है।",
                                "Signed in as $userEmail, which is not authorized for Teacher Admin Studio."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onBack,
                                modifier = Modifier.height(48.dp).testTag("admin_denied_back")
                            ) {
                                Text(I18n.t(lang, "वापस जाएं", "Back to Arena"))
                            }
                            Button(
                                onClick = onSignOut,
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                                modifier = Modifier.height(48.dp).testTag("admin_denied_switch")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(I18n.t(lang, "खाता बदलें", "Switch Account"))
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val vm: AdminViewModel = viewModel(factory = AdminViewModel.provideFactory(context))
    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val rooms by vm.allRooms.collectAsStateWithLifecycle()
    val bankClass by vm.bankClass.collectAsStateWithLifecycle()
    val bankSubject by vm.bankSubject.collectAsStateWithLifecycle()
    val cloudMeta by vm.chapterBankMeta.collectAsStateWithLifecycle()
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
    val errorBanner by vm.errorBanner.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val autoBuilder by vm.autoBuilder.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()

    // Active modal state
    var editingRoom by remember { mutableStateOf<QuizRoom?>(null) }
    var showCreateRoom by remember { mutableStateOf(false) }
    var scoresRoom by remember { mutableStateOf<QuizRoom?>(null) }
    var editorChapter by remember { mutableStateOf<SyllabusChapter?>(null) }
    var editorInitialQuestions by remember { mutableStateOf<List<QuizQuestion>>(emptyList()) }
    var launchLiveChapter by remember { mutableStateOf<SyllabusChapter?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("admin_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = I18n.t(lang, "वापस", "Back")
                            )
                        }
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                            Text(
                                text = I18n.t(lang, "शिक्षक एडमिन स्टूडियो", "Teacher Admin Studio"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = IndigoPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            AdminTab.ROOMS to I18n.t(lang, "लाइव रूम (${rooms.size})", "Rooms (${rooms.size})"),
                            AdminTab.QUESTION_BANK to I18n.t(lang, "प्रश्न बैंक", "Question Bank"),
                            AdminTab.BULK_JSON to I18n.t(lang, "JSON अपलोड", "Bulk JSON")
                        ).forEach { (tab, label) ->
                            val selected = activeTab == tab
                            Surface(
                                onClick = { vm.selectTab(tab) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) IndigoPrimary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_tab_${tab.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier.height(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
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
            if (!statusBanner.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldSoft,
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = statusBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF047857),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { vm.clearMessages() }) {
                                Text("OK")
                            }
                        }
                    }
                }
            }

            if (!errorBanner.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CrimsonSoft,
                        border = BorderStroke(1.dp, CrimsonLive.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = errorBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonLive,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { vm.clearMessages() }) {
                                Text("Dismiss", color = CrimsonLive)
                            }
                        }
                    }
                }
            }

            when (activeTab) {
                AdminTab.ROOMS -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showCreateRoom = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_create_room_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(I18n.t(lang, "नया रूम", "New Room"))
                            }
                            OutlinedButton(
                                onClick = { vm.seedSampleRooms() },
                                enabled = !busy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_seed_rooms_btn")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(I18n.t(lang, "नमूना रूम सीड", "Seed Sample"))
                            }
                        }
                    }

                    items(rooms, key = { it.roomCode }) { room ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(shape = RoundedCornerShape(8.dp), color = IndigoSoft) {
                                            Text(
                                                text = room.roomCode,
                                                fontFamily = MonoFontFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = IndigoDeep,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Text(
                                            text = "${room.classLevel} · ${room.subject} · ${room.questionCount} Qs",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = room.active,
                                        onCheckedChange = { vm.toggleRoomActive(room) }
                                    )
                                }

                                Text(
                                    text = if (lang == Language.HI) room.title_hi else room.title_en,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { editingRoom = room },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                    OutlinedButton(
                                        onClick = { scoresRoom = room },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Leaderboard, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Scores")
                                    }
                                    IconButton(
                                        onClick = { vm.deleteRoom(room.roomCode) },
                                        modifier = Modifier.testTag("admin_delete_room_${room.roomCode}")
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete Room", tint = CrimsonLive)
                                    }
                                }
                            }
                        }
                    }
                }

                AdminTab.QUESTION_BANK -> {
                    val filteredChapters = syllabus.filter {
                        it.classLevel == bankClass.value && (bankSubject == "All" || it.subject == bankSubject)
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClassLevel.entries.forEach { cls ->
                                val selected = bankClass == cls
                                Surface(
                                    onClick = { vm.selectBankClass(cls) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) IndigoPrimary else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (selected) IndigoPrimary else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(modifier = Modifier.height(48.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Class ${cls.value}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(I18n.classSubjects(bankClass.value)) { subj ->
                                val active = bankSubject == subj
                                Surface(
                                    onClick = { vm.selectBankSubject(subj) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) IndigoPrimary else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (active) IndigoPrimary else MaterialTheme.colorScheme.outline)
                                ) {
                                    Box(
                                        modifier = Modifier.height(48.dp).padding(horizontal = 12.dp),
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

                    // 3-Pass Auto-Builder Card
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = AmberSoft,
                            border = BorderStroke(1.dp, AmberStreak.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = I18n.t(
                                        lang,
                                        "3-Pass NCERT लाइन-बाय-लाइन ऑटो बिल्डर (~96 MCQs/अध्याय)",
                                        "3-Pass Line-by-Line NCERT Auto-Builder (~96 MCQs/chapter)"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF92400E)
                                )
                                AnimatedVisibility(visible = autoBuilder.running) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        val frac = if (autoBuilder.totalChapters > 0) {
                                            autoBuilder.completedChapters.toFloat() / autoBuilder.totalChapters.toFloat()
                                        } else 0f
                                        LinearProgressIndicator(
                                            progress = { frac },
                                            color = IndigoPrimary,
                                            modifier = Modifier.fillMaxWidth().height(6.dp)
                                        )
                                        Text(
                                            text = "${autoBuilder.completedChapters}/${autoBuilder.totalChapters} · ${autoBuilder.currentChapterTitle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF92400E)
                                        )
                                        Text(
                                            text = "${autoBuilder.statusLine} (${autoBuilder.generatedCount} Qs)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (!autoBuilder.running) {
                                        Button(
                                            onClick = { vm.startThreePassAutoBuilder(filteredChapters) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_start_autobuilder")
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Auto-Build ${filteredChapters.size} Filtered Chapters")
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { vm.togglePauseAutoBuilder() },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (autoBuilder.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (autoBuilder.paused) "Resume" else "Pause")
                                        }
                                        Button(
                                            onClick = { vm.stopAutoBuilder() },
                                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonLive),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Stop")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(filteredChapters, key = { "adm_${it.chapterKey}" }) { ch ->
                        val count = maxOf(
                            cloudMeta[ch.chapterKey]?.questionCount ?: 0,
                            preloadedBankIndex[ch.chapterKey] ?: 0
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${ch.subject} · Ch ${ch.chapterNumber}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = IndigoPrimary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (count > 0) EmeraldSoft else AmberSoft
                                    ) {
                                        Text(
                                            text = if (count > 0) "$count Qs Ready" else "Empty",
                                            fontFamily = MonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (count > 0) Color(0xFF047857) else Color(0xFFB45309),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = if (lang == Language.HI) ch.title_hi else ch.title_en,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                editorInitialQuestions = vm.loadChapterQuestionsForEdit(ch)
                                                editorChapter = ch
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Inspect/Edit")
                                    }
                                    Button(
                                        onClick = {
                                            if (count > 0) launchLiveChapter = ch
                                            else vm.generateSingleChapterBank(ch)
                                        },
                                        enabled = !busy,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (count > 0) IndigoPrimary else AmberStreak
                                        ),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (count > 0) Icons.Rounded.Bolt else Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (count > 0) "Launch Live" else "AI Generate")
                                    }
                                }
                            }
                        }
                    }
                }

                AdminTab.BULK_JSON -> {
                    item {
                        BulkJsonUploaderSection(
                            lang = lang,
                            bankClass = bankClass,
                            syllabus = syllabus,
                            busy = busy,
                            onSelectClass = { vm.selectBankClass(it) },
                            onImport = { ch, jsonStr, append ->
                                vm.importBulkJson(ch, jsonStr, append) {}
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCreateRoom || editingRoom != null) {
        QuizBuilderModal(
            initialRoom = editingRoom,
            lang = lang,
            busy = busy,
            onSave = { room, isEdit ->
                vm.saveRoom(room, isEdit) {
                    showCreateRoom = false
                    editingRoom = null
                }
            },
            onDismiss = {
                showCreateRoom = false
                editingRoom = null
            }
        )
    }

    scoresRoom?.let { room ->
        RoomScoresModal(
            room = room,
            lang = lang,
            quizRepo = vm.quizRepo,
            onResetLeaderboard = { vm.resetRoomLeaderboard(room.roomCode) },
            onDismiss = { scoresRoom = null }
        )
    }

    editorChapter?.let { ch ->
        ChapterBankEditorModal(
            chapter = ch,
            initialQuestions = editorInitialQuestions,
            lang = lang,
            busy = busy,
            onSave = { updated ->
                vm.saveChapterBank(ch, updated) {
                    editorChapter = null
                }
            },
            onAppendAi = { current, onUpdated ->
                vm.appendAiQuestionsToChapter(ch, current, 20, onUpdated)
            },
            onDismiss = { editorChapter = null }
        )
    }

    launchLiveChapter?.let { ch ->
        LaunchLiveRoomModal(
            chapter = ch,
            lang = lang,
            busy = busy,
            onLaunch = { code, date, time, perQ, limit, mode ->
                vm.launchOneClickLiveRoom(ch, code, date, time, perQ, limit, mode) {
                    launchLiveChapter = null
                    vm.selectTab(AdminTab.ROOMS)
                }
            },
            onDismiss = { launchLiveChapter = null }
        )
    }
}

@Composable
private fun BulkJsonUploaderSection(
    lang: Language,
    bankClass: ClassLevel,
    syllabus: List<SyllabusChapter>,
    busy: Boolean,
    onSelectClass: (ClassLevel) -> Unit,
    onImport: (SyllabusChapter, String, Boolean) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val classChapters = remember(syllabus, bankClass) {
        syllabus.filter { it.classLevel == bankClass.value }
    }
    var selectedChapterKey by remember(classChapters) {
        mutableStateOf(classChapters.firstOrNull()?.chapterKey.orEmpty())
    }
    var appendMode by remember { mutableStateOf(true) }
    var rawJson by remember { mutableStateOf("") }

    val selectedChapter = classChapters.firstOrNull { it.chapterKey == selectedChapterKey } ?: classChapters.firstOrNull()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = I18n.t(lang, "बल्क JSON प्रश्न अपलोडर", "Bulk JSON Question Uploader"),
                style = MaterialTheme.typography.titleMedium
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClassLevel.entries.forEach { cls ->
                    val selected = bankClass == cls
                    Surface(
                        onClick = { onSelectClass(cls) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) IndigoPrimary else MaterialTheme.colorScheme.surfaceVariant,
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

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(classChapters, key = { it.chapterKey }) { ch ->
                    val active = ch.chapterKey == selectedChapter?.chapterKey
                    Surface(
                        onClick = { selectedChapterKey = ch.chapterKey },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) IndigoPrimary else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "${ch.subject.take(4)} Ch${ch.chapterNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            if (selectedChapter != null) {
                Text(
                    text = "Target: ${selectedChapter.title_en}",
                    style = MaterialTheme.typography.bodySmall,
                    color = IndigoPrimary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (appendMode) "Mode: Append to existing" else "Mode: Replace chapter bank",
                    style = MaterialTheme.typography.bodySmall
                )
                Switch(checked = appendMode, onCheckedChange = { appendMode = it })
            }

            OutlinedButton(
                onClick = {
                    val sample = """
                        [
                          {
                            "question_hi": "ओम का नियम किसके बीच संबंध दर्शाता है?",
                            "question_en": "Ohm's law gives relation between?",
                            "options_hi": ["विभवांतर और धारा", "बल और द्रव्यमान", "कार्य और समय", "वेग और त्वरण"],
                            "options_en": ["Potential difference & current", "Force & mass", "Work & time", "Velocity & acceleration"],
                            "correctIndex": 0,
                            "explanation_hi": "V = I × R",
                            "explanation_en": "V = I × R"
                          }
                        ]
                    """.trimIndent()
                    rawJson = sample
                    clipboard.setText(AnnotatedString(sample))
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Insert & Copy Sample Template")
            }

            OutlinedTextField(
                value = rawJson,
                onValueChange = { rawJson = it },
                label = { Text("Paste JSON array or {\"questions\": [...]}") },
                minLines = 6,
                maxLines = 12,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (selectedChapter != null && rawJson.isNotBlank()) {
                        onImport(selectedChapter, rawJson, appendMode)
                    }
                },
                enabled = !busy && selectedChapter != null && rawJson.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_bulk_import_btn")
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Validate & Upload to Chapter Bank")
            }
        }
    }
}
