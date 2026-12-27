package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.Button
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.Community
import com.example.data.CommunityMessage
import com.example.data.CurriculumSeed
import com.example.data.Exam
import com.example.data.ExamAttempt
import com.example.data.GuestProfile
import com.example.data.Lesson
import com.example.data.LocalAccountMeta
import com.example.data.LocalSocialStore
import com.example.data.PlanTier
import com.example.data.StudyTask
import com.example.data.UserRole
import com.example.data.VerificationStatus
import com.example.data.openTelegramSupport
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaGradientButton
import com.example.ui.components.SubscriptionPlansSheet
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import java.util.UUID

/**
 * Purely local guest experience entered via Name + @username + System/Grade/Track.
 * Never performs Firestore reads/writes; Google Sign-In remains required for cloud sync,
 * real-time communities, competitions, and Nibras cloud AI.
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
) {
    val context = LocalContext.current
    val lessons = remember { CurriculumSeed.localBundledLessons() }
    val exams = remember { CurriculumSeed.localBundledExams() }
    val shorts = remember { CurriculumSeed.localBundledShorts() }
    val library = remember { CurriculumSeed.localBundledLibrary() }
    val announcements = remember { CurriculumSeed.localBundledAnnouncements() }
    val bundledCommunities = remember { CurriculumSeed.localBundledCommunities() }

    val localTasks = remember {
        mutableStateListOf<StudyTask>().apply {
            addAll(LocalSocialStore.loadGuestTasks(context))
        }
    }
    val localAttempts = remember {
        mutableStateListOf<ExamAttempt>().apply {
            addAll(LocalSocialStore.loadGuestAttempts(context))
        }
    }
    var activeExam by remember { mutableStateOf<Exam?>(null) }
    var activeLesson by remember { mutableStateOf<Lesson?>(null) }
    var activeCommunity by remember { mutableStateOf<Community?>(null) }
    var localShorts by remember { mutableStateOf(shorts) }

    val asUserProfile = remember(guestProfile) { guestProfile.toUserProfile() }
    val localMeta = remember(guestProfile) {
        LocalAccountMeta(
            username = guestProfile.username,
            system = guestProfile.system,
            baccalaureateTrack = guestProfile.baccalaureateTrack,
            verificationStatus = VerificationStatus.NONE,
        )
    }

    val hasOverlay = toolsInitialTab != null || showParentMode
    BackHandler(enabled = !hasOverlay && selectedTab != 0) {
        onSelectTab(0)
    }

    if (toolsInitialTab != null) {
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
            // Subtle honest local-mode banner
            Surface(
                color = QimmaGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.35f)),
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
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = QimmaGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "وضع الزائر (${guestProfile.gradeTitleAr}) — محفوظ على جهازك فقط",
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
                        Text("سجّل بـ Google", color = QimmaGold, fontWeight = FontWeight.ExtraBold)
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
                            onOpenCompetitions = {
                                onNotify("المسابقات المباشرة تتطلب تسجيل الدخول بحساب Google.")
                            },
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
                                onNotify("تم إنهاء «${lesson.title}» (+25 XP محلياً)!")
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
                                LocalSocialStore.saveGuestAttempts(context, localAttempts.toList())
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

                        2 -> CloudSignInRequiredCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "المساعد الذكي نِبراس",
                            description = "لمحادثة المساعد الذكي وحل صور المسائل ومزامنة محادثاتك سحابياً، سجّل الدخول بحساب Google أولاً.",
                            onSignIn = onExitToLogin,
                            onContactTelegram = {
                                openTelegramSupport(context, "السلام عليكم، أستفسر عن المساعد الذكي نِبراس في تطبيق القمة.")
                            },
                        )

                        3 -> {
                            val welcomeMessages = remember(activeCommunity?.id) {
                                if (activeCommunity?.id == "ch_alqimma_official") {
                                    listOf(
                                        CommunityMessage(
                                            id = "official_welcome_1",
                                            authorUid = "owner_hamo",
                                            authorName = "إدارة القمة (@Hamo)",
                                            authorRole = UserRole.ADMIN.name,
                                            body = "أهلاً بك في قناة القمة الرسمية الموثّقة! هنا تصلك أحدث المراجعات النهائية، جداول المذاكرة، وتحديثات الباقات مباشرة. النشر في القناة للمالك فقط.",
                                        )
                                    )
                                } else emptyList()
                            }
                            CommunitiesScreen(
                                profile = asUserProfile,
                                isAdmin = false,
                                communitiesState = UiState.Success(bundledCommunities),
                                activeCommunity = activeCommunity,
                                messagesState = UiState.Success(welcomeMessages),
                                onOpenCommunity = { activeCommunity = it },
                                onJoinCommunity = {
                                    onNotify("للانضمام والتفاعل في المجموعات سحابياً، سجّل الدخول بـ Google.")
                                },
                                onSendMessage = { _, _ ->
                                    onNotify("سجّل الدخول بحساب Google للمشاركة في النقاش.")
                                },
                                onOpenRedeemCode = { onSetPlansSheet(true) },
                                isGuestMode = true,
                                onRequireSignIn = onExitToLogin,
                            )
                        }

                        4 -> AccountScreen(
                            profile = asUserProfile,
                            isAdmin = false,
                            previewAsStudent = false,
                            darkTheme = darkTheme,
                            tasksState = UiState.Success(localTasks.toList()),
                            attemptsState = UiState.Success(localAttempts.toList()),
                            leaderboardState = UiState.Success(emptyList()),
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
                                onNotify("تم تحديث بياناتك محلياً.")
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
                                LocalSocialStore.saveGuestTasks(context, localTasks.toList())
                            },
                            onToggleTask = { id, done ->
                                val idx = localTasks.indexOfFirst { it.id == id }
                                if (idx >= 0) {
                                    localTasks[idx] = localTasks[idx].copy(completed = done)
                                    LocalSocialStore.saveGuestTasks(context, localTasks.toList())
                                }
                            },
                            onDeleteTask = { id ->
                                localTasks.removeAll { it.id == id }
                                LocalSocialStore.saveGuestTasks(context, localTasks.toList())
                            },
                            onSignOut = onExitToLogin,
                            localMeta = localMeta,
                            onSaveMeta = { newMeta ->
                                val updated = guestProfile.copy(
                                    username = LocalSocialStore.sanitizeUsername(newMeta.username).ifBlank { guestProfile.username },
                                    system = newMeta.system,
                                    baccalaureateTrack = newMeta.baccalaureateTrack,
                                )
                                LocalSocialStore.saveGuestProfile(context, updated)
                                onUpdateGuest(updated)
                            },
                            onOpenPlans = { onSetPlansSheet(true) },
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
                onNotify("لتفعيل كود اشتراك سحابي على حسابك، سجّل الدخول بحساب Google أولاً.")
            },
            onDismiss = { onSetPlansSheet(false) },
        )
    }
}

@Composable
private fun CloudSignInRequiredCard(
    icon: ImageVector,
    title: String,
    description: String,
    onSignIn: () -> Unit,
    onContactTelegram: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        AlQimmaCard(borderColor = QimmaGold.copy(alpha = 0.45f)) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(QimmaPrimary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(34.dp))
                }
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                AlQimmaGradientButton(
                    text = "تسجيل الدخول بحساب Google",
                    icon = Icons.AutoMirrored.Rounded.Login,
                    goldAccent = true,
                    onClick = onSignIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_cloud_signin_button"),
                )
                OutlinedButton(
                    onClick = onContactTelegram,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("التواصل عبر تليجرام")
                }
            }
        }
    }
}
