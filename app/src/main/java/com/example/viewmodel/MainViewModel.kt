package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.I18n
import com.example.data.LocalAssetsDataSource
import com.example.firebase.resolveFirestoreDb
import com.example.model.ActiveQuizSession
import com.example.model.ArenaTab
import com.example.model.ChapterBankMeta
import com.example.model.ClassLevel
import com.example.model.CompletedQuizResult
import com.example.model.Language
import com.example.model.ModelPaperCatalogItem
import com.example.model.NcertChapterDoc
import com.example.model.NcertChapterMeta
import com.example.model.NcertIndexMeta
import com.example.model.QuizMode
import com.example.model.QuizRoom
import com.example.model.StudentHistoryEntry
import com.example.model.StudentRecord
import com.example.model.SyllabusChapter
import com.example.model.UiState
import com.example.repository.AiGenerationRepository
import com.example.repository.ChapterBankRepository
import com.example.repository.ModelPaperPdfRepository
import com.example.repository.NcertRepository
import com.example.repository.QuizRepository
import com.example.repository.StudentProfileRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    val uid: String,
    val localAssets: LocalAssetsDataSource,
    val quizRepo: QuizRepository,
    val chapterBankRepo: ChapterBankRepository,
    val ncertRepo: NcertRepository,
    val profileRepo: StudentProfileRepository,
    val aiRepo: AiGenerationRepository,
    val pdfRepo: ModelPaperPdfRepository
) : ViewModel() {

    private val _language = MutableStateFlow(profileRepo.loadLanguage())
    val language: StateFlow<Language> = _language.asStateFlow()

    private val _soundEnabled = MutableStateFlow(profileRepo.loadSoundEnabled())
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _selectedClass = MutableStateFlow(ClassLevel.TEN)
    val selectedClass: StateFlow<ClassLevel> = _selectedClass.asStateFlow()

    private val _selectedSubject = MutableStateFlow("All")
    val selectedSubject: StateFlow<String> = _selectedSubject.asStateFlow()

    private val _bookmarksOnly = MutableStateFlow(false)
    val bookmarksOnly: StateFlow<Boolean> = _bookmarksOnly.asStateFlow()

    private val _activeTab = MutableStateFlow(ArenaTab.CHAPTERS)
    val activeTab: StateFlow<ArenaTab> = _activeTab.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _syllabus = MutableStateFlow<List<SyllabusChapter>>(emptyList())
    val syllabus: StateFlow<List<SyllabusChapter>> = _syllabus.asStateFlow()

    private val _modelPapers = MutableStateFlow<List<ModelPaperCatalogItem>>(emptyList())
    val modelPapers: StateFlow<List<ModelPaperCatalogItem>> = _modelPapers.asStateFlow()

    private val _preloadedBankIndex = MutableStateFlow<Map<String, Int>>(emptyMap())
    val preloadedBankIndex: StateFlow<Map<String, Int>> = _preloadedBankIndex.asStateFlow()

    private val _preloadedNcertIndex = MutableStateFlow<Map<String, NcertIndexMeta>>(emptyMap())
    val preloadedNcertIndex: StateFlow<Map<String, NcertIndexMeta>> = _preloadedNcertIndex.asStateFlow()

    // Modals & Screen Routes
    private val _showProfileModal = MutableStateFlow(false)
    val showProfileModal: StateFlow<Boolean> = _showProfileModal.asStateFlow()

    private val _isOnboarding = MutableStateFlow(false)
    val isOnboarding: StateFlow<Boolean> = _isOnboarding.asStateFlow()

    private val _showAdminStudio = MutableStateFlow(false)
    val showAdminStudio: StateFlow<Boolean> = _showAdminStudio.asStateFlow()

    private val _activeQuizSession = MutableStateFlow<ActiveQuizSession?>(null)
    val activeQuizSession: StateFlow<ActiveQuizSession?> = _activeQuizSession.asStateFlow()

    private val _completedResult = MutableStateFlow<CompletedQuizResult?>(null)
    val completedResult: StateFlow<CompletedQuizResult?> = _completedResult.asStateFlow()

    private val _activeNcertDoc = MutableStateFlow<NcertChapterDoc?>(null)
    val activeNcertDoc: StateFlow<NcertChapterDoc?> = _activeNcertDoc.asStateFlow()

    private val _activeModelPaper = MutableStateFlow<ModelPaperCatalogItem?>(null)
    val activeModelPaper: StateFlow<ModelPaperCatalogItem?> = _activeModelPaper.asStateFlow()

    private val _busyMessage = MutableStateFlow<String?>(null)
    val busyMessage: StateFlow<String?> = _busyMessage.asStateFlow()

    private val _bannerError = MutableStateFlow<String?>(null)
    val bannerError: StateFlow<String?> = _bannerError.asStateFlow()

    private var onboardingChecked = false

    val studentProfileState: StateFlow<UiState<StudentRecord?>> =
        profileRepo.observeStudentProfile()
            .map<StudentRecord?, UiState<StudentRecord?>> { record ->
                if (record != null) {
                    _selectedClass.value = record.classLevelEnum()
                } else if (!onboardingChecked) {
                    onboardingChecked = true
                    _isOnboarding.value = true
                    _showProfileModal.value = true
                }
                UiState.Success(record)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(firestoreError?.message ?: error.message ?: "Failed to load profile"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeQuizzesState: StateFlow<UiState<List<QuizRoom>>> =
        _selectedClass.flatMapLatest { cls ->
            quizRepo.observeActiveQuizzes(cls)
                .map<List<QuizRoom>, UiState<List<QuizRoom>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiState.Error(firestoreError?.message ?: error.message ?: "Failed to load rooms"))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val chapterBankMeta: StateFlow<Map<String, ChapterBankMeta>> =
        _selectedClass.flatMapLatest { cls ->
            chapterBankRepo.observeChapterBankMeta(cls)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyMap())
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val ncertMeta: StateFlow<Map<String, NcertChapterMeta>> =
        _selectedClass.flatMapLatest { cls ->
            ncertRepo.observeNcertMeta(cls)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyMap())
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    init {
        viewModelScope.launch {
            _isAdmin.value = profileRepo.checkIsUserAdmin()
            _syllabus.value = localAssets.getSyllabus()
            _preloadedBankIndex.value = localAssets.getPreloadedChapterBankIndex()
            _preloadedNcertIndex.value = localAssets.getPreloadedNcertIndex()
            _modelPapers.value = localAssets.getModelPapers(_selectedClass.value)
        }
        viewModelScope.launch {
            _selectedClass.collect { cls ->
                _modelPapers.value = localAssets.getModelPapers(cls)
                val validSubjects = I18n.classSubjects(cls.value)
                if (_selectedSubject.value !in validSubjects) {
                    _selectedSubject.value = "All"
                }
            }
        }
    }

    fun toggleLanguage() {
        val next = if (_language.value == Language.HI) Language.EN else Language.HI
        _language.value = next
        profileRepo.saveLanguage(next)
    }

    fun toggleSound() {
        val next = !_soundEnabled.value
        _soundEnabled.value = next
        profileRepo.saveSoundEnabled(next)
    }

    fun setClassLevel(classLevel: ClassLevel) {
        if (_selectedClass.value == classLevel) return
        _selectedClass.value = classLevel
        _bookmarksOnly.value = false
        val profile = (studentProfileState.value as? UiState.Success)?.data
        if (profile != null) {
            viewModelScope.launch {
                profileRepo.updateClassLevel(classLevel, profile)
            }
        }
    }

    fun setSubjectFilter(subject: String) {
        _selectedSubject.value = subject
        _bookmarksOnly.value = false
    }

    fun toggleBookmarksOnly() {
        _bookmarksOnly.value = !_bookmarksOnly.value
    }

    fun setArenaTab(tab: ArenaTab) {
        _activeTab.value = tab
    }

    fun openProfileSettings() {
        _isOnboarding.value = false
        _showProfileModal.value = true
    }

    fun dismissProfileModal() {
        _showProfileModal.value = false
        _isOnboarding.value = false
    }

    fun saveStudentProfile(name: String, rollNumber: String, classLevel: ClassLevel, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = profileRepo.saveProfile(name, rollNumber, classLevel)
            res.onSuccess {
                _selectedClass.value = classLevel
                _showProfileModal.value = false
                _isOnboarding.value = false
                onDone()
            }.onFailure { err ->
                _bannerError.value = err.localizedMessage ?: "Failed to save profile."
            }
        }
    }

    fun toggleChapterBookmark(chapterKey: String) {
        val profile = (studentProfileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            profileRepo.toggleBookmark(chapterKey, profile).onFailure { err ->
                _bannerError.value = err.localizedMessage ?: "Failed to update bookmark."
            }
        }
    }

    fun clearBannerError() {
        _bannerError.value = null
    }

    fun openAdminStudio() {
        viewModelScope.launch {
            _isAdmin.value = profileRepo.checkIsUserAdmin()
            _showAdminStudio.value = true
        }
    }

    fun closeAdminStudio() {
        _showAdminStudio.value = false
    }

    fun startChapterPractice(chapter: SyllabusChapter) {
        if (_busyMessage.value != null) return
        val lang = _language.value
        viewModelScope.launch {
            _bannerError.value = null
            _busyMessage.value = I18n.t(
                lang,
                "अध्याय प्रश्न बैंक लोड हो रहा है...",
                "Loading chapter question bank..."
            )
            val result = chapterBankRepo.getOrLoadChapterBank(chapter) { stage ->
                if (stage == "generating") {
                    _busyMessage.value = I18n.t(
                        lang,
                        "Gemini AI से ${chapter.title_hi} के 38 NCERT प्रश्न तैयार हो रहे हैं (पहली बार लगभग 15 सेकंड)...",
                        "Generating 38 bilingual UP Board MCQs for ${chapter.title_en} with Gemini AI..."
                    )
                }
            }
            _busyMessage.value = null
            result.onSuccess { questions ->
                val profile = (studentProfileState.value as? UiState.Success)?.data
                val studentName = profile?.studentName?.ifBlank { null }
                    ?: FirebaseAuth.getInstance().currentUser?.displayName
                    ?: "UP Board Student"
                val roll = profile?.rollNumber.orEmpty()
                val practiceQuiz = QuizRoom(
                    id = chapter.chapterKey,
                    roomCode = chapter.chapterKey.uppercase(),
                    classLevel = chapter.classLevel,
                    subject = chapter.subject,
                    chapterNumber = chapter.chapterNumber,
                    title_hi = chapter.title_hi,
                    title_en = chapter.title_en,
                    mode = QuizMode.PRACTICE.value,
                    scheduledDate = I18n.todayIso(),
                    scheduledTime = "00:00",
                    timePerQuestion = 30,
                    active = true,
                    questionCount = questions.size,
                    questions = questions
                )
                _showProfileModal.value = false
                _completedResult.value = null
                _activeQuizSession.value = ActiveQuizSession(
                    quiz = practiceQuiz,
                    chapterKey = chapter.chapterKey,
                    officialAttempt = false,
                    studentName = studentName,
                    rollNumber = roll
                )
            }.onFailure { err ->
                _bannerError.value = err.localizedMessage ?: "Failed to load chapter MCQs."
            }
        }
    }

    fun joinLiveRoom(roomCodeInput: String, studentNameOverride: String? = null, rollOverride: String? = null, asPractice: Boolean = false) {
        val clean = I18n.sanitizeRoomCode(roomCodeInput)
        val lang = _language.value
        if (clean.length < 3) {
            _bannerError.value = I18n.t(lang, "मान्य रूम कोड दर्ज करें।", "Please enter a valid Room Code.")
            return
        }
        viewModelScope.launch {
            _bannerError.value = null
            _busyMessage.value = I18n.t(lang, "रूम कोड $clean खोजा जा रहा है...", "Joining room $clean...")
            val res = quizRepo.fetchQuizByRoomCode(clean)
            _busyMessage.value = null
            res.onSuccess { quiz ->
                if (quiz == null) {
                    _bannerError.value = I18n.t(
                        lang,
                        "रूम कोड '$clean' नहीं मिला। कृपया कोड जांचें।",
                        "Room '$clean' not found. Please check the code."
                    )
                    return@onSuccess
                }
                if (!quiz.active && !_isAdmin.value) {
                    _bannerError.value = I18n.t(
                        lang,
                        "यह क्विज़ रूम अभी निष्क्रिय है।",
                        "This quiz room is currently paused."
                    )
                    return@onSuccess
                }
                val profile = (studentProfileState.value as? UiState.Success)?.data
                val sName = studentNameOverride?.trim()?.ifBlank { null }
                    ?: profile?.studentName?.ifBlank { null }
                    ?: FirebaseAuth.getInstance().currentUser?.displayName
                    ?: "UP Board Student"
                val sRoll = rollOverride?.trim() ?: profile?.rollNumber.orEmpty()
                _completedResult.value = null
                _activeQuizSession.value = ActiveQuizSession(
                    quiz = if (asPractice) quiz.copy(mode = QuizMode.PRACTICE.value) else quiz,
                    chapterKey = null,
                    officialAttempt = !asPractice && quiz.modeEnum() == QuizMode.LIVE,
                    studentName = sName,
                    rollNumber = sRoll
                )
            }.onFailure { err ->
                _bannerError.value = err.localizedMessage ?: "Failed to load room."
            }
        }
    }

    fun launchRoomDirectly(quiz: QuizRoom, officialAttempt: Boolean = quiz.modeEnum() == QuizMode.LIVE) {
        val profile = (studentProfileState.value as? UiState.Success)?.data
        val studentName = profile?.studentName?.ifBlank { null }
            ?: FirebaseAuth.getInstance().currentUser?.displayName
            ?: "UP Board Student"
        val roll = profile?.rollNumber.orEmpty()
        _completedResult.value = null
        _activeQuizSession.value = ActiveQuizSession(
            quiz = if (officialAttempt) quiz else quiz.copy(mode = QuizMode.PRACTICE.value),
            chapterKey = null,
            officialAttempt = officialAttempt,
            studentName = studentName,
            rollNumber = roll
        )
    }

    fun completeQuiz(result: CompletedQuizResult) {
        _activeQuizSession.value = null
        _completedResult.value = result
        val session = result.session
        val profile = (studentProfileState.value as? UiState.Success)?.data

        viewModelScope.launch {
            if (session.officialAttempt) {
                quizRepo.submitLeaderboardAttempt(
                    roomCode = session.quiz.roomCode,
                    studentName = session.studentName,
                    rollNumber = session.rollNumber,
                    score = result.score,
                    baseScore = result.baseScore,
                    speedBonus = result.speedBonus,
                    correctCount = result.correctCount,
                    totalQuestions = result.totalQuestions,
                    accuracy = result.accuracy,
                    timeTaken = result.timeTaken
                )
            }
            profileRepo.recordCompletedQuiz(
                currentProfile = profile,
                entry = StudentHistoryEntry(
                    roomCode = session.quiz.roomCode,
                    title_hi = session.quiz.title_hi,
                    title_en = session.quiz.title_en,
                    subject = session.quiz.subject,
                    score = result.score,
                    correctCount = result.correctCount,
                    totalQuestions = result.totalQuestions,
                    accuracy = result.accuracy,
                    playedAt = Instant.now().toString()
                )
            )
        }
    }

    fun replayCompletedAsPractice() {
        val completed = _completedResult.value ?: return
        val quiz = completed.session.quiz.copy(mode = QuizMode.PRACTICE.value)
        _completedResult.value = null
        _activeQuizSession.value = completed.session.copy(
            quiz = quiz,
            officialAttempt = false
        )
    }

    fun exitGameplayOrScorecard() {
        _activeQuizSession.value = null
        _completedResult.value = null
    }

    fun openNcertChapter(chapter: SyllabusChapter) {
        if (_busyMessage.value != null) return
        val lang = _language.value
        viewModelScope.launch {
            _bannerError.value = null
            _busyMessage.value = I18n.t(
                lang,
                "NCERT अध्याय '${chapter.title_hi}' के प्रश्न व हल लोड हो रहे हैं...",
                "Loading NCERT questions & solutions for '${chapter.title_en}'..."
            )
            val res = ncertRepo.getOrLoadNcertChapter(chapter)
            _busyMessage.value = null
            res.onSuccess { doc ->
                _activeNcertDoc.value = doc
            }.onFailure { err ->
                _bannerError.value = err.localizedMessage ?: "Failed to load NCERT chapter."
            }
        }
    }

    fun closeNcertReader() {
        _activeNcertDoc.value = null
    }

    fun openModelPaper(paper: ModelPaperCatalogItem) {
        _activeModelPaper.value = paper
    }

    fun closeModelPaper() {
        _activeModelPaper.value = null
    }

    companion object {
        fun provideFactory(context: Context, uid: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val appCtx = context.applicationContext
                    val db = resolveFirestoreDb(appCtx)
                    val assets = LocalAssetsDataSource(appCtx)
                    val aiRepo = AiGenerationRepository()
                    return MainViewModel(
                        uid = uid,
                        localAssets = assets,
                        quizRepo = QuizRepository(db, assets),
                        chapterBankRepo = ChapterBankRepository(db, assets, aiRepo),
                        ncertRepo = NcertRepository(db, assets, aiRepo),
                        profileRepo = StudentProfileRepository(appCtx, db),
                        aiRepo = aiRepo,
                        pdfRepo = ModelPaperPdfRepository(appCtx)
                    ) as T
                }
            }
    }
}
