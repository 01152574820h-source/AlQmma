package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.view.WindowManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.UiState
import com.example.data.AccessLevel
import com.example.data.BaccalaureateTrack
import com.example.data.CurriculumFilter
import com.example.data.EducationSystem
import com.example.data.Grade
import com.example.data.LibraryItem
import com.example.data.LocalSocialStore
import com.example.data.StudyShort
import com.example.data.UserProfile
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaEmptyState
import com.example.ui.components.AlQimmaErrorState
import com.example.ui.components.AlQimmaGradientButton
import com.example.ui.components.AlQimmaLoadingBox
import com.example.ui.components.AlQimmaSearchBar
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.accentTextColor
import com.example.ui.theme.DarkPrimaryContainer
import com.example.ui.theme.Navy
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.QimmaPrimaryDeep
import com.example.ui.theme.StatusDangerDark
import com.example.ui.theme.StatusSuccessDark
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyToolsScreen(
    initialTab: Int = 0,
    profile: UserProfile?,
    libraryState: UiState<List<LibraryItem>>,
    shortsState: UiState<List<StudyShort>>,
    onLikeShort: (String) -> Unit,
    onOpenRedeemCode: () -> Unit,
    onBack: () -> Unit,
    authorName: String = "طالب القمة",
    authorUsername: String = "student",
    authorVerified: Boolean = false,
    system: EducationSystem = EducationSystem.THANAWEya,
    bacTrack: BaccalaureateTrack = BaccalaureateTrack.MEDICINE_LIFE,
    onOpenPlans: () -> Unit = onOpenRedeemCode,
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var activeNote by remember { mutableStateOf<LibraryItem?>(null) }
    var videoPlayerUrl by remember { mutableStateOf<String?>(null) }
    val hasPro = profile?.hasProAccess == true

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                }
                Text("أدوات التفوق", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }

        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            listOf("المكتبة PDF", "مقاطع Shorts", "مؤقت التركيز").forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, maxLines = 1, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }

        when (selectedTab) {
            0 -> LibraryTab(
                libraryState = libraryState,
                hasPro = hasPro,
                userGrade = profile?.gradeEnum,
                gradeLabel = if (profile != null) {
                    CurriculumFilter.gradeTrackTitle(system, profile.gradeEnum, profile.trackEnum, bacTrack)
                } else "صفي فقط",
                onOpenNote = { activeNote = it },
                onOpenRedeemCode = onOpenPlans,
            )
            1 -> ShortsTab(
                shortsState = shortsState,
                userGrade = profile?.gradeEnum,
                onLike = onLikeShort,
                onWatchUrl = { videoPlayerUrl = it },
                authorName = authorName,
                authorUsername = authorUsername,
                authorVerified = authorVerified,
            )
            2 -> PomodoroTimerTab()
        }
    }

    // Protected PDF Note viewer with FLAG_SECURE screenshot protection
    activeNote?.let { note ->
        val context = LocalContext.current
        DisposableEffect(Unit) {
            val window = (context as? Activity)?.window
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            onDispose {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        ModalBottomSheet(
            onDismissRequest = { activeNote = null },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AlQimmaBadge(text = note.subject)
                    AlQimmaBadge(
                        text = "حماية الشاشة مفعّلة",
                        containerColor = StatusSuccessDark.copy(0.18f),
                        contentColor = StatusSuccessDark,
                        icon = Icons.Rounded.Security,
                    )
                }
                Text(note.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "${note.teacherName} • ${note.pagesCount} صفحة • ${note.gradeScopeEnum.labelAr}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AlQimmaCard {
                    Text("محتوى المذكرة والملخص", style = MaterialTheme.typography.titleSmall, color = accentTextColor())
                    Spacer(Modifier.height(6.dp))
                    Text(note.description, style = MaterialTheme.typography.bodyMedium)
                }
                if (note.pdfUrl.isNotBlank()) {
                    AlQimmaGradientButton(
                        text = "فتح ملف الـ PDF",
                        icon = Icons.Rounded.PictureAsPdf,
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(note.pdfUrl)))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    videoPlayerUrl?.let { url ->
        EmbeddedVideoSheet(
            rawUrl = url,
            onDismiss = { videoPlayerUrl = null },
        )
    }
}

@Composable
private fun LibraryTab(
    libraryState: UiState<List<LibraryItem>>,
    hasPro: Boolean,
    userGrade: Grade?,
    gradeLabel: String,
    onOpenNote: (LibraryItem) -> Unit,
    onOpenRedeemCode: () -> Unit,
) {
    var selectedSubject by remember { mutableStateOf("الكل") }
    var searchQuery by remember { mutableStateOf("") }
    var filterMyGrade by remember { mutableStateOf(true) }
    when (libraryState) {
        is UiState.Loading -> AlQimmaLoadingBox("جاري تحميل المذكرات...")
        is UiState.Error -> Box(Modifier.padding(16.dp)) { AlQimmaErrorState(libraryState.message) }
        is UiState.Success -> {
            val gradeScoped = if (filterMyGrade && userGrade != null) {
                libraryState.data.filter { CurriculumFilter.matchesGradeScope(it.grade, userGrade) }
            } else libraryState.data
            val subjects = remember(gradeScoped) { listOf("الكل") + gradeScoped.map { it.subject }.distinct().sorted() }
            val q = searchQuery.trim()
            val filtered = gradeScoped.filter {
                (selectedSubject == "الكل" || it.subject == selectedSubject) &&
                    (q.isEmpty() || it.title.contains(q, true) || it.subject.contains(q, true) || it.teacherName.contains(q, true))
            }
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                    AlQimmaSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "ابحث عن مذكرة أو ملخص PDF...",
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
                                label = { Text(if (filterMyGrade) "$gradeLabel ✓" else "كل الصفوف") },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                    items(subjects) { s ->
                        FilterChip(
                            selected = selectedSubject == s,
                            onClick = { selectedSubject = s },
                            label = { Text(s) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                if (filtered.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        AlQimmaEmptyState(
                            title = "لا توجد مذكرات متاحة لصفك",
                            message = "ستظهر هنا مذكرات PDF والملخصات فور إضافتها أو اضغط «كل الصفوف».",
                            icon = Icons.Rounded.PictureAsPdf,
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            val locked = item.accessEnum == AccessLevel.PRO && !hasPro
                            AlQimmaCard(
                                onClick = { if (locked) onOpenRedeemCode() else onOpenNote(item) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (locked) QimmaGold.copy(0.2f) else QimmaPrimary.copy(0.18f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.PictureAsPdf,
                                            contentDescription = null,
                                            tint = if (locked) QimmaGold else accentTextColor(),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            AlQimmaBadge(text = item.subject)
                                            AlQimmaBadge(
                                                text = if (locked) "مشتركين" else "مجاني",
                                                containerColor = if (locked) QimmaGold.copy(0.2f) else StatusSuccessDark.copy(0.18f),
                                                contentColor = if (locked) QimmaGold else StatusSuccessDark,
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${item.teacherName} • ${item.pagesCount} صفحة • حماية لقطات الشاشة",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun ShortsTab(
    shortsState: UiState<List<StudyShort>>,
    userGrade: Grade?,
    onLike: (String) -> Unit,
    onWatchUrl: (String) -> Unit,
    authorName: String = "طالب القمة",
    authorUsername: String = "student",
    authorVerified: Boolean = false,
) {
    val context = LocalContext.current
    var activeCommentShort by remember { mutableStateOf<StudyShort?>(null) }
    val commentCounts = remember { mutableStateMapOf<String, Int>() }
    when (shortsState) {
        is UiState.Loading -> AlQimmaLoadingBox("جاري تحميل المقاطع السريعة...")
        is UiState.Error -> Box(Modifier.padding(16.dp)) { AlQimmaErrorState(shortsState.message) }
        is UiState.Success -> {
            val shorts = remember(shortsState.data, userGrade) {
                if (userGrade == null) shortsState.data
                else {
                    val matched = shortsState.data.filter { CurriculumFilter.matchesGradeScope(it.grade, userGrade) }
                    if (matched.isNotEmpty()) matched else shortsState.data
                }
            }
            if (shorts.isEmpty()) {
                Box(Modifier.padding(16.dp)) {
                    AlQimmaEmptyState(
                        title = "لا توجد مقاطع Shorts بعد",
                        message = "سيتم نشر أفكار الامتحان في 60 ثانية هنا باستمرار.",
                        icon = Icons.Rounded.VideoLibrary,
                    )
                }
                return
            }
            val pagerState = rememberPagerState(pageCount = { shorts.size })
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val short = shorts[page]
                val gradient = listOf(
                    listOf(QimmaPrimaryDeep, NavyDeep),
                    listOf(Navy, NavyDeep),
                    listOf(DarkPrimaryContainer, NavyDeep),
                )[page % 3]

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.verticalGradient(gradient))
                        .padding(22.dp),
                ) {
                    // Vertical dot indicator on end edge
                    if (shorts.size > 1) {
                        Column(
                            modifier = Modifier.align(Alignment.CenterEnd),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            shorts.indices.take(8).forEach { i ->
                                val active = i == page
                                Box(
                                    modifier = Modifier
                                        .width(5.dp)
                                        .height(if (active) 20.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(if (active) QimmaGold else Color.White.copy(0.32f)),
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = if (shorts.size > 1) 14.dp else 0.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AlQimmaBadge(text = short.subject, containerColor = QimmaGold.copy(0.22f), contentColor = QimmaGold)
                                AlQimmaBadge(text = "${short.durationSec} ثانية", containerColor = Color.White.copy(0.16f), contentColor = Color.White)
                            }
                            Text(
                                "${page + 1} / ${shorts.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(0.76f),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(QimmaGold.copy(0.24f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = short.teacherName.firstOrNull()?.toString() ?: "أ",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = QimmaGold,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    "شرح: ${short.teacherName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = QimmaGold,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                short.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White.copy(0.09f),
                                border = BorderStroke(1.dp, Color.White.copy(0.16f)),
                            ) {
                                Text(
                                    short.keyTakeaway,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (short.youtubeUrl.isNotBlank()) {
                                AlQimmaGradientButton(
                                    text = "شاهد الفيديو الآن",
                                    icon = Icons.Rounded.PlayArrow,
                                    goldAccent = true,
                                    onClick = { onWatchUrl(short.youtubeUrl) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            val targetId = "short_${short.id}"
                            val count = commentCounts[targetId] ?: remember(targetId) { LocalSocialStore.commentCount(context, targetId) }
                            Surface(
                                onClick = { activeCommentShort = short },
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(0.3f)),
                                modifier = Modifier
                                    .heightIn(min = 50.dp)
                                    .testTag("short_comments_${short.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "التعليقات", tint = Color.White)
                                    Text("$count", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(
                                onClick = { onLike(short.id) },
                                shape = RoundedCornerShape(14.dp),
                                color = StatusDangerDark.copy(0.2f),
                                border = BorderStroke(1.dp, StatusDangerDark.copy(0.45f)),
                                modifier = Modifier.heightIn(min = 50.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.Favorite, contentDescription = "إعجاب", tint = StatusDangerDark)
                                    Text("${short.likesCount}", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeCommentShort?.let { s ->
        val tid = "short_${s.id}"
        CommentsBottomSheet(
            targetId = tid,
            title = s.title,
            authorName = authorName,
            authorUsername = authorUsername,
            authorVerified = authorVerified,
            onDismiss = { activeCommentShort = null },
            onCountChanged = { newCount -> commentCounts[tid] = newCount },
        )
    }
}

@Composable
private fun PomodoroTimerTab() {
    val presets = listOf(
        Triple(15, 3, "15/3 د"),
        Triple(25, 5, "25/5 د"),
        Triple(45, 10, "45/10 د"),
        Triple(50, 10, "50/10 د"),
    )
    var focusMinutes by remember { mutableIntStateOf(25) }
    var breakMinutes by remember { mutableIntStateOf(5) }
    var isBreak by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    var remainingSec by remember { mutableIntStateOf(25 * 60) }
    var completedSessions by remember { mutableIntStateOf(0) }

    LaunchedEffect(running) {
        while (running && remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
        }
        if (running && remainingSec == 0) {
            running = false
            if (!isBreak) {
                completedSessions += 1
                isBreak = true
                remainingSec = breakMinutes * 60
            } else {
                isBreak = false
                remainingSec = focusMinutes * 60
            }
        }
    }

    val totalSec = (if (isBreak) breakMinutes else focusMinutes) * 60
    val progress = if (totalSec == 0) 0f else remainingSec.toFloat() / totalSec.toFloat()
    val mins = remainingSec / 60
    val secs = remainingSec % 60
    val activeAccent = if (isBreak) StatusSuccessDark else QimmaPrimary

    val pulseTransition = rememberInfiniteTransition(label = "pomodoro_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (running) 1.09f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AlQimmaBadge(
            text = if (isBreak) "وقت الراحة ☕" else if (running) "تركيز نشط الآن 🔥" else "جلسة تركيز عميق",
            containerColor = if (isBreak) StatusSuccessDark.copy(0.2f) else QimmaGold.copy(0.2f),
            contentColor = if (isBreak) StatusSuccessDark else QimmaGold,
            icon = Icons.Rounded.Timer,
        )
        Spacer(Modifier.height(26.dp))
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(248.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .scale(pulseScale),
            ) {
                drawCircle(
                    color = activeAccent.copy(alpha = if (running) 0.14f else 0.06f),
                    radius = size.minDimension / 2f,
                )
            }
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(216.dp),
                strokeWidth = 12.dp,
                color = activeAccent,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "%02d:%02d".format(mins, secs),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    "جلسات اليوم: $completedSessions",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presets) { (fMin, bMin, label) ->
                FilterChip(
                    selected = focusMinutes == fMin,
                    onClick = {
                        focusMinutes = fMin
                        breakMinutes = bMin
                        isBreak = false
                        running = false
                        remainingSec = fMin * 60
                    },
                    label = { Text(label) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            AlQimmaGradientButton(
                text = if (running) "إيقاف مؤقت" else "ابدأ التركيز",
                icon = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                goldAccent = !running,
                onClick = { running = !running },
                modifier = Modifier
                    .weight(1f)
                    .testTag("pomodoro_toggle_button"),
            )
            OutlinedButton(
                onClick = {
                    running = false
                    isBreak = false
                    remainingSec = focusMinutes * 60
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.heightIn(min = 50.dp),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "إعادة تعيين")
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "اقفل الإشعارات وركّز على مادة واحدة فقط حتى ينتهي المؤقت.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmbeddedVideoSheet(rawUrl: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val embedUrl = remember(rawUrl) { extractYouTubeEmbedUrl(rawUrl) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("مشغّل الشرح المدمج", style = MaterialTheme.typography.titleLarge)
            if (embedUrl != null) {
                var webViewFailed by remember(embedUrl) { mutableStateOf(false) }
                if (!webViewFailed) {
                    AndroidView(
                        factory = { ctx ->
                            try {
                                WebView(ctx).apply {
                                    webViewClient = WebViewClient()
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    loadUrl(embedUrl)
                                }
                            } catch (_: Throwable) {
                                webViewFailed = true
                                android.view.View(ctx)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                } else {
                    AlQimmaCard {
                        Text(
                            "اضغط الزر بالأسفل لفتح الفيديو مباشرة في YouTube.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            } else {
                AlQimmaCard {
                    Text(
                        "هذا الرابط يفتح قائمة فيديوهات أو بحث يوتيوب خارجي مباشرة.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Button(
                onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl))) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("فتح في YouTube")
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

private fun extractYouTubeEmbedUrl(url: String): String? {
    val watchMatch = Regex("[?&]v=([A-Za-z0-9_-]{11})").find(url)
    val shortMatch = Regex("youtu\\.be/([A-Za-z0-9_-]{11})").find(url)
    val shortsMatch = Regex("youtube\\.com/shorts/([A-Za-z0-9_-]{11})").find(url)
    val id = watchMatch?.groupValues?.get(1)
        ?: shortMatch?.groupValues?.get(1)
        ?: shortsMatch?.groupValues?.get(1)
    return id?.let { "https://www.youtube-nocookie.com/embed/$it?rel=0" }
}
