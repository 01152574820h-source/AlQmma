package com.example.data

import java.util.Locale

/**
 * Pure Kotlin tool executor bound to the student's live app context.
 * Strictly enforces grade and track isolation on every search/summary tool
 * so a student never sees lessons, exams, or shorts outside their scope.
 */
object AiAgentToolExecutor {

    fun matchesStudentGrade(itemGrade: String, studentGrade: Grade): Boolean {
        val g = itemGrade.trim().uppercase(Locale.ROOT)
        return g == "ALL" || g == studentGrade.name || g.isBlank()
    }

    fun matchesStudentTrack(itemTrack: String, studentTrack: Track): Boolean {
        val t = itemTrack.trim().uppercase(Locale.ROOT)
        return t == "GENERAL" || t == "ALL" || t == studentTrack.name || t.isBlank()
    }

    fun scopedLessons(ctx: AgentAppContext): List<Lesson> =
        ctx.lessons.filter {
            it.visibility == "PUBLISHED" &&
                matchesStudentGrade(it.grade, ctx.grade) &&
                matchesStudentTrack(it.track, ctx.track)
        }

    fun scopedExams(ctx: AgentAppContext): List<Exam> =
        ctx.exams.filter {
            it.visibility == "PUBLISHED" &&
                matchesStudentGrade(it.grade, ctx.grade) &&
                matchesStudentTrack(it.track, ctx.track)
        }

    fun scopedLibrary(ctx: AgentAppContext): List<LibraryItem> =
        ctx.library.filter {
            it.visibility == "PUBLISHED" &&
                matchesStudentGrade(it.grade, ctx.grade)
        }

    fun scopedShorts(ctx: AgentAppContext): List<StudyShort> =
        ctx.shorts.filter {
            it.visibility == "PUBLISHED" &&
                matchesStudentGrade(it.grade, ctx.grade) &&
                matchesStudentTrack(it.track, ctx.track)
        }

    private fun tokenize(query: String): List<String> =
        query.trim()
            .lowercase(Locale.ROOT)
            .split(Regex("[\\s،,.؛:/\\-_]+"))
            .filter { it.length >= 2 }

    private fun scoreMatch(haystack: String, tokens: List<String>): Int {
        if (tokens.isEmpty()) return 1
        val lower = haystack.lowercase(Locale.ROOT)
        return tokens.count { lower.contains(it) }
    }

    fun executeDeterministic(
        tool: AgentToolType,
        rawInput: String,
        ctx: AgentAppContext,
    ): ToolExecutionResult {
        val tokens = tokenize(rawInput)
        return when (tool) {
            AgentToolType.STUDENT_CONTEXT -> executeStudentContext(ctx)
            AgentToolType.COURSE_SEARCH -> executeCourseSearch(tokens, ctx)
            AgentToolType.LESSON_SEARCH -> executeLessonSearch(rawInput, tokens, ctx)
            AgentToolType.TEACHER_SEARCH -> executeTeacherSearch(rawInput, tokens, ctx)
            AgentToolType.CONTENT_SEARCH -> executeContentSearch(rawInput, tokens, ctx)
            AgentToolType.LEARNING_PROGRESS -> executeLearningProgress(ctx)
            AgentToolType.NOTIFICATION_MANAGER -> executeNotificationManager(rawInput, ctx)
            AgentToolType.QUIZ_GENERATOR,
            AgentToolType.ANSWER_EVALUATOR,
            AgentToolType.STUDY_PLANNER,
            AgentToolType.PDF_ANALYZER -> ToolExecutionResult(
                summary = "أداة ذكية جاهزة للتنفيذ عبر Gemini",
                detailText = rawInput.ifBlank { tool.labelAr },
            )
        }
    }

