package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UiState
import com.example.data.AccessLevel
import com.example.data.BaccalaureateTrack
import com.example.data.CurriculumFilter
import com.example.data.EducationSystem
import com.example.data.Exam
import com.example.data.ExamAttempt
import com.example.data.Grade
import com.example.data.Lesson
import com.example.data.MistakeEntry
import com.example.data.SmartLearningStores
import com.example.data.Track
import com.example.data.UserProfile
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaDrawableImage
import com.example.ui.components.AlQimmaEmptyState
import com.example.ui.components.AlQimmaErrorState
import com.example.ui.components.AlQimmaGradientButton
import com.example.ui.components.AlQimmaLoadingBox
import com.example.ui.components.AlQimmaQuestionJumpStrip
import com.example.ui.components.AlQimmaSearchBar
import com.example.ui.components.AlQimmaStatTile
import com.example.ui.components.InAppVideoPlayerScreen
import com.example.ui.components.accentTextColor
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.QimmaPrimaryDeep
import com.example.ui.theme.StatusDangerDark
import com.example.ui.theme.StatusSuccessDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnScreen(
    profile: UserProfile?,
    lessonsState: UiState<List<Lesson>>,
    examsState: UiState<List<Exam>>,
    attemptsState: UiState<List<ExamAttempt>>,
    activeExam: Exam?,
    activeLesson: Lesson?,
    onSelectExam: (Exam?) -> Unit,
    onSelectLesson: (Lesson?) -> Unit,
    onMarkLessonDone: (Lesson) -> Unit,
    onSubmitExam: (Exam, Int, Int, (ExamAttempt?) -> Unit) -> Unit,
    onOpenRedeemCode: () -> Unit,
    forceFreePreview: Boolean = false,
    authorName: String = "طالب القمة",
    authorUsername: String = "student",
    authorVerified: Boolean = false,
    system: EducationSystem = EducationSystem.THANAWEya,
    bacTrack: BaccalaureateTrack = BaccalaureateTrack.MEDICINE_LIFE,
    onOpenPlans: () -> Unit = onOpenRedeemCode,
    selectedBacElective: String = "",
    onSubmitEssayToCloud: ((Exam, Int, com.example.data.ExamQuestion, String, Int?, String, (com.example.data.EssaySubmission?) -> Unit) -> Unit)? = null,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedSubject by remember { mutableStateOf("الكل") }
    var selectedExamType by remember { mutableIntStateOf(0) } // 0=الكل, 1=شاملة, 2=تدريبات, 3=سنوات سابقة
    var searchQuery by remember { mutableStateOf("") }
    var filterMyGrade by remember { mutableStateOf(true) }
    var embeddedVideoUrl by remember { mutableStateOf<String?>(null) }
    val hasPro = (profile?.hasProAccess == true) && !forceFreePreview
    val userGrade = profile?.gradeEnum
    val userTrack = profile?.trackEnum
    val gradeTrackLabel = remember(profile, system, bacTrack) {
        if (profile != null) {
            CurriculumFilter.gradeTrackTitle(system, profile.gradeEnum, profile.trackEnum, bacTrack)
        } else "صفي فقط"
    }

    val lessons = (lessonsState as? UiState.Success)?.data.orEmpty()
    val accountKey = profile?.userId?.ifBlank { authorUsername } ?: authorUsername

    if (activeExam != null) {
        ExamPaperRunnerScreen(
            exam = activeExam,
            accountKey = accountKey,
            studentName = profile?.displayName?.ifBlank { authorName } ?: authorName,
            onBack = { onSelectExam(null) },
            onSubmit = { score, total, cb -> onSubmitExam(activeExam, score, total, cb) },
            onSubmitEssayToCloud = onSubmitEssayToCloud,
        )
        return
    }

    if (activeLesson != null) {
        val queueLessons = remember(lessons, activeLesson.subject, activeLesson.grade) {
            val sameSubject = lessons.filter { it.subject == activeLesson.subject && it.grade == activeLesson.grade }
            if (sameSubject.size > 1) sameSubject else lessons.filter { it.grade == activeLesson.grade }
        }
        InAppVideoPlayerScreen(
            lesson = activeLesson,
            queueLessons = queueLessons,
            accountKey = accountKey,
            authorName = authorName,
            authorUsername = authorUsername,
            authorVerified = authorVerified,
            onSelectNextLesson = { onSelectLesson(it) },
            onMarkLessonDone = onMarkLessonDone,
            onBack = { onSelectLesson(null) },
        )
        return
    }

    val exams = (examsState as? UiState.Success)?.data.orEmpty()
    val attempts = (attemptsState as? UiState.Success)?.data.orEmpty()
    val subjects = remember(exams, filterMyGrade, userGrade, userTrack, system, bacTrack, selectedBacElective) {
        val baseExams = if (filterMyGrade && userGrade != null && userTrack != null) {
            exams.filter { CurriculumFilter.matchesExam(it, system, userGrade, userTrack, bacTrack, selectedBacElective) }
        } else exams
        listOf("الكل") + baseExams.map { it.subject }.distinct().sorted()
    }
    val q = searchQuery.trim()

    Column(modifier = Modifier.fillMaxSize()) {
        androidx.compose.material3.PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 12.dp,
        ) {
            listOf("الفيديوهات", "الأكثر رواجاً", "الامتحانات", "نتائجي").forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }

        if (selectedTab == 2) {
            // Pill Filter Bar matching Screenshot #2: الكل | شاملة | تدريبات | سنوات سابقة
            val examTypeLabels = listOf("الكل", "شاملة", "تدريبات", "سنوات سابقة")
            LazyRow(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(examTypeLabels.size) { idx ->
                    val active = selectedExamType == idx
                    Surface(
                        onClick = { selectedExamType = idx },
                        shape = RoundedCornerShape(100.dp),
                        color = if (active) QimmaPrimary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (active) QimmaElectric.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("exam_type_chip_$idx"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text(
                                text = examTypeLabels[idx],
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
                AlQimmaSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "ابحث عن امتحان أو مادة...",
                )
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (userGrade != null) {
                    item {
                        FilterChip(
                            selected = filterMyGrade,
                            onClick = {
                                filterMyGrade = !filterMyGrade
                                selectedSubject = "الكل"
                            },
                            label = { Text(if (filterMyGrade) "$gradeTrackLabel ✓" else "كل الصفوف") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                items(subjects) { subject ->
                    FilterChip(
                        selected = selectedSubject == subject,
                        onClick = { selectedSubject = subject },
                        label = { Text(subject, maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                VideosHubContent(
                    profile = profile,
                    lessonsState = lessonsState,
                    onSelectLesson = { onSelectLesson(it) },
                    onPlayVideoUrl = { embeddedVideoUrl = it },
                    onMarkLessonDone = onMarkLessonDone,
                    onOpenRedeemCode = onOpenRedeemCode,
                    forceFreePreview = forceFreePreview,
                    authorName = authorName,
                    authorUsername = authorUsername,
                    authorVerified = authorVerified,
                    system = system,
                    bacTrack = bacTrack,
                    selectedBacElective = selectedBacElective,
                    onOpenPlans = onOpenPlans,
                )
            }

            1 -> LiveYouTubeFeedScreen(
                system = system,
                grade = userGrade ?: Grade.THIRD,
                track = userTrack ?: Track.SCIENCE,
                bacTrack = bacTrack,
                selectedBacElective = selectedBacElective,
                onPlayLessonInApp = { onSelectLesson(it) },
                onOpenCuratedLessons = { selectedTab = 0 },
            )

            2 -> {
                when (examsState) {
                    is UiState.Loading -> AlQimmaLoadingBox("جاري تحميل الامتحانات...")
                    is UiState.Error -> Box(Modifier.padding(16.dp)) { AlQimmaErrorState(examsState.message) }
                    is UiState.Success -> {
                        val gradeScoped = if (filterMyGrade && userGrade != null && userTrack != null) {
                            exams.filter { CurriculumFilter.matchesExam(it, system, userGrade, userTrack, bacTrack, selectedBacElective) }
                        } else exams
                        val filtered = gradeScoped.filter { exam ->
                            val hay = "${exam.title} ${exam.subject}"
                            val typeMatch = when (selectedExamType) {
                                1 -> hay.contains("شامل") || hay.contains("نهائي") || exam.questionCount >= 15
                                2 -> hay.contains("تدريب") || hay.contains("مراجعة") || hay.contains("اختبار") || exam.questionCount < 15
                                3 -> hay.contains("سنوات") || hay.contains("سابقة") || hay.contains("دور") || hay.contains("وزاري") || hay.contains("202")
                                else -> true
                            }
                            typeMatch &&
                                (selectedSubject == "الكل" || exam.subject == selectedSubject) &&
                                (q.isEmpty() || exam.title.contains(q, true) || exam.subject.contains(q, true))
                        }
                        val featuredExam = filtered.firstOrNull()
                        val avgScorePercent = if (attempts.isEmpty()) 0 else attempts.map { it.percent }.average().toInt().coerceIn(0, 100)
                        val perfLabel = when {
                            attempts.isEmpty() -> "ابدأ أول اختبار الآن"
                            avgScorePercent >= 85 -> "ممتاز"
                            avgScorePercent >= 70 -> "جيد جداً"
                            avgScorePercent >= 50 -> "جيد — كمّل تدريب"
                            else -> "يحتاج مراجعة"
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            // Featured Royal Blue + Gold Trophy Hero Card (matches Screenshot #2)
                            if (featuredExam != null) {
                                val featuredLocked = featuredExam.accessEnum == AccessLevel.PRO && !hasPro
                                item(key = "featured_exam_hero") {
                                    Surface(
                                        onClick = { if (featuredLocked) onOpenRedeemCode() else onSelectExam(featuredExam) },
                                        shape = RoundedCornerShape(26.dp),
                                        color = NavyDeep,
                                        border = BorderStroke(1.5.dp, QimmaGold.copy(alpha = 0.65f)),
                                        shadowElevation = 10.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("featured_exam_hero_card"),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 196.dp),
                                        ) {
                                            AlQimmaDrawableImage(
                                                resId = R.drawable.img_hero_exam_trophy_1798539056718,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .clip(RoundedCornerShape(26.dp)),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(
                                                                NavyDeep.copy(alpha = 0.92f),
                                                                NavyDeep.copy(alpha = 0.68f),
                                                                Color.Transparent,
                                                            )
                                                        )
                                                    ),
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(18.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(0.72f),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    AlQimmaBadge(
                                                        text = featuredExam.subject,
                                                        containerColor = QimmaGold.copy(alpha = 0.24f),
                                                        contentColor = QimmaGold,
                                                    )
                                                    Text(
                                                        text = featuredExam.title,
                                                        style = MaterialTheme.typography.titleLarge,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color.White,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = "${featuredExam.questionCount} سؤال • ${featuredExam.durationMinutes} دقيقة",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = Color.White.copy(alpha = 0.85f),
                                                    )
                                                }
                                                Surface(
                                                    onClick = { if (featuredLocked) onOpenRedeemCode() else onSelectExam(featuredExam) },
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = QimmaGold,
                                                    shadowElevation = 6.dp,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 50.dp)
                                                        .testTag("featured_exam_start_button"),
                                                ) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.Center,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 16.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = if (featuredLocked) Icons.Rounded.Lock else Icons.Rounded.PlayArrow,
                                                            contentDescription = null,
                                                            tint = NavyDeep,
                                                            modifier = Modifier.size(22.dp),
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = if (featuredLocked) "افتح الاختبار بكود اشتراك" else "ابدأ الاختبار",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = NavyDeep,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // "إحصائياتي" Circular Emerald Performance Gauge (HONEST real attempts only!)
                            item(key = "exam_stats_gauge") {
                                Surface(
                                    onClick = { selectedTab = 3 },
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.36f)),
                                    tonalElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "إحصائياتي",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = QimmaPrimary.copy(alpha = 0.14f),
                                                modifier = Modifier.size(38.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                                        contentDescription = null,
                                                        tint = accentTextColor(),
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                                        ) {
                                            val gaugeTrack = MaterialTheme.colorScheme.surfaceContainerHigh
                                            val gaugeColor = when {
                                                attempts.isEmpty() -> QimmaPrimary.copy(alpha = 0.45f)
                                                avgScorePercent >= 70 -> AccentEmerald
                                                avgScorePercent >= 50 -> QimmaGold
                                                else -> StatusDangerDark
                                            }
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.size(106.dp),
                                            ) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    val strokePx = 12.dp.toPx()
                                                    drawArc(
                                                        color = gaugeTrack,
                                                        startAngle = 0f,
                                                        sweepAngle = 360f,
                                                        useCenter = false,
                                                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                                    )
                                                    drawArc(
                                                        color = gaugeColor,
                                                        startAngle = -90f,
                                                        sweepAngle = (avgScorePercent / 100f) * 360f,
                                                        useCenter = false,
                                                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                                    )
                                                }
                                                Text(
                                                    text = "$avgScorePercent%",
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                )
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "معدل الأداء",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Text(
                                                    text = perfLabel,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = gaugeColor,
                                                )
                                                Text(
                                                    text = if (attempts.isEmpty()) "نتائجك الحقيقية ستظهر هنا بعد أول اختبار"
                                                    else "مبني على ${attempts.size} اختبار مكتمل",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (filtered.isEmpty()) {
                                item {
                                    AlQimmaEmptyState(
                                        title = "لا توجد امتحانات مطابقة لصفك",
                                        message = "نحافظ على عرض اختبارات صفك وشعبتك فقط. يمكنك تغيير التصنيف أو الضغط على «كل الصفوف».",
                                        icon = Icons.Rounded.Quiz,
                                        actionLabel = if (filterMyGrade) "عرض كل الصفوف" else null,
                                        onAction = if (filterMyGrade) ({ filterMyGrade = false; selectedSubject = "الكل" }) else null,
                                    )
                                }
                            } else {
                                items(filtered, key = { it.id }) { exam ->
                                    val locked = exam.accessEnum == AccessLevel.PRO && !hasPro
                                    AlQimmaCard(
                                        onClick = { if (locked) onOpenRedeemCode() else onSelectExam(exam) },
                                        borderColor = if (locked) QimmaGold.copy(alpha = 0.48f) else QimmaPrimary.copy(alpha = 0.28f),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                AlQimmaBadge(text = exam.subject)
                                                AlQimmaBadge(
                                                    text = if (locked) "مدفوع" else "مجاني",
                                                    containerColor = if (locked) QimmaGold.copy(alpha = 0.2f) else AccentEmerald.copy(alpha = 0.18f),
                                                    contentColor = if (locked) QimmaGold else StatusSuccessDark,
                                                )
                                            }
                                            if (locked) {
                                                Icon(Icons.Rounded.Lock, contentDescription = "للمشتركين", tint = QimmaGold)
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Text(exam.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            AlQimmaBadge(
                                                text = "${exam.questionCount} سؤال",
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            AlQimmaBadge(
                                                text = "${exam.durationMinutes} دقيقة",
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            AlQimmaBadge(
                                                text = "نجاح ${exam.passPercent}%",
                                                containerColor = AccentEmerald.copy(alpha = 0.14f),
                                                contentColor = StatusSuccessDark,
                                            )
                                        }
                                        Spacer(Modifier.height(12.dp))
                                        AlQimmaGradientButton(
                                            text = if (locked) "افتح بكود اشتراك" else "ابدأ الامتحان الآن",
                                            icon = if (locked) Icons.Rounded.WorkspacePremium else Icons.Rounded.PlayArrow,
                                            goldAccent = locked,
                                            onClick = { if (locked) onOpenRedeemCode() else onSelectExam(exam) },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                when (attemptsState) {
                    is UiState.Loading -> AlQimmaLoadingBox("جاري تحميل نتائجك...")
                    is UiState.Error -> Box(Modifier.padding(16.dp)) { AlQimmaErrorState(attemptsState.message) }
                    is UiState.Success -> {
                        if (attempts.isEmpty()) {
                            Box(Modifier.padding(16.dp)) {
                                AlQimmaEmptyState(
                                    title = "لسه ما حلتش أي امتحان",
                                    message = "ابدأ أول اختبار من تبويب «الامتحانات» وهنا هتشوف درجاتك وتطورك.",
                                    icon = Icons.Rounded.Quiz,
                                    actionLabel = "استعراض الامتحانات",
                                    onAction = { selectedTab = 2 },
                                )
                            }
                        } else {
                            val avgPercent = attempts.map { it.percent }.average().toInt()
                            val passedCount = attempts.count { it.passed }
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        AlQimmaStatTile(
                                            label = "المتوسط",
                                            value = "$avgPercent%",
                                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                                            accent = if (avgPercent >= 60) StatusSuccessDark else QimmaGold,
                                            modifier = Modifier.weight(1f),
                                        )
                                        AlQimmaStatTile(
                                            label = "ناجح",
                                            value = "$passedCount/${attempts.size}",
                                            icon = Icons.Rounded.EmojiEvents,
                                            accent = QimmaElectric,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                items(attempts, key = { it.id }) { att ->
                                    val accent = if (att.passed) StatusSuccessDark else StatusDangerDark
                                    AlQimmaCard(borderColor = accent.copy(0.35f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                AlQimmaBadge(text = att.subject)
                                                Spacer(Modifier.height(6.dp))
                                                Text(att.examTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Text(
                                                    "الدرجة: ${att.score} من ${att.totalQuestions}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(CircleShape)
                                                    .background(accent.copy(0.16f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "${att.percent}%",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    embeddedVideoUrl?.let { url ->
        EmbeddedVideoSheet(
            rawUrl = url,
            onDismiss = { embeddedVideoUrl = null },
        )
    }
}

