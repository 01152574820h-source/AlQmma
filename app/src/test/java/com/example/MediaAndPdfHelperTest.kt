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
}
