package com.example.ui.screens

import android.content.Context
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.BaccalaureateTrack
import com.example.data.CurriculumFilter
import com.example.data.EducationSystem
import com.example.data.Exam
import com.example.data.ExamAttempt
import com.example.data.Lesson
import com.example.data.StudyTask
import com.example.data.UserProfile
import com.example.ui.components.AlQimmaAmbientBackground
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaDrawableImage
import com.example.ui.components.AlQimmaEmptyState
import com.example.ui.components.AlQimmaSectionHeader
import com.example.ui.components.AlQimmaXpRing
import com.example.ui.components.VerifiedHandleBadge
import com.example.ui.components.VipPromoBanner
import com.example.ui.components.accentTextColor
import com.example.ui.components.computeStudentLevel
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.QimmaPrimaryDeep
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
) {
    val context = LocalContext.current
    val showOwnerEntry = isAdmin && !previewAsStudent
    val allLessons = (lessonsState as? UiState.Success)?.data.orEmpty()
    val allExams = (examsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()

    var promoDismissed by remember { mutableStateOf(false) }
    var heroVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { heroVisible = true }

    val grade = profile?.gradeEnum
    val track = profile?.trackEnum
    val gradeLabel = remember(profile, system, bacTrack) {
        if (profile != null) {
            CurriculumFilter.gradeTrackTitle(system, profile.gradeEnum, profile.trackEnum, bacTrack)
        } else {
            "القمة التعليمية"
        }
    }

    // Strict grade & system/track filtering — NEVER mixes in other grades!
    val myLessons = remember(allLessons, system, grade, track, bacTrack) {
        if (grade == null || track == null) {
            allLessons
        } else {
            val strict = allLessons.filter { CurriculumFilter.matchesLesson(it, system, grade, track, bacTrack) }
            if (strict.isNotEmpty()) strict else allLessons.filter { it.grade == grade.name }
        }
    }
    val myExams = remember(allExams, system, grade, track, bacTrack) {
        if (grade == null || track == null) {
            allExams
        } else {
            val strict = allExams.filter { CurriculumFilter.matchesExam(it, system, grade, track, bacTrack) }
            if (strict.isNotEmpty()) strict else allExams.filter { it.grade == grade.name }
        }
    }

    val watchedIds = remember(myLessons) {
        runCatching {
            context.getSharedPreferences("alqimma_video_prefs", Context.MODE_PRIVATE)
                .getStringSet("watched_lessons", emptySet())
                ?: emptySet()
        }.getOrDefault(emptySet())
    }
    val nextLesson = remember(myLessons, watchedIds) {
        myLessons.firstOrNull { it.id !in watchedIds && it.accessEnum == AccessLevel.FREE }
            ?: myLessons.firstOrNull { it.id !in watchedIds }
            ?: myLessons.firstOrNull()
    }
    val resumeLessons = remember(myLessons) {
        myLessons.take(3)
    }

    val levelInfo = remember(profile?.xp) { computeStudentLevel(profile?.xp ?: 0L) }
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 4..11 -> "صباح الخير"
            in 12..16 -> "أهلاً بيك"
            else -> "مساء النور"
        }
    }
    val completedTasksCount = tasks.count { it.completed }
    val hasPro = profile?.hasProAccess == true && !previewAsStudent

    AlQimmaAmbientBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // 1. Joyful Hero Card
            item {
                AnimatedVisibility(
                    visible = heroVisible,
                    enter = fadeIn() + slideInVertically { -it / 8 },
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            AlQimmaDrawableImage(
                                resId = R.drawable.img_hero_alqimma_1798324064479,
                                contentDescription = "بانر القمة",
                                modifier = Modifier.matchParentSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                NavyDeep.copy(alpha = 0.90f),
                                                QimmaPrimaryDeep.copy(alpha = 0.78f),
                                                QimmaPrimary.copy(alpha = 0.56f),
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AlQimmaBadge(
                                        text = gradeLabel,
                                        containerColor = Color.White.copy(alpha = 0.16f),
                                        contentColor = Color.White,
                                        icon = Icons.Rounded.School,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(100.dp),
                                        color = AccentCoral.copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, AccentCoral.copy(alpha = 0.5f)),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalFireDepartment,
                                                contentDescription = "أيام الالتزام",
                                                tint = QimmaGold,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Text(
                                                text = "${profile?.streakDays ?: 1} يوم",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                            )
                                        }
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
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "$greeting، ${profile?.displayName?.ifBlank { "بطل القمة" } ?: "بطل القمة"}",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        VerifiedHandleBadge(
                                            username = username,
                                            verified = isVerified,
                                            proBadge = hasPro,
                                        )
                                        Text(
                                            text = "${profile?.xp ?: 0} XP • ${levelInfo.titleAr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Owner Control Card (only when owner is not previewing as student)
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
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                                    contentDescription = "لوحة المالك",
                                    tint = QimmaGold,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "لوحة المالك والإدارة",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "إدارة الطلاب، الأكواد، القنوات والمحتوى",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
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

            // 3. Smart Daily Study Coach Card («مدرّبك الذكي»)
            item {
                SmartCoachCard(
                    nextLesson = nextLesson,
                    completedTasks = completedTasksCount,
                    totalTasks = tasks.size,
                    onStartLesson = { lesson -> onOpenLesson(lesson) },
                    onOpenLearn = onOpenLearn,
                    onOpenNibras = onOpenNibras,
                )
            }

            // 4. Clean 2×2 Core Sections Grid
            item {
                AlQimmaSectionHeader(
                    title = "ابدأ رحلتك",
                    subtitle = "محتوى مخصص بالكامل لصفك الدراسي",
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CoreSectionCard(
                            title = "دروسي وفيديوهاتي",
                            subtitle = "${myLessons.size} شرح لصفك",
                            icon = Icons.Rounded.PlayCircle,
                            accent = AccentEmerald,
                            onClick = onOpenLearn,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_section_videos"),
                        )
                        CoreSectionCard(
                            title = "الامتحانات",
                            subtitle = "${myExams.size} اختبار فوري",
                            icon = Icons.Rounded.Quiz,
                            accent = QimmaGold,
                            onClick = {
                                val firstExam = myExams.firstOrNull()
                                if (firstExam != null) onStartExam(firstExam) else onOpenLearn()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_section_exams"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CoreSectionCard(
                            title = "المكتبة والـ Shorts",
                            subtitle = "مذكرات وملخصات",
                            icon = Icons.Rounded.VideoLibrary,
                            accent = AccentRose,
                            onClick = { onOpenTools(0) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_section_library"),
                        )
                        CoreSectionCard(
                            title = "المجتمع والمسابقات",
                            subtitle = "قناة القمة وتحديات",
                            icon = Icons.Rounded.Groups,
                            accent = AccentCyan,
                            onClick = onOpenCommunities,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_section_community"),
                        )
                    }
                }
            }

            // 5. Compact "أكمل مذاكرتك" Shelf (max 3 lessons strictly for this grade)
            item {
                AlQimmaSectionHeader(
                    title = "أكمل مذاكرتك",
                    actionLabel = "كل الدروس",
                    onAction = onOpenLearn,
                )
            }
            if (resumeLessons.isEmpty()) {
                item {
                    AlQimmaEmptyState(
                        title = "لا توجد دروس منشورة لصفك بعد",
                        message = if (showOwnerEntry) {
                            "افتح لوحة المالك وجهّز المحتوى الأساسي لإضافة دروس هذا الصف فوراً."
                        } else {
                            "سيتم إضافة دروس صفك الدراسي قريباً من فريق القمة."
                        },
                        icon = Icons.Rounded.PlayCircle,
                        actionLabel = if (showOwnerEntry) "لوحة المالك" else null,
                        onAction = if (showOwnerEntry) onOpenOwnerDashboard else null,
                    )
                }
            } else {
                items(resumeLessons, key = { it.id }) { lesson ->
                    val isPro = lesson.accessEnum == AccessLevel.PRO && !hasPro
                    AlQimmaCard(
                        onClick = {
                            if (isPro) onOpenPlans() else onOpenLesson(lesson)
                        },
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
                                    .background(
                                        if (isPro) QimmaGold.copy(alpha = 0.18f)
                                        else QimmaPrimary.copy(alpha = 0.16f)
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isPro) Icons.Rounded.WorkspacePremium else Icons.Rounded.PlayArrow,
                                    contentDescription = lesson.title,
                                    tint = if (isPro) QimmaGold else accentTextColor(),
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = lesson.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${lesson.subject} • ${lesson.teacherName} • ${lesson.durationMinutes} د",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 6. Optional Dismissible VIP Promo Banner for free users
            if (!hasPro && !promoDismissed) {
                item {
                    VipPromoBanner(
                        onOpenPlans = onOpenPlans,
                        onRedeemCode = onOpenRedeemCode,
                        onDismiss = { promoDismissed = true },
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartCoachCard(
    nextLesson: Lesson?,
    completedTasks: Int,
    totalTasks: Int,
    onStartLesson: (Lesson) -> Unit,
    onOpenLearn: () -> Unit,
    onOpenNibras: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, QimmaPrimary.copy(alpha = 0.45f)),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smart_coach_card"),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(QimmaPrimary, QimmaElectric))
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "مدرّبك الذكي",
                        tint = NavyDeep,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مدرّبك الذكي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentTextColor(),
                    )
                    Text(
                        text = if (totalTasks > 0) "أنجزت $completedTasks من $totalTasks مهام اليوم"
                        else "خطوتك الجاية في المذاكرة جاهزة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = if (nextLesson != null) {
                    "يلا نذاكر النهارده: «${nextLesson.title}» في ${nextLesson.subject} — جاهز في ${nextLesson.durationMinutes} دقيقة!"
                } else {
                    "ابدأ يومك بمراجعة سريعة أو اسأل نِبراس يعملك جدول مذاكرة مخصص لصفك."
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (totalTasks > 0) {
                LinearProgressIndicator(
                    progress = { completedTasks.toFloat() / totalTasks.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(100.dp)),
                    color = QimmaPrimary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        if (nextLesson != null) onStartLesson(nextLesson) else onOpenLearn()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QimmaPrimary,
                        contentColor = NavyDeep,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("smart_coach_start_lesson"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ابدأ الدرس", fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenNibras,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, QimmaPrimary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("smart_coach_ask_nibras"),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accentTextColor(), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("اسأل نِبراس", fontWeight = FontWeight.Bold, color = accentTextColor(), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun CoreSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        tonalElevation = 1.dp,
        modifier = modifier.heightIn(min = 122.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
}
