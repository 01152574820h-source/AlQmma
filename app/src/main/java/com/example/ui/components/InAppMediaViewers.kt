package com.example.ui.components

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.Lesson
import com.example.data.LibraryItem
import com.example.data.LocalSocialStore
import com.example.data.MediaUrlHelper
import com.example.data.WatchAndDownloadStore
import com.example.ui.screens.subjectBannerRes
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.QimmaPrimaryDeep
import com.example.ui.theme.StatusSuccessDark
import kotlinx.coroutines.delay

/**
 * Displays a real YouTube video thumbnail via Coil with an instant local subject banner fallback.
 */
@Composable
fun YouTubeThumbnailImage(
    videoUrl: String,
    subject: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val thumbUrl = remember(videoUrl) { MediaUrlHelper.extractYouTubeThumbnailUrl(videoUrl) }
    val fallbackRes = remember(subject) { subjectBannerRes(subject) }
    if (thumbUrl != null) {
        AsyncImage(
            model = thumbUrl,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            placeholder = painterResource(fallbackRes),
            error = painterResource(fallbackRes),
            fallback = painterResource(fallbackRes),
            modifier = modifier,
        )
    } else {
        AlQimmaDrawableImage(
            resId = fallbackRes,
            contentDescription = contentDescription,
            modifier = modifier,
        )
    }
}

/**
 * Secure HTTPS-only embedded WebView for YouTube & YouTube Shorts.
 * Strictly disables file/content access, mixed content, and JS bridges.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppYouTubeWebView(
    rawUrl: String,
    modifier: Modifier = Modifier,
    autoplay: Boolean = false,
    loop: Boolean = false,
    mute: Boolean = false,
    onFallbackOpenExternal: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val embedUrl = remember(rawUrl, autoplay, loop, mute) {
        MediaUrlHelper.extractYouTubeEmbedUrl(
            rawUrl = rawUrl,
            autoplay = autoplay,
            loop = loop,
            mute = mute,
        )
    }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var isLoading by remember(embedUrl, reloadNonce) { mutableStateOf(true) }
    var hasError by remember(embedUrl, reloadNonce) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .background(NavyDeep),
        contentAlignment = Alignment.Center,
    ) {
        if (embedUrl == null || hasError) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(QimmaPrimaryDeep.copy(alpha = 0.65f), NavyDeep)
                        )
                    )
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayCircle,
                    contentDescription = null,
                    tint = QimmaGold,
                    modifier = Modifier.size(44.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (embedUrl == null) {
                        "هذا الدرس يضم قائمة شرح أو قناة كاملة على يوتيوب"
                    } else {
                        "تعذّر تحميل المشغّل المدمج حالياً"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (embedUrl != null) {
                        OutlinedButton(
                            onClick = {
                                hasError = false
                                isLoading = true
                                reloadNonce += 1
                            },
                            border = BorderStroke(1.dp, QimmaElectric),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = QimmaElectric, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("إعادة المحاولة", color = QimmaElectric)
                        }
                    }
                    if (rawUrl.isNotBlank() && MediaUrlHelper.isSafeHttpsUrl(rawUrl)) {
                        OutlinedButton(
                            onClick = {
                                if (onFallbackOpenExternal != null) {
                                    onFallbackOpenExternal()
                                } else {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl)))
                                    }
                                }
                            },
                            border = BorderStroke(1.dp, QimmaGold),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("فتح خارجياً", color = QimmaGold)
                        }
                    }
                }
            }
        } else {
            var webViewRef by remember(embedUrl, reloadNonce) { mutableStateOf<WebView?>(null) }

            DisposableEffect(embedUrl, reloadNonce) {
                onDispose {
                    runCatching {
                        webViewRef?.stopLoading()
                        webViewRef?.onPause()
                        webViewRef?.destroy()
                    }
                    webViewRef = null
                }
            }

            AndroidView(
                factory = { ctx ->
                    try {
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            setBackgroundColor(android.graphics.Color.BLACK)
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                mediaPlaybackRequiresUserGesture = !autoplay
                                allowFileAccess = false
                                allowContentAccess = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                setSupportZoom(false)
                                builtInZoomControls = false
                                displayZoomControls = false
                                loadWithOverviewMode = true
                                useWideViewPort = true
                            }
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    val url = request?.url?.toString().orEmpty()
                                    // Keep youtube-nocookie / youtube embed navigation inside WebView
                                    return !(url.startsWith("https://www.youtube-nocookie.com/") ||
                                        url.startsWith("https://www.youtube.com/embed/") ||
                                        url.startsWith("https://m.youtube.com/"))
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?,
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        isLoading = false
                                        hasError = true
                                    }
                                }
                            }
                            loadUrl(embedUrl)
                            webViewRef = this
                        }
                    } catch (_: Throwable) {
                        hasError = true
                        isLoading = false
                        android.view.View(ctx)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NavyDeep.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = QimmaElectric,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "جاري تجهيز الفيديو داخل التطبيق...",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-screen in-app lesson video player with live watch timer, automatic watch tracking
 * (awards XP at 15 seconds watched), summary, comments, and next-lesson queue.
 */
