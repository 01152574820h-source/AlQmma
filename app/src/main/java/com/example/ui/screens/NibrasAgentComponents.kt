package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AgentMode
import com.example.data.AgentStepStatus
import com.example.data.AgentTaskPlan
import com.example.data.AgentToolType
import com.example.data.AiAgentTask
import com.example.data.AiSession
import com.example.data.EGYPTIAN_SUBJECTS
import com.example.data.Lesson
import com.example.data.NibrasEvalState
import com.example.data.PendingAgentApproval
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaGradientButton
import com.example.ui.components.accentTextColor
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.StatusDangerDark
import com.example.ui.theme.StatusSuccessDark

fun toolIcon(tool: AgentToolType): ImageVector = when (tool) {
    AgentToolType.COURSE_SEARCH -> Icons.Rounded.School
    AgentToolType.LESSON_SEARCH -> Icons.AutoMirrored.Rounded.MenuBook
    AgentToolType.STUDENT_CONTEXT -> Icons.Rounded.Person
    AgentToolType.QUIZ_GENERATOR -> Icons.Rounded.Quiz
    AgentToolType.ANSWER_EVALUATOR -> Icons.AutoMirrored.Rounded.FactCheck
    AgentToolType.STUDY_PLANNER -> Icons.Rounded.CalendarMonth
    AgentToolType.PDF_ANALYZER -> Icons.Rounded.Description
    AgentToolType.TEACHER_SEARCH -> Icons.Rounded.Person
    AgentToolType.CONTENT_SEARCH -> Icons.Rounded.Search
    AgentToolType.LEARNING_PROGRESS -> Icons.Rounded.Insights
    AgentToolType.NOTIFICATION_MANAGER -> Icons.Rounded.NotificationsActive
}

@Composable
fun AgentModeSwitcher(
    selected: AgentMode,
    onSelect: (AgentMode) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AgentMode.entries.forEach { mode ->
            val isSelected = selected == mode
            Surface(
                onClick = { onSelect(mode) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) QimmaPrimary else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (isSelected) QimmaGold.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("agent_mode_${mode.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val icon = when (mode) {
                        AgentMode.AGENT -> Icons.Rounded.AutoAwesome
                        AgentMode.CHAT -> Icons.Rounded.Search
                        AgentMode.PDF -> Icons.Rounded.Description
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) QimmaGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = mode.labelAr,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun AgentTaskExecutionCard(
    plan: AgentTaskPlan,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onOpenLesson: (Lesson) -> Unit,
    onOpenTeacher: (String) -> Unit,
) {
    val statusColor = when (plan.status) {
        "COMPLETED" -> StatusSuccessDark
        "WAITING_APPROVAL" -> QimmaGold
        "FAILED" -> StatusDangerDark
        else -> AccentCyan
    }
    val statusLabel = when (plan.status) {
        "RUNNING" -> "جارٍ التنفيذ..."
        "WAITING_APPROVAL" -> "بانتظار موافقتك"
        "COMPLETED" -> "اكتملت المهمة"
        "FAILED" -> "تعذّر بعض الخطوات"
        "CANCELLED" -> "تم الإلغاء"
        else -> "قيد التحضير"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("agent_task_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "خطة تنفيذ الوكيل الذكي",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = plan.goal,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AlQimmaBadge(text = statusLabel, containerColor = statusColor.copy(0.18f), contentColor = statusColor)
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("agent_task_dismiss")) {
                    Icon(Icons.Rounded.Close, contentDescription = "إخفاء الخطة", modifier = Modifier.size(18.dp))
                }
            }

            if (plan.steps.isEmpty() && plan.status == "RUNNING") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = QimmaGold)
                    Text("جارٍ تحليل الهدف واختيار الأدوات المناسبة...", style = MaterialTheme.typography.bodySmall)
                }
            } else {
                plan.steps.forEach { step ->
                    val stepColor = when (step.status) {
                        AgentStepStatus.DONE -> StatusSuccessDark
                        AgentStepStatus.WAITING_APPROVAL -> QimmaGold
                        AgentStepStatus.FAILED -> StatusDangerDark
                        AgentStepStatus.SKIPPED -> MaterialTheme.colorScheme.outline
                        else -> AccentCyan
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when (step.status) {
                            AgentStepStatus.RUNNING, AgentStepStatus.RETRYING ->
                                CircularProgressIndicator(modifier = Modifier.size(16.dp).padding(top = 2.dp), strokeWidth = 2.dp, color = AccentCyan)
                            AgentStepStatus.DONE ->
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusSuccessDark, modifier = Modifier.size(16.dp))
                            AgentStepStatus.FAILED ->
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StatusDangerDark, modifier = Modifier.size(16.dp))
                            AgentStepStatus.SKIPPED ->
                                Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(16.dp))
                            else ->
                                Icon(toolIcon(step.tool), contentDescription = null, tint = stepColor, modifier = Modifier.size(16.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${step.index + 1}. ${step.tool.labelAr}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val detail = step.errorText.ifBlank { step.outputSummary.ifBlank { step.reason } }
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (step.errorText.isNotBlank()) StatusDangerDark else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (plan.matchedLessons.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(plan.matchedLessons.take(4), key = { it.id }) { lesson ->
                        Surface(
                            onClick = { onOpenLesson(lesson) },
                            shape = RoundedCornerShape(10.dp),
                            color = QimmaPrimary.copy(0.16f),
                            border = BorderStroke(1.dp, QimmaPrimary.copy(0.35f)),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = accentTextColor(), modifier = Modifier.size(16.dp))
                                Text(lesson.title, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            if (plan.matchedTeachers.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(plan.matchedTeachers.take(4)) { teacher ->
                        Surface(
                            onClick = { onOpenTeacher(teacher) },
                            shape = RoundedCornerShape(10.dp),
                            color = QimmaGold.copy(0.14f),
                            border = BorderStroke(1.dp, QimmaGold.copy(0.4f)),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(15.dp))
                                Text(teacher, style = MaterialTheme.typography.labelSmall, color = QimmaGold, maxLines = 1)
                            }
                        }
                    }
                }
            }

            if (plan.status == "FAILED") {
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("agent_retry_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إعادة المحاولة للخطوات المتعثرة")
                }
            }
        }
    }
}

