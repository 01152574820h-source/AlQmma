package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Parses Admin-imported JSON / GSON exam definitions supporting both MCQ and Essay questions.
 * Accepts either a wrapper JSON object (`{ "title": ..., "questions": [...] }`) or a raw JSON array (`[...]`),
 * and flexibly recognizes Arabic and English field aliases.
 */
object ExamJsonParser {

    data class ParsedExamMetadata(
        val title: String = "",
        val subject: String = "",
        val unitName: String = "",
        val durationMinutes: Int? = null,
        val passPercent: Int? = null,
        val pdfUrl: String = "",
    )

    sealed interface ParseResult {
        data class Success(
            val metadata: ParsedExamMetadata,
            val questions: List<ExamQuestion>,
            val warnings: List<String> = emptyList(),
        ) : ParseResult {
            val mcqCount: Int get() = questions.count { !it.isEssay }
            val essayCount: Int get() = questions.count { it.isEssay }
            val totalMarks: Int get() = questions.sumOf { it.safeMarks }
        }

        data class Error(val message: String) : ParseResult
    }

    const val SAMPLE_EXAM_JSON_TEMPLATE: String = """{
  "title": "امتحان الوحدة الأولى — التيار الكهربي وقانون أوم",
  "subject": "الفيزياء",
  "unitName": "الوحدة الأولى",
  "durationMinutes": 30,
  "passPercent": 60,
  "pdfUrl": "",
  "questions": [
    {
      "type": "MCQ",
      "question": "وحدة قياس شدة التيار الكهربي في النظام الدولي هي:",
      "options": ["الأمبير", "الفولت", "الأوم", "الكولوم"],
      "correctAnswer": "الأمبير",
      "explanation": "شدة التيار الكهربي I = Q / t وتُقاس بالأمبير (كولوم/ثانية).",
      "marks": 1
    },
    {
      "type": "MCQ",
      "question": "إذا زاد طول سلك معدني إلى الضعف مع ثبوت مساحته ونوع مادته فإن مقاومته:",
      "options": ["تقل للنصف", "تظل ثابتة", "تزداد للضعف", "تزداد أربع مرات"],
      "correctIndex": 2,
      "explanation": "المقاومة تتناسب طردياً مع الطول R = ρL/A.",
      "marks": 2
    },
    {
      "type": "ESSAY",
      "question": "علل: تُصنع أسلاك التوصيل الكهربي من النحاس؟",
      "modelAnswer": "لأن المقاومة النوعية للنحاس صغيرة جداً وتوصيليته الكهربية عالية جداً، مما يقلل الفقد في الطاقة الكهربية على هيئة حرارة.",
      "explanation": "اذكر العلاقة بين المقاومة النوعية والفاقد الحراري للحصول على الدرجة الكاملة.",
      "marks": 3
    }
  ]
}"""

    private val arabicLetterMap = mapOf(
        "أ" to 0, "ا" to 0, "إ" to 0, "a" to 0, "1" to 0,
        "ب" to 1, "b" to 1, "2" to 1,
        "ج" to 2, "c" to 2, "3" to 2,
        "د" to 3, "d" to 3, "4" to 3,
        "هـ" to 4, "ه" to 4, "e" to 4, "5" to 4,
    )

