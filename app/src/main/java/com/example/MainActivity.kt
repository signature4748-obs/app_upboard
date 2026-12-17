package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.I18n
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.model.Language
import com.example.model.UiState
import com.example.ui.admin.AdminStudioScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ModelPaperExamScreen
import com.example.ui.screens.NcertChapterReaderScreen
import com.example.ui.screens.QuizGameplayScreen
import com.example.ui.screens.ScorecardLeaderboardScreen
import com.example.ui.screens.StudentArenaScreen
import com.example.ui.screens.StudentProfileModal
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.UpBoardArenaTheme
import com.example.viewmodel.MainViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)

        setContent {
            UpBoardArenaTheme {
                UpBoardArenaAppRoot()
            }
        }
    }
}

@Composable
private fun UpBoardArenaAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(FirebaseAuth.getInstance().currentUser) }
    var authChecked by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser != null) }
    var authError by remember { mutableStateOf<String?>(null) }
    var authLang by remember { mutableStateOf(Language.HI) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
            if (firebaseAuth.currentUser != null) {
                authChecked = true
                authError = null
            }
        }
        FirebaseAuth.getInstance().addAuthStateListener(listener)
        onDispose { FirebaseAuth.getInstance().removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (FirebaseAuth.getInstance().currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = FirebaseAuth.getInstance().currentUser
                    authChecked = true
                    authError = null
                },
                onUnauthenticated = {
                    authChecked = true
                },
                scope = scope
            )
        }
    }

    val signedInUser = currentUser
    when {
        !authChecked -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = IndigoPrimary)
            }
        }
        signedInUser == null -> {
            AuthScreen(
                lang = authLang,
                onToggleLanguage = {
                    authLang = if (authLang == Language.HI) Language.EN else Language.HI
                },
                authError = authError,
                onAuthSuccess = {
                    currentUser = FirebaseAuth.getInstance().currentUser
                    authError = null
                },
                onAuthError = { msg -> authError = msg },
                onClearError = { authError = null }
            )
        }
        else -> {
            key(signedInUser.uid) {
                AuthenticatedArenaHost(
                    user = signedInUser,
                    onSignOut = {
                        signOutUser(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = {
                                currentUser = null
                                authChecked = true
                            }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedArenaHost(
    user: FirebaseUser,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val vm: MainViewModel = viewModel(
        key = "main_vm_${user.uid}",
        factory = MainViewModel.provideFactory(context, user.uid)
    )

    val lang by vm.language.collectAsStateWithLifecycle()
    val soundEnabled by vm.soundEnabled.collectAsStateWithLifecycle()
    val selectedClass by vm.selectedClass.collectAsStateWithLifecycle()
    val selectedSubject by vm.selectedSubject.collectAsStateWithLifecycle()
    val bookmarksOnly by vm.bookmarksOnly.collectAsStateWithLifecycle()
    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val studentProfileState by vm.studentProfileState.collectAsStateWithLifecycle()
    val activeQuizzesState by vm.activeQuizzesState.collectAsStateWithLifecycle()
    val syllabus by vm.syllabus.collectAsStateWithLifecycle()
    val chapterBankMeta by vm.chapterBankMeta.collectAsStateWithLifecycle()
    val preloadedBankIndex by vm.preloadedBankIndex.collectAsStateWithLifecycle()
    val ncertMeta by vm.ncertMeta.collectAsStateWithLifecycle()
    val preloadedNcertIndex by vm.preloadedNcertIndex.collectAsStateWithLifecycle()
    val modelPapers by vm.modelPapers.collectAsStateWithLifecycle()

    val showProfileModal by vm.showProfileModal.collectAsStateWithLifecycle()
    val isOnboarding by vm.isOnboarding.collectAsStateWithLifecycle()
    val showAdminStudio by vm.showAdminStudio.collectAsStateWithLifecycle()
    val activeQuizSession by vm.activeQuizSession.collectAsStateWithLifecycle()
    val completedResult by vm.completedResult.collectAsStateWithLifecycle()
    val activeNcertDoc by vm.activeNcertDoc.collectAsStateWithLifecycle()
    val activeModelPaper by vm.activeModelPaper.collectAsStateWithLifecycle()
    val busyMessage by vm.busyMessage.collectAsStateWithLifecycle()
    val bannerError by vm.bannerError.collectAsStateWithLifecycle()

    val currentProfile = (studentProfileState as? UiState.Success)?.data
    val bookmarkedChapters = currentProfile?.bookmarkedChapters.orEmpty()

    when {
        showAdminStudio -> {
            AdminStudioScreen(
                isAdmin = isAdmin,
                userEmail = user.email.orEmpty(),
                lang = lang,
                syllabus = syllabus,
                preloadedBankIndex = preloadedBankIndex,
                onBack = { vm.closeAdminStudio() },
                onSignOut = {
                    vm.closeAdminStudio()
                    onSignOut()
                }
            )
        }
        activeQuizSession != null -> {
            val session = activeQuizSession!!
            QuizGameplayScreen(
                session = session,
                lang = lang,
                soundEnabled = soundEnabled,
                isChapterBookmarked = session.chapterKey != null && session.chapterKey in bookmarkedChapters,
                onToggleLanguage = { vm.toggleLanguage() },
                onToggleSound = { vm.toggleSound() },
                onToggleBookmark = { key -> vm.toggleChapterBookmark(key) },
                onFinish = { result -> vm.completeQuiz(result) },
                onExit = { vm.exitGameplayOrScorecard() }
            )
        }
        completedResult != null -> {
            val result = completedResult!!
            ScorecardLeaderboardScreen(
                result = result,
                lang = lang,
                currentUid = user.uid,
                quizRepo = vm.quizRepo,
                onReplayPractice = { vm.replayCompletedAsPractice() },
                onBackToArena = { vm.exitGameplayOrScorecard() }
            )
        }
        activeNcertDoc != null -> {
            NcertChapterReaderScreen(
                doc = activeNcertDoc!!,
                lang = lang,
                onToggleLanguage = { vm.toggleLanguage() },
                onBack = { vm.closeNcertReader() }
            )
        }
        activeModelPaper != null -> {
            ModelPaperExamScreen(
                paper = activeModelPaper!!,
                lang = lang,
                soundEnabled = soundEnabled,
                pdfRepo = vm.pdfRepo,
                onBack = { vm.closeModelPaper() }
            )
        }
        showProfileModal -> {
            StudentProfileModal(
                lang = lang,
                isOnboarding = isOnboarding,
                profile = currentProfile,
                defaultName = user.displayName.orEmpty(),
                defaultEmail = user.email.orEmpty(),
                selectedClass = selectedClass,
                syllabus = syllabus,
                onSaveProfile = { name, roll, cls ->
                    vm.saveStudentProfile(name, roll, cls)
                },
                onPracticeChapter = { ch ->
                    vm.dismissProfileModal()
                    vm.startChapterPractice(ch)
                },
                onSignOut = {
                    vm.dismissProfileModal()
                    onSignOut()
                },
                onDismiss = { vm.dismissProfileModal() }
            )
        }
        else -> {
            StudentArenaScreen(
                lang = lang,
                selectedClass = selectedClass,
                selectedSubject = selectedSubject,
                bookmarksOnly = bookmarksOnly,
                activeTab = activeTab,
                isAdmin = isAdmin,
                studentProfileState = studentProfileState,
                activeQuizzesState = activeQuizzesState,
                syllabus = syllabus,
                chapterBankMeta = chapterBankMeta,
                preloadedBankIndex = preloadedBankIndex,
                ncertMeta = ncertMeta,
                preloadedNcertIndex = preloadedNcertIndex,
                modelPapers = modelPapers,
                busyMessage = busyMessage,
                bannerError = bannerError,
                onToggleLanguage = { vm.toggleLanguage() },
                onSelectClass = { vm.setClassLevel(it) },
                onSelectSubject = { vm.setSubjectFilter(it) },
                onToggleBookmarksOnly = { vm.toggleBookmarksOnly() },
                onSelectTab = { vm.setArenaTab(it) },
                onJoinRoomCode = { code -> vm.joinLiveRoom(code) },
                onLaunchRoom = { room, official -> vm.launchRoomDirectly(room, official) },
                onStartChapterPractice = { ch -> vm.startChapterPractice(ch) },
                onToggleBookmark = { key -> vm.toggleChapterBookmark(key) },
                onOpenNcertChapter = { ch -> vm.openNcertChapter(ch) },
                onOpenModelPaper = { paper -> vm.openModelPaper(paper) },
                onOpenProfile = { vm.openProfileSettings() },
                onOpenAdminStudio = { vm.openAdminStudio() },
                onClearError = { vm.clearBannerError() }
            )
        }
    }
}
