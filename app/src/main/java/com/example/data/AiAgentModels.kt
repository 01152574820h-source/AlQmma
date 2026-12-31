package com.example.data

import org.json.JSONArray
import org.json.JSONObject

enum class AgentMode(val labelAr: String) {
    AGENT("الوكيل الذكي"),
    CHAT("محادثة وشرح"),
    PDF("تحليل PDF"),
}

enum class AgentToolType(
    val id: String,
    val labelAr: String,
    val descriptionAr: String,
    val isAiGenerative: Boolean = false,
    val isMutating: Boolean = false,
) {
    COURSE_SEARCH(
        id = "CourseSearch",
        labelAr = "بحث المواد والوحدات",
        descriptionAr = "يبحث في المواد والوحدات المناسبة لصف الطالب وشعبته",
    ),
    LESSON_SEARCH(
        id = "LessonSearch",
        labelAr = "بحث الدروس",
        descriptionAr = "يعثر على الدروس المنشورة المطابقة لموضوع البحث",
    ),
    STUDENT_CONTEXT(
        id = "StudentContext",
        labelAr = "سياق الطالب",
        descriptionAr = "يقرأ صف الطالب وشعبته ونقاطه ومستوى اشتراكه",
    ),
    QUIZ_GENERATOR(
        id = "QuizGenerator",
        labelAr = "مولّد الاختبارات",
        descriptionAr = "يولّد اختبار اختيار من متعدد مرتبط بالموضوع والصف",
        isAiGenerative = true,
    ),
    ANSWER_EVALUATOR(
        id = "AnswerEvaluator",
        labelAr = "مقيّم الإجابات",
        descriptionAr = "يقيّم إجابة الطالب ويعطي الدرجة والملاحظات التصحيحية",
        isAiGenerative = true,
    ),
    STUDY_PLANNER(
        id = "StudyPlanner",
        labelAr = "مخطط المذاكرة",
        descriptionAr = "يبني خطة مهام مخصصة ويطلب موافقة الطالب قبل إضافتها",
        isAiGenerative = true,
        isMutating = true,
    ),
    PDF_ANALYZER(
        id = "PDFAnalyzer",
        labelAr = "محلل PDF",
        descriptionAr = "يقرأ صفحات ملف PDF المرفق ويلخّصها ويستخرج الأسئلة",
        isAiGenerative = true,
    ),
    TEACHER_SEARCH(
        id = "TeacherSearch",
        labelAr = "بحث المدرسين",
        descriptionAr = "يبحث عن المدرسين المتاحين وموادهم وعدد دروسهم",
    ),
    CONTENT_SEARCH(
        id = "ContentSearch",
        labelAr = "البحث الموحّد",
        descriptionAr = "يبحث في الامتحانات والملفات والريلز المناسبة للصف",
    ),
    LEARNING_PROGRESS(
        id = "LearningProgress",
        labelAr = "تقدم التعلم",
        descriptionAr = "يحلل الدروس المكتملة والمتبقية ونتائج الامتحانات الأخيرة",
    ),
    NOTIFICATION_MANAGER(
        id = "NotificationManager",
        labelAr = "إدارة الإشعارات",
        descriptionAr = "يعرض التنبيهات غير المقروءة ويطلب موافقة الطالب قبل تمييزها كمقروءة",
        isMutating = true,
    ),
    ;

    companion object {
        fun fromId(raw: String): AgentToolType {
            val clean = raw.trim()
            return entries.firstOrNull {
                it.id.equals(clean, ignoreCase = true) ||
                    it.name.equals(clean, ignoreCase = true)
            } ?: CONTENT_SEARCH
        }
    }
}

enum class AgentStepStatus(val labelAr: String) {
    PENDING("قيد الانتظار"),
    RUNNING("جارٍ التنفيذ"),
    RETRYING("إعادة المحاولة"),
    WAITING_APPROVAL("بانتظار موافقتك"),
    DONE("مكتمل"),
    FAILED("تعذّر التنفيذ"),
    SKIPPED("تم التخطي"),
    ;

