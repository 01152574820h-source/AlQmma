package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class OfflineLessonEntry(
    val lessonId: String,
    val title: String,
    val subject: String,
    val teacherName: String,
    val summary: String,
    val unitName: String,
    val durationMinutes: Long,
    val videoUrl: String,
    val hasLocalVideoFile: Boolean,
    val savedAtMs: Long,
)

data class DownloadProgress(
    val bytesRead: Long = 0L,
    val totalBytes: Long = -1L,
    val progress: Float = 0f,
    val speedBytesPerSec: Long = 0L,
    val etaSeconds: Long? = null,
)

/**
 * Policy-compliant in-app offline media storage (all saved privately inside app `filesDir` —
 * ZERO storage permissions required, never dumped into public Downloads):
 * 1. Real cached PDF binaries for direct HTTPS `.pdf` and Google Drive links (rendered natively via PdfRenderer).
 * 2. Real private offline `.mp4` video downloads for owner-hosted / direct HTTPS video links (played via VideoView).
 * 3. Full offline study packs (summary + key concepts + notes) for YouTube lessons (YouTube ToS forbids
 *    ripping streams directly from YouTube servers).
 * 4. Persistent low-data ("توفير الباقة") toggle defaulting to ON for Egyptian mobile networks.
 */
object OfflineMediaManager {
    private const val PREFS_NAME = "alqimma_offline_media_v1"
    private const val KEY_DATA_SAVER = "data_saver_enabled"
    private const val KEY_OFFLINE_LESSONS = "offline_lessons_json"
    private const val PDF_DIR = "offline_pdfs"
    private const val VIDEO_DIR = "offline_videos"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun safeId(raw: String): String =
        raw.trim().ifBlank { "item" }.replace(Regex("[^A-Za-z0-9_-]"), "_")

