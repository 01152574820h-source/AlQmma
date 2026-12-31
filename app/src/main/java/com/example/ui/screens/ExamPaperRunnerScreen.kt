package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AiEssayGrader
import com.example.data.EssaySubmission
import com.example.data.Exam
import com.example.data.ExamAttempt
import com.example.data.ExamQuestion
import com.example.data.LocalEssayStore
import com.example.data.MistakeEntry
import com.example.data.SmartLearningStores
import com.example.ui.components.AlQimmaGradientButton
import com.example.ui.components.AlQimmaQuestionJumpStrip
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.QimmaPrimaryDeep
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Dedicated crisp white exam paper palette — intentionally high contrast in both light & dark themes.
private val PaperDeskBg = Color(0xFFEAF0FA)
private val PaperSheetBg = Color(0xFFFFFFFF)
private val PaperInk = Color(0xFF0A1D42)
private val PaperInkMuted = Color(0xFF4A5B7A)
private val PaperBorder = Color(0xFFD6E1F3)
private val PaperSelectedBg = Color(0xFFEAF2FF)
private val PaperCorrectInk = Color(0xFF0A8F55)
private val PaperCorrectBg = Color(0xFFE7F9F0)
private val PaperWrongInk = Color(0xFFC62828)
private val PaperWrongBg = Color(0xFFFFECEC)
private val PaperGoldInk = Color(0xFF8C5A00)
private val PaperGoldBg = Color(0xFFFFF6DB)

private val OptionLettersAr = listOf("أ", "ب", "ج", "د", "هـ", "و")

private data class EssayGradeUiState(
    val loading: Boolean = false,
    val score: Int? = null,
    val feedback: String = "",
    val missedPoints: List<String> = emptyList(),
    val status: String = "", // AI_GRADED | PENDING_ADMIN | ERROR
)

