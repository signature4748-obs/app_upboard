package com.example.ui.admin

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.I18n
import com.example.data.LocalAssetsDataSource
import com.example.firebase.resolveFirestoreDb
import com.example.model.AdminTab
import com.example.model.ChapterBankMeta
import com.example.model.ClassLevel
import com.example.model.QuizMode
import com.example.model.QuizQuestion
import com.example.model.QuizRoom
import com.example.model.SyllabusChapter
import com.example.repository.AiGenerationRepository
import com.example.repository.ChapterBankRepository
import com.example.repository.QuizRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class AutoBuilderState(
    val running: Boolean = false,
    val paused: Boolean = false,
    val completedChapters: Int = 0,
    val totalChapters: Int = 0,
    val currentChapterTitle: String = "",
    val statusLine: String = "",
    val generatedCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(
    val localAssets: LocalAssetsDataSource,
    val quizRepo: QuizRepository,
    val chapterBankRepo: ChapterBankRepository,
    val aiRepo: AiGenerationRepository
) : ViewModel() {

    private val _activeTab = MutableStateFlow(AdminTab.ROOMS)
    val activeTab: StateFlow<AdminTab> = _activeTab.asStateFlow()

    private val _bankClass = MutableStateFlow(ClassLevel.TEN)
    val bankClass: StateFlow<ClassLevel> = _bankClass.asStateFlow()

    private val _bankSubject = MutableStateFlow("All")
    val bankSubject: StateFlow<String> = _bankSubject.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _autoBuilder = MutableStateFlow(AutoBuilderState())
    val autoBuilder: StateFlow<AutoBuilderState> = _autoBuilder.asStateFlow()

    private var autoBuildJob: Job? = null

    val allRooms: StateFlow<List<QuizRoom>> = quizRepo.observeAllQuizzesAdmin()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chapterBankMeta: StateFlow<Map<String, ChapterBankMeta>> = _bankClass.flatMapLatest { cls ->
        chapterBankRepo.observeChapterBankMeta(cls)
            .catch { emit(emptyMap()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    fun selectTab(tab: AdminTab) {
        _activeTab.value = tab
    }

    fun selectBankClass(cls: ClassLevel) {
        _bankClass.value = cls
        val valid = I18n.classSubjects(cls.value)
        if (_bankSubject.value !in valid) _bankSubject.value = "All"
    }

    fun selectBankSubject(subj: String) {
        _bankSubject.value = subj
    }

    fun clearMessages() {
        _statusBanner.value = null
        _errorBanner.value = null
    }

    fun seedSampleRooms() {
        viewModelScope.launch {
            _busy.value = true
            _errorBanner.value = null
            quizRepo.seedSampleQuizzes()
                .onSuccess { count ->
                    _statusBanner.value = "Seeded $count UP Board sample rooms."
                }
                .onFailure { err ->
                    _errorBanner.value = err.localizedMessage ?: "Failed to seed sample rooms."
                }
            _busy.value = false
        }
    }

    fun toggleRoomActive(room: QuizRoom) {
        viewModelScope.launch {
            quizRepo.toggleQuizActive(room.roomCode, !room.active)
                .onFailure { err ->
                    _errorBanner.value = err.localizedMessage ?: "Failed to update room status."
                }
        }
    }

    fun deleteRoom(roomCode: String) {
        viewModelScope.launch {
            _busy.value = true
            quizRepo.deleteQuizRoom(roomCode)
                .onSuccess { _statusBanner.value = "Deleted room $roomCode." }
                .onFailure { err -> _errorBanner.value = err.localizedMessage ?: "Failed to delete room." }
            _busy.value = false
        }
    }

    fun saveRoom(room: QuizRoom, isEdit: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            _errorBanner.value = null
            quizRepo.saveQuizRoom(room, isEdit)
                .onSuccess {
                    _statusBanner.value = "Saved room ${room.roomCode}."
                    onSuccess()
                }
                .onFailure { err ->
                    _errorBanner.value = err.localizedMessage ?: "Failed to save room."
                }
            _busy.value = false
        }
    }

    fun resetRoomLeaderboard(roomCode: String) {
        viewModelScope.launch {
            _busy.value = true
            quizRepo.resetLeaderboard(roomCode)
                .onSuccess { _statusBanner.value = "Cleared leaderboard for $roomCode." }
                .onFailure { err -> _errorBanner.value = err.localizedMessage ?: "Failed to reset leaderboard." }
            _busy.value = false
        }
    }

    suspend fun loadChapterQuestionsForEdit(chapter: SyllabusChapter): List<QuizQuestion> {
        val cloud = chapterBankRepo.getCachedChapterQuestions(chapter.chapterKey)
        if (!cloud.isNullOrEmpty()) return cloud
        return localAssets.getPreloadedChapterQuestions(chapter.chapterKey).orEmpty()
    }

    fun saveChapterBank(chapter: SyllabusChapter, questions: List<QuizQuestion>, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            _errorBanner.value = null
            chapterBankRepo.upsertChapterBankAdmin(chapter, questions)
                .onSuccess { savedCount ->
                    _statusBanner.value = "Saved $savedCount MCQs for ${chapter.title_en}."
                    onSuccess()
                }
                .onFailure { err ->
                    _errorBanner.value = err.localizedMessage ?: "Failed to save chapter bank."
                }
            _busy.value = false
        }
    }

    fun generateSingleChapterBank(chapter: SyllabusChapter) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            _errorBanner.value = null
            aiRepo.generateChapterMcqs(chapter, count = 35, isStrictTopic = true)
                .onSuccess { generated ->
                    chapterBankRepo.upsertChapterBankAdmin(chapter, generated)
                        .onSuccess { n ->
                            _statusBanner.value = "Generated & saved $n MCQs for Ch ${chapter.chapterNumber}: ${chapter.title_en}."
                        }
                        .onFailure { err ->
                            _errorBanner.value = err.localizedMessage ?: "Failed to cache AI MCQs."
                        }
                }
                .onFailure { err ->
                    _errorBanner.value = err.localizedMessage ?: "AI generation failed."
                }
            _busy.value = false
        }
    }

    fun appendAiQuestionsToChapter(
        chapter: SyllabusChapter,
        existing: List<QuizQuestion>,
        countToAdd: Int = 25,
        onResult: (List<QuizQuestion>) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            _errorBanner.value = null
            val existingPrompts = existing.map { it.question_en.ifBlank { it.question_hi } }
            aiRepo.generateChapterMcqs(
                chapter = chapter,
                count = countToAdd,
                passLabel = "Advanced UP Board NCERT Deep-Dive & Numericals",
                existingPrompts = existingPrompts
            ).onSuccess { added ->
                val merged = (existing + added).take(150)
                chapterBankRepo.upsertChapterBankAdmin(chapter, merged)
                    .onSuccess {
                        _statusBanner.value = "Appended ${added.size} AI questions (Total ${merged.size})."
                        onResult(merged)
                    }
                    .onFailure { err -> _errorBanner.value = err.localizedMessage }
            }.onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Failed to append AI questions."
            }
            _busy.value = false
        }
    }

    fun launchOneClickLiveRoom(
        chapter: SyllabusChapter,
        roomCode: String,
        scheduledDate: String,
        scheduledTime: String,
        timePerQuestion: Int,
        questionLimit: Int,
        mode: QuizMode,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            _errorBanner.value = null
            val loaded = loadChapterQuestionsForEdit(chapter)
            if (loaded.isEmpty()) {
                _errorBanner.value = "No cached MCQs for Ch ${chapter.chapterNumber}. Generate chapter bank first."
                _busy.value = false
                return@launch
            }
            val selectedQuestions = loaded.shuffled().take(questionLimit.coerceIn(5, 60))
            val room = QuizRoom(
                roomCode = I18n.sanitizeRoomCode(roomCode),
                classLevel = chapter.classLevel,
                subject = chapter.subject,
                chapterNumber = chapter.chapterNumber,
                title_hi = chapter.title_hi,
                title_en = chapter.title_en,
                mode = mode.value,
                scheduledDate = scheduledDate,
                scheduledTime = scheduledTime,
                timePerQuestion = timePerQuestion,
                active = true,
                questionCount = selectedQuestions.size,
                questions = selectedQuestions
            )
            quizRepo.saveQuizRoom(room, isEdit = false)
                .onSuccess {
                    _statusBanner.value = "Launched ${room.roomCode} with ${selectedQuestions.size} MCQs."
                    onSuccess()
                }
                .onFailure { err ->
                    _errorBanner.value = err.localizedMessage ?: "Failed to launch live room."
                }
            _busy.value = false
        }
    }

    fun startThreePassAutoBuilder(chapters: List<SyllabusChapter>) {
        if (_autoBuilder.value.running || chapters.isEmpty()) return
        autoBuildJob = viewModelScope.launch {
            val passes = listOf(
                "Pass 1/3: Core Definitions, Concepts & Formula Recall" to 32,
                "Pass 2/3: NCERT Line-by-Line In-Text & Exercise Nuances" to 32,
                "Pass 3/3: UP Board Application, Numericals & Board Exam Variants" to 32
            )
            _autoBuilder.value = AutoBuilderState(
                running = true,
                paused = false,
                completedChapters = 0,
                totalChapters = chapters.size,
                statusLine = "Starting 3-Pass NCERT Auto-Builder (~96 MCQs/chapter)..."
            )
            var totalGenerated = 0
            try {
                chapters.forEachIndexed { idx, ch ->
                    while (_autoBuilder.value.paused) {
                        delay(400L)
                    }
                    _autoBuilder.value = _autoBuilder.value.copy(
                        completedChapters = idx,
                        currentChapterTitle = "Ch ${ch.chapterNumber}: ${ch.title_en}",
                        statusLine = "Checking existing bank..."
                    )
                    val existing = loadChapterQuestionsForEdit(ch).toMutableList()
                    if (existing.size >= 85) {
                        _autoBuilder.value = _autoBuilder.value.copy(
                            completedChapters = idx + 1,
                            statusLine = "Skipped (already has ${existing.size} MCQs)."
                        )
                        return@forEachIndexed
                    }

                    for ((passLabel, batchCount) in passes) {
                        while (_autoBuilder.value.paused) {
                            delay(400L)
                        }
                        if (existing.size >= 110) break
                        _autoBuilder.value = _autoBuilder.value.copy(statusLine = passLabel)
                        val prompts = existing.map { it.question_en.ifBlank { it.question_hi } }
                        val res = aiRepo.generateChapterMcqs(
                            chapter = ch,
                            count = batchCount,
                            passLabel = passLabel,
                            existingPrompts = prompts,
                            isStrictTopic = true
                        )
                        res.onSuccess { batch ->
                            existing.addAll(batch)
                            totalGenerated += batch.size
                            val capped = existing.take(150)
                            chapterBankRepo.upsertChapterBankAdmin(ch, capped)
                            _autoBuilder.value = _autoBuilder.value.copy(generatedCount = totalGenerated)
                        }
                        delay(3000L) // Respect rate limits between passes
                    }
                    _autoBuilder.value = _autoBuilder.value.copy(completedChapters = idx + 1)
                }
                _statusBanner.value = "3-Pass Auto-Builder finished: $totalGenerated MCQs generated."
            } catch (_: CancellationException) {
                _statusBanner.value = "3-Pass Auto-Builder stopped ($totalGenerated MCQs saved)."
            } finally {
                _autoBuilder.value = AutoBuilderState()
            }
        }
    }

    fun togglePauseAutoBuilder() {
        val current = _autoBuilder.value
        if (!current.running) return
        _autoBuilder.value = current.copy(paused = !current.paused)
    }

    fun stopAutoBuilder() {
        autoBuildJob?.cancel()
        autoBuildJob = null
        _autoBuilder.value = AutoBuilderState()
    }

    fun importBulkJson(
        chapter: SyllabusChapter,
        rawJson: String,
        appendMode: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            _errorBanner.value = null
            try {
                val parsed = parseQuestionsJson(chapter.chapterKey, rawJson)
                if (parsed.isEmpty()) {
                    _errorBanner.value = "JSON parsed 0 valid MCQ objects."
                    _busy.value = false
                    return@launch
                }
                val finalQuestions = if (appendMode) {
                    val existing = loadChapterQuestionsForEdit(chapter)
                    (existing + parsed).take(150)
                } else {
                    parsed.take(150)
                }
                chapterBankRepo.upsertChapterBankAdmin(chapter, finalQuestions)
                    .onSuccess { count ->
                        _statusBanner.value = "Imported ${parsed.size} MCQs (Chapter total: $count)."
                        onSuccess()
                    }
                    .onFailure { err ->
                        _errorBanner.value = err.localizedMessage ?: "Failed to save JSON import."
                    }
            } catch (e: Exception) {
                _errorBanner.value = "Invalid JSON format: ${e.localizedMessage}"
            } finally {
                _busy.value = false
            }
        }
    }

    private fun parseQuestionsJson(chapterKey: String, rawJson: String): List<QuizQuestion> {
        val trimmed = rawJson.trim()
        val array = if (trimmed.startsWith("{")) {
            JSONObject(trimmed).optJSONArray("questions") ?: JSONArray()
        } else {
            JSONArray(trimmed)
        }
        val ts = System.currentTimeMillis()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val qHi = obj.optString("question_hi").trim()
                val qEn = obj.optString("question_en").trim()
                if (qHi.isEmpty() && qEn.isEmpty()) continue
                val optsHiArr = obj.optJSONArray("options_hi")
                val optsEnArr = obj.optJSONArray("options_en")
                val optsHi = (0 until 4).map { idx ->
                    optsHiArr?.optString(idx)?.trim().orEmpty().ifEmpty { "विकल्प ${idx + 1}" }
                }
                val optsEn = (0 until 4).map { idx ->
                    optsEnArr?.optString(idx)?.trim().orEmpty().ifEmpty { "Option ${idx + 1}" }
                }
                add(
                    QuizQuestion(
                        id = obj.optString("id").trim().ifEmpty { "bulk_${chapterKey.take(20)}_${ts}_$i" },
                        question_hi = qHi.ifEmpty { qEn },
                        question_en = qEn.ifEmpty { qHi },
                        options_hi = optsHi,
                        options_en = optsEn,
                        correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, 3),
                        explanation_hi = obj.optString("explanation_hi").trim(),
                        explanation_en = obj.optString("explanation_en").trim()
                    )
                )
            }
        }
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val appCtx = context.applicationContext
                    val db = resolveFirestoreDb(appCtx)
                    val assets = LocalAssetsDataSource(appCtx)
                    val aiRepo = AiGenerationRepository()
                    return AdminViewModel(
                        localAssets = assets,
                        quizRepo = QuizRepository(db, assets),
                        chapterBankRepo = ChapterBankRepository(db, assets, aiRepo),
                        aiRepo = aiRepo
                    ) as T
                }
            }
    }
}
