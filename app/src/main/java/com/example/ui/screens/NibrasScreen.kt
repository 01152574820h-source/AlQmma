package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Flip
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EGYPTIAN_SUBJECTS
import com.example.data.NibrasAiViewModel
import com.example.data.NibrasFlashcardsState
import com.example.data.NibrasQuizState
import com.example.data.NibrasStudyPlanState
import com.example.data.StudyPlanSuggestion
import com.example.data.UserProfile
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaDrawableImage
import com.example.ui.components.AlQimmaGradientButton
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.StatusDangerDark
import com.example.ui.theme.StatusSuccessDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NibrasScreen(
    profile: UserProfile?,
    aiViewModel: NibrasAiViewModel,
    onApplyAiStudyPlan: (List<StudyPlanSuggestion>, () -> Unit) -> Unit = { _, cb -> cb() },
) {
    val context = LocalContext.current
    val messages by aiViewModel.messages.collectAsState()
    val isSending by aiViewModel.isSending.collectAsState()
    val errorMsg by aiViewModel.errorMessage.collectAsState()
    val quizState by aiViewModel.quizState.collectAsState()
    val flashcardsState by aiViewModel.flashcardsState.collectAsState()
    val planState by aiViewModel.studyPlanState.collectAsState()

    var input by remember { mutableStateOf("") }
    var activeToolSheet by remember { mutableStateOf<String?>(null) } // "quiz", "cards", "plan"
    var toolSubject by remember { mutableStateOf(EGYPTIAN_SUBJECTS.first()) }
    var toolTopic by remember { mutableStateOf("") }
    var quizCount by remember { mutableIntStateOf(5) }
    var quizDiff by remember { mutableStateOf("متوسط") }
    var planHours by remember { mutableIntStateOf(4) }

    val gradeLabel = profile?.gradeEnum?.labelAr ?: "الثالث الثانوي"
    val trackLabel = profile?.trackEnum?.labelAr ?: "علمي علوم"

    // Zero-permission Android Photo Picker for homework photo Q&A
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()?.let { bitmap ->
                aiViewModel.sendImageQuestion(bitmap, input, gradeLabel, trackLabel)
                input = ""
            }
        }
    }

    val quickPrompts = listOf(
        "اشرح قانون كيرشوف الثاني بمثال محلول",
        "لخّص الفارق بين الدعامة الفسيولوجية والتركيبية",
        "إزاي أحل أسئلة المشتقات في النحو بسهولة؟",
        "اديني أهم قوانين الباب الأول كيمياء",
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AlQimmaDrawableImage(
                        resId = R.drawable.img_nibras_ai_1798324065257,
                        contentDescription = "نِبراس المساعد الذكي",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("نِبراس الذكي", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "معلمك الفوري لـ $gradeLabel • حل بالصورة والشرح",
                            style = MaterialTheme.typography.labelSmall,
                            color = QimmaGold,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        NibrasToolChip("اختبار ذكي", Icons.Rounded.Quiz, QimmaGold, "nibras_quiz_button") {
                            activeToolSheet = "quiz"
                        }
                    }
                    item {
                        NibrasToolChip("بطاقات مراجعة", Icons.Rounded.Style, QimmaElectric, "nibras_cards_button") {
                            activeToolSheet = "cards"
                        }
                    }
                    item {
                        NibrasToolChip("خطة مذاكرة", Icons.Rounded.CalendarMonth, StatusSuccessDark, "nibras_plan_button") {
                            activeToolSheet = "plan"
                        }
                    }
                }
            }
        }

        // Quick suggestions
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(quickPrompts) { prompt ->
                Surface(
                    onClick = { aiViewModel.sendMessage(prompt, gradeLabel, trackLabel) },
                    shape = RoundedCornerShape(100.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = QimmaElectric, modifier = Modifier.size(15.dp))
                        Text(prompt, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Chat list
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (msg.fromUser) 18.dp else 4.dp,
                            bottomEnd = if (msg.fromUser) 4.dp else 18.dp,
                        ),
                        color = if (msg.fromUser) QimmaPrimary else MaterialTheme.colorScheme.surfaceContainer,
                        border = if (msg.fromUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(0.86f),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (msg.imageAttached) {
                                AlQimmaBadge(
                                    text = "تم إرفاق صورة مسألة",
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
                        }
                    }
                }
            }

            if (isSending) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(6.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = QimmaGold)
                        Text("نِبراس يحلل ويكتب الإجابة...", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = { aiViewModel.clearError() }) { Text("إغلاق") }
                        }
                    }
                }
            }
        }

        // Composer with zero-permission Photo Picker
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isSending,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .testTag("nibras_photo_button"),
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = "رفع صورة سؤال", tint = QimmaGold)
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("اكتب سؤالك أو ارفع صورة...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nibras_input"),
                    shape = RoundedCornerShape(16.dp),
                    maxLines = 3,
                )
                IconButton(
                    onClick = {
                        if (input.isNotBlank() && !isSending) {
                            aiViewModel.sendMessage(input, gradeLabel, trackLabel)
                            input = ""
                        }
                    },
                    enabled = input.isNotBlank() && !isSending,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (input.isNotBlank() && !isSending) QimmaPrimary else MaterialTheme.colorScheme.surfaceContainerHigh)
                        .testTag("nibras_send_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "إرسال",
                        tint = Color.White,
                    )
                }
            }
        }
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
                    Text("مولّد الاختبار الذكي", style = MaterialTheme.typography.titleLarge)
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
                                    Text("${idx + 1}. ${q.text}", style = MaterialTheme.typography.titleSmall)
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
                                        Text("الشرح: ${q.explanation}", style = MaterialTheme.typography.labelSmall, color = QimmaElectric)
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
                    Text("بطاقات المراجعة الذكية", style = MaterialTheme.typography.titleLarge)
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
                    Text("مولّد خطة المذاكرة الذكية", style = MaterialTheme.typography.titleLarge)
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
                        item { Text(ps.summary, style = MaterialTheme.typography.bodyMedium, color = QimmaElectric) }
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
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(0.16f),
        border = BorderStroke(1.dp, accent.copy(0.35f)),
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
            Text(label, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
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
        color = if (flipped) QimmaPrimary.copy(0.22f) else MaterialTheme.colorScheme.surfaceContainer,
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
                Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (flipped) QimmaGold else QimmaElectric)
                Text(
                    if (flipped) "الإجابة (اضغط للسؤال)" else "السؤال (اضغط لقلب البطاقة)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (flipped) QimmaGold else QimmaElectric,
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
