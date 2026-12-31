package com.example.data

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max

private const val TAG = "NibrasAi"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val TRANSIENT_RETRY_DELAY_MS = 900L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class NibrasMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val imageAttached: Boolean = false,
)

sealed interface NibrasQuizState {
    data object Idle : NibrasQuizState
    data object Loading : NibrasQuizState
    data class Ready(val title: String, val questions: List<ExamQuestion>) : NibrasQuizState
    data class Error(val message: String) : NibrasQuizState
}

sealed interface NibrasFlashcardsState {
    data object Idle : NibrasFlashcardsState
    data object Loading : NibrasFlashcardsState
    data class Ready(val title: String, val cards: List<FlashcardItem>) : NibrasFlashcardsState
    data class Error(val message: String) : NibrasFlashcardsState
}

sealed interface NibrasStudyPlanState {
    data object Idle : NibrasStudyPlanState
    data object Loading : NibrasStudyPlanState
    data class Ready(val summary: String, val tasks: List<StudyPlanSuggestion>) : NibrasStudyPlanState
    data class Error(val message: String) : NibrasStudyPlanState
}

sealed interface NibrasEvalState {
    data object Idle : NibrasEvalState
    data object Loading : NibrasEvalState
    data class Ready(val result: AnswerEvaluationResult) : NibrasEvalState
    data class Error(val message: String) : NibrasEvalState
}

data class AiPersistenceHooks(
    val grade: Grade = Grade.THIRD,
    val onSaveSession: (sessionId: String, title: String, mode: String, messageCount: Int, messagesJson: String, isNew: Boolean) -> Unit = { _, _, _, _, _, _ -> },
    val onSaveTask: (taskId: String, sessionId: String, goal: String, status: String, planJson: String, summary: String) -> Unit = { _, _, _, _, _, _ -> },
    val onLogUsage: (feature: String, modelName: String, status: String, latencyMs: Long, errorCode: String) -> Unit = { _, _, _, _, _ -> },
)

private data class AiRunOutcome<T>(val value: T, val modelUsed: String, val latencyMs: Long)

