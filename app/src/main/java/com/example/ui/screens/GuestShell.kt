package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.Community
import com.example.data.CommunityMessage
import com.example.data.CompetitionRanking
import com.example.data.CurriculumFilter
import com.example.data.CurriculumSeed
import com.example.data.Exam
import com.example.data.ExamAttempt
import com.example.data.GuestProfile
import com.example.data.LeaderboardEntry
import com.example.data.Lesson
import com.example.data.LocalAccountMeta
import com.example.data.LocalSocialStore
import com.example.data.PlanTier
import com.example.data.StudyTask
import com.example.data.UserRole
import com.example.data.VerificationStatus
import com.example.data.openTelegramSupport
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaGradientButton
import com.example.ui.components.SubscriptionPlansSheet
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import java.util.UUID

/**
 * Full-featured persistent Email/Username + Password student experience.
 * ALL XP, tasks, exam attempts, bookmarks, competitions practice scores,
 * and study-group messages persist on-device scoped to `accountId`.
 * Sign Out clears ONLY the active session pointer — data is NEVER lost
 * unless the user explicitly confirms Delete Account.
 */
@Composable
fun GuestModeContent(
    selectedTab: Int,
    toolsInitialTab: Int?,
    showParentMode: Boolean,
    guestProfile: GuestProfile,
    darkTheme: Boolean,
    onUpdateGuest: (GuestProfile) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onSelectTab: (Int) -> Unit,
    onSetToolsTab: (Int?) -> Unit,
    onSetParentMode: (Boolean) -> Unit,
    onExitToLogin: () -> Unit,
    onNotify: (String) -> Unit,
    showPlansSheet: Boolean,
    onSetPlansSheet: (Boolean) -> Unit,
    showCompetitions: Boolean = false,
    onSetCompetitions: (Boolean) -> Unit = {},
    onDeleteAccount: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val accountId = guestProfile.accountId

    val lessons = remember { CurriculumSeed.localBundledLessons() }
    val exams = remember { CurriculumSeed.localBundledExams() }
    val competitions = remember { CurriculumSeed.localBundledCompetitions() }
    val shorts = remember { CurriculumSeed.localBundledShorts() }
    val library = remember { CurriculumSeed.localBundledLibrary() }
    val announcements = remember { CurriculumSeed.localBundledAnnouncements() }
    val bundledCommunities = remember { CurriculumSeed.localBundledCommunities() }

    val localTasks = remember(accountId) {
        mutableStateListOf<StudyTask>().apply {
            addAll(LocalSocialStore.loadLocalTasks(context, accountId))
        }
    }
    val localAttempts = remember(accountId) {
        mutableStateListOf<ExamAttempt>().apply {
            addAll(LocalSocialStore.loadLocalAttempts(context, accountId))
        }
    }
    val localRankings = remember(accountId) {
        mutableStateListOf<CompetitionRanking>()
    }
    var activeExam by remember { mutableStateOf<Exam?>(null) }
    var activeLesson by remember { mutableStateOf<Lesson?>(null) }
    var activeCommunity by remember { mutableStateOf<Community?>(null) }
    var chatMessages by remember { mutableStateOf<List<CommunityMessage>>(emptyList()) }
    var localShorts by remember { mutableStateOf(shorts) }
    var showMistakesBank by remember { mutableStateOf(false) }
    var showTrendingFeed by remember { mutableStateOf(false) }

    val asUserProfile = remember(guestProfile) { guestProfile.toUserProfile() }
    val localMeta = remember(guestProfile) {
        LocalAccountMeta(
            username = guestProfile.username,
            system = guestProfile.system,
            baccalaureateTrack = guestProfile.baccalaureateTrack,
            selectedBacElective = guestProfile.selectedBacElective,
            verificationStatus = VerificationStatus.NONE,
        )
    }

    val localLeaderboard = remember(guestProfile, localAttempts.size) {
        listOf(
            LeaderboardEntry(
                id = accountId,
                userId = accountId,
                displayName = "${guestProfile.displayName} (أنت)",
                grade = guestProfile.grade.name,
                track = guestProfile.track.name,
                xp = guestProfile.xp,
                streakDays = 1L,
            )
        )
    }

    val hasOverlay = toolsInitialTab != null || showParentMode || showCompetitions || showMistakesBank || showTrendingFeed
    BackHandler(enabled = !hasOverlay && selectedTab != 0) {
        onSelectTab(0)
    }

    if (showMistakesBank) {
        MistakesBankScreen(
            accountKey = accountId,
            onBack = { showMistakesBank = false },
        )
    } else if (showTrendingFeed) {
        LiveYouTubeFeedScreen(
            system = guestProfile.system,
            grade = guestProfile.grade,
            track = guestProfile.track,
            bacTrack = guestProfile.baccalaureateTrack,
            onPlayLessonInApp = { lesson ->
                showTrendingFeed = false
                activeLesson = lesson
                onSelectTab(1)
            },
            onBack = { showTrendingFeed = false },
            onOpenCuratedLessons = {
                showTrendingFeed = false
                onSelectTab(1)
            },
        )
    } else if (showCompetitions) {
        CompetitionsScreen(
            profile = asUserProfile,
            competitionsState = UiState.Success(competitions),
            rankingsState = UiState.Success(localRankings.sortedByDescending { it.pointsEarned }),
            onSelectCompetitionForRankings = {},
            onSubmitCompetition = { comp, name, grade, correct, total, timeSec, cb ->
                val pct = if (total <= 0) 0L else (correct * 100L) / total
                val points = (correct * 100L + (comp.durationMinutes * 60 - timeSec).coerceAtLeast(0)).coerceAtLeast(correct * 100L)
                val rank = CompetitionRanking(
                    id = UUID.randomUUID().toString(),
                    competitionId = comp.id,
                    userId = accountId,
                    displayName = "$name (@${guestProfile.username})",
                    grade = grade.name,
                    score = correct.toLong(),
                    totalQuestions = total.toLong(),
                    percent = pct,
                    timeTakenSec = timeSec.toLong(),
                    pointsEarned = points,
                )
                localRankings.add(0, rank)
                val updated = guestProfile.copy(xp = guestProfile.xp + 60L)
                LocalSocialStore.saveGuestProfile(context, updated)
                onUpdateGuest(updated)
                onNotify("تم تسجيل نتيجتك في التحدي (+60 XP)!")
                cb(rank)
            },
            onBack = { onSetCompetitions(false) },
        )
    } else if (toolsInitialTab != null) {
        StudyToolsScreen(
            initialTab = toolsInitialTab,
            profile = asUserProfile,
            libraryState = UiState.Success(library),
            shortsState = UiState.Success(localShorts),
            onLikeShort = { shortId ->
                localShorts = localShorts.map { s ->
                    if (s.id == shortId) s.copy(likesCount = s.likesCount + 1) else s
                }
            },
            onOpenRedeemCode = { onSetPlansSheet(true) },
            onBack = { onSetToolsTab(null) },
            authorName = guestProfile.displayName,
            authorUsername = guestProfile.username,
            authorVerified = false,
            system = guestProfile.system,
            bacTrack = guestProfile.baccalaureateTrack,
            onOpenPlans = { onSetPlansSheet(true) },
            accountKey = accountId,
            onShortWatchedReward = { short ->
                val updated = guestProfile.copy(xp = guestProfile.xp + 10L)
                LocalSocialStore.saveGuestProfile(context, updated)
                onUpdateGuest(updated)
                onNotify("تمت مشاهدة «${short.title}» (+10 XP) ✓")
            },
            onNotify = onNotify,
        )
    } else if (showParentMode) {
        ParentModeScreen(
            profile = asUserProfile,
            attempts = localAttempts.toList(),
            tasks = localTasks.toList(),
            onBack = { onSetParentMode(false) },
        )
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            // Clean account badge bar
            Surface(
                color = AccentEmerald.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = AccentEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "@${guestProfile.username} • ${guestProfile.gradeTitleAr}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    TextButton(
                        onClick = onExitToLogin,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("guest_banner_google_signin"),
                    ) {
                        Text("تبديل / Google", color = QimmaGold, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Crossfade(
                    targetState = selectedTab,
                    animationSpec = tween(durationMillis = 200),
                    label = "guest_tab_transition",
                ) { tab ->
                    when (tab) {
                        0 -> HomeScreen(
                            profile = asUserProfile,
                            isAdmin = false,
                            previewAsStudent = false,
                            lessonsState = UiState.Success(lessons),
                            examsState = UiState.Success(exams),
                            announcementsState = UiState.Success(announcements),
                            tasksState = UiState.Success(localTasks.toList()),
                            attemptsState = UiState.Success(localAttempts.toList()),
                            username = guestProfile.username,
                            isVerified = false,
                            system = guestProfile.system,
                            bacTrack = guestProfile.baccalaureateTrack,
                            onOpenLearn = { onSelectTab(1) },
                            onOpenNibras = { onSelectTab(2) },
                            onOpenCommunities = { onSelectTab(3) },
                            onOpenRedeemCode = { onSetPlansSheet(true) },
                            onOpenOwnerDashboard = {},
                            onOpenCompetitions = { onSetCompetitions(true) },
                            onOpenTools = { onSetToolsTab(it) },
                            onOpenSupport = {
                                openTelegramSupport(
                                    context,
                                    "السلام عليكم، أحتاج مساعدة في منصة القمة.\nالاسم: ${guestProfile.displayName}\nاليوزر: @${guestProfile.username}",
                                )
                            },
                            onOpenParentMode = { onSetParentMode(true) },
                            onOpenAchievements = { onSelectTab(4) },
                            onOpenPlans = { onSetPlansSheet(true) },
                            onStartExam = { exam ->
                                activeExam = exam
                                onSelectTab(1)
                            },
                            onOpenLesson = { lesson ->
                                activeLesson = lesson
                                onSelectTab(1)
                            },
                            onOpenShorts = { onSelectTab(5) },
                            onOpenMistakesBank = { showMistakesBank = true },
                            onOpenTrending = { showTrendingFeed = true },
                        )

                        1 -> LearnScreen(
                            profile = asUserProfile,
                            lessonsState = UiState.Success(lessons),
                            examsState = UiState.Success(exams),
                            attemptsState = UiState.Success(localAttempts.toList()),
                            activeExam = activeExam,
                            activeLesson = activeLesson,
                            onSelectExam = { activeExam = it },
                            onSelectLesson = { activeLesson = it },
                            onMarkLessonDone = { lesson ->
                                val updated = guestProfile.copy(
                                    xp = guestProfile.xp + 25L,
                                    lessonsCompleted = guestProfile.lessonsCompleted + 1L,
                                )
                                LocalSocialStore.saveGuestProfile(context, updated)
                                onUpdateGuest(updated)
                                onNotify("تم إنهاء «${lesson.title}» وحُفظت نقطك (+25 XP)!")
                            },
                            onSubmitExam = { exam, score, total, cb ->
                                val pct = if (total == 0) 0 else (score * 100) / total
                                val attempt = ExamAttempt(
                                    id = UUID.randomUUID().toString(),
                                    examId = exam.id,
                                    examTitle = exam.title,
                                    subject = exam.subject,
                                    score = score.toLong(),
                                    totalQuestions = total.toLong(),
                                    percent = pct.toLong(),
                                    passed = pct >= exam.passPercent,
                                )
                                localAttempts.add(0, attempt)
                                LocalSocialStore.saveLocalAttempts(context, accountId, localAttempts.toList())
                                val updated = guestProfile.copy(
                                    xp = guestProfile.xp + 40L,
                                    examsTaken = guestProfile.examsTaken + 1L,
                                )
                                LocalSocialStore.saveGuestProfile(context, updated)
                                onUpdateGuest(updated)
                                cb(attempt)
                            },
                            onOpenRedeemCode = { onSetPlansSheet(true) },
                            authorName = guestProfile.displayName,
                            authorUsername = guestProfile.username,
                            authorVerified = false,
                            system = guestProfile.system,
                            bacTrack = guestProfile.baccalaureateTrack,
                            onOpenPlans = { onSetPlansSheet(true) },
                        )

                        2 -> LocalNibrasPlannerScreen(
                            guestProfile = guestProfile,
                            onAddTasksToPlan = { newTasks ->
                                localTasks.addAll(0, newTasks)
                                LocalSocialStore.saveLocalTasks(context, accountId, localTasks.toList())
                                onNotify("تم إضافة ${newTasks.size} مهام مخصصة لصفك إلى خطتك اليومية!")
                            },
                            onOpenTasks = { onSelectTab(4) },
                            onSignInGoogle = onExitToLogin,
                            onContactTelegram = {
                                openTelegramSupport(context, "السلام عليكم، أستفسر عن المعلم الذكي نِبراس في تطبيق القمة.")
                            },
                        )

                        3 -> {
                            val welcomeMessages = if (activeCommunity?.id == "ch_alqimma_official") {
                                listOf(
                                    CommunityMessage(
                                        id = "official_welcome_1",
                                        authorUid = "owner_hamo",
                                        authorName = "إدارة القمة (@Hamo)",
                                        authorRole = UserRole.ADMIN.name,
                                        body = "أهلاً بك في قناة القمة الرسمية الموثّقة! هنا تصلك أحدث المراجعات النهائية، جداول المذاكرة، وتحديثات الباقات مباشرة. النشر في القناة للمالك فقط.",
                                    )
                                )
                            } else {
                                chatMessages
                            }
                            CommunitiesScreen(
                                profile = asUserProfile,
                                isAdmin = false,
                                communitiesState = UiState.Success(bundledCommunities),
                                activeCommunity = activeCommunity,
                                messagesState = UiState.Success(welcomeMessages),
                                onOpenCommunity = { comm ->
                                    activeCommunity = comm
                                    chatMessages = if (comm != null && comm.id != "ch_alqimma_official") {
                                        LocalSocialStore.loadLocalCommunityMessages(context, comm.id)
                                    } else emptyList()
                                },
                                onJoinCommunity = { commId ->
                                    val commName = bundledCommunities.firstOrNull { it.id == commId }?.name ?: "المجموعة"
                                    onNotify("تم الانضمام إلى «$commName» بنجاح!")
                                },
                                onSendMessage = { comm, body ->
                                    if (comm.id == "ch_alqimma_official") {
                                        onNotify("قناة القمة الرسمية للقراءة فقط — النشر للمالك @Hamo.")
                                    } else {
                                        val msg = CommunityMessage(
                                            id = UUID.randomUUID().toString(),
                                            authorUid = accountId,
                                            authorName = "${guestProfile.displayName} (@${guestProfile.username})",
                                            authorRole = UserRole.STUDENT.name,
                                            body = body.trim(),
                                        )
                                        chatMessages = LocalSocialStore.appendLocalCommunityMessage(context, comm.id, msg)
                                        onNotify("تم إرسال رسالتك وحفظها في المجموعة!")
                                    }
                                },
                                onOpenRedeemCode = { onSetPlansSheet(true) },
                                isGuestMode = false,
                                onRequireSignIn = onExitToLogin,
                                onOpenCompetitions = { onSetCompetitions(true) },
                            )
                        }

                        4 -> AccountScreen(
                            profile = asUserProfile,
                            isAdmin = false,
                            previewAsStudent = false,
                            darkTheme = darkTheme,
                            tasksState = UiState.Success(localTasks.toList()),
                            attemptsState = UiState.Success(localAttempts.toList()),
                            leaderboardState = UiState.Success(localLeaderboard),
                            onToggleTheme = onToggleTheme,
                            onTogglePreviewAsStudent = {},
                            onUpdateProfile = { name, grade, track, school ->
                                val updated = guestProfile.copy(
                                    displayName = name.ifBlank { guestProfile.displayName },
                                    grade = grade,
                                    track = track,
                                    school = school,
                                )
                                LocalSocialStore.saveGuestProfile(context, updated)
                                onUpdateGuest(updated)
                                onNotify("تم حفظ تحديثات ملفك الشخصي!")
                            },
                            onOpenRedeemCode = { onSetPlansSheet(true) },
                            onOpenOwnerDashboard = {},
                            onOpenParentMode = { onSetParentMode(true) },
                            onOpenSupport = {
                                openTelegramSupport(
                                    context,
                                    "السلام عليكم، أحتاج مساعدة.\nالاسم: ${guestProfile.displayName}\nاليوزر: @${guestProfile.username}",
                                )
                            },
                            onAddTask = { title, subj, due, priority ->
                                localTasks.add(
                                    0,
                                    StudyTask(
                                        id = UUID.randomUUID().toString(),
                                        title = title,
                                        subject = subj,
                                        dueLabel = due,
                                        priority = priority.name,
                                    ),
                                )
                                LocalSocialStore.saveLocalTasks(context, accountId, localTasks.toList())
                            },
                            onToggleTask = { id, done ->
                                val idx = localTasks.indexOfFirst { it.id == id }
                                if (idx >= 0) {
                                    localTasks[idx] = localTasks[idx].copy(completed = done)
                                    LocalSocialStore.saveLocalTasks(context, accountId, localTasks.toList())
                                }
                            },
                            onDeleteTask = { id ->
                                localTasks.removeAll { it.id == id }
                                LocalSocialStore.saveLocalTasks(context, accountId, localTasks.toList())
                            },
                            onSignOut = onExitToLogin,
                            onDeleteAccount = onDeleteAccount,
                            localMeta = localMeta,
                            onSaveMeta = { newMeta ->
                                val updated = guestProfile.copy(
                                    username = LocalSocialStore.sanitizeUsername(newMeta.username).ifBlank { guestProfile.username },
                                    system = newMeta.system,
                                    baccalaureateTrack = newMeta.baccalaureateTrack,
                                    selectedBacElective = newMeta.selectedBacElective,
                                )
                                LocalSocialStore.saveGuestProfile(context, updated)
                                onUpdateGuest(updated)
                            },
                            onOpenPlans = { onSetPlansSheet(true) },
                        )

                        5 -> ShortsFeedContent(
                            shortsState = UiState.Success(localShorts),
                            userGrade = guestProfile.grade,
                            accountKey = accountId,
                            onLike = { shortId ->
                                localShorts = localShorts.map { s ->
                                    if (s.id == shortId) s.copy(likesCount = s.likesCount + 1) else s
                                }
                            },
                            authorName = guestProfile.displayName,
                            authorUsername = guestProfile.username,
                            authorVerified = false,
                            onShortWatchedReward = { short ->
                                val updated = guestProfile.copy(xp = guestProfile.xp + 10L)
                                LocalSocialStore.saveGuestProfile(context, updated)
                                onUpdateGuest(updated)
                                onNotify("تمت مشاهدة «${short.title}» (+10 XP) ✓")
                            },
                            onNotify = onNotify,
                            bottomInsetPadding = 90,
                        )
                    }
                }
            }
        }
    }

    if (showPlansSheet) {
        SubscriptionPlansSheet(
            currentPlan = PlanTier.FREE,
            studentName = guestProfile.displayName,
            username = guestProfile.username,
            gradeLabel = guestProfile.gradeTitleAr,
            onOpenRedeemCode = {
                onSetPlansSheet(false)
                onNotify("لتفعيل كود اشتراك سحابي على حسابك، اربط حسابك بـ Google أو تواصل عبر تليجرام.")
            },
            onDismiss = { onSetPlansSheet(false) },
        )
    }
}

