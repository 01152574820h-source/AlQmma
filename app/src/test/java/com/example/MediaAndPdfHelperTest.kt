package com.example

import com.example.data.CurriculumSeed
import com.example.data.MediaUrlHelper
import com.example.data.OfflineMediaManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaAndPdfHelperTest {

    @Test
    fun seededLibraryIsEmpty_adminOnlyAddsRealPdfs() {
        assertTrue(CurriculumSeed.sampleLibraryItems("owner").isEmpty())
        assertTrue(CurriculumSeed.localBundledLibrary().isEmpty())
    }

    @Test
    fun allSeededLessonsHaveEmbeddableVideoUrls() {
        val lessons = CurriculumSeed.sampleLessons("owner")
        assertTrue("Expected seeded lessons", lessons.isNotEmpty())
        lessons.forEach { (id, fields) ->
            val url = fields["videoUrl"] as? String ?: ""
            val hasYtId = MediaUrlHelper.extractYouTubeVideoId(url) != null
            val isDirect = OfflineMediaManager.isDirectVideoUrl(url)
            assertTrue("Lesson $id has non-embeddable videoUrl: $url", hasYtId || isDirect)
        }
    }

    @Test
    fun pdfResolvers_supportDriveDropboxAndDirectPdf() {
        val driveUrl = "https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWxYz1234/view?usp=sharing"
        assertEquals(
            "https://drive.google.com/uc?export=download&id=1AbCdEfGhIjKlMnOpQrStUvWxYz1234",
            OfflineMediaManager.resolveDirectPdfDownloadUrl(driveUrl),
        )
        assertEquals(
            "https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWxYz1234/preview",
            OfflineMediaManager.resolvePdfEmbedPreviewUrl(driveUrl),
        )
        assertTrue(OfflineMediaManager.describePdfLinkStatus(driveUrl).first)

        val dropboxUrl = "https://www.dropbox.com/s/abc123def456/physics_ch1.pdf?dl=0"
        val dbDownload = OfflineMediaManager.resolveDirectPdfDownloadUrl(dropboxUrl)
        assertNotNull(dbDownload)
        assertTrue(dbDownload!!.contains("dl.dropboxusercontent.com") && dbDownload.contains("dl=1"))
        assertTrue(OfflineMediaManager.describePdfLinkStatus(dropboxUrl).first)

        val directPdf = "https://example.com/files/chapter1.pdf"
        assertEquals(directPdf, OfflineMediaManager.resolveDirectPdfDownloadUrl(directPdf))
        assertTrue(OfflineMediaManager.resolvePdfEmbedPreviewUrl(directPdf)!!.contains("docs.google.com/gview"))
        assertTrue(OfflineMediaManager.describePdfLinkStatus(directPdf).first)
    }

    @Test
    fun pdfLinkStatus_rejectsYouTubeAndHttp() {
        val (ytOk, ytMsg) = OfflineMediaManager.describePdfLinkStatus("https://www.youtube.com/watch?v=l6K3A0ieuWY")
        assertFalse(ytOk)
        assertTrue(ytMsg.contains("YouTube"))

        val (httpOk, _) = OfflineMediaManager.describePdfLinkStatus("http://example.com/book.pdf")
        assertFalse(httpOk)
        assertNull(OfflineMediaManager.resolveDirectPdfDownloadUrl("http://example.com/book.pdf"))
    }

    @Test
    fun coverImageResolver_convertsDriveAndDropboxLinks() {
        val driveImg = "https://drive.google.com/file/d/9ZyXwVuTsRqPoNmLkJiHgFeDcBa5678/view"
        assertEquals(
            "https://drive.google.com/thumbnail?id=9ZyXwVuTsRqPoNmLkJiHgFeDcBa5678&sz=w600",
            OfflineMediaManager.resolveCoverImageUrl(driveImg),
        )
        val dropboxImg = "https://www.dropbox.com/s/xyz999/cover.jpg?dl=0"
        val dbRaw = OfflineMediaManager.resolveCoverImageUrl(dropboxImg)
        assertNotNull(dbRaw)
        assertTrue(dbRaw!!.contains("raw=1"))

        assertNull(OfflineMediaManager.resolveCoverImageUrl("http://insecure.com/a.jpg"))
        assertNull(OfflineMediaManager.resolveCoverImageUrl(""))
    }

    @Test
    fun youtubePlayers_useAuthorizedOriginAndNoCookieFallback() {
        val url = "https://www.youtube.com/watch?v=l6K3A0ieuWY"
        val apiHtml = MediaUrlHelper.buildYouTubeIframeHtml(url, autoplay = true, loop = true)
        assertNotNull(apiHtml)
        assertTrue(apiHtml!!.contains("iframe_api"))
        assertTrue(apiHtml.contains(MediaUrlHelper.YOUTUBE_EMBED_ORIGIN))
        assertTrue(apiHtml.contains("ALQIMMA_YT:"))
        assertFalse(apiHtml.contains("vq=medium"))

        val directHtml = MediaUrlHelper.buildYouTubeDirectEmbedHtml(url, autoplay = false, loop = false)
        assertNotNull(directHtml)
        assertTrue(directHtml!!.contains("youtube-nocookie.com/embed/l6K3A0ieuWY"))
        assertTrue(directHtml.contains(MediaUrlHelper.YOUTUBE_EMBED_ORIGIN))
    }

    @Test
    fun downloadProgressHelpers_formatBytesSpeedAndEta() {
        assertEquals("0 KB", OfflineMediaManager.formatBytes(0L))
        assertEquals("512 KB", OfflineMediaManager.formatBytes(512L * 1024L))
        assertEquals("2.5 MB", OfflineMediaManager.formatBytes((2.5 * 1024 * 1024).toLong()))

        assertEquals("متبقي ~15 ث", OfflineMediaManager.formatEtaArabic(15L))
        assertEquals("متبقي ~2 د", OfflineMediaManager.formatEtaArabic(120L))
        assertEquals("متبقي ~1 د و 30 ث", OfflineMediaManager.formatEtaArabic(90L))
        assertEquals("", OfflineMediaManager.formatEtaArabic(null))

        val status = OfflineMediaManager.formatDownloadStatus(
            com.example.data.DownloadProgress(
                bytesRead = 2L * 1024L * 1024L,
                totalBytes = 4L * 1024L * 1024L,
                progress = 0.5f,
                speedBytesPerSec = 512L * 1024L,
                etaSeconds = 4L,
            )
        )
        assertTrue(status.contains("50%"))
        assertTrue(status.contains("2.0 MB / 4.0 MB"))
        assertTrue(status.contains("512 KB/ث"))
        assertTrue(status.contains("متبقي ~4 ث"))
    }

    @Test
    fun seededShortsAndCompetitions_haveZeroFakeCounts() {
        val shorts = CurriculumSeed.localBundledShorts()
        assertTrue("Expected seeded tip shorts", shorts.isNotEmpty())
        shorts.forEach { s ->
            assertEquals("Short ${s.id} should start with 0 real likes", 0L, s.likesCount)
            assertTrue("Short ${s.id} duration (${s.durationSec}s) must be <= 60s", s.durationSec in 15L..60L)
            assertTrue("Short ${s.id} must not bundle a long YouTube lecture URL", s.youtubeUrl.isBlank())
        }
        CurriculumSeed.localBundledCompetitions().forEach { c ->
            assertEquals("Competition ${c.id} should start with 0 real participants", 0L, c.participantCount)
        }
    }
}