@Composable
fun ExamPaperRunnerScreen(
    exam: Exam,
    accountKey: String,
    studentName: String = "طالب القمة",
    onBack: () -> Unit,
    onSubmit: (Int, Int, (ExamAttempt?) -> Unit) -> Unit,
    onSubmitEssayToCloud: ((Exam, Int, ExamQuestion, String, Int?, String, (EssaySubmission?) -> Unit) -> Unit)? = null,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val questions = exam.questions
    val selectedAnswers = remember(exam.id) { mutableStateMapOf<Int, Int>() }
    val essayAnswers = remember(exam.id) { mutableStateMapOf<Int, String>() }
    val essayGrades = remember(exam.id) { mutableStateMapOf<Int, EssayGradeUiState>() }

    var submitted by remember(exam.id) { mutableStateOf(false) }
    var mcqEarnedMarks by remember(exam.id) { mutableIntStateOf(0) }
    var mcqTotalMarks by remember(exam.id) { mutableIntStateOf(0) }
    val totalDurationSec = (exam.durationMinutes.toInt() * 60).coerceAtLeast(60)
    var remainingSec by remember(exam.id) { mutableIntStateOf(totalDurationSec) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val answeredIndices = remember(selectedAnswers.size, essayAnswers.values.toList()) {
        buildSet {
            addAll(selectedAnswers.keys)
            essayAnswers.forEach { (idx, txt) -> if (txt.isNotBlank()) add(idx) }
        }
    }

    fun submitNow() {
        if (submitted) return
        var earnedMarks = 0
        var maxMcqMarks = 0
        var mcqCorrectCount = 0
        var mcqTotalCount = 0
        val wrongEntries = mutableListOf<MistakeEntry>()

        questions.forEachIndexed { idx, q ->
            if (!q.isEssay) {
                mcqTotalCount += 1
                maxMcqMarks += q.safeMarks
                val chosen = selectedAnswers[idx] ?: -1
                if (chosen == q.correctIndex.toInt()) {
                    mcqCorrectCount += 1
                    earnedMarks += q.safeMarks
                } else {
                    wrongEntries.add(
                        MistakeEntry(
                            subject = exam.subject,
                            examTitle = exam.title,
                            questionText = q.text,
                            options = q.options,
                            correctIndex = q.correctIndex.toInt(),
                            chosenIndex = chosen,
                            explanation = q.explanation,
                        )
                    )
                }
            }
        }
        if (wrongEntries.isNotEmpty()) {
            SmartLearningStores.recordMistakes(context, accountKey, wrongEntries)
        }
        mcqEarnedMarks = earnedMarks
        mcqTotalMarks = maxMcqMarks
        submitted = true

        // Submit MCQ score cleanly to cloud/local stats (fall back to totalQuestions if essay-only)
        val reportScore = if (mcqTotalCount > 0) mcqCorrectCount else answeredIndices.size
        val reportTotal = if (mcqTotalCount > 0) mcqTotalCount else questions.size.coerceAtLeast(1)
        onSubmit(reportScore, reportTotal) {}
        scope.launch { listState.animateScrollToItem(0) }
    }

    fun gradeEssayItemWithAi(qIdx: Int, q: ExamQuestion) {
        val ans = essayAnswers[qIdx].orEmpty().trim()
        if (ans.isBlank()) {
            essayGrades[qIdx] = EssayGradeUiState(
                status = "ERROR",
                feedback = "اكتب إجابتك أولاً ثم اضغط تصحيح بالذكاء الاصطناعي.",
            )
            return
        }
        essayGrades[qIdx] = EssayGradeUiState(loading = true)
        scope.launch {
            val res = AiEssayGrader.gradeEssay(
                subject = exam.subject,
                questionText = q.text,
                modelAnswer = q.modelAnswer,
                studentAnswer = ans,
                maxMarks = q.safeMarks,
            )
            res.onSuccess { graded ->
                essayGrades[qIdx] = EssayGradeUiState(
                    loading = false,
                    score = graded.score,
                    feedback = graded.feedbackAr,
                    missedPoints = graded.missedPoints,
                    status = "AI_GRADED",
                )
                // Persist AI-graded submission so student & admin both see the record
                if (onSubmitEssayToCloud != null) {
                    onSubmitEssayToCloud(exam, qIdx, q, ans, graded.score, graded.feedbackAr) {}
                } else {
                    LocalEssayStore.upsert(
                        context,
                        EssaySubmission(
                            examId = exam.id,
                            examTitle = exam.title,
                            subject = exam.subject,
                            questionIndex = qIdx.toLong(),
                            questionText = q.text,
                            modelAnswer = q.modelAnswer,
                            studentUid = accountKey,
                            studentName = studentName,
                            studentAnswer = ans,
                            maxMarks = q.safeMarks.toLong(),
                            score = graded.score.toLong(),
                            status = "AI_GRADED",
                            feedback = graded.feedbackAr,
                            gradedBy = "نِبراس AI",
                        )
                    )
                }
            }.onFailure { err ->
                essayGrades[qIdx] = EssayGradeUiState(
                    loading = false,
                    status = "ERROR",
                    feedback = err.localizedMessage ?: "تعذر التصحيح التلقائي الآن. أرسل الإجابة للمعلم للمراجعة.",
                )
            }
        }
    }

    fun sendEssayToAdmin(qIdx: Int, q: ExamQuestion) {
        val ans = essayAnswers[qIdx].orEmpty().trim()
        if (ans.isBlank()) {
            essayGrades[qIdx] = EssayGradeUiState(status = "ERROR", feedback = "اكتب إجابتك أولاً قبل الإرسال.")
            return
        }
        essayGrades[qIdx] = EssayGradeUiState(loading = true)
        if (onSubmitEssayToCloud != null) {
            onSubmitEssayToCloud(exam, qIdx, q, ans, null, "") { saved ->
                essayGrades[qIdx] = if (saved != null) {
                    EssayGradeUiState(
                        loading = false,
                        status = "PENDING_ADMIN",
                        feedback = "تم إرسال إجابتك للمعلم للمراجعة واعتماد الدرجة ✓",
                    )
                } else {
                    EssayGradeUiState(
                        loading = false,
                        status = "ERROR",
                        feedback = "تعذر الإرسال السحابي، حاول مجدداً.",
                    )
                }
            }
        } else {
            LocalEssayStore.upsert(
                context,
                EssaySubmission(
                    examId = exam.id,
                    examTitle = exam.title,
                    subject = exam.subject,
                    questionIndex = qIdx.toLong(),
                    questionText = q.text,
                    modelAnswer = q.modelAnswer,
                    studentUid = accountKey,
                    studentName = studentName,
                    studentAnswer = ans,
                    maxMarks = q.safeMarks.toLong(),
                    score = 0L,
                    status = "PENDING",
                )
            )
            essayGrades[qIdx] = EssayGradeUiState(
                loading = false,
                status = "PENDING_ADMIN",
                feedback = "تم حفظ إجابتك في قائمة تصحيح المعلم داخل لوحة المالك ✓",
            )
        }
    }

    LaunchedEffect(exam.id, submitted) {
        while (!submitted && remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
        }
        if (!submitted && remainingSec <= 0) {
            submitNow()
        }
    }

    val mins = remainingSec / 60
    val secs = remainingSec % 60
    val timerUrgent = remainingSec <= 60
    val timerWarn = remainingSec in 61..180
    val timerColor = when {
        timerUrgent -> Color(0xFFFF6B6B)
        timerWarn -> QimmaGold
        else -> Color.White
    }

    val correctSet = remember(submitted, selectedAnswers.size) {
        if (!submitted) emptySet()
        else questions.indices.filter { !questions[it].isEssay && selectedAnswers[it] == questions[it].correctIndex.toInt() }.toSet()
    }
    val wrongSet = remember(submitted, selectedAnswers.size) {
        if (!submitted) emptySet()
        else questions.indices.filter { !questions[it].isEssay && selectedAnswers[it] != null && selectedAnswers[it] != questions[it].correctIndex.toInt() }.toSet()
    }

    val essayEarnedMarks = essayGrades.values.sumOf { it.score ?: 0 }
    val essayTotalMarks = questions.filter { it.isEssay }.sumOf { it.safeMarks }
    val totalExamMarks = (mcqTotalMarks + essayTotalMarks).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PaperDeskBg),
    ) {
        // Royal Blue Printed Booklet Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(QimmaPrimaryDeep, QimmaPrimary)))
                .padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exam.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(exam.subject)
                            if (exam.unitName.isNotBlank()) append(" • ${exam.unitName}")
                            append(" • ${answeredIndices.size}/${questions.size}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, timerColor.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = "الوقت المتبقي", tint = timerColor, modifier = Modifier.size(16.dp))
                        Text(
                            text = "%02d:%02d".format(mins, secs),
                            style = MaterialTheme.typography.labelLarge,
                            color = timerColor,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }

        LinearProgressIndicator(
            progress = { if (questions.isEmpty()) 0f else answeredIndices.size.toFloat() / questions.size.toFloat() },
            modifier = Modifier.fillMaxWidth().height(4.dp),
            color = QimmaGold,
            trackColor = QimmaPrimaryDeep.copy(alpha = 0.25f),
        )

        AlQimmaQuestionJumpStrip(
            totalCount = questions.size,
            answeredIndices = answeredIndices,
            correctIndices = correctSet,
            wrongIndices = wrongSet,
            submitted = submitted,
            onJumpToQuestion = { qIdx ->
                scope.launch {
                    val target = qIdx + 1 + if (submitted) 1 else 0
                    listState.animateScrollToItem(target.coerceAtMost((listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)))
                }
            },
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                state = listState,
                modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Crisp White Exam Cover Header Sheet
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = PaperSheetBg,
                        border = BorderStroke(1.dp, PaperBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "ورقة امتحان القمة",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = QimmaPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Surface(
                                    shape = RoundedCornerShape(100.dp),
                                    color = PaperGoldBg,
                                ) {
                                    Text(
                                        text = "${exam.totalMarks} درجة • ${exam.durationMinutes} دقيقة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PaperGoldInk,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            HorizontalDivider(color = PaperBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${exam.gradeEnum.labelAr} • ${exam.mcqCount} اختياري" +
                                        if (exam.essayCount > 0) " • ${exam.essayCount} مقالي" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PaperInkMuted,
                                )
                                if (exam.pdfUrl.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(exam.pdfUrl)))
                                            }
                                        },
                                        border = BorderStroke(1.dp, QimmaPrimary.copy(0.4f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = QimmaPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("ملف PDF", color = QimmaPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Crisp White Result Card (shown after submission)
                if (submitted) {
                    item {
                        val combinedEarned = mcqEarnedMarks + essayEarnedMarks
                        val denom = if (essayTotalMarks > 0 && essayGrades.values.any { it.score != null }) totalExamMarks else mcqTotalMarks.coerceAtLeast(1)
                        val percent = ((if (essayTotalMarks > 0 && essayGrades.values.any { it.score != null }) combinedEarned else mcqEarnedMarks) * 100) / denom
                        val passed = percent >= exam.passPercent
                        val accent = if (passed) PaperCorrectInk else PaperWrongInk
                        val accentBg = if (passed) PaperCorrectBg else PaperWrongBg

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = PaperSheetBg,
                            border = BorderStroke(2.dp, accent.copy(alpha = 0.55f)),
                            shadowElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth().testTag("exam_result_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(accentBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            if (passed) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (passed) "أحسنت! نتيجة ممتازة" else "فرصة للتعلّم — حاول مجدداً",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = accent,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        Text(
                                            text = "الاختياري: $mcqEarnedMarks / $mcqTotalMarks درجة ($percent%)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PaperInk,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                if (essayTotalMarks > 0) {
                                    HorizontalDivider(color = PaperBorder)
                                    Text(
                                        text = "الأسئلة المقالية ($essayTotalMarks درجة): يمكنك الضغط أسفل كل سؤال مقالي لـ «صحّح بالذكاء الاصطناعي» أو «إرسال للمعلم».",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PaperInkMuted,
                                    )
                                }
                            }
                        }
                    }
                }

                // Individual Crisp White Question Sheets
                items(questions.size, key = { "paper_q_$it" }) { qIdx ->
                    val q = questions[qIdx]
                    val chosen = selectedAnswers[qIdx]
                    val essayText = essayAnswers[qIdx].orEmpty()
                    val essayGrade = essayGrades[qIdx]

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = PaperSheetBg,
                        border = BorderStroke(1.dp, PaperBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Question Header Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(QimmaPrimary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${qIdx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(100.dp),
                                    color = if (q.isEssay) PaperGoldBg else PaperSelectedBg,
                                ) {
                                    Text(
                                        text = if (q.isEssay) "سؤال مقالي" else "اختيار من متعدد",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (q.isEssay) PaperGoldInk else QimmaPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = if (q.safeMarks == 1) "درجة واحدة" else "${q.safeMarks} درجات",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PaperInkMuted,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            // Question Body Text
                            Text(
                                text = q.text,
                                style = MaterialTheme.typography.titleMedium,
                                color = PaperInk,
                                fontWeight = FontWeight.Bold,
                                lineHeight = MaterialTheme.typography.titleMedium.lineHeight * 1.15f,
                            )

                            if (!q.isEssay) {
                                // Crisp MCQ Option Cards
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    q.options.forEachIndexed { oIdx, option ->
                                        val isChosen = chosen == oIdx
                                        val isCorrect = oIdx == q.correctIndex.toInt()
                                        val borderCol = when {
                                            submitted && isCorrect -> PaperCorrectInk
                                            submitted && isChosen && !isCorrect -> PaperWrongInk
                                            isChosen -> QimmaPrimary
                                            else -> PaperBorder
                                        }
                                        val bgCol = when {
                                            submitted && isCorrect -> PaperCorrectBg
                                            submitted && isChosen && !isCorrect -> PaperWrongBg
                                            isChosen -> PaperSelectedBg
                                            else -> PaperSheetBg
                                        }
                                        val bubbleBg = when {
                                            submitted && isCorrect -> PaperCorrectInk
                                            submitted && isChosen && !isCorrect -> PaperWrongInk
                                            isChosen -> QimmaPrimary
                                            else -> PaperDeskBg
                                        }
                                        val bubbleInk = if (isChosen || (submitted && isCorrect)) Color.White else PaperInk

                                        Surface(
                                            onClick = { if (!submitted) selectedAnswers[qIdx] = oIdx },
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(if (isChosen || (submitted && isCorrect)) 1.8.dp else 1.dp, borderCol),
                                            color = bgCol,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .testTag("exam_q_${qIdx}_opt_$oIdx"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(bubbleBg),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = OptionLettersAr.getOrElse(oIdx) { "${oIdx + 1}" },
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = bubbleInk,
                                                        fontWeight = FontWeight.ExtraBold,
                                                    )
                                                }
                                                Text(
                                                    text = option,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = PaperInk,
                                                    fontWeight = if (isChosen || (submitted && isCorrect)) FontWeight.Bold else FontWeight.Normal,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (submitted && isCorrect) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "صحيح", tint = PaperCorrectInk, modifier = Modifier.size(20.dp))
                                                } else if (submitted && isChosen) {
                                                    Icon(Icons.Rounded.Cancel, contentDescription = "خطأ", tint = PaperWrongInk, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Clean White Paper Essay Answer Box
                                OutlinedTextField(
                                    value = essayText,
                                    onValueChange = { if (!submitted) essayAnswers[qIdx] = it },
                                    readOnly = submitted,
                                    placeholder = {
                                        Text(
                                            "اكتب إجابتك المقالية بخطوات منظمة هنا...",
                                            color = PaperInkMuted.copy(alpha = 0.7f),
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.EditNote, contentDescription = null, tint = QimmaPrimary)
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = PaperInk,
                                        unfocusedTextColor = PaperInk,
                                        focusedContainerColor = Color(0xFFFAFCFF),
                                        unfocusedContainerColor = Color(0xFFFAFCFF),
                                        focusedBorderColor = QimmaPrimary,
                                        unfocusedBorderColor = PaperBorder,
                                        cursorColor = QimmaPrimary,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    minLines = 4,
                                    maxLines = 10,
                                    modifier = Modifier.fillMaxWidth().testTag("essay_input_$qIdx"),
                                )
                                Text(
                                    text = "${essayText.trim().split(Regex("\\s+")).count { it.isNotBlank() }} كلمة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PaperInkMuted,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                // Post-submit Essay AI & Admin Grading Actions
                                if (submitted) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Button(
                                            onClick = { gradeEssayItemWithAi(qIdx, q) },
                                            enabled = essayGrade?.loading != true && essayText.isNotBlank(),
                                            colors = ButtonDefaults.buttonColors(containerColor = QimmaPrimary),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ai_grade_essay_$qIdx"),
                                        ) {
                                            if (essayGrade?.loading == true) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                            } else {
                                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                            }
                                            Spacer(Modifier.width(4.dp))
                                            Text("صحّح بالذكاء الاصطناعي", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = { sendEssayToAdmin(qIdx, q) },
                                            enabled = essayGrade?.loading != true && essayText.isNotBlank() && essayGrade?.status != "PENDING_ADMIN",
                                            border = BorderStroke(1.dp, QimmaPrimary.copy(0.45f)),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("send_essay_admin_$qIdx"),
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = QimmaPrimary, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("للمعلم", color = QimmaPrimary, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }

                                    essayGrade?.let { st ->
                                        if (!st.loading && st.feedback.isNotBlank()) {
                                            val boxBg = when (st.status) {
                                                "AI_GRADED" -> PaperSelectedBg
                                                "PENDING_ADMIN" -> PaperGoldBg
                                                else -> PaperWrongBg
                                            }
                                            val boxInk = when (st.status) {
                                                "AI_GRADED" -> QimmaPrimary
                                                "PENDING_ADMIN" -> PaperGoldInk
                                                else -> PaperWrongInk
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = boxBg,
                                                border = BorderStroke(1.dp, boxInk.copy(0.35f)),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    if (st.score != null) {
                                                        Text(
                                                            text = "درجة نِبراس AI: ${st.score} من ${q.safeMarks}",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = boxInk,
                                                            fontWeight = FontWeight.ExtraBold,
                                                        )
                                                    }
                                                    Text(
                                                        text = st.feedback,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = PaperInk,
                                                    )
                                                    if (st.missedPoints.isNotEmpty()) {
                                                        Text(
                                                            text = "نقاط يُنصح بإضافتها: ${st.missedPoints.joinToString(" • ")}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = PaperInkMuted,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (q.modelAnswer.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = PaperCorrectBg,
                                            border = BorderStroke(1.dp, PaperCorrectInk.copy(0.35f)),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(
                                                    text = "الإجابة النموذجية:",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = PaperCorrectInk,
                                                    fontWeight = FontWeight.ExtraBold,
                                                )
                                                Text(q.modelAnswer, style = MaterialTheme.typography.bodySmall, color = PaperInk)
                                            }
                                        }
                                    }
                                }
                            }

                            // Explanation callout after submission
                            if (submitted && q.explanation.isNotBlank()) {
                                Surface(
                                    color = PaperSelectedBg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "التفسير: ${q.explanation}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PaperInk,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Sticky Submit Bar
        Surface(
            color = PaperSheetBg,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, PaperBorder),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                if (!submitted) {
                    AlQimmaGradientButton(
                        text = "تسليم ورقة الامتحان وعرض التصحيح",
                        icon = Icons.Rounded.CheckCircle,
                        onClick = { submitNow() },
                        enabled = answeredIndices.isNotEmpty() && questions.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_exam_button"),
                    )
                } else {
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = QimmaPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp),
                    ) {
                        Text("العودة إلى قائمة الامتحانات", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
