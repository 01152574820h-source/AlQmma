package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.AiUsageLog
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaStatTile
import com.example.ui.components.accentTextColor
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.StatusDangerDark
import com.example.ui.theme.StatusSuccessDark

@Composable
fun OwnerAiMonitorTab(
    usageLogsState: UiState<List<AiUsageLog>>,
) {
    val logs = (usageLogsState as? UiState.Success)?.data.orEmpty()
    val total = logs.size
    val successCount = logs.count { it.status == "SUCCESS" }
    val errorCount = logs.count { it.status == "ERROR" || it.status == "TIMEOUT" }
    val successRate = if (total == 0) 0 else ((successCount * 100) / total)
    val avgLatencyMs = if (total == 0) 0 else logs.map { it.latencyMs }.average().toInt()
    val byFeature = logs.groupingBy { it.feature }.eachCount().entries.sortedByDescending { it.value }
    val byModel = logs.groupingBy { it.modelName }.eachCount().entries.sortedByDescending { it.value }
    val recentErrors = logs.filter { it.status != "SUCCESS" }.take(15)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = QimmaGold)
                Column {
                    Text("مراقبة وكيل الذكاء الاصطناعي", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("إحصائيات تشغيل حقيقية بدون بيانات نصية خاصة للطلاب (Non-PII)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AlQimmaStatTile("إجمالي الطلبات", "$total", Icons.Rounded.AutoAwesome, QimmaGold, Modifier.weight(1f))
                AlQimmaStatTile("نسبة النجاح", "$successRate%", Icons.Rounded.CheckCircle, StatusSuccessDark, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AlQimmaStatTile("الأخطاء/المهلة", "$errorCount", Icons.Rounded.ErrorOutline, StatusDangerDark, Modifier.weight(1f))
                AlQimmaStatTile("متوسط الاستجابة", "${avgLatencyMs}ms", Icons.Rounded.Speed, AccentCyan, Modifier.weight(1f))
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AccentCyan.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                    Text(
                        "التكلفة المالية الفعلية وحصص التوكنز تُدار وتُعرض من Google Cloud / Firebase Console (لا يتم عرض أرقام تكلفة تقديرية غير حقيقية هنا). جميع السجلات هنا خالية من نصوص محادثات الطلاب حفاظاً على الخصوصية.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        if (usageLogsState is UiState.Error) {
            item {
                Text(usageLogsState.message, color = StatusDangerDark, style = MaterialTheme.typography.bodySmall)
            }
        }

        item {
            AlQimmaCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = accentTextColor(), modifier = Modifier.size(18.dp))
                    Text("الاستخدام حسب الأداة / الميزة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                if (byFeature.isEmpty()) {
                    Text("لا توجد طلبات مسجلة بعد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    byFeature.forEach { (feature, count) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(featureLabelAr(feature), style = MaterialTheme.typography.bodySmall)
                            AlQimmaBadge(text = "$count طلب")
                        }
                    }
                }
            }
        }

        item {
            AlQimmaCard {
                Text("الاستخدام حسب النموذج (Model)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                if (byModel.isEmpty()) {
                    Text("لا توجد بيانات نماذج بعد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    byModel.forEach { (model, count) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(model, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            AlQimmaBadge(text = "$count", containerColor = QimmaGold.copy(0.2f), contentColor = QimmaGold)
                        }
                    }
                }
            }
        }

        item {
            Text("أحدث الأخطاء وحالات المهلة (${recentErrors.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        if (recentErrors.isEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusSuccessDark, modifier = Modifier.size(18.dp))
                    Text("لا توجد أخطاء مسجلة في آخر 250 عملية.", style = MaterialTheme.typography.bodySmall, color = StatusSuccessDark)
                }
            }
        } else {
            items(recentErrors, key = { it.id }) { err ->
                AlQimmaCard(contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StatusDangerDark, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${featureLabelAr(err.feature)} • ${err.modelName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("رمز الخطأ: ${err.errorCode.ifBlank { err.status }} • ${err.latencyMs}ms • ${err.grade}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AlQimmaBadge(text = err.status, containerColor = StatusDangerDark.copy(0.18f), contentColor = StatusDangerDark)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

private fun featureLabelAr(code: String): String = when (code) {
    "AGENT_PLAN" -> "تخطيط الوكيل الذكي"
    "AGENT_SYNTHESIS" -> "صياغة إجابة الوكيل"
    "CHAT" -> "المحادثة والشرح"
    "IMAGE_QA" -> "حل بالصورة"
    "PDF_ANALYZE" -> "تحليل PDF"
    "QUIZ" -> "توليد اختبار"
    "FLASHCARDS" -> "بطاقات المراجعة"
    "STUDY_PLAN" -> "خطة المذاكرة"
    "ANSWER_EVAL" -> "تقييم الإجابات"
    else -> code
}
