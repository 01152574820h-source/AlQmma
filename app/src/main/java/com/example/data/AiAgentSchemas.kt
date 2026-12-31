package com.example.data

import com.google.firebase.ai.type.Schema
import org.json.JSONArray
import org.json.JSONObject

object AiAgentSchemas {
    val agentPlanSchema: Schema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Brief Arabic explanation of the multi-step plan"),
            "steps" to Schema.array(
                description = "2 to 5 ordered tool steps to fulfill the student goal",
                items = Schema.obj(
                    properties = mapOf(
                        "tool" to Schema.string(
                            description = "Exact tool ID: CourseSearch, LessonSearch, StudentContext, QuizGenerator, AnswerEvaluator, StudyPlanner, PDFAnalyzer, TeacherSearch, ContentSearch, LearningProgress, NotificationManager"
                        ),
                        "input" to Schema.string(description = "Concise Arabic search query or topic input for this tool"),
                        "reason" to Schema.string(description = "Short Arabic reason why this step is needed"),
                        "requiresApproval" to Schema.boolean(description = "True only for mutating actions like StudyPlanner or marking notifications read"),
                    )
                )
            )
        )
    )

    val answerEvalSchema: Schema = Schema.obj(
        properties = mapOf(
            "score" to Schema.integer(description = "Awarded integer score from 0 to maxMarks"),
            "verdict" to Schema.string(description = "Short Arabic verdict like ممتاز / جيد جداً / يحتاج مراجعة"),
            "strengths" to Schema.array(
                items = Schema.string(),
                description = "2-3 concise Arabic strengths in the student's answer"
            ),
            "gaps" to Schema.array(
                items = Schema.string(),
                description = "1-3 concise Arabic missing points or mistakes"
            ),
            "improvedAnswer" to Schema.string(description = "Ideal concise Arabic model answer"),
        )
    )

    fun parsePlanJson(rawJson: String, fallbackGoal: String): Pair<String, List<AgentStep>> {
        val root = JSONObject(rawJson)
        val summary = root.optString("summary", "خطة تنفيذ ذكية لمساعدتك خطوة بخطوة")
        val arr = root.optJSONArray("steps") ?: JSONArray()
        val steps = (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            val tool = AgentToolType.fromId(obj.optString("tool", AgentToolType.CONTENT_SEARCH.id))
            val input = obj.optString("input", fallbackGoal).ifBlank { fallbackGoal }
            val reason = obj.optString("reason", tool.descriptionAr).ifBlank { tool.descriptionAr }
            val reqApproval = obj.optBoolean("requiresApproval", tool.isMutating) ||
                (tool == AgentToolType.STUDY_PLANNER)
            AgentStep(
                index = idx,
                tool = tool,
                input = input.take(240),
                reason = reason.take(200),
                requiresApproval = reqApproval,
                status = AgentStepStatus.PENDING,
            )
        }.take(5)
        return summary to steps
    }

    fun parseAnswerEvalJson(
        rawJson: String,
        question: String,
        studentAnswer: String,
        maxMarks: Int,
    ): AnswerEvaluationResult {
        val root = JSONObject(rawJson)
        val safeMax = maxMarks.coerceIn(1, 50)
        val score = root.optInt("score", 0).coerceIn(0, safeMax)
        val verdict = root.optString("verdict", if (score >= safeMax * 0.8) "ممتاز" else "يحتاج مراجعة")
        val strengthsArr = root.optJSONArray("strengths") ?: JSONArray()
        val gapsArr = root.optJSONArray("gaps") ?: JSONArray()
        val strengths = (0 until strengthsArr.length()).mapNotNull { strengthsArr.optString(it).takeIf { s -> s.isNotBlank() } }
        val gaps = (0 until gapsArr.length()).mapNotNull { gapsArr.optString(it).takeIf { s -> s.isNotBlank() } }
        val improved = root.optString("improvedAnswer", "")
        return AnswerEvaluationResult(
            question = question,
            studentAnswer = studentAnswer,
            score = score,
            maxScore = safeMax,
            verdict = verdict,
            strengths = strengths,
            gaps = gaps,
            improvedAnswer = improved,
        )
    }

    fun serializeMessages(messages: List<NibrasMessage>): String {
        val arr = JSONArray()
        messages.takeLast(60).forEach { msg ->
            arr.put(
                JSONObject().apply {
                    put("id", msg.id)
                    put("fromUser", msg.fromUser)
                    put("text", msg.text.take(4000))
                    put("imageAttached", msg.imageAttached)
                }
            )
        }
        return arr.toString()
    }

    fun deserializeMessages(raw: String): List<NibrasMessage> = runCatching {
        val arr = JSONArray(raw.ifBlank { "[]" })
        (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            NibrasMessage(
                id = obj.optString("id", "m_$idx"),
                fromUser = obj.optBoolean("fromUser", false),
                text = obj.optString("text", ""),
                imageAttached = obj.optBoolean("imageAttached", false),
            )
        }
    }.getOrDefault(emptyList())
}
