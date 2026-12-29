package com.example

import com.example.data.BaccalaureateTrack
import com.example.data.CurriculumFilter
import com.example.data.EducationSystem
import com.example.data.Exam
import com.example.data.Grade
import com.example.data.Lesson
import com.example.data.LibraryItem
import com.example.data.OfflineMediaManager
import com.example.data.StudyShort
import com.example.data.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurriculumStrictFilteringTest {

    @Test
    fun gradeTwoScienceNeverSeesGradeOneOrGradeThreeOrMathOrLiterary() {
        val g2Physics = Lesson(id = "l1", title = "حركة", subject = "الفيزياء", grade = Grade.SECOND.name, track = Track.SCIENCE.name)
        val g1Physics = Lesson(id = "l2", title = "أبعاد", subject = "الفيزياء", grade = Grade.FIRST.name, track = Track.GENERAL.name)
        val g3Physics = Lesson(id = "l3", title = "كهربية", subject = "الفيزياء", grade = Grade.THIRD.name, track = Track.SCIENCE.name)
        val g2Math = Lesson(id = "l4", title = "تفاضل", subject = "الرياضيات", grade = Grade.SECOND.name, track = Track.MATH.name)
        val g2MathWrongTrack = Lesson(id = "l5", title = "جبر", subject = "الرياضيات", grade = Grade.SECOND.name, track = Track.SCIENCE.name)
        val g2History = Lesson(id = "l6", title = "تاريخ", subject = "التاريخ", grade = Grade.SECOND.name, track = Track.LITERARY.name)

        assertTrue(CurriculumFilter.matchesLesson(g2Physics, EducationSystem.THANAWEya, Grade.SECOND, Track.SCIENCE, BaccalaureateTrack.MEDICINE_LIFE))
        assertFalse(CurriculumFilter.matchesLesson(g1Physics, EducationSystem.THANAWEya, Grade.SECOND, Track.SCIENCE, BaccalaureateTrack.MEDICINE_LIFE))
        assertFalse(CurriculumFilter.matchesLesson(g3Physics, EducationSystem.THANAWEya, Grade.SECOND, Track.SCIENCE, BaccalaureateTrack.MEDICINE_LIFE))
        assertFalse(CurriculumFilter.matchesLesson(g2Math, EducationSystem.THANAWEya, Grade.SECOND, Track.SCIENCE, BaccalaureateTrack.MEDICINE_LIFE))
        assertFalse(CurriculumFilter.matchesLesson(g2MathWrongTrack, EducationSystem.THANAWEya, Grade.SECOND, Track.SCIENCE, BaccalaureateTrack.MEDICINE_LIFE))
        assertFalse(CurriculumFilter.matchesLesson(g2History, EducationSystem.THANAWEya, Grade.SECOND, Track.SCIENCE, BaccalaureateTrack.MEDICINE_LIFE))
    }

    @Test
    fun mathAndLiteraryTracksAreStrictlyIsolated() {
        val g3Biology = Exam(id = "e1", title = "أحياء", subject = "الأحياء", grade = Grade.THIRD.name, track = Track.SCIENCE.name)
        val g3Math = Exam(id = "e2", title = "استاتيكا", subject = "الرياضيات", grade = Grade.THIRD.name, track = Track.MATH.name)
        val g3Physics = Exam(id = "e3", title = "فيزياء", subject = "الفيزياء", grade = Grade.THIRD.name, track = Track.SCIENCE.name)

        assertFalse(CurriculumFilter.matchesExam(g3Biology, EducationSystem.THANAWEya, Grade.THIRD, Track.MATH, BaccalaureateTrack.ENGINEERING_CS))
        assertTrue(CurriculumFilter.matchesExam(g3Math, EducationSystem.THANAWEya, Grade.THIRD, Track.MATH, BaccalaureateTrack.ENGINEERING_CS))
        assertFalse(CurriculumFilter.matchesExam(g3Physics, EducationSystem.THANAWEya, Grade.THIRD, Track.LITERARY, BaccalaureateTrack.ARTS_HUMANITIES))
    }

    @Test
    fun baccalaureateElectiveExcludesUnselectedSubject() {
        val medPhysics = CurriculumFilter.allowedSubjects(
            system = EducationSystem.BACCALAUREATE,
            grade = Grade.SECOND,
            track = Track.SCIENCE,
            bacTrack = BaccalaureateTrack.MEDICINE_LIFE,
            selectedBacElective = "الفيزياء",
        )
        assertTrue("الفيزياء" in medPhysics)
        assertFalse("الرياضيات" in medPhysics)

        val engCs = CurriculumFilter.allowedSubjects(
            system = EducationSystem.BACCALAUREATE,
            grade = Grade.SECOND,
            track = Track.MATH,
            bacTrack = BaccalaureateTrack.ENGINEERING_CS,
            selectedBacElective = "البرمجة والذكاء الاصطناعي",
        )
        assertTrue("البرمجة والذكاء الاصطناعي" in engCs)
        assertFalse("الكيمياء" in engCs)
    }

    @Test
    fun libraryItemsAndShortsEnforceBothGradeAndSubject() {
        val pdfMathG2 = LibraryItem(id = "p1", title = "رياضة", subject = "الرياضيات", grade = Grade.SECOND.name)
        val pdfBioG2 = LibraryItem(id = "p2", title = "أحياء", subject = "الأحياء", grade = Grade.SECOND.name)
        val pdfBioG3 = LibraryItem(id = "p3", title = "أحياء 3", subject = "الأحياء", grade = Grade.THIRD.name)
        val pdfGeneral = LibraryItem(id = "p4", title = "تنظيم وقت", subject = "مراجعة عامة", grade = "ALL")

        assertFalse(CurriculumFilter.matchesLibraryItem(pdfMathG2, EducationSystem.THANAWEya, Grade.SECOND, Track.SCIENCE, BaccalaureateTrack.MEDICINE_LIFE))
        assertTrue(CurriculumFilter.matchesLibraryItem(pdfBioG2, EducationSystem.THANAWEya, Grade.SECOND, Track.SCIENCE, BaccalaureateTrack.MEDICINE_LIFE))
        assertFalse(CurriculumFilter.matchesLibraryItem(pdfBioG3, EducationSystem.THANAWEya, Grade.SECOND, Track.SCIENCE, BaccalaureateTrack.MEDICINE_LIFE))
        assertTrue(CurriculumFilter.matchesLibraryItem(pdfGeneral, EducationSystem.THANAWEya, Grade.SECOND, Track.SCIENCE, BaccalaureateTrack.MEDICINE_LIFE))

        val shortPhysicsG2 = StudyShort(id = "s1", title = "قانون أوم", subject = "الفيزياء", grade = Grade.SECOND.name)
        val shortHistoryG2 = StudyShort(id = "s2", title = "حملة فرنسية", subject = "التاريخ", grade = Grade.SECOND.name)
        val shortPhysicsG1 = StudyShort(id = "s3", title = "كمية التحرك", subject = "الفيزياء", grade = Grade.FIRST.name)

        assertTrue(CurriculumFilter.matchesShort(shortPhysicsG2, EducationSystem.THANAWEya, Grade.SECOND, Track.SCIENCE, BaccalaureateTrack.MEDICINE_LIFE))
        assertFalse(CurriculumFilter.matchesShort(shortHistoryG2, EducationSystem.THANAWEya, Grade.SECOND, Track.SCIENCE, BaccalaureateTrack.MEDICINE_LIFE))
        assertFalse(CurriculumFilter.matchesShort(shortPhysicsG1, EducationSystem.THANAWEya, Grade.SECOND, Track.SCIENCE, BaccalaureateTrack.MEDICINE_LIFE))
    }

    @Test
    fun pdfResolversSupportDriveFormatsAndRejectInsecureHttp() {
        val sampleId = "1AbCdEfGhIjKlMnOpQrStUvWxYz"
        assertEquals(
            "https://drive.google.com/uc?export=download&id=$sampleId",
            OfflineMediaManager.resolveDirectPdfDownloadUrl("https://drive.google.com/file/d/$sampleId/view?usp=sharing"),
        )
        assertEquals(
            "https://drive.google.com/file/d/$sampleId/preview",
            OfflineMediaManager.resolvePdfEmbedPreviewUrl("https://drive.google.com/open?id=$sampleId"),
        )
        assertEquals(
            "https://drive.google.com/file/d/$sampleId/preview",
            OfflineMediaManager.resolvePdfEmbedPreviewUrl("https://drive.google.com/uc?export=download&id=$sampleId"),
        )
        assertTrue(
            OfflineMediaManager.resolvePdfEmbedPreviewUrl("https://example.com/booklets/physics.pdf")
                .orEmpty()
                .startsWith("https://docs.google.com/gview?embedded=true&url="),
        )
        assertNull(OfflineMediaManager.resolveDirectPdfDownloadUrl("http://example.com/insecure.pdf"))
        assertNull(OfflineMediaManager.resolvePdfEmbedPreviewUrl("http://example.com/insecure.pdf"))
    }
}