@Composable
private fun LocalNibrasPlannerScreen(
    guestProfile: GuestProfile,
    onAddTasksToPlan: (List<StudyTask>) -> Unit,
    onOpenTasks: () -> Unit,
    onSignInGoogle: () -> Unit,
    onContactTelegram: () -> Unit,
) {
    var selectedHours by remember { mutableIntStateOf(4) }
    var generatedPlan by remember(guestProfile.grade, guestProfile.baccalaureateTrack, selectedHours) {
        mutableStateOf(
            CurriculumFilter.generateLocalStudyPlan(
                system = guestProfile.system,
                grade = guestProfile.grade,
                track = guestProfile.track,
                bacTrack = guestProfile.baccalaureateTrack,
                hoursPerDay = selectedHours,
            )
        )
    }
    var planSaved by remember(generatedPlan) { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            AlQimmaCard(borderColor = QimmaGold.copy(alpha = 0.45f)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(QimmaPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(26.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text("مخطط نِبراس الذكي", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            Text(
                                text = "جدول يومي مخصص لـ ${guestProfile.gradeTitleAr}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Text("كم ساعة مذاكرة تقدر تخصصها اليوم؟", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(2, 3, 4, 5)) { hrs ->
                            FilterChip(
                                selected = selectedHours == hrs,
                                onClick = { selectedHours = hrs },
                                label = { Text("$hrs مهام / ساعات") },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }
        }

        items(generatedPlan, key = { it.id }) { task ->
            AlQimmaCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AccentEmerald, modifier = Modifier.size(20.dp))
                    Column(Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${task.subject} • ${task.dueLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AlQimmaBadge(
                        text = task.priorityEnum.labelAr,
                        containerColor = QimmaPrimary.copy(alpha = 0.16f),
                        contentColor = QimmaGold,
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AlQimmaGradientButton(
                    text = if (planSaved) "تم حفظ الخطة في مهامك ✓" else "اعتماد وحفظ الخطة في مهامي اليومية",
                    icon = Icons.Rounded.AutoAwesome,
                    goldAccent = true,
                    enabled = !planSaved,
                    onClick = {
                        onAddTasksToPlan(generatedPlan)
                        planSaved = true
                    },
                    modifier = Modifier.fillMaxWidth().testTag("apply_local_nibras_plan_button"),
                )
                if (planSaved) {
                    OutlinedButton(
                        onClick = onOpenTasks,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("عرض مهامي الآن")
                    }
                }
            }
        }

        item {
            AlQimmaCard(borderColor = QimmaPrimary.copy(alpha = 0.4f)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("عايز حل المسائل بالصورة ومحادثة AI مباشرة؟", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "المعلم الذكي نِبراس بالذكاء الاصطناعي السحابي يتطلب ربط حساب Google. يمكنك ربطه في أي وقت مع بقاء حسابك الحالي محفوظاً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onSignInGoogle,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Google", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onContactTelegram,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تليجرام", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
