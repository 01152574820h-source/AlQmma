package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.Announcement
import com.example.data.BaccalaureateTrack
import com.example.data.CurriculumFilter
import com.example.data.EducationSystem
import com.example.data.Exam
import com.example.data.ExamAttempt
import com.example.data.LeagueTier
import com.example.data.Lesson
import com.example.data.OWNER_USERNAME
import com.example.data.SmartLearningStores
import com.example.data.StudyTask
import com.example.data.UserProfile
import com.example.data.WatchAndDownloadStore
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaDrawableImage
import com.example.ui.components.AlQimmaGradientButton
import com.example.ui.components.YouTubeThumbnailImage
import com.example.ui.components.accentTextColor
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.QimmaPrimaryDeep
import com.example.ui.theme.StatusSuccessDark
import java.util.Calendar

@Composable
fun HomeScreen(
    profile: UserProfile?,
    isAdmin: Boolean,
    previewAsStudent: Boolean,
    lessonsState: UiState<List<Lesson>>,
    examsState: UiState<List<Exam>>,
    announcementsState: UiState<List<Announcement>>,
    tasksState: UiState<List<StudyTask>> = UiState.Success(emptyList()),
    attemptsState: UiState<List<ExamAttempt>> = UiState.Success(emptyList()),
    username: String = "student",
    isVerified: Boolean = false,
    system: EducationSystem = EducationSystem.THANAWEya,
    bacTrack: BaccalaureateTrack = BaccalaureateTrack.MEDICINE_LIFE,
    onOpenLearn: () -> Unit,
    onOpenNibras: () -> Unit,
    onOpenCommunities: () -> Unit,
    onOpenRedeemCode: () -> Unit,
    onOpenOwnerDashboard: () -> Unit,
    onOpenCompetitions: () -> Unit,
    onOpenTools: (Int) -> Unit,
    onOpenSupport: (Int) -> Unit,
    onOpenParentMode: () -> Unit,
    onOpenAchievements: () -> Unit = {},
    onOpenPlans: () -> Unit = onOpenRedeemCode,
    onStartExam: (Exam) -> Unit,
    onOpenLesson: (Lesson) -> Unit,
    onOpenShorts: () -> Unit = { onOpenTools(1) },
    onOpenMistakesBank: () -> Unit = {},
    onOpenTrending: () -> Unit = onOpenLearn,
    shortsState: UiState<List<com.example.data.StudyShort>> = UiState.Success(emptyList()),
    selectedBacElective: String = "",
    onDailyCheckIn: (streakDays: Long, xpBonus: Long) -> Unit = { _, _ -> },
    onOpenSearch: () -> Unit = {},
    libraryState: UiState<List<com.example.data.LibraryItem>> = UiState.Success(emptyList()),
    unreadNotificationsCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onOpenTeachers: () -> Unit = {},
) {
    val context = LocalContext.current
    val showOwnerEntry = isAdmin && !previewAsStudent
    val allLessons = (lessonsState as? UiState.Success)?.data.orEmpty()
    val allExams = (examsState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val attempts = (attemptsState as? UiState.Success)?.data.orEmpty()

    var promoDismissed by remember { mutableStateOf(false) }
    var heroVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { heroVisible = true }

    val accountKey = profile?.userId?.ifBlank { username } ?: username
    val watchedIds = remember(accountKey, allLessons.size) {
        WatchAndDownloadStore.getWatchedLessonIds(context, accountKey)
    }
    val watchedMinutes = remember(accountKey, watchedIds.size) {
        WatchAndDownloadStore.getTotalWatchedMinutes(context, accountKey)
    }
    val lastLessonId = remember(accountKey, watchedIds.size) {
        WatchAndDownloadStore.getLastWatchedLessonId(context, accountKey)
    }
    val mistakesCount = remember(accountKey, attempts.size) {
        SmartLearningStores.unmasteredMistakesCount(context, accountKey)
    }
    val daysToExams = remember { SmartLearningStores.daysUntilFinalExams() }
    val realShorts = (shortsState as? UiState.Success)?.data.orEmpty()
    val creatorApprovedShorts = remember(accountKey) {
        com.example.data.CreatorShortsStore.listPublishedCreatorShorts(context)
    }
    val vipReelIds = remember(accountKey) {
        com.example.data.CreatorShortsStore.getVipReelIds(context)
    }
    val grade = profile?.gradeEnum
    val track = profile?.trackEnum
    val previewReels = remember(realShorts, creatorApprovedShorts, system, grade, track, bacTrack, selectedBacElective) {
        val ids = realShorts.map { it.id }.toSet()
        val combined = creatorApprovedShorts.filterNot { it.id in ids } + realShorts
        if (grade == null || track == null) {
            combined.take(8)
        } else {
            combined.filter {
                CurriculumFilter.matchesShort(it, system, grade, track, bacTrack, selectedBacElective)
            }.take(8)
        }
    }
    val gradeLabel = remember(profile, system, bacTrack) {
        if (profile != null) {
            CurriculumFilter.gradeTrackTitle(system, profile.gradeEnum, profile.trackEnum, bacTrack)
        } else {
            "القمة التعليمية"
        }
    }

    // Strict grade & system/track/subject filtering (ZERO leakage fallback!)
    val myLessons = remember(allLessons, system, grade, track, bacTrack, selectedBacElective) {
        if (grade == null || track == null) {
            allLessons
        } else {
            allLessons.filter { CurriculumFilter.matchesLesson(it, system, grade, track, bacTrack, selectedBacElective) }
        }
    }
    val myExams = remember(allExams, system, grade, track, bacTrack, selectedBacElective) {
        if (grade == null || track == null) {
            allExams
        } else {
            allExams.filter { CurriculumFilter.matchesExam(it, system, grade, track, bacTrack, selectedBacElective) }
        }
    }
    val allLibrary = (libraryState as? UiState.Success)?.data.orEmpty()
    val myLibrary = remember(allLibrary, system, grade, track, bacTrack, selectedBacElective) {
        if (grade == null || track == null) allLibrary
        else allLibrary.filter { CurriculumFilter.matchesLibraryItem(it, system, grade, track, bacTrack, selectedBacElective) }
    }
    val completedInScope = remember(myLessons, watchedIds) {
        myLessons.count { it.id in watchedIds }
    }
    val scopeProgress = remember(myLessons, completedInScope) {
        if (myLessons.isEmpty()) 0f else (completedInScope.toFloat() / myLessons.size.toFloat()).coerceIn(0f, 1f)
    }
    val mySubjects = remember(myLessons) {
        myLessons.map { it.subject }.distinct().sorted()
    }
    val continueLesson = remember(myLessons, lastLessonId) {
        myLessons.firstOrNull { it.id == lastLessonId }
            ?: myLessons.firstOrNull { it.id !in watchedIds }
            ?: myLessons.firstOrNull()
    }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 4..11 -> "صباح الإنجاز"
            in 12..16 -> "نهارك سعيد"
            else -> "مساء التركيز"
        }
    }

    val xp = profile?.xp ?: 0L
    val xpGoalProgress by animateFloatAsState(
        targetValue = ((xp % 500L) / 500f).coerceIn(0.08f, 1f),
        animationSpec = tween(700),
        label = "xp_ring",
    )
    val streakDays = profile?.streakDays ?: 1L
    val watchedCount = (watchedIds.size.toLong()).coerceAtLeast(profile?.lessonsCompleted ?: 0L)
    val hasPro = profile?.hasProAccess == true
    val pendingTasks = tasks.count { !it.completed }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Sleek Obsidian + Emerald + Gold Student Hero (dramatic VIP distinction!)
            item {
                AnimatedVisibility(
                    visible = heroVisible,
                    enter = fadeIn(tween(340)) + slideInVertically(tween(340)) { -it / 8 },
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        border = BorderStroke(
                            width = if (hasPro) 2.dp else 1.dp,
                            color = if (hasPro) QimmaGold else QimmaGold.copy(alpha = 0.34f),
                        ),
                        color = Color.Transparent,
                        shadowElevation = if (hasPro) 12.dp else 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.linearGradient(
                                    if (hasPro) listOf(Color(0xFF2E240D), QimmaPrimaryDeep, NavyDeep)
                                    else listOf(QimmaPrimaryDeep, NavyDeep, NavyDeep)
                                )
                            ),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                if (hasPro) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        AlQimmaBadge(
                                            text = "عضو القمة VIP الذهبي",
                                            containerColor = QimmaGold,
                                            contentColor = NavyDeep,
                                            icon = Icons.Rounded.WorkspacePremium,
                                        )
                                        Text(
                                            text = "كل المزايا مفتوحة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = QimmaGold.copy(alpha = 0.9f),
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                                IconButton(
                                    onClick = onOpenNotifications,
                                    modifier = Modifier.testTag("home_notifications_button"),
                                ) {
                                    Box {
                                        Icon(
                                            imageVector = Icons.Rounded.Notifications,
                                            contentDescription = "الإشعارات",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp),
                                        )
                                        if (unreadNotificationsCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(QimmaGold),
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "$greeting، ${profile?.displayName?.ifBlank { "بطل القمة" } ?: "بطل القمة"}",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (isVerified) {
                                            TelegramVerifiedCircle(size = 18.dp)
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = "@$username",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = QimmaGold,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(100.dp),
                                            color = Color.White.copy(alpha = 0.12f),
                                        ) {
                                            Text(
                                                text = gradeLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }

                                // XP Progress Ring
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onOpenAchievements),
                                ) {
                                    CircularProgressIndicator(
                                        progress = { xpGoalProgress },
                                        color = QimmaGold,
                                        trackColor = Color.White.copy(alpha = 0.16f),
                                        strokeWidth = 5.dp,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "$xp",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        Text(
                                            text = "XP",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = QimmaGold,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }

                            // 3-Column Live Study Telemetry Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                HeroMetricPill(
                                    icon = Icons.Rounded.Schedule,
                                    value = "$watchedMinutes د",
                                    label = "مشاهدة",
                                    accent = QimmaElectric,
                                    modifier = Modifier.weight(1f),
                                )
                                HeroMetricPill(
                                    icon = Icons.Rounded.CheckCircle,
                                    value = "$watchedCount",
                                    label = "درس مكتمل",
                                    accent = AccentEmerald,
                                    modifier = Modifier.weight(1f),
                                )
                                HeroMetricPill(
                                    icon = Icons.Rounded.LocalFireDepartment,
                                    value = "$streakDays يوم",
                                    label = "استمرارية",
                                    accent = QimmaGold,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (myLessons.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "تقدمك في منهج صفك",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.82f),
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "$completedInScope / ${myLessons.size} (${(scopeProgress * 100).toInt()}%)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = QimmaGold,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { scopeProgress },
                                        color = QimmaGold,
                                        trackColor = Color.White.copy(alpha = 0.16f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(100.dp)),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1.25 Real Daily Check-in & 7-Day Streak Card
            item {
                val todayEpoch = remember { com.example.data.DailyCheckInLogic.currentEpochDay() }
                var checkInRefresh by remember { mutableStateOf(0) }
                val checkInState = remember(accountKey, checkInRefresh) {
                    com.example.data.DailyEngagementStore.load(context, accountKey)
                }
                val claimedToday = checkInState.isCheckedInToday(todayEpoch)
                val realStreak = checkInState.effectiveStreak(todayEpoch).coerceAtLeast(if (claimedToday) 1L else 0L)
                val weekDots = remember(checkInState, todayEpoch) {
                    com.example.data.DailyCheckInLogic.lastSevenDaysStatus(checkInState, todayEpoch)
                }
                val nextBonus = if ((realStreak + 1L) % 7L == 0L) {
                    com.example.data.DailyCheckInLogic.DAILY_CHECKIN_XP_BONUS + 35L
                } else {
                    com.example.data.DailyCheckInLogic.DAILY_CHECKIN_XP_BONUS
                }
                val dayLabels = remember { listOf("٦", "٥", "٤", "٣", "٢", "أمس", "اليوم") }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = if (claimedToday) 1.dp else 1.5.dp,
                        color = if (claimedToday) StatusSuccessDark.copy(alpha = 0.45f) else QimmaGold.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("daily_checkin_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background((if (claimedToday) StatusSuccessDark else QimmaGold).copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (claimedToday) Icons.Rounded.CheckCircle else Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = if (claimedToday) StatusSuccessDark else QimmaGold,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (claimedToday) "تم تسجيل حضورك اليوم ✓" else "مكافأة الدخول اليومي",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    Text(
                                        text = if (realStreak > 0L) "سلسلة التزامك: $realStreak يوم متتالي" else "ابدأ سلسلتك اليوم واكسب +$nextBonus XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (!claimedToday) {
                                Surface(
                                    onClick = {
                                        val res = com.example.data.DailyEngagementStore.claimToday(context, accountKey, todayEpoch)
                                        if (res.claimedNow) {
                                            checkInRefresh += 1
                                            onDailyCheckIn(res.newState.streakDays, res.xpAwarded)
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = QimmaGold,
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("claim_daily_xp_button"),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "استلم +$nextBonus XP",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = NavyDeep,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    onClick = onOpenCompetitions,
                                    shape = RoundedCornerShape(14.dp),
                                    color = QimmaPrimary.copy(alpha = 0.14f),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "تحدي اليوم",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = accentTextColor(),
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }

                        // Real 7-day calendar check-in indicators
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            weekDots.forEachIndexed { idx, (_, done) ->
                                val isToday = idx == 6
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    done -> StatusSuccessDark
                                                    isToday -> QimmaGold.copy(alpha = 0.25f)
                                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                                }
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (done) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "حضور", tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        text = dayLabels.getOrElse(idx) { "" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isToday) QimmaGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Normal,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1.5 Weekly League & Exam Countdown Strip
            item {
                val league = LeagueTier.forXp(xp)
                val leagueProgress = league.progressFor(xp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        onClick = onOpenAchievements,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.4f)),
                        modifier = Modifier.weight(1.3f),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(18.dp))
                                Text(league.labelAr, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = QimmaGold, maxLines = 1)
                            }
                            LinearProgressIndicator(
                                progress = { leagueProgress },
                                color = QimmaGold,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(100.dp)),
                            )
                            Text(
                                text = if (league == LeagueTier.QIMMA) "أعلى مستوى! حافظ على الصدارة" else "باقي ${(league.nextXp - xp).coerceAtLeast(0L)} XP للترقية",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.38f)),
                        modifier = Modifier.weight(0.95f),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(Icons.Rounded.Event, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                            Text(
                                text = "$daysToExams يوم",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = AccentCyan,
                            )
                            Text(
                                text = "على الامتحانات",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // 1.5 Unified Search Pill
            item {
                Surface(
                    onClick = onOpenSearch,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("home_unified_search_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "بحث موحد",
                            tint = QimmaElectric,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "ابحث في الدروس، الامتحانات، المذكرات، الريلز، المدرسين...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 2. Owner Shortcut (admin only)
            if (showOwnerEntry) {
                item {
                    Surface(
                        onClick = onOpenOwnerDashboard,
                        shape = RoundedCornerShape(18.dp),
                        color = QimmaGold.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_owner_dashboard_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(QimmaGold.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = QimmaGold)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("لوحة تحكم المالك (@$OWNER_USERNAME)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = QimmaGold)
                                Text("إدارة الدروس والملفات والطلاب وأكواد الاشتراك", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // 3. Continue Watching Featured Card
            if (continueLesson != null) {
                item {
                    val isWatched = continueLesson.id in watchedIds
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "واصل التعلّم",
                            style = MaterialTheme.typography.labelSmall,
                            color = QimmaGold,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        SectionHeaderRow(
                            title = if (lastLessonId != null && continueLesson.id == lastLessonId) "استكمال الدراسة من حيث توقفت" else "ابدأ بهذا الدرس المقترح",
                            actionLabel = "كل الدروس",
                            onAction = onOpenLearn,
                        )
                        Surface(
                            onClick = { onOpenLesson(continueLesson) },
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, QimmaPrimary.copy(alpha = 0.36f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_continue_watching_card"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(126.dp)
                                        .aspectRatio(16f / 10f)
                                        .clip(RoundedCornerShape(14.dp)),
                                ) {
                                    YouTubeThumbnailImage(
                                        videoUrl = continueLesson.videoUrl,
                                        subject = continueLesson.subject,
                                        contentDescription = continueLesson.title,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(NavyDeep.copy(alpha = 0.38f)),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(QimmaPrimary.copy(alpha = 0.92f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "تشغيل الدرس",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = NavyDeep.copy(alpha = 0.8f),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp),
                                    ) {
                                        Text(
                                            text = "${continueLesson.durationMinutes} د",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val resumeSec = remember(continueLesson.id, accountKey) {
                                        WatchAndDownloadStore.getLessonPlaybackPosition(context, continueLesson.id, accountKey)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AlQimmaBadge(text = continueLesson.subject)
                                        if (resumeSec >= 5L) {
                                            AlQimmaBadge(
                                                text = "استكمل ${WatchAndDownloadStore.formatDurationMMSS(resumeSec)}",
                                                containerColor = QimmaGold.copy(0.2f),
                                                contentColor = QimmaGold,
                                            )
                                        }
                                        if (isWatched) {
                                            AlQimmaBadge(
                                                text = "تمت ✓",
                                                containerColor = StatusSuccessDark.copy(0.18f),
                                                contentColor = StatusSuccessDark,
                                            )
                                        }
                                    }
                                    Text(
                                        text = continueLesson.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (resumeSec >= 5L) {
                                            "${continueLesson.teacherName} • توقفت عند ${WatchAndDownloadStore.formatDurationMMSS(resumeSec)}"
                                        } else {
                                            "${continueLesson.teacherName} • تشغيل داخل التطبيق"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. 2x2 Premium Bento Hub
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "مركز المذاكرة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BentoHubTile(
                            title = "الدروس والشرح",
                            subtitle = "${myLessons.size} فيديو مخصص لصفك",
                            icon = Icons.Rounded.PlayCircle,
                            accent = QimmaElectric,
                            onClick = onOpenLearn,
                            tag = "home_bento_lessons",
                            modifier = Modifier.weight(1f),
                        )
                        BentoHubTile(
                            title = "ريلز القمة",
                            subtitle = "مقاطع سريعة وملخصات VIP",
                            icon = Icons.Rounded.VideoLibrary,
                            accent = AccentRose,
                            onClick = onOpenShorts,
                            tag = "home_bento_shorts",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BentoHubTile(
                            title = "مذكرات PDF",
                            subtitle = "معاينة وتنزيل أوفلاين",
                            icon = Icons.Rounded.PictureAsPdf,
                            accent = QimmaGold,
                            onClick = { onOpenTools(0) },
                            tag = "home_bento_pdf",
                            modifier = Modifier.weight(1f),
                        )
                        BentoHubTile(
                            title = "المسابقات الحية",
                            subtitle = "نافس وارفع ترتيبك",
                            icon = Icons.Rounded.EmojiEvents,
                            accent = AccentCyan,
                            onClick = onOpenCompetitions,
                            tag = "home_bento_competitions",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 5. Horizontal Subject Art Banner Strip (matching reference subject cards)
            if (mySubjects.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeaderRow(
                            title = "موادك الدراسية",
                            actionLabel = "كل المواد",
                            onAction = onOpenLearn,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(mySubjects, key = { "home_subj_$it" }) { subj ->
                                val lessonCount = myLessons.count { it.subject == subj }
                                val subjGradient = when {
                                    subj.contains("فيزياء") -> listOf(Color(0xFF0A2463), Color(0xFF1557D0))
                                    subj.contains("كيمياء") -> listOf(Color(0xFF4A0E4E), Color(0xFF8B1E6E))
                                    subj.contains("أحياء") || subj.contains("احياء") -> listOf(Color(0xFF043D2C), Color(0xFF0B7A54))
                                    subj.contains("رياض") -> listOf(Color(0xFF172554), Color(0xFF1E40AF))
                                    subj.contains("عرب") -> listOf(Color(0xFF422006), Color(0xFF92400E))
                                    subj.contains("إنجليز") || subj.contains("انجليز") -> listOf(Color(0xFF311056), Color(0xFF5B21B6))
                                    else -> listOf(QimmaPrimaryDeep, QimmaPrimary)
                                }
                                Surface(
                                    onClick = onOpenLearn,
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .width(172.dp)
                                        .height(92.dp)
                                        .testTag("home_subject_card_$subj"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.horizontalGradient(subjGradient)),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .fillMaxWidth(0.62f)
                                                .fillMaxSize(),
                                        ) {
                                            AlQimmaDrawableImage(
                                                resId = subjectBannerRes(subj),
                                                contentDescription = subj,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(
                                                                subjGradient.first(),
                                                                subjGradient.first().copy(alpha = 0.35f),
                                                                Color.Transparent,
                                                            ),
                                                        ),
                                                    ),
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(100.dp),
                                                color = Color.Black.copy(alpha = 0.32f),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                            ) {
                                                Text(
                                                    text = "$lessonCount درس",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = QimmaGold,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                            Text(
                                                text = subj,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Black,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5.5 Live Trending Lessons Banner (neutral Al-Qimma branding!)
            item {
                Surface(
                    onClick = onOpenTrending,
                    shape = RoundedCornerShape(22.dp),
                    color = AccentRose.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.44f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_live_trending_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(AccentRose.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null, tint = AccentRose)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "الأكثر رواجاً لصفك الآن",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = AccentRose,
                            )
                            Text(
                                text = "أحدث وأعلى الدروس مشاهدة لـ $gradeLabel — محدّث تلقائياً",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 5.75 Vertical Portrait Preview Strip for "ريلز القمة" (Real StudyShorts + Creator Reels!)
            if (previewReels.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeaderRow(
                            title = "ريلز القمة السريعة",
                            actionLabel = "مشاهدة الكل",
                            onAction = onOpenShorts,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(previewReels, key = { "reel_prev_${it.id}" }) { reelItem ->
                                val isVipPreview = reelItem.accessEnum == com.example.data.AccessLevel.PRO || reelItem.id in vipReelIds
                                Surface(
                                    onClick = onOpenShorts,
                                    shape = RoundedCornerShape(20.dp),
                                    color = NavyDeep,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isVipPreview) QimmaGold.copy(alpha = 0.72f) else QimmaPrimary.copy(alpha = 0.38f),
                                    ),
                                    modifier = Modifier
                                        .width(126.dp)
                                        .height(186.dp),
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        YouTubeThumbnailImage(
                                            videoUrl = reelItem.youtubeUrl,
                                            subject = reelItem.subject,
                                            contentDescription = reelItem.title,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(NavyDeep.copy(alpha = 0.16f), NavyDeep.copy(alpha = 0.9f))
                                                    )
                                                ),
                                        )
                                        if (isVipPreview) {
                                            Surface(
                                                shape = RoundedCornerShape(100.dp),
                                                color = QimmaGold,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(7.dp),
                                            ) {
                                                Text(
                                                    text = "VIP",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = NavyDeep,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = NavyDeep.copy(alpha = 0.65f),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(36.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Rounded.PlayArrow,
                                                    contentDescription = "فتح الريل",
                                                    tint = if (isVipPreview) QimmaGold else Color.White,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(8.dp),
                                        ) {
                                            Text(
                                                text = reelItem.subject,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isVipPreview) QimmaGold else QimmaElectric,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = reelItem.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Smart Tools Strip (Nibras + Timer + Personal Mistakes Bank)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompactToolChip(
                        title = "نِبراس",
                        subtitle = if (pendingTasks > 0) "$pendingTasks مهام" else "خطة يومية",
                        icon = Icons.Rounded.AutoAwesome,
                        accent = AccentViolet,
                        onClick = onOpenNibras,
                        modifier = Modifier.weight(1f),
                    )
                    CompactToolChip(
                        title = "المؤقت",
                        subtitle = "تركيز بومودورو",
                        icon = Icons.Rounded.Timer,
                        accent = AccentCoral,
                        onClick = { onOpenTools(2) },
                        modifier = Modifier.weight(1f),
                    )
                    CompactToolChip(
                        title = "بنك الأخطاء",
                        subtitle = if (mistakesCount > 0) "$mistakesCount للمراجعة" else "ممتاز ✓",
                        icon = Icons.Rounded.Psychology,
                        accent = if (mistakesCount > 0) AccentRose else AccentEmerald,
                        onClick = onOpenMistakesBank,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // 7. Recommended Lessons Carousel with live YouTube thumbnails
            if (myLessons.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "RECOMMENDED FOR YOU",
                            style = MaterialTheme.typography.labelSmall,
                            color = QimmaElectric,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        SectionHeaderRow(
                            title = "مقترح لك حسب صفك ومسارك",
                            actionLabel = "عرض الكل",
                            onAction = onOpenLearn,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(myLessons.take(8), key = { it.id }) { lesson ->
                                val watched = lesson.id in watchedIds
                                Surface(
                                    onClick = { onOpenLesson(lesson) },
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (watched) StatusSuccessDark.copy(0.45f)
                                        else MaterialTheme.colorScheme.outlineVariant.copy(0.6f),
                                    ),
                                    modifier = Modifier.width(232.dp),
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 9f)
                                                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                                        ) {
                                            YouTubeThumbnailImage(
                                                videoUrl = lesson.videoUrl,
                                                subject = lesson.subject,
                                                contentDescription = lesson.title,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(NavyDeep.copy(alpha = 0.25f)),
                                            )
                                            if (watched) {
                                                Surface(
                                                    shape = RoundedCornerShape(100.dp),
                                                    color = StatusSuccessDark,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(8.dp),
                                                ) {
                                                    Text(
                                                        text = "تمت ✓",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(NavyDeep.copy(alpha = 0.72f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    Icons.Rounded.PlayArrow,
                                                    contentDescription = "تشغيل",
                                                    tint = QimmaGold,
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = lesson.subject,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accentTextColor(),
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = lesson.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${lesson.teacherName} • ${lesson.durationMinutes} د",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7.5 Latest PDF Notes & Teachers Directory Quick Strip (Real Firestore data only)
            if (myLibrary.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeaderRow(
                            title = "أحدث الملفات والمذكرات",
                            actionLabel = "المكتبة",
                            onAction = { onOpenTools(0) },
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(myLibrary.take(6), key = { "hpdf_${it.id}" }) { pdf ->
                                Surface(
                                    onClick = { onOpenTools(0) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, QimmaGold.copy(0.32f)),
                                    modifier = Modifier.width(210.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(QimmaGold.copy(0.16f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(22.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pdf.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${pdf.subject} • ${pdf.pagesCount} ص", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    onClick = onOpenTeachers,
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, QimmaElectric.copy(alpha = 0.36f)),
                    modifier = Modifier.fillMaxWidth().testTag("home_teachers_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(QimmaPrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.School, contentDescription = null, tint = QimmaElectric)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("دليل المدرسين والمتابعة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                            Text("تصفّح مدرّسي صفك ومحاضراتهم ومذكراتهم ومقاطعهم", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AlQimmaBadge(text = "تصفّح", containerColor = QimmaPrimary.copy(0.18f), contentColor = QimmaElectric)
                    }
                }
            }

            // 8. Official Verified Channel Banner
            item {
                Surface(
                    onClick = onOpenCommunities,
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(QimmaGold.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = QimmaGold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "قناة القمة الرسمية",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                TelegramVerifiedCircle(size = 16.dp)
                            }
                            Text(
                                text = announcements.firstOrNull()?.title ?: "تابع أحدث المراجعات والجداول والتنبيهات يومياً",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 9. Quick Exam Card if available
            myExams.firstOrNull()?.let { exam ->
                item {
                    AlQimmaCard(
                        onClick = { onStartExam(exam) },
                        borderColor = QimmaPrimary.copy(alpha = 0.35f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(QimmaPrimary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Quiz, contentDescription = null, tint = accentTextColor())
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("اختبر نفسك الآن", style = MaterialTheme.typography.labelSmall, color = accentTextColor(), fontWeight = FontWeight.Bold)
                                Text(exam.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${exam.questionCount} سؤال • ${exam.durationMinutes} دقيقة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // 10. Dismissible VIP Subscription Banner
            if (!hasPro && !promoDismissed) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = QimmaGold.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.48f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = QimmaGold)
                                    Text(
                                        text = "افتح كل المذكرات والشروحات VIP",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = QimmaGold,
                                    )
                                }
                                IconButton(
                                    onClick = { promoDismissed = true },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "إخفاء", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                text = "باقات مرنة مع متابعة يومية ومراجعات ليلة الامتحان — فعّل كودك أو اشترك عبر تليجرام.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            AlQimmaGradientButton(
                                text = "استعراض الباقات والاشتراك",
                                icon = Icons.Rounded.WorkspacePremium,
                                goldAccent = true,
                                onClick = onOpenPlans,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Column {
                Text(value, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.68f), maxLines = 1)
            }
        }
    }
}

@Composable
private fun BentoHubTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.34f)),
        modifier = modifier
            .heightIn(min = 112.dp)
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(23.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CompactToolChip(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier.heightIn(min = 66.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 8.dp),
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = accentTextColor(),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