    fun parse(rawInput: String): ParseResult {
        val cleaned = rawInput
            .trim()
            .removePrefix("\uFEFF") // Strip UTF-8 BOM from Windows/Sheets JSON exports
            .let { text ->
                // Strip optional markdown code fences if admin pasted from a doc
                if (text.startsWith("```")) {
                    text.removePrefix("```json").removePrefix("```JSON").removePrefix("```")
                        .removeSuffix("```").trim()
                } else text
            }

        if (cleaned.isBlank()) {
            return ParseResult.Error("الصق نص JSON أو اختر ملف .json أولاً.")
        }

        val metadata: ParsedExamMetadata
        val questionsArray: JSONArray

        try {
            when {
                cleaned.startsWith("{") -> {
                    val root = JSONObject(cleaned)
                    metadata = ParsedExamMetadata(
                        title = firstNonBlank(root, "title", "examTitle", "name", "عنوان"),
                        subject = firstNonBlank(root, "subject", "course", "المادة"),
                        unitName = firstNonBlank(root, "unitName", "unit", "chapter", "الوحدة"),
                        durationMinutes = optPositiveInt(root, "durationMinutes", "duration", "minutes", "الوقت"),
                        passPercent = optPositiveInt(root, "passPercent", "passScore", "passingPercent"),
                        pdfUrl = firstNonBlank(root, "pdfUrl", "pdf", "notesUrl", "رابط"),
                    )
                    questionsArray = root.optJSONArray("questions")
                        ?: root.optJSONArray("items")
                        ?: root.optJSONArray("اسئلة")
                        ?: root.optJSONArray("أسئلة")
                        ?: return ParseResult.Error("لم يتم العثور على مصفوفة questions داخل ملف JSON.")
                }

                cleaned.startsWith("[") -> {
                    metadata = ParsedExamMetadata()
                    questionsArray = JSONArray(cleaned)
                }

                else -> {
                    return ParseResult.Error("صيغة غير صحيحة: يجب أن يبدأ الملف بـ { أو [.")
                }
            }
        } catch (e: Exception) {
            return ParseResult.Error("خطأ في قراءة صيغة JSON: تأكد من إغلاق الأقواس وعلامات التنصيص. (${e.localizedMessage ?: "تنسيق غير صالح"})")
        }

        if (questionsArray.length() == 0) {
            return ParseResult.Error("مصفوفة الأسئلة فارغة! أضف سؤالاً واحداً على الأقل.")
        }

        val parsedQuestions = mutableListOf<ExamQuestion>()
        val warnings = mutableListOf<String>()
        val maxQuestions = 60

        for (i in 0 until questionsArray.length()) {
            if (parsedQuestions.size >= maxQuestions) {
                warnings.add("تم استيراد أول $maxQuestions سؤالاً فقط (الحد الأقصى للامتحان الواحد).")
                break
            }
            val obj = questionsArray.optJSONObject(i)
            if (obj == null) {
                warnings.add("تم تخطي العنصر رقم ${i + 1} لأنه ليس كائن JSON صالحاً.")
                continue
            }

            val qText = firstNonBlank(obj, "question", "text", "prompt", "stem", "السؤال", "نص_السؤال")
            if (qText.isBlank()) {
                warnings.add("تم تخطي سؤال رقم ${i + 1}: نص السؤال فارغ.")
                continue
            }

            val rawType = firstNonBlank(obj, "type", "questionType", "kind", "النوع").uppercase()
            val modelAnswer = firstNonBlank(obj, "modelAnswer", "essayAnswer", "idealAnswer", "sampleAnswer", "الاجابة_النموذجية", "الإجابة_النموذجية")
            val explanation = firstNonBlank(obj, "explanation", "rationale", "hint", "التفسير", "الشرح")

            val optionsList = extractOptions(obj)
            val explicitEssay = rawType in setOf("ESSAY", "WRITTEN", "SHORT_ANSWER", "مقالي", "سؤال مقالي")
            val autoEssay = optionsList.isEmpty() && (modelAnswer.isNotBlank() || explicitEssay)
            val isEssay = explicitEssay || autoEssay

            val defaultMarks = if (isEssay) 5 else 1
            val marks = (optPositiveInt(obj, "marks", "points", "score", "الدرجة", "درجة") ?: defaultMarks)
                .coerceIn(1, 50)
                .toLong()

            if (isEssay) {
                parsedQuestions.add(
                    ExamQuestion(
                        text = qText.take(1000),
                        options = emptyList(),
                        correctIndex = 0L,
                        explanation = explanation.take(1000),
                        type = "ESSAY",
                        modelAnswer = modelAnswer.ifBlank { "يُقيَّم وفق الفهم الدقيق والخطوات المنطقية الصحيحة." }.take(2000),
                        marks = marks,
                    )
                )
            } else {
                if (optionsList.size < 2) {
                    warnings.add("تم تخطي سؤال رقم ${i + 1}: أسئلة الاختيار من متعدد تحتاج اختيارين على الأقل (أو حدّد type=ESSAY للمقالي).")
                    continue
                }
                val resolvedIdx = resolveCorrectIndex(obj, optionsList)
                if (resolvedIdx == null) {
                    warnings.add("سؤال رقم ${i + 1}: لم تُحدَّد الإجابة الصحيحة بدقة، تم ضبطها مبدئياً على الخيار الأول — يرجى المراجعة.")
                }
                parsedQuestions.add(
                    ExamQuestion(
                        text = qText.take(1000),
                        options = optionsList.take(6),
                        correctIndex = (resolvedIdx ?: 0).coerceIn(0, (optionsList.take(6).lastIndex).coerceAtLeast(0)).toLong(),
                        explanation = explanation.take(1000),
                        type = "MCQ",
                        modelAnswer = "",
                        marks = marks,
                    )
                )
            }
        }

        if (parsedQuestions.isEmpty()) {
            return ParseResult.Error("لم ينجح استيراد أي سؤال صالح. تأكد من وجود question و options أو modelAnswer لكل سؤال.")
        }

        return ParseResult.Success(
            metadata = metadata,
            questions = parsedQuestions,
            warnings = warnings,
        )
    }

    private fun extractOptions(obj: JSONObject): List<String> {
        val arr = obj.optJSONArray("options")
            ?: obj.optJSONArray("choices")
            ?: obj.optJSONArray("answers")
            ?: obj.optJSONArray("الاختيارات")
            ?: obj.optJSONArray("خيارات")
            ?: return emptyList()
        return buildList {
            for (j in 0 until arr.length()) {
                val value = arr.optString(j).trim()
                if (value.isNotBlank()) add(value)
            }
        }
    }

