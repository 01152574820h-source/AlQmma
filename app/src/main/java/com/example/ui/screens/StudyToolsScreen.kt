package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.AccessLevel
import com.example.data.BaccalaureateTrack
import com.example.data.CurriculumFilter
import com.example.data.EducationSystem
import com.example.data.Grade
import com.example.data.LibraryItem
import com.example.data.LocalSocialStore
import com.example.data.MediaUrlHelper
import com.example.data.StudyShort
import com.example.data.UserProfile
import com.example.data.WatchAndDownloadStore
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaEmptyState
import com.example.ui.components.AlQimmaErrorState
import com.example.ui.components.AlQimmaGradientButton
import com.example.ui.components.AlQimmaLoadingBox
import com.example.ui.components.AlQimmaSearchBar
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.InAppPdfViewerScreen
import com.example.ui.components.InAppYouTubeWebView
import com.example.ui.components.YouTubeThumbnailImage
import com.example.ui.components.accentTextColor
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
    accountKey: String = profile?.userId?.ifBlank { authorUsername } ?: authorUsername,
    onShortWatchedReward: (StudyShort) -> Unit = {},
    onNotify: (String) -> Unit = {},
) {
    var activeNote by remember { mutableStateOf<LibraryItem?>(null) }
    var videoPlayerUrl by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val hasPro = profile?.hasProAccess == true

    // Full-screen in-app PDF & Digital Booklet Viewer replaces the old external browser jump!
    activeNote?.let { note ->
        InAppPdfViewerScreen(
            item = note,
            onBack = { activeNote = null },
            onNotify = onNotify,
            onOpenCompanionVideo = { url -> videoPlayerUrl = url },
        )
        videoPlayerUrl?.let { url ->
            EmbeddedVideoSheet(
                rawUrl = url,
                onDismiss = { videoPlayerUrl = null },
            )
        }
        return
    }

    BackHandler(onBack = onBack)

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
            listOf("مكتبة PDF", "شورتس", "مؤقت التركيز").forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            label,
                            maxLines = 1,
                            fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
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
                onNotify = onNotify,
            )
            1 -> ShortsFeedContent(
                shortsState = shortsState,
                userGrade = profile?.gradeEnum,
                accountKey = accountKey,
                onLike = onLikeShort,
                authorName = authorName,
                authorUsername = authorUsername,
                authorVerified = authorVerified,
                onShortWatchedReward = onShortWatchedReward,
                onNotify = onNotify,
            )
            2 -> PomodoroTimerTab()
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
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedSubject by remember { mutableStateOf("الكل") }
    var searchQuery by remember { mutableStateOf("") }
    var filterMyGrade by remember { mutableStateOf(true) }
    var showOfflineOnly by remember { mutableStateOf(false) }
    val savedFlags = remember { mutableStateMapOf<String, Boolean>() }

    when (libraryState) {
        is UiState.Loading -> AlQimmaLoadingBox("جاري تحميل المذكرات...")
        is UiState.Error -> Box(Modifier.padding(16.dp)) { AlQimmaErrorState(libraryState.message) }
        is UiState.Success -> {
            val gradeScoped = if (filterMyGrade && userGrade != null) {
                libraryState.data.filter { CurriculumFilter.matchesGradeScope(it.grade, userGrade) }
            } else libraryState.data
            val subjects = remember(gradeScoped) { listOf("الكل") + gradeScoped.map { it.subject }.distinct().sorted() }
            val q = searchQuery.trim()
            val filtered = gradeScoped.filter { item ->
                val isSaved = savedFlags[item.id] ?: WatchAndDownloadStore.isLibrarySavedOffline(context, item.id)
                (selectedSubject == "الكل" || item.subject == selectedSubject) &&
                    (!showOfflineOnly || isSaved) &&
                    (q.isEmpty() || item.title.contains(q, true) || item.subject.contains(q, true) || item.teacherName.contains(q, true))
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
                    item {
                        FilterChip(
                            selected = showOfflineOnly,
                            onClick = { showOfflineOnly = !showOfflineOnly },
                            label = { Text(if (showOfflineOnly) "المحفوظة ✓" else "المحفوظة") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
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
                            title = if (showOfflineOnly) "لا توجد مذكرات محفوظة بعد" else "لا توجد مذكرات متاحة لصفك",
                            message = if (showOfflineOnly) {
                                "اضغط أيقونة التنزيل بجانب أي مذكرة لقراءتها في أي وقت."
                            } else {
                                "ستظهر هنا مذكرات PDF والملخصات فور إضافتها أو اضغط «كل الصفوف»."
                            },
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
                            val isSaved = savedFlags[item.id]
                                ?: remember(item.id) { WatchAndDownloadStore.isLibrarySavedOffline(context, item.id) }
                            AlQimmaCard(
                                onClick = { if (locked) onOpenRedeemCode() else onOpenNote(item) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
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
                                            if (isSaved) {
                                                AlQimmaBadge(
                                                    text = "محفوظ ✓",
                                                    containerColor = StatusSuccessDark.copy(0.16f),
                                                    contentColor = StatusSuccessDark,
                                                    icon = Icons.Rounded.BookmarkAdded,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            "${item.teacherName} • ${item.pagesCount} صفحة • معاينة وتنزيل داخل التطبيق",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (!locked) {
                                        IconButton(
                                            onClick = {
                                                WatchAndDownloadStore.downloadLibraryItem(context, item)
                                                    .onSuccess { msg ->
                                                        savedFlags[item.id] = true
                                                        onNotify(msg)
                                                    }
                                                    .onFailure {
                                                        onNotify("تعذّر التنزيل حالياً")
                                                    }
                                            },
                                            modifier = Modifier.testTag("library_download_${item.id}"),
                                        ) {
                                            Icon(
                                                imageVector = if (isSaved) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                                contentDescription = if (isSaved) "محفوظة" else "تنزيل المذكرة",
                                                tint = if (isSaved) StatusSuccessDark else QimmaGold,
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

/**
 * Full-screen In-App Vertical Shorts Player (used BOTH in the main bottom-bar Shorts tab
 * and inside StudyToolsScreen). Plays the currently settled Short directly INSIDE the app
 * via secure embedded YouTube WebView, tracks watched Shorts (+10 XP), and supports likes & comments.
 */
@Composable
fun ShortsFeedContent(
    shortsState: UiState<List<StudyShort>>,
    userGrade: Grade?,
    accountKey: String,
    onLike: (String) -> Unit,
    authorName: String = "طالب القمة",
    authorUsername: String = "student",
    authorVerified: Boolean = false,
    onShortWatchedReward: (StudyShort) -> Unit = {},
    onNotify: (String) -> Unit = {},
    bottomInsetPadding: Int = 0,
) {
    val context = LocalContext.current
    var activeCommentShort by remember { mutableStateOf<StudyShort?>(null) }
    val commentCounts = remember { mutableStateMapOf<String, Int>() }
    val likedState = remember { mutableStateMapOf<String, Boolean>() }
    val watchedState = remember { mutableStateMapOf<String, Boolean>() }

    when (shortsState) {
        is UiState.Loading -> AlQimmaLoadingBox("جاري تحميل مقاطع شورتس...")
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
                        title = "لا توجد مقاطع شورتس بعد",
                        message = "سيتم نشر أفكار الامتحان السريعة هنا باستمرار.",
                        icon = Icons.Rounded.VideoLibrary,
                    )
                }
                return
            }

            val pagerState = rememberPagerState(pageCount = { shorts.size })
            val currentShort = shorts[pagerState.settledPage]

            // Auto-record a Short as watched after 4 seconds on the settled page
            LaunchedEffect(currentShort.id, accountKey) {
                delay(4000L)
                val newlyWatched = WatchAndDownloadStore.markShortWatched(context, currentShort.id, accountKey)
                watchedState[currentShort.id] = true
                if (newlyWatched) {
                    onShortWatchedReward(currentShort)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NavyDeep),
            ) {
                VerticalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val short = shorts[page]
                    val isSettled = page == pagerState.settledPage
                    val hasEmbed = remember(short.youtubeUrl) {
                        MediaUrlHelper.extractYouTubeVideoId(short.youtubeUrl) != null
                    }
                    val isWatched = watchedState[short.id]
                        ?: remember(short.id, accountKey) {
                            WatchAndDownloadStore.getWatchedShortIds(context, accountKey).contains(short.id)
                        }
                    val isLiked = likedState[short.id]
                        ?: remember(short.id, accountKey) {
                            WatchAndDownloadStore.isShortLiked(context, short.id, accountKey)
                        }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = 12.dp,
                                end = 12.dp,
                                top = 8.dp,
                                bottom = (bottomInsetPadding + 12).dp,
                            )
                            .clip(RoundedCornerShape(26.dp))
                            .background(NavyDeep),
                    ) {
                        // Top 58% embedded LIVE video player right inside the card (only for settled page!)
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.58f)
                                    .background(Color.Black),
                            ) {
                                if (isSettled && hasEmbed) {
                                    InAppYouTubeWebView(
                                        rawUrl = short.youtubeUrl,
                                        autoplay = false,
                                        loop = true,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("short_player_${short.id}"),
                                    )
                                } else {
                                    YouTubeThumbnailImage(
                                        videoUrl = short.youtubeUrl,
                                        subject = short.subject,
                                        contentDescription = short.title,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(NavyDeep.copy(alpha = 0.45f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(QimmaPrimary.copy(alpha = 0.88f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "تشغيل المقطع",
                                                tint = Color.White,
                                                modifier = Modifier.size(34.dp),
                                            )
                                        }
                                    }
                                }

                                // Top floating pills inside the video frame
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(NavyDeep.copy(alpha = 0.78f), Color.Transparent)
                                            )
                                        )
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AlQimmaBadge(
                                            text = short.subject,
                                            containerColor = QimmaGold.copy(0.28f),
                                            contentColor = QimmaGold,
                                        )
                                        AlQimmaBadge(
                                            text = "${short.durationSec} ث",
                                            containerColor = NavyDeep.copy(0.75f),
                                            contentColor = Color.White,
                                        )
                                        if (isWatched) {
                                            AlQimmaBadge(
                                                text = "تمت ✓",
                                                containerColor = StatusSuccessDark.copy(0.28f),
                                                contentColor = StatusSuccessDark,
                                                icon = Icons.Rounded.CheckCircle,
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(100.dp),
                                        color = NavyDeep.copy(alpha = 0.72f),
                                    ) {
                                        Text(
                                            text = "${page + 1} / ${shorts.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }

                            // Bottom 42%: Clean info, key takeaway & vertical action controls
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.42f)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(QimmaPrimaryDeep.copy(alpha = 0.42f), NavyDeep)
                                        )
                                    )
                                    .padding(16.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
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
                                                text = short.teacherName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = QimmaGold,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "اسحب للأعلى للتالي ↑",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.58f),
                                            )
                                        }

                                        Text(
                                            text = short.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )

                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color.White.copy(0.08f),
                                            border = BorderStroke(1.dp, Color.White.copy(0.14f)),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = short.keyTakeaway,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color.White.copy(alpha = 0.92f),
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(12.dp),
                                            )
                                        }
                                    }

                                    // Action Row: Like, Comments, External fallback
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            onClick = {
                                                val nowLiked = WatchAndDownloadStore.toggleShortLike(context, short.id, accountKey)
                                                likedState[short.id] = nowLiked
                                                if (nowLiked) onLike(short.id)
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isLiked) StatusDangerDark.copy(0.28f) else Color.White.copy(0.1f),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isLiked) StatusDangerDark.copy(0.6f) else Color.White.copy(0.22f),
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("short_like_${short.id}"),
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            ) {
                                                Icon(
                                                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                    contentDescription = "إعجاب",
                                                    tint = if (isLiked) StatusDangerDark else Color.White,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "${short.likesCount + if (isLiked) 1 else 0}",
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }

                                        val targetId = "short_${short.id}"
                                        val count = commentCounts[targetId]
                                            ?: remember(targetId) { LocalSocialStore.commentCount(context, targetId) }
                                        Surface(
                                            onClick = { activeCommentShort = short },
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color.White.copy(0.1f),
                                            border = BorderStroke(1.dp, Color.White.copy(0.22f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("short_comments_${short.id}"),
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            ) {
                                                Icon(
                                                    Icons.Rounded.ChatBubbleOutline,
                                                    contentDescription = "التعليقات",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text("$count", color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        if (short.youtubeUrl.isNotBlank() && MediaUrlHelper.isSafeHttpsUrl(short.youtubeUrl)) {
                                            Surface(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(short.youtubeUrl)))
                                                    }.onFailure {
                                                        onNotify("تعذّر فتح الرابط الخارجي")
                                                    }
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                color = Color.White.copy(0.1f),
                                                border = BorderStroke(1.dp, Color.White.copy(0.22f)),
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 14.dp),
                                                ) {
                                                    Icon(
                                                        Icons.AutoMirrored.Rounded.OpenInNew,
                                                        contentDescription = "فتح في YouTube",
                                                        tint = QimmaElectric,
                                                        modifier = Modifier.size(20.dp),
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
            Text("مشغّل الشرح داخل التطبيق", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            InAppYouTubeWebView(
                rawUrl = rawUrl,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp)),
            )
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