    private fun executeStudentContext(ctx: AgentAppContext): ToolExecutionResult {
        val p = ctx.profile
        val name = p?.displayName?.ifBlank { "الطالب" } ?: "الطالب"
        val plan = p?.planEnum?.labelAr ?: PlanTier.FREE.labelAr
        val activeTasks = ctx.tasks.count { !it.completed }
        val summary = "الصف: ${ctx.grade.labelAr} • الشعبة: ${ctx.track.labelAr} • الباقة: $plan"
        val detail = buildString {
            appendLine("اسم الطالب: $name")
            appendLine("الصف الدراسي: ${ctx.grade.labelAr}")
            appendLine("الشعبة/المسار: ${ctx.track.labelAr}")
            appendLine("الاشتراك: $plan")
            appendLine("النقاط (XP): ${p?.xp ?: 0}")
            appendLine("سلسلة المذاكرة: ${p?.streakDays ?: 0} يوم")
            appendLine("المهام غير المكتملة: $activeTasks")
            appendLine("المدرسون المتابَعون: ${ctx.followedTeachers.size}")
        }.trim()
        return ToolExecutionResult(summary = summary, detailText = detail)
    }

    private fun executeCourseSearch(tokens: List<String>, ctx: AgentAppContext): ToolExecutionResult {
        val lessons = scopedLessons(ctx)
        val grouped = lessons.groupBy { it.subject }
        val filtered = if (tokens.isEmpty()) {
            grouped
        } else {
            grouped.filter { (subj, list) ->
                scoreMatch(subj, tokens) > 0 || list.any { scoreMatch("${it.unitName} ${it.title}", tokens) > 0 }
            }.ifEmpty { grouped }
        }
        val summary = if (filtered.isEmpty()) {
            "لا توجد مواد منشورة مطابقة لـ ${ctx.grade.labelAr}"
        } else {
            "تم العثور على ${filtered.size} مادة بإجمالي ${filtered.values.sumOf { it.size }} درس لـ ${ctx.grade.labelAr}"
        }
        val detail = filtered.entries.take(8).joinToString("\n") { (subject, items) ->
            val units = items.map { it.unitName }.filter { it.isNotBlank() }.distinct().take(4).joinToString("، ")
            "- $subject (${items.size} دروس)${if (units.isNotBlank()) ": $units" else ""}"
        }.ifBlank { "لا توجد مواد متاحة حالياً." }
        return ToolExecutionResult(summary = summary, detailText = detail)
    }