@Composable
fun AgentApprovalDialog(
    approval: PendingAgentApproval,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onReject,
        icon = { Icon(Icons.Rounded.Security, contentDescription = null, tint = QimmaGold) },
        title = { Text(approval.title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "هذا الإجراء سيعدّل بياناتك داخل التطبيق، لذا يطلب الوكيل موافقتك الصريحة أولاً:",
                    style = MaterialTheme.typography.labelMedium,
                    color = QimmaGold,
                )
                Text(approval.description, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            AlQimmaGradientButton(
                text = "موافق — نفّذ",
                goldAccent = true,
                onClick = onApprove,
                modifier = Modifier.testTag("agent_approve_button"),
            )
        },
        dismissButton = {
            TextButton(
                onClick = onReject,
                modifier = Modifier.heightIn(min = 48.dp).testTag("agent_reject_button"),
            ) {
                Text("إلغاء")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentSessionsSheet(
    sessions: List<AiSession>,
    tasks: List<AiAgentTask>,
    onLoadSession: (AiSession) -> Unit,
    onDeleteSession: (String) -> Unit,
    onResumeTask: (AiAgentTask) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = QimmaGold)
                    Text("جلساتك ومهامك المحفوظة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Text(
                    "محفوظة بخصوصية تامة على حسابك فقط ولا يطلع عليها أي مستخدم آخر.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val resumable = tasks.filter { it.status in setOf("FAILED", "PENDING", "WAITING_APPROVAL", "RUNNING") }
            if (resumable.isNotEmpty()) {
                item {
                    Text("مهام يمكن استكمالها", style = MaterialTheme.typography.titleSmall, color = QimmaGold, fontWeight = FontWeight.Bold)
                }
                items(resumable, key = { it.id }) { task ->
                    AlQimmaCard(contentPadding = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.goal, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("الحالة: ${task.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { onResumeTask(task); onDismiss() }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("استكمال")
                            }
                        }
                    }
                }
            }

            item {
                Text("المحادثات السابقة (${sessions.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            if (sessions.isEmpty()) {
                item {
                    Text(
                        "لا توجد جلسات محفوظة بعد. ابدأ محادثة أو مهمة وسيتم حفظها تلقائياً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(sessions, key = { it.id }) { sess ->
                    AlQimmaCard(contentPadding = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sess.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${sess.mode} • ${sess.messageCount} رسالة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { onLoadSession(sess); onDismiss() }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("فتح")
                            }
                            IconButton(onClick = { onDeleteSession(sess.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف الجلسة", tint = StatusDangerDark)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnswerEvaluatorSheet(
    evalState: NibrasEvalState,
    gradeLabel: String,
    onEvaluate: (question: String, answer: String, subject: String, maxMarks: Int) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var subject by remember { mutableStateOf(EGYPTIAN_SUBJECTS.first()) }
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var maxMarks by remember { mutableIntStateOf(5) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("مقيّم الإجابات المقالية الذكي", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("اكتب السؤال وإجابتك لتقييمها فوراً بالدرجة ونقاط القوة والنواقص.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            when (evalState) {
                is NibrasEvalState.Idle, is NibrasEvalState.Error -> {
                    if (evalState is NibrasEvalState.Error) {
                        item {
                            Text(evalState.message, color = StatusDangerDark, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(EGYPTIAN_SUBJECTS.take(10)) { s ->
                                FilterChip(
                                    selected = subject == s,
                                    onClick = { subject = s },
                                    label = { Text(s) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 5, 10).forEach { m ->
                                FilterChip(
                                    selected = maxMarks == m,
                                    onClick = { maxMarks = m },
                                    label = { Text("من $m درجات") },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = question,
                            onValueChange = { question = it },
                            label = { Text("نص السؤال") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            minLines = 2,
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = answer,
                            onValueChange = { answer = it },
                            label = { Text("إجابتك") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            minLines = 3,
                        )
                    }
                    item {
                        AlQimmaGradientButton(
                            text = "قيّم إجابتي الآن",
                            icon = Icons.AutoMirrored.Rounded.FactCheck,
                            goldAccent = true,
                            onClick = { onEvaluate(question, answer, subject, maxMarks) },
                            modifier = Modifier.fillMaxWidth().testTag("agent_evaluate_submit"),
                        )
                    }
                }
                is NibrasEvalState.Loading -> {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CircularProgressIndicator(color = QimmaGold)
                            Spacer(Modifier.height(10.dp))
                            Text("جارٍ مراجعة الإجابة وتحديد الدرجة...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is NibrasEvalState.Ready -> {
                    val r = evalState.result
                    item {
                        AlQimmaCard {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("النتيجة: ${r.verdict}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                AlQimmaBadge(
                                    text = "${r.score} / ${r.maxScore}",
                                    containerColor = if (r.score >= r.maxScore * 0.6) StatusSuccessDark.copy(0.2f) else QimmaGold.copy(0.2f),
                                    contentColor = if (r.score >= r.maxScore * 0.6) StatusSuccessDark else QimmaGold,
                                )
                            }
                            if (r.strengths.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("نقاط القوة:", style = MaterialTheme.typography.labelMedium, color = StatusSuccessDark, fontWeight = FontWeight.Bold)
                                r.strengths.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                            if (r.gaps.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("نقاط تحتاج تحسين:", style = MaterialTheme.typography.labelMedium, color = QimmaGold, fontWeight = FontWeight.Bold)
                                r.gaps.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                            if (r.improvedAnswer.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text("الإجابة النموذجية:", style = MaterialTheme.typography.labelMedium, color = accentTextColor(), fontWeight = FontWeight.Bold)
                                Text(r.improvedAnswer, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        AlQimmaGradientButton(
                            text = "تقييم إجابة جديدة",
                            onClick = onReset,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
