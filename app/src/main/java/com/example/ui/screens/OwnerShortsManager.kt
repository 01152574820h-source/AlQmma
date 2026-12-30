package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AccessLevel
import com.example.data.ApprovedSource
import com.example.data.BaccalaureateTrack
import com.example.data.EGYPTIAN_SUBJECTS
import com.example.data.GradeScope
import com.example.data.Lesson
import com.example.data.MediaUrlHelper
import com.example.data.ReelSourceType
import com.example.data.ShortReport
import com.example.data.StudyShort
import com.example.data.Track
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentRose
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.StatusDangerDark
import com.example.ui.theme.StatusSuccessDark
import com.example.ui.theme.StatusWarningDark

data class ShortEditorInput(
    val shortId: String? = null,
    val title: String,
    val subject: String,
    val grade: GradeScope,
    val teacherName: String,
    val durationSec: Int,
    val keyTakeaway: String,
    val youtubeUrl: String,
    val accessLevel: AccessLevel,
    val description: String,
    val track: Track,
    val bacTrack: String,
    val lessonId: String,
    val orderIndex: Long,
    val sourceChannel: String,
    val published: Boolean,
)

@Composable
fun AddEditShortDialog(
    initial: StudyShort?,
    lessons: List<Lesson>,
    onDismiss: () -> Unit,
    onSave: (ShortEditorInput) -> Unit,
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var subj by remember(initial?.id) { mutableStateOf(initial?.subject?.ifBlank { EGYPTIAN_SUBJECTS.first() } ?: EGYPTIAN_SUBJECTS.first()) }
    var grade by remember(initial?.id) { mutableStateOf(initial?.gradeScopeEnum ?: GradeScope.THIRD) }
    var track by remember(initial?.id) { mutableStateOf(initial?.trackEnum ?: Track.GENERAL) }
    var bacTrack by remember(initial?.id) { mutableStateOf(initial?.bacTrack.orEmpty()) }
    var teacher by remember(initial?.id) { mutableStateOf(initial?.teacherName?.ifBlank { "فريق القمة" } ?: "فريق القمة") }
    var sourceChannel by remember(initial?.id) { mutableStateOf(initial?.sourceChannel.orEmpty()) }
    var takeaway by remember(initial?.id) { mutableStateOf(initial?.keyTakeaway.orEmpty()) }
    var description by remember(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
    var url by remember(initial?.id) { mutableStateOf(initial?.youtubeUrl.orEmpty()) }
    var durationText by remember(initial?.id) { mutableStateOf((initial?.durationSec ?: 45L).toString()) }
    var orderText by remember(initial?.id) { mutableStateOf((initial?.orderIndex ?: 0L).toString()) }
    var lessonId by remember(initial?.id) { mutableStateOf(initial?.lessonId.orEmpty()) }
    var access by remember(initial?.id) { mutableStateOf(initial?.accessEnum ?: AccessLevel.FREE) }
    var published by remember(initial?.id) { mutableStateOf((initial?.visibility ?: "PUBLISHED") == "PUBLISHED") }

    val detectedSource = remember(url) { MediaUrlHelper.detectReelSource(url) }
    val ytThumb = remember(url) { MediaUrlHelper.extractYouTubeThumbnailUrl(url, lowData = true) }
    val matchingLessons = remember(lessons, subj) {
        lessons.filter { it.subject == subj || lessonId == it.id }.take(10)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة ريل / نصيحة سريعة" else "تعديل الريل") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان التركة أو المقطع") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("short_editor_title"),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("رابط YouTube Short / TikTok (اختياري)") },
                    supportingText = {
                        val hint = when (detectedSource) {
                            ReelSourceType.YOUTUBE -> "تم التعرّف تلقائياً: YouTube Short / فيديو ✓"
                            ReelSourceType.TIKTOK -> "تم التعرّف تلقائياً: TikTok Embed ✓"
                            ReelSourceType.DIRECT_VIDEO -> "تم التعرّف تلقائياً: رابط فيديو مباشر ✓"
                            ReelSourceType.UNSUPPORTED -> "اتركه فارغاً لنشر بطاقة نصيحة تفاعلية سريعة."
                        }
                        Text(hint)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("short_editor_url"),
                )
                // Live URL preview
                if (url.isNotBlank()) {
                    val (label, color) = when (detectedSource) {
                        ReelSourceType.YOUTUBE -> "معاينة: YouTube جاهز" to AccentRose
                        ReelSourceType.TIKTOK -> "معاينة: TikTok جاهز" to AccentCyan
                        ReelSourceType.DIRECT_VIDEO -> "معاينة: فيديو مباشر جاهز" to QimmaElectric
                        ReelSourceType.UNSUPPORTED -> "رابط غير مدعوم للتضمين" to StatusWarningDark
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = color.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (ytThumb != null) {
                                AsyncImage(
                                    model = ytThumb,
                                    contentDescription = "معاينة YouTube",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(64.dp, 42.dp).clip(RoundedCornerShape(8.dp)),
                                )
                            } else {
                                Box(
                                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)).background(color.copy(0.25f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = color)
                                }
                            }
                            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color)
                        }
                    }
                }
                Text("المادة:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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
                Text("الصف:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GradeScope.entries) { g ->
                        FilterChip(
                            selected = grade == g,
                            onClick = { grade = g },
                            label = { Text(g.labelAr) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                Text("المسار (الثانوية العامة):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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
                Text("مسار البكالوريا (اختياري):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = bacTrack.isBlank(),
                            onClick = { bacTrack = "" },
                            label = { Text("الكل") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                    items(BaccalaureateTrack.entries) { bt ->
                        FilterChip(
                            selected = bacTrack == bt.name,
                            onClick = { bacTrack = bt.name },
                            label = { Text(bt.labelAr) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                if (matchingLessons.isNotEmpty()) {
                    Text("ربط بدرس (اختياري):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = lessonId.isBlank(),
                                onClick = { lessonId = "" },
                                label = { Text("بدون درس") },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                        items(matchingLessons, key = { it.id }) { les ->
                            FilterChip(
                                selected = lessonId == les.id,
                                onClick = { lessonId = les.id },
                                label = { Text(les.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = teacher,
                        onValueChange = { teacher = it },
                        label = { Text("المدرس / الصانع") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter(Char::isDigit).take(3) },
                        label = { Text("المدة (ث)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.55f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sourceChannel,
                        onValueChange = { sourceChannel = it },
                        label = { Text("اسم القناة / المصدر") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = orderText,
                        onValueChange = { orderText = it.filter(Char::isDigit).take(4) },
                        label = { Text("الترتيب") },
                        singleLine = true,
                        modifier = Modifier.weight(0.5f),
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("وصف مختصر (اختياري)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                )
                OutlinedTextField(
                    value = takeaway,
                    onValueChange = { takeaway = it },
                    label = { Text("الزتونة / النصيحة الأساسية") },
                    modifier = Modifier.fillMaxWidth().testTag("short_editor_takeaway"),
                    minLines = 2,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AccessLevel.entries.forEach { a ->
                        FilterChip(
                            selected = access == a,
                            onClick = { access = a },
                            label = { Text(if (a == AccessLevel.PRO) "حصري VIP" else "مجاني للكل") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                    FilterChip(
                        selected = published,
                        onClick = { published = !published },
                        label = { Text(if (published) "منشور ✓" else "مخفي") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.trim().length >= 2 && takeaway.trim().length >= 2,
                onClick = {
                    onSave(
                        ShortEditorInput(
                            shortId = initial?.id,
                            title = title.trim(),
                            subject = subj,
                            grade = grade,
                            teacherName = teacher.trim().ifBlank { "فريق القمة" },
                            durationSec = durationText.toIntOrNull()?.coerceIn(5, 600) ?: 45,
                            keyTakeaway = takeaway.trim(),
                            youtubeUrl = url.trim(),
                            accessLevel = access,
                            description = description.trim(),
                            track = track,
                            bacTrack = bacTrack,
                            lessonId = lessonId,
                            orderIndex = orderText.toLongOrNull() ?: 0L,
                            sourceChannel = sourceChannel.trim(),
                            published = published,
                        )
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("short_editor_save_button"),
            ) {
                Text(if (initial == null) "حفظ ونشر" else "حفظ التعديلات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        },
    )
}

@Composable
fun OwnerShortReportsSection(
    reports: List<ShortReport>,
    onReviewReport: (reportId: String, status: String, note: String) -> Unit,
    onHideShort: (shortId: String) -> Unit,
) {
    val openCount = remember(reports) { reports.count { it.status == "OPEN" } }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "بلاغات الريلز ($openCount مفتوح من ${reports.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (openCount > 0) StatusDangerDark else MaterialTheme.colorScheme.onSurface,
        )
        if (reports.isEmpty()) {
            AlQimmaCard {
                Text(
                    "لا توجد بلاغات على المقاطع حالياً.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            reports.forEach { rep ->
                val isOpen = rep.status == "OPEN"
                val color = when (rep.status) {
                    "REVIEWED" -> StatusSuccessDark
                    "DISMISSED" -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> StatusDangerDark
                }
                AlQimmaCard(borderColor = color.copy(alpha = 0.45f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Flag, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                                AlQimmaBadge(text = rep.reason, containerColor = color.copy(0.16f), contentColor = color)
                                AlQimmaBadge(
                                    text = when (rep.status) {
                                        "REVIEWED" -> "تمت المراجعة"
                                        "DISMISSED" -> "متجاهل"
                                        else -> "مفتوح"
                                    },
                                    containerColor = color.copy(0.14f),
                                    contentColor = color,
                                )
                            }
                            Text(rep.reporterName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(rep.shortTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (rep.details.isNotBlank()) {
                            Text(rep.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isOpen) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { onHideShort(rep.shortId); onReviewReport(rep.id, "REVIEWED", "تم إخفاء المقطع مؤقتاً") },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp), tint = StatusDangerDark)
                                    Spacer(Modifier.size(4.dp))
                                    Text("إخفاء", color = StatusDangerDark)
                                }
                                OutlinedButton(
                                    onClick = { onReviewReport(rep.id, "DISMISSED", "لا توجد مخالفة") },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("تجاهل")
                                }
                                Button(
                                    onClick = { onReviewReport(rep.id, "REVIEWED", "تمت المراجعة ✓") },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("مراجع")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerApprovedSourcesSection(
    sources: List<ApprovedSource>,
    onUpsertSource: (id: String?, name: String, platform: String, channelUrl: String, subject: String, grade: GradeScope, enabled: Boolean) -> Unit,
    onDeleteSource: (String) -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("المصادر والقنوات المعتمدة (${sources.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            OutlinedButton(
                onClick = { showDialog = true },
                modifier = Modifier.heightIn(min = 48.dp).testTag("add_approved_source_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("مصدر")
            }
        }
        if (sources.isEmpty()) {
            AlQimmaCard {
                Text(
                    "أضف قنوات YouTube أو حسابات TikTok التعليمية المعتمدة لتنظيم استيراد المقاطع.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            sources.forEach { src ->
                val isYt = src.platform == "YOUTUBE"
                val color = if (isYt) AccentRose else AccentCyan
                AlQimmaCard(borderColor = if (src.enabled) color.copy(0.4f) else MaterialTheme.colorScheme.outlineVariant) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                AlQimmaBadge(text = src.platform, containerColor = color.copy(0.18f), contentColor = color)
                                Text(src.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "${src.subject} • ${src.gradeScopeEnum.labelAr} • ${src.channelUrl}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        FilterChip(
                            selected = src.enabled,
                            onClick = { onUpsertSource(src.id, src.name, src.platform, src.channelUrl, src.subject, src.gradeScopeEnum, !src.enabled) },
                            label = { Text(if (src.enabled) "مفعّل" else "معطّل") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                        IconButton(onClick = { onDeleteSource(src.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف المصدر", tint = StatusDangerDark)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf("") }
        var platform by remember { mutableStateOf("YOUTUBE") }
        var channelUrl by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf(EGYPTIAN_SUBJECTS.first()) }
        var grade by remember { mutableStateOf(GradeScope.ALL) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("إضافة قناة / مصدر معتمد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم القناة أو المدرس") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("YOUTUBE", "TIKTOK").forEach { p ->
                            FilterChip(
                                selected = platform == p,
                                onClick = { platform = p },
                                label = { Text(p) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                    OutlinedTextField(value = channelUrl, onValueChange = { channelUrl = it }, label = { Text("رابط القناة (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(EGYPTIAN_SUBJECTS.take(8)) { s ->
                            FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GradeScope.entries) { g ->
                            FilterChip(selected = grade == g, onClick = { grade = g }, label = { Text(g.labelAr) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.trim().length >= 2 && channelUrl.trim().startsWith("https://"),
                    onClick = {
                        onUpsertSource(null, name.trim(), platform, channelUrl.trim(), subject, grade, true)
                        showDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
            },
        )
    }
}
