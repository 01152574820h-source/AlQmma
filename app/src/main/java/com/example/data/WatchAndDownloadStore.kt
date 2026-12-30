package com.example.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder

enum class ReelSourceType {
    YOUTUBE,
    TIKTOK,
    DIRECT_VIDEO,
    UNSUPPORTED,
}

/**
 * Shared video & PDF URL parsing helpers plus persistent watch-tracking,
 * reel like/bookmark state, and zero-permission offline library downloads.
 */
object MediaUrlHelper {
    private val YOUTUBE_PATTERNS = listOf(
        Regex("[?&]v=([A-Za-z0-9_-]{11})"),
        Regex("youtu\\.be/([A-Za-z0-9_-]{11})"),
        Regex("youtube\\.com/shorts/([A-Za-z0-9_-]{11})"),
        Regex("youtube\\.com/embed/([A-Za-z0-9_-]{11})"),
        Regex("youtube-nocookie\\.com/embed/([A-Za-z0-9_-]{11})"),
    )

    private val TIKTOK_PATTERNS = listOf(
        Regex("tiktok\\.com/@[^/\\s?#]+/video/(\\d{8,25})"),
        Regex("tiktok\\.com/embed(?:/v2)?/(\\d{8,25})"),
        Regex("m\\.tiktok\\.com/v/(\\d{8,25})"),
    )

    fun extractYouTubeVideoId(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        for (pattern in YOUTUBE_PATTERNS) {
            val match = pattern.find(trimmed)
            val id = match?.groupValues?.getOrNull(1)
            if (!id.isNullOrBlank()) return id
        }
        return null
    }