    companion object {
        fun safeParse(raw: String?): AgentStepStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

data class AgentStep(
    val index: Int,
    val tool: AgentToolType,
    val input: String,
    val reason: String,
    val requiresApproval: Boolean = false,
    val status: AgentStepStatus = AgentStepStatus.PENDING,
    val outputSummary: String = "",
    val errorText: String = "",
    val attempts: Int = 0,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("index", index)
        put("tool", tool.id)
        put("input", input)
        put("reason", reason)
        put("requiresApproval", requiresApproval)
        put("status", status.name)
        put("outputSummary", outputSummary.take(1500))
        put("errorText", errorText.take(400))
        put("attempts", attempts)
    }

    companion object {
        fun fromJson(obj: JSONObject, fallbackIndex: Int = 0): AgentStep = AgentStep(
            index = obj.optInt("index", fallbackIndex),
            tool = AgentToolType.fromId(obj.optString("tool", AgentToolType.CONTENT_SEARCH.id)),
            input = obj.optString("input", ""),
            reason = obj.optString("reason", ""),
            requiresApproval = obj.optBoolean("requiresApproval", false),
            status = AgentStepStatus.safeParse(obj.optString("status", AgentStepStatus.PENDING.name)),
            outputSummary = obj.optString("outputSummary", ""),
            errorText = obj.optString("errorText", ""),
            attempts = obj.optInt("attempts", 0),
        )
    }
}

data class AgentTaskPlan(
    val taskId: String,
    val goal: String,
    val status: String, // PENDING | RUNNING | WAITING_APPROVAL | COMPLETED | FAILED | CANCELLED
    val steps: List<AgentStep>,
    val finalAnswer: String = "",
    val matchedLessons: List<Lesson> = emptyList(),
    val matchedTeachers: List<String> = emptyList(),
    val proposedTasks: List<StudyPlanSuggestion> = emptyList(),
    val updatedAtMs: Long = System.currentTimeMillis(),
) {
    fun stepsToJson(): String {
        val arr = JSONArray()
        steps.forEach { arr.put(it.toJson()) }
        return arr.toString()
    }

    companion object {
        fun stepsFromJson(raw: String): List<AgentStep> = runCatching {
            val arr = JSONArray(raw.ifBlank { "[]" })
            (0 until arr.length()).mapNotNull { idx ->
                arr.optJSONObject(idx)?.let { AgentStep.fromJson(it, idx) }
            }
        }.getOrDefault(emptyList())
    }
}

sealed interface AgentApprovalAction {
    data class ApplyStudyPlan(val tasks: List<StudyPlanSuggestion>) : AgentApprovalAction
    data class MarkNotificationsRead(val count: Int) : AgentApprovalAction
}

data class PendingAgentApproval(
    val taskId: String,
    val stepIndex: Int,
    val title: String,
    val description: String,
    val action: AgentApprovalAction,
)

data class AnswerEvaluationResult(
    val question: String,
    val studentAnswer: String,
    val score: Int,
    val maxScore: Int,
    val verdict: String,
    val strengths: List<String>,
    val gaps: List<String>,
    val improvedAnswer: String,
)

data class AgentNotificationSummary(
    val id: String,
    val title: String,
    val isUnread: Boolean,
    val category: String,
)

data class AgentAppContext(
    val profile: UserProfile?,
    val lessons: List<Lesson> = emptyList(),
    val exams: List<Exam> = emptyList(),
    val library: List<LibraryItem> = emptyList(),
    val shorts: List<StudyShort> = emptyList(),
    val attempts: List<ExamAttempt> = emptyList(),
    val tasks: List<StudyTask> = emptyList(),
    val notifications: List<AgentNotificationSummary> = emptyList(),
    val watchedLessonIds: Set<String> = emptySet(),
    val followedTeachers: Set<String> = emptySet(),
) {
    val grade: Grade get() = profile?.gradeEnum ?: Grade.THIRD
    val track: Track get() = profile?.trackEnum ?: Track.SCIENCE
    val unreadNotificationsCount: Int get() = notifications.count { it.isUnread }
}

data class ToolExecutionResult(
    val summary: String,
    val detailText: String,
    val matchedLessons: List<Lesson> = emptyList(),
    val matchedTeachers: List<String> = emptyList(),
    val approvalAction: AgentApprovalAction? = null,
)