class NibrasAiViewModel : ViewModel() {
    private val systemPrompt = content {
        text(
            "أنت «نِبراس»، الوكيل التعليمي الذكي لمنصة «القمة» لطلاب المرحلة الثانوية في مصر " +
                "(الأول والثاني والثالث الثانوي). اشرح بأسلوب عربي واضح ومبسّط ودقيق يناسب النظام المصري الحديث، " +
                "واستخدم أمثلة محلولة وخطوات مرقّمة عند حل المسائل. اعتمد فقط على بيانات الطالب والأدوات الحقيقية " +
                "الواردة لك دون اختراع دروس أو مدرسين أو درجات غير موجودة."
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt,
        )

    private val primaryChatModel by lazy { createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackChatModel by lazy { createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Arabic quiz title"),
            "questions" to Schema.array(
                description = "Multiple choice questions",
                items = Schema.obj(
                    properties = mapOf(
                        "text" to Schema.string(description = "Question text in Arabic"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 Arabic answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index 0..3"),
                        "explanation" to Schema.string(description = "Short Arabic explanation"),
                    )
                )
            )
        )
    )

    private val flashcardsSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Arabic deck title"),
            "cards" to Schema.array(
                description = "Flashcards for quick active recall",
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string(description = "Question, term, law, or concept in Arabic"),
                        "back" to Schema.string(description = "Clear concise Arabic answer or formula"),
                    )
                )
            )
        )
    )

    private val studyPlanSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Brief encouraging Arabic overview"),
            "tasks" to Schema.array(
                description = "Actionable study tasks",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short Arabic task title"),
                        "subject" to Schema.string(description = "Egyptian school subject name in Arabic"),
                        "dueLabel" to Schema.string(description = "Day or time label in Arabic e.g. اليوم 6 م"),
                        "priority" to Schema.string(description = "One of LOW, MEDIUM, HIGH"),
                    )
                )
            )
        )
    )

    private fun createJsonModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt,
        )

    private val primaryQuizModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, quizSchema) }
    private val fallbackQuizModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, quizSchema) }

    private val primaryCardsModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, flashcardsSchema) }
    private val fallbackCardsModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, flashcardsSchema) }

    private val primaryPlanModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, studyPlanSchema) }
    private val fallbackPlanModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, studyPlanSchema) }

    private val primaryAgentPlanModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, AiAgentSchemas.agentPlanSchema) }
    private val fallbackAgentPlanModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, AiAgentSchemas.agentPlanSchema) }

    private val primaryEvalModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, AiAgentSchemas.answerEvalSchema) }
    private val fallbackEvalModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, AiAgentSchemas.answerEvalSchema) }

    private val chatHistory = mutableListOf<Content>()
    private var hooks: AiPersistenceHooks = AiPersistenceHooks()
    private var sessionSavedOnce: Boolean = false
    private var lastRequestFingerprint: String = ""
    private var lastRequestAtMs: Long = 0L

    private val _agentMode = MutableStateFlow(AgentMode.AGENT)
    val agentMode: StateFlow<AgentMode> = _agentMode.asStateFlow()

    private val _currentSessionId = MutableStateFlow("sess_${System.currentTimeMillis()}")
    val currentSessionId: StateFlow<String> = _currentSessionId.asStateFlow()

    private val _activePlan = MutableStateFlow<AgentTaskPlan?>(null)
    val activePlan: StateFlow<AgentTaskPlan?> = _activePlan.asStateFlow()

    private val _pendingApproval = MutableStateFlow<PendingAgentApproval?>(null)
    val pendingApproval: StateFlow<PendingAgentApproval?> = _pendingApproval.asStateFlow()

    private val _messages = MutableStateFlow(
        listOf(
            NibrasMessage(
                id = "welcome",
                fromUser = false,
                text = "أهلاً بك في وكيل القمة الذكي (نِبراس)! أستطيع التخطيط وتنفيذ مهام متعددة الخطوات: البحث في دروسك وموادك، تحليل تقدمك وامتحاناتك، تقييم إجاباتك، قراءة ملفات PDF، وتجهيز خطة مذاكرة تُضاف لمهامك بعد موافقتك."
            )
        )
    )
    val messages: StateFlow<List<NibrasMessage>> = _messages.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _quizState = MutableStateFlow<NibrasQuizState>(NibrasQuizState.Idle)
    val quizState: StateFlow<NibrasQuizState> = _quizState.asStateFlow()

    private val _flashcardsState = MutableStateFlow<NibrasFlashcardsState>(NibrasFlashcardsState.Idle)
    val flashcardsState: StateFlow<NibrasFlashcardsState> = _flashcardsState.asStateFlow()

    private val _studyPlanState = MutableStateFlow<NibrasStudyPlanState>(NibrasStudyPlanState.Idle)
    val studyPlanState: StateFlow<NibrasStudyPlanState> = _studyPlanState.asStateFlow()

    private val _evalState = MutableStateFlow<NibrasEvalState>(NibrasEvalState.Idle)
    val evalState: StateFlow<NibrasEvalState> = _evalState.asStateFlow()

    fun attachHooks(newHooks: AiPersistenceHooks) {
        hooks = newHooks
    }

    fun setAgentMode(mode: AgentMode) {
        _agentMode.value = mode
    }

    private fun isDuplicateRecentRequest(key: String): Boolean {
        val now = System.currentTimeMillis()
        if (key == lastRequestFingerprint && (now - lastRequestAtMs) < 1800L) return true
        lastRequestFingerprint = key
        lastRequestAtMs = now
        return false
    }

    private fun persistCurrentSession(titleHint: String? = null) {
        val msgs = _messages.value
        if (msgs.size <= 1) return
        val title = (titleHint ?: msgs.firstOrNull { it.fromUser }?.text ?: "محادثة نِبراس")
            .replace("\n", " ")
            .trim()
            .take(80)
            .ifBlank { "محادثة نِبراس" }
        val isNew = !sessionSavedOnce
        sessionSavedOnce = true
        runCatching {
            hooks.onSaveSession(
                _currentSessionId.value,
                title,
                _agentMode.value.name,
                msgs.size,
                AiAgentSchemas.serializeMessages(msgs),
                isNew,
            )
        }
    }

    private fun persistTaskSnapshot(plan: AgentTaskPlan) {
        runCatching {
            hooks.onSaveTask(
                plan.taskId,
                _currentSessionId.value,
                plan.goal,
                plan.status,
                plan.stepsToJson(),
                plan.finalAnswer.take(1800),
            )
        }
    }

    fun loadSavedSession(session: AiSession) {
        val restored = AiAgentSchemas.deserializeMessages(session.messagesJson)
        if (restored.isEmpty()) return
        _currentSessionId.value = session.id.ifBlank { "sess_${System.currentTimeMillis()}" }
        sessionSavedOnce = true
        _agentMode.value = AgentMode.entries.firstOrNull { it.name == session.mode } ?: AgentMode.AGENT
        _messages.value = restored
        _errorMessage.value = null
        chatHistory.clear()
        restored.takeLast(12).forEach { msg ->
            chatHistory.add(content(if (msg.fromUser) "user" else "model") { text(msg.text.take(1500)) })
        }
    }

    fun resumeSavedTask(task: AiAgentTask, ctx: AgentAppContext, gradeLabel: String, trackLabel: String) {
        val steps = AgentTaskPlan.stepsFromJson(task.planJson)
        val plan = AgentTaskPlan(
            taskId = task.id,
            goal = task.goal,
            status = task.status,
            steps = steps,
            finalAnswer = task.summary,
        )
        _activePlan.value = plan
        _agentMode.value = AgentMode.AGENT
        if (steps.any { it.status == AgentStepStatus.PENDING || it.status == AgentStepStatus.FAILED }) {
            retryOrResumePlan(plan, ctx, gradeLabel, trackLabel)
        }
    }

    private fun friendlyAiError(e: Exception, fallback: String): String {
        val raw = e.message.orEmpty().lowercase()
        return when {
            "app check" in raw || "appcheck" in raw ->
                "لم يتم التحقق من أمان التطبيق (App Check) بعد — حدّث التطبيق أو فعّل AI Logic في Firebase."
            "403" in raw || "permission" in raw || "not enabled" in raw || "api has not been used" in raw ->
                "خدمة الذكاء الاصطناعي قيد التفعيل في Firebase Console — جرّب بعد قليل."
            e is QuotaExceededException || "quota" in raw || "429" in raw ->
                "تم الوصول للحد المؤقت للطلبات — انتظر دقيقة وجرّب مجدداً."
            e is RequestTimeoutException || "timeout" in raw || "deadline" in raw ->
                "انتهت مهلة الاتصال بالذكاء الاصطناعي — تحقق من سرعة الإنترنت."
            "network" in raw || "unable to resolve host" in raw || "unavailable" in raw ->
                "لا يوجد اتصال مستقر بالإنترنت الآن — تأكد من الشبكة وجرّب مرة أخرى."
            else -> fallback
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        val code = AiAgentToolExecutor.classifyErrorCode(e.message)
        return AiAgentToolExecutor.isRetryableErrorCode(code)
    }

    private suspend fun <T> runWithFallback(
        feature: String,
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): AiRunOutcome<T> {
        val startMs = System.currentTimeMillis()
        var modelTried = PRIMARY_MODEL
        try {
            val res = withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
            hooks.onLogUsage(feature, PRIMARY_MODEL, "SUCCESS", elapsed, "")
            return AiRunOutcome(res, PRIMARY_MODEL, elapsed)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out ($feature); retrying on fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
                hooks.onLogUsage(feature, modelTried, "ERROR", elapsed, AiAgentToolExecutor.classifyErrorCode(e.message))
                throw e
            }
            Log.w(TAG, "Primary model transient error ($feature); backing off & failing over", e)
            delay(TRANSIENT_RETRY_DELAY_MS)
        }

        modelTried = FALLBACK_MODEL
        return try {
            val res = withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
            hooks.onLogUsage(feature, FALLBACK_MODEL, "SUCCESS", elapsed, "")
            AiRunOutcome(res, FALLBACK_MODEL, elapsed)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
            hooks.onLogUsage(feature, FALLBACK_MODEL, "TIMEOUT", elapsed, "TIMEOUT")
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
            hooks.onLogUsage(feature, FALLBACK_MODEL, "ERROR", elapsed, AiAgentToolExecutor.classifyErrorCode(e.message))
            throw e
        }
    }

    private fun scaleBitmapForInline(bitmap: Bitmap, maxDim: Int = 1024): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    // --- MULTI-STEP ALQIMMA AI AGENT ---
    fun runAgentTask(
        goal: String,
        appContext: AgentAppContext,
        gradeLabel: String,
        trackLabel: String,
    ) {
        val cleanGoal = goal.trim()
        if (cleanGoal.isEmpty() || _isSending.value) return
        if (isDuplicateRecentRequest("agent:$cleanGoal")) return

        val taskId = "task_${System.currentTimeMillis()}"
        val userMsgId = "ua_${System.currentTimeMillis()}"
        val botMsgId = "ba_${System.currentTimeMillis() + 1}"
        _messages.value = _messages.value + NibrasMessage(userMsgId, true, cleanGoal)
        _isSending.value = true
        _errorMessage.value = null
        _pendingApproval.value = null

        val initialPlan = AgentTaskPlan(
            taskId = taskId,
            goal = cleanGoal,
            status = "RUNNING",
            steps = emptyList(),
        )
        _activePlan.value = initialPlan

        viewModelScope.launch {
            try {
                // Phase 1: Structured JSON Planning via Gemini
                val plannerPrompt = buildString {
                    appendLine("هدف الطالب: $cleanGoal")
                    appendLine("الصف: $gradeLabel | الشعبة: $trackLabel")
                    appendLine("بيانات متاحة حالياً: ${appContext.lessons.size} درس، ${appContext.exams.size} امتحان، ${appContext.library.size} ملزمة، ${appContext.unreadNotificationsCount} إشعار غير مقروء.")
                    appendLine("الأدوات المتاحة (استخدم الاسم الإنجليزي الدقيق):")
                    AgentToolType.entries.forEach { t ->
                        appendLine("- ${t.id}: ${t.descriptionAr} (requiresApproval=${t.isMutating})")
                    }
                    appendLine("اختر من 2 إلى 4 خطوات ضرورية ومباشرة فقط لتحقيق هدف الطالب.")
                }

                val planOutcome = runWithFallback("AGENT_PLAN", primaryAgentPlanModel, fallbackAgentPlanModel) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(plannerPrompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }

                val (_, plannedSteps) = AiAgentSchemas.parsePlanJson(planOutcome.value, cleanGoal)
                val safeSteps = if (plannedSteps.isEmpty()) {
                    listOf(
                        AgentStep(0, AgentToolType.STUDENT_CONTEXT, cleanGoal, "فهم صف الطالب وشعبته"),
                        AgentStep(1, AgentToolType.LESSON_SEARCH, cleanGoal, "البحث في الدروس المتاحة"),
                        AgentStep(2, AgentToolType.LEARNING_PROGRESS, cleanGoal, "مراجعة التقدم الدراسي"),
                    )
                } else plannedSteps

                var currentPlan = initialPlan.copy(steps = safeSteps, status = "RUNNING")
                _activePlan.value = currentPlan
                persistTaskSnapshot(currentPlan)

                currentPlan = executePlanSteps(currentPlan, appContext, gradeLabel, trackLabel, botMsgId)
                _activePlan.value = currentPlan
                persistTaskSnapshot(currentPlan)
                persistCurrentSession(cleanGoal)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Agent task timed out", e)
                val failedPlan = _activePlan.value?.copy(status = "FAILED")
                if (failedPlan != null) {
                    _activePlan.value = failedPlan
                    persistTaskSnapshot(failedPlan)
                }
                _errorMessage.value = "انتهت مهلة تنفيذ مهمة الوكيل الذكي. يمكنك إعادة المحاولة."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Agent task failed", e)
                val failedPlan = _activePlan.value?.copy(status = "FAILED")
                if (failedPlan != null) {
                    _activePlan.value = failedPlan
                    persistTaskSnapshot(failedPlan)
                }
                _errorMessage.value = friendlyAiError(e, "تعذر تشغيل الوكيل الذكي الآن. حاول مرة أخرى.")
            } finally {
                _isSending.value = false
            }
        }
    }

    private fun retryOrResumePlan(
        plan: AgentTaskPlan,
        appContext: AgentAppContext,
        gradeLabel: String,
        trackLabel: String,
    ) {
        if (_isSending.value) return
        _isSending.value = true
        _errorMessage.value = null
        val botMsgId = "ba_r_${System.currentTimeMillis()}"
        viewModelScope.launch {
            try {
                val updated = executePlanSteps(plan.copy(status = "RUNNING"), appContext, gradeLabel, trackLabel, botMsgId)
                _activePlan.value = updated
                persistTaskSnapshot(updated)
                persistCurrentSession(plan.goal)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Resume plan failed", e)
                _activePlan.value = plan.copy(status = "FAILED")
                _errorMessage.value = friendlyAiError(e, "تعذر استكمال المهمة الآن.")
            } finally {
                _isSending.value = false
            }
        }
    }

    fun retryFailedStep(appContext: AgentAppContext, gradeLabel: String, trackLabel: String) {
        val current = _activePlan.value ?: return
        retryOrResumePlan(current, appContext, gradeLabel, trackLabel)
    }

    private suspend fun executePlanSteps(
        startPlan: AgentTaskPlan,
        appContext: AgentAppContext,
        gradeLabel: String,
        trackLabel: String,
        botMsgId: String,
    ): AgentTaskPlan {
        var workingSteps = startPlan.steps.toMutableList()
        val matchedLessons = startPlan.matchedLessons.toMutableList()
        val matchedTeachers = startPlan.matchedTeachers.toMutableList()
        val proposedTasks = startPlan.proposedTasks.toMutableList()
        val findings = StringBuilder()

        // Include outputs from previously completed steps when resuming
        workingSteps.filter { it.status == AgentStepStatus.DONE && it.outputSummary.isNotBlank() }.forEach {
            findings.appendLine("[${it.tool.labelAr}]: ${it.outputSummary}")
        }

        var pausedForApproval = false

        for (i in workingSteps.indices) {
            val step = workingSteps[i]
            if (step.status == AgentStepStatus.DONE || step.status == AgentStepStatus.SKIPPED) continue

            workingSteps[i] = step.copy(
                status = if (step.attempts > 0) AgentStepStatus.RETRYING else AgentStepStatus.RUNNING,
                attempts = step.attempts + 1,
                errorText = "",
            )
            _activePlan.value = startPlan.copy(steps = workingSteps.toList(), status = "RUNNING")

            try {
                when (step.tool) {
                    AgentToolType.STUDY_PLANNER -> {
                        val prompt = "صمّم 4 مهام مذاكرة عملية قصيرة باللغة العربية لطالب $gradeLabel ($trackLabel) للهدف: ${step.input}. " +
                            "استند إلى السياق الحقيقي التالي:\n${findings.toString().take(1200)}"
                        val outcome = runWithFallback("STUDY_PLAN", primaryPlanModel, fallbackPlanModel) { model ->
                            val buf = StringBuilder()
                            model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
                            buf.toString()
                        }
                        val root = JSONObject(outcome.value)
                        val arr = root.optJSONArray("tasks")
                        val tasks = if (arr != null) {
                            (0 until arr.length()).mapNotNull { idx ->
                                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                                StudyPlanSuggestion(
                                    title = obj.optString("title", "مراجعة درس"),
                                    subject = obj.optString("subject", "عام"),
                                    dueLabel = obj.optString("dueLabel", "اليوم"),
                                    priority = TaskPriority.safeParse(obj.optString("priority", "MEDIUM")),
                                )
                            }
                        } else emptyList()
                        proposedTasks.addAll(tasks)
                        val summaryText = root.optString("summary", "تم تجهيز ${tasks.size} مهام مقترحة")
                        findings.appendLine("[مخطط المذاكرة]: $summaryText (${tasks.joinToString("، ") { it.title }})")

                        if (tasks.isNotEmpty() && step.requiresApproval) {
                            workingSteps[i] = workingSteps[i].copy(
                                status = AgentStepStatus.WAITING_APPROVAL,
                                outputSummary = "تم اقتراح ${tasks.size} مهام — بانتظار موافقتك لإضافتها إلى خطتك",
                            )
                            _pendingApproval.value = PendingAgentApproval(
                                taskId = startPlan.taskId,
                                stepIndex = i,
                                title = "إضافة ${tasks.size} مهام إلى خطة المذاكرة",
                                description = tasks.joinToString("\n") { "• ${it.title} (${it.subject} - ${it.dueLabel})" },
                                action = AgentApprovalAction.ApplyStudyPlan(tasks),
                            )
                            pausedForApproval = true
                        } else {
                            workingSteps[i] = workingSteps[i].copy(
                                status = AgentStepStatus.DONE,
                                outputSummary = summaryText,
                            )
                        }
                    }

                    AgentToolType.QUIZ_GENERATOR -> {
                        val prompt = "أنشئ اختباراً سريعاً من 3 أسئلة اختيار من متعدد باللغة العربية لطلاب $gradeLabel حول: ${step.input}."
                        val outcome = runWithFallback("QUIZ", primaryQuizModel, fallbackQuizModel) { model ->
                            val buf = StringBuilder()
                            model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
                            buf.toString()
                        }
                        val root = JSONObject(outcome.value)
                        val title = root.optString("title", "اختبار سريع")
                        val arr = root.optJSONArray("questions")
                        val qs = if (arr != null) {
                            (0 until arr.length()).mapNotNull { idx ->
                                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                                val optArr = obj.optJSONArray("options") ?: return@mapNotNull null
                                val opts = (0 until optArr.length()).map { optArr.getString(it) }
                                ExamQuestion(
                                    text = obj.optString("text", ""),
                                    options = opts,
                                    correctIndex = obj.optLong("correctIndex", 0L).coerceIn(0L, (opts.size - 1).coerceAtLeast(0).toLong()),
                                    explanation = obj.optString("explanation", ""),
                                )
                            }
                        } else emptyList()
                        if (qs.isNotEmpty()) {
                            _quizState.value = NibrasQuizState.Ready(title, qs)
                        }
                        val summaryText = "تم توليد اختبار «$title» (${qs.size} أسئلة)"
                        findings.appendLine("[مولّد الاختبارات]: $summaryText")
                        workingSteps[i] = workingSteps[i].copy(status = AgentStepStatus.DONE, outputSummary = summaryText)
                    }

                    AgentToolType.ANSWER_EVALUATOR -> {
                        findings.appendLine("[مقيّم الإجابات]: جاهز لتقييم إجابة الطالب التفصيلية.")
                        workingSteps[i] = workingSteps[i].copy(
                            status = AgentStepStatus.DONE,
                            outputSummary = "استخدم زر «تقييم إجابة» لرفع إجابتك وتصحيحها بالدرجة والملاحظات",
                        )
                    }

                    AgentToolType.PDF_ANALYZER -> {
                        findings.appendLine("[محلل PDF]: يمكن للطالب اختيار ملف PDF مباشرة لتحليل صفحاته.")
                        workingSteps[i] = workingSteps[i].copy(
                            status = AgentStepStatus.DONE,
                            outputSummary = "استخدم زر «رفع PDF» لتحليل وملخص صفحات الملازم",
                        )
                    }

                    else -> {
                        val toolRes = AiAgentToolExecutor.executeDeterministic(step.tool, step.input, appContext)
                        matchedLessons.addAll(toolRes.matchedLessons.filter { l -> matchedLessons.none { it.id == l.id } })
                        matchedTeachers.addAll(toolRes.matchedTeachers.filter { t -> t !in matchedTeachers })
                        findings.appendLine("[${step.tool.labelAr}]: ${toolRes.detailText}")

                        val approval = toolRes.approvalAction
                        if (approval != null) {
                            workingSteps[i] = workingSteps[i].copy(
                                status = AgentStepStatus.WAITING_APPROVAL,
                                outputSummary = toolRes.summary,
                            )
                            _pendingApproval.value = PendingAgentApproval(
                                taskId = startPlan.taskId,
                                stepIndex = i,
                                title = "تأكيد تحديث الإشعارات",
                                description = "سيتم تمييز جميع الإشعارات غير المقروءة كمقروءة. هل توافق؟",
                                action = approval,
                            )
                            pausedForApproval = true
                        } else {
                            workingSteps[i] = workingSteps[i].copy(
                                status = AgentStepStatus.DONE,
                                outputSummary = toolRes.summary,
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Agent step ${step.tool.id} failed", e)
                workingSteps[i] = workingSteps[i].copy(
                    status = AgentStepStatus.FAILED,
                    errorText = friendlyAiError(e, "تعذر تنفيذ خطوة ${step.tool.labelAr}"),
                )
            }

            if (pausedForApproval) break
        }

        // Phase 3: Final synthesis grounded in real tool outputs
        val synthPrompt = buildString {
            appendLine("أنت وكيل القمة الذكي. أجب الطالب بالعربية الواضحة والمنظمة بناءً فقط على نتائج الأدوات الحقيقية التالية:")
            appendLine("الهدف: ${startPlan.goal}")
            appendLine("الصف: $gradeLabel | الشعبة: $trackLabel")
            appendLine("نتائج الأدوات:\n${findings.toString().take(3500)}")
            if (pausedForApproval) {
                appendLine("ملاحظة: هناك إجراء حساس بانتظار موافقة الطالب في البطاقة بالأسفل — اطلب منه مراجعته والموافقة عليه.")
            }
            appendLine("لا تخترع أي دروس أو مدرسين أو درجات غير موجودة في النتائج أعلاه.")
        }

        val synthOutcome = runWithFallback("AGENT_SYNTHESIS", primaryChatModel, fallbackChatModel) { model ->
            val buf = StringBuilder()
            var inserted = false
            model.generateContentStream(synthPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                    if (!inserted) {
                        inserted = true
                        _messages.value = _messages.value + NibrasMessage(botMsgId, false, buf.toString())
                    } else {
                        _messages.value = _messages.value.map { msg ->
                            if (msg.id == botMsgId) msg.copy(text = buf.toString()) else msg
                        }
                    }
                }
            }
            buf.toString()
        }

        val hasFailure = workingSteps.any { it.status == AgentStepStatus.FAILED }
        val finalStatus = when {
            pausedForApproval -> "WAITING_APPROVAL"
            hasFailure -> "FAILED"
            else -> "COMPLETED"
        }

        return startPlan.copy(
            status = finalStatus,
            steps = workingSteps.toList(),
            finalAnswer = synthOutcome.value,
            matchedLessons = matchedLessons.take(5),
            matchedTeachers = matchedTeachers.take(6),
            proposedTasks = proposedTasks,
            updatedAtMs = System.currentTimeMillis(),
        )
    }

    fun markApprovalResolved(accepted: Boolean) {
        val pending = _pendingApproval.value ?: return
        _pendingApproval.value = null
        val plan = _activePlan.value ?: return
        val updatedSteps = plan.steps.mapIndexed { idx, s ->
            if (idx == pending.stepIndex) {
                s.copy(
                    status = if (accepted) AgentStepStatus.DONE else AgentStepStatus.SKIPPED,
                    outputSummary = if (accepted) "تم التنفيذ بعد موافقتك ✓" else "تم الإلغاء بناءً على طلبك",
                )
            } else s
        }
        val nextStatus = if (updatedSteps.any { it.status == AgentStepStatus.FAILED }) "FAILED" else "COMPLETED"
        val updatedPlan = plan.copy(steps = updatedSteps, status = nextStatus, updatedAtMs = System.currentTimeMillis())
        _activePlan.value = updatedPlan
        persistTaskSnapshot(updatedPlan)
    }

    fun dismissActivePlan() {
        _activePlan.value = null
        _pendingApproval.value = null
    }

    // --- PDF ANALYSIS (Zero-Permission PdfRenderer Bitmaps) ---
    fun analyzePdfDocument(
        payload: ExtractedPdfPayload,
        userPrompt: String,
        gradeLabel: String,
        trackLabel: String,
    ) {
        if (_isSending.value) return
        val clean = userPrompt.trim().ifBlank {
            "لخّص أهم الأفكار والقوانين في صفحات هذا الملف، واستخرج 3 أسئلة تدريبية محلولة."
        }
        val userMsgId = "up_${System.currentTimeMillis()}"
        val botMsgId = "bp_${System.currentTimeMillis() + 1}"
        val label = "📄 ${payload.fileName} (${payload.renderedPages}/${payload.totalPages} صفحات)\n$clean"
        _messages.value = _messages.value + NibrasMessage(userMsgId, true, label, imageAttached = true)
        _isSending.value = true
        _errorMessage.value = null

        val enrichedPrompt = "الصف: $gradeLabel | الشعبة: $trackLabel\n" +
            "تم إرفاق ${payload.renderedPages} صفحة من ملف PDF باسم «${payload.fileName}» (من إجمالي ${payload.totalPages} صفحة).\n" +
            "المطلوب: $clean"

        viewModelScope.launch {
            try {
                val inputContent = content {
                    payload.bitmaps.forEach { bmp -> image(scaleBitmapForInline(bmp, 960)) }
                    text(enrichedPrompt)
                }
                val outcome = runWithFallback("PDF_ANALYZE", primaryChatModel, fallbackChatModel) { model ->
                    val buffer = StringBuilder()
                    var inserted = false
                    model.generateContentStream(inputContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            if (!inserted) {
                                inserted = true
                                _messages.value = _messages.value + NibrasMessage(botMsgId, false, buffer.toString())
                            } else {
                                _messages.value = _messages.value.map { msg ->
                                    if (msg.id == botMsgId) msg.copy(text = buffer.toString()) else msg
                                }
                            }
                        }
                    }
                    buffer.toString()
                }
                if (outcome.value.isNotBlank()) {
                    chatHistory.add(content("user") { text("[PDF: ${payload.fileName}] $clean") })
                    chatHistory.add(content("model") { text(outcome.value) })
                    persistCurrentSession("PDF: ${payload.fileName}")
                } else {
                    _errorMessage.value = "لم يتم استخراج نص واضح من الملف."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "PDF analysis timed out", e)
                _errorMessage.value = "انتهت مهلة تحليل ملف PDF. جرّب ملفاً أصغر."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PDF analysis failed", e)
                _errorMessage.value = friendlyAiError(e, "تعذر تحليل ملف PDF الآن. تأكد من وضوح الصفحات وحاول مجدداً.")
            } finally {
                _isSending.value = false
            }
        }
    }

    // --- ANSWER EVALUATOR ---
    fun evaluateStudentAnswer(
        question: String,
        studentAnswer: String,
        subject: String,
        gradeLabel: String,
        maxMarks: Int = 5,
    ) {
        val cleanQ = question.trim()
        val cleanA = studentAnswer.trim()
        if (cleanQ.isBlank() || cleanA.isBlank()) {
            _evalState.value = NibrasEvalState.Error("اكتب السؤال وإجابتك أولاً.")
            return
        }
        val safeMax = maxMarks.coerceIn(1, 50)
        _evalState.value = NibrasEvalState.Loading
        viewModelScope.launch {
            try {
                val prompt = "قيّم إجابة طالب $gradeLabel في مادة $subject من $safeMax درجات:\n" +
                    "السؤال: $cleanQ\nإجابة الطالب: $cleanA\n" +
                    "أعطِ الدرجة، التقييم العام، نقاط القوة، النواقص، والإجابة النموذجية المختصرة بالعربية."
                val outcome = runWithFallback("ANSWER_EVAL", primaryEvalModel, fallbackEvalModel) { model ->
                    val buf = StringBuilder()
                    model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
                    buf.toString()
                }
                val parsed = AiAgentSchemas.parseAnswerEvalJson(outcome.value, cleanQ, cleanA, safeMax)
                _evalState.value = NibrasEvalState.Ready(parsed)
            } catch (e: TimeoutCancellationException) {
                _evalState.value = NibrasEvalState.Error("انتهت مهلة تقييم الإجابة.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Answer evaluation failed", e)
                _evalState.value = NibrasEvalState.Error(friendlyAiError(e, "تعذر تقييم الإجابة الآن."))
            }
        }
    }

    fun clearEvaluation() { _evalState.value = NibrasEvalState.Idle }

    // --- EXISTING CHAT, IMAGE Q&A, QUIZ, FLASHCARDS, STUDY PLAN ---
    fun sendMessage(userText: String, gradeLabel: String, trackLabel: String) {
        val clean = userText.trim()
        if (clean.isEmpty() || _isSending.value) return
        if (isDuplicateRecentRequest("chat:$clean")) return

        val userMsgId = "u_${System.currentTimeMillis()}"
        val botMsgId = "b_${System.currentTimeMillis() + 1}"
        _messages.value = _messages.value + NibrasMessage(userMsgId, true, clean)
        _isSending.value = true
        _errorMessage.value = null

        val enrichedPrompt = "الصف: $gradeLabel | الشعبة: $trackLabel\nسؤال الطالب: $clean"
        val historySnapshot = chatHistory.toList()

        viewModelScope.launch {
            try {
                val outcome = runWithFallback("CHAT", primaryChatModel, fallbackChatModel) { model ->
                    val chat = model.startChat(history = historySnapshot)
                    val buffer = StringBuilder()
                    var insertedPlaceholder = false
                    chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            if (!insertedPlaceholder) {
                                insertedPlaceholder = true
                                _messages.value = _messages.value + NibrasMessage(botMsgId, false, buffer.toString())
                            } else {
                                _messages.value = _messages.value.map { msg ->
                                    if (msg.id == botMsgId) msg.copy(text = buffer.toString()) else msg
                                }
                            }
                        }
                    }
                    buffer.toString()
                }
                if (outcome.value.isNotBlank()) {
                    chatHistory.add(content("user") { text(enrichedPrompt) })
                    chatHistory.add(content("model") { text(outcome.value) })
                    persistCurrentSession(clean)
                } else {
                    _errorMessage.value = "لم يصل رد من نِبراس. حاول إعادة صياغة السؤال."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _errorMessage.value = "انتهت مهلة الرد. تأكد من الاتصال وحاول مرة أخرى."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Nibras chat error", e)
                _errorMessage.value = friendlyAiError(e, "تعذر الاتصال بمساعد نِبراس الآن. حاول مرة أخرى.")
            } finally {
                _isSending.value = false
            }
        }
    }

    fun sendImageQuestion(bitmap: Bitmap, userPrompt: String, gradeLabel: String, trackLabel: String) {
        if (_isSending.value) return
        val clean = userPrompt.trim().ifBlank { "حل السؤال أو المسألة الموجودة في الصورة بالتفصيل بالخطوات." }
        val userMsgId = "ui_${System.currentTimeMillis()}"
        val botMsgId = "bi_${System.currentTimeMillis() + 1}"
        _messages.value = _messages.value + NibrasMessage(userMsgId, true, clean, imageAttached = true)
        _isSending.value = true
        _errorMessage.value = null

        val scaled = scaleBitmapForInline(bitmap)
        val enrichedPrompt = "الصف: $gradeLabel | الشعبة: $trackLabel\nاقرأ الصورة بدقة وحل المطلوب: $clean"

        viewModelScope.launch {
            try {
                val inputContent = content {
                    image(scaled)
                    text(enrichedPrompt)
                }
                val outcome = runWithFallback("IMAGE_QA", primaryChatModel, fallbackChatModel) { model ->
                    val buffer = StringBuilder()
                    var insertedPlaceholder = false
                    model.generateContentStream(inputContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            if (!insertedPlaceholder) {
                                insertedPlaceholder = true
                                _messages.value = _messages.value + NibrasMessage(botMsgId, false, buffer.toString())
                            } else {
                                _messages.value = _messages.value.map { msg ->
                                    if (msg.id == botMsgId) msg.copy(text = buffer.toString()) else msg
                                }
                            }
                        }
                    }
                    buffer.toString()
                }
                if (outcome.value.isNotBlank()) {
                    chatHistory.add(content("user") { text("[سؤال مرفق بصورة] $clean") })
                    chatHistory.add(content("model") { text(outcome.value) })
                    persistCurrentSession(clean)
                } else {
                    _errorMessage.value = "تعذر تحليل الصورة. تأكد من وضوح النص وحاول مجدداً."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image Q&A timed out", e)
                _errorMessage.value = "انتهت مهلة تحليل الصورة. حاول مرة أخرى."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image Q&A failed", e)
                _errorMessage.value = friendlyAiError(e, "تعذر قراءة الصورة الآن. تأكد من وضوحها وحاول مجدداً.")
            } finally {
                _isSending.value = false
            }
        }
    }

    fun generateQuickQuiz(
        subject: String,
        topic: String,
        gradeLabel: String,
        questionCount: Int = 5,
        difficulty: String = "متوسط",
    ) {
        val cleanTopic = topic.trim().ifBlank { subject }
        val safeCount = questionCount.coerceIn(3, 10)
        _quizState.value = NibrasQuizState.Loading
        viewModelScope.launch {
            try {
                val prompt = "أنشئ اختباراً سريعاً من $safeCount أسئلة اختيار من متعدد بمستوى صعوبة ($difficulty) باللغة العربية " +
                    "لمادة $subject في موضوع: $cleanTopic لطلاب $gradeLabel (النظام المصري الحديث). كل سؤال له 4 اختيارات وشرح مختصر."
                val outcome = runWithFallback("QUIZ", primaryQuizModel, fallbackQuizModel) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }
                if (outcome.value.isBlank()) {
                    _quizState.value = NibrasQuizState.Error("لم يتم توليد الاختبار. حاول مجدداً.")
                    return@launch
                }
                val root = JSONObject(outcome.value)
                val title = root.optString("title", "اختبار سريع: $cleanTopic")
                val arr = root.getJSONArray("questions")
                val questions = (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    val optArr = obj.getJSONArray("options")
                    val options = (0 until optArr.length()).map { optArr.getString(it) }
                    ExamQuestion(
                        text = obj.getString("text"),
                        options = options,
                        correctIndex = obj.optLong("correctIndex", 0L).coerceIn(0L, (options.size - 1).coerceAtLeast(0).toLong()),
                        explanation = obj.optString("explanation", ""),
                    )
                }
                if (questions.isEmpty()) {
                    _quizState.value = NibrasQuizState.Error("جاء الاختبار فارغاً. حاول بموضوع آخر.")
                } else {
                    _quizState.value = NibrasQuizState.Ready(title, questions)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz generation timed out", e)
                _quizState.value = NibrasQuizState.Error("انتهت مهلة توليد الاختبار. حاول مرة أخرى.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _quizState.value = NibrasQuizState.Error(friendlyAiError(e, "تعذر توليد الاختبار الآن. حاول مرة أخرى."))
            }
        }
    }

    fun generateFlashcards(subject: String, topic: String, gradeLabel: String) {
        val cleanTopic = topic.trim().ifBlank { subject }
        _flashcardsState.value = NibrasFlashcardsState.Loading
        viewModelScope.launch {
            try {
                val prompt = "أنشئ 6 بطاقات مراجعة ذكية (Flashcards) باللغة العربية لمادة $subject في موضوع: $cleanTopic " +
                    "لطلاب $gradeLabel (النظام المصري الحديث). وجه البطاقة (front) به سؤال أو مفهوم أو قانون، والوجه الخلفي (back) به الإجابة المختصرة الدقيقة."
                val outcome = runWithFallback("FLASHCARDS", primaryCardsModel, fallbackCardsModel) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }
                val root = JSONObject(outcome.value)
                val title = root.optString("title", "بطاقات: $cleanTopic")
                val arr = root.getJSONArray("cards")
                val cards = (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    FlashcardItem(
                        front = obj.getString("front"),
                        back = obj.getString("back"),
                    )
                }
                if (cards.isEmpty()) {
                    _flashcardsState.value = NibrasFlashcardsState.Error("لم يتم توليد بطاقات. حاول مجدداً.")
                } else {
                    _flashcardsState.value = NibrasFlashcardsState.Ready(title, cards)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Flashcards timed out", e)
                _flashcardsState.value = NibrasFlashcardsState.Error("انتهت مهلة توليد البطاقات.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Flashcards failed", e)
                _flashcardsState.value = NibrasFlashcardsState.Error(friendlyAiError(e, "تعذر توليد البطاقات الآن. حاول مرة أخرى."))
            }
        }
    }

    fun generateStudyPlan(subjectFocus: String, hoursPerDay: Int, gradeLabel: String) {
        val cleanFocus = subjectFocus.trim().ifBlank { "المواد الأساسية" }
        val safeHours = hoursPerDay.coerceIn(1, 12)
        _studyPlanState.value = NibrasStudyPlanState.Loading
        viewModelScope.launch {
            try {
                val prompt = "صمّم خطة مذاكرة ذكية ومضغوطة لـ 5 مهام عملية باللغة العربية لطالب $gradeLabel يذاكر $safeHours ساعات يومياً " +
                    "مع التركيز على: $cleanFocus. اجعل priority واحدة من HIGH أو MEDIUM أو LOW."
                val outcome = runWithFallback("STUDY_PLAN", primaryPlanModel, fallbackPlanModel) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }
                val root = JSONObject(outcome.value)
                val summary = root.optString("summary", "خطة مذاكرة مخصصة لك!")
                val arr = root.getJSONArray("tasks")
                val tasks = (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    StudyPlanSuggestion(
                        title = obj.getString("title"),
                        subject = obj.optString("subject", cleanFocus),
                        dueLabel = obj.optString("dueLabel", "اليوم"),
                        priority = TaskPriority.safeParse(obj.optString("priority", "MEDIUM")),
                    )
                }
                if (tasks.isEmpty()) {
                    _studyPlanState.value = NibrasStudyPlanState.Error("لم يتم توليد الخطة. حاول مجدداً.")
                } else {
                    _studyPlanState.value = NibrasStudyPlanState.Ready(summary, tasks)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Study plan timed out", e)
                _studyPlanState.value = NibrasStudyPlanState.Error("انتهت مهلة توليد الخطة.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Study plan failed", e)
                _studyPlanState.value = NibrasStudyPlanState.Error(friendlyAiError(e, "تعذر توليد الخطة الآن. حاول مرة أخرى."))
            }
        }
    }

    fun clearChat() {
        chatHistory.clear()
        _currentSessionId.value = "sess_${System.currentTimeMillis()}"
        sessionSavedOnce = false
        _activePlan.value = null
        _pendingApproval.value = null
        _errorMessage.value = null
        _messages.value = listOf(
            NibrasMessage(
                id = "welcome_${System.currentTimeMillis()}",
                fromUser = false,
                text = "تم بدء جلسة جديدة مع وكيل القمة الذكي! اكتب هدفك الدراسي أو ارفع صورة/PDF أو اختر أداة ذكية من الأعلى."
            )
        )
    }

    fun clearQuiz() { _quizState.value = NibrasQuizState.Idle }
    fun clearFlashcards() { _flashcardsState.value = NibrasFlashcardsState.Idle }
    fun clearStudyPlan() { _studyPlanState.value = NibrasStudyPlanState.Idle }
    fun clearError() { _errorMessage.value = null }
}
