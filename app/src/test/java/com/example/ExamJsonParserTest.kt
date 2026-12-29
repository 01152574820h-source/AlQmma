package com.example

import com.example.data.ExamJsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExamJsonParserTest {

    @Test
    fun sampleTemplate_parsesCleanlyWithMcqAndEssay() {
        val result = ExamJsonParser.parse(ExamJsonParser.SAMPLE_EXAM_JSON_TEMPLATE)
        assertTrue("Expected Success, got $result", result is ExamJsonParser.ParseResult.Success)
        val ok = result as ExamJsonParser.ParseResult.Success
        assertEquals("الفيزياء", ok.metadata.subject)
        assertEquals("الوحدة الأولى", ok.metadata.unitName)
        assertEquals(30, ok.metadata.durationMinutes)
        assertEquals(60, ok.metadata.passPercent)
        assertEquals(2, ok.mcqCount)
        assertEquals(1, ok.essayCount)
        assertEquals(6, ok.totalMarks) // 1 + 2 + 3
        assertTrue(ok.questions[2].isEssay)
        assertTrue(ok.questions[2].modelAnswer.contains("للنحاس"))
        assertFalse(ok.questions[0].isEssay)
        assertEquals(0L, ok.questions[0].correctIndex) // "الأمبير"
        assertEquals(2L, ok.questions[1].correctIndex) // index 2
    }

    @Test
    fun rawArray_supportsArabicLetterAndEnglishAliases() {
        val json = """
            [
              {
                "question": "عاصمة مصر هي:",
                "choices": ["الإسكندرية", "القاهرة", "أسوان", "المنصورة"],
                "answer": "ب",
                "points": 2
              },
              {
                "prompt": "فسر أهمية قناة السويس للتجارة العالمية.",
                "modelAnswer": "تربط بين البحر الأحمر والمتوسط وتختصر زمن الرحلات البحرية.",
                "marks": 4
              }
            ]
        """.trimIndent()
        val result = ExamJsonParser.parse(json) as ExamJsonParser.ParseResult.Success
        assertEquals(2, result.questions.size)
        assertEquals(1L, result.questions[0].correctIndex) // "ب" -> index 1
        assertEquals(2, result.questions[0].safeMarks)
        assertTrue(result.questions[1].isEssay)
        assertEquals(4, result.questions[1].safeMarks)
        assertEquals(6, result.totalMarks)
    }

    @Test
    fun invalidJson_returnsClearArabicError() {
        val result = ExamJsonParser.parse("{ broken json")
        assertTrue(result is ExamJsonParser.ParseResult.Error)
        val err = result as ExamJsonParser.ParseResult.Error
        assertTrue(err.message.contains("JSON"))
    }

    @Test
    fun markdownFencedJson_isAccepted() {
        val wrapped = "```json\n" + ExamJsonParser.SAMPLE_EXAM_JSON_TEMPLATE + "\n```"
        val result = ExamJsonParser.parse(wrapped)
        assertTrue(result is ExamJsonParser.ParseResult.Success)
    }
}
