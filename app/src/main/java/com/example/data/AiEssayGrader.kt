package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

/**
 * Real Firebase AI Logic essay grader using gemini-4-hydrogen with gemini-3.5-flash-lite failover.
 * Returns structured Arabic score + rubric feedback comparing the student answer against the model answer.
 * Never fabricates or mocks grades on error.
 */
object AiEssayGrader {
    private const val TAG = "AiEssayGrader"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    data class GradeResult(
        val score: Int,
        val maxMarks: Int,
        val feedbackAr: String,
        val missedPoints: List<String>,
    )

    private val systemPrompt = content {
        text(
            "أنت مصحّح امتحانات خبير في منصة «القمة» للمرحلة الثانوية في مصر. " +
                "قارن إجابة الطالب بالإجابة النموذجية بدقة وعدالة تربوية، واحسب درجة صحيحة بين 0 والدرجة العظمى، " +
                "واكتب ملاحظة عربية مختصرة مشجّعة وواضحة تذكر ما أصابه الطالب وما ينقصه إن وجد."
        )
    }

    private val gradingSchema = Schema.obj(
        properties = mapOf(
            "score" to Schema.integer(description = "Integer score between 0 and maxMarks inclusive"),
            "feedbackAr" to Schema.string(description = "Constructive Arabic feedback explaining the score"),
            "missedPoints" to Schema.array(
                items = Schema.string(),
                description = "Key concepts missed by the student (empty if full marks)"
            ),
        )
    )

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = gradingSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt,
        )

    private val primaryModel by lazy { buildModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackModel by lazy { buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(msg) ||
                listOf("unavailable", "overloaded", "quota", "rate limit", "deadline exceeded").any { it in msg }
        }
        return false
    }

    suspend fun gradeEssay(
        subject: String,
        questionText: String,
        modelAnswer: String,
        studentAnswer: String,
        maxMarks: Int,
    ): Result<GradeResult> {
        val safeMax = maxMarks.coerceAtLeast(1)
        val cleanAnswer = studentAnswer.trim()
        if (cleanAnswer.length < 2) {
            return Result.success(
                GradeResult(
                    score = 0,
                    maxMarks = safeMax,
                    feedbackAr = "لم يكتب الطالب إجابة كافية ليتم تصحيحها.",
                    missedPoints = listOf("كتابة إجابة علمية كاملة"),
                )
            )
        }

        val prompt = buildString {
            appendLine("المادة: $subject")
            appendLine("الدرجة العظمى للسؤال: $safeMax")
            appendLine("السؤال: $questionText")
            appendLine("الإجابة النموذجية المعتمدة: $modelAnswer")
            appendLine("إجابة الطالب: $cleanAnswer")
            appendLine("قيّم إجابة الطالب بدقة وأرجع score (عدد صحيح من 0 إلى $safeMax) و feedbackAr و missedPoints.")
        }

        return try {
            val json = try {
                withTimeout(PRIMARY_TIMEOUT_MS) { streamJson(primaryModel, prompt) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Primary essay grader timed out; failing over", e)
                withTimeout(FALLBACK_TIMEOUT_MS) { streamJson(fallbackModel, prompt) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransient(e)) throw e
                Log.w(TAG, "Primary essay grader transient error; failing over", e)
                withTimeout(FALLBACK_TIMEOUT_MS) { streamJson(fallbackModel, prompt) }
            }

            if (json.isBlank()) {
                return Result.failure(IllegalStateException("لم يرجع الذكاء الاصطناعي نتيجة تصحيح. حاول مجدداً أو أرسل للمعلم."))
            }

            val root = JSONObject(json)
            val score = root.optInt("score", 0).coerceIn(0, safeMax)
            val feedback = root.optString("feedbackAr").trim().ifBlank { "تم التقييم وفق الإجابة النموذجية." }
            val missedArr = root.optJSONArray("missedPoints")
            val missed = buildList {
                if (missedArr != null) {
                    for (i in 0 until missedArr.length()) {
                        val item = missedArr.optString(i).trim()
                        if (item.isNotBlank()) add(item)
                    }
                }
            }
            Result.success(GradeResult(score = score, maxMarks = safeMax, feedbackAr = feedback, missedPoints = missed))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Essay AI grading failed", e)
            Result.failure(IllegalStateException("تعذر التصحيح التلقائي الآن (${e.localizedMessage ?: "خطأ في الاتصال"}). يمكنك إرسال الإجابة للمعلم للمراجعة."))
        }
    }

    private suspend fun streamJson(model: GenerativeModel, prompt: String): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            buffer.append(chunk.text.orEmpty())
        }
        return buffer.toString()
    }
}