    fun extractTikTokVideoId(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || !isSafeHttpsUrl(trimmed)) return null
        for (pattern in TIKTOK_PATTERNS) {
            val match = pattern.find(trimmed)
            val id = match?.groupValues?.getOrNull(1)
            if (!id.isNullOrBlank()) return id
        }
        return null
    }

    fun detectReelSource(rawUrl: String): ReelSourceType {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || !isSafeHttpsUrl(trimmed)) return ReelSourceType.UNSUPPORTED
        if (OfflineMediaManager.isDirectVideoUrl(trimmed)) return ReelSourceType.DIRECT_VIDEO
        if (extractTikTokVideoId(trimmed) != null) return ReelSourceType.TIKTOK
        if (extractYouTubeVideoId(trimmed) != null) return ReelSourceType.YOUTUBE
        return ReelSourceType.UNSUPPORTED
    }

    fun extractYouTubeEmbedUrl(
        rawUrl: String,
        autoplay: Boolean = false,
        loop: Boolean = false,
        mute: Boolean = false,
        lowData: Boolean = true,
        useNoCookie: Boolean = false,
        startSeconds: Int = 0,
    ): String? {
        val id = extractYouTubeVideoId(rawUrl) ?: return null
        val host = if (useNoCookie) "https://www.youtube-nocookie.com" else "https://www.youtube.com"
        val params = buildList {
            add("rel=0")
            add("playsinline=1")
            add("modestbranding=1")
            add("iv_load_policy=3")
            add("fs=1")
            add("hl=ar")
            add("enablejsapi=1")
            add("origin=$YOUTUBE_EMBED_ORIGIN")
            if (startSeconds > 0) add("start=$startSeconds")
            if (autoplay) add("autoplay=1")
            if (mute) add("mute=1")
            if (loop) {
                add("loop=1")
                add("playlist=$id")
            }
        }.joinToString("&")
        return "$host/embed/$id?$params"
    }

    const val YOUTUBE_EMBED_ORIGIN = "https://gen-lang-client-0886719948.firebaseapp.com"

    /**
     * Wraps YouTube's official IFrame Player API with a real authorized Firebase Hosting origin
     * and console.log state signaling (`ALQIMMA_YT:READY|PLAYING|ERR:<code>`).
     */
    fun buildYouTubeIframeHtml(
        rawUrl: String,
        autoplay: Boolean = false,
        loop: Boolean = false,
        mute: Boolean = false,
        lowData: Boolean = true,
        startSeconds: Int = 0,
    ): String? {
        val id = extractYouTubeVideoId(rawUrl) ?: return null
        val autoplayFlag = if (autoplay) 1 else 0
        val loopFlag = if (loop) 1 else 0
        val muteFlag = if (mute) 1 else 0
        val safeStart = startSeconds.coerceAtLeast(0)
        val startLine = if (safeStart > 0) "start: $safeStart," else ""
        val playlistLine = if (loop) "playlist: '$id'," else ""
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8"/>
              <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
              <meta name="referrer" content="strict-origin-when-cross-origin"/>
              <style>
                html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
                #player, iframe { border: 0; width: 100%; height: 100%; display: block; }
              </style>
            </head>
            <body>
              <div id="player"></div>
              <script src="https://www.youtube.com/iframe_api"></script>
              <script>
                var player;
                var signaledReady = false;
                function signal(msg) { try { console.log('ALQIMMA_YT:' + msg); } catch (_) {} }
                function alqimmaSetPlaying(shouldPlay) {
                  try {
                    if (!player) return;
                    if (shouldPlay && player.playVideo) player.playVideo();
                    else if (!shouldPlay && player.pauseVideo) player.pauseVideo();
                  } catch (_) {}
                }
                function alqimmaSetMuted(shouldMute) {
                  try {
                    if (!player) return;
                    if (shouldMute && player.mute) player.mute();
                    else if (!shouldMute && player.unMute) player.unMute();
                  } catch (_) {}
                }
                function onYouTubeIframeAPIReady() {
                  try {
                    player = new YT.Player('player', {
                      videoId: '$id',
                      host: 'https://www.youtube-nocookie.com',
                      playerVars: {
                        playsinline: 1,
                        rel: 0,
                        modestbranding: 1,
                        iv_load_policy: 3,
                        fs: 1,
                        hl: 'ar',
                        autoplay: $autoplayFlag,
                        mute: $muteFlag,
                        loop: $loopFlag,
                        $startLine
                        $playlistLine
                        origin: '$YOUTUBE_EMBED_ORIGIN'
                      },
                      events: {
                        onReady: function(e) {
                          signaledReady = true;
                          signal('READY');
                          if ($muteFlag === 1) {
                            try { e.target.mute(); } catch (_) {}
                          }
                          if ($autoplayFlag === 1) {
                            try { e.target.playVideo(); } catch (_) {}
                          }
                        },
                        onStateChange: function(e) {
                          if (e && e.data === 1) signal('PLAYING');
                        },
                        onError: function(e) {
                          signal('ERR:' + (e && e.data ? e.data : 'UNKNOWN'));
                        }
                      }
                    });
                  } catch (err) {
                    signal('ERR:INIT');
                  }
                }
                setTimeout(function() { if (!signaledReady) signal('TIMEOUT'); }, 6500);
              </script>
            </body>
            </html>
        """.trimIndent()
    }

    /**
     * Direct `youtube-nocookie.com` iframe fallback when the JS IFrame API is blocked or fails.
     */
    fun buildYouTubeDirectEmbedHtml(
        rawUrl: String,
        autoplay: Boolean = false,
        loop: Boolean = false,
        mute: Boolean = false,
        lowData: Boolean = true,
        startSeconds: Int = 0,
    ): String? {
        val embedUrl = extractYouTubeEmbedUrl(
            rawUrl = rawUrl,
            autoplay = autoplay,
            loop = loop,
            mute = mute,
            lowData = lowData,
            useNoCookie = true,
            startSeconds = startSeconds,
        ) ?: return null
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8"/>
              <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
              <meta name="referrer" content="strict-origin-when-cross-origin"/>
              <style>
                html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
                iframe { border: 0; width: 100%; height: 100%; display: block; }
              </style>
            </head>
            <body>
              <iframe
                src="$embedUrl"
                title="Al-Qimma Player"
                referrerpolicy="strict-origin-when-cross-origin"
                allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share; fullscreen"
                allowfullscreen>
              </iframe>
            </body>
            </html>
        """.trimIndent()
    }

    /**
     * Builds a responsive HTML wrapper for TikTok's official embed v2 endpoint without
     * modifying or stripping any provider-required player controls.
     */
    fun buildTikTokIframeHtml(
        rawUrl: String,
        autoplay: Boolean = false,
        loop: Boolean = true,
    ): String? {
        val id = extractTikTokVideoId(rawUrl) ?: return null
        val params = buildList {
            add("lang=ar")
            add("playsinline=1")
            if (autoplay) add("autoplay=1")
            if (loop) add("loop=1")
        }.joinToString("&")
        val embedUrl = "https://www.tiktok.com/embed/v2/$id?$params"
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8"/>
              <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
              <meta name="referrer" content="strict-origin-when-cross-origin"/>
              <style>
                html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
                iframe { border: 0; width: 100%; height: 100%; display: block; }
              </style>
            </head>
            <body>
              <iframe
                src="$embedUrl"
                title="Al-Qimma Reel"
                referrerpolicy="strict-origin-when-cross-origin"
                allow="autoplay; encrypted-media; fullscreen; picture-in-picture"
                allowfullscreen>
              </iframe>
            </body>
            </html>
        """.trimIndent()
    }

    fun extractYouTubeThumbnailUrl(rawUrl: String, lowData: Boolean = true): String? {
        val id = extractYouTubeVideoId(rawUrl) ?: return null
        val quality = if (lowData) "mqdefault.jpg" else "hqdefault.jpg"
        return "https://i.ytimg.com/vi/$id/$quality"
    }

    fun isDirectPdfUrl(rawUrl: String): Boolean =
        OfflineMediaManager.resolveDirectPdfDownloadUrl(rawUrl) != null

    fun buildGooglePdfViewerUrl(rawUrl: String): String? =
        OfflineMediaManager.resolvePdfEmbedPreviewUrl(rawUrl)

    fun isSafeHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim().lowercase()
        return trimmed.startsWith("https://")
    }
}

object WatchAndDownloadStore {
    private const val PREFS_NAME = "alqimma_watch_download_v1"
    const val AUTO_WATCH_THRESHOLD_SEC = 15L
    private const val OFFLINE_DIR_NAME = "library_offline"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun safeKey(raw: String): String =
        raw.trim().ifBlank { "default" }.replace(Regex("[^A-Za-z0-9_-]"), "_")

    private fun watchedMapKey(accountKey: String) = "watch_map_${safeKey(accountKey)}"
    private fun watchedIdsKey(accountKey: String) = "watched_ids_${safeKey(accountKey)}"
    private fun lastLessonKey(accountKey: String) = "last_lesson_${safeKey(accountKey)}"
    private fun totalSecondsKey(accountKey: String) = "total_sec_${safeKey(accountKey)}"
    private fun shortWatchedKey(accountKey: String) = "short_watched_${safeKey(accountKey)}"
    private fun shortLikesKey(accountKey: String) = "short_likes_${safeKey(accountKey)}"
    private fun shortBookmarksKey(accountKey: String) = "short_bookmarks_${safeKey(accountKey)}"
    private fun offlineSavedIdsKey() = "offline_saved_ids"

    /**
     * Records live watch time for a lesson.
     * Returns `true` ONLY the first time the lesson crosses the auto-watch threshold (15s),
     * so callers can safely award XP and update Firestore/local stats once.
     */
    fun recordWatchTick(
        context: Context,
        lessonId: String,
        deltaSeconds: Long,
        accountKey: String = "default",
    ): Boolean {
        if (lessonId.isBlank() || deltaSeconds <= 0L) return false
        val p = prefs(context)
        val rawMap = p.getString(watchedMapKey(accountKey), null)
        val obj = runCatching { if (rawMap.isNullOrBlank()) JSONObject() else JSONObject(rawMap) }
            .getOrDefault(JSONObject())
        val prevSec = obj.optLong(lessonId, 0L)
        val nextSec = prevSec + deltaSeconds
        obj.put(lessonId, nextSec)

        val watchedSet = getWatchedLessonIds(context, accountKey).toMutableSet()
        val newlyCompleted = nextSec >= AUTO_WATCH_THRESHOLD_SEC && watchedSet.add(lessonId)

        val prevTotal = p.getLong(totalSecondsKey(accountKey), 0L)
        p.edit()
            .putString(watchedMapKey(accountKey), obj.toString())
            .putString(watchedIdsKey(accountKey), JSONArray(watchedSet.toList()).toString())
            .putString(lastLessonKey(accountKey), lessonId)
            .putLong(totalSecondsKey(accountKey), prevTotal + deltaSeconds)
            .apply()
        return newlyCompleted
    }

    /**
     * Explicitly marks a lesson as completed (e.g., manual button tap).
     * Returns `true` if it wasn't already completed.
     */
    fun markLessonCompleted(
        context: Context,
        lessonId: String,
        accountKey: String = "default",
    ): Boolean {
        if (lessonId.isBlank()) return false
        val p = prefs(context)
        val watchedSet = getWatchedLessonIds(context, accountKey).toMutableSet()
        val added = watchedSet.add(lessonId)
        p.edit()
            .putString(watchedIdsKey(accountKey), JSONArray(watchedSet.toList()).toString())
            .putString(lastLessonKey(accountKey), lessonId)
            .apply()
        return added
    }

    fun isLessonWatched(context: Context, lessonId: String, accountKey: String = "default"): Boolean =
        getWatchedLessonIds(context, accountKey).contains(lessonId)

    fun getLessonWatchedSeconds(context: Context, lessonId: String, accountKey: String = "default"): Long {
        val rawMap = prefs(context).getString(watchedMapKey(accountKey), null) ?: return 0L
        return runCatching { JSONObject(rawMap).optLong(lessonId, 0L) }.getOrDefault(0L)
    }

    fun getWatchedLessonIds(context: Context, accountKey: String = "default"): Set<String> {
        val raw = prefs(context).getString(watchedIdsKey(accountKey), null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptySet())
    }

    fun getTotalWatchedMinutes(context: Context, accountKey: String = "default"): Long {
        val totalSec = prefs(context).getLong(totalSecondsKey(accountKey), 0L)
        return totalSec / 60L
    }

    fun getTotalWatchedSeconds(context: Context, accountKey: String = "default"): Long =
        prefs(context).getLong(totalSecondsKey(accountKey), 0L)

    fun getLastWatchedLessonId(context: Context, accountKey: String = "default"): String? =
        prefs(context).getString(lastLessonKey(accountKey), null)?.takeIf { it.isNotBlank() }

    private fun playbackPosKey(accountKey: String) = "playback_pos_${safeKey(accountKey)}"

    fun saveLessonPlaybackPosition(
        context: Context,
        lessonId: String,
        positionSec: Long,
        accountKey: String = "default",
    ) {
        if (lessonId.isBlank() || positionSec < 0L) return
        val p = prefs(context)
        val rawMap = p.getString(playbackPosKey(accountKey), null)
        val obj = runCatching { if (rawMap.isNullOrBlank()) JSONObject() else JSONObject(rawMap) }
            .getOrDefault(JSONObject())
        obj.put(lessonId, positionSec)
        p.edit()
            .putString(playbackPosKey(accountKey), obj.toString())
            .putString(lastLessonKey(accountKey), lessonId)
            .apply()
    }

    fun getLessonPlaybackPosition(
        context: Context,
        lessonId: String,
        accountKey: String = "default",
    ): Long {
        if (lessonId.isBlank()) return 0L
        val rawMap = prefs(context).getString(playbackPosKey(accountKey), null) ?: return 0L
        return runCatching { JSONObject(rawMap).optLong(lessonId, 0L) }.getOrDefault(0L)
    }

    fun formatDurationMMSS(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val mins = safe / 60L
        val secs = safe % 60L
        return "%02d:%02d".format(java.util.Locale.US, mins, secs)
    }

    /**
     * Marks a Short video as watched. Returns `true` the first time it's watched.
     */
    fun markShortWatched(
        context: Context,
        shortId: String,
        accountKey: String = "default",
    ): Boolean {
        if (shortId.isBlank()) return false
        val p = prefs(context)
        val set = getWatchedShortIds(context, accountKey).toMutableSet()
        val added = set.add(shortId)
        if (added) {
            p.edit()
                .putString(shortWatchedKey(accountKey), JSONArray(set.toList()).toString())
                .putLong(totalSecondsKey(accountKey), p.getLong(totalSecondsKey(accountKey), 0L) + 15L)
                .apply()
        }
        return added
    }

    fun getWatchedShortIds(context: Context, accountKey: String = "default"): Set<String> {
        val raw = prefs(context).getString(shortWatchedKey(accountKey), null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptySet())
    }

    fun isShortLiked(context: Context, shortId: String, accountKey: String = "default"): Boolean =
        getLikedShortIds(context, accountKey).contains(shortId)

    fun toggleShortLike(context: Context, shortId: String, accountKey: String = "default"): Boolean {
        val set = getLikedShortIds(context, accountKey).toMutableSet()
        val nowLiked = if (set.contains(shortId)) {
            set.remove(shortId)
            false
        } else {
            set.add(shortId)
            true
        }
        prefs(context).edit()
            .putString(shortLikesKey(accountKey), JSONArray(set.toList()).toString())
            .apply()
        return nowLiked
    }

    private fun getLikedShortIds(context: Context, accountKey: String): Set<String> {
        val raw = prefs(context).getString(shortLikesKey(accountKey), null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptySet())
    }

    fun isShortBookmarked(context: Context, shortId: String, accountKey: String = "default"): Boolean =
        getBookmarkedShortIds(context, accountKey).contains(shortId)

    fun toggleShortBookmark(context: Context, shortId: String, accountKey: String = "default"): Boolean {
        val set = getBookmarkedShortIds(context, accountKey).toMutableSet()
        val nowSaved = if (set.contains(shortId)) {
            set.remove(shortId)
            false
        } else {
            set.add(shortId)
            true
        }
        prefs(context).edit()
            .putString(shortBookmarksKey(accountKey), JSONArray(set.toList()).toString())
            .apply()
        return nowSaved
    }

    fun getBookmarkedShortIds(context: Context, accountKey: String = "default"): Set<String> {
        val raw = prefs(context).getString(shortBookmarksKey(accountKey), null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptySet())
    }

    // ---- Zero-Permission Offline Library Downloads ----

    fun getSavedOfflineIds(context: Context): Set<String> {
        val raw = prefs(context).getString(offlineSavedIdsKey(), null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptySet())
    }

    fun isLibrarySavedOffline(context: Context, itemId: String): Boolean {
        if (itemId.isBlank()) return false
        if (getSavedOfflineIds(context).contains(itemId)) return true
        return offlineFileFor(context, itemId).exists()
    }

    private fun markOfflineSaved(context: Context, itemId: String) {
        val set = getSavedOfflineIds(context).toMutableSet()
        set.add(itemId)
        prefs(context).edit()
            .putString(offlineSavedIdsKey(), JSONArray(set.toList()).toString())
            .apply()
    }

    private fun offlineFileFor(context: Context, itemId: String): File {
        val dir = File(context.applicationContext.filesDir, OFFLINE_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${safeKey(itemId)}.txt")
    }

    /**
     * Saves a structured offline study sheet inside app-private `filesDir` (zero runtime permissions).
     */
    fun saveStudySheetOffline(context: Context, item: LibraryItem): Result<File> = runCatching {
        val file = offlineFileFor(context, item.id)
        val body = buildString {
            appendLine("منصة القمة — مذكرة محفوظة للقراءة بدون إنترنت")
            appendLine("العنوان: ${item.title}")
            appendLine("المادة: ${item.subject}")
            appendLine("الصف: ${item.gradeScopeEnum.labelAr}")
            appendLine("المدرس: ${item.teacherName}")
            appendLine("عدد الصفحات: ${item.pagesCount}")
            if (item.pdfUrl.isNotBlank()) appendLine("المرجع: ${item.pdfUrl}")
            appendLine("────────────────────────")
            appendLine()
            appendLine(item.description.ifBlank { "ملخص منظم ومراجعة مركزة جاهزة للاستذكار السريع." })
        }
        file.writeText(body, Charsets.UTF_8)
        markOfflineSaved(context, item.id)
        file
    }

    fun loadOfflineStudySheet(context: Context, itemId: String): String? = runCatching {
        val f = offlineFileFor(context, itemId)
        if (f.exists()) f.readText(Charsets.UTF_8) else null
    }.getOrNull()

    /**
     * Uses Android's zero-permission DownloadManager for direct HTTPS `.pdf` links.
     * Falls back cleanly to saving the offline study sheet inside `filesDir` when the URL
     * is not a direct PDF binary.
     */
    fun downloadLibraryItem(context: Context, item: LibraryItem): Result<String> {
        if (MediaUrlHelper.isDirectPdfUrl(item.pdfUrl)) {
            return runCatching {
                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                val safeFileName = "AlQimma_${safeKey(item.id)}.pdf"
                val request = DownloadManager.Request(Uri.parse(item.pdfUrl.trim()))
                    .setTitle(item.title)
                    .setDescription("تنزيل مذكرة من منصة القمة (${item.subject})")
                    .setMimeType("application/pdf")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeFileName)
                dm.enqueue(request)
                markOfflineSaved(context, item.id)
                "بدأ تنزيل ملف PDF إلى مجلد التنزيلات (Downloads) ✓"
            }
        }
        return saveStudySheetOffline(context, item).map {
            "تم حفظ المذكرة داخل التطبيق للقراءة في أي وقت ✓"
        }
    }
}
