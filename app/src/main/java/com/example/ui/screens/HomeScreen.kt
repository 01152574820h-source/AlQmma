package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.material3.FilterChip
import java.util.Calendar
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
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
import com.example.R
import com.example.core.UiState
import com.example.data.AccessLevel
import com.example.data.Announcement
import com.example.data.AnnouncementCategory
import com.example.data.Exam
import com.example.data.ExamAttempt
import com.example.data.GradeScope
import com.example.data.Lesson
import com.example.data.StudyTask
import com.example.data.UserProfile
import com.example.ui.components.AlQimmaAmbientBackground
import com.example.data.BaccalaureateTrack
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaDrawableImage
import com.example.ui.components.AlQimmaEmptyState
import com.example.ui.components.AlQimmaSearchBar
import com.example.ui.components.AlQimmaSectionHeader
import com.example.ui.components.AlQimmaStatTile
import com.example.ui.components.AlQimmaXpRing
import com.example.ui.components.VipPromoBanner
import com.example.ui.components.accentTextColor
import com.example.ui.components.computeAchievements
import com.example.ui.components.computeStudentLevel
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
import com.example.ui.theme.StatusDangerDark
import com.example.ui.theme.StatusSuccessDark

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
) {
    val context = LocalContext.current
    val showOwnerEntry = isAdmin && !previewAsStudent
    val lessons = (lessonsState as? UiState.Success)?.data.orEmpty()
    val exams = (examsState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val attempts = (attemptsState as? UiState.Success)?.data.orEmpty()

    var searchQuery by remember { mutableStateOf("") }
    var promoDismissed by remember { mutableStateOf(false) }
    var heroVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { heroVisible = true }

    val levelInfo = remember(profile?.xp) { computeStudentLevel(profile?.xp ?: 0L) }
    val achievements = remember(profile, attempts, tasks) {
        computeAchievements(profile, attempts, tasks)
    }
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 4..11 -> "صباح الخير"
            in 12..16 -> "طاب يومك"
            else -> "مساء الخير"
        }
    }
    val countdownDays = remember {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.MONTH, Calendar.JUNE)
            set(Calendar.DAY_OF_MONTH, 15)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            if (before(now)) add(Calendar.YEAR, 1)
        }
        ((target.timeInMillis - now.timeInMillis) / (1000L * 60 * 60 * 24)).coerceAtLeast(1L)
    }
    val dailyTip = remember {
        val tips = listOf(
            "قسّم مذاكرتك لجلسات 25 دقيقة تركيز + 5 دقائق راحة باستخدام مؤقت بومودورو.",
            "بعد كل درس فيديو، حل 3 أسئلة على الأقل فوراً لتثبيت الفكرة في الذاكرة.",
            "ارفع أي مسألة صعبة للمساعد الذكي نِبراس واطلب الشرح خطوة بخطوة.",
            "نافس زملاءك في المسابقات اليومية لزيادة سرعتك ودقتك قبل الامتحان.",
            "راجع ملخصاتك في الصباح الباكر وركّز على حل امتحانات السنين السابقة.",
        )
        tips[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % tips.size]
    }
    val quickSubjects = remember {
        listOf("الفيزياء", "الكيمياء", "الأحياء", "اللغة العربية", "اللغة الإنجليزية", "الرياضيات", "التاريخ")
    }
    val unlockedCount = achievements.count { it.unlocked }
    val completedTasksCount = tasks.count { it.completed }
    val trimmedQuery = searchQuery.trim()

    val filteredLessons = remember(lessons, trimmedQuery) {
        if (trimmedQuery.isEmpty()) lessons
        else lessons.filter {
            it.title.contains(trimmedQuery, ignoreCase = true) ||
                it.subject.contains(trimmedQuery, ignoreCase = true) ||
                it.teacherName.contains(trimmedQuery, ignoreCase = true)
        }
    }
    val filteredExams = remember(exams, trimmedQuery) {
        if (trimmedQuery.isEmpty()) exams
        else exams.filter {
            it.title.contains(trimmedQuery, ignoreCase = true) ||
                it.subject.contains(trimmedQuery, ignoreCase = true)
        }
    }
    val bookmarkedLessons = remember(lessons) {
        val ids = runCatching {
            context.getSharedPreferences("alqimma_video_prefs", android.content.Context.MODE_PRIVATE)
                .getStringSet("bookmarked_lessons", emptySet())
                ?: emptySet()
        }.getOrDefault(emptySet())
        if (ids.isEmpty()) emptyList() else lessons.filter { it.id in ids }
    }

    AlQimmaAmbientBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Hero Student Level Card
            item {
                AnimatedVisibility(
                    visible = heroVisible,
                    enter = fadeIn() + slideInVertically { -it / 8 },
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            AlQimmaDrawableImage(
                                resId = R.drawable.img_hero_alqimma_1798324064479,
                                contentDescription = "بانر القمة الرئيسي",
                                modifier = Modifier
                                    .matchParentSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                NavyDeep.copy(alpha = 0.92f),
                                                QimmaPrimaryDeep.copy(alpha = 0.80f),
                                                NavyDeep.copy(alpha = 0.86f),
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AlQimmaBadge(
                                        text = profile?.planEnum?.labelAr ?: "مجاني",
                                        containerColor = QimmaGold.copy(alpha = 0.22f),
                                        contentColor = QimmaGold,
                                        icon = Icons.Rounded.WorkspacePremium,
                                    )
                                    if (profile != null) {
                                        AlQimmaBadge(
                                            text = "${profile.gradeEnum.labelAr} • ${profile.trackEnum.labelAr}",
                                            containerColor = Color.White.copy(alpha = 0.16f),
                                            contentColor = Color.White,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    AlQimmaXpRing(
                                        level = levelInfo.level,
                                        progress = levelInfo.progress,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "$greeting، ${profile?.displayName?.ifBlank { "بطل القمة" } ?: "بطل القمة"}",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "رتبتك: ${levelInfo.titleAr}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = QimmaGold,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "متبقي ${levelInfo.xpRemaining} XP للوصول للمستوى ${levelInfo.level + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Global Search Bar + Quick Subject Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AlQimmaSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "ابحث في الدروس، المواد، أو الامتحانات...",
                        modifier = Modifier.testTag("home_search_input"),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickSubjects) { subj ->
                            val selected = trimmedQuery.equals(subj, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { searchQuery = if (selected) "" else subj },
                                label = { Text(subj, maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }

            // Dismissible VIP Subscription Promo Banner for free/guest users
            if (trimmedQuery.isEmpty() && !promoDismissed && (profile?.hasProAccess != true || previewAsStudent)) {
                item {
                    VipPromoBanner(
                        onOpenPlans = onOpenPlans,
                        onRedeemCode = onOpenRedeemCode,
                        onDismiss = { promoDismissed = true },
                    )
                }
            }

            // Egyptian Baccalaureate Tracks Showcase
            if (trimmedQuery.isEmpty()) {
                item {
                    AlQimmaSectionHeader(
                        title = "مسارات البكالوريا المصرية",
                        subtitle = "ثانية وثالثة بكالوريا — اختر مسارك واستعرض الشروحات",
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(BaccalaureateTrack.entries) { bt ->
                            Surface(
                                onClick = { searchQuery = "بكالوريا" },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, QimmaPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier.width(235.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    AlQimmaBadge(
                                        text = bt.labelAr,
                                        containerColor = QimmaPrimary.copy(alpha = 0.16f),
                                        contentColor = accentTextColor(),
                                    )
                                    Text(
                                        text = "ثالثة: ${bt.grade3Subjects}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "ثانية: ${bt.grade2Choices}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search results quick panel
            if (trimmedQuery.isNotEmpty()) {
                item {
                    AlQimmaSectionHeader(
                        title = "نتائج البحث (${filteredLessons.size + filteredExams.size})",
                        actionLabel = "الكل",
                        onAction = onOpenLearn,
                    )
                }
                if (filteredLessons.isEmpty() && filteredExams.isEmpty()) {
                    item {
                        AlQimmaEmptyState(
                            title = "لا توجد نتائج مطابقة",
                            message = "جرّب البحث باسم المادة مثل «الفيزياء» أو «الكيمياء» أو اسم المدرس.",
                        )
                    }
                }
            } else {
                // Owner dashboard highlight card for admin
                if (showOwnerEntry) {
                    item {
                        Surface(
                            onClick = onOpenOwnerDashboard,
                            shape = RoundedCornerShape(20.dp),
                            color = QimmaGold.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_owner_dashboard_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(QimmaGold.copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AdminPanelSettings,
                                            contentDescription = null,
                                            tint = QimmaGold,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "لوحة المالك ومولد الأكواد",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "إدارة الطلاب، الأكواد، المسابقات، المجموعات والمحتوى",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                AlQimmaBadge(
                                    text = "فتح",
                                    containerColor = QimmaGold,
                                    contentColor = NavyDeep,
                                )
                            }
                        }
                    }
                }

                // XP, Streak, Exams Stats
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AlQimmaStatTile(
                            label = "نقاط XP",
                            value = "${profile?.xp ?: 0}",
                            icon = Icons.Rounded.Bolt,
                            accent = QimmaGold,
                            modifier = Modifier.weight(1f),
                        )
                        AlQimmaStatTile(
                            label = "الالتزام",
                            value = "${profile?.streakDays ?: 1} يوم",
                            icon = Icons.Rounded.LocalFireDepartment,
                            accent = AccentCoral,
                            modifier = Modifier.weight(1f),
                        )
                        AlQimmaStatTile(
                            label = "الأوسمة",
                            value = "$unlockedCount/${achievements.size}",
                            icon = Icons.Rounded.MilitaryTech,
                            accent = QimmaElectric,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Live Exam Countdown + Daily Study Tip
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Brush.linearGradient(listOf(QimmaPrimary, QimmaPrimaryDeep))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$countdownDays",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = QimmaGold,
                                    )
                                    Text(
                                        text = "يوم",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "العد التنازلي لامتحانات الثانوية",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "نصيحة اليوم: $dailyTip",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Daily Study Progress Card (from real study tasks)
                item {
                    AlQimmaCard(
                        onClick = if (tasks.isEmpty()) onOpenNibras else onOpenAchievements,
                        borderColor = AccentEmerald.copy(alpha = 0.35f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AccentEmerald.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TaskAlt,
                                    contentDescription = null,
                                    tint = AccentEmerald,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (tasks.isEmpty()) "صمّم خطة مذاكرتك مع نِبراس"
                                    else "إنجاز خطتك: $completedTasksCount من ${tasks.size} مهام",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (tasks.isEmpty()) "اضغط لإنشاء جدول يومي مخصص لصفك تلقائياً"
                                    else "استمر على نفس الإيقاع لرفع مستواك والحفاظ على الالتزام",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (tasks.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { completedTasksCount.toFloat() / tasks.size.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(100.dp)),
                                color = AccentEmerald,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            )
                        }
                    }
                }

                // Visual Bento Hub Grid
                item {
                    AlQimmaSectionHeader(
                        title = "مركز التفوق",
                        subtitle = "كل أدواتك الدراسية والتنافسية في مكان واحد",
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Highlighted Competitions Banner Card
                    Surface(
                        onClick = onOpenCompetitions,
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(QimmaPrimary, QimmaPrimaryDeep)
                                )
                            )
                            .testTag("bento_competitions_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(QimmaGold.copy(alpha = 0.24f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = QimmaGold,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ساحة المسابقات والتحديات",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                )
                                Text(
                                    text = "نافس أبطال دفعتك بسرعة ودقة وتصدّر منصة التتويج!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                )
                            }
                            AlQimmaBadge(
                                text = "ادخل",
                                containerColor = QimmaGold,
                                contentColor = NavyDeep,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 2-Column Bento Grid
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BentoHubTile(
                                title = "مقاطع Shorts",
                                subtitle = "فكرة امتحان في دقيقة",
                                icon = Icons.Rounded.VideoLibrary,
                                accent = AccentRose,
                                onClick = { onOpenTools(1) },
                                modifier = Modifier.weight(1f),
                            )
                            BentoHubTile(
                                title = "مكتبة PDF",
                                subtitle = "مذكرات محمية ومنظمة",
                                icon = Icons.Rounded.PictureAsPdf,
                                accent = AccentCyan,
                                onClick = { onOpenTools(0) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BentoHubTile(
                                title = "مؤقت التركيز",
                                subtitle = "جلسات بومودورو",
                                icon = Icons.Rounded.Timer,
                                accent = AccentEmerald,
                                onClick = { onOpenTools(2) },
                                modifier = Modifier.weight(1f),
                            )
                            BentoHubTile(
                                title = "اسأل نِبراس",
                                subtitle = "ذكاء اصطناعي وصور",
                                icon = Icons.Rounded.AutoAwesome,
                                accent = QimmaElectric,
                                onClick = onOpenNibras,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BentoHubTile(
                                title = "اسأل المعلم",
                                subtitle = "تواصل ودعم فوري",
                                icon = Icons.Rounded.QuestionAnswer,
                                accent = QimmaGold,
                                onClick = { onOpenSupport(0) },
                                modifier = Modifier.weight(1f),
                            )
                            BentoHubTile(
                                title = "ولي الأمر",
                                subtitle = "تقرير أداء جاهز",
                                icon = Icons.Rounded.FamilyRestroom,
                                accent = AccentViolet,
                                onClick = onOpenParentMode,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BentoHubTile(
                                title = "تفعيل كود",
                                subtitle = "افتح باقة VIP",
                                icon = Icons.Rounded.Key,
                                accent = StatusSuccessDark,
                                onClick = onOpenRedeemCode,
                                modifier = Modifier.weight(1f),
                            )
                            BentoHubTile(
                                title = "المجتمعات",
                                subtitle = "قنوات ومجموعات",
                                icon = Icons.Rounded.Campaign,
                                accent = AccentCyan,
                                onClick = onOpenCommunities,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Announcements & Live Sessions
                if (announcements.isNotEmpty()) {
                    item {
                        AlQimmaSectionHeader(title = "إعلانات وبث مباشر")
                    }
                    items(announcements.take(3), key = { it.id }) { ann ->
                        val isLive = ann.categoryEnum == AnnouncementCategory.LIVE
                        val accent = if (isLive) StatusDangerDark else accentTextColor()
                        AlQimmaCard(
                            borderColor = accent.copy(alpha = 0.42f),
                            onClick = if (ann.linkUrl.isNotBlank()) {
                                {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ann.linkUrl)))
                                    }
                                }
                            } else null,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AlQimmaBadge(
                                    text = if (isLive) "بث مباشر" else ann.categoryEnum.labelAr,
                                    containerColor = accent.copy(alpha = 0.16f),
                                    contentColor = accent,
                                    icon = if (isLive) Icons.Rounded.LiveTv else Icons.Rounded.Campaign,
                                )
                                Text(
                                    text = GradeScope.safeParse(ann.grade).labelAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = ann.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = ann.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Featured / Searched Exams
            if (trimmedQuery.isEmpty() || filteredExams.isNotEmpty()) {
                item {
                    AlQimmaSectionHeader(
                        title = if (trimmedQuery.isEmpty()) "امتحانات مقترحة" else "الامتحانات المطابقة",
                        subtitle = if (trimmedQuery.isEmpty()) "اختبر مستواك بتصحيح فوري وشرح مفصّل" else null,
                        actionLabel = "الكل",
                        onAction = onOpenLearn,
                    )
                }
                if (filteredExams.isEmpty()) {
                    item {
                        AlQimmaEmptyState(
                            title = "لا توجد امتحانات منشورة بعد",
                            message = if (showOwnerEntry) {
                                "افتح لوحة المالك واضغط «تجهيز المحتوى الأساسي» لإضافة الدروس والامتحانات فوراً."
                            } else {
                                "سيتم نشر امتحانات صفك قريباً من إدارة منصة القمة."
                            },
                            icon = Icons.Rounded.Quiz,
                            actionLabel = if (showOwnerEntry) "فتح لوحة المالك" else null,
                            onAction = if (showOwnerEntry) onOpenOwnerDashboard else null,
                        )
                    }
                } else {
                    items(filteredExams.take(4), key = { it.id }) { exam ->
                        AlQimmaCard(
                            onClick = { onStartExam(exam) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AlQimmaBadge(text = exam.subject)
                                    if (exam.accessEnum == AccessLevel.PRO) {
                                        AlQimmaBadge(
                                            text = "VIP",
                                            containerColor = QimmaGold.copy(alpha = 0.2f),
                                            contentColor = QimmaGold,
                                        )
                                    }
                                }
                                Text(
                                    text = "${exam.durationMinutes} د • ${exam.questionCount} سؤال",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = exam.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Quick Resume — Bookmarked Lessons (real local bookmarks)
            if (trimmedQuery.isEmpty() && bookmarkedLessons.isNotEmpty()) {
                item {
                    AlQimmaSectionHeader(
                        title = "محفوظاتك السريعة",
                        subtitle = "${bookmarkedLessons.size} درس محفوظ للمراجعة",
                        actionLabel = "الفيديوهات",
                        onAction = onOpenLearn,
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(bookmarkedLessons.take(6), key = { "bm_${it.id}" }) { lesson ->
                            Surface(
                                onClick = { onOpenLesson(lesson) },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.45f)),
                                modifier = Modifier.width(210.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        AlQimmaBadge(text = lesson.subject)
                                        Icon(
                                            imageVector = Icons.Rounded.Bookmark,
                                            contentDescription = "درس محفوظ",
                                            tint = QimmaGold,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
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
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Latest / Searched Lessons
            if (filteredLessons.isNotEmpty()) {
                item {
                    AlQimmaSectionHeader(
                        title = if (trimmedQuery.isEmpty()) "أحدث الدروس" else "الدروس المطابقة",
                        actionLabel = "المزيد",
                        onAction = onOpenLearn,
                    )
                }
                items(filteredLessons.take(4), key = { it.id }) { lesson ->
                    AlQimmaCard(onClick = { onOpenLesson(lesson) }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(QimmaPrimary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = accentTextColor(),
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lesson.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${lesson.subject} • ${lesson.teacherName} • ${lesson.durationMinutes} د",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(18.dp)) }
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
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
        modifier = modifier.heightIn(min = 76.dp),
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
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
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
}
