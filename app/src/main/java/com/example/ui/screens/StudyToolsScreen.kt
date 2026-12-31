package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.UiState
import com.example.data.AccessLevel
import com.example.data.BaccalaureateTrack
import com.example.data.CreatorShortsStore
import com.example.data.CurriculumFilter
import com.example.data.DownloadProgress
import com.example.data.EducationSystem
import com.example.data.Grade
import com.example.data.LibraryItem
import com.example.data.LocalSocialStore
import com.example.data.MediaUrlHelper
import com.example.data.OfflineMediaManager
import com.example.data.ReelSourceType
import com.example.data.StudyShort
import com.example.data.Track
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
import com.example.ui.components.CreatorSubmissionSheet
import com.example.ui.components.InAppPdfViewerScreen
import com.example.ui.components.InAppYouTubeWebView
import com.example.ui.components.TikTokTipReelCard
import com.example.ui.components.UnifiedShortPlayer
import com.example.ui.components.YouTubeThumbnailImage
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
    cloudSubmissions: List<com.example.data.CloudShortSubmission> = emptyList(),
    onCloudSubmitReel: ((title: String, subject: String, grade: com.example.data.GradeScope, durationSec: Int, takeaway: String, videoUrl: String, bioNote: String) -> Unit)? = null,
    cloudCommentsState: UiState<List<com.example.data.ReelComment>> = UiState.Success(emptyList()),
    currentUserUid: String = "",
    isAdmin: Boolean = false,
    onSelectReelForComments: ((String?) -> Unit)? = null,
    onPostCloudComment: ((shortId: String, body: String) -> Unit)? = null,
    onDeleteCloudComment: ((shortId: String, commentId: String) -> Unit)? = null,
    selectedBacElective: String = "",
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
        Surface(
            color = Color.Transparent,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(QimmaPrimaryDeep, NavyDeep)
                    )
                ),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            tint = Color.White,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "أدوات التفوق",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                        Text(
                            "مكتبة المذكرات، ريلز القمة، ومؤقت التركيز",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = QimmaGold,
                    divider = {},
                ) {
                    listOf("مكتبة PDF", "ريلز القمة", "مؤقت التركيز").forEachIndexed { idx, label ->
                        val selected = selectedTab == idx
                        Tab(
                            selected = selected,
                            onClick = { selectedTab = idx },
                            text = {
                                Text(
                                    label,
                                    maxLines = 1,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (selected) QimmaGold else Color.White.copy(alpha = 0.78f),
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(QimmaGold.copy(alpha = 0.3f)),
                )
            }
        }

        when (selectedTab) {
            0 -> LibraryTab(
                libraryState = libraryState,
                hasPro = hasPro,
                userGrade = profile?.gradeEnum,
                userTrack = profile?.trackEnum,
                system = system,
                bacTrack = bacTrack,
                selectedBacElective = selectedBacElective,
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
                userTrack = profile?.trackEnum,
                system = system,
                bacTrack = bacTrack,
                selectedBacElective = selectedBacElective,
                accountKey = accountKey,
                onLike = onLikeShort,
                authorName = authorName,
                authorUsername = authorUsername,
                authorVerified = authorVerified,
                hasPro = hasPro,
                onOpenPlans = onOpenPlans,
                onShortWatchedReward = onShortWatchedReward,
                onNotify = onNotify,
                cloudSubmissions = cloudSubmissions,
                onCloudSubmitReel = onCloudSubmitReel,
                cloudCommentsState = cloudCommentsState,
                currentUserUid = currentUserUid,
                isAdmin = isAdmin,
                onSelectReelForComments = onSelectReelForComments,
                onPostCloudComment = onPostCloudComment,
                onDeleteCloudComment = onDeleteCloudComment,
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
    userTrack: Track? = null,
    system: EducationSystem = EducationSystem.THANAWEya,
    bacTrack: BaccalaureateTrack = BaccalaureateTrack.MEDICINE_LIFE,
    selectedBacElective: String = "",
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedSubject by remember { mutableStateOf("الكل") }
    var searchQuery by remember { mutableStateOf("") }
    var filterMyGrade by remember { mutableStateOf(true) }
    var showOfflineOnly by remember { mutableStateOf(false) }
    val savedFlags = remember { mutableStateMapOf<String, Boolean>() }
    val activeDownloads = remember { mutableStateMapOf<String, DownloadProgress>() }
    val cachedSizes = remember { mutableStateMapOf<String, Long>() }

    when (libraryState) {
        is UiState.Loading -> AlQimmaLoadingBox("جاري تحميل المذكرات...")
        is UiState.Error -> Box(Modifier.padding(16.dp)) { AlQimmaErrorState(libraryState.message) }
        is UiState.Success -> {
            val gradeScoped = if (filterMyGrade && userGrade != null) {
                if (userTrack != null) {
                    libraryState.data.filter {
                        CurriculumFilter.matchesLibraryItem(it, system, userGrade, userTrack, bacTrack, selectedBacElective)
                    }
                } else {
                    libraryState.data.filter { CurriculumFilter.matchesGradeScope(it.grade, userGrade) }
                }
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
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (userGrade != null) {
                        item {
                            Surface(
                                onClick = {
                                    filterMyGrade = !filterMyGrade
                                    selectedSubject = "الكل"
                                },
                                shape = RoundedCornerShape(100.dp),
                                color = if (filterMyGrade) QimmaPrimary else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (filterMyGrade) QimmaGold.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                ),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (filterMyGrade) "$gradeLabel ✓" else "كل الصفوف",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (filterMyGrade) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (filterMyGrade) Color.White else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Surface(
                            onClick = { showOfflineOnly = !showOfflineOnly },
                            shape = RoundedCornerShape(100.dp),
                            color = if (showOfflineOnly) QimmaPrimary else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (showOfflineOnly) QimmaGold.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (showOfflineOnly) "المحفوظة ✓" else "المحفوظة",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (showOfflineOnly) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (showOfflineOnly) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    items(subjects) { s ->
                        val selected = selectedSubject == s
                        Surface(
                            onClick = { selectedSubject = s },
                            shape = RoundedCornerShape(100.dp),
                            color = if (selected) QimmaPrimary else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (selected) QimmaGold.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = s,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        AlQimmaEmptyState(
                            title = if (showOfflineOnly) "لا توجد مذكرات محفوظة بعد" else "لا توجد مذكرات منشورة حالياً",
                            message = if (showOfflineOnly) {
                                "اضغط أيقونة التنزيل بجانب أي مذكرة لقراءتها في أي وقت بدون نت."
                            } else {
                                "سيضيف المالك مذكرات PDF حقيقية مع صور أغلفتها لصفك قريباً — أو جرّب «كل الصفوف»."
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
                            val cachedSize = cachedSizes[item.id]
                                ?: remember(item.id) { OfflineMediaManager.cachedPdfSizeBytes(context, item.id) }
                            val isRealPdfCached = cachedSize > 0L
                            val isSaved = isRealPdfCached || (savedFlags[item.id]
                                ?: remember(item.id) { WatchAndDownloadStore.isLibrarySavedOffline(context, item.id) })
                            val activeDl = activeDownloads[item.id]
                            val canRealDownload = remember(item.pdfUrl) {
                                OfflineMediaManager.resolveDirectPdfDownloadUrl(item.pdfUrl) != null
                            }
                            val coverUrl = remember(item.coverImageUrl) {
                                OfflineMediaManager.resolveCoverImageUrl(item.coverImageUrl)
                            }
                            AlQimmaCard(
                                onClick = { if (locked) onOpenRedeemCode() else onOpenNote(item) },
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (locked) QimmaGold.copy(alpha = 0.6f) else QimmaPrimary.copy(alpha = 0.45f),
                                            ),
                                            shadowElevation = 4.dp,
                                            modifier = Modifier
                                                .width(70.dp)
                                                .height(94.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            if (locked) listOf(QimmaGold.copy(0.28f), NavyDeep)
                                                            else listOf(QimmaPrimaryDeep, NavyDeep)
                                                        )
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                            if (coverUrl != null) {
                                                AsyncImage(
                                                    model = coverUrl,
                                                    contentDescription = item.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier.padding(6.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.PictureAsPdf,
                                                        contentDescription = null,
                                                        tint = if (locked) QimmaGold else Color.White,
                                                        modifier = Modifier.size(26.dp),
                                                    )
                                                    Text(
                                                        text = "PDF",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = QimmaGold,
                                                        fontWeight = FontWeight.ExtraBold,
                                                    )
                                                }
                                            }
                                            if (locked && coverUrl != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(NavyDeep.copy(alpha = 0.52f)),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(Icons.Rounded.Lock, contentDescription = "محتوى مشتركين", tint = QimmaGold, modifier = Modifier.size(26.dp))
                                                }
                                            }
                                            }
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
                                                        text = if (isRealPdfCached) OfflineMediaManager.formatBytes(cachedSize) else "محفوظ ✓",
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
                                            if (item.description.isNotBlank()) {
                                                Text(
                                                    text = item.description.trim(),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Text(
                                                text = if (isRealPdfCached) {
                                                    "${item.teacherName} • ${item.pagesCount} صفحة • متاح أوفلاين بدون نت ✓"
                                                } else {
                                                    "${item.teacherName} • ${item.pagesCount} صفحة"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isRealPdfCached) StatusSuccessDark else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (!locked) {
                                            if (activeDl != null) {
                                                Box(
                                                    modifier = Modifier.size(48.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    CircularProgressIndicator(
                                                        progress = { activeDl.progress.coerceIn(0.08f, 1f) },
                                                        color = QimmaGold,
                                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                        strokeWidth = 3.dp,
                                                        modifier = Modifier.size(28.dp),
                                                    )
                                                }
                                            } else {
                                                IconButton(
                                                    onClick = {
                                                        if (canRealDownload && !isRealPdfCached) {
                                                            activeDownloads[item.id] = DownloadProgress(progress = 0.04f)
                                                            scope.launch {
                                                                OfflineMediaManager.downloadPdfToAppCache(
                                                                    context = context,
                                                                    itemId = item.id,
                                                                    rawUrl = item.pdfUrl,
                                                                    onProgressDetail = { dp ->
                                                                        activeDownloads[item.id] = dp
                                                                    },
                                                                ).onSuccess { file ->
                                                                    activeDownloads.remove(item.id)
                                                                    cachedSizes[item.id] = file.length()
                                                                    savedFlags[item.id] = true
                                                                    WatchAndDownloadStore.saveStudySheetOffline(context, item)
                                                                    onNotify("تم تنزيل «${item.title}» (${OfflineMediaManager.formatBytes(file.length())}) • متاح أوفلاين ✓")
                                                                }.onFailure { err ->
                                                                    activeDownloads.remove(item.id)
                                                                    WatchAndDownloadStore.saveStudySheetOffline(context, item)
                                                                    savedFlags[item.id] = true
                                                                    onNotify(err.message ?: "تعذّر تنزيل الملف مباشرة — تم حفظ الملخص أوفلاين")
                                                                }
                                                            }
                                                        } else {
                                                            WatchAndDownloadStore.downloadLibraryItem(context, item)
                                                                .onSuccess { msg ->
                                                                    savedFlags[item.id] = true
                                                                    onNotify(msg)
                                                                }
                                                                .onFailure {
                                                                    onNotify("تعذّر التنزيل حالياً")
                                                                }
                                                        }
                                                    },
                                                    modifier = Modifier.testTag("library_download_${item.id}"),
                                                ) {
                                                    Icon(
                                                        imageVector = if (isRealPdfCached || isSaved) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                                        contentDescription = if (isRealPdfCached || isSaved) "محفوظة أوفلاين" else "تنزيل المذكرة أوفلاين",
                                                        tint = if (isRealPdfCached || isSaved) StatusSuccessDark else QimmaGold,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (activeDl != null) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            LinearProgressIndicator(
                                                progress = { activeDl.progress.coerceIn(0.05f, 1f) },
                                                color = QimmaGold,
                                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(100.dp)),
                                            )
                                            Text(
                                                text = "جاري التنزيل: ${OfflineMediaManager.formatDownloadStatus(activeDl)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = QimmaGold,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    } else if (!locked && !isRealPdfCached && !isSaved) {
                                        Surface(
                                            onClick = {
                                                if (canRealDownload) {
                                                    activeDownloads[item.id] = DownloadProgress(progress = 0.04f)
                                                    scope.launch {
                                                        OfflineMediaManager.downloadPdfToAppCache(
                                                            context = context,
                                                            itemId = item.id,
                                                            rawUrl = item.pdfUrl,
                                                            onProgressDetail = { dp ->
                                                                activeDownloads[item.id] = dp
                                                            },
                                                        ).onSuccess { file ->
                                                            activeDownloads.remove(item.id)
                                                            cachedSizes[item.id] = file.length()
                                                            savedFlags[item.id] = true
                                                            WatchAndDownloadStore.saveStudySheetOffline(context, item)
                                                            onNotify("تم تنزيل «${item.title}» (${OfflineMediaManager.formatBytes(file.length())}) • متاح أوفلاين ✓")
                                                        }.onFailure { err ->
                                                            activeDownloads.remove(item.id)
                                                            WatchAndDownloadStore.saveStudySheetOffline(context, item)
                                                            savedFlags[item.id] = true
                                                            onNotify(err.message ?: "تعذّر تنزيل الملف مباشرة — تم حفظ الملخص أوفلاين")
                                                        }
                                                    }
                                                } else {
                                                    WatchAndDownloadStore.downloadLibraryItem(context, item)
                                                        .onSuccess { msg ->
                                                            savedFlags[item.id] = true
                                                            onNotify(msg)
                                                        }
                                                        .onFailure {
                                                            onNotify("تعذّر التنزيل حالياً")
                                                        }
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = StatusSuccessDark.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, StatusSuccessDark.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("library_free_download_btn_${item.id}"),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Download,
                                                    contentDescription = null,
                                                    tint = StatusSuccessDark,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = "تحميل مجاني للقراءة بدون نت",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = StatusSuccessDark,
                                                    fontWeight = FontWeight.Bold,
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

/**
 * World-class full-bleed vertical cinema player: "ريلز القمة".
 * Supports mixed video sources seamlessly under one neutral Al-Qimma identity with
 * Likes, Comments, Bookmarks, Share, Creator Submissions, Data-Saver, and VIP-exclusive access.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortsFeedContent(
    shortsState: UiState<List<StudyShort>>,
    userGrade: Grade?,
    accountKey: String,
    onLike: (String) -> Unit,
    authorName: String = "طالب القمة",
    authorUsername: String = "student",
    authorVerified: Boolean = false,
    hasPro: Boolean = false,
    onOpenPlans: () -> Unit = {},
    onShortWatchedReward: (StudyShort) -> Unit = {},
    onNotify: (String) -> Unit = {},
    bottomInsetPadding: Int = 0,
    cloudSubmissions: List<com.example.data.CloudShortSubmission> = emptyList(),
    onCloudSubmitReel: ((title: String, subject: String, grade: com.example.data.GradeScope, durationSec: Int, takeaway: String, videoUrl: String, bioNote: String) -> Unit)? = null,
    cloudCommentsState: UiState<List<com.example.data.ReelComment>> = UiState.Success(emptyList()),
    currentUserUid: String = "",
    isAdmin: Boolean = false,
    onSelectReelForComments: ((String?) -> Unit)? = null,
    onPostCloudComment: ((shortId: String, body: String) -> Unit)? = null,
    onDeleteCloudComment: ((shortId: String, commentId: String) -> Unit)? = null,
    userTrack: Track? = null,
    system: EducationSystem = EducationSystem.THANAWEya,
    bacTrack: BaccalaureateTrack = BaccalaureateTrack.MEDICINE_LIFE,
    selectedBacElective: String = "",
    onReportShort: ((shortId: String, shortTitle: String, reason: String, details: String) -> Unit)? = null,
    onOpenLesson: ((lessonId: String) -> Unit)? = null,
    onOpenTeacher: ((teacherName: String) -> Unit)? = null,
) {
    val context = LocalContext.current
    var activeCommentShort by remember { mutableStateOf<StudyShort?>(null) }
    var activeCreatorName by remember { mutableStateOf<String?>(null) }
    var reportingShort by remember { mutableStateOf<StudyShort?>(null) }
    var showCreatorSheet by remember { mutableStateOf(false) }
    // 0=لك, 1=الكل, 2=المواد, 3=المدرسون, 4=YouTube, 5=TikTok, 6=المحفوظات
    var activeFilter by remember(userGrade) { mutableIntStateOf(if (userGrade != null) 0 else 1) }
    var selectedSubjectFilter by remember { mutableStateOf("") }
    var selectedTeacherFilter by remember { mutableStateOf("") }
    var isVideoPlaying by remember { mutableStateOf(true) }
    var isVideoMuted by remember { mutableStateOf(false) }
    var creatorRefresh by remember { mutableIntStateOf(0) }
    var burstShortId by remember { mutableStateOf<String?>(null) }
    val commentCounts = remember { mutableStateMapOf<String, Int>() }
    val likedState = remember { mutableStateMapOf<String, Boolean>() }
    val bookmarkedState = remember { mutableStateMapOf<String, Boolean>() }
    val watchedState = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(burstShortId) {
        if (burstShortId != null) {
            delay(750L)
            burstShortId = null
        }
    }

    when (shortsState) {
        is UiState.Loading -> AlQimmaLoadingBox("جاري تجهيز ريلز القمة...")
        is UiState.Error -> Box(Modifier.padding(16.dp)) { AlQimmaErrorState(shortsState.message) }
        is UiState.Success -> {
            val creatorApproved = remember(creatorRefresh) {
                CreatorShortsStore.listPublishedCreatorShorts(context)
            }
            val vipIds = remember(creatorRefresh) { CreatorShortsStore.getVipReelIds(context) }
            val mergedAll = remember(shortsState.data, creatorApproved) {
                val existingIds = shortsState.data.map { it.id }.toSet()
                creatorApproved.filterNot { it.id in existingIds } + shortsState.data
            }

            fun isReelVip(short: StudyShort): Boolean =
                short.accessEnum == AccessLevel.PRO || short.id in vipIds

            val savedIds = remember(accountKey, bookmarkedState.size) {
                WatchAndDownloadStore.getBookmarkedShortIds(context, accountKey)
            }

            val availableSubjects = remember(mergedAll) {
                mergedAll.map { it.subject.trim() }.filter { it.isNotBlank() }.distinct().sorted()
            }
            val availableTeachers = remember(mergedAll) {
                mergedAll.map { it.teacherName.trim() }.filter { it.isNotBlank() }.distinct().sorted()
            }

            val shorts = remember(
                mergedAll, userGrade, userTrack, system, bacTrack, selectedBacElective,
                activeFilter, selectedSubjectFilter, selectedTeacherFilter, savedIds,
            ) {
                when (activeFilter) {
                    0 -> { // لك (personalized to grade + track + subjects)
                        if (userGrade == null) mergedAll
                        else if (userTrack != null) {
                            mergedAll.filter {
                                CurriculumFilter.matchesShort(it, system, userGrade, userTrack, bacTrack, selectedBacElective)
                            }
                        } else {
                            mergedAll.filter { CurriculumFilter.matchesGradeScope(it.grade, userGrade) }
                        }
                    }
                    1 -> mergedAll // الكل
                    2 -> { // المواد
                        if (selectedSubjectFilter.isBlank()) mergedAll
                        else mergedAll.filter { it.subject.equals(selectedSubjectFilter, ignoreCase = true) }
                    }
                    3 -> { // المدرسون
                        if (selectedTeacherFilter.isBlank()) mergedAll
                        else mergedAll.filter { it.teacherName.equals(selectedTeacherFilter, ignoreCase = true) }
                    }
                    4 -> mergedAll.filter { MediaUrlHelper.detectReelSource(it.youtubeUrl) == ReelSourceType.YOUTUBE }
                    5 -> mergedAll.filter { MediaUrlHelper.detectReelSource(it.youtubeUrl) == ReelSourceType.TIKTOK }
                    6 -> mergedAll.filter { it.id in savedIds || bookmarkedState[it.id] == true }
                    else -> mergedAll
                }
            }

            val filterBar: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(
                            listOf(
                                0 to "لك",
                                1 to "الكل",
                                2 to "المواد",
                                3 to "المدرسون",
                                4 to "YouTube",
                                5 to "TikTok",
                                6 to "المحفوظات",
                            )
                        ) { (idx, label) ->
                            val selected = activeFilter == idx
                            Surface(
                                onClick = { activeFilter = idx },
                                shape = RoundedCornerShape(100.dp),
                                color = when {
                                    selected && idx == 4 -> com.example.ui.theme.AccentRose.copy(alpha = 0.92f)
                                    selected && idx == 5 -> com.example.ui.theme.AccentCyan.copy(alpha = 0.92f)
                                    selected -> QimmaPrimary
                                    else -> NavyDeep.copy(alpha = 0.72f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        selected -> Color.White.copy(alpha = 0.8f)
                                        else -> Color.White.copy(alpha = 0.24f)
                                    },
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("reels_filter_$idx"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected && idx == 5) NavyDeep else Color.White,
                                    )
                                }
                            }
                        }
                    }

                    // Contextual Subject sub-filter
                    if (activeFilter == 2 && availableSubjects.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedSubjectFilter.isBlank(),
                                    onClick = { selectedSubjectFilter = "" },
                                    label = { Text("كل المواد", color = Color.White) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                            items(availableSubjects) { subj ->
                                FilterChip(
                                    selected = selectedSubjectFilter == subj,
                                    onClick = { selectedSubjectFilter = if (selectedSubjectFilter == subj) "" else subj },
                                    label = { Text(subj, color = Color.White) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }

                    // Contextual Teacher sub-filter
                    if (activeFilter == 3 && availableTeachers.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedTeacherFilter.isBlank(),
                                    onClick = { selectedTeacherFilter = "" },
                                    label = { Text("الكل", color = Color.White) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                            items(availableTeachers) { teacher ->
                                FilterChip(
                                    selected = selectedTeacherFilter == teacher,
                                    onClick = { selectedTeacherFilter = if (selectedTeacherFilter == teacher) "" else teacher },
                                    label = { Text(teacher, color = Color.White) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (shorts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NavyDeep),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 12.dp),
                    ) {
                        filterBar()
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AlQimmaEmptyState(
                            title = when (activeFilter) {
                                6 -> "لا توجد مقاطع محفوظة بعد"
                                4 -> "لا توجد مقاطع YouTube حالياً"
                                5 -> "لا توجد مقاطع TikTok حالياً"
                                else -> "لا توجد مقاطع في هذا القسم"
                            },
                            message = when (activeFilter) {
                                6 -> "اضغط على أيقونة الحفظ بجانب أي مقطع لتجده هنا للمراجعة السريعة."
                                4, 5 -> "سيضيف المالك مقاطع تعليمية جديدة قريباً — جرّب «الكل» أو «لك» الآن."
                                else -> "جرّب التبديل إلى «الكل» أو شارك أول نصيحة / تركة!"
                            },
                            icon = Icons.Rounded.VideoLibrary,
                        )
                        AlQimmaGradientButton(
                            text = "ارفع أول ريل",
                            icon = Icons.Rounded.Add,
                            goldAccent = true,
                            onClick = { showCreatorSheet = true },
                            modifier = Modifier.testTag("reels_empty_submit_button"),
                        )
                    }
                }
            } else {

            var dataSaverEnabled by remember { mutableStateOf(OfflineMediaManager.isDataSaverEnabled(context)) }
            val endlessCount = remember(shorts.size) { if (shorts.size <= 1) shorts.size else Int.MAX_VALUE }
            val startIndex = remember(shorts.size, activeFilter) {
                if (shorts.size <= 1) 0 else (Int.MAX_VALUE / 2) - ((Int.MAX_VALUE / 2) % shorts.size)
            }
            val pagerState = rememberPagerState(initialPage = startIndex, pageCount = { endlessCount })
            val currentShortIndex = pagerState.settledPage % shorts.size
            val currentShort = shorts[currentShortIndex]

            LaunchedEffect(currentShort.id, accountKey) {
                isVideoPlaying = true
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
                    .background(Color.Black),
            ) {
                VerticalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val realIndex = page % shorts.size
                    val short = shorts[realIndex]
                    val isSettled = page == pagerState.settledPage
                    val vipReel = isReelVip(short)
                    val isLocked = vipReel && !hasPro
                    val sourceType = remember(short.youtubeUrl) { MediaUrlHelper.detectReelSource(short.youtubeUrl) }
                    val isWatched = watchedState[short.id]
                        ?: remember(short.id, accountKey) {
                            WatchAndDownloadStore.getWatchedShortIds(context, accountKey).contains(short.id)
                        }
                    val isLiked = likedState[short.id]
                        ?: remember(short.id, accountKey) {
                            WatchAndDownloadStore.isShortLiked(context, short.id, accountKey)
                        }
                    val isSaved = bookmarkedState[short.id]
                        ?: remember(short.id, accountKey) {
                            WatchAndDownloadStore.isShortBookmarked(context, short.id, accountKey)
                        }
                    val isCreatorVerified = remember(short.teacherName) {
                        CreatorShortsStore.isVerifiedCreator(context, short.teacherName) ||
                            short.teacherName.contains("القمة")
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                            .pointerInput(short.id, isLocked, accountKey) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (!isLocked) {
                                            if (likedState[short.id] != true && !WatchAndDownloadStore.isShortLiked(context, short.id, accountKey)) {
                                                WatchAndDownloadStore.toggleShortLike(context, short.id, accountKey)
                                                likedState[short.id] = true
                                                onLike(short.id)
                                            }
                                            burstShortId = short.id
                                        }
                                    },
                                )
                            },
                    ) {
                        // Full-bleed vertical cinema stage
                        if (isLocked) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(listOf(NavyDeep, QimmaPrimaryDeep.copy(alpha = 0.45f), NavyDeep))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = QimmaGold.copy(alpha = 0.18f),
                                        border = BorderStroke(2.dp, QimmaGold.copy(alpha = 0.72f)),
                                        modifier = Modifier.size(76.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Lock, contentDescription = "محتوى حصري VIP", tint = QimmaGold, modifier = Modifier.size(38.dp))
                                        }
                                    }
                                    AlQimmaBadge(
                                        text = "ريل حصري لأعضاء VIP",
                                        containerColor = QimmaGold.copy(alpha = 0.22f),
                                        contentColor = QimmaGold,
                                        icon = Icons.Rounded.WorkspacePremium,
                                    )
                                    Text(
                                        text = short.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "هذا المقطع من خلاصات القمة الذهبية عالية التركيز. فعّل اشتراك VIP لفتح كل الريلز الحصرية بلا حدود!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.8f),
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    AlQimmaGradientButton(
                                        text = "افتح الآن بالـ VIP",
                                        icon = Icons.Rounded.WorkspacePremium,
                                        goldAccent = true,
                                        onClick = onOpenPlans,
                                        modifier = Modifier
                                            .fillMaxWidth(0.85f)
                                            .testTag("reel_vip_unlock_button"),
                                    )
                                }
                            }
                        } else if (sourceType == ReelSourceType.UNSUPPORTED) {
                            TikTokTipReelCard(
                                short = short,
                                isSettled = isSettled,
                                bottomInsetPadding = bottomInsetPadding,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("tip_reel_card_${short.id}"),
                            )
                        } else if (isSettled) {
                            UnifiedShortPlayer(
                                rawUrl = short.youtubeUrl,
                                subject = short.subject,
                                autoplay = !dataSaverEnabled && isVideoPlaying,
                                loop = true,
                                lowData = dataSaverEnabled,
                                requireTapToStream = dataSaverEnabled,
                                isPlaying = isVideoPlaying,
                                isMuted = isVideoMuted,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("short_player_${short.id}"),
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize()) {
                                YouTubeThumbnailImage(
                                    videoUrl = short.youtubeUrl,
                                    subject = short.subject,
                                    contentDescription = short.title,
                                    lowData = true,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.34f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.56f),
                                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.65f)),
                                        modifier = Modifier.size(64.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "تشغيل المقطع", tint = Color.White, modifier = Modifier.size(36.dp))
                                        }
                                    }
                                }
                            }
                        }

                        // Double-tap heart burst animation
                        AnimatedVisibility(
                            visible = burstShortId == short.id,
                            enter = scaleIn(initialScale = 0.4f, animationSpec = tween(220)) + fadeIn(tween(120)),
                            exit = scaleOut(targetScale = 1.45f, animationSpec = tween(320)) + fadeOut(tween(260)),
                            modifier = Modifier.align(Alignment.Center),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = com.example.ui.theme.AccentRose,
                                modifier = Modifier.size(104.dp),
                            )
                        }

                        // Subtle TikTok bottom gradient vignette so captions remain ultra-crisp
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height((210 + bottomInsetPadding).dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.92f))
                                    )
                                ),
                        )

                        // Floating TikTok Side Action Rail (48.dp touch targets)
                        val targetId = "short_${short.id}"
                        val count = commentCounts[targetId]
                            ?: remember(targetId) { LocalSocialStore.commentCount(context, targetId) }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 10.dp, bottom = (bottomInsetPadding + 18).dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Creator Avatar (opens Creator Profile sheet)
                            Box(contentAlignment = Alignment.BottomCenter) {
                                Surface(
                                    onClick = { activeCreatorName = short.teacherName },
                                    shape = CircleShape,
                                    color = QimmaGold.copy(alpha = 0.24f),
                                    border = BorderStroke(
                                        2.dp,
                                        if (vipReel) QimmaGold else QimmaElectric,
                                    ),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("reel_creator_avatar_${short.id}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = short.teacherName.firstOrNull()?.toString() ?: "ق",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                }
                                if (isCreatorVerified) {
                                    Icon(
                                        Icons.Rounded.Verified,
                                        contentDescription = "صانع محتوى موثّق",
                                        tint = QimmaGold,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }

                            // Like button
                            ReelRailAction(
                                icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                label = "${short.likesCount + if (isLiked) 1 else 0}",
                                tint = if (isLiked) com.example.ui.theme.AccentRose else Color.White,
                                contentDescription = "إعجاب بالريل",
                                tag = "short_like_${short.id}",
                                onClick = {
                                    val nowLiked = WatchAndDownloadStore.toggleShortLike(context, short.id, accountKey)
                                    likedState[short.id] = nowLiked
                                    if (nowLiked) onLike(short.id)
                                },
                            )

                            // Comments button
                            ReelRailAction(
                                icon = Icons.Rounded.ChatBubbleOutline,
                                label = "$count",
                                tint = Color.White,
                                contentDescription = "التعليقات",
                                tag = "short_comments_${short.id}",
                                onClick = {
                                    onSelectReelForComments?.invoke(short.id)
                                    activeCommentShort = short
                                },
                            )

                            // Save / Bookmark button
                            ReelRailAction(
                                icon = if (isSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkBorder,
                                label = if (isSaved) "محفوظ" else "حفظ",
                                tint = if (isSaved) QimmaGold else Color.White,
                                contentDescription = "حفظ الريل للمراجعة",
                                tag = "short_bookmark_${short.id}",
                                onClick = {
                                    val nowSaved = WatchAndDownloadStore.toggleShortBookmark(context, short.id, accountKey)
                                    bookmarkedState[short.id] = nowSaved
                                    onNotify(if (nowSaved) "تم حفظ الريل في المحفوظات ✓" else "تمت الإزالة من المحفوظات")
                                },
                            )

                            // Neutral Share button (replaces external YouTube button!)
                            ReelRailAction(
                                icon = Icons.Rounded.Share,
                                label = "مشاركة",
                                tint = Color.White,
                                contentDescription = "مشاركة المقطع",
                                tag = "short_share_${short.id}",
                                onClick = {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "شاهد فكرة «${short.title}» (${short.subject}) على منصة القمة:\n${short.keyTakeaway}",
                                        )
                                    }
                                    runCatching { context.startActivity(Intent.createChooser(send, "مشاركة من ريلز القمة")) }
                                        .onFailure { onNotify("تعذّر فتح قائمة المشاركة") }
                                },
                            )

                            // Play/Pause & Mute controls for actual video clips
                            if (sourceType == ReelSourceType.YOUTUBE || sourceType == ReelSourceType.DIRECT_VIDEO) {
                                ReelRailAction(
                                    icon = if (isVideoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    label = if (isVideoPlaying) "إيقاف" else "تشغيل",
                                    tint = Color.White,
                                    contentDescription = if (isVideoPlaying) "إيقاف مؤقت" else "تشغيل الفيديو",
                                    tag = "short_play_pause_${short.id}",
                                    onClick = { isVideoPlaying = !isVideoPlaying },
                                )
                                ReelRailAction(
                                    icon = if (isVideoMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    label = if (isVideoMuted) "مكتوم" else "الصوت",
                                    tint = if (isVideoMuted) QimmaGold else Color.White,
                                    contentDescription = if (isVideoMuted) "إلغاء كتم الصوت" else "كتم الصوت",
                                    tag = "short_mute_${short.id}",
                                    onClick = { isVideoMuted = !isVideoMuted },
                                )
                            }

                            // Open original video link (when safe HTTPS URL exists)
                            if (sourceType != ReelSourceType.UNSUPPORTED && MediaUrlHelper.isSafeHttpsUrl(short.youtubeUrl)) {
                                ReelRailAction(
                                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                    label = "الأصلي",
                                    tint = Color.White,
                                    contentDescription = "فتح الفيديو الأصلي",
                                    tag = "short_open_original_${short.id}",
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(short.youtubeUrl.trim())))
                                        }.onFailure { onNotify("تعذّر فتح الرابط الأصلي") }
                                    },
                                )
                            }

                            // Report video action
                            ReelRailAction(
                                icon = Icons.Rounded.Flag,
                                label = "إبلاغ",
                                tint = Color.White.copy(alpha = 0.85f),
                                contentDescription = "الإبلاغ عن المقطع",
                                tag = "short_report_${short.id}",
                                onClick = { reportingShort = short },
                            )

                            // Become a Creator / Submit Reel button
                            ReelRailAction(
                                icon = Icons.Rounded.Add,
                                label = "ارفع",
                                tint = NavyDeep,
                                containerColor = QimmaGold,
                                contentDescription = "قدّم ريل تعليمي جديد",
                                tag = "reels_creator_submit_button",
                                onClick = { showCreatorSheet = true },
                            )
                        }

                        // TikTok-style Bottom-Left Caption Overlay
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 74.dp, bottom = (bottomInsetPadding + 16).dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Surface(
                                onClick = { activeCreatorName = short.teacherName },
                                color = Color.Transparent,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "@${short.teacherName.replace("أ. ", "").replace("د. ", "").trim()}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (isCreatorVerified) {
                                        Icon(Icons.Rounded.Verified, contentDescription = "موثّق", tint = QimmaGold, modifier = Modifier.size(16.dp))
                                    }
                                    if (vipReel) {
                                        AlQimmaBadge(
                                            text = "VIP",
                                            containerColor = QimmaGold.copy(0.28f),
                                            contentColor = QimmaGold,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = short.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = short.description.ifBlank { short.keyTakeaway },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.86f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 2.dp),
                            ) {
                                item {
                                    val (srcLabel, srcColor) = when (sourceType) {
                                        ReelSourceType.YOUTUBE -> "YouTube" to com.example.ui.theme.AccentRose
                                        ReelSourceType.TIKTOK -> "TikTok" to com.example.ui.theme.AccentCyan
                                        ReelSourceType.DIRECT_VIDEO -> "فيديو" to QimmaElectric
                                        ReelSourceType.UNSUPPORTED -> "نصيحة" to QimmaGold
                                    }
                                    AlQimmaBadge(
                                        text = srcLabel,
                                        containerColor = srcColor.copy(alpha = 0.25f),
                                        contentColor = srcColor,
                                    )
                                }
                                item {
                                    AlQimmaBadge(
                                        text = "#${short.subject}",
                                        containerColor = Color.White.copy(0.16f),
                                        contentColor = Color.White,
                                    )
                                }
                                item {
                                    AlQimmaBadge(
                                        text = short.gradeScopeEnum.labelAr,
                                        containerColor = Color.Black.copy(0.42f),
                                        contentColor = Color.White.copy(alpha = 0.9f),
                                    )
                                }
                                if (short.track.isNotBlank() && short.track != Track.GENERAL.name) {
                                    item {
                                        AlQimmaBadge(
                                            text = short.trackEnum.labelAr,
                                            containerColor = QimmaPrimary.copy(0.32f),
                                            contentColor = QimmaElectric,
                                        )
                                    }
                                }
                                if (isWatched) {
                                    item {
                                        AlQimmaBadge(
                                            text = "تمت ✓",
                                            containerColor = StatusSuccessDark.copy(0.32f),
                                            contentColor = StatusSuccessDark,
                                        )
                                    }
                                }
                            }
                            if (short.lessonId.isNotBlank() && onOpenLesson != null) {
                                Surface(
                                    onClick = { onOpenLesson(short.lessonId) },
                                    shape = RoundedCornerShape(100.dp),
                                    color = QimmaGold,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("short_open_lesson_${short.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = NavyDeep, modifier = Modifier.size(18.dp))
                                        Text("افهم الدرس بالكامل", style = MaterialTheme.typography.labelMedium, color = NavyDeep, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                            if (short.teacherName.isNotBlank() && onOpenTeacher != null) {
                                Surface(
                                    onClick = { onOpenTeacher(short.teacherName) },
                                    shape = RoundedCornerShape(100.dp),
                                    color = NavyDeep.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                        Text(
                                            text = "صفحة المدرس: ${short.teacherName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Top Filter Strip + Data Saver Toggle
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(NavyDeep.copy(alpha = 0.85f), Color.Transparent))
                        )
                        .statusBarsPadding()
                        .padding(top = 12.dp, bottom = 10.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        filterBar()
                    }
                    Surface(
                        onClick = {
                            val next = !dataSaverEnabled
                            dataSaverEnabled = next
                            OfflineMediaManager.setDataSaverEnabled(context, next)
                            onNotify(if (next) "توفير الباقة مفعّل في ريلز القمة ✓" else "تشغيل مباشر في ريلز القمة")
                        },
                        shape = RoundedCornerShape(100.dp),
                        color = if (dataSaverEnabled) com.example.ui.theme.AccentEmerald.copy(alpha = 0.25f) else NavyDeep.copy(alpha = 0.72f),
                        border = BorderStroke(
                            1.dp,
                            if (dataSaverEnabled) com.example.ui.theme.AccentEmerald else Color.White.copy(alpha = 0.28f),
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.DataSaverOn,
                                contentDescription = "توفير الباقة",
                                tint = if (dataSaverEnabled) com.example.ui.theme.AccentEmerald else Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (dataSaverEnabled) "موفر" else "عادي",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            }
        }
    }

    activeCommentShort?.let { s ->
        val tid = "short_${s.id}"
        if (onPostCloudComment != null) {
            CloudReelCommentsBottomSheet(
                short = s,
                commentsState = cloudCommentsState,
                currentUserUid = currentUserUid,
                isAdmin = isAdmin,
                onDismiss = {
                    onSelectReelForComments?.invoke(null)
                    activeCommentShort = null
                },
                onPost = { body -> onPostCloudComment(s.id, body) },
                onDelete = { commentId -> onDeleteCloudComment?.invoke(s.id, commentId) },
                onCountChanged = { newCount -> commentCounts[tid] = newCount },
            )
        } else {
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

    reportingShort?.let { s ->
        val reasons = listOf(
            "BROKEN_LINK" to "الرابط لا يعمل أو الفيديو محذوف",
            "WRONG_GRADE" to "صف دراسي غير مطابق",
            "WRONG_SUBJECT" to "مادة غير مطابقة",
            "INAPPROPRIATE" to "محتوى غير مناسب",
            "COPYRIGHT" to "حقوق ملكية",
            "OTHER" to "سبب آخر",
        )
        var selectedReason by remember(s.id) { mutableStateOf(reasons.first().first) }
        var details by remember(s.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportingShort = null },
            title = { Text("الإبلاغ عن مقطع: ${s.title}", maxLines = 2) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختر سبب البلاغ:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(reasons) { (code, label) ->
                            FilterChip(
                                selected = selectedReason == code,
                                onClick = { selectedReason = code },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text("تفاصيل إضافية (اختياري)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onReportShort != null) {
                            onReportShort(s.id, s.title, selectedReason, details.trim())
                        } else {
                            onNotify("تم تسجيل بلاغك للمراجعة — سجّل بحساب Google لمزامنته سحابياً.")
                        }
                        reportingShort = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_short_report_button"),
                ) {
                    Text("إرسال البلاغ")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { reportingShort = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("إلغاء")
                }
            },
        )
    }

    activeCreatorName?.let { creatorName ->
        val allAvailableShorts = ((shortsState as? UiState.Success)?.data.orEmpty() +
            CreatorShortsStore.listPublishedCreatorShorts(context)).distinctBy { it.id }
        val creatorReels = allAvailableShorts.filter { it.teacherName == creatorName }
        val verified = CreatorShortsStore.isVerifiedCreator(context, creatorName) || creatorName.contains("القمة")
        ModalBottomSheet(
            onDismissRequest = { activeCreatorName = null },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = QimmaGold.copy(alpha = 0.22f),
                        border = BorderStroke(2.dp, QimmaGold),
                        modifier = Modifier.size(56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                creatorName.firstOrNull()?.toString() ?: "ق",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = QimmaGold,
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(creatorName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            if (verified) {
                                Icon(Icons.Rounded.Verified, contentDescription = "موثّق", tint = QimmaGold, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            "${creatorReels.size} ريل منشور • ${creatorReels.sumOf { it.likesCount }} إعجاب",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(creatorReels, key = { it.id }) { reel ->
                        AlQimmaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(reel.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${reel.subject} • ${reel.durationSec} ث", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (reel.accessEnum == AccessLevel.PRO) {
                                    AlQimmaBadge(text = "VIP", containerColor = QimmaGold.copy(0.22f), contentColor = QimmaGold)
                                }
                            }
                        }
                    }
                }
                AlQimmaGradientButton(
                    text = "قدّم ريل باسمك أنت أيضاً",
                    goldAccent = true,
                    onClick = {
                        activeCreatorName = null
                        showCreatorSheet = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showCreatorSheet) {
        CreatorSubmissionSheet(
            creatorId = accountKey,
            creatorName = authorName,
            creatorUsername = authorUsername,
            cloudSubmissions = cloudSubmissions,
            onCloudSubmit = onCloudSubmitReel,
            onDismiss = { showCreatorSheet = false },
            onSubmitted = { msg ->
                creatorRefresh += 1
                onNotify(msg)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CloudReelCommentsBottomSheet(
    short: StudyShort,
    commentsState: UiState<List<com.example.data.ReelComment>>,
    currentUserUid: String,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onPost: (String) -> Unit,
    onDelete: (String) -> Unit,
    onCountChanged: (Int) -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    val comments = (commentsState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(comments.size) { onCountChanged(comments.size) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "تعليقات «${short.title}» (${comments.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            when (commentsState) {
                is UiState.Loading -> AlQimmaLoadingBox("جاري تحميل التعليقات...")
                is UiState.Error -> AlQimmaErrorState(commentsState.message)
                is UiState.Success -> {
                    if (comments.isEmpty()) {
                        AlQimmaEmptyState(
                            title = "لا توجد تعليقات بعد",
                            message = "كن أول من يكتب سؤالاً أو رأياً حول هذا الريل!",
                            icon = Icons.Rounded.ChatBubbleOutline,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(comments, key = { it.id }) { c ->
                                val canDelete = isAdmin || c.authorUid == currentUserUid
                                AlQimmaCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Text(c.authorName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                                if (c.authorRole == "ADMIN") {
                                                    Icon(Icons.Rounded.Verified, contentDescription = "إدارة القمة", tint = QimmaGold, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                            Text(c.body, style = MaterialTheme.typography.bodyMedium)
                                        }
                                        if (canDelete) {
                                            IconButton(onClick = { onDelete(c.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "حذف التعليق", tint = com.example.ui.theme.StatusDangerDark)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("اكتب تعليقاً أو سؤالاً...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reel_cloud_comment_input"),
                )
                IconButton(
                    enabled = draft.isNotBlank(),
                    onClick = {
                        onPost(draft.trim())
                        draft = ""
                    },
                    modifier = Modifier.testTag("reel_cloud_comment_send"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال التعليق", tint = if (draft.isNotBlank()) QimmaGold else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ReelRailAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    contentDescription: String,
    tag: String,
    onClick: () -> Unit,
    containerColor: Color = Color.Black.copy(alpha = 0.44f),
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = containerColor,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
            modifier = Modifier
                .size(48.dp)
                .testTag(tag),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(23.dp))
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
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
            Text("مشغّل الشرح داخل القمة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            UnifiedShortPlayer(
                rawUrl = rawUrl,
                subject = "عام",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp)),
            )
            Button(
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, rawUrl)
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, "مشاركة رابط الشرح")) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("مشاركة رابط الشرح")
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
