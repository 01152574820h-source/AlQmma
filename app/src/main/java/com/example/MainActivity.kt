package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.UiState
import com.example.core.attemptAutoSignIn
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.AlQimmaRepository
import com.example.data.Community
import com.example.data.Exam
import com.example.data.Lesson
import com.example.data.NibrasAiViewModel
import com.example.data.UserRole
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommunitiesScreen
import com.example.ui.screens.CompetitionsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.NibrasScreen
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.ParentModeScreen
import com.example.ui.screens.RedeemCodeDialog
import com.example.ui.screens.StudyToolsScreen
import com.example.ui.screens.SupportHubScreen
import com.example.ui.theme.AlQimmaTheme
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private data class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

private val NAV_TABS = listOf(
    NavTab("الرئيسية", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavTab("التعلم", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, "nav_learn"),
    NavTab("نِبراس", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_nibras"),
    NavTab("المجتمع", Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_communities"),
    NavTab("حسابي", Icons.Rounded.Person, Icons.Outlined.Person, "nav_account"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE setContent or any Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            var darkTheme by rememberSaveable { mutableStateOf(true) }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlQimmaTheme(darkTheme = darkTheme) {
                    AlQimmaAppRoot(
                        darkTheme = darkTheme,
                        onToggleTheme = { darkTheme = it },
                    )
                }
            }
        }
    }
}

@Composable
private fun AlQimmaAppRoot(
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {},
            scope = scope,
        )
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedShell(
                uid = user.uid,
                displayName = user.displayName ?: "طالب القمة",
                darkTheme = darkTheme,
                onToggleTheme = onToggleTheme,
                onSignOut = {
                    signOutUser(credentialManager, scope) {
                        currentUser = null
                    }
                },
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    uid: String,
    displayName: String,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val repository = remember(uid) { AlQimmaRepository(context.applicationContext) }
    val vm: MainViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer { MainViewModel(uid, displayName, repository) }
        }
    )
    val aiVm: NibrasAiViewModel = viewModel(key = "nibras_$uid")

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val isAdmin by vm.isAdminState.collectAsStateWithLifecycle()
    val previewAsStudent by vm.previewAsStudent.collectAsStateWithLifecycle()
    val lessonsState by vm.lessonsState.collectAsStateWithLifecycle()
    val examsState by vm.examsState.collectAsStateWithLifecycle()
    val attemptsState by vm.attemptsState.collectAsStateWithLifecycle()
    val tasksState by vm.studyTasksState.collectAsStateWithLifecycle()
    val communitiesState by vm.communitiesState.collectAsStateWithLifecycle()
    val announcementsState by vm.announcementsState.collectAsStateWithLifecycle()
    val leaderboardState by vm.leaderboardState.collectAsStateWithLifecycle()
    val messagesState by vm.activeMessagesState.collectAsStateWithLifecycle()
    val allCodesState by vm.allCodesState.collectAsStateWithLifecycle()
    val allUsersState by vm.allUsersState.collectAsStateWithLifecycle()
    val libraryState by vm.libraryState.collectAsStateWithLifecycle()
    val shortsState by vm.shortsState.collectAsStateWithLifecycle()
    val competitionsState by vm.competitionsState.collectAsStateWithLifecycle()
    val rankingsState by vm.activeRankingsState.collectAsStateWithLifecycle()
    val myQuestionsState by vm.myTeacherQuestionsState.collectAsStateWithLifecycle()
    val myTicketsState by vm.mySupportTicketsState.collectAsStateWithLifecycle()
    val allQuestionsState by vm.allTeacherQuestionsState.collectAsStateWithLifecycle()
    val allTicketsState by vm.allSupportTicketsState.collectAsStateWithLifecycle()
    val lastGeneratedCodes by vm.lastGeneratedCodes.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(toastMsg) {
        val msg = toastMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showOwnerDashboard by rememberSaveable { mutableStateOf(false) }
    var showCompetitions by rememberSaveable { mutableStateOf(false) }
    var toolsInitialTab by rememberSaveable { mutableStateOf<Int?>(null) }
    var supportInitialTab by rememberSaveable { mutableStateOf<Int?>(null) }
    var showParentMode by rememberSaveable { mutableStateOf(false) }
    var showRedeemDialog by remember { mutableStateOf(false) }
    var activeExam by remember { mutableStateOf<Exam?>(null) }
    var activeLesson by remember { mutableStateOf<Lesson?>(null) }
    var activeCommunity by remember { mutableStateOf<Community?>(null) }

    val openCommunity: (Community?) -> Unit = { comm ->
        activeCommunity = comm
        vm.selectCommunity(comm?.id)
    }

    val showOwnerOverlay = showOwnerDashboard && isAdmin
    val hasOverlay = showOwnerOverlay || showCompetitions || toolsInitialTab != null || supportInitialTab != null || showParentMode

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail && !hasOverlay) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        NAV_TABS.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = QimmaPrimary,
                                    selectedTextColor = QimmaPrimary,
                                ),
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            if (showOwnerOverlay) {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    OwnerDashboardScreen(
                        codesState = allCodesState,
                        usersState = allUsersState,
                        lessonsState = lessonsState,
                        examsState = examsState,
                        communitiesState = communitiesState,
                        announcementsState = announcementsState,
                        competitionsState = competitionsState,
                        libraryState = libraryState,
                        shortsState = shortsState,
                        teacherQuestionsState = allQuestionsState,
                        supportTicketsState = allTicketsState,
                        lastGeneratedCodes = lastGeneratedCodes,
                        isBusy = isBusy,
                        onBack = { showOwnerDashboard = false },
                        onSeedCurriculum = { vm.seedCurriculum() },
                        onGenerateCodes = vm::generateCodes,
                        onClearLastGeneratedCodes = vm::clearLastGeneratedCodes,
                        onSetCodeStatus = vm::setCodeStatus,
                        onDeleteCode = vm::deleteCode,
                        onCreateLesson = vm::createLesson,
                        onDeleteLesson = vm::deleteLesson,
                        onCreateExam = vm::createExam,
                        onUpdateExam = vm::updateExam,
                        onDeleteExam = vm::deleteExam,
                        onCreateCommunity = vm::createCommunity,
                        onDeleteCommunity = vm::deleteCommunity,
                        onCreateAnnouncement = vm::createAnnouncement,
                        onDeleteAnnouncement = vm::deleteAnnouncement,
                        onCreateCompetition = vm::createCompetition,
                        onDeleteCompetition = vm::deleteCompetition,
                        onCreateLibrary = vm::createLibraryItem,
                        onDeleteLibrary = vm::deleteLibraryItem,
                        onCreateShort = vm::createShort,
                        onDeleteShort = vm::deleteShort,
                        onAnswerQuestion = vm::answerTeacherQuestion,
                        onReplyTicket = vm::replySupportTicket,
                        onUpdateUser = vm::adminUpdateUser,
                        onNotify = { m -> scope.launch { snackbarHostState.showSnackbar(m) } },
                    )
                }
            } else if (showCompetitions) {
                Surface(modifier = Modifier.fillMaxSize().padding(innerPadding), color = MaterialTheme.colorScheme.background) {
                    CompetitionsScreen(
                        profile = profile,
                        competitionsState = competitionsState,
                        rankingsState = rankingsState,
                        onSelectCompetitionForRankings = vm::selectCompetition,
                        onSubmitCompetition = vm::submitCompetition,
                        onBack = { showCompetitions = false; vm.selectCompetition(null) },
                    )
                }
            } else if (toolsInitialTab != null) {
                Surface(modifier = Modifier.fillMaxSize().padding(innerPadding), color = MaterialTheme.colorScheme.background) {
                    StudyToolsScreen(
                        initialTab = toolsInitialTab ?: 0,
                        profile = profile,
                        libraryState = libraryState,
                        shortsState = shortsState,
                        onLikeShort = vm::likeShort,
                        onOpenRedeemCode = { showRedeemDialog = true },
                        onBack = { toolsInitialTab = null },
                    )
                }
            } else if (supportInitialTab != null) {
                Surface(modifier = Modifier.fillMaxSize().padding(innerPadding), color = MaterialTheme.colorScheme.background) {
                    SupportHubScreen(
                        initialTab = supportInitialTab ?: 0,
                        profile = profile,
                        questionsState = myQuestionsState,
                        ticketsState = myTicketsState,
                        onAskTeacher = vm::askTeacher,
                        onDeleteQuestion = vm::deleteTeacherQuestion,
                        onSubmitTicket = vm::submitSupportTicket,
                        onBack = { supportInitialTab = null },
                    )
                }
            } else if (showParentMode) {
                Surface(modifier = Modifier.fillMaxSize().padding(innerPadding), color = MaterialTheme.colorScheme.background) {
                    ParentModeScreen(
                        profile = profile,
                        attempts = (attemptsState as? UiState.Success)?.data.orEmpty(),
                        tasks = (tasksState as? UiState.Success)?.data.orEmpty(),
                        onBack = { showParentMode = false },
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.statusBarsPadding(),
                            header = {
                                if (isAdmin && !previewAsStudent) {
                                    IconButton(onClick = { showOwnerDashboard = true }) {
                                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = "لوحة المالك", tint = QimmaGold, modifier = Modifier.size(26.dp))
                                    }
                                }
                            },
                        ) {
                            NAV_TABS.forEachIndexed { idx, tab ->
                                val selected = selectedTab == idx
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { selectedTab = idx },
                                    icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.tag),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        when (selectedTab) {
                            0 -> HomeScreen(
                                profile = profile,
                                isAdmin = isAdmin,
                                previewAsStudent = previewAsStudent,
                                lessonsState = lessonsState,
                                examsState = examsState,
                                announcementsState = announcementsState,
                                onOpenLearn = { selectedTab = 1 },
                                onOpenNibras = { selectedTab = 2 },
                                onOpenCommunities = { selectedTab = 3 },
                                onOpenRedeemCode = { showRedeemDialog = true },
                                onOpenOwnerDashboard = { showOwnerDashboard = true },
                                onOpenCompetitions = { showCompetitions = true },
                                onOpenTools = { tab -> toolsInitialTab = tab },
                                onOpenSupport = { tab -> supportInitialTab = tab },
                                onOpenParentMode = { showParentMode = true },
                                onStartExam = { exam ->
                                    activeExam = exam
                                    selectedTab = 1
                                },
                                onOpenLesson = { lesson ->
                                    activeLesson = lesson
                                    selectedTab = 1
                                },
                            )

                            1 -> LearnScreen(
                                profile = profile,
                                lessonsState = lessonsState,
                                examsState = examsState,
                                attemptsState = attemptsState,
                                activeExam = activeExam,
                                activeLesson = activeLesson,
                                onSelectExam = { activeExam = it },
                                onSelectLesson = { activeLesson = it },
                                onMarkLessonDone = { vm.markLessonDone(it) },
                                onSubmitExam = { exam, score, total, cb -> vm.submitExam(exam, score, total, cb) },
                                onOpenRedeemCode = { showRedeemDialog = true },
                            )

                            2 -> NibrasScreen(
                                profile = profile,
                                aiViewModel = aiVm,
                                onApplyAiStudyPlan = { tasks, done -> vm.applyAiStudyPlan(tasks, done) },
                            )

                            3 -> CommunitiesScreen(
                                profile = profile,
                                isAdmin = isAdmin && !previewAsStudent,
                                communitiesState = communitiesState,
                                activeCommunity = activeCommunity,
                                messagesState = messagesState,
                                onOpenCommunity = openCommunity,
                                onJoinCommunity = { vm.joinCommunity(it) },
                                onSendMessage = { comm, body ->
                                    vm.sendCommunityMessage(
                                        community = comm,
                                        authorName = profile?.displayName ?: displayName,
                                        authorRole = if (isAdmin && !previewAsStudent) UserRole.ADMIN else UserRole.STUDENT,
                                        body = body,
                                    )
                                },
                                onOpenRedeemCode = { showRedeemDialog = true },
                            )

                            4 -> AccountScreen(
                                profile = profile,
                                isAdmin = isAdmin,
                                previewAsStudent = previewAsStudent,
                                darkTheme = darkTheme,
                                tasksState = tasksState,
                                leaderboardState = leaderboardState,
                                onToggleTheme = onToggleTheme,
                                onTogglePreviewAsStudent = vm::togglePreviewAsStudent,
                                onUpdateProfile = vm::updateOwnProfile,
                                onOpenRedeemCode = { showRedeemDialog = true },
                                onOpenOwnerDashboard = { showOwnerDashboard = true },
                                onOpenParentMode = { showParentMode = true },
                                onOpenSupport = { supportInitialTab = 0 },
                                onAddTask = vm::addStudyTask,
                                onToggleTask = vm::toggleStudyTask,
                                onDeleteTask = vm::deleteStudyTask,
                                onSignOut = onSignOut,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRedeemDialog) {
        RedeemCodeDialog(
            onDismiss = { showRedeemDialog = false },
            onRedeem = { code ->
                vm.redeemCode(code, profile?.displayName ?: displayName)
            },
        )
    }
}
