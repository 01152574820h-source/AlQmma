package com.example.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder

/**
 * Shared YouTube & PDF URL parsing helpers plus persistent watch-tracking,
 * short-like state, and zero-permission offline library downloads.
 */
object MediaUrlHelper {
    private val YOUTUBE_PATTERNS = listOf(
        Regex("[?&]v=([A-Za-z0-9_-]{11})"),
        Regex("youtu\\.be/([A-Za-z0-9_-]{11})"),
        Regex("youtube\\.com/shorts/([A-Za-z0-9_-]{11})"),
        Regex("youtube\\.com/embed/([A-Za-z0-9_-]{11})"),
        Regex("youtube-nocookie\\.com/embed/([A-Za-z0-9_-]{11})"),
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

    fun extractYouTubeEmbedUrl(
        rawUrl: String,
        autoplay: Boolean = false,
        loop: Boolean = false,
        mute: Boolean = false,
    ): String? {
        val id = extractYouTubeVideoId(rawUrl) ?: return null
        val params = buildList {
            add("rel=0")
            add("playsinline=1")
            add("modestbranding=1")
            if (autoplay) add("autoplay=1")
            if (mute) add("mute=1")
            if (loop) {
                add("loop=1")
                add("playlist=$id")
            }
        }.joinToString("&")
        return "https://www.youtube-nocookie.com/embed/$id?$params"
    }

    fun extractYouTubeThumbnailUrl(rawUrl: String): String? {
        val id = extractYouTubeVideoId(rawUrl) ?: return null
        return "https://img.youtube.com/vi/$id/hqdefault.jpg"
    }

    fun isDirectPdfUrl(rawUrl: String): Boolean {
        val lower = rawUrl.trim().lowercase()
        if (!lower.startsWith("https://")) return false
        val pathOnly = lower.substringBefore('?').substringBefore('#')
        return pathOnly.endsWith(".pdf")
    }

    fun buildGooglePdfViewerUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://")) return null
        val encoded = runCatching { URLEncoder.encode(trimmed, "UTF-8") }.getOrNull() ?: return null
        return "https://docs.google.com/gview?embedded=true&url=$encoded"
    }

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
