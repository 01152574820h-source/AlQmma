package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AgentAppContext
import com.example.data.AgentApprovalAction
import com.example.data.AgentMode
import com.example.data.AiAgentTask
import com.example.data.AiSession
import com.example.data.EGYPTIAN_SUBJECTS
import com.example.data.Lesson
import com.example.data.NibrasAiViewModel
import com.example.data.NibrasFlashcardsState
import com.example.data.NibrasQuizState
import com.example.data.NibrasStudyPlanState
import com.example.data.PdfPageExtractor
import com.example.data.StudyPlanSuggestion
import com.example.data.UserProfile
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaDrawableImage
import com.example.ui.components.AlQimmaGradientButton
import com.example.ui.components.accentTextColor
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.QimmaPrimaryDeep
import com.example.ui.theme.StatusDangerDark
import com.example.ui.theme.StatusSuccessDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NibrasScreen(
    profile: UserProfile?,
    aiViewModel: NibrasAiViewModel,
    agentContext: AgentAppContext = AgentAppContext(profile = profile),
    savedSessions: List<AiSession> = emptyList(),
    savedTasks: List<AiAgentTask> = emptyList(),
    onApplyAiStudyPlan: (List<StudyPlanSuggestion>, () -> Unit) -> Unit = { _, cb -> cb() },
    onMarkAllNotificationsRead: () -> Unit = {},
    onOpenLesson: (Lesson) -> Unit = {},
    onOpenTeacher: (String) -> Unit = {},
    onDeleteSession: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val messages by aiViewModel.messages.collectAsState()
    val isSending by aiViewModel.isSending.collectAsState()
    val errorMsg by aiViewModel.errorMessage.collectAsState()
    val quizState by aiViewModel.quizState.collectAsState()
    val flashcardsState by aiViewModel.flashcardsState.collectAsState()
    val planState by aiViewModel.studyPlanState.collectAsState()
    val evalState by aiViewModel.evalState.collectAsState()
    val agentMode by aiViewModel.agentMode.collectAsState()
    val activePlan by aiViewModel.activePlan.collectAsState()
    val pendingApproval by aiViewModel.pendingApproval.collectAsState()

    var input by remember { mutableStateOf("") }
    var activeToolSheet by remember { mutableStateOf<String?>(null) }
    var showSessionsSheet by remember { mutableStateOf(false) }
    var toolSubject by remember { mutableStateOf(EGYPTIAN_SUBJECTS.first()) }
    var toolTopic by remember { mutableStateOf("") }
    var quizCount by remember { mutableIntStateOf(5) }
    var quizDiff by remember { mutableStateOf("متوسط") }
    var planHours by remember { mutableIntStateOf(4) }
    var copiedMsgId by remember { mutableStateOf<String?>(null) }
    var pdfExtracting by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val gradeLabel = profile?.gradeEnum?.labelAr ?: "الثالث الثانوي"
    val trackLabel = profile?.trackEnum?.labelAr ?: "علمي علوم"

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length, activePlan?.steps?.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    LaunchedEffect(copiedMsgId) {
        if (copiedMsgId != null) {
            delay(1800L)
            copiedMsgId = null
        }
    }

    val scope = rememberCoroutineScope()

    // Zero-permission Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    runCatching {
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
                        var sample = 1
                        while (maxSide / sample > 1280) sample *= 2
                        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
                    }.getOrNull()
                }
                if (bitmap != null) {
                    aiViewModel.sendImageQuestion(bitmap, input, gradeLabel, trackLabel)
                    input = ""
                }
            }
        }
    }

    // Zero-permission System Document Picker for PDF analysis
    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && !isSending) {
            pdfExtracting = true
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    PdfPageExtractor.extractPages(context, uri, maxPages = 3, maxDimPx = 1024)
                }
                pdfExtracting = false
                res.onSuccess { payload ->
                    aiViewModel.setAgentMode(AgentMode.PDF)
                    aiViewModel.analyzePdfDocument(payload, input, gradeLabel, trackLabel)
                    input = ""
                }.onFailure { err ->
                    android.widget.Toast.makeText(
                        context,
                        err.message ?: "تعذر قراءة ملف PDF",
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    val quickPrompts = when (agentMode) {
        AgentMode.AGENT -> listOf(
            "حلّل تقدمي وجهّز خطة مذاكرة لليوم",
            "ابحث عن دروس الفيزياء المتاحة والمدرسين",
            "ما المواد التي أحتاج مراجعتها حسب امتحاناتي؟",
            "اعرض إشعاراتي غير المقروءة وميّزها كمقروءة",
        )
        AgentMode.CHAT -> listOf(
            "اشرح قانون كيرشوف الثاني بمثال محلول",
            "لخّص الفارق بين الدعامة الفسيولوجية والتركيبية",
            "إزاي أحل أسئلة المشتقات في النحو بسهولة؟",
            "اديني أهم قوانين الباب الأول كيمياء",
        )
        AgentMode.PDF -> listOf(
            "لخّص الملف في نقاط مركّزة للحفظ",
            "استخرج أهم القوانين والتعريفات من الصفحات",
            "كوّن 3 أسئلة امتحان من هذا الملف مع الحل",
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header + Mode Switcher + Agent Tools
        Surface(
            color = Color.Transparent,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(QimmaPrimaryDeep, NavyDeep)
                    )
                ),
        ) {
            Column {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = NavyDeep,
                            border = BorderStroke(2.dp, QimmaGold),
                            shadowElevation = 6.dp,
                        ) {
                            AlQimmaDrawableImage(
                                resId = R.drawable.img_nibras_ai_1798324065257,
                                contentDescription = "وكيل القمة الذكي",
                                modifier = Modifier.size(46.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "نِبراس • وكيل القمة",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                            Text(
                                "$gradeLabel • ${agentMode.labelAr} • 11 أداة ذكية",
                                style = MaterialTheme.typography.labelSmall,
                                color = QimmaGold,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        IconButton(
                            onClick = { showSessionsSheet = true },
                            modifier = Modifier.testTag("nibras_sessions_button"),
                        ) {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = "الجلسات والمهام المحفوظة",
                                tint = AccentCyan,
                            )
                        }
                        IconButton(
                            onClick = { aiViewModel.clearChat() },
                            enabled = !isSending && messages.size > 1,
                            modifier = Modifier.testTag("nibras_clear_chat_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "بدء جلسة جديدة",
                                tint = if (messages.size > 1) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.3f),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    AgentModeSwitcher(selected = agentMode, onSelect = aiViewModel::setAgentMode)
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            NibrasToolChip("اختبار ذكي", Icons.Rounded.Quiz, QimmaGold, "nibras_quiz_button") {
                                activeToolSheet = "quiz"
                            }
                        }
                        item {
                            NibrasToolChip("تقييم إجابة", Icons.AutoMirrored.Rounded.FactCheck, AccentCyan, "nibras_eval_button") {
                                activeToolSheet = "eval"
                            }
                        }
                        item {
                            NibrasToolChip("بطاقات مراجعة", Icons.Rounded.Style, Color(0xFF93C5FD), "nibras_cards_button") {
                                activeToolSheet = "cards"
                            }
                        }
                        item {
                            NibrasToolChip("خطة مذاكرة", Icons.Rounded.CalendarMonth, StatusSuccessDark, "nibras_plan_button") {
                                activeToolSheet = "plan"
                            }
                        }
                        item {
                            NibrasToolChip("تحليل PDF", Icons.Rounded.Description, QimmaGold, "nibras_pdf_chip") {
                                pdfPickerLauncher.launch(arrayOf("application/pdf"))
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(QimmaGold.copy(alpha = 0.35f)),
                )
            }
        }

        // Quick suggestions
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(quickPrompts) { prompt ->
                Surface(
                    onClick = {
                        when (agentMode) {
                            AgentMode.AGENT -> aiViewModel.runAgentTask(prompt, agentContext, gradeLabel, trackLabel)
                            AgentMode.CHAT -> aiViewModel.sendMessage(prompt, gradeLabel, trackLabel)
                            AgentMode.PDF -> input = prompt
                        }
                    },
                    shape = RoundedCornerShape(100.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, QimmaPrimary.copy(alpha = 0.32f)),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(16.dp))
                        Text(prompt, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Chat & Agent Execution list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            activePlan?.let { plan ->
                item(key = "active_plan_${plan.taskId}") {
                    AgentTaskExecutionCard(
                        plan = plan,
                        onRetry = { aiViewModel.retryFailedStep(agentContext, gradeLabel, trackLabel) },
                        onDismiss = { aiViewModel.dismissActivePlan() },
                        onOpenLesson = onOpenLesson,
                        onOpenTeacher = onOpenTeacher,
                    )
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isCopied = copiedMsgId == msg.id
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    if (!msg.fromUser) {
                        AlQimmaDrawableImage(
                            resId = R.drawable.img_nibras_ai_1798324065257,
                            contentDescription = null,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (msg.fromUser) 18.dp else 4.dp,
                            bottomEnd = if (msg.fromUser) 4.dp else 18.dp,
                        ),
                        color = if (msg.fromUser) QimmaPrimary else MaterialTheme.colorScheme.surfaceContainer,
                        border = if (msg.fromUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(if (msg.fromUser) 0.82f else 0.86f),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (msg.imageAttached) {
                                AlQimmaBadge(
                                    text = "مرفق صورة / صفحات PDF",
                                    containerColor = Color.White.copy(0.2f),
                                    contentColor = Color.White,
                                    icon = Icons.Rounded.Image,
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.fromUser) Color.White else MaterialTheme.colorScheme.onSurface,
                            )
                            if (!msg.fromUser && msg.text.length > 10) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("nibras_reply", msg.text))
                                        copiedMsgId = msg.id
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                            contentDescription = "نسخ الرد",
                                            tint = if (isCopied) StatusSuccessDark else accentTextColor(),
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = if (isCopied) "تم النسخ" else "نسخ",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCopied) StatusSuccessDark else accentTextColor(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isSending || pdfExtracting) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(6.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = QimmaGold)
                        Text(
                            if (pdfExtracting) "جارٍ تجهيز صفحات PDF للتحليل..."
                            else if (agentMode == AgentMode.AGENT) "الوكيل يخطط وينفذ الخطوات..."
                            else "نِبراس يحلل ويكتب الإجابة...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (errorMsg != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusDangerDark.copy(0.14f),
                        border = BorderStroke(1.dp, StatusDangerDark.copy(0.45f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = { aiViewModel.clearError() }) { Text("إغلاق") }
                        }
                    }
                }
            }
        }

        // Composer with Photo Picker + PDF Picker
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isSending && !pdfExtracting,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .testTag("nibras_photo_button"),
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = "رفع صورة سؤال", tint = QimmaGold)
                }
                IconButton(
                    onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                    enabled = !isSending && !pdfExtracting,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .testTag("nibras_pdf_button"),
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = "رفع ملف PDF لتحليله", tint = AccentCyan)
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = {
                        Text(
                            when (agentMode) {
                                AgentMode.AGENT -> "اكتب هدفك الدراسي للوكيل..."
                                AgentMode.CHAT -> "اكتب سؤالك أو ارفع صورة..."
                                AgentMode.PDF -> "ماذا تريد من ملف PDF؟"
                            },
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nibras_input"),
                    shape = RoundedCornerShape(16.dp),
                    maxLines = 3,
                )
                IconButton(
                    onClick = {
                        if (input.isNotBlank() && !isSending) {
                            when (agentMode) {
                                AgentMode.AGENT -> aiViewModel.runAgentTask(input, agentContext, gradeLabel, trackLabel)
                                AgentMode.CHAT -> aiViewModel.sendMessage(input, gradeLabel, trackLabel)
                                AgentMode.PDF -> pdfPickerLauncher.launch(arrayOf("application/pdf"))
                            }
                            if (agentMode != AgentMode.PDF) input = ""
                        }
                    },
                    enabled = input.isNotBlank() && !isSending && !pdfExtracting,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (input.isNotBlank() && !isSending) QimmaPrimary else MaterialTheme.colorScheme.surfaceContainerHigh)
                        .testTag("nibras_send_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "إرسال",
                        tint = if (input.isNotBlank() && !isSending) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    // Explicit User Approval Dialog for sensitive/mutating agent actions
    pendingApproval?.let { approval ->
        AgentApprovalDialog(
            approval = approval,
            onApprove = {
                when (val act = approval.action) {
                    is AgentApprovalAction.ApplyStudyPlan -> {
                        onApplyAiStudyPlan(act.tasks) {
                            aiViewModel.markApprovalResolved(accepted = true)
                        }
                    }
                    is AgentApprovalAction.MarkNotificationsRead -> {
                        onMarkAllNotificationsRead()
                        aiViewModel.markApprovalResolved(accepted = true)
                    }
                }
            },
            onReject = { aiViewModel.markApprovalResolved(accepted = false) },
        )
    }

    if (showSessionsSheet) {
        AgentSessionsSheet(
            sessions = savedSessions,
            tasks = savedTasks,
            onLoadSession = { aiViewModel.loadSavedSession(it) },
            onDeleteSession = onDeleteSession,
            onResumeTask = { aiViewModel.resumeSavedTask(it, agentContext, gradeLabel, trackLabel) },
            onDismiss = { showSessionsSheet = false },
        )
    }

    if (activeToolSheet == "eval") {
        AnswerEvaluatorSheet(
            evalState = evalState,
            gradeLabel = gradeLabel,
            onEvaluate = { q, a, s, m -> aiViewModel.evaluateStudentAnswer(q, a, s, gradeLabel, m) },
            onReset = { aiViewModel.clearEvaluation() },
            onDismiss = { activeToolSheet = null },
        )
    }

    if (activeToolSheet == "quiz") {
        ModalBottomSheet(
            onDismissRequest = {
                activeToolSheet = null
                aiViewModel.clearQuiz()
            },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text("مولّد الاختبار الذكي", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("اختر المادة، عدد الأسئلة، ومستوى الصعوبة.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                when (val qs = quizState) {
                    is NibrasQuizState.Idle, is NibrasQuizState.Error -> {
                        if (qs is NibrasQuizState.Error) {
                            item {
                                Surface(color = StatusDangerDark.copy(0.14f), shape = RoundedCornerShape(12.dp)) {
                                    Text(qs.message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                                }
                            }
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(EGYPTIAN_SUBJECTS.take(10)) { subj ->
                                    FilterChip(
                                        selected = toolSubject == subj,
                                        onClick = { toolSubject = subj },
                                        label = { Text(subj) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    )
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(3, 5, 7).forEach { cnt ->
                                    FilterChip(
                                        selected = quizCount == cnt,
                                        onClick = { quizCount = cnt },
                                        label = { Text("$cnt أسئلة") },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    )
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("سهل", "متوسط", "صعب").forEach { d ->
                                    FilterChip(
                                        selected = quizDiff == d,
                                        onClick = { quizDiff = d },
                                        label = { Text(d) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    )
                                }
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = toolTopic,
                                onValueChange = { toolTopic = it },
                                label = { Text("موضوع الدرس (مثال: قانون أوم)") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                            )
                        }
                        item {
                            AlQimmaGradientButton(
                                text = "ولّد الاختبار الآن",
                                icon = Icons.Rounded.AutoAwesome,
                                goldAccent = true,
                                onClick = { aiViewModel.generateQuickQuiz(toolSubject, toolTopic, gradeLabel, quizCount, quizDiff) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    is NibrasQuizState.Loading -> item { AiLoadingRow("نِبراس يجهز أسئلة الاختبار...") }
                    is NibrasQuizState.Ready -> item {
                        val chosen = remember { mutableStateMapOf<Int, Int>() }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            AlQimmaBadge(text = qs.title, containerColor = QimmaGold.copy(0.2f), contentColor = QimmaGold)
                            qs.questions.forEachIndexed { idx, q ->
                                AlQimmaCard {
                                    Text("${idx + 1}. ${q.text}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(8.dp))
                                    q.options.forEachIndexed { oIdx, opt ->
                                        val picked = chosen[idx]
                                        val isPicked = picked == oIdx
                                        val isCorrect = oIdx == q.correctIndex.toInt()
                                        val color = when {
                                            picked != null && isCorrect -> StatusSuccessDark
                                            isPicked && !isCorrect -> StatusDangerDark
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        }
                                        Surface(
                                            onClick = { chosen[idx] = oIdx },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, color),
                                            color = color.copy(alpha = if (picked != null && (isCorrect || isPicked)) 0.14f else 0f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp)
                                                .heightIn(min = 48.dp),
                                        ) {
                                            Text(opt, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                                        }
                                    }
                                    if (chosen[idx] != null && q.explanation.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text("الشرح: ${q.explanation}", style = MaterialTheme.typography.labelSmall, color = accentTextColor())
                                    }
                                }
                            }
                            AlQimmaGradientButton(
                                text = "توليد اختبار جديد",
                                onClick = { aiViewModel.clearQuiz() },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    if (activeToolSheet == "cards") {
        ModalBottomSheet(
            onDismissRequest = {
                activeToolSheet = null
                aiViewModel.clearFlashcards()
            },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text("بطاقات المراجعة الذكية", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("اضغط على أي بطاقة لقلبها ورؤية الإجابة فوراً!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                when (val cs = flashcardsState) {
                    is NibrasFlashcardsState.Idle, is NibrasFlashcardsState.Error -> {
                        if (cs is NibrasFlashcardsState.Error) {
                            item { Text(cs.message, color = StatusDangerDark, style = MaterialTheme.typography.bodySmall) }
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(EGYPTIAN_SUBJECTS.take(10)) { subj ->
                                    FilterChip(
                                        selected = toolSubject == subj,
                                        onClick = { toolSubject = subj },
                                        label = { Text(subj) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    )
                                }
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = toolTopic,
                                onValueChange = { toolTopic = it },
                                label = { Text("موضوع البطاقات (مثال: العناصر الانتقالية)") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                            )
                        }
                        item {
                            AlQimmaGradientButton(
                                text = "ولّد 6 بطاقات الآن",
                                icon = Icons.Rounded.Style,
                                onClick = { aiViewModel.generateFlashcards(toolSubject, toolTopic, gradeLabel) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    is NibrasFlashcardsState.Loading -> item { AiLoadingRow("نِبراس يصمم بطاقات المراجعة...") }
                    is NibrasFlashcardsState.Ready -> {
                        item { AlQimmaBadge(text = cs.title) }
                        items(cs.cards) { card ->
                            FlipFlashcard(front = card.front, back = card.back)
                        }
                        item {
                            AlQimmaGradientButton(
                                text = "بطاقات جديدة",
                                onClick = { aiViewModel.clearFlashcards() },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    if (activeToolSheet == "plan") {
        ModalBottomSheet(
            onDismissRequest = {
                activeToolSheet = null
                aiViewModel.clearStudyPlan()
            },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text("مولّد خطة المذاكرة الذكية", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("نِبراس يبني جدولك ويضيفه مباشرة لقائمة مهامك.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                when (val ps = planState) {
                    is NibrasStudyPlanState.Idle, is NibrasStudyPlanState.Error -> {
                        if (ps is NibrasStudyPlanState.Error) {
                            item { Text(ps.message, color = StatusDangerDark, style = MaterialTheme.typography.bodySmall) }
                        }
                        item {
                            OutlinedTextField(
                                value = toolTopic,
                                onValueChange = { toolTopic = it },
                                label = { Text("المواد التي تريد التركيز عليها") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                            )
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(2, 4, 6, 8).forEach { hrs ->
                                    FilterChip(
                                        selected = planHours == hrs,
                                        onClick = { planHours = hrs },
                                        label = { Text("$hrs ساعات") },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    )
                                }
                            }
                        }
                        item {
                            AlQimmaGradientButton(
                                text = "ابنِ خطتي الآن",
                                icon = Icons.Rounded.CalendarMonth,
                                goldAccent = true,
                                onClick = { aiViewModel.generateStudyPlan(toolTopic.ifBlank { toolSubject }, planHours, gradeLabel) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    is NibrasStudyPlanState.Loading -> item { AiLoadingRow("نِبراس ينظم خطة مذاكرتك...") }
                    is NibrasStudyPlanState.Ready -> {
                        item { Text(ps.summary, style = MaterialTheme.typography.bodyMedium, color = accentTextColor()) }
                        items(ps.tasks) { t ->
                            AlQimmaCard(contentPadding = PaddingValues(12.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AlQimmaBadge(text = t.subject)
                                    AlQimmaBadge(text = t.dueLabel, containerColor = QimmaGold.copy(0.2f), contentColor = QimmaGold)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(t.title, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                        item {
                            AlQimmaGradientButton(
                                text = "أضف كل المهام إلى خطتي",
                                goldAccent = true,
                                onClick = {
                                    onApplyAiStudyPlan(ps.tasks) {
                                        activeToolSheet = null
                                        aiViewModel.clearStudyPlan()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun NibrasToolChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AiLoadingRow(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = QimmaGold)
        Spacer(Modifier.height(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FlipFlashcard(front: String, back: String) {
    var flipped by remember { mutableStateOf(false) }
    val scaleX by animateFloatAsState(targetValue = if (flipped) 0.99f else 1f, label = "flip")
    Surface(
        onClick = { flipped = !flipped },
        shape = RoundedCornerShape(18.dp),
        color = if (flipped) QimmaPrimary.copy(0.18f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (flipped) QimmaGold else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 110.dp)
            .graphicsLayer { this.scaleX = scaleX },
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (flipped) QimmaGold else accentTextColor())
                Text(
                    if (flipped) "الإجابة (اضغط للسؤال)" else "السؤال (اضغط لقلب البطاقة)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (flipped) QimmaGold else accentTextColor(),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (flipped) back else front,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                fontWeight = if (flipped) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}
