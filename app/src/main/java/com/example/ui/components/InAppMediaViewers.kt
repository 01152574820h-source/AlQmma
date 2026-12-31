package com.example.ui.components

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DataSaverOn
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
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
import com.example.data.DownloadProgress
import com.example.data.Lesson
import com.example.data.LibraryItem
import com.example.data.LocalSocialStore
import com.example.data.MediaUrlHelper
import com.example.data.OfflineMediaManager
import com.example.data.ReelSourceType
import com.example.data.WatchAndDownloadStore
import com.example.ui.screens.subjectBannerRes
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.QimmaPrimaryDeep
import com.example.ui.theme.StatusSuccessDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Displays a real YouTube thumbnail via Coil using ultra-light `mqdefault.jpg` (~12 KB)
 * when Data-Saver is active, falling back instantly to the local subject banner.
 */
@Composable
fun YouTubeThumbnailImage(
    videoUrl: String,
    subject: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    lowData: Boolean = true,
) {
    val thumbUrl = remember(videoUrl, lowData) {
        MediaUrlHelper.extractYouTubeThumbnailUrl(videoUrl, lowData = lowData)
    }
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

private val ALLOWED_YOUTUBE_HOSTS = setOf(
    "youtube.com",
    "www.youtube.com",
    "m.youtube.com",
    "youtube-nocookie.com",
    "www.youtube-nocookie.com",
    "m.youtube-nocookie.com",
    "youtube.googleapis.com",
    "consent.youtube.com",
    "youtu.be",
    "googlevideo.com",
    "ytimg.com",
    "i.ytimg.com",
    "ggpht.com",
    "google.com",
    "www.google.com",
    "gstatic.com",
    "gen-lang-client-0886719948.firebaseapp.com",
)

private fun isAllowedYouTubeHost(url: String): Boolean {
    if (!url.startsWith("https://", ignoreCase = true)) return false
    val host = runCatching { Uri.parse(url).host?.lowercase().orEmpty() }.getOrDefault("")
    return ALLOWED_YOUTUBE_HOSTS.any { host == it || host.endsWith(".$it") }
}

/**
 * Upgraded secure HTTPS-only embedded YouTube player:
 * - Loads a proper HTML iframe wrapper with `baseUrl = "https://www.youtube.com"` so
 *   YouTube always receives a valid Referer/Origin (fixes Error 153 / 150 / 152!).
 * - Removes `; wv` from the WebView user-agent so YouTube mobile player serves streams reliably.
 * - Supports click-to-stream Data-Saver facade (`وضع توفير الباقة`) so scrolling uses ~0 KB!
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppYouTubeWebView(
    rawUrl: String,
    modifier: Modifier = Modifier,
    subject: String = "عام",
    autoplay: Boolean = false,
    loop: Boolean = false,
    mute: Boolean = false,
    lowData: Boolean = true,
    requireTapToStream: Boolean = false,
    startSeconds: Int = 0,
    isPlaying: Boolean = true,
    onFallbackOpenExternal: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val openExternal: () -> Unit = {
        if (onFallbackOpenExternal != null) {
            onFallbackOpenExternal()
        } else if (MediaUrlHelper.isSafeHttpsUrl(rawUrl)) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl))) }
        }
    }

    // 0 = YouTube IFrame Player API, 1 = Direct youtube-nocookie.com iframe fallback
    var playerMode by remember(rawUrl) { mutableIntStateOf(0) }
    var triedAutoFallback by remember(rawUrl) { mutableStateOf(false) }

    val iframeHtml = remember(rawUrl, autoplay, loop, lowData, playerMode, requireTapToStream, startSeconds) {
        val wantAutoplay = autoplay || requireTapToStream
        if (playerMode == 0) {
            MediaUrlHelper.buildYouTubeIframeHtml(
                rawUrl = rawUrl,
                autoplay = wantAutoplay,
                loop = loop,
                mute = mute,
                lowData = lowData,
                startSeconds = startSeconds,
            )
        } else {
            MediaUrlHelper.buildYouTubeDirectEmbedHtml(
                rawUrl = rawUrl,
                autoplay = wantAutoplay,
                loop = loop,
                mute = mute,
                lowData = lowData,
                startSeconds = startSeconds,
            )
        }
    }

    var userTappedPlay by remember(rawUrl, requireTapToStream) { mutableStateOf(!requireTapToStream) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var isLoading by remember(iframeHtml, reloadNonce, userTappedPlay) { mutableStateOf(userTappedPlay) }
    var hasError by remember(iframeHtml, reloadNonce) { mutableStateOf(false) }
    var errorHint by remember(rawUrl, reloadNonce) { mutableStateOf<String?>(null) }
    var fullscreenCustomView by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    // Safety timeout so loading spinner can never stay stuck forever on slow mobile networks
    LaunchedEffect(iframeHtml, reloadNonce, userTappedPlay, isLoading) {
        if (userTappedPlay && isLoading && iframeHtml != null && !hasError) {
            delay(4_500L)
            if (isLoading) isLoading = false
        }
    }

    val exitFullscreen: () -> Unit = {
        runCatching { fullscreenCallback?.onCustomViewHidden() }
        fullscreenCustomView = null
        fullscreenCallback = null
    }

    fullscreenCustomView?.let { fsView ->
        Dialog(
            onDismissRequest = exitFullscreen,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            BackHandler(onBack = exitFullscreen)
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                AndroidView(
                    factory = {
                        (fsView.parent as? ViewGroup)?.removeView(fsView)
                        fsView
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    Box(
        modifier = modifier.background(NavyDeep),
        contentAlignment = Alignment.Center,
    ) {
        // Click-to-stream Data-Saver facade (0 MB downloaded until student taps!)
        if (!userTappedPlay && iframeHtml != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        userTappedPlay = true
                        isLoading = true
                        hasError = false
                    }
                    .testTag("youtube_lite_play_facade"),
                contentAlignment = Alignment.Center,
            ) {
                YouTubeThumbnailImage(
                    videoUrl = rawUrl,
                    subject = subject,
                    contentDescription = "اضغط لتشغيل الفيديو",
                    lowData = true,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NavyDeep.copy(alpha = 0.40f)),
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = QimmaPrimary.copy(alpha = 0.94f),
                        border = BorderStroke(2.dp, QimmaGold.copy(alpha = 0.85f)),
                        shadowElevation = 8.dp,
                        modifier = Modifier.size(66.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "تشغيل",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = NavyDeep.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DataSaverOn,
                                contentDescription = null,
                                tint = AccentEmerald,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "وضع توفير الباقة • اضغط للتشغيل",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            return@Box
        }

        if (iframeHtml == null || hasError) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(QimmaPrimaryDeep.copy(alpha = 0.72f), NavyDeep)))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(42.dp))
                Spacer(Modifier.height(8.dp))
                Text(
                    text = errorHint ?: if (iframeHtml == null) {
                        "هذا المقطع غير متاح للعرض المباشر حالياً"
                    } else {
                        "تعذّر تشغيل البث داخل المشغل — يمكنك تبديل المشغل أو فتحه مباشرة"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (iframeHtml != null) {
                        OutlinedButton(
                            onClick = {
                                hasError = false
                                errorHint = null
                                isLoading = true
                                reloadNonce += 1
                            },
                            border = BorderStroke(1.dp, QimmaElectric),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = QimmaElectric, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إعادة", color = QimmaElectric)
                        }
                        OutlinedButton(
                            onClick = {
                                hasError = false
                                errorHint = null
                                isLoading = true
                                playerMode = if (playerMode == 0) 1 else 0
                                reloadNonce += 1
                            },
                            border = BorderStroke(1.dp, AccentCyan),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("بديل", color = AccentCyan)
                        }
                    }
                    if (rawUrl.isNotBlank() && MediaUrlHelper.isSafeHttpsUrl(rawUrl)) {
                        OutlinedButton(
                            onClick = openExternal,
                            border = BorderStroke(1.dp, QimmaGold),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("فتح", color = QimmaGold)
                        }
                    }
                }
            }
        } else {
            var webViewRef by remember(iframeHtml, reloadNonce) { mutableStateOf<WebView?>(null) }

            DisposableEffect(lifecycleOwner, webViewRef) {
                val obs = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_PAUSE -> runCatching { webViewRef?.onPause() }
                        Lifecycle.Event.ON_RESUME -> runCatching { webViewRef?.onResume() }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }

            DisposableEffect(iframeHtml, reloadNonce) {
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
                            runCatching {
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            }
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                mediaPlaybackRequiresUserGesture = false
                                allowFileAccess = false
                                allowContentAccess = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                cacheMode = WebSettings.LOAD_DEFAULT
                                setSupportZoom(false)
                                builtInZoomControls = false
                                displayZoomControls = false
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                // Strip "; wv" token so embedded HTML5 player works cleanly
                                userAgentString = userAgentString.replace("; wv", "")
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun getDefaultVideoPoster(): Bitmap? =
                                    Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)

                                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                    if (view != null) {
                                        fullscreenCustomView = view
                                        fullscreenCallback = callback
                                    }
                                }

                                override fun onHideCustomView() {
                                    exitFullscreen()
                                }

                                override fun onConsoleMessage(msg: ConsoleMessage?): Boolean {
                                    val text = msg?.message().orEmpty()
                                    if (text.startsWith("ALQIMMA_YT:")) {
                                        val payload = text.removePrefix("ALQIMMA_YT:")
                                        when {
                                            payload == "READY" || payload == "PLAYING" -> {
                                                isLoading = false
                                            }
                                            payload == "TIMEOUT" -> {
                                                isLoading = false
                                            }
                                            payload.startsWith("ERR:") -> {
                                                val code = payload.removePrefix("ERR:")
                                                isLoading = false
                                                if (!triedAutoFallback && playerMode == 0) {
                                                    triedAutoFallback = true
                                                    playerMode = 1
                                                    isLoading = true
                                                    reloadNonce += 1
                                                } else {
                                                    errorHint = when (code) {
                                                        "101", "150", "152", "153" ->
                                                            "مالك الفيديو عطّل التشغيل المضمّن — اضغط «فتح» لمشاهدته مباشرة."
                                                        "2", "100" ->
                                                            "الفيديو غير متاح أو تم حذفه من المصدر."
                                                        else ->
                                                            "تعذّر تشغيل البث الآن — جرّب «بديل» أو «فتح»."
                                                    }
                                                    hasError = true
                                                }
                                            }
                                        }
                                        return true
                                    }
                                    return super.onConsoleMessage(msg)
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    val url = request?.url?.toString().orEmpty()
                                    if (url.isBlank() || url.startsWith("about:")) return false
                                    return !isAllowedYouTubeHost(url)
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (playerMode == 1) isLoading = false
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?,
                                ) {
                                    val failedUrl = request?.url?.toString().orEmpty()
                                    if (request?.isForMainFrame == true &&
                                        !failedUrl.contains("doubleclick") &&
                                        !failedUrl.contains("googlesyndication")
                                    ) {
                                        isLoading = false
                                        if (!triedAutoFallback && playerMode == 0) {
                                            triedAutoFallback = true
                                            playerMode = 1
                                            isLoading = true
                                            reloadNonce += 1
                                        } else {
                                            hasError = true
                                        }
                                    }
                                }
                            }
                            loadDataWithBaseURL(
                                MediaUrlHelper.YOUTUBE_EMBED_ORIGIN,
                                iframeHtml,
                                "text/html",
                                "UTF-8",
                                null,
                            )
                            webViewRef = this
                        }
                    } catch (_: Throwable) {
                        hasError = true
                        isLoading = false
                        View(ctx)
                    }
                },
                update = { view ->
                    val wv = view as? WebView ?: return@AndroidView
                    if (playerMode == 0 && !isLoading && !hasError) {
                        runCatching {
                            wv.evaluateJavascript("if (window.alqimmaSetMuted) window.alqimmaSetMuted(${if (mute) "true" else "false"});", null)
                            wv.evaluateJavascript("if (window.alqimmaSetPlaying) window.alqimmaSetPlaying(${if (isPlaying) "true" else "false"});", null)
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NavyDeep.copy(alpha = 0.68f)),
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
                            text = if (playerMode == 1) "جاري التشغيل بالمشغل البديل..." else if (lowData) "جاري التشغيل بجودة موفّرة للنت..." else "جاري تجهيز المقطع...",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }
                }
            }
        }
    }
}

private val ALLOWED_REEL_HOSTS = setOf(
    "tiktok.com",
    "www.tiktok.com",
    "m.tiktok.com",
    "vm.tiktok.com",
    "tiktokcdn.com",
    "tiktokcdn-us.com",
    "ttwstatic.com",
    "byteoversea.com",
    "ibyteimg.com",
)

private fun isAllowedReelEmbedHost(url: String): Boolean {
    if (!url.startsWith("https://", ignoreCase = true)) return false
    val host = runCatching { Uri.parse(url).host?.lowercase().orEmpty() }.getOrDefault("")
    return ALLOWED_REEL_HOSTS.any { host == it || host.endsWith(".$it") }
}

/**
 * Neutral embedded player for official TikTok embed v2 URLs with strict HTTPS host allowlist
 * and a Data-Saver tap-to-stream facade. Does not alter or obscure provider player chrome.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppTikTokWebView(
    rawUrl: String,
    modifier: Modifier = Modifier,
    subject: String = "عام",
    autoplay: Boolean = false,
    loop: Boolean = true,
    requireTapToStream: Boolean = false,
) {
    val iframeHtml = remember(rawUrl, autoplay, loop) {
        MediaUrlHelper.buildTikTokIframeHtml(
            rawUrl = rawUrl,
            autoplay = autoplay || requireTapToStream,
            loop = loop,
        )
    }
    var userTappedPlay by remember(rawUrl, requireTapToStream) { mutableStateOf(!requireTapToStream) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var isLoading by remember(iframeHtml, reloadNonce, userTappedPlay) { mutableStateOf(userTappedPlay) }
    var hasError by remember(iframeHtml, reloadNonce) { mutableStateOf(false) }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var fullscreenCustomView by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    LaunchedEffect(iframeHtml, reloadNonce, userTappedPlay, isLoading) {
        if (userTappedPlay && isLoading && iframeHtml != null && !hasError) {
            delay(4_500L)
            if (isLoading) isLoading = false
        }
    }

    val exitFullscreen: () -> Unit = {
        runCatching { fullscreenCallback?.onCustomViewHidden() }
        fullscreenCustomView = null
        fullscreenCallback = null
    }

    fullscreenCustomView?.let { fsView ->
        Dialog(
            onDismissRequest = exitFullscreen,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            BackHandler(onBack = exitFullscreen)
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                AndroidView(
                    factory = {
                        (fsView.parent as? ViewGroup)?.removeView(fsView)
                        fsView
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    Box(
        modifier = modifier.background(NavyDeep),
        contentAlignment = Alignment.Center,
    ) {
        if (!userTappedPlay && iframeHtml != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        userTappedPlay = true
                        isLoading = true
                        hasError = false
                    }
                    .testTag("reel_lite_play_facade"),
                contentAlignment = Alignment.Center,
            ) {
                AlQimmaDrawableImage(
                    resId = remember(subject) { subjectBannerRes(subject) },
                    contentDescription = "اضغط لتشغيل المقطع",
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NavyDeep.copy(alpha = 0.48f)),
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = QimmaPrimary.copy(alpha = 0.94f),
                        border = BorderStroke(2.dp, QimmaGold.copy(alpha = 0.85f)),
                        shadowElevation = 8.dp,
                        modifier = Modifier.size(66.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "تشغيل المقطع",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = NavyDeep.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Rounded.DataSaverOn, contentDescription = null, tint = AccentEmerald, modifier = Modifier.size(14.dp))
                            Text(
                                text = "وضع توفير الباقة • اضغط للتشغيل",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            return@Box
        }

        if (iframeHtml == null || hasError) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(QimmaPrimaryDeep.copy(alpha = 0.55f), NavyDeep)))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "تعذّر تشغيل هذا المقطع الآن — تحقق من الإنترنت وأعد المحاولة",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (iframeHtml != null) {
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
                            Text("إعادة", color = QimmaElectric)
                        }
                    }
                    if (MediaUrlHelper.isSafeHttpsUrl(rawUrl)) {
                        OutlinedButton(
                            onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl))) }
                            },
                            border = BorderStroke(1.dp, QimmaGold),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("فتح", color = QimmaGold)
                        }
                    }
                }
            }
        } else {
            var webViewRef by remember(iframeHtml, reloadNonce) { mutableStateOf<WebView?>(null) }

            DisposableEffect(lifecycleOwner, webViewRef) {
                val obs = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_PAUSE -> runCatching { webViewRef?.onPause() }
                        Lifecycle.Event.ON_RESUME -> runCatching { webViewRef?.onResume() }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }

            DisposableEffect(iframeHtml, reloadNonce) {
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
                            runCatching {
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            }
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                mediaPlaybackRequiresUserGesture = false
                                allowFileAccess = false
                                allowContentAccess = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                cacheMode = WebSettings.LOAD_DEFAULT
                                setSupportZoom(false)
                                builtInZoomControls = false
                                displayZoomControls = false
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                userAgentString = userAgentString.replace("; wv", "")
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun getDefaultVideoPoster(): Bitmap? =
                                    Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)

                                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                    if (view != null) {
                                        fullscreenCustomView = view
                                        fullscreenCallback = callback
                                    }
                                }

                                override fun onHideCustomView() {
                                    exitFullscreen()
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    val url = request?.url?.toString().orEmpty()
                                    if (url.isBlank() || url.startsWith("about:")) return false
                                    return !isAllowedReelEmbedHost(url)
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
                            loadDataWithBaseURL(
                                "https://www.tiktok.com",
                                iframeHtml,
                                "text/html",
                                "UTF-8",
                                null,
                            )
                            webViewRef = this
                        }
                    } catch (_: Throwable) {
                        hasError = true
                        isLoading = false
                        View(ctx)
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
                    CircularProgressIndicator(
                        color = QimmaElectric,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
        }
    }
}

/**
 * Unified seamless player for "ريلز القمة" that supports direct HTTPS videos,
 * short-form vertical embeds, and standard embedded clips behind one clean interface
 * without displaying third-party source branding in our app chrome.
 */
@Composable
fun UnifiedShortPlayer(
    rawUrl: String,
    subject: String,
    modifier: Modifier = Modifier,
    autoplay: Boolean = false,
    loop: Boolean = true,
    lowData: Boolean = true,
    requireTapToStream: Boolean = false,
    isPlaying: Boolean = true,
    isMuted: Boolean = false,
) {
    val source = remember(rawUrl) { MediaUrlHelper.detectReelSource(rawUrl) }
    when (source) {
        ReelSourceType.DIRECT_VIDEO -> {
            val lifecycleOwner = LocalLifecycleOwner.current
            Box(modifier = modifier.background(Color.Black), contentAlignment = Alignment.Center) {
                var started by remember(rawUrl, requireTapToStream) { mutableStateOf(!requireTapToStream) }
                var isBuffering by remember(rawUrl, started) { mutableStateOf(started) }
                var videoError by remember(rawUrl) { mutableStateOf(false) }
                var retryCount by remember(rawUrl) { mutableIntStateOf(0) }
                var videoViewRef by remember(rawUrl, retryCount) { mutableStateOf<VideoView?>(null) }

                DisposableEffect(lifecycleOwner, videoViewRef) {
                    val obs = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_PAUSE -> runCatching { videoViewRef?.pause() }
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(obs)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
                }

                if (!started) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                videoError = false
                                isBuffering = true
                                started = true
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        AlQimmaDrawableImage(
                            resId = remember(subject) { subjectBannerRes(subject) },
                            contentDescription = "اضغط لتشغيل المقطع",
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(Modifier.fillMaxSize().background(NavyDeep.copy(alpha = 0.45f)))
                        Surface(
                            shape = CircleShape,
                            color = QimmaPrimary.copy(alpha = 0.94f),
                            border = BorderStroke(2.dp, QimmaGold.copy(alpha = 0.85f)),
                            modifier = Modifier.size(66.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "تشغيل", tint = Color.White, modifier = Modifier.size(38.dp))
                            }
                        }
                    }
                } else if (videoError) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(QimmaPrimaryDeep.copy(alpha = 0.65f), NavyDeep)))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(42.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("تعذّر تشغيل ملف الفيديو المباشر حالياً", color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                videoError = false
                                isBuffering = true
                                retryCount += 1
                            },
                            border = BorderStroke(1.dp, QimmaElectric),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = QimmaElectric, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("إعادة المحاولة", color = QimmaElectric)
                        }
                    }
                } else {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                val mc = MediaController(ctx)
                                mc.setAnchorView(this)
                                setMediaController(mc)
                                setVideoURI(Uri.parse(rawUrl.trim()))
                                setOnPreparedListener { mp ->
                                    isBuffering = false
                                    mp.isLooping = loop
                                    val vol = if (isMuted) 0f else 1f
                                    mp.setVolume(vol, vol)
                                    if (isPlaying) start() else pause()
                                }
                                setOnErrorListener { _, _, _ ->
                                    isBuffering = false
                                    videoError = true
                                    true
                                }
                                videoViewRef = this
                            }
                        },
                        update = { vv ->
                            runCatching {
                                if (isPlaying && !vv.isPlaying) vv.start()
                                else if (!isPlaying && vv.isPlaying) vv.pause()
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (isBuffering) {
                        CircularProgressIndicator(color = QimmaElectric, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
                    }
                }
            }
        }
        ReelSourceType.TIKTOK -> {
            InAppTikTokWebView(
                rawUrl = rawUrl,
                subject = subject,
                autoplay = autoplay,
                loop = loop,
                requireTapToStream = requireTapToStream,
                modifier = modifier,
            )
        }
        ReelSourceType.YOUTUBE -> {
            InAppYouTubeWebView(
                rawUrl = rawUrl,
                subject = subject,
                autoplay = autoplay,
                loop = loop,
                mute = isMuted,
                isPlaying = isPlaying,
                lowData = lowData,
                requireTapToStream = requireTapToStream,
                modifier = modifier,
            )
        }
        ReelSourceType.UNSUPPORTED -> {
            Box(
                modifier = modifier.background(Brush.verticalGradient(listOf(QimmaPrimaryDeep.copy(alpha = 0.45f), NavyDeep))),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = QimmaGold.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.55f)),
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(30.dp))
                        }
                    }
                    Text(
                        text = "بطاقة فكرة سريعة من القمة",
                        style = MaterialTheme.typography.titleSmall,
                        color = QimmaGold,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "اقرأ الخلاصة بالأسفل أو احفظها للمراجعة قبل الامتحان",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * Native offline MP4 VideoView player for lessons downloaded privately inside `filesDir/offline_videos/`.
 */
@Composable
private fun InAppOfflineVideoPlayer(
    file: File,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    val mc = MediaController(ctx)
                    mc.setAnchorView(this)
                    setMediaController(mc)
                    setVideoURI(Uri.fromFile(file))
                    setOnPreparedListener { mp ->
                        mp.isLooping = false
                        start()
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        Surface(
            shape = RoundedCornerShape(100.dp),
            color = AccentEmerald.copy(alpha = 0.88f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = NavyDeep, modifier = Modifier.size(14.dp))
                Text("يعمل أوفلاين من التطبيق", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
            }
        }
    }
}

/**
 * Full-screen in-app lesson video player with:
 * - Fixed YouTube iframe embedding + Data-Saver Lite mode toggle
 * - Private in-app offline MP4 player when downloaded
 * - Policy-compliant "Save inside App" button (real MP4 for direct URLs, full offline study pack for YouTube)
 * - Live watch timer (+25 XP), Notes, Quick Quiz (+15 XP), Queue, and Comments.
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
    val scope = rememberCoroutineScope()

    var dataSaverEnabled by remember { mutableStateOf(OfflineMediaManager.isDataSaverEnabled(context)) }
    var hasOfflineVideo by remember(lesson.id) { mutableStateOf(OfflineMediaManager.hasCachedVideo(context, lesson.id)) }
    var cachedVideoSize by remember(lesson.id) { mutableLongStateOf(OfflineMediaManager.cachedVideoSizeBytes(context, lesson.id)) }
    var isSavedOfflinePack by remember(lesson.id) { mutableStateOf(OfflineMediaManager.isLessonSavedOffline(context, lesson.id)) }
    var downloadProgress by remember(lesson.id) { mutableFloatStateOf(-1f) }
    var videoDlDetail by remember(lesson.id) { mutableStateOf<DownloadProgress?>(null) }
    var offlineStatusMsg by remember(lesson.id) { mutableStateOf<String?>(null) }

    val savedResumeSec = remember(lesson.id, accountKey) {
        WatchAndDownloadStore.getLessonPlaybackPosition(context, lesson.id, accountKey)
    }
    var sessionWatchedSec by remember(lesson.id) {
        mutableLongStateOf(WatchAndDownloadStore.getLessonWatchedSeconds(context, lesson.id, accountKey))
    }
    var isWatched by remember(lesson.id) {
        mutableStateOf(WatchAndDownloadStore.isLessonWatched(context, lesson.id, accountKey))
    }
    var showAutoAwardBanner by remember(lesson.id) { mutableStateOf(false) }
    var activeTab by remember(lesson.id) { mutableIntStateOf(0) }
    var showCommentsSheet by remember { mutableStateOf(false) }
    var isBookmarked by remember(lesson.id) {
        val saved = runCatching {
            context.getSharedPreferences("alqimma_video_prefs", android.content.Context.MODE_PRIVATE)
                .getStringSet("bookmarked_lessons", emptySet()).orEmpty()
        }.getOrDefault(emptySet())
        mutableStateOf(lesson.id in saved)
    }
    val commentTargetId = "lesson_${lesson.id}"
    var commentCount by remember(commentTargetId) {
        mutableIntStateOf(LocalSocialStore.commentCount(context, commentTargetId))
    }

    LaunchedEffect(lesson.id, accountKey) {
        var tickCounter = 0L
        while (true) {
            delay(1000L)
            tickCounter += 1L
            val newlyCompleted = WatchAndDownloadStore.recordWatchTick(
                context = context,
                lessonId = lesson.id,
                deltaSeconds = 1L,
                accountKey = accountKey,
            )
            sessionWatchedSec += 1L
            if (tickCounter % 3L == 0L) {
                WatchAndDownloadStore.saveLessonPlaybackPosition(
                    context = context,
                    lessonId = lesson.id,
                    positionSec = sessionWatchedSec,
                    accountKey = accountKey,
                )
            }
            if (newlyCompleted) {
                isWatched = true
                showAutoAwardBanner = true
                onMarkLessonDone(lesson)
            }
        }
    }

    DisposableEffect(lesson.id, accountKey) {
        onDispose {
            WatchAndDownloadStore.saveLessonPlaybackPosition(
                context = context,
                lessonId = lesson.id,
                positionSec = sessionWatchedSec,
                accountKey = accountKey,
            )
        }
    }

    val autoProgress by animateFloatAsState(
        targetValue = (sessionWatchedSec.toFloat() / WatchAndDownloadStore.AUTO_WATCH_THRESHOLD_SEC.toFloat()).coerceIn(0f, 1f),
        label = "watch_auto_progress",
    )

    val formattedTime = remember(sessionWatchedSec) {
        "%02d:%02d".format(sessionWatchedSec / 60L, sessionWatchedSec % 60L)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Slim sticky top bar with Data-Saver toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavyDeep)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("video_player_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع للدروس", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(lesson.subject, style = MaterialTheme.typography.labelSmall, color = QimmaGold, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(lesson.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            // Low-data toggle button
            IconButton(
                onClick = {
                    val next = !dataSaverEnabled
                    dataSaverEnabled = next
                    OfflineMediaManager.setDataSaverEnabled(context, next)
                    offlineStatusMsg = if (next) "تم تفعيل وضع توفير الباقة ✓" else "تم تفعيل الجودة العادية"
                },
                modifier = Modifier.testTag("video_data_saver_toggle"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DataSaverOn,
                    contentDescription = "تبديل وضع توفير الباقة",
                    tint = if (dataSaverEnabled) AccentEmerald else Color.White.copy(alpha = 0.5f),
                )
            }
            if (lesson.videoUrl.isNotBlank() && MediaUrlHelper.isSafeHttpsUrl(lesson.videoUrl)) {
                TextButton(
                    onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(lesson.videoUrl))) }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "فتح الرابط", tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("خارجي", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                }
            }
        }

        // Player: Offline private MP4 first if cached, otherwise fixed YouTube iframe player!
        val playerMod = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .testTag("in_app_youtube_player")

        if (hasOfflineVideo) {
            InAppOfflineVideoPlayer(
                file = remember(lesson.id) { OfflineMediaManager.cachedVideoFile(context, lesson.id) },
                modifier = playerMod,
            )
        } else {
            InAppYouTubeWebView(
                rawUrl = lesson.videoUrl,
                subject = lesson.subject,
                autoplay = false,
                lowData = dataSaverEnabled,
                requireTapToStream = dataSaverEnabled,
                startSeconds = if (savedResumeSec >= 5L) savedResumeSec.toInt() else 0,
                onFallbackOpenExternal = {
                    if (MediaUrlHelper.isSafeHttpsUrl(lesson.videoUrl)) {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(lesson.videoUrl))) }
                    }
                },
                modifier = playerMod,
            )
        }

        // Live Watch Tracker + Offline Save Strip
        Surface(
            color = if (isWatched) StatusSuccessDark.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                LinearProgressIndicator(
                    progress = { if (downloadProgress >= 0f) downloadProgress else autoProgress },
                    color = if (downloadProgress >= 0f) AccentCyan else if (isWatched) StatusSuccessDark else QimmaGold,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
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
                                text = if (isWatched) "تم تسجيل المشاهدة ✓" else "جاري تسجيل المشاهدة...",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isWatched) StatusSuccessDark else MaterialTheme.colorScheme.onSurface,
                            )
                            val currentVideoDl = videoDlDetail
                            Text(
                                text = when {
                                    currentVideoDl != null -> OfflineMediaManager.formatDownloadStatus(currentVideoDl)
                                    hasOfflineVideo && cachedVideoSize > 0L -> "محمّل أوفلاين (${OfflineMediaManager.formatBytes(cachedVideoSize)}) • مشاهدة: $formattedTime"
                                    else -> "المشاهدة: $formattedTime • ${if (dataSaverEnabled) "توفير نت مفعّل" else "جودة عادية"}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (currentVideoDl != null) QimmaGold else if (hasOfflineVideo) StatusSuccessDark else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (currentVideoDl != null || hasOfflineVideo) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (OfflineMediaManager.isDirectVideoUrl(lesson.videoUrl)) {
                                    downloadProgress = 0.04f
                                    videoDlDetail = DownloadProgress(progress = 0.04f)
                                    offlineStatusMsg = "جاري تنزيل الفيديو داخل التطبيق للعمل أوفلاين..."
                                    scope.launch {
                                        OfflineMediaManager.downloadDirectVideoToApp(
                                            context = context,
                                            lesson = lesson,
                                            onProgressDetail = { dp ->
                                                downloadProgress = dp.progress
                                                videoDlDetail = dp
                                            },
                                        ).onSuccess { file ->
                                            hasOfflineVideo = true
                                            cachedVideoSize = file.length()
                                            isSavedOfflinePack = true
                                            downloadProgress = -1f
                                            videoDlDetail = null
                                            offlineStatusMsg = "تم تنزيل الفيديو (${OfflineMediaManager.formatBytes(file.length())}) • متاح أوفلاين بدون نت ✓"
                                        }.onFailure { err ->
                                            downloadProgress = -1f
                                            videoDlDetail = null
                                            offlineStatusMsg = err.message ?: "تعذّر التنزيل"
                                        }
                                    }
                                } else {
                                    OfflineMediaManager.saveOfflineLessonPack(context, lesson, hasLocalVideo = false)
                                    isSavedOfflinePack = true
                                    offlineStatusMsg = "تم حفظ الملخص والدرس في «المحفوظات أوفلاين» جوه التطبيق ✓ (ملاحظة: YouTube لا يسمح بتنزيل بث الفيديو مباشرة)."
                                }
                            },
                            modifier = Modifier.testTag("video_save_offline_button"),
                        ) {
                            Icon(
                                imageVector = if (hasOfflineVideo || isSavedOfflinePack) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                contentDescription = "حفظ أوفلاين داخل التطبيق",
                                tint = if (hasOfflineVideo || isSavedOfflinePack) StatusSuccessDark else QimmaGold,
                            )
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
                                modifier = Modifier.heightIn(min = 48.dp).testTag("video_mark_done_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                    Text("إتمام", style = MaterialTheme.typography.labelSmall, color = accentTextColor(), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = offlineStatusMsg != null, enter = fadeIn(), exit = fadeOut()) {
            Surface(
                color = AccentCyan.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.45f)),
            ) {
                Text(
                    text = offlineStatusMsg.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        AnimatedVisibility(visible = showAutoAwardBanner, enter = fadeIn(), exit = fadeOut()) {
            Surface(
                color = QimmaGold.copy(alpha = 0.18f),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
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

        androidx.compose.foundation.lazy.LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(vertical = 8.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val tabItems = listOf(
                "الوصف والملخص",
                "ملاحظاتي",
                "اختبار سريع",
                "التالية (${queueLessons.size})",
                "التعليقات ($commentCount)",
            )
            itemsIndexed(tabItems) { idx, title ->
                val selected = activeTab == idx
                Surface(
                    onClick = { activeTab = idx },
                    shape = RoundedCornerShape(100.dp),
                    color = if (selected) QimmaPrimary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("video_tab_$idx"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 18.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        when (activeTab) {
            0 -> {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AlQimmaBadge(text = lesson.subject)
                        AlQimmaBadge(text = lesson.gradeEnum.labelAr, containerColor = QimmaGold.copy(alpha = 0.16f), contentColor = QimmaGold)
                        AlQimmaBadge(
                            text = "${lesson.durationMinutes} د",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            icon = Icons.Rounded.Schedule,
                        )
                    }
                    Text(lesson.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(CircleShape).background(QimmaPrimary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(lesson.teacherName.firstOrNull()?.toString() ?: "أ", style = MaterialTheme.typography.titleMedium, color = accentTextColor(), fontWeight = FontWeight.ExtraBold)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lesson.teacherName.ifBlank { "معلم منصة القمة" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(lesson.unitName.ifBlank { "منهج معتمد • شرح مبسط ومراجعة" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (lesson.summary.isNotBlank()) {
                        AlQimmaCard {
                            Text("أهم أفكار ونقاط الدرس", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accentTextColor())
                            Spacer(Modifier.height(6.dp))
                            Text(lesson.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    // Bold Royal Blue Bookmark button matching Screenshot #1
                    Surface(
                        onClick = {
                            val prefs = context.getSharedPreferences("alqimma_video_prefs", android.content.Context.MODE_PRIVATE)
                            val current = prefs.getStringSet("bookmarked_lessons", emptySet())?.toMutableSet() ?: mutableSetOf()
                            val nowSaved = if (lesson.id in current) {
                                current.remove(lesson.id)
                                false
                            } else {
                                current.add(lesson.id)
                                true
                            }
                            prefs.edit().putStringSet("bookmarked_lessons", current).apply()
                            isBookmarked = nowSaved
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isBookmarked) QimmaGold else QimmaPrimary,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("video_player_bookmark_button"),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                                tint = if (isBookmarked) NavyDeep else Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isBookmarked) "محفوظ في المفضلة ✓" else "إضافة إلى المفضلة",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isBookmarked) NavyDeep else Color.White,
                            )
                        }
                    }
                    if (lesson.pdfUrl.isNotBlank() && MediaUrlHelper.isSafeHttpsUrl(lesson.pdfUrl)) {
                        AlQimmaGradientButton(
                            text = "فتح ملزمة الدرس المرفقة",
                            icon = Icons.Rounded.PictureAsPdf,
                            goldAccent = true,
                            onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(lesson.pdfUrl))) } },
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
                val others = remember(queueLessons, lesson.id) { queueLessons.filter { it.id != lesson.id } }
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
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.width(108.dp).aspectRatio(16f / 10f).clip(RoundedCornerShape(10.dp))) {
                                        YouTubeThumbnailImage(
                                            videoUrl = next.videoUrl,
                                            subject = next.subject,
                                            contentDescription = next.title,
                                            lowData = dataSaverEnabled,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Box(modifier = Modifier.align(Alignment.Center).size(30.dp).clip(CircleShape).background(NavyDeep.copy(alpha = 0.72f)), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(next.subject, style = MaterialTheme.typography.labelSmall, color = accentTextColor(), fontWeight = FontWeight.Bold)
                                            if (nextWatched) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = "تمت المشاهدة", tint = StatusSuccessDark, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                        Text(next.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text("${next.teacherName} • ${next.durationMinutes} د", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            4 -> {
                Column(
                    modifier = Modifier.weight(1f).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AlQimmaCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, tint = accentTextColor())
                            Column(modifier = Modifier.weight(1f)) {
                                Text("مناقشات الطلاب على هذا الدرس", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("اسأل أو شارك ملخصك مع زملائك في الدفعة ($commentCount تعليق)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
 * Native Android `PdfRenderer` multi-page viewer — works 100% offline inside the app
 * with ZERO WebView failures and ZERO Google Docs rate limits!
 */
@Composable
private fun NativePdfPagesViewer(
    pdfFile: File,
    zoomScale: Float,
    modifier: Modifier = Modifier,
) {
    var pages by remember(pdfFile.absolutePath) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var renderError by remember(pdfFile.absolutePath) { mutableStateOf<String?>(null) }

    LaunchedEffect(pdfFile.absolutePath) {
        withContext(Dispatchers.IO) {
            runCatching {
                val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                pfd.use { fd ->
                    val renderer = PdfRenderer(fd)
                    renderer.use { r ->
                        val maxPages = r.pageCount.coerceAtMost(40)
                        val rendered = buildList {
                            for (i in 0 until maxPages) {
                                r.openPage(i).use { page ->
                                    val targetWidth = 1080
                                    val targetHeight = (page.height.toFloat() / page.width.toFloat() * targetWidth)
                                        .toInt().coerceIn(400, 2200)
                                    val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                                    bmp.eraseColor(android.graphics.Color.WHITE)
                                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    add(bmp)
                                }
                            }
                        }
                        pages = rendered
                    }
                }
            }.onFailure { err ->
                renderError = err.localizedMessage ?: "تعذّر عرض صفحات ملف PDF."
            }
        }
    }

    if (renderError != null) {
        Box(modifier = modifier.padding(20.dp), contentAlignment = Alignment.Center) {
            AlQimmaEmptyState(
                title = "تعذّر فتح ملف PDF",
                message = renderError.orEmpty(),
                icon = Icons.Rounded.PictureAsPdf,
            )
        }
    } else if (pages.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(color = QimmaPrimary)
                Text("جاري تجهيز صفحات PDF للقراءة بدون إنترنت...", style = MaterialTheme.typography.bodySmall)
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(pages) { index, bmp ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(zoomScale.coerceIn(0.85f, 1.5f)),
                ) {
                    Column {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "صفحة ${index + 1}",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NavyDeep.copy(alpha = 0.08f))
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "صفحة ${index + 1} من ${pages.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.DarkGray,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen in-app PDF & Digital Study Booklet Viewer:
 * - FLAG_SECURE screenshot protection
 * - TRUE native `PdfRenderer` for direct HTTPS `.pdf` & Google Drive links (cached privately offline!)
 * - Rich structured multi-section study cards for bundled digital notes (with A-/A+ zoom)
 */
@Composable
fun InAppPdfViewerScreen(
    item: LibraryItem,
    onBack: () -> Unit,
    onNotify: (String) -> Unit = {},
    onOpenCompanionVideo: ((String) -> Unit)? = null,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }

    val canDownloadRealPdf = remember(item.pdfUrl) { OfflineMediaManager.resolveDirectPdfDownloadUrl(item.pdfUrl) != null }
    val embedPreviewUrl = remember(item.pdfUrl) { OfflineMediaManager.resolvePdfEmbedPreviewUrl(item.pdfUrl) }
    var cachedPdfFile by remember(item.id) {
        mutableStateOf(
            if (OfflineMediaManager.hasCachedPdf(context, item.id)) OfflineMediaManager.cachedPdfFile(context, item.id) else null
        )
    }
    var pdfDownloading by remember(item.id) { mutableStateOf(false) }
    var pdfProgress by remember(item.id) { mutableFloatStateOf(0f) }
    var pdfDlDetail by remember(item.id) { mutableStateOf<DownloadProgress?>(null) }
    var pdfError by remember(item.id) { mutableStateOf<String?>(null) }
    // 0 = Real PDF (Native if cached, else WebView Embed), 1 = Structured Digital Booklet
    var viewMode by remember(item.id) { mutableIntStateOf(0) }
    var retryNonce by remember(item.id) { mutableIntStateOf(0) }

    var savedOffline by remember(item.id) {
        mutableStateOf(cachedPdfFile != null || WatchAndDownloadStore.isLibrarySavedOffline(context, item.id))
    }
    var fontSizeSp by remember { mutableIntStateOf(16) }
    var pdfZoom by remember { mutableFloatStateOf(1f) }

    // Auto-download real PDF into private app cache on open for instant native rendering
    LaunchedEffect(item.id, item.pdfUrl, retryNonce) {
        if (canDownloadRealPdf && cachedPdfFile == null && !pdfDownloading) {
            pdfDownloading = true
            pdfError = null
            pdfDlDetail = DownloadProgress(progress = 0.04f)
            OfflineMediaManager.downloadPdfToAppCache(
                context = context,
                itemId = item.id,
                rawUrl = item.pdfUrl,
                onProgressDetail = { dp ->
                    pdfProgress = dp.progress
                    pdfDlDetail = dp
                },
            ).onSuccess { file ->
                cachedPdfFile = file
                savedOffline = true
                pdfDownloading = false
                pdfDlDetail = null
            }.onFailure { err ->
                pdfDownloading = false
                pdfDlDetail = null
                pdfError = err.message ?: "تعذّر التحميل المباشر — يمكنك المعاينة الفورية بالداخل"
            }
        }
    }

    // Parse structured sections marked with 【...】 for beautiful card-by-card booklet reading
    val sections = remember(item.description) {
        val text = item.description.ifBlank {
            "【ملخص المذكرة】\nتضم هذه المذكرة القوانين الأساسية، الأفكار المتكررة في الامتحانات، وملاحظات ذهبية لمراجعة سريعة ومنظمة."
        }
        val regex = Regex("【([^】]+)】")
        val matches = regex.findAll(text).toList()
        if (matches.isEmpty()) {
            listOf("ملخص ومحتوى المذكرة" to text)
        } else {
            matches.mapIndexed { idx, match ->
                val heading = match.groupValues[1].trim()
                val start = match.range.last + 1
                val end = matches.getOrNull(idx + 1)?.range?.first ?: text.length
                val body = text.substring(start, end).trim()
                heading to body
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Sleek NavyDeep Top Viewer Bar
        Surface(color = NavyDeep, tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pdf_viewer_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع للمكتبة", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(
                                Icons.Rounded.Security,
                                contentDescription = null,
                                tint = if (cachedPdfFile != null) AccentEmerald else QimmaGold,
                                modifier = Modifier.size(12.dp),
                            )
                            val cachedSizeLabel = cachedPdfFile?.let { OfflineMediaManager.formatBytes(it.length()) }
                            Text(
                                text = when {
                                    cachedSizeLabel != null -> "${item.subject} • $cachedSizeLabel • أوفلاين ✓"
                                    else -> "${item.subject} • ${item.pagesCount} صفحة • محمي"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (cachedSizeLabel != null) AccentEmerald else Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (cachedPdfFile != null && viewMode == 0) {
                    IconButton(onClick = { pdfZoom = (pdfZoom - 0.1f).coerceAtLeast(0.85f) }) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "تصغير", tint = Color.White)
                    }
                    IconButton(onClick = { pdfZoom = (pdfZoom + 0.1f).coerceAtMost(1.45f) }) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "تكبير", tint = Color.White)
                    }
                } else {
                    IconButton(onClick = { fontSizeSp = (fontSizeSp - 2).coerceAtLeast(13) }, modifier = Modifier.testTag("pdf_font_decrease")) {
                        Icon(Icons.Rounded.TextDecrease, contentDescription = "تصغير الخط", tint = Color.White)
                    }
                    IconButton(onClick = { fontSizeSp = (fontSizeSp + 2).coerceAtMost(24) }, modifier = Modifier.testTag("pdf_font_increase")) {
                        Icon(Icons.Rounded.TextIncrease, contentDescription = "تكبير الخط", tint = Color.White)
                    }
                }
            }
        }

        // Segmented pill switch when a real PDF URL exists so students can toggle Preview vs Summary
        if (canDownloadRealPdf || embedPreviewUrl != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("معاينة ملف PDF", "الملخص الرقمي").forEachIndexed { idx, label ->
                    val selected = viewMode == idx
                    Surface(
                        onClick = { viewMode = idx },
                        shape = RoundedCornerShape(100.dp),
                        color = if (selected) QimmaPrimary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (selected) QimmaElectric.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pdf_mode_tab_$idx"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        val activeCachedPdf = cachedPdfFile
        if (viewMode == 0 && activeCachedPdf != null) {
            NativePdfPagesViewer(
                pdfFile = activeCachedPdf,
                zoomScale = pdfZoom,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        } else if (viewMode == 0 && pdfDownloading) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.4f)),
                    modifier = Modifier.padding(24.dp).fillMaxWidth(0.88f),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp),
                    ) {
                        CircularProgressIndicator(color = QimmaGold, strokeWidth = 3.dp)
                        Text("جاري تنزيل ملف PDF للعمل أوفلاين...", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        LinearProgressIndicator(
                            progress = { (pdfDlDetail?.progress ?: pdfProgress).coerceIn(0.05f, 1f) },
                            color = QimmaGold,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(100.dp)),
                        )
                        val detailText = pdfDlDetail?.let { OfflineMediaManager.formatDownloadStatus(it) }
                            ?: "${(pdfProgress * 100).toInt()}%"
                        Text(
                            text = detailText,
                            style = MaterialTheme.typography.labelMedium,
                            color = QimmaGold,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "بعد انتهاء التحميل سيُفتح فوراً بدون إنترنت في أي وقت ✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else if (viewMode == 0 && embedPreviewUrl != null) {
            // Live in-app WebView PDF preview fallback for Google Drive / large Admin-added PDFs!
            Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                InAppPdfEmbedWebView(
                    previewUrl = embedPreviewUrl,
                    onRetryDirectDownload = { retryNonce += 1 },
                    onSwitchToSummary = { viewMode = 1 },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        } else {
            // Crisp structured multi-section Digital Study Booklet Reader (instant, zero data, offline!)
            val coverPreviewUrl = remember(item.coverImageUrl) {
                OfflineMediaManager.resolveCoverImageUrl(item.coverImageUrl)
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(QimmaPrimaryDeep, NavyDeep))),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (coverPreviewUrl != null) {
                                AsyncImage(
                                    model = coverPreviewUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(74.dp)
                                        .height(102.dp)
                                        .clip(RoundedCornerShape(14.dp)),
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AlQimmaBadge(text = item.subject, containerColor = QimmaGold.copy(0.22f), contentColor = QimmaGold)
                                    AlQimmaBadge(
                                        text = if (savedOffline) "محفوظة أوفلاين ✓" else "مذكرة PDF",
                                        containerColor = if (savedOffline) StatusSuccessDark.copy(0.25f) else Color.White.copy(0.14f),
                                        contentColor = if (savedOffline) StatusSuccessDark else Color.White,
                                        icon = if (savedOffline) Icons.Rounded.BookmarkAdded else Icons.AutoMirrored.Rounded.MenuBook,
                                    )
                                }
                                Text(item.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                Text(
                                    text = "إعداد: ${item.teacherName.ifBlank { "فريق القمة" }} • ${item.gradeScopeEnum.labelAr} • ${item.pagesCount} صفحة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.82f),
                                )
                                if (pdfError != null) {
                                    Text(
                                        text = "تنبيه: $pdfError",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QimmaGold,
                                    )
                                }
                            }
                        }
                    }
                }

                itemsIndexed(sections) { idx, (heading, body) ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, (if (idx % 2 == 0) QimmaPrimary else QimmaGold).copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier.size(28.dp).clip(CircleShape).background(QimmaGold.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = QimmaGold, fontWeight = FontWeight.ExtraBold)
                                }
                                Text(heading, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = accentTextColor())
                            }
                            Text(
                                text = body,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.7f).sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AccentCyan.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.32f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = AccentCyan)
                            Text(
                                text = "تُفتح المذكرة داخل التطبيق بصفر استهلاك تقريباً وحماية كاملة للشاشة، وتبقى متاحة أوفلاين بعد الحفظ.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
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
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val footerCachedPdf = cachedPdfFile
                AlQimmaGradientButton(
                    text = when {
                        pdfDownloading -> pdfDlDetail?.let { "جاري التنزيل ${OfflineMediaManager.formatDownloadStatus(it)}" } ?: "جاري التنزيل..."
                        footerCachedPdf != null -> "متاح أوفلاين (${OfflineMediaManager.formatBytes(footerCachedPdf.length())}) ✓"
                        savedOffline -> "محفوظة داخل التطبيق ✓"
                        else -> "تنزيل وحفظ أوفلاين"
                    },
                    icon = if (cachedPdfFile != null || savedOffline) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                    goldAccent = cachedPdfFile == null && !savedOffline,
                    onClick = {
                        if (pdfDownloading) return@AlQimmaGradientButton
                        if (canDownloadRealPdf && cachedPdfFile == null) {
                            pdfDownloading = true
                            pdfDlDetail = DownloadProgress(progress = 0.04f)
                            scope.launch {
                                OfflineMediaManager.downloadPdfToAppCache(
                                    context = context,
                                    itemId = item.id,
                                    rawUrl = item.pdfUrl,
                                    onProgressDetail = { dp ->
                                        pdfProgress = dp.progress
                                        pdfDlDetail = dp
                                    },
                                ).onSuccess { file ->
                                    cachedPdfFile = file
                                    savedOffline = true
                                    pdfDownloading = false
                                    pdfDlDetail = null
                                    WatchAndDownloadStore.saveStudySheetOffline(context, item)
                                    onNotify("تم تنزيل ملف PDF (${OfflineMediaManager.formatBytes(file.length())}) • متاح أوفلاين ✓")
                                }.onFailure {
                                    pdfDownloading = false
                                    pdfDlDetail = null
                                    WatchAndDownloadStore.saveStudySheetOffline(context, item)
                                    savedOffline = true
                                    onNotify("تم حفظ الملخص الرقمي داخل التطبيق أوفلاين ✓")
                                }
                            }
                        } else {
                            WatchAndDownloadStore.saveStudySheetOffline(context, item)
                                .onSuccess {
                                    savedOffline = true
                                    onNotify("تم حفظ المذكرة داخل التطبيق للقراءة بدون إنترنت ✓")
                                }
                                .onFailure { onNotify("تعذّر الحفظ حالياً") }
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

private val ALLOWED_PDF_EMBED_HOSTS = setOf(
    "drive.google.com",
    "docs.google.com",
    "googleusercontent.com",
    "gstatic.com",
    "accounts.google.com",
    "dropbox.com",
    "dl.dropboxusercontent.com",
    "onedrive.live.com",
    "1drv.ms",
    "sharepoint.com",
)

private fun isAllowedPdfHost(url: String): Boolean {
    if (!url.startsWith("https://", ignoreCase = true)) return false
    val host = runCatching { Uri.parse(url).host?.lowercase().orEmpty() }.getOrDefault("")
    return ALLOWED_PDF_EMBED_HOSTS.any { host == it || host.endsWith(".$it") }
}

/**
 * Reliable in-app HTTPS WebView PDF previewer for Google Drive `/preview`, Dropbox, and direct PDFs
 * hosted by the Admin when direct `%PDF` download is blocked or returns a virus-scan interstitial.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InAppPdfEmbedWebView(
    previewUrl: String,
    onRetryDirectDownload: () -> Unit,
    onSwitchToSummary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var reloadNonce by remember { mutableIntStateOf(0) }
    var isLoading by remember(previewUrl, reloadNonce) { mutableStateOf(true) }
    var hasError by remember(previewUrl, reloadNonce) { mutableStateOf(false) }

    LaunchedEffect(previewUrl, reloadNonce, isLoading) {
        if (isLoading && !hasError) {
            delay(5_000L)
            if (isLoading) isLoading = false
        }
    }

    Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        if (hasError || !isAllowedPdfHost(previewUrl)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(46.dp))
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "تعذّر عرض معاينة PDF حالياً — تأكد من مشاركة الملف «أي شخص لديه الرابط» واتصال الإنترنت.",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            hasError = false
                            isLoading = true
                            reloadNonce += 1
                            onRetryDirectDownload()
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إعادة")
                    }
                    OutlinedButton(
                        onClick = onSwitchToSummary,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("الملخص")
                    }
                    if (MediaUrlHelper.isSafeHttpsUrl(previewUrl)) {
                        OutlinedButton(
                            onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(previewUrl))) }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("فتح")
                        }
                    }
                }
            }
        } else {
            var webViewRef by remember(previewUrl, reloadNonce) { mutableStateOf<WebView?>(null) }
            DisposableEffect(lifecycleOwner, webViewRef) {
                val obs = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_PAUSE -> runCatching { webViewRef?.onPause() }
                        Lifecycle.Event.ON_RESUME -> runCatching { webViewRef?.onResume() }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }
            DisposableEffect(previewUrl, reloadNonce) {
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
                            runCatching {
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            }
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                allowFileAccess = false
                                allowContentAccess = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                builtInZoomControls = true
                                displayZoomControls = false
                                setSupportZoom(true)
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                userAgentString = userAgentString.replace("; wv", "")
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    val url = request?.url?.toString().orEmpty()
                                    if (url.isBlank() || url.startsWith("about:")) return false
                                    return !isAllowedPdfHost(url)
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
                            loadUrl(previewUrl)
                            webViewRef = this
                        }
                    } catch (_: Throwable) {
                        hasError = true
                        isLoading = false
                        View(ctx)
                    }
                },
                modifier = Modifier.fillMaxSize().testTag("pdf_embed_webview"),
            )
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(color = QimmaPrimary)
                        Text("جاري فتح معاينة PDF داخل التطبيق...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