    private fun resolveCorrectIndex(obj: JSONObject, options: List<String>): Int? {
        // 1. Numeric index keys
        for (key in listOf("correctIndex", "answerIndex", "correct_index", "index")) {
            if (obj.has(key) && !obj.isNull(key)) {
                val raw = obj.opt(key)
                when (raw) {
                    is Number -> {
                        val idx = raw.toInt()
                        if (idx in options.indices) return idx
                    }
                    is String -> raw.trim().toIntOrNull()?.let { idx ->
                        if (idx in options.indices) return idx
                    }
                }
            }
        }

        // 2. Answer string/number keys (letter أ/ب/ج/د or A/B/C/D, 1-based number, or exact option text)
        for (key in listOf("correctAnswer", "correct_answer", "answer", "correct", "الاجابة", "الإجابة", "الاجابة_الصحيحة")) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val raw = obj.opt(key)
            if (raw is Number) {
                val zeroBased = raw.toInt()
                if (zeroBased in options.indices) return zeroBased
                if (zeroBased - 1 in options.indices) return zeroBased - 1
            }
            val ansText = raw?.toString()?.trim().orEmpty()
            if (ansText.isBlank()) continue

            // Exact text match (case-insensitive)
            val exactIdx = options.indexOfFirst { it.equals(ansText, ignoreCase = true) }
            if (exactIdx >= 0) return exactIdx

            // Letter or digit map (e.g. "أ", "B", "2")
            val mapped = arabicLetterMap[ansText.lowercase()]
            if (mapped != null && mapped in options.indices) return mapped

            // Loose contains match (helpful for Arabic hamza variations or leading prefix)
            val normalizedAns = normalizeArabic(ansText)
            val looseIdx = options.indexOfFirst { normalizeArabic(it) == normalizedAns }
            if (looseIdx >= 0) return looseIdx
        }
        return null
    }

    private fun normalizeArabic(text: String): String = text
        .trim()
        .lowercase()
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ة', 'ه')
        .replace('ى', 'ي')
        .replace(Regex("\\s+"), " ")

    private fun firstNonBlank(obj: JSONObject, vararg keys: String): String {
        for (key in keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                val value = obj.optString(key).trim()
                if (value.isNotBlank()) return value
            }
        }
        return ""
    }

    private fun optPositiveInt(obj: JSONObject, vararg keys: String): Int? {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val value = obj.optInt(key, -1)
            if (value > 0) return value
            obj.optString(key).trim().toIntOrNull()?.takeIf { it > 0 }?.let { return it }
        }
        return null
    }
}

/**
 * Device-local essay submission queue for offline/guest mode so both students and owner preview
 * experience complete end-to-end essay grading even without cloud sign-in.
 */
object LocalEssayStore {
    private const val PREF_NAME = "alqimma_essay_submissions"
    private const val KEY_LIST = "submissions_json"

    fun listAll(context: Context): List<EssaySubmission> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LIST, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        EssaySubmission(
                            id = o.optString("id"),
                            examId = o.optString("examId"),
                            examTitle = o.optString("examTitle"),
                            subject = o.optString("subject"),
                            questionIndex = o.optLong("questionIndex", 0L),
                            questionText = o.optString("questionText"),
                            modelAnswer = o.optString("modelAnswer"),
                            studentUid = o.optString("studentUid"),
                            studentName = o.optString("studentName"),
                            studentAnswer = o.optString("studentAnswer"),
                            maxMarks = o.optLong("maxMarks", 5L),
                            score = o.optLong("score", 0L),
                            status = o.optString("status", "PENDING"),
                            feedback = o.optString("feedback"),
                            gradedBy = o.optString("gradedBy"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun upsert(context: Context, submission: EssaySubmission): EssaySubmission {
        val id = submission.id.ifBlank { "local_essay_${UUID.randomUUID()}" }
        val saved = submission.copy(id = id)
        val current = listAll(context).filterNot { it.id == id }.toMutableList()
        current.add(0, saved)
        persist(context, current.take(150))
        return saved
    }

    fun grade(
        context: Context,
        submissionId: String,
        score: Long,
        feedback: String,
        status: String = "ADMIN_GRADED",
        gradedBy: String = "معلم القمة",
    ): EssaySubmission? {
        val current = listAll(context).toMutableList()
        val idx = current.indexOfFirst { it.id == submissionId }
        if (idx < 0) return null
        val updated = current[idx].copy(
            score = score.coerceIn(0L, current[idx].maxMarks.coerceAtLeast(1L)),
            feedback = feedback.trim(),
            status = status,
            gradedBy = gradedBy,
        )
        current[idx] = updated
        persist(context, current)
        return updated
    }

    private fun persist(context: Context, list: List<EssaySubmission>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("examId", s.examId)
                    put("examTitle", s.examTitle)
                    put("subject", s.subject)
                    put("questionIndex", s.questionIndex)
                    put("questionText", s.questionText)
                    put("modelAnswer", s.modelAnswer)
                    put("studentUid", s.studentUid)
                    put("studentName", s.studentName)
                    put("studentAnswer", s.studentAnswer)
                    put("maxMarks", s.maxMarks)
                    put("score", s.score)
                    put("status", s.status)
                    put("feedback", s.feedback)
                    put("gradedBy", s.gradedBy)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIST, arr.toString())
            .apply()
    }
}