@Composable
fun InAppVideoPlayerScreen(
    lesson: Lesson,
    queueLessons: List<Lesson>,
    accountKey: String,
    authorName: String,
    authorUsername: String,
    authorVerified: Boolean,
    onSelectNextLesson: (Lesson) -> Unit,
    onMarkLessonDone: (Lesson) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var sessionWatchedSec by remember(lesson.id) {
        mutableLongStateOf(WatchAndDownloadStore.getLessonWatchedSeconds(context, lesson.id, accountKey))
    }
    var isWatched by remember(lesson.id) {
        mutableStateOf(WatchAndDownloadStore.isLessonWatched(context, lesson.id, accountKey))
    }
    var showAutoAwardBanner by remember(lesson.id) { mutableStateOf(false) }
    var activeTab by remember(lesson.id) { mutableIntStateOf(0) }
    var showCommentsSheet by remember { mutableStateOf(false) }
    val commentTargetId = "lesson_${lesson.id}"
    var commentCount by remember(commentTargetId) {
        mutableIntStateOf(LocalSocialStore.commentCount(context, commentTargetId))
    }

    // Live watch tracking: ticks every 1s while student stays on the player screen.
    LaunchedEffect(lesson.id, accountKey) {
        while (true) {
            delay(1000L)
            val newlyCompleted = WatchAndDownloadStore.recordWatchTick(
                context = context,
                lessonId = lesson.id,
                deltaSeconds = 1L,
                accountKey = accountKey,
            )
            sessionWatchedSec += 1L
            if (newlyCompleted) {
                isWatched = true
                showAutoAwardBanner = true
                onMarkLessonDone(lesson)
            }
        }
    }

    val autoProgress by animateFloatAsState(
        targetValue = (sessionWatchedSec.toFloat() / WatchAndDownloadStore.AUTO_WATCH_THRESHOLD_SEC.toFloat()).coerceIn(0f, 1f),
        label = "watch_auto_progress",
    )

    val formattedTime = remember(sessionWatchedSec) {
        val m = sessionWatchedSec / 60L
        val s = sessionWatchedSec % 60L
        "%02d:%02d".format(m, s)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Slim sticky top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavyDeep)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("video_player_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "رجوع للدروس",
                        tint = Color.White,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lesson.subject,
                        style = MaterialTheme.typography.labelSmall,
                        color = QimmaGold,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        text = lesson.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (lesson.videoUrl.isNotBlank() && MediaUrlHelper.isSafeHttpsUrl(lesson.videoUrl)) {
                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(lesson.videoUrl)))
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "فتح في YouTube",
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "YouTube",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
            }
        }

        // Sticky 16:9 In-App Embedded YouTube Player
        InAppYouTubeWebView(
            rawUrl = lesson.videoUrl,
            autoplay = false,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .testTag("in_app_youtube_player"),
        )

        // Live Watch Tracker Strip
        Surface(
            color = if (isWatched) StatusSuccessDark.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                LinearProgressIndicator(
                    progress = { autoProgress },
                    color = if (isWatched) StatusSuccessDark else QimmaGold,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = if (isWatched) Icons.Rounded.CheckCircle else Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = if (isWatched) StatusSuccessDark else QimmaGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Column {
                            Text(
                                text = if (isWatched) "تم تسجيل المشاهدة ✓" else "جاري تسجيل المشاهدة تلقائياً...",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isWatched) StatusSuccessDark else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "وقت المشاهدة المسجل: $formattedTime • يرفع ترتيبك بين دفعتك",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (!isWatched) {
                        Surface(
                            onClick = {
                                if (WatchAndDownloadStore.markLessonCompleted(context, lesson.id, accountKey)) {
                                    isWatched = true
                                    showAutoAwardBanner = true
                                    onMarkLessonDone(lesson)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = QimmaPrimary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accentTextColor().copy(alpha = 0.45f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("video_mark_done_button"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Text(
                                    text = "إتمام الآن",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentTextColor(),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showAutoAwardBanner,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Surface(
                color = QimmaGold.copy(alpha = 0.18f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.5f)),
            ) {
                Text(
                    text = "أحسنت! تمت إضافة الدرس لسجل المشاهدة ومنحك +25 XP في ترتيب الدفعة 🏆",
                    style = MaterialTheme.typography.labelMedium,
                    color = QimmaGold,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        // Scrollable 5 tabs: Summary | Notes | Quick Quiz | Next Lessons | Comments
        PrimaryScrollableTabRow(
            selectedTabIndex = activeTab,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 12.dp,
        ) {
            listOf(
                "الملخص",
                "ملاحظاتي",
                "اختبار سريع",
                "التالية (${queueLessons.size})",
                "التعليقات ($commentCount)",
            ).forEachIndexed { idx, title ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    text = {
                        Text(
                            text = title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (activeTab == idx) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }

        when (activeTab) {
            0 -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AlQimmaBadge(text = lesson.subject)
                        AlQimmaBadge(
                            text = lesson.gradeEnum.labelAr,
                            containerColor = QimmaGold.copy(alpha = 0.16f),
                            contentColor = QimmaGold,
                        )
                        AlQimmaBadge(
                            text = "${lesson.durationMinutes} د",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            icon = Icons.Rounded.Schedule,
                        )
                    }

                    Text(
                        text = lesson.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )

                    // Teacher card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(QimmaPrimary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = lesson.teacherName.firstOrNull()?.toString() ?: "أ",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = accentTextColor(),
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lesson.teacherName.ifBlank { "معلم منصة القمة" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = lesson.unitName.ifBlank { "منهج معتمد • شرح مبسط ومراجعة" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (lesson.summary.isNotBlank()) {
                        AlQimmaCard {
                            Text(
                                text = "أهم أفكار ونقاط الدرس",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentTextColor(),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = lesson.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    if (lesson.pdfUrl.isNotBlank() && MediaUrlHelper.isSafeHttpsUrl(lesson.pdfUrl)) {
                        AlQimmaGradientButton(
                            text = "فتح ملزمة الدرس المرفقة",
                            icon = Icons.Rounded.PictureAsPdf,
                            goldAccent = true,
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(lesson.pdfUrl)))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                }
            }

            1 -> VideoNotesTabContent(
                lessonId = lesson.id,
                accountKey = accountKey,
                currentTimestampSec = sessionWatchedSec,
                modifier = Modifier.weight(1f),
            )

            2 -> VideoQuickQuizTabContent(
                lesson = lesson,
                accountKey = accountKey,
                onQuizCompleted = { passed, _, _ ->
                    if (passed && !isWatched) {
                        if (WatchAndDownloadStore.markLessonCompleted(context, lesson.id, accountKey)) {
                            isWatched = true
                            showAutoAwardBanner = true
                            onMarkLessonDone(lesson)
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            )

            3 -> {
                val others = remember(queueLessons, lesson.id) {
                    queueLessons.filter { it.id != lesson.id }
                }
                if (others.isEmpty()) {
                    Box(Modifier.weight(1f).padding(16.dp)) {
                        AlQimmaEmptyState(
                            title = "لا توجد دروس أخرى في القائمة",
                            message = "أكمل مشاهدة هذا الدرس لرفع نقاطك وترتيبك!",
                            icon = Icons.Rounded.PlayCircle,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(others, key = { it.id }) { next ->
                            val nextWatched = WatchAndDownloadStore.isLessonWatched(context, next.id, accountKey)
                            Surface(
                                onClick = { onSelectNextLesson(next) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (nextWatched) StatusSuccessDark.copy(alpha = 0.38f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(108.dp)
                                            .aspectRatio(16f / 10f)
                                            .clip(RoundedCornerShape(10.dp)),
                                    ) {
                                        YouTubeThumbnailImage(
                                            videoUrl = next.videoUrl,
                                            subject = next.subject,
                                            contentDescription = next.title,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(NavyDeep.copy(alpha = 0.72f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = QimmaGold,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = next.subject,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accentTextColor(),
                                                fontWeight = FontWeight.Bold,
                                            )
                                            if (nextWatched) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "تمت المشاهدة",
                                                    tint = StatusSuccessDark,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = next.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${next.teacherName} • ${next.durationMinutes} د",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            4 -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AlQimmaCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                tint = accentTextColor(),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "مناقشات الطلاب على هذا الدرس",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "اسأل أو شارك ملخصك مع زملائك في الدفعة ($commentCount تعليق)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    AlQimmaGradientButton(
                        text = "فتح التعليقات والمشاركة",
                        icon = Icons.Rounded.ChatBubbleOutline,
                        onClick = { showCommentsSheet = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (showCommentsSheet) {
        CommentsBottomSheet(
            targetId = commentTargetId,
            title = lesson.title,
            authorName = authorName,
            authorUsername = authorUsername,
            authorVerified = authorVerified,
            onDismiss = { showCommentsSheet = false },
            onCountChanged = { commentCount = it },
        )
    }
}

/**
 * Full-screen in-app PDF & Digital Study Booklet Viewer with:
 * - FLAG_SECURE screenshot protection
 * - Embedded Google Docs PDF WebView for real HTTPS `.pdf` files
 * - Interactive digital study sheet reader with A-/A+ font scaling for bundled notes
 * - Real zero-permission DownloadManager download (for `.pdf`) or app-private offline save
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppPdfViewerScreen(
    item: LibraryItem,
    onBack: () -> Unit,
    onNotify: (String) -> Unit = {},
    onOpenCompanionVideo: ((String) -> Unit)? = null,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    // Enable FLAG_SECURE while viewing protected notes
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    val isDirectPdf = remember(item.pdfUrl) { MediaUrlHelper.isDirectPdfUrl(item.pdfUrl) }
    val viewerUrl = remember(item.pdfUrl) {
        if (isDirectPdf) MediaUrlHelper.buildGooglePdfViewerUrl(item.pdfUrl) else null
    }
    var savedOffline by remember(item.id) {
        mutableStateOf(WatchAndDownloadStore.isLibrarySavedOffline(context, item.id))
    }
    var fontSizeSp by remember { mutableIntStateOf(16) }
    var webLoading by remember(viewerUrl) { mutableStateOf(viewerUrl != null) }
    var webError by remember(viewerUrl) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top Viewer Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pdf_viewer_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع للمكتبة")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = StatusSuccessDark,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "${item.subject} • ${item.pagesCount} صفحة • حماية مفعّلة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Font zoom controls (for digital booklet mode)
                if (!isDirectPdf) {
                    IconButton(
                        onClick = { fontSizeSp = (fontSizeSp - 2).coerceAtLeast(13) },
                        modifier = Modifier.testTag("pdf_font_decrease"),
                    ) {
                        Icon(Icons.Rounded.TextDecrease, contentDescription = "تصغير الخط")
                    }
                    IconButton(
                        onClick = { fontSizeSp = (fontSizeSp + 2).coerceAtMost(24) },
                        modifier = Modifier.testTag("pdf_font_increase"),
                    ) {
                        Icon(Icons.Rounded.TextIncrease, contentDescription = "تكبير الخط")
                    }
                }

                // In-app Zero-Permission Download button
                IconButton(
                    onClick = {
                        val result = WatchAndDownloadStore.downloadLibraryItem(context, item)
                        result.onSuccess { msg ->
                            savedOffline = true
                            onNotify(msg)
                        }.onFailure {
                            onNotify("تعذّر التنزيل حالياً — تأكد من الاتصال بالإنترنت")
                        }
                    },
                    modifier = Modifier.testTag("pdf_download_button"),
                ) {
                    Icon(
                        imageVector = if (savedOffline) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                        contentDescription = if (savedOffline) "تم الحفظ" else "تنزيل المذكرة",
                        tint = if (savedOffline) StatusSuccessDark else QimmaGold,
                    )
                }
            }
        }

        if (isDirectPdf && viewerUrl != null && !webError) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                var webViewRef by remember(viewerUrl) { mutableStateOf<WebView?>(null) }
                DisposableEffect(viewerUrl) {
                    onDispose {
                        runCatching {
                            webViewRef?.stopLoading()
                            webViewRef?.onPause()
                            webViewRef?.destroy()
                        }
                        webViewRef = null
                    }
                }

                AndroidView(
                    factory = { ctx ->
                        try {
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    loadWithOverviewMode = true
                                    useWideViewPort = true
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        webLoading = false
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?,
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            webLoading = false
                                            webError = true
                                        }
                                    }
                                }
                                loadUrl(viewerUrl)
                                webViewRef = this
                            }
                        } catch (_: Throwable) {
                            webError = true
                            webLoading = false
                            android.view.View(ctx)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                if (webLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.8f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = QimmaPrimary)
                            Spacer(Modifier.height(10.dp))
                            Text("جاري فتح ملف PDF داخل التطبيق...")
                        }
                    }
                }
            }
        } else {
            // Digital Study Booklet Reader Mode (in-app, crisp, offline-ready!)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(QimmaPrimaryDeep, NavyDeep)
                            )
                        ),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AlQimmaBadge(
                                text = item.subject,
                                containerColor = QimmaGold.copy(0.22f),
                                contentColor = QimmaGold,
                            )
                            AlQimmaBadge(
                                text = if (savedOffline) "محفوظة بدون إنترنت ✓" else "معاينة داخل التطبيق",
                                containerColor = if (savedOffline) StatusSuccessDark.copy(0.25f) else Color.White.copy(0.14f),
                                contentColor = if (savedOffline) StatusSuccessDark else Color.White,
                                icon = if (savedOffline) Icons.Rounded.BookmarkAdded else Icons.AutoMirrored.Rounded.MenuBook,
                            )
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                        Text(
                            text = "إعداد: ${item.teacherName.ifBlank { "فريق القمة" }} • ${item.gradeScopeEnum.labelAr} • ${item.pagesCount} صفحة",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f),
                        )
                    }
                }

                // Booklet main content card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = accentTextColor())
                            Text(
                                text = "ملخص ومحتوى المذكرة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = accentTextColor(),
                            )
                        }
                        Text(
                            text = item.description.ifBlank {
                                "تضم هذه المذكرة القوانين الأساسية، الأفكار المتكررة في الامتحانات، وملاحظات ذهبية لمراجعة سريعة ومنظمة."
                            },
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.65f).sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                // Study checklist strip
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AccentCyan.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = AccentCyan)
                        Text(
                            text = "تُفتح المذكرة داخل التطبيق مع حماية الشاشة، ويمكنك تنزيل نسخة منها للقراءة بدون إنترنت في أي وقت.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // Bottom Action Bar inside Viewer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AlQimmaGradientButton(
                    text = if (savedOffline) "تم الحفظ ✓ (إعادة التنزيل)" else "تنزيل وحفظ داخل التطبيق",
                    icon = if (savedOffline) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                    goldAccent = !savedOffline,
                    onClick = {
                        val result = WatchAndDownloadStore.downloadLibraryItem(context, item)
                        result.onSuccess { msg ->
                            savedOffline = true
                            onNotify(msg)
                        }.onFailure {
                            onNotify("تعذّر التنزيل حالياً — تأكد من الاتصال بالإنترنت")
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                if (onOpenCompanionVideo != null && MediaUrlHelper.extractYouTubeVideoId(item.pdfUrl) != null) {
                    OutlinedButton(
                        onClick = { onOpenCompanionVideo(item.pdfUrl) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 50.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "شاهد الشرح")
                    }
                }
            }
        }
    }
}
