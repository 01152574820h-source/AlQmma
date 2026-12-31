package com.example

import com.example.data.AgentAppContext
import com.example.data.AgentApprovalAction
import com.example.data.AgentNotificationSummary
import com.example.data.AgentStepStatus
import com.example.data.AgentTaskPlan
import com.example.data.AgentToolType
import com.example.data.AiAgentSchemas
import com.example.data.AiAgentToolExecutor
import com.example.data.AiUsageLog
import com.example.data.Exam
import com.example.data.ExamAttempt
import com.example.data.Grade
import com.example.data.Lesson
import com.example.data.LibraryItem
import com.example.data.NibrasMessage
import com.example.data.StudyShort
import com.example.data.StudyTask
import com.example.data.Track
import com.example.data.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UltraUpgradeTest {

    private fun sampleContext(): AgentAppContext {
        val profile = UserProfile(
            userId = "u1",
            displayName = "يوسف",
            grade = Grade.FIRST.name,
            track = Track.GENERAL.name,
            xp = 450,
            streakDays = 5,
        )
        val lessons = listOf(
            Lesson(
                id = "l_first",
                title = "الحركة بعجلة منتظمة",
                subject = "الفيزياء",
                unitName = "الحركة الخطية",
                teacherName = "أ. محمود",
                grade = Grade.FIRST.name,
                track = Track.GENERAL.name,
                durationMinutes = 35,
                visibility = "PUBLISHED",
            ),
            Lesson(
                id = "l_third",
                title = "قانون كيرشوف الثاني",
                subject = "الفيزياء",
                unitName = "الكهربية",
                teacherName = "أ. سامي",
                grade = Grade.THIRD.name,
                track = Track.SCIENCE.name,
                durationMinutes = 50,
                visibility = "PUBLISHED",
            ),
            Lesson(
                id = "l_draft",
                title = "مسودة درس أولى",
                subject = "الكيمياء",
                unitName = "الأولى",
                teacherName = "أ. كريم",
                grade = Grade.FIRST.name,
                track = Track.GENERAL.name,
                durationMinutes = 20,
                visibility = "DRAFT",
            ),
        )
        val exams = listOf(
            Exam(id = "e_first", title = "امتحان الحركة", subject = "الفيزياء", grade = Grade.FIRST.name, track = Track.GENERAL.name, visibility = "PUBLISHED"),
            Exam(id = "e_third", title = "امتحان كهربية ثالثة", subject = "الفيزياء", grade = Grade.THIRD.name, track = Track.SCIENCE.name, visibility = "PUBLISHED"),
        )
        val library = listOf(
            LibraryItem(id = "lib_all", title = "ملخص الفيزياء", subject = "الفيزياء", grade = "ALL", teacherName = "أ. محمود", pagesCount = 12, visibility = "PUBLISHED"),
            LibraryItem(id = "lib_third", title = "مذكرة ثالثة", subject = "الفيزياء", grade = Grade.THIRD.name, teacherName = "أ. سامي", pagesCount = 40, visibility = "PUBLISHED"),
        )
        val shorts = listOf(
            StudyShort(id = "s_first", title = "تركاية العجلة", subject = "الفيزياء", grade = Grade.FIRST.name, track = Track.GENERAL.name, teacherName = "أ. محمود", durationSec = 45, visibility = "PUBLISHED"),
            StudyShort(id = "s_third", title = "تركاية كيرشوف", subject = "الفيزياء", grade = Grade.THIRD.name, track = Track.SCIENCE.name, teacherName = "أ. سامي", durationSec = 60, visibility = "PUBLISHED"),
        )
        val attempts = listOf(
            ExamAttempt(id = "a1", examId = "e_first", examTitle = "امتحان الحركة", subject = "الفيزياء", score = 7, totalQuestions = 10, percent = 70, passed = true),
        )
        val tasks = listOf(
            StudyTask(id = "t1", title = "حل تدريبات العجلة", subject = "الفيزياء", completed = false),
        )
        val notifications = listOf(
            AgentNotificationSummary("n1", "تم نشر درس جديد", isUnread = true, category = "الدروس"),
            AgentNotificationSummary("n2", "إشعار مقروء", isUnread = false, category = "إعلان"),
        )
        return AgentAppContext(
            profile = profile,
            lessons = lessons,
            exams = exams,
            library = library,
            shorts = shorts,
            attempts = attempts,
            tasks = tasks,
            notifications = notifications,
            watchedLessonIds = setOf("l_first"),
            followedTeachers = setOf("أ. محمود"),
        )
    }

    @Test
    fun allElevenAgentToolsAreDefined() {
        assertEquals(11, AgentToolType.entries.size)
        assertEquals(AgentToolType.COURSE_SEARCH, AgentToolType.fromId("CourseSearch"))
        assertEquals(AgentToolType.PDF_ANALYZER, AgentToolType.fromId("PDFAnalyzer"))
        assertEquals(AgentToolType.NOTIFICATION_MANAGER, AgentToolType.fromId("NotificationManager"))
    }

    @Test
    fun lessonAndContentSearchEnforceStrictGradeAndPublishedIsolation() {
        val ctx = sampleContext()
        val lessonRes = AiAgentToolExecutor.executeDeterministic(AgentToolType.LESSON_SEARCH, "فيزياء", ctx)
        assertEquals(1, lessonRes.matchedLessons.size)
        assertEquals("l_first", lessonRes.matchedLessons.first().id)

        val contentRes = AiAgentToolExecutor.executeDeterministic(AgentToolType.CONTENT_SEARCH, "فيزياء", ctx)
        assertTrue(contentRes.detailText.contains("امتحان الحركة"))
        assertFalse(contentRes.detailText.contains("كهربية ثالثة"))
        assertTrue(contentRes.detailText.contains("ملخص الفيزياء"))
        assertFalse(contentRes.detailText.contains("مذكرة ثالثة"))
        assertTrue(contentRes.detailText.contains("تركاية العجلة"))
        assertFalse(contentRes.detailText.contains("تركاية كيرشوف"))
    }

    @Test
    fun teacherSearchAndLearningProgressUseRealScopedData() {
        val ctx = sampleContext()
        val teacherRes = AiAgentToolExecutor.executeDeterministic(AgentToolType.TEACHER_SEARCH, "", ctx)
        assertTrue(teacherRes.matchedTeachers.contains("أ. محمود"))
        assertFalse(teacherRes.matchedTeachers.contains("أ. سامي"))

        val progressRes = AiAgentToolExecutor.executeDeterministic(AgentToolType.LEARNING_PROGRESS, "", ctx)
        assertTrue(progressRes.summary.contains("100%"))
        assertTrue(progressRes.detailText.contains("70%"))
        assertTrue(progressRes.detailText.contains("الفيزياء"))
    }

    @Test
    fun notificationManagerGatesMutatingMarkReadBehindApproval() {
        val ctx = sampleContext()
        val readOnly = AiAgentToolExecutor.executeDeterministic(AgentToolType.NOTIFICATION_MANAGER, "اعرض إشعاراتي", ctx)
        assertNull(readOnly.approvalAction)
        assertTrue(readOnly.summary.contains("1"))

        val markRead = AiAgentToolExecutor.executeDeterministic(AgentToolType.NOTIFICATION_MANAGER, "ميّز الإشعارات كمقروءة", ctx)
        assertNotNull(markRead.approvalAction)
        assertTrue(markRead.approvalAction is AgentApprovalAction.MarkNotificationsRead)
        assertEquals(1, (markRead.approvalAction as AgentApprovalAction.MarkNotificationsRead).count)
    }

    @Test
    fun errorClassifierNeverRetriesAuthOrAppCheckErrors() {
        assertEquals("APP_CHECK_403", AiAgentToolExecutor.classifyErrorCode("Firebase App Check token invalid"))
        assertFalse(AiAgentToolExecutor.isRetryableErrorCode("APP_CHECK_403"))
        assertFalse(AiAgentToolExecutor.isRetryableErrorCode("PERMISSION_403"))
        assertFalse(AiAgentToolExecutor.isRetryableErrorCode("INVALID_400"))

        assertEquals("QUOTA_429", AiAgentToolExecutor.classifyErrorCode("HTTP 429 quota exceeded"))
        assertTrue(AiAgentToolExecutor.isRetryableErrorCode("QUOTA_429"))
        assertTrue(AiAgentToolExecutor.isRetryableErrorCode("TIMEOUT"))
        assertTrue(AiAgentToolExecutor.isRetryableErrorCode("UNAVAILABLE_503"))
    }

    @Test
    fun planAndMessagesSerializationRoundTripCleanly() {
        val rawPlan = """
            {
              "summary": "خطة مراجعة سريعة",
              "steps": [
                {"tool": "LearningProgress", "input": "", "reason": "فحص التقدم", "requiresApproval": false},
                {"tool": "StudyPlanner", "input": "فيزياء", "reason": "إنشاء خطة", "requiresApproval": false}
              ]
            }
        """.trimIndent()
        val (summary, steps) = AiAgentSchemas.parsePlanJson(rawPlan, "مراجعة")
        assertEquals("خطة مراجعة سريعة", summary)
        assertEquals(2, steps.size)
        // StudyPlanner must ALWAYS enforce approval gating even if model emits requiresApproval=false
        assertTrue(steps[1].requiresApproval)

        val plan = AgentTaskPlan(taskId = "t1", goal = "مراجعة", status = "RUNNING", steps = steps)
        val restoredSteps = AgentTaskPlan.stepsFromJson(plan.stepsToJson())
        assertEquals(2, restoredSteps.size)
        assertEquals(AgentStepStatus.PENDING, restoredSteps[0].status)

        val msgs = listOf(NibrasMessage("m1", true, "سؤال"), NibrasMessage("m2", false, "جواب"))
        val restoredMsgs = AiAgentSchemas.deserializeMessages(AiAgentSchemas.serializeMessages(msgs))
        assertEquals(2, restoredMsgs.size)
        assertEquals("جواب", restoredMsgs[1].text)
    }

    @Test
    fun usageLogModelDefaultsAreNonPiiSafe() {
        val log = AiUsageLog(
            userId = "u1",
            feature = "AGENT_PLAN",
            modelName = "gemini-4-hydrogen",
            status = "SUCCESS",
            latencyMs = 1200L,
            grade = Grade.THIRD.name,
        )
        assertEquals("AGENT_PLAN", log.feature)
        assertEquals("", log.errorCode)
    }
}
