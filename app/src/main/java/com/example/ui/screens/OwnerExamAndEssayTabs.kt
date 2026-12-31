package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.AccessLevel
import com.example.data.AiEssayGrader
import com.example.data.EGYPTIAN_SUBJECTS
import com.example.data.EssaySubmission
import com.example.data.Exam
import com.example.data.ExamJsonParser
import com.example.data.ExamQuestion
import com.example.data.Grade
import com.example.data.LocalEssayStore
import com.example.data.Track
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaEmptyState
import com.example.ui.components.AlQimmaGradientButton
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.StatusDangerDark
import com.example.ui.theme.StatusSuccessDark
import com.example.ui.theme.StatusWarningDark
import kotlinx.coroutines.launch

data class SmartExamDraft(
    val title: String,
    val subject: String,
    val unitName: String,
    val pdfUrl: String,
    val grade: Grade,
    val track: Track,
    val durationMinutes: Int,
    val passPercent: Int,
    val accessLevel: AccessLevel,
    val questions: List<ExamQuestion>,
)

@Composable
fun SmartExamBuilderDialog(
    dialogTitle: String,
    initialExam: Exam? = null,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit,
    onSave: (SmartExamDraft) -> Unit,
) {
    val context = LocalContext.current

    var title by remember { mutableStateOf(initialExam?.title.orEmpty()) }
    var subject by remember { mutableStateOf(initialExam?.subject?.ifBlank { EGYPTIAN_SUBJECTS.first() } ?: EGYPTIAN_SUBJECTS.first()) }
    var unitName by remember { mutableStateOf(initialExam?.unitName.orEmpty()) }
    var pdfUrl by remember { mutableStateOf(initialExam?.pdfUrl.orEmpty()) }
    var grade by remember { mutableStateOf(initialExam?.gradeEnum ?: Grade.THIRD) }
    var track by remember { mutableStateOf(Track.safeParse(initialExam?.track)) }
    var durationMins by remember { mutableStateOf((initialExam?.durationMinutes ?: 30L).toString()) }
    var passPercent by remember { mutableStateOf((initialExam?.passPercent ?: 60L).toString()) }
    var access by remember { mutableStateOf(initialExam?.accessEnum ?: AccessLevel.FREE) }

    val questions = remember {
        mutableStateListOf<ExamQuestion>().apply {
            if (initialExam != null) addAll(initialExam.questions)
        }
    }

    // 0 = JSON/GSON Import, 1 = Manual MCQ/Essay Builder
    var builderMode by remember { mutableIntStateOf(0) }
    var rawJson by remember { mutableStateOf("") }
    var parseError by remember { mutableStateOf<String?>(null) }
    var parseWarnings by remember { mutableStateOf<List<String>>(emptyList()) }
    var importedBanner by remember { mutableStateOf<String?>(null) }

    // Manual builder states
    var manualIsEssay by remember { mutableStateOf(false) }
    var qText by remember { mutableStateOf("") }
    var opt0 by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }
    var modelAnswer by remember { mutableStateOf("") }
    var explanation by remember { mutableStateOf("") }
    var marksInput by remember { mutableStateOf("1") }

    fun applyParsedJson(text: String) {
        when (val result = ExamJsonParser.parse(text)) {
            is ExamJsonParser.ParseResult.Error -> {
                parseError = result.message
                parseWarnings = emptyList()
                importedBanner = null
            }
            is ExamJsonParser.ParseResult.Success -> {
                parseError = null
                parseWarnings = result.warnings
                if (result.metadata.title.isNotBlank()) title = result.metadata.title
                if (result.metadata.subject.isNotBlank()) subject = result.metadata.subject
                if (result.metadata.unitName.isNotBlank()) unitName = result.metadata.unitName
                if (result.metadata.pdfUrl.isNotBlank()) pdfUrl = result.metadata.pdfUrl
                result.metadata.durationMinutes?.let { durationMins = it.toString() }
                result.metadata.passPercent?.let { passPercent = it.coerceIn(1, 100).toString() }
                questions.clear()
                questions.addAll(result.questions)
                importedBanner = "تم استيراد ${result.questions.size} سؤال (${result.mcqCount} اختياري • ${result.essayCount} مقالي • ${result.totalMarks} درجة) ✓"
            }
        }
    }

    val openJsonFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { content ->
                rawJson = content
                applyParsedJson(content)
            }.onFailure {
                parseError = "تعذر قراءة الملف المختار. جرّب نسخ النص ولصقه مباشرة."
            }
        }
    }

    val mcqCount = questions.count { !it.isEssay }
    val essayCount = questions.count { it.isEssay }
    val totalMarks = questions.sumOf { it.safeMarks }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(dialogTitle, fontWeight = FontWeight.Bold)
                if (questions.isNotEmpty()) {
                    Text(
                        "$mcqCount اختياري • $essayCount مقالي • $totalMarks درجة",
                        style = MaterialTheme.typography.labelSmall,
                        color = QimmaGold,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("اسم الامتحان (مثال: امتحان الوحدة الأولى)") },
                    modifier = Modifier.fillMaxWidth().testTag("exam_title_input"),
                    singleLine = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = unitName,
                        onValueChange = { unitName = it },
                        label = { Text("الوحدة / الباب") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = durationMins,
                        onValueChange = { durationMins = it.filter(Char::isDigit).take(3) },
                        label = { Text("دقائق") },
                        modifier = Modifier.weight(0.55f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = passPercent,
                        onValueChange = { passPercent = it.filter(Char::isDigit).take(3) },
                        label = { Text("نجاح %") },
                        modifier = Modifier.weight(0.55f),
                        singleLine = true,
                    )
                }

                Text("الصف الدراسي", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Grade.entries) { g ->
                        FilterChip(
                            selected = grade == g,
                            onClick = { grade = g },
                            label = { Text(g.labelAr) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                Text("الشعبة / المسار", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Track.entries) { t ->
                        FilterChip(
                            selected = track == t,
                            onClick = { track = t },
                            label = { Text(t.labelAr) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                Text("المادة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EGYPTIAN_SUBJECTS) { s ->
                        FilterChip(
                            selected = subject == s,
                            onClick = { subject = s },
                            label = { Text(s) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccessLevel.entries.forEach { a ->
                        FilterChip(
                            selected = access == a,
                            onClick = { access = a },
                            label = { Text(if (a == AccessLevel.PRO) "مشتركين VIP" else "مجاني للكل") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = pdfUrl,
                    onValueChange = { pdfUrl = it },
                    label = { Text("رابط مذكرة PDF للامتحان (اختياري)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                // Mode Switch: JSON/GSON Import vs Manual
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = builderMode == 0,
                        onClick = { builderMode = 0 },
                        leadingIcon = { Icon(Icons.Rounded.DataObject, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("استيراد JSON / GSON") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("exam_mode_json"),
                    )
                    FilterChip(
                        selected = builderMode == 1,
                        onClick = { builderMode = 1 },
                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("إضافة سؤال يدوياً") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("exam_mode_manual"),
                    )
                }

                if (builderMode == 0) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = QimmaPrimary.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, QimmaElectric.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                "ارفع ملف .json أو الصق نص JSON يحتوي أسئلة اختيار من متعدد (MCQ) ومقالي (ESSAY) مع الإجابة النموذجية.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        openJsonFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pick_json_file_button"),
                                ) {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ملف JSON", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("alqimma_exam_template", ExamJsonParser.SAMPLE_EXAM_JSON_TEMPLATE))
                                        rawJson = ExamJsonParser.SAMPLE_EXAM_JSON_TEMPLATE
                                        onNotify("تم نسخ وتعبئة قالب JSON الجاهز ✓")
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("copy_json_template_button"),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("قالب جاهز", maxLines = 1)
                                }
                            }
                            OutlinedTextField(
                                value = rawJson,
                                onValueChange = { rawJson = it },
                                label = { Text("نص JSON / GSON") },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp).testTag("exam_json_input"),
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                maxLines = 8,
                            )
                            AlQimmaGradientButton(
                                text = "تحليل ومعاينة الأسئلة",
                                icon = Icons.Rounded.DataObject,
                                onClick = { applyParsedJson(rawJson) },
                                enabled = rawJson.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().testTag("parse_json_button"),
                            )
                            parseError?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodySmall, color = StatusDangerDark, fontWeight = FontWeight.Bold)
                            }
                            importedBanner?.let { ok ->
                                Text(ok, style = MaterialTheme.typography.bodySmall, color = StatusSuccessDark, fontWeight = FontWeight.Bold)
                            }
                            if (parseWarnings.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    parseWarnings.forEach { w ->
                                        Text("• $w", style = MaterialTheme.typography.labelSmall, color = StatusWarningDark)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Manual MCQ / Essay Builder
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !manualIsEssay,
                            onClick = { manualIsEssay = false; marksInput = "1" },
                            label = { Text("اختيار من متعدد") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                        FilterChip(
                            selected = manualIsEssay,
                            onClick = { manualIsEssay = true; marksInput = "5" },
                            label = { Text("سؤال مقالي") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                    OutlinedTextField(value = qText, onValueChange = { qText = it }, label = { Text("نص السؤال") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = marksInput,
                        onValueChange = { marksInput = it.filter(Char::isDigit).take(2) },
                        label = { Text("درجة السؤال") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(0.5f),
                    )
                    if (!manualIsEssay) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(value = opt0, onValueChange = { opt0 = it }, label = { Text("أ") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("ب") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("ج") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("د") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        val arabicOpts = listOf("أ", "ب", "ج", "د")
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            (0..3).forEach { i ->
                                FilterChip(
                                    selected = correctIdx == i,
                                    onClick = { correctIdx = i },
                                    label = { Text("صح: ${arabicOpts[i]}") },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = modelAnswer,
                            onValueChange = { modelAnswer = it },
                            label = { Text("الإجابة النموذجية للتصحيح بالذكاء الاصطناعي والمعلم") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                        )
                    }
                    OutlinedTextField(
                        value = explanation,
                        onValueChange = { explanation = it },
                        label = { Text("الشرح / التفسير (اختياري)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedButton(
                        enabled = qText.isNotBlank() &&
                            (manualIsEssay || (opt0.isNotBlank() && opt1.isNotBlank())) &&
                            questions.size < 60,
                        onClick = {
                            val marks = (marksInput.toLongOrNull() ?: if (manualIsEssay) 5L else 1L).coerceIn(1L, 50L)
                            if (manualIsEssay) {
                                questions.add(
                                    ExamQuestion(
                                        text = qText.trim(),
                                        options = emptyList(),
                                        correctIndex = 0L,
                                        explanation = explanation.trim(),
                                        type = "ESSAY",
                                        modelAnswer = modelAnswer.ifBlank { "يُقيَّم وفق الفهم الدقيق والخطوات العلمية." }.trim(),
                                        marks = marks,
                                    )
                                )
                            } else {
                                val opts = listOf(opt0, opt1, opt2, opt3).filter { it.isNotBlank() }
                                questions.add(
                                    ExamQuestion(
                                        text = qText.trim(),
                                        options = opts,
                                        correctIndex = correctIdx.coerceIn(0, opts.lastIndex).toLong(),
                                        explanation = explanation.trim(),
                                        type = "MCQ",
                                        marks = marks,
                                    )
                                )
                            }
                            qText = ""; opt0 = ""; opt1 = ""; opt2 = ""; opt3 = ""
                            explanation = ""; modelAnswer = ""; correctIdx = 0
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("إضافة السؤال للقائمة")
                    }
                }

                // Live Preview of Parsed/Added Questions
                if (questions.isNotEmpty()) {
                    Text(
                        "معاينة أسئلة الامتحان (${questions.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = QimmaGold,
                    )
                    questions.forEachIndexed { idx, q ->
                        AlQimmaCard(
                            borderColor = if (q.isEssay) QimmaGold.copy(0.4f) else QimmaElectric.copy(0.35f),
                            contentPadding = PaddingValues(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AlQimmaBadge(
                                            text = if (q.isEssay) "مقالي" else "اختياري",
                                            containerColor = if (q.isEssay) QimmaGold.copy(0.2f) else QimmaElectric.copy(0.2f),
                                            contentColor = if (q.isEssay) QimmaGold else QimmaElectric,
                                        )
                                        AlQimmaBadge(text = "${q.safeMarks} د")
                                    }
                                    Text(
                                        "${idx + 1}. ${q.text}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!q.isEssay && q.options.isNotEmpty()) {
                                        val correctText = q.options.getOrNull(q.correctIndex.toInt()).orEmpty()
                                        Text("✓ $correctText", style = MaterialTheme.typography.labelSmall, color = StatusSuccessDark)
                                    } else if (q.modelAnswer.isNotBlank()) {
                                        Text(
                                            "النموذجية: ${q.modelAnswer}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                IconButton(onClick = { questions.removeAt(idx) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف السؤال", tint = StatusDangerDark)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && questions.isNotEmpty(),
                onClick = {
                    onSave(
                        SmartExamDraft(
                            title = title.trim(),
                            subject = subject.trim(),
                            unitName = unitName.trim(),
                            pdfUrl = pdfUrl.trim(),
                            grade = grade,
                            track = track,
                            durationMinutes = (durationMins.toIntOrNull() ?: 30).coerceIn(1, 360),
                            passPercent = (passPercent.toIntOrNull() ?: 60).coerceIn(1, 100),
                            accessLevel = access,
                            questions = questions.toList(),
                        )
                    )
                },
                modifier = Modifier.testTag("save_smart_exam_button"),
            ) {
                Text("حفظ ونشر الامتحان", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@Composable
fun OwnerEssayGradingTab(
    cloudSubmissionsState: UiState<List<EssaySubmission>>,
    onGradeCloud: (submissionId: String, score: Int, maxMarks: Int, feedback: String) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var filterMode by remember { mutableIntStateOf(0) } // 0=الكل, 1=بانتظار التصحيح, 2=تم التصحيح
    var localRefresh by remember { mutableIntStateOf(0) }
    var aiLoadingId by remember { mutableStateOf<String?>(null) }

    val cloudList = (cloudSubmissionsState as? UiState.Success)?.data.orEmpty()
    val localList = remember(localRefresh) { LocalEssayStore.listAll(context) }

    val merged = remember(cloudList, localList) {
        val cloudIds = cloudList.map { it.id }.toSet()
        cloudList + localList.filterNot { it.id in cloudIds }
    }
    val filtered = remember(merged, filterMode) {
        when (filterMode) {
            1 -> merged.filter { it.status == "PENDING" }
            2 -> merged.filter { it.status != "PENDING" }
            else -> merged
        }
    }
    val pendingCount = merged.count { it.status == "PENDING" }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "تصحيح الأسئلة المقالية ($pendingCount بانتظار المراجعة)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    "راجع إجابات الطلاب مقابل الإجابة النموذجية، أو اضغط اقتراح تصحيح بالذكاء الاصطناعي ثم اعتمد الدرجة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = filterMode == 0,
                            onClick = { filterMode = 0 },
                            label = { Text("الكل (${merged.size})") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterMode == 1,
                            onClick = { filterMode = 1 },
                            label = { Text("قيد الانتظار ($pendingCount)") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterMode == 2,
                            onClick = { filterMode = 2 },
                            label = { Text("مُصحَّح (${merged.size - pendingCount})") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                AlQimmaEmptyState(
                    title = "لا توجد إجابات مقالية في هذه القائمة",
                    message = "عندما يرسل أي طالب سؤالاً مقالياً من داخل ورقة الامتحان سيظهر هنا فوراً للتصحيح.",
                    icon = Icons.Rounded.EditNote,
                )
            }
        } else {
            items(filtered, key = { it.id }) { sub ->
                val isLocal = sub.id.startsWith("local_essay_")
                var scoreText by remember(sub.id, sub.score) { mutableStateOf(sub.score.toString()) }
                var feedbackText by remember(sub.id, sub.feedback) { mutableStateOf(sub.feedback) }
                val isAiLoading = aiLoadingId == sub.id
                val statusColor = when (sub.status) {
                    "ADMIN_GRADED" -> StatusSuccessDark
                    "AI_GRADED" -> QimmaElectric
                    else -> StatusWarningDark
                }
                val statusLabel = when (sub.status) {
                    "ADMIN_GRADED" -> "معتمد من المعلم ✓"
                    "AI_GRADED" -> "مُصحَّح بالذكاء الاصطناعي"
                    else -> "بانتظار التصحيح"
                }

                AlQimmaCard(borderColor = statusColor.copy(alpha = 0.45f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AlQimmaBadge(text = sub.subject)
                                AlQimmaBadge(
                                    text = statusLabel,
                                    containerColor = statusColor.copy(0.16f),
                                    contentColor = statusColor,
                                )
                            }
                            Text(
                                "${sub.score} / ${sub.maxMarks}",
                                style = MaterialTheme.typography.titleSmall,
                                color = QimmaGold,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Text(
                            "الطالب: ${sub.studentName} • ${sub.examTitle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "السؤال: ${sub.questionText}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, QimmaPrimary.copy(0.25f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("إجابة الطالب:", style = MaterialTheme.typography.labelSmall, color = QimmaPrimary, fontWeight = FontWeight.Bold)
                                Text(sub.studentAnswer, style = MaterialTheme.typography.bodySmall, color = Color(0xFF0A1D42))
                            }
                        }
                        if (sub.modelAnswer.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusSuccessDark.copy(alpha = 0.1f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("الإجابة النموذجية:", style = MaterialTheme.typography.labelSmall, color = StatusSuccessDark, fontWeight = FontWeight.Bold)
                                    Text(sub.modelAnswer, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = scoreText,
                                onValueChange = { scoreText = it.filter(Char::isDigit).take(2) },
                                label = { Text("الدرجة / ${sub.maxMarks}") },
                                singleLine = true,
                                modifier = Modifier.width(120.dp),
                            )
                            OutlinedButton(
                                enabled = !isAiLoading,
                                onClick = {
                                    aiLoadingId = sub.id
                                    scope.launch {
                                        val res = AiEssayGrader.gradeEssay(
                                            subject = sub.subject,
                                            questionText = sub.questionText,
                                            modelAnswer = sub.modelAnswer,
                                            studentAnswer = sub.studentAnswer,
                                            maxMarks = sub.maxMarks.toInt(),
                                        )
                                        res.onSuccess { graded ->
                                            scoreText = graded.score.toString()
                                            val missed = if (graded.missedPoints.isNotEmpty()) {
                                                "\nنقاط ينقص ذكرها: ${graded.missedPoints.joinToString("، ")}"
                                            } else ""
                                            feedbackText = graded.feedbackAr + missed
                                            onNotify("اقترح الذكاء الاصطناعي ${graded.score}/${sub.maxMarks} — راجع ثم اعتمد ✓")
                                        }.onFailure { err ->
                                            onNotify(err.localizedMessage ?: "تعذر التصحيح بالذكاء الاصطناعي الآن.")
                                        }
                                        aiLoadingId = null
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                if (isAiLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(4.dp))
                                Text("اقتراح AI", maxLines = 1)
                            }
                        }
                        OutlinedTextField(
                            value = feedbackText,
                            onValueChange = { feedbackText = it },
                            label = { Text("ملاحظة المعلم للطالب") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                        )
                        AlQimmaGradientButton(
                            text = "اعتماد الدرجة وإرسال للطالب",
                            icon = Icons.Rounded.CheckCircle,
                            goldAccent = true,
                            onClick = {
                                val finalScore = (scoreText.toIntOrNull() ?: 0).coerceIn(0, sub.maxMarks.toInt().coerceAtLeast(1))
                                if (isLocal) {
                                    LocalEssayStore.grade(context, sub.id, finalScore.toLong(), feedbackText)
                                    localRefresh += 1
                                    onNotify("تم اعتماد الدرجة ($finalScore/${sub.maxMarks}) محلياً ✓")
                                } else {
                                    onGradeCloud(sub.id, finalScore, sub.maxMarks.toInt(), feedbackText)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("approve_essay_${sub.id}"),
                        )
                    }
                }
            }
        }
    }
}
