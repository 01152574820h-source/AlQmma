package com.example

import com.example.core.NetworkStatus
import com.example.data.AdminAuditLog
import com.example.data.Announcement
import com.example.data.AppNotificationCategory
import com.example.data.BaccalaureateTrack
import com.example.data.EducationSystem
import com.example.data.Exam
import com.example.data.Grade
import com.example.data.Lesson
import com.example.data.LibraryItem
import com.example.data.NotificationCenterEngine
import com.example.data.NotificationPreferences
import com.example.data.StudyShort
import com.example.data.SupportTicket
import com.example.data.TeachersAggregator
import com.example.data.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Part02UpgradeTest {

    @Test
    fun notificationCenter_deduplicatesRespectsPreferencesAndDismissal() {
        val announcements = listOf(
            Announcement(id = "a1", title = "تحديث جديد للمنصة", body = "إضافة مركز الإشعارات"),
        )
        val lessons = listOf(
            Lesson(id = "l1", title = "الحركة التوافقية", subject = "الفيزياء", teacherName = "أ. كيرلس"),
        )
        val library = listOf(
            LibraryItem(id = "p1", title = "مراجعة الفصل الأول", subject = "الفيزياء", teacherName = "أ. كيرلس"),
        )
        val exams = listOf(
            Exam(id = "e1", title = "اختبار الوحدة الأولى", subject = "الفيزياء"),
        )
        val tickets = listOf(
            SupportTicket(id = "t1", subject = "كود الاشتراك", adminReply = "تم التفعيل بنجاح"),
            SupportTicket(id = "t2", subject = "بانتظار الرد", adminReply = ""),
        )

        val all = NotificationCenterEngine.buildNotifications(
            announcements = announcements,
            lessons = lessons,
            library = library,
            exams = exams,
            tickets = tickets,
            questions = emptyList(),
            preferences = NotificationPreferences(lecturesEnabled = true, pdfsEnabled = true, examsEnabled = true, adminEnabled = true, appUpdatesEnabled = true),
            readIds = setOf("les_l1"),
            dismissedIds = setOf("pdf_p1"),
        )

        assertFalse(all.any { it.id == "pdf_p1" })
        assertTrue(all.first { it.id == "les_l1" }.isRead)
        assertFalse(all.any { it.id == "tkt_t2" })
        assertTrue(all.any { it.id == "tkt_t1" })
        assertTrue(all.any { it.id == "ann_a1" && it.category == AppNotificationCategory.APP_UPDATE })
        assertEquals(all.map { it.id }.distinct().size, all.size)

        val noLectures = NotificationCenterEngine.buildNotifications(
            announcements = announcements,
            lessons = lessons,
            library = library,
            exams = exams,
            tickets = tickets,
            questions = emptyList(),
            preferences = NotificationPreferences(lecturesEnabled = false),
            readIds = emptySet(),
            dismissedIds = emptySet(),
        )
        assertFalse(noLectures.any { it.category == AppNotificationCategory.LECTURE })
    }

    @Test
    fun teachersAggregator_groupsRealContentAndEnforcesGradeScope() {
        val lessons = listOf(
            Lesson(id = "l3", title = "الفيزياء الحديثة", subject = "الفيزياء", grade = Grade.THIRD.name, track = Track.SCIENCE.name, teacherName = "أ. محمود"),
            Lesson(id = "l1", title = "أساسيات الفيزياء", subject = "الفيزياء", grade = Grade.FIRST.name, track = Track.GENERAL.name, teacherName = "أ. سامي"),
        )
        val library = listOf(
            LibraryItem(id = "p3", title = "ملخص فيزياء", subject = "الفيزياء", grade = Grade.THIRD.name, teacherName = "أ. محمود"),
        )
        val shorts = listOf(
            StudyShort(id = "s3", title = "تركة سريعة", subject = "الفيزياء", grade = Grade.THIRD.name, track = Track.SCIENCE.name, teacherName = "أ. محمود"),
        )

        val scoped = TeachersAggregator.buildTeachers(
            lessons = lessons,
            library = library,
            shorts = shorts,
            onlyStudentScope = true,
            system = EducationSystem.THANAWEya,
            grade = Grade.THIRD,
            track = Track.SCIENCE,
            bacTrack = BaccalaureateTrack.MEDICINE_LIFE,
        )

        assertEquals(1, scoped.size)
        assertEquals("أ. محمود", scoped.first().name)
        assertEquals(3, scoped.first().totalItems)
        assertEquals("الفيزياء", scoped.first().primarySubject)
    }

    @Test
    fun networkStatus_labelsCorrectly() {
        assertEquals("غير متصل بالإنترنت", NetworkStatus(isOnline = false, isMetered = false).statusLabelAr)
        assertEquals("متصل عبر بيانات الهاتف", NetworkStatus(isOnline = true, isMetered = true).statusLabelAr)
        assertEquals("متصل بشبكة Wi-Fi", NetworkStatus(isOnline = true, isMetered = false).statusLabelAr)
    }

    @Test
    fun adminAuditLog_defaultsAreSafe() {
        val log = AdminAuditLog(action = "CREATE_LESSON", targetType = "LESSON", summary = "تمت الإضافة")
        assertEquals("", log.id)
        assertEquals("CREATE_LESSON", log.action)
    }
}