    // --- Low-Data Saver Toggle (Default ON to minimize mobile data usage!) ---
    fun isDataSaverEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DATA_SAVER, true)

    fun setDataSaverEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_DATA_SAVER, enabled).apply()
    }

    // --- Direct PDF, Google Drive, Dropbox & Cover Image Converters ---
    private val GDRIVE_FILE_REGEX = Regex(
        "(?:drive|docs)\\.google\\.com/(?:file/d/|document/d/|presentation/d/|spreadsheets/d/|open\\?.*id=|uc\\?.*id=)([A-Za-z0-9_-]{15,})"
    )

    fun resolveDriveFileId(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (!trimmed.lowercase().startsWith("https://")) return null
        return GDRIVE_FILE_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
    }

    private fun isDropboxHost(url: String): Boolean {
        val host = runCatching { java.net.URI(url).host?.lowercase().orEmpty() }.getOrDefault("")
        return host == "dropbox.com" || host.endsWith(".dropbox.com") || host == "dl.dropboxusercontent.com"
    }

    private fun toDropboxDirectUrl(url: String, rawMode: Boolean = false): String {
        val base = url.trim().replace("https://www.dropbox.com/", "https://dl.dropboxusercontent.com/")
        val stripped = base.replace(Regex("([?&])(dl|raw)=[01]&?"), "$1")
            .trimEnd('?', '&')
        val sep = if ('?' in stripped) "&" else "?"
        return if (rawMode) "${stripped}${sep}raw=1" else "${stripped}${sep}dl=1"
    }

    fun resolveDirectPdfDownloadUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (!trimmed.lowercase().startsWith("https://")) return null
        val fileId = resolveDriveFileId(trimmed)
        if (!fileId.isNullOrBlank()) {
            return "https://drive.google.com/uc?export=download&id=$fileId"
        }
        if (isDropboxHost(trimmed)) {
            return toDropboxDirectUrl(trimmed, rawMode = false)
        }
        val pathOnly = trimmed.lowercase().substringBefore('?').substringBefore('#')
        if (pathOnly.endsWith(".pdf")) return trimmed
        return null
    }

    /**
     * Resolves an embeddable HTTPS preview URL so Admin-added PDFs (including large Google Drive
     * files, Dropbox links, and direct HTTPS PDFs) preview reliably inside the in-app WebView.
     */
    fun resolvePdfEmbedPreviewUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (!trimmed.lowercase().startsWith("https://")) return null
        val fileId = resolveDriveFileId(trimmed)
        if (!fileId.isNullOrBlank()) {
            return "https://drive.google.com/file/d/$fileId/preview"
        }
        if (isDropboxHost(trimmed)) {
            val direct = toDropboxDirectUrl(trimmed, rawMode = false)
            val encoded = runCatching { java.net.URLEncoder.encode(direct, "UTF-8") }.getOrNull() ?: return null
            return "https://docs.google.com/gview?embedded=true&url=$encoded"
        }
        val pathOnly = trimmed.lowercase().substringBefore('?').substringBefore('#')
        if (pathOnly.endsWith(".pdf")) {
            val encoded = runCatching { java.net.URLEncoder.encode(trimmed, "UTF-8") }.getOrNull() ?: return null
            return "https://docs.google.com/gview?embedded=true&url=$encoded"
        }
        return null
    }

    /**
     * Resolves an Admin-supplied PDF cover image URL into a Coil-loadable HTTPS URL.
     * Automatically converts Google Drive and Dropbox share links into direct thumbnails.
     */
    fun resolveCoverImageUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (!trimmed.lowercase().startsWith("https://")) return null
        val driveId = resolveDriveFileId(trimmed)
        if (!driveId.isNullOrBlank()) {
            return "https://drive.google.com/thumbnail?id=$driveId&sz=w600"
        }
        if (isDropboxHost(trimmed)) {
            return toDropboxDirectUrl(trimmed, rawMode = true)
        }
        return trimmed
    }

    /**
     * Friendly Arabic label describing whether a PDF link is ready for in-app viewing.
     */
    fun describePdfLinkStatus(rawUrl: String): Pair<Boolean, String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return false to "أضف رابط Google Drive أو Dropbox أو PDF مباشر"
        if (!trimmed.lowercase().startsWith("https://")) return false to "يجب أن يبدأ الرابط بـ https://"
        if (trimmed.lowercase().contains("youtube.com") || trimmed.lowercase().contains("youtu.be")) {
            return false to "هذا رابط فيديو YouTube وليس ملف PDF"
        }
        return when {
            resolveDriveFileId(trimmed) != null -> true to "رابط Google Drive جاهز للعرض والتنزيل ✓"
            isDropboxHost(trimmed) -> true to "رابط Dropbox جاهز للعرض والتنزيل ✓"
            trimmed.lowercase().substringBefore('?').substringBefore('#').endsWith(".pdf") ->
                true to "رابط PDF مباشر جاهز للعرض أوفلاين ✓"
            else -> false to "تأكد أن الرابط ينتهي بـ .pdf أو رابط مشاركة Drive/Dropbox"
        }
    }

    fun isDirectVideoUrl(rawUrl: String): Boolean {
        val lower = rawUrl.trim().lowercase()
        if (!lower.startsWith("https://")) return false
        val pathOnly = lower.substringBefore('?').substringBefore('#')
        return pathOnly.endsWith(".mp4") || pathOnly.endsWith(".webm") || pathOnly.endsWith(".m3u8")
    }

    // --- Private App PDF Cache (Zero-Permission, Native PdfRenderer Ready) ---
    fun cachedPdfFile(context: Context, itemId: String): File {
        val dir = File(context.applicationContext.filesDir, PDF_DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${safeId(itemId)}.pdf")
    }

    fun hasCachedPdf(context: Context, itemId: String): Boolean {
        val f = cachedPdfFile(context, itemId)
        return f.exists() && f.length() > 512L
    }

    fun cachedPdfSizeBytes(context: Context, itemId: String): Long {
        val f = cachedPdfFile(context, itemId)
        return if (f.exists() && f.length() > 512L) f.length() else 0L
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        return when {
            kb < 1024.0 -> "${kb.toInt().coerceAtLeast(1)} KB"
            kb < 1024.0 * 1024.0 -> String.format(Locale.US, "%.1f MB", kb / 1024.0)
            else -> String.format(Locale.US, "%.2f GB", kb / (1024.0 * 1024.0))
        }
    }

    fun formatEtaArabic(etaSeconds: Long?): String {
        val sec = etaSeconds ?: return ""
        if (sec <= 0L) return ""
        return when {
            sec < 60L -> "متبقي ~$sec ث"
            sec < 3600L -> {
                val mins = sec / 60L
                val rem = sec % 60L
                if (rem == 0L) "متبقي ~$mins د" else "متبقي ~$mins د و $rem ث"
            }
            else -> {
                val hrs = sec / 3600L
                val mins = (sec % 3600L) / 60L
                "متبقي ~$hrs س و $mins د"
            }
        }
    }

    fun formatDownloadStatus(dp: DownloadProgress): String {
        val pct = (dp.progress * 100f).toInt().coerceIn(0, 100)
        val sizePart = if (dp.totalBytes > 0L) {
            "${formatBytes(dp.bytesRead)} / ${formatBytes(dp.totalBytes)}"
        } else {
            formatBytes(dp.bytesRead)
        }
        val etaPart = formatEtaArabic(dp.etaSeconds)
        val parts = mutableListOf<String>()
        if (dp.totalBytes > 0L) parts += "$pct%"
        parts += sizePart
        if (dp.speedBytesPerSec > 0L) parts += "${formatBytes(dp.speedBytesPerSec)}/ث"
        if (etaPart.isNotBlank()) parts += etaPart
        return parts.joinToString(" • ")
    }

    suspend fun downloadPdfToAppCache(
        context: Context,
        itemId: String,
        rawUrl: String,
        onProgress: (Float) -> Unit = {},
        onProgressDetail: (DownloadProgress) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val downloadUrl = resolveDirectPdfDownloadUrl(rawUrl)
                ?: throw IllegalArgumentException("الرابط ليس ملف PDF مباشر")
            val target = cachedPdfFile(context, itemId)
            val tmp = File(target.parentFile, "${target.name}.tmp")

            val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AlQimmaApp/1.0")
                setRequestProperty("Accept", "application/pdf,application/octet-stream,*/*")
            }
            try {
                conn.connect()
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("تعذّر تحميل الملف (HTTP $code)")
                }
                val contentType = conn.contentType.orEmpty().lowercase()
                val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: -1L
                val startMs = System.currentTimeMillis()
                var lastEmitMs = 0L
                var readTotal = 0L
                conn.inputStream.use { input ->
                    tmp.outputStream().use { out ->
                        val buf = ByteArray(16 * 1024)
                        var n: Int
                        while (input.read(buf).also { n = it } != -1) {
                            out.write(buf, 0, n)
                            readTotal += n
                            val nowMs = System.currentTimeMillis()
                            if (nowMs - lastEmitMs >= 160L) {
                                lastEmitMs = nowMs
                                val elapsedSec = ((nowMs - startMs).coerceAtLeast(1L)) / 1000.0
                                val speed = (readTotal / elapsedSec).toLong().coerceAtLeast(0L)
                                val frac = if (totalBytes > 0L) (readTotal.toFloat() / totalBytes).coerceIn(0f, 0.99f) else 0f
                                val eta = if (totalBytes > 0L && speed > 0L) {
                                    ((totalBytes - readTotal).coerceAtLeast(0L) / speed)
                                } else null
                                if (totalBytes > 0L) onProgress(frac)
                                onProgressDetail(DownloadProgress(readTotal, totalBytes, frac, speed, eta))
                            }
                        }
                    }
                }
                // Check PDF magic header (%PDF) within the first 1024 bytes (handles BOM/leading whitespace)
                val header = tmp.inputStream().use { inp ->
                    val b = ByteArray(1024)
                    val got = inp.read(b)
                    if (got > 0) String(b, 0, got, Charsets.US_ASCII) else ""
                }
                val looksLikePdf = header.contains("%PDF-") || (contentType.contains("application/pdf") && tmp.length() > 512L)
                if (!looksLikePdf) {
                    tmp.delete()
                    throw IllegalStateException("تم فتح المعاينة التفاعلية لأن الخادم أرسل صفحة وسيطة")
                }
                if (target.exists()) target.delete()
                tmp.renameTo(target)
                onProgress(1f)
                onProgressDetail(DownloadProgress(target.length(), target.length(), 1f, 0L, 0L))
                target
            } finally {
                conn.disconnect()
            }
        }
    }

    // --- Private App Video Cache (Direct HTTPS .mp4 only — Play/YouTube Policy Compliant) ---
    fun cachedVideoFile(context: Context, lessonId: String): File {
        val dir = File(context.applicationContext.filesDir, VIDEO_DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${safeId(lessonId)}.mp4")
    }

    fun hasCachedVideo(context: Context, lessonId: String): Boolean {
        val f = cachedVideoFile(context, lessonId)
        return f.exists() && f.length() > 1024L
    }

    fun cachedVideoSizeBytes(context: Context, lessonId: String): Long {
        val f = cachedVideoFile(context, lessonId)
        return if (f.exists() && f.length() > 1024L) f.length() else 0L
    }

    suspend fun downloadDirectVideoToApp(
        context: Context,
        lesson: Lesson,
        onProgress: (Float) -> Unit = {},
        onProgressDetail: (DownloadProgress) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isDirectVideoUrl(lesson.videoUrl)) {
                throw IllegalArgumentException("هذا الفيديو مستضاف على YouTube ولا يسمح بتنزيل البث مباشرة. تم حفظ ملخصه للمذاكرة أوفلاين داخل التطبيق.")
            }
            val target = cachedVideoFile(context, lesson.id)
            val tmp = File(target.parentFile, "${target.name}.tmp")
            val conn = (URL(lesson.videoUrl.trim()).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 45_000
                setRequestProperty("User-Agent", "AlQimmaApp/1.0")
            }
            try {
                conn.connect()
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("تعذّر تنزيل الفيديو (HTTP $code)")
                }
                val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: -1L
                val startMs = System.currentTimeMillis()
                var lastEmitMs = 0L
                var readTotal = 0L
                conn.inputStream.use { input ->
                    tmp.outputStream().use { out ->
                        val buf = ByteArray(32 * 1024)
                        var n: Int
                        while (input.read(buf).also { n = it } != -1) {
                            out.write(buf, 0, n)
                            readTotal += n
                            val nowMs = System.currentTimeMillis()
                            if (nowMs - lastEmitMs >= 160L) {
                                lastEmitMs = nowMs
                                val elapsedSec = ((nowMs - startMs).coerceAtLeast(1L)) / 1000.0
                                val speed = (readTotal / elapsedSec).toLong().coerceAtLeast(0L)
                                val frac = if (totalBytes > 0L) (readTotal.toFloat() / totalBytes).coerceIn(0f, 0.99f) else 0f
                                val eta = if (totalBytes > 0L && speed > 0L) {
                                    ((totalBytes - readTotal).coerceAtLeast(0L) / speed)
                                } else null
                                if (totalBytes > 0L) onProgress(frac)
                                onProgressDetail(DownloadProgress(readTotal, totalBytes, frac, speed, eta))
                            }
                        }
                    }
                }
                if (target.exists()) target.delete()
                tmp.renameTo(target)
                saveOfflineLessonPack(context, lesson, hasLocalVideo = true)
                onProgress(1f)
                onProgressDetail(DownloadProgress(target.length(), target.length(), 1f, 0L, 0L))
                target
            } finally {
                conn.disconnect()
            }
        }
    }

    // --- Saved In-App Offline Lessons Library (Study Pack + Local Video Flag) ---
    fun listOfflineLessons(context: Context): List<OfflineLessonEntry> {
        val raw = prefs(context).getString(KEY_OFFLINE_LESSONS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.optString("lessonId")
                    if (id.isNotBlank()) {
                        add(
                            OfflineLessonEntry(
                                lessonId = id,
                                title = o.optString("title"),
                                subject = o.optString("subject"),
                                teacherName = o.optString("teacherName"),
                                summary = o.optString("summary"),
                                unitName = o.optString("unitName"),
                                durationMinutes = o.optLong("durationMinutes", 30L),
                                videoUrl = o.optString("videoUrl"),
                                hasLocalVideoFile = hasCachedVideo(context, id),
                                savedAtMs = o.optLong("savedAtMs", 0L),
                            )
                        )
                    }
                }
            }.sortedByDescending { it.savedAtMs }
        }.getOrDefault(emptyList())
    }

    fun isLessonSavedOffline(context: Context, lessonId: String): Boolean =
        listOfflineLessons(context).any { it.lessonId == lessonId }

    fun saveOfflineLessonPack(
        context: Context,
        lesson: Lesson,
        hasLocalVideo: Boolean = hasCachedVideo(context, lesson.id),
    ) {
        val existing = listOfflineLessons(context).filterNot { it.lessonId == lesson.id }
        val newEntry = OfflineLessonEntry(
            lessonId = lesson.id,
            title = lesson.title,
            subject = lesson.subject,
            teacherName = lesson.teacherName,
            summary = lesson.summary,
            unitName = lesson.unitName,
            durationMinutes = lesson.durationMinutes,
            videoUrl = lesson.videoUrl,
            hasLocalVideoFile = hasLocalVideo,
            savedAtMs = System.currentTimeMillis(),
        )
        val arr = JSONArray()
        (listOf(newEntry) + existing).take(100).forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("lessonId", e.lessonId)
                    put("title", e.title)
                    put("subject", e.subject)
                    put("teacherName", e.teacherName)
                    put("summary", e.summary)
                    put("unitName", e.unitName)
                    put("durationMinutes", e.durationMinutes)
                    put("videoUrl", e.videoUrl)
                    put("savedAtMs", e.savedAtMs)
                }
            )
        }
        prefs(context).edit().putString(KEY_OFFLINE_LESSONS, arr.toString()).apply()
    }

    fun removeOfflineLesson(context: Context, lessonId: String) {
        val remaining = listOfflineLessons(context).filterNot { it.lessonId == lessonId }
        val arr = JSONArray()
        remaining.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("lessonId", e.lessonId)
                    put("title", e.title)
                    put("subject", e.subject)
                    put("teacherName", e.teacherName)
                    put("summary", e.summary)
                    put("unitName", e.unitName)
                    put("durationMinutes", e.durationMinutes)
                    put("videoUrl", e.videoUrl)
                    put("savedAtMs", e.savedAtMs)
                }
            )
        }
        prefs(context).edit().putString(KEY_OFFLINE_LESSONS, arr.toString()).apply()
        runCatching { cachedVideoFile(context, lessonId).delete() }
    }

    fun totalOfflineStorageLabel(context: Context): String {
        val pdfBytes = File(context.applicationContext.filesDir, PDF_DIR)
            .walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val vidBytes = File(context.applicationContext.filesDir, VIDEO_DIR)
            .walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val totalMb = (pdfBytes + vidBytes) / (1024.0 * 1024.0)
        return if (totalMb < 1.0) "${((pdfBytes + vidBytes) / 1024L).coerceAtLeast(0L)} KB"
        else "%.1f MB".format(totalMb)
    }
}
