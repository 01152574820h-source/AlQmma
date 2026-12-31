package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.AccessLevel
import com.example.data.ApprovedSource
import com.example.data.Competition
import com.example.data.CompetitionStatus
import com.example.data.EGYPTIAN_SUBJECTS
import com.example.data.ExamQuestion
import com.example.data.GradeScope
import com.example.data.Lesson
import com.example.data.LibraryItem
import com.example.data.MediaUrlHelper
import com.example.data.QuestionStatus
import com.example.data.ReelSourceType
import com.example.data.ShortReport
import com.example.data.StudyShort
import com.example.data.SupportTicket
import com.example.data.TeacherQuestion
import com.example.data.TicketStatus
import com.example.data.Track
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaEmptyState
import com.example.ui.components.AlQimmaGradientButton
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.data.OfflineMediaManager
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.StatusDangerDark
import com.example.ui.theme.StatusSuccessDark
import com.example.ui.theme.StatusWarningDark

@Composable
fun MultiQuestionExamDialog(
    dialogTitle: String,
    initialTitle: String = "",
    initialSubject: String = EGYPTIAN_SUBJECTS.first(),
    initialDuration: Int = 15,
    initialQuestions: List<ExamQuestion> = emptyList(),
    showPrizeField: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (title: String, subject: String, durationMins: Int, prizeBadge: String, questions: List<ExamQuestion>) -> Unit,
) {
    var title by remember { mutableStateOf(initialTitle) }
    var subject by remember { mutableStateOf(initialSubject) }
    var mins by remember { mutableStateOf(initialDuration.toString()) }
    var prize by remember { mutableStateOf("وسام التفوق 🏆 +200 XP") }
    val questions = remember {
        mutableStateListOf<ExamQuestion>().apply { addAll(initialQuestions) }
    }

    var qText by remember { mutableStateOf("") }
    var opt0 by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }
    var explanation by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$dialogTitle (${questions.size} سؤال)") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EGYPTIAN_SUBJECTS.take(8)) { s -> FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mins, onValueChange = { mins = it.filter(Char::isDigit).take(3) }, label = { Text("الدقائق") }, modifier = Modifier.weight(0.5f), singleLine = true)
                    if (showPrizeField) {
                        OutlinedTextField(value = prize, onValueChange = { prize = it }, label = { Text("الجائزة") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                }

                if (questions.isNotEmpty()) {
                    Text("الأسئلة المضافة:", style = MaterialTheme.typography.labelLarge, color = QimmaGold)
                    questions.forEachIndexed { idx, q ->
                        AlQimmaCard(contentPadding = PaddingValues(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("${idx + 1}. ${q.text}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                IconButton(onClick = { questions.removeAt(idx) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف السؤال", tint = StatusDangerDark)
                                }
                            }
                        }
                    }
                }

                Text("إضافة سؤال جديد إلى القائمة:", style = MaterialTheme.typography.labelLarge, color = QimmaElectric)
                OutlinedTextField(value = qText, onValueChange = { qText = it }, label = { Text("نص السؤال") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = opt0, onValueChange = { opt0 = it }, label = { Text("خيار 1") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("خيار 2") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("خيار 3") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("خيار 4") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (0..3).forEach { i ->
                        FilterChip(selected = correctIdx == i, onClick = { correctIdx = i }, label = { Text("صح ${i + 1}") })
                    }
                }
                OutlinedTextField(value = explanation, onValueChange = { explanation = it }, label = { Text("الشرح (اختياري)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedButton(
                    enabled = qText.isNotBlank() && opt0.isNotBlank() && opt1.isNotBlank() && questions.size < 30,
                    onClick = {
                        val opts = listOf(opt0, opt1, opt2, opt3).filter { it.isNotBlank() }
                        questions.add(
                            ExamQuestion(
                                text = qText.trim(),
                                options = opts,
                                correctIndex = correctIdx.coerceIn(0, opts.lastIndex).toLong(),
                                explanation = explanation.trim(),
                            )
                        )
                        qText = ""; opt0 = ""; opt1 = ""; opt2 = ""; opt3 = ""; explanation = ""; correctIdx = 0
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Text("إضافة السؤال للقائمة")
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && questions.isNotEmpty(),
                onClick = { onSave(title, subject, mins.toIntOrNull() ?: 15, prize, questions.toList()) },
            ) { Text("حفظ ونشر") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@Composable
fun OwnerCompetitionsTab(
    competitionsState: UiState<List<Competition>>,
    onCreateCompetition: (String, String, GradeScope, Track, Int, String, CompetitionStatus, List<ExamQuestion>) -> Unit,
    onDeleteCompetition: (String) -> Unit,
    onUpdateCompetition: ((String, String, String, GradeScope, Track, Int, String, CompetitionStatus, String, List<ExamQuestion>) -> Unit)? = null,
) {
    var showCreate by remember { mutableStateOf(false) }
    var editingComp by remember { mutableStateOf<Competition?>(null) }
    val list = (competitionsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            AlQimmaGradientButton(
                text = "إنشاء مسابقة جديدة (يديرها المالك فقط)",
                icon = Icons.Rounded.EmojiEvents,
                goldAccent = true,
                onClick = { showCreate = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("owner_create_competition_btn"),
            )
        }
        if (list.isEmpty()) {
            item {
                AlQimmaEmptyState(
                    title = "لا توجد مسابقات حالياً",
                    message = "لن تظهر أي مسابقة للطلاب إلا بعد أن تنشئها وتنشرها بنفسك من هنا.",
                    icon = Icons.Rounded.EmojiEvents,
                )
            }
        }
        items(list, key = { it.id }) { c ->
            AlQimmaCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AlQimmaBadge(text = c.subject)
                                AlQimmaBadge(
                                    text = c.statusEnum.labelAr,
                                    containerColor = when (c.statusEnum) {
                                        CompetitionStatus.ACTIVE -> StatusSuccessDark.copy(0.2f)
                                        CompetitionStatus.UPCOMING -> StatusWarningDark.copy(0.2f)
                                        CompetitionStatus.ENDED -> StatusDangerDark.copy(0.18f)
                                    },
                                    contentColor = when (c.statusEnum) {
                                        CompetitionStatus.ACTIVE -> StatusSuccessDark
                                        CompetitionStatus.UPCOMING -> StatusWarningDark
                                        CompetitionStatus.ENDED -> StatusDangerDark
                                    },
                                )
                                if (c.visibility == "DRAFT") {
                                    AlQimmaBadge(text = "مسودة", containerColor = QimmaElectric.copy(0.2f), contentColor = QimmaElectric)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(c.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${c.gradeScopeEnum.labelAr} • ${Track.safeParse(c.track).labelAr} • ${c.questionCount} سؤال • ${c.durationMinutes} د • ${c.participantCount} مشارك",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row {
                            if (onUpdateCompetition != null) {
                                IconButton(
                                    onClick = { editingComp = c },
                                    modifier = Modifier.testTag("owner_edit_comp_${c.id}"),
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "تعديل المسابقة", tint = QimmaElectric)
                                }
                            }
                            IconButton(
                                onClick = { onDeleteCompetition(c.id) },
                                modifier = Modifier.testTag("owner_delete_comp_${c.id}"),
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف المسابقة", tint = StatusDangerDark)
                            }
                        }
                    }
                    if (onUpdateCompetition != null) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CompetitionStatus.entries) { st ->
                                FilterChip(
                                    selected = c.statusEnum == st,
                                    onClick = {
                                        onUpdateCompetition(
                                            c.id, c.title, c.subject, c.gradeScopeEnum, Track.safeParse(c.track),
                                            c.durationMinutes.toInt(), c.prizeBadge, st, c.visibility, c.questions,
                                        )
                                    },
                                    label = { Text(st.labelAr) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                            item {
                                FilterChip(
                                    selected = c.visibility == "PUBLISHED",
                                    onClick = {
                                        val nextVis = if (c.visibility == "PUBLISHED") "DRAFT" else "PUBLISHED"
                                        onUpdateCompetition(
                                            c.id, c.title, c.subject, c.gradeScopeEnum, Track.safeParse(c.track),
                                            c.durationMinutes.toInt(), c.prizeBadge, c.statusEnum, nextVis, c.questions,
                                        )
                                    },
                                    label = { Text(if (c.visibility == "PUBLISHED") "منشورة ✓" else "نشر الآن") },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CompetitionFullEditorDialog(
            dialogTitle = "إنشاء مسابقة جديدة",
            onDismiss = { showCreate = false },
            onSave = { title, subj, grade, track, mins, prize, status, _, qs ->
                onCreateCompetition(title, subj, grade, track, mins, prize, status, qs)
                showCreate = false
            },
        )
    }

    editingComp?.let { existing ->
        if (onUpdateCompetition != null) {
            CompetitionFullEditorDialog(
                dialogTitle = "تعديل المسابقة",
                initial = existing,
                onDismiss = { editingComp = null },
                onSave = { title, subj, grade, track, mins, prize, status, visibility, qs ->
                    onUpdateCompetition(existing.id, title, subj, grade, track, mins, prize, status, visibility, qs)
                    editingComp = null
                },
            )
        }
    }
}

@Composable
private fun CompetitionFullEditorDialog(
    dialogTitle: String,
    initial: Competition? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, GradeScope, Track, Int, String, CompetitionStatus, String, List<ExamQuestion>) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var subject by remember { mutableStateOf(initial?.subject ?: EGYPTIAN_SUBJECTS.first()) }
    var grade by remember { mutableStateOf(initial?.gradeScopeEnum ?: GradeScope.ALL) }
    var track by remember { mutableStateOf(initial?.let { Track.safeParse(it.track) } ?: Track.GENERAL) }
    var mins by remember { mutableStateOf((initial?.durationMinutes ?: 10L).toString()) }
    var prize by remember { mutableStateOf(initial?.prizeBadge ?: "وسام التفوق 🏆 +200 XP") }
    var status by remember { mutableStateOf(initial?.statusEnum ?: CompetitionStatus.ACTIVE) }
    var visibility by remember { mutableStateOf(initial?.visibility ?: "PUBLISHED") }
    val questions = remember {
        mutableStateListOf<ExamQuestion>().apply { if (initial != null) addAll(initial.questions) }
    }

    var qText by remember { mutableStateOf("") }
    var opt0 by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان المسابقة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("المادة", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EGYPTIAN_SUBJECTS.take(10)) { s ->
                        FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                Text("الصف المستهدف", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GradeScope.entries) { g ->
                        FilterChip(selected = grade == g, onClick = { grade = g }, label = { Text(g.labelAr) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                Text("المسار المستهدف", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Track.entries) { t ->
                        FilterChip(selected = track == t, onClick = { track = t }, label = { Text(t.labelAr) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                Text("الحالة والنشر", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CompetitionStatus.entries) { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.labelAr) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                    item {
                        FilterChip(
                            selected = visibility == "PUBLISHED",
                            onClick = { visibility = if (visibility == "PUBLISHED") "DRAFT" else "PUBLISHED" },
                            label = { Text(if (visibility == "PUBLISHED") "منشورة للطلاب" else "مسودة") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mins, onValueChange = { mins = it.filter(Char::isDigit).take(3) }, label = { Text("المدة (دقيقة)") }, singleLine = true, modifier = Modifier.weight(0.7f))
                    OutlinedTextField(value = prize, onValueChange = { prize = it }, label = { Text("الجائزة / الوسام") }, singleLine = true, modifier = Modifier.weight(1.3f))
                }
                Text("الأسئلة المضافة (${questions.size})", style = MaterialTheme.typography.titleSmall, color = QimmaGold)
                questions.forEachIndexed { idx, q ->
                    AlQimmaCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${idx + 1}. ${q.text} (صح: ${q.correctIndex + 1})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = { questions.removeAt(idx) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف سؤال", tint = StatusDangerDark)
                            }
                        }
                    }
                }
                OutlinedTextField(value = qText, onValueChange = { qText = it }, label = { Text("نص السؤال الجديد") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = opt0, onValueChange = { opt0 = it }, label = { Text("خيار 1") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("خيار 2") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("خيار 3") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("خيار 4") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items((0..3).toList()) { i ->
                        FilterChip(selected = correctIdx == i, onClick = { correctIdx = i }, label = { Text("إجابة صحيحة: ${i + 1}") }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                OutlinedButton(
                    enabled = qText.isNotBlank() && opt0.isNotBlank() && opt1.isNotBlank(),
                    onClick = {
                        val opts = listOf(opt0, opt1, opt2, opt3).map { it.trim() }.filter { it.isNotBlank() }
                        questions.add(
                            ExamQuestion(
                                text = qText.trim(),
                                options = opts,
                                correctIndex = correctIdx.coerceIn(0, opts.lastIndex).toLong(),
                            )
                        )
                        qText = ""; opt0 = ""; opt1 = ""; opt2 = ""; opt3 = ""; correctIdx = 0
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("إضافة السؤال إلى المسابقة") }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && questions.isNotEmpty(),
                onClick = {
                    onSave(title, subject, grade, track, mins.toIntOrNull()?.coerceIn(1, 180) ?: 10, prize, status, visibility, questions.toList())
                },
            ) { Text("حفظ المسابقة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@Composable
fun OwnerLibraryAndShortsTab(
    libraryState: UiState<List<LibraryItem>>,
    shortsState: UiState<List<StudyShort>>,
    onCreateLibrary: (String, String, GradeScope, String, String, Int, String, AccessLevel, String) -> Unit,
    onDeleteLibrary: (String) -> Unit,
    onCreateShort: (String, String, GradeScope, String, Int, String, String) -> Unit,
    onDeleteShort: (String) -> Unit,
    cloudSubmissionsState: UiState<List<com.example.data.CloudShortSubmission>> = UiState.Success(emptyList()),
    onReviewCloudSubmission: (com.example.data.CloudShortSubmission, Boolean, Boolean, String) -> Unit = { _, _, _, _ -> },
    onToggleShortVip: (String, Boolean) -> Unit = { _, _ -> },
    onCreateShortWithAccess: ((String, String, GradeScope, String, Int, String, String, AccessLevel) -> Unit)? = null,
    onUpdateLibrary: ((String, String, String, GradeScope, String, String, Int, String, AccessLevel, String) -> Unit)? = null,
    lessons: List<Lesson> = emptyList(),
    shortReportsState: UiState<List<ShortReport>> = UiState.Success(emptyList()),
    approvedSourcesState: UiState<List<ApprovedSource>> = UiState.Success(emptyList()),
    onSaveShortAdvanced: ((ShortEditorInput) -> Unit)? = null,
    onToggleShortVisibility: (String, Boolean) -> Unit = { _, _ -> },
    onReorderShort: (String, Long) -> Unit = { _, _ -> },
    onReviewShortReport: (String, String, String) -> Unit = { _, _, _ -> },
    onUpsertApprovedSource: (String?, String, String, String, String, GradeScope, Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteApprovedSource: (String) -> Unit = {},
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var showAddLib by remember { mutableStateOf(false) }
    var editingLib by remember { mutableStateOf<LibraryItem?>(null) }
    var showAddShort by remember { mutableStateOf(false) }
    var editingShort by remember { mutableStateOf<StudyShort?>(null) }
    var submissionRefresh by remember { mutableStateOf(0) }
    var rejectingId by remember { mutableStateOf<String?>(null) }
    var rejectingCloudSub by remember { mutableStateOf<com.example.data.CloudShortSubmission?>(null) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    val libList = (libraryState as? UiState.Success)?.data.orEmpty()
    val shortsList = (shortsState as? UiState.Success)?.data.orEmpty()
    val cloudSubs = (cloudSubmissionsState as? UiState.Success)?.data.orEmpty()
    val localSubmissions = remember(submissionRefresh) {
        com.example.data.CreatorShortsStore.listAllSubmissions(context)
    }
    val localVipIds = remember(submissionRefresh) {
        com.example.data.CreatorShortsStore.getVipReelIds(context)
    }
    val pendingCloud = remember(cloudSubs) { cloudSubs.filter { it.status == "PENDING" } }
    val pendingLocal = remember(localSubmissions) {
        localSubmissions.filter { it.status == com.example.data.ShortSubmissionStatus.PENDING }
    }
    val totalPending = pendingCloud.size + pendingLocal.size

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AlQimmaGradientButton(text = "إضافة مذكرة PDF", icon = Icons.Rounded.PictureAsPdf, onClick = { showAddLib = true }, modifier = Modifier.weight(1f))
                AlQimmaGradientButton(text = "إضافة ريل جديد", icon = Icons.Rounded.VideoLibrary, goldAccent = true, onClick = { showAddShort = true }, modifier = Modifier.weight(1f))
            }
        }
        statusNotice?.let { msg ->
            item {
                AlQimmaCard(borderColor = QimmaGold.copy(0.55f)) {
                    Text(msg, style = MaterialTheme.typography.labelMedium, color = QimmaGold, fontWeight = FontWeight.Bold)
                }
            }
        }
        // Creator Approval Queue (Cloud + Local)
        item {
            Text(
                text = "طلبات صُنّاع المحتوى ($totalPending قيد المراجعة)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (totalPending > 0) QimmaGold else MaterialTheme.colorScheme.onSurface,
            )
        }
        if (cloudSubs.isEmpty() && localSubmissions.isEmpty()) {
            item {
                AlQimmaCard {
                    Text(
                        text = "لا توجد طلبات رفع ريلز جديدة حالياً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        // Cloud Submissions (synced across all devices!)
        if (cloudSubs.isNotEmpty()) {
            items(cloudSubs, key = { "cloud_${it.id}" }) { cSub ->
                val isPending = cSub.status == "PENDING"
                val isApproved = cSub.status == "APPROVED"
                val badgeColor = when {
                    isApproved -> StatusSuccessDark
                    isPending -> StatusWarningDark
                    else -> StatusDangerDark
                }
                var markVip by remember(cSub.id) { mutableStateOf(cSub.vipOnly) }

                AlQimmaCard(borderColor = badgeColor.copy(alpha = 0.55f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AlQimmaBadge(text = "سحابي ✓", containerColor = QimmaElectric.copy(0.18f), contentColor = QimmaElectric)
                                AlQimmaBadge(text = cSub.subject)
                                AlQimmaBadge(
                                    text = when (cSub.status) {
                                        "APPROVED" -> "مقبول"
                                        "REJECTED" -> "مرفوض"
                                        else -> "قيد المراجعة"
                                    },
                                    containerColor = badgeColor.copy(alpha = 0.18f),
                                    contentColor = badgeColor,
                                )
                            }
                            Text(
                                text = "@${cSub.creatorUsername}",
                                style = MaterialTheme.typography.labelSmall,
                                color = QimmaGold,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(cSub.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(cSub.keyTakeaway, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (cSub.videoUrl.isNotBlank()) {
                            Text(cSub.videoUrl, style = MaterialTheme.typography.labelSmall, color = QimmaElectric, maxLines = 1)
                        }
                        if (isPending) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilterChip(
                                    selected = markVip,
                                    onClick = { markVip = !markVip },
                                    label = { Text(if (markVip) "حصري VIP" else "مجاني للكل") },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                                Spacer(Modifier.weight(1f))
                                OutlinedButton(
                                    onClick = { rejectingCloudSub = cSub },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("رفض", color = StatusDangerDark)
                                }
                                AlQimmaGradientButton(
                                    text = "قبول ونشر",
                                    goldAccent = markVip,
                                    onClick = {
                                        onReviewCloudSubmission(cSub, true, markVip, "ممتاز، تم النشر في ريلز القمة ✓")
                                        statusNotice = "تم قبول ونشر «${cSub.title}» سحابياً لكل الطلاب ✓"
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        // Local Submissions (offline/email accounts)
        if (localSubmissions.isNotEmpty()) {
            items(localSubmissions, key = { it.id }) { sub ->
                val isPending = sub.status == com.example.data.ShortSubmissionStatus.PENDING
                val isApproved = sub.status == com.example.data.ShortSubmissionStatus.APPROVED
                val badgeColor = when {
                    isApproved -> StatusSuccessDark
                    isPending -> StatusWarningDark
                    else -> StatusDangerDark
                }
                var markVip by remember(sub.id) { mutableStateOf(sub.isVipOnly) }

                AlQimmaCard(borderColor = badgeColor.copy(alpha = 0.45f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AlQimmaBadge(text = sub.subject)
                                AlQimmaBadge(
                                    text = sub.status.labelAr,
                                    containerColor = badgeColor.copy(alpha = 0.18f),
                                    contentColor = badgeColor,
                                )
                            }
                            Text(
                                text = "@${sub.creatorUsername}",
                                style = MaterialTheme.typography.labelSmall,
                                color = QimmaGold,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(sub.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(sub.keyTakeaway, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (sub.videoUrl.isNotBlank()) {
                            Text(sub.videoUrl, style = MaterialTheme.typography.labelSmall, color = QimmaElectric, maxLines = 1)
                        }
                        if (isPending) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilterChip(
                                    selected = markVip,
                                    onClick = { markVip = !markVip },
                                    label = { Text(if (markVip) "حصري VIP" else "مجاني للكل") },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                                Spacer(Modifier.weight(1f))
                                OutlinedButton(
                                    onClick = { rejectingId = sub.id },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("رفض", color = StatusDangerDark)
                                }
                                AlQimmaGradientButton(
                                    text = "قبول ونشر",
                                    goldAccent = markVip,
                                    onClick = {
                                        val published = com.example.data.CreatorShortsStore.approveSubmission(
                                            context = context,
                                            submissionId = sub.id,
                                            isVipOnly = markVip,
                                        )
                                        if (published != null) {
                                            if (onCreateShortWithAccess != null) {
                                                onCreateShortWithAccess(
                                                    published.title,
                                                    published.subject,
                                                    sub.grade,
                                                    published.teacherName,
                                                    published.durationSec.toInt(),
                                                    published.keyTakeaway,
                                                    published.youtubeUrl,
                                                    if (markVip) AccessLevel.PRO else AccessLevel.FREE,
                                                )
                                            } else {
                                                onCreateShort(
                                                    published.title,
                                                    published.subject,
                                                    sub.grade,
                                                    published.teacherName,
                                                    published.durationSec.toInt(),
                                                    published.keyTakeaway,
                                                    published.youtubeUrl,
                                                )
                                            }
                                            statusNotice = "تم قبول ونشر «${published.title}» وتوثيق @${sub.creatorUsername} ✓"
                                        }
                                        submissionRefresh += 1
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Text("مكتبة المذكرات (${libList.size})", style = MaterialTheme.typography.titleMedium) }
        if (libList.isEmpty()) {
            item {
                AlQimmaCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "المكتبة فارغة حالياً — لا توجد أي ملفات مضافة مسبقاً.",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "اضغط «إضافة مذكرة PDF» بالأعلى لإضافة ملف حقيقي (Google Drive أو Dropbox أو رابط .pdf) مع صورة غلاف واضحة للطلاب.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        items(libList, key = { it.id }) { item ->
            val resolvedCover = remember(item.coverImageUrl) {
                OfflineMediaManager.resolveCoverImageUrl(item.coverImageUrl)
            }
            AlQimmaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(46.dp)
                            .height(60.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(QimmaPrimary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (resolvedCover != null) {
                            AsyncImage(
                                model = resolvedCover,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(60.dp),
                            )
                        } else {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = QimmaGold)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "${item.subject} • ${item.gradeScopeEnum.labelAr} • ${item.pagesCount} صفحة • ${item.accessEnum.labelAr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (resolvedCover == null) {
                            Text(
                                "بدون صورة غلاف — اضغط تعديل لإضافة غلاف",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusWarningDark,
                            )
                        }
                    }
                    if (onUpdateLibrary != null) {
                        IconButton(
                            onClick = { editingLib = item },
                            modifier = Modifier.testTag("owner_edit_lib_${item.id}"),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل المذكرة", tint = QimmaElectric)
                        }
                    }
                    IconButton(onClick = { onDeleteLibrary(item.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = StatusDangerDark)
                    }
                }
            }
        }
        item { Text("مقاطع ريلز القمة (${shortsList.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold) }
        items(shortsList, key = { it.id }) { s ->
            val isVip = s.accessEnum == AccessLevel.PRO || s.id in localVipIds
            val isPublished = s.visibility == "PUBLISHED"
            val srcLabel = when (MediaUrlHelper.detectReelSource(s.youtubeUrl)) {
                ReelSourceType.YOUTUBE -> "YouTube"
                ReelSourceType.TIKTOK -> "TikTok"
                ReelSourceType.DIRECT_VIDEO -> "فيديو"
                ReelSourceType.UNSUPPORTED -> "نصيحة"
            }
            AlQimmaCard(
                borderColor = when {
                    !isPublished -> StatusWarningDark.copy(alpha = 0.55f)
                    isVip -> QimmaGold.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                AlQimmaBadge(text = srcLabel)
                                if (!isPublished) {
                                    AlQimmaBadge(text = "مخفي", containerColor = StatusWarningDark.copy(0.2f), contentColor = StatusWarningDark)
                                }
                                if (s.orderIndex > 0L) {
                                    AlQimmaBadge(text = "#${s.orderIndex}")
                                }
                            }
                            Text(s.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${s.subject} • ${s.gradeScopeEnum.labelAr} • ${s.durationSec} ث • ${s.likesCount} إعجاب",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { onReorderShort(s.id, (s.orderIndex - 1L).coerceAtLeast(1L)) },
                            modifier = Modifier.testTag("owner_short_up_${s.id}"),
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "تقديم الترتيب", tint = QimmaElectric)
                        }
                        IconButton(
                            onClick = { onReorderShort(s.id, s.orderIndex + 1L) },
                            modifier = Modifier.testTag("owner_short_down_${s.id}"),
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "تأخير الترتيب", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = isVip,
                            onClick = {
                                val nextVip = !isVip
                                com.example.data.CreatorShortsStore.setVipReel(context, s.id, nextVip)
                                onToggleShortVip(s.id, nextVip)
                                submissionRefresh += 1
                            },
                            label = { Text(if (isVip) "VIP" else "مجاني", fontWeight = FontWeight.Bold) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("owner_toggle_reel_vip_${s.id}"),
                        )
                        IconButton(
                            onClick = { onToggleShortVisibility(s.id, !isPublished) },
                            modifier = Modifier.testTag("owner_toggle_short_vis_${s.id}"),
                        ) {
                            Icon(
                                imageVector = if (isPublished) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (isPublished) "إخفاء المقطع" else "إظهار المقطع",
                                tint = if (isPublished) StatusSuccessDark else StatusWarningDark,
                            )
                        }
                        IconButton(
                            onClick = { editingShort = s },
                            modifier = Modifier.testTag("owner_edit_short_${s.id}"),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل المقطع", tint = QimmaElectric)
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { onDeleteShort(s.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = StatusDangerDark)
                        }
                    }
                }
            }
        }
        item {
            OwnerShortReportsSection(
                reports = (shortReportsState as? UiState.Success)?.data.orEmpty(),
                onReviewReport = onReviewShortReport,
                onHideShort = { shortId -> onToggleShortVisibility(shortId, false) },
            )
        }
        item {
            OwnerApprovedSourcesSection(
                sources = (approvedSourcesState as? UiState.Success)?.data.orEmpty(),
                onUpsertSource = onUpsertApprovedSource,
                onDeleteSource = onDeleteApprovedSource,
            )
        }
    }

    rejectingCloudSub?.let { cSub ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectingCloudSub = null },
            title = { Text("سبب رفض المقطع السحابي") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("ملاحظة قصيرة لصانع المحتوى") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onReviewCloudSubmission(cSub, false, false, reason)
                    statusNotice = "تم رفض الطلب السحابي وحفظ الملاحظة."
                    rejectingCloudSub = null
                }) { Text("تأكيد الرفض", color = StatusDangerDark) }
            },
            dismissButton = { TextButton(onClick = { rejectingCloudSub = null }) { Text("إلغاء") } },
        )
    }

    rejectingId?.let { id ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectingId = null },
            title = { Text("سبب رفض المقطع") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("ملاحظة قصيرة لصانع المحتوى") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    com.example.data.CreatorShortsStore.rejectSubmission(context, id, reason)
                    statusNotice = "تم رفض الطلب وحفظ الملاحظة للمرسل."
                    rejectingId = null
                    submissionRefresh += 1
                }) { Text("تأكيد الرفض", color = StatusDangerDark) }
            },
            dismissButton = { TextButton(onClick = { rejectingId = null }) { Text("إلغاء") } },
        )
    }

    if (showAddLib || editingLib != null) {
        val current = editingLib
        AddEditLibraryPdfDialog(
            initial = current,
            onDismiss = {
                showAddLib = false
                editingLib = null
            },
            onSave = { title, subj, gradeScope, teacher, desc, pages, url, access, coverUrl ->
                if (current == null) {
                    onCreateLibrary(title, subj, gradeScope, teacher, desc, pages, url, access, coverUrl)
                } else {
                    onUpdateLibrary?.invoke(current.id, title, subj, gradeScope, teacher, desc, pages, url, access, coverUrl)
                }
                showAddLib = false
                editingLib = null
            },
        )
    }

    if (showAddShort || editingShort != null) {
        val current = editingShort
        AddEditShortDialog(
            initial = current,
            lessons = lessons,
            onDismiss = {
                showAddShort = false
                editingShort = null
            },
            onSave = { input ->
                if (onSaveShortAdvanced != null) {
                    onSaveShortAdvanced(input)
                } else if (current == null) {
                    if (onCreateShortWithAccess != null) {
                        onCreateShortWithAccess(
                            input.title, input.subject, input.grade, input.teacherName,
                            input.durationSec, input.keyTakeaway, input.youtubeUrl, input.accessLevel,
                        )
                    } else {
                        onCreateShort(
                            input.title, input.subject, input.grade, input.teacherName,
                            input.durationSec, input.keyTakeaway, input.youtubeUrl,
                        )
                    }
                }
                showAddShort = false
                editingShort = null
            },
        )
    }
}

@Composable
fun OwnerSupportTab(
    questionsState: UiState<List<TeacherQuestion>>,
    ticketsState: UiState<List<SupportTicket>>,
    onAnswerQuestion: (String, String, String) -> Unit,
    onReplyTicket: (String, String, Boolean) -> Unit,
) {
    val questions = (questionsState as? UiState.Success)?.data.orEmpty()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()
    var replyingQuestion by remember { mutableStateOf<TeacherQuestion?>(null) }
    var replyingTicket by remember { mutableStateOf<SupportTicket?>(null) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("أسئلة الطلاب للمعلمين (${questions.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (questions.isEmpty()) {
            item {
                AlQimmaEmptyState(
                    title = "لا توجد أسئلة جديدة",
                    message = "عندما يرسل الطلاب أسئلة للمعلمين ستظهر هنا للرد عليها.",
                    icon = Icons.AutoMirrored.Rounded.Reply,
                )
            }
        }
        items(questions, key = { it.id }) { q ->
            val answered = q.statusEnum == QuestionStatus.ANSWERED
            AlQimmaCard(borderColor = (if (answered) StatusSuccessDark else StatusWarningDark).copy(0.4f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AlQimmaBadge(text = q.subject)
                            AlQimmaBadge(
                                text = if (answered) "تم الرد ✓" else "قيد الانتظار",
                                containerColor = (if (answered) StatusSuccessDark else StatusWarningDark).copy(0.18f),
                                contentColor = if (answered) StatusSuccessDark else StatusWarningDark,
                            )
                        }
                        Text("${q.studentName}: ${q.questionText}", style = MaterialTheme.typography.bodyMedium)
                        if (q.answerText.isNotBlank()) {
                            Text(
                                text = "رد الإدارة: ${q.answerText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusSuccessDark,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    IconButton(onClick = { replyingQuestion = q }) { Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = "الرد", tint = QimmaGold) }
                }
            }
        }

        item { Text("تذاكر الدعم الفني (${tickets.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (tickets.isEmpty()) {
            item {
                AlQimmaEmptyState(
                    title = "لا توجد تذاكر دعم حالياً",
                    message = "كل التذاكر المرسلة من داخل التطبيق ستصل هنا مباشرة.",
                    icon = Icons.AutoMirrored.Rounded.Reply,
                )
            }
        }
        items(tickets, key = { it.id }) { t ->
            val resolved = t.statusEnum == TicketStatus.RESOLVED
            val statusColor = if (resolved) StatusSuccessDark else StatusWarningDark
            AlQimmaCard(borderColor = statusColor.copy(0.4f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AlQimmaBadge(text = t.categoryEnum.labelAr)
                            AlQimmaBadge(
                                text = if (resolved) "تم الرد ✓" else "قيد الانتظار",
                                containerColor = statusColor.copy(0.18f),
                                contentColor = statusColor,
                            )
                        }
                        Text("${t.studentName} — ${t.subject}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(t.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (t.adminReply.isNotBlank()) {
                            Text(
                                text = "رد الإدارة: ${t.adminReply}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusSuccessDark,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    IconButton(onClick = { replyingTicket = t }) { Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = "رد وإغلاق", tint = if (resolved) StatusSuccessDark else QimmaElectric) }
                }
            }
        }
    }

    replyingQuestion?.let { q ->
        var answer by remember { mutableStateOf(q.answerText) }
        AlertDialog(
            onDismissRequest = { replyingQuestion = null },
            title = { Text("الرد على ${q.studentName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(q.questionText, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = answer, onValueChange = { answer = it }, label = { Text("الإجابة الشارحة") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                }
            },
            confirmButton = {
                TextButton(enabled = answer.isNotBlank(), onClick = {
                    onAnswerQuestion(q.id, answer, "معلم القمة")
                    replyingQuestion = null
                }) { Text("إرسال الرد") }
            },
            dismissButton = { TextButton(onClick = { replyingQuestion = null }) { Text("إلغاء") } },
        )
    }

    replyingTicket?.let { t ->
        var reply by remember { mutableStateOf(t.adminReply) }
        AlertDialog(
            onDismissRequest = { replyingTicket = null },
            title = { Text("رد على تذكرة: ${t.subject}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t.message, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("رد الإدارة") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                }
            },
            confirmButton = {
                TextButton(enabled = reply.isNotBlank(), onClick = {
                    onReplyTicket(t.id, reply, true)
                    replyingTicket = null
                }) { Text("رد وحل التذكرة") }
            },
            dismissButton = { TextButton(onClick = { replyingTicket = null }) { Text("إلغاء") } },
        )
    }
}

@Composable
private fun AddEditLibraryPdfDialog(
    initial: LibraryItem?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        subject: String,
        grade: GradeScope,
        teacherName: String,
        description: String,
        pagesCount: Int,
        pdfUrl: String,
        accessLevel: AccessLevel,
        coverImageUrl: String,
    ) -> Unit,
) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var subj by remember(initial) { mutableStateOf(initial?.subject?.ifBlank { EGYPTIAN_SUBJECTS.first() } ?: EGYPTIAN_SUBJECTS.first()) }
    var gradeScope by remember(initial) { mutableStateOf(initial?.gradeScopeEnum ?: GradeScope.THIRD) }
    var teacher by remember(initial) { mutableStateOf(initial?.teacherName?.ifBlank { "فريق القمة" } ?: "فريق القمة") }
    var desc by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var pages by remember(initial) { mutableStateOf(initial?.pagesCount?.toString() ?: "24") }
    var pdfUrl by remember(initial) { mutableStateOf(initial?.pdfUrl.orEmpty()) }
    var coverUrl by remember(initial) { mutableStateOf(initial?.coverImageUrl.orEmpty()) }
    var access by remember(initial) { mutableStateOf(initial?.accessEnum ?: AccessLevel.FREE) }

    val (pdfValid, pdfStatusLabel) = remember(pdfUrl) {
        OfflineMediaManager.describePdfLinkStatus(pdfUrl)
    }
    val resolvedCover = remember(coverUrl) {
        OfflineMediaManager.resolveCoverImageUrl(coverUrl)
    }
    val canSave = title.trim().length >= 2 && (pdfUrl.isBlank() || pdfValid)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "إضافة مذكرة PDF مع غلاف" else "تعديل بيانات المذكرة والغلاف",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان المذكرة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_pdf_title_input"),
                )
                Text("المادة الدراسية", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EGYPTIAN_SUBJECTS) { s ->
                        FilterChip(
                            selected = subj == s,
                            onClick = { subj = s },
                            label = { Text(s) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                Text("الصف الدراسي المستهدف", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GradeScope.entries) { g ->
                        FilterChip(
                            selected = gradeScope == g,
                            onClick = { gradeScope = g },
                            label = { Text(g.labelAr) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = teacher,
                        onValueChange = { teacher = it },
                        label = { Text("المدرس") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = pages,
                        onValueChange = { pages = it.filter(Char::isDigit).take(4) },
                        label = { Text("الصفحات") },
                        modifier = Modifier.weight(0.65f),
                        singleLine = true,
                    )
                }
                OutlinedTextField(
                    value = pdfUrl,
                    onValueChange = { pdfUrl = it },
                    label = { Text("رابط ملف PDF (Drive / Dropbox / .pdf)") },
                    singleLine = true,
                    isError = pdfUrl.isNotBlank() && !pdfValid,
                    supportingText = {
                        Text(
                            text = pdfStatusLabel,
                            color = if (pdfValid) StatusSuccessDark else if (pdfUrl.isNotBlank()) StatusDangerDark else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("admin_pdf_url_input"),
                )
                OutlinedTextField(
                    value = coverUrl,
                    onValueChange = { coverUrl = it },
                    label = { Text("رابط صورة الغلاف (HTTPS أو Drive)") },
                    singleLine = true,
                    supportingText = {
                        Text("أضف رابط صورة الغلاف حتى يعرف الطالب شكل المذكرة قبل فتحها.")
                    },
                    modifier = Modifier.fillMaxWidth().testTag("admin_pdf_cover_input"),
                )
                if (resolvedCover != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(86.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(QimmaPrimary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            AsyncImage(
                                model = resolvedCover,
                                contentDescription = "معاينة غلاف المذكرة",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(86.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("معاينة الغلاف", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = StatusSuccessDark)
                            Text(
                                "إذا لم تظهر الصورة، تأكد أن رابط Drive متاح للعرض «أي شخص لديه الرابط».",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(18.dp))
                        Text(
                            "اختياري لكن مُستحسن: صورة الغلاف تجعل المكتبة واضحة واحترافية.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("ملخص المذكرة (يُعرض أيضاً أوفلاين)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccessLevel.entries.forEach { a ->
                        FilterChip(
                            selected = access == a,
                            onClick = { access = a },
                            label = { Text(a.labelAr) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    onSave(
                        title.trim(),
                        subj,
                        gradeScope,
                        teacher.trim().ifBlank { "فريق القمة" },
                        desc.trim(),
                        pages.toIntOrNull()?.coerceIn(1, 2000) ?: 20,
                        pdfUrl.trim(),
                        access,
                        coverUrl.trim(),
                    )
                },
                modifier = Modifier.testTag("admin_pdf_save_button"),
            ) { Text(if (initial == null) "نشر المذكرة" else "حفظ التعديلات") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}
