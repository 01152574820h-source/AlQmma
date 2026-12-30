package com.example

import com.example.core.EXPECTED_DEBUG_SHA1
import com.example.core.toArabicAuthError
import com.example.data.BaccalaureateTrack
import com.example.data.CurriculumFilter
import com.example.data.EducationSystem
import com.example.data.Exam
import com.example.data.Grade
import com.example.data.Lesson
import com.example.data.LibraryItem
import com.example.data.MediaUrlHelper
import com.example.data.StudyShort
import com.example.data.Track
import com.example.data.WatchAndDownloadStore
import com.example.ui.components.SearchResultType
import com.example.ui.components.UnifiedSearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Part01UpgradeTest {

    @Test
    fun authDiagnostics_handlesInvalidCertHashWithSha1AndSha256() {
        val sampleSha1 = "79:9A:E2:76:14:81:86:D2:AC:E9:3F:A4:E2:2E:54:0B:94:C1:6F:4F"
        val sampleSha256 = "AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99"
        val msg = toArabicAuthError(
            detail = "FirebaseAuthException(ERROR_INVALID_CERT_HASH): There was an error while trying to get your package certificate hash.",
            packageName = "com.aistudio.alqimma.qzmpkr",
            signingSha1 = sampleSha1,
            signingSha256 = sampleSha256,
        )
        assertTrue(msg.contains("ERROR_INVALID_CERT_HASH"))
        assertTrue(msg.contains(sampleSha1))
        assertTrue(msg.contains(sampleSha256))
        assertTrue(msg.contains("مختلفة"))
        assertFalse(sampleSha1.equals(EXPECTED_DEBUG_SHA1, ignoreCase = true))
    }

    @Test
    fun youtubeHelpers_supportStartSecondsAndLiveControls() {
        val url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        val embed = MediaUrlHelper.extractYouTubeEmbedUrl(url, autoplay = true, mute = true, startSeconds = 95)
        assertNotNull(embed)
        assertTrue(embed!!.contains("start=95"))
        assertTrue(embed.contains("mute=1"))

        val html = MediaUrlHelper.buildYouTubeIframeHtml(url, startSeconds = 95)
        assertNotNull(html)
        assertTrue(html!!.contains("start: 95"))
        assertTrue(html.contains("alqimmaSetPlaying"))
        assertTrue(html.contains("alqimmaSetMuted"))
    }

    @Test
    fun matchesShort_respectsTrackAndBacTrack() {
        val mathShort = StudyShort(
            id = "s_math",
            title = "تكامل سريع",
            subject = "الرياضيات",
            grade = Grade.THIRD.name,
            track = Track.MATH.name,
            bacTrack = BaccalaureateTrack.ENGINEERING_CS.name,
        )
        assertTrue(
            CurriculumFilter.matchesShort(
                mathShort,
                EducationSystem.THANAWEya,
                Grade.THIRD,
                Track.MATH,
                BaccalaureateTrack.ENGINEERING_CS,
            )
        )
        assertFalse(
            CurriculumFilter.matchesShort(
                mathShort,
                EducationSystem.THANAWEya,
                Grade.THIRD,
                Track.LITERARY,
                BaccalaureateTrack.ARTS_HUMANITIES,
            )
        )
        assertFalse(
            CurriculumFilter.matchesShort(
                mathShort,
                EducationSystem.BACCALAUREATE,
                Grade.THIRD,
                Track.GENERAL,
                BaccalaureateTrack.MEDICINE_LIFE,
            )
        )
    }

    @Test
    fun formatDurationMMSS_formatsProperly() {
        assertEquals("00:00", WatchAndDownloadStore.formatDurationMMSS(0L))
        assertEquals("01:05", WatchAndDownloadStore.formatDurationMMSS(65L))
        assertEquals("12:30", WatchAndDownloadStore.formatDurationMMSS(750L))
    }

    @Test
    fun unifiedSearch_prioritizesStudentGradeAndCoversAllTypes() {
        val lessons = listOf(
            Lesson(id = "l3", title = "مراجعة الفيزياء الحديثة", subject = "الفيزياء", grade = Grade.THIRD.name, track = Track.SCIENCE.name, teacherName = "أ. محمود"),
            Lesson(id = "l1", title = "مقدمة الفيزياء", subject = "الفيزياء", grade = Grade.FIRST.name, track = Track.GENERAL.name, teacherName = "أ. سامي"),
        )
        val exams = listOf(
            Exam(id = "e3", title = "اختبار الفيزياء الشامل", subject = "الفيزياء", grade = Grade.THIRD.name, track = Track.SCIENCE.name),
        )
        val library = listOf(
            LibraryItem(id = "p3", title = "ملخص الفيزياء", subject = "الفيزياء", grade = Grade.THIRD.name, teacherName = "أ. محمود"),
        )
        val shorts = listOf(
            StudyShort(id = "sh3", title = "تركة الفيزياء", subject = "الفيزياء", grade = Grade.THIRD.name, teacherName = "أ. محمود"),
        )

        val hits = UnifiedSearchEngine.search(
            query = "فيزياء",
            lessons = lessons,
            exams = exams,
            library = library,
            shorts = shorts,
            system = EducationSystem.THANAWEya,
            grade = Grade.THIRD,
            track = Track.SCIENCE,
            bacTrack = BaccalaureateTrack.MEDICINE_LIFE,
        )

        assertTrue(hits.any { it.type == SearchResultType.SUBJECT })
        assertTrue(hits.any { it.type == SearchResultType.LESSON && it.id == "l3" && it.matchesStudentScope })
        assertTrue(hits.any { it.type == SearchResultType.EXAM && it.id == "e3" })
        assertTrue(hits.any { it.type == SearchResultType.LIBRARY && it.id == "p3" })
        assertTrue(hits.any { it.type == SearchResultType.SHORT && it.id == "sh3" })
        assertTrue(hits.first().matchesStudentScope)
    }
}