    private fun executeLessonSearch(
        rawInput: String,
        tokens: List<String>,
        ctx: AgentAppContext,
    ): ToolExecutionResult {
        val lessons = scopedLessons(ctx)
        val ranked = lessons
            .map { it to scoreMatch("${it.title} ${it.subject} ${it.unitName} ${it.teacherName} ${it.summary}", tokens) }
            .filter { if (tokens.isEmpty()) true else it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(5)
        val summary = if (ranked.isEmpty()) {
            "لم يُعثر على دروس مطابقة لـ «${rawInput.ifBlank { "طلبك" }}» في ${ctx.grade.labelAr}"
        } else {
            "تم العثور على ${ranked.size} درس مطابق في ${ctx.grade.labelAr}"
        }
        val detail = ranked.joinToString("\n") { lesson ->
            val status = if (lesson.id in ctx.watchedLessonIds) "مكتمل" else "متاح"
            "- ${lesson.title} | ${lesson.subject} | ${lesson.teacherName} | ${lesson.durationMinutes} د | $status"
        }.ifBlank { "لا توجد دروس مطابقة." }
        return ToolExecutionResult(
            summary = summary,
            detailText = detail,
            matchedLessons = ranked,
        )
    }

    private fun executeTeacherSearch(
        rawInput: String,
        tokens: List<String>,
        ctx: AgentAppContext,
    ): ToolExecutionResult {
        val lessons = scopedLessons(ctx)
        val shorts = scopedShorts(ctx)
        val library = scopedLibrary(ctx)
        val allNames = (lessons.map { it.teacherName } + shorts.map { it.teacherName } + library.map { it.teacherName })
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinct()
        val matched = allNames
            .map { name ->
                val subj = lessons.firstOrNull { it.teacherName.equals(name, true) }?.subject
                    ?: shorts.firstOrNull { it.teacherName.equals(name, true) }?.subject
                    ?: library.firstOrNull { it.teacherName.equals(name, true) }?.subject
                    ?: "عام"
                Triple(name, subj, scoreMatch("$name $subj", tokens))
            }
            .filter { if (tokens.isEmpty()) true else it.third > 0 }
            .sortedByDescending { it.third }
            .take(6)

        val summary = if (matched.isEmpty()) {
            "لم يُعثر على مدرسين مطابقين لـ «${rawInput.ifBlank { "طلبك" }}»"
        } else {
            "تم العثور على ${matched.size} مدرّس متاح لـ ${ctx.grade.labelAr}"
        }
        val detail = matched.joinToString("\n") { (name, subj, _) ->
            val lCount = lessons.count { it.teacherName.equals(name, true) }
            val followed = if (name in ctx.followedTeachers) "متابَع" else "غير متابَع"
            "- $name | $subj | $lCount دروس | $followed"
        }.ifBlank { "لا يوجد مدرسون منشورون لهذا الصف حالياً." }
        return ToolExecutionResult(
            summary = summary,
            detailText = detail,
            matchedTeachers = matched.map { it.first },
        )
    }

    private fun executeContentSearch(
        rawInput: String,
        tokens: List<String>,
        ctx: AgentAppContext,
    ): ToolExecutionResult {
        val exams = scopedExams(ctx)
            .filter { tokens.isEmpty() || scoreMatch("${it.title} ${it.subject} ${it.unitName}", tokens) > 0 }
            .take(3)
        val pdfs = scopedLibrary(ctx)
            .filter { tokens.isEmpty() || scoreMatch("${it.title} ${it.subject} ${it.description}", tokens) > 0 }
            .take(3)
        val shorts = scopedShorts(ctx)
            .filter { tokens.isEmpty() || scoreMatch("${it.title} ${it.subject} ${it.keyTakeaway}", tokens) > 0 }
            .take(3)

        val total = exams.size + pdfs.size + shorts.size
        val summary = if (total == 0) {
            "لا يوجد محتوى إضافي مطابق لـ «${rawInput.ifBlank { "بحثك" }}» في ${ctx.grade.labelAr}"
        } else {
            "عُثر على ${exams.size} امتحان، ${pdfs.size} ملزمة PDF، و${shorts.size} ريل"
        }
        val detail = buildString {
            if (exams.isNotEmpty()) {
                appendLine("الامتحانات:")
                exams.forEach { appendLine("- ${it.title} (${it.subject} - ${it.durationMinutes} د)") }
            }
            if (pdfs.isNotEmpty()) {
                appendLine("ملازم PDF:")
                pdfs.forEach { appendLine("- ${it.title} (${it.subject} - ${it.pagesCount} صفحة)") }
            }
            if (shorts.isNotEmpty()) {
                appendLine("فيديوهات Shorts:")
                shorts.forEach { appendLine("- ${it.title} (${it.subject} - ${it.durationSec} ث)") }
            }
        }.trim().ifBlank { "لا توجد نتائج مطابقة حالياً." }
        return ToolExecutionResult(summary = summary, detailText = detail)
    }

    private fun executeLearningProgress(ctx: AgentAppContext): ToolExecutionResult {
        val lessons = scopedLessons(ctx)
        val completed = lessons.count { it.id in ctx.watchedLessonIds }
        val remaining = (lessons.size - completed).coerceAtLeast(0)
        val completionPct = if (lessons.isEmpty()) 0 else ((completed * 100) / lessons.size)
        val recentAttempts = ctx.attempts.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(5)
        val avgPercent = if (recentAttempts.isEmpty()) 0 else recentAttempts.map { it.percent.toInt() }.average().toInt()
        val weakestSubject = recentAttempts
            .groupBy { it.subject }
            .mapValues { (_, list) -> list.map { it.percent }.average() }
            .minByOrNull { it.value }
            ?.key

        val pendingTasks = ctx.tasks.count { !it.completed }
        val summary = "الإنجاز: $completionPct% ($completed/${lessons.size}) • متوسط الامتحانات: $avgPercent%"
        val detail = buildString {
            appendLine("الدروس المكتملة: $completed من ${lessons.size} (متبقي: $remaining)")
            appendLine("إجمالي محاولات الامتحانات المسجلة: ${ctx.attempts.size}")
            appendLine("متوسط آخر ${recentAttempts.size} امتحانات: $avgPercent%")
            if (!weakestSubject.isNullOrBlank()) {
                appendLine("أكثر مادة تحتاج مراجعة حسب النتائج: $weakestSubject")
            }
            appendLine("مهام المذاكرة المتبقية: $pendingTasks")
            val nextLesson = lessons.firstOrNull { it.id !in ctx.watchedLessonIds }
            if (nextLesson != null) {
                appendLine("الدرس المقترح التالي: ${nextLesson.title} (${nextLesson.subject})")
            }
        }.trim()
        return ToolExecutionResult(
            summary = summary,
            detailText = detail,
            matchedLessons = lessons.filter { it.id !in ctx.watchedLessonIds }.take(3),
        )
    }

    private fun executeNotificationManager(rawInput: String, ctx: AgentAppContext): ToolExecutionResult {
        val unread = ctx.notifications.filter { it.isUnread }
        val lower = rawInput.lowercase(Locale.ROOT)
        val wantsMarkRead = lower.contains("قراءة") ||
            lower.contains("مقروء") ||
            lower.contains("اقرأ") ||
            lower.contains("علّم") ||
            lower.contains("تصفير") ||
            lower.contains("إخفاء") ||
            lower.contains("مسح") ||
            lower.contains("mark") ||
            lower.contains("read") ||
            lower.contains("clear")

        val summary = if (unread.isEmpty()) {
            "لا توجد إشعارات غير مقروءة حالياً"
        } else {
            "لديك ${unread.size} إشعار غير مقروء"
        }
        val detail = if (unread.isEmpty()) {
            "كل الإشعارات مقروءة."
        } else {
            unread.take(6).joinToString("\n") { "- [${it.category}] ${it.title}" }
        }
        val approval = if (wantsMarkRead && unread.isNotEmpty()) {
            AgentApprovalAction.MarkNotificationsRead(unread.size)
        } else {
            null
        }
        return ToolExecutionResult(
            summary = summary,
            detailText = detail,
            approvalAction = approval,
        )
    }

    /**
     * Classifies error codes cleanly for non-PII AI usage telemetry.
     */
    fun classifyErrorCode(rawMessage: String?): String {
        val msg = rawMessage.orEmpty().lowercase(Locale.ROOT)
        return when {
            "app check" in msg || "appcheck" in msg -> "APP_CHECK_403"
            "403" in msg || "permission" in msg -> "PERMISSION_403"
            "429" in msg || "quota" in msg || "resource_exhausted" in msg -> "QUOTA_429"
            "timeout" in msg || "deadline" in msg -> "TIMEOUT"
            "503" in msg || "unavailable" in msg -> "UNAVAILABLE_503"
            "504" in msg -> "GATEWAY_504"
            "400" in msg || "invalid" in msg -> "INVALID_400"
            "network" in msg || "resolve host" in msg -> "NETWORK"
            msg.isBlank() -> "UNKNOWN"
            else -> "AI_ERROR"
        }
    }

    /**
     * Never retry client/auth/permission errors (400/401/403/App Check).
     */
    fun isRetryableErrorCode(code: String): Boolean =
        code in setOf("QUOTA_429", "TIMEOUT", "UNAVAILABLE_503", "GATEWAY_504", "NETWORK")
}
