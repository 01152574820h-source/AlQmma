package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UiState
import com.example.data.AccessLevel
import com.example.data.Announcement
import com.example.data.AnnouncementCategory
import com.example.data.Exam
import com.example.data.Lesson
import com.example.data.UserProfile
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaDrawableImage
import com.example.ui.components.AlQimmaEmptyState
import com.example.ui.components.AlQimmaSectionHeader
import com.example.ui.components.AlQimmaStatTile
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.StatusDangerDark
import com.example.ui.theme.StatusSuccessDark

@Composable
fun HomeScreen(
    profile: UserProfile?,
    isAdmin: Boolean,
    previewAsStudent: Boolean,
    lessonsState: UiState<List<Lesson>>,
    examsState: UiState<List<Exam>>,
    announcementsState: UiState<List<Announcement>>,
    onOpenLearn: () -> Unit,
    onOpenNibras: () -> Unit,
    onOpenCommunities: () -> Unit,
    onOpenRedeemCode: () -> Unit,
    onOpenOwnerDashboard: () -> Unit,
    onOpenCompetitions: () -> Unit,
    onOpenTools: (Int) -> Unit,
    onOpenSupport: (Int) -> Unit,
    onOpenParentMode: () -> Unit,
    onStartExam: (Exam) -> Unit,
    onOpenLesson: (Lesson) -> Unit,
) {
    val context = LocalContext.current
    val showOwnerEntry = isAdmin && !previewAsStudent
    val lessons = (lessonsState as? UiState.Success)?.data.orEmpty()
    val exams = (examsState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 8.5f)
                    .clip(RoundedCornerShape(22.dp)),
            ) {
                AlQimmaDrawableImage(
                    resId = R.drawable.img_hero_alqimma_1798324064479,
                    contentDescription = "بانر القمة الرئيسي",
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(NavyDeep.copy(alpha = 0.2f), NavyDeep.copy(alpha = 0.88f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AlQimmaBadge(
                            text = profile?.planEnum?.labelAr ?: "مجاني",
                            containerColor = QimmaGold.copy(alpha = 0.22f),
                            contentColor = QimmaGold,
                            icon = Icons.Rounded.WorkspacePremium,
                        )
                        if (profile != null) {
                            AlQimmaBadge(
                                text = "${profile.gradeEnum.labelAr} • ${profile.trackEnum.labelAr}",
                                containerColor = Color.White.copy(alpha = 0.14f),
                                contentColor = Color.White,
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "أهلاً، ${profile?.displayName?.ifBlank { "بطل القمة" } ?: "بطل القمة"}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "طريقك للقمة في الثانوية العامة يبدأ بخطوة ثابتة كل يوم",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFDCE0F5),
                            maxLines = 2,
                        )
                    }
                }
            }
        }

        // Owner dashboard highlight card for admin
        if (showOwnerEntry) {
            item {
                Surface(
                    onClick = onOpenOwnerDashboard,
                    shape = RoundedCornerShape(18.dp),
                    color = QimmaGold.copy(alpha = 0.14f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, QimmaGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_owner_dashboard_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(QimmaGold.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = QimmaGold,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "لوحة المالك ومولد الأكواد",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "تحكم كامل في الطلاب، الاشتراكات، المجموعات والمحتوى",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        AlQimmaBadge(
                            text = "فتح",
                            containerColor = QimmaGold,
                            contentColor = NavyDeep,
                        )
                    }
                }
            }
        }

        // XP & Progress Stats
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AlQimmaStatTile(
                    label = "نقاط XP",
                    value = "${profile?.xp ?: 0}",
                    icon = Icons.Rounded.Bolt,
                    accent = QimmaGold,
                    modifier = Modifier.weight(1f),
                )
                AlQimmaStatTile(
                    label = "أيام الالتزام",
                    value = "${profile?.streakDays ?: 1}",
                    icon = Icons.Rounded.LocalFireDepartment,
                    accent = Color(0xFFFF7A45),
                    modifier = Modifier.weight(1f),
                )
                AlQimmaStatTile(
                    label = "امتحانات",
                    value = "${profile?.examsTaken ?: 0}",
                    icon = Icons.Rounded.EmojiEvents,
                    accent = QimmaElectric,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Quick Actions Row
        item {
            AlQimmaSectionHeader(title = "وصول سريع")
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    QuickActionCard("المسابقات والتحدي", Icons.Rounded.EmojiEvents, QimmaGold, onOpenCompetitions)
                }
                item {
                    QuickActionCard("مقاطع Shorts", Icons.Rounded.VideoLibrary, Color(0xFFFF6B6E), { onOpenTools(1) })
                }
                item {
                    QuickActionCard("مكتبة PDF", Icons.Rounded.PictureAsPdf, Color(0xFF38BDF8), { onOpenTools(0) })
                }
                item {
                    QuickActionCard("مؤقت التركيز", Icons.Rounded.Timer, StatusSuccessDark, { onOpenTools(2) })
                }
                item {
                    QuickActionCard("اسأل نِبراس", Icons.Rounded.AutoAwesome, QimmaElectric, onOpenNibras)
                }
                item {
                    QuickActionCard("اسأل المعلم", Icons.Rounded.QuestionAnswer, QimmaGold, { onOpenSupport(0) })
                }
                item {
                    QuickActionCard("تقرير ولي الأمر", Icons.Rounded.FamilyRestroom, Color(0xFFA78BFA), onOpenParentMode)
                }
                item {
                    QuickActionCard("تفعيل كود", Icons.Rounded.Key, StatusSuccessDark, onOpenRedeemCode)
                }
                item {
                    QuickActionCard("الدروس والاختبارات", Icons.Rounded.MenuBook, QimmaElectric, onOpenLearn)
                }
                item {
                    QuickActionCard("المجموعات والقنوات", Icons.Rounded.Campaign, Color(0xFF38BDF8), onOpenCommunities)
                }
            }
        }

        // Announcements & Live Sessions
        if (announcements.isNotEmpty()) {
            item {
                AlQimmaSectionHeader(title = "إعلانات وبث مباشر")
            }
            items(announcements.take(3), key = { it.id }) { ann ->
                val isLive = ann.categoryEnum == AnnouncementCategory.LIVE
                val accent = if (isLive) StatusDangerDark else QimmaElectric
                AlQimmaCard(
                    borderColor = accent.copy(alpha = 0.4f),
                    onClick = if (ann.linkUrl.isNotBlank()) {
                        {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ann.linkUrl)))
                            }
                        }
                    } else null,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AlQimmaBadge(
                            text = if (isLive) "بث مباشر" else ann.categoryEnum.labelAr,
                            containerColor = accent.copy(alpha = 0.18f),
                            contentColor = accent,
                            icon = if (isLive) Icons.Rounded.LiveTv else Icons.Rounded.Campaign,
                        )
                        Text(
                            text = ann.grade.let { g ->
                                com.example.data.GradeScope.safeParse(g).labelAr
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = ann.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = ann.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Featured Exams
        item {
            AlQimmaSectionHeader(
                title = "امتحانات مقترحة",
                subtitle = "اختبر مستواك بتصحيح فوري وشرح مفصّل",
                actionLabel = "الكل",
                onAction = onOpenLearn,
            )
        }
        if (exams.isEmpty()) {
            item {
                AlQimmaEmptyState(
                    title = "لا توجد امتحانات منشورة بعد",
                    message = if (showOwnerEntry) {
                        "افتح لوحة المالك واضغط «تجهيز المحتوى الأساسي» لإضافة الدروس والامتحانات فوراً."
                    } else {
                        "سيتم نشر امتحانات صفك قريباً من إدارة منصة القمة."
                    },
                    icon = Icons.Rounded.Quiz,
                    actionLabel = if (showOwnerEntry) "فتح لوحة المالك" else null,
                    onAction = if (showOwnerEntry) onOpenOwnerDashboard else null,
                )
            }
        } else {
            items(exams.take(3), key = { it.id }) { exam ->
                AlQimmaCard(
                    onClick = { onStartExam(exam) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AlQimmaBadge(text = exam.subject)
                            if (exam.accessEnum == AccessLevel.PRO) {
                                AlQimmaBadge(
                                    text = "VIP",
                                    containerColor = QimmaGold.copy(alpha = 0.2f),
                                    contentColor = QimmaGold,
                                )
                            }
                        }
                        Text(
                            text = "${exam.durationMinutes} دقيقة • ${exam.questionCount} سؤال",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = exam.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        // Featured Lessons
        if (lessons.isNotEmpty()) {
            item {
                AlQimmaSectionHeader(
                    title = "أحدث الدروس",
                    actionLabel = "المزيد",
                    onAction = onOpenLearn,
                )
            }
            items(lessons.take(3), key = { it.id }) { lesson ->
                AlQimmaCard(onClick = { onOpenLesson(lesson) }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(QimmaPrimary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = QimmaElectric,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lesson.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${lesson.subject} • ${lesson.teacherName} • ${lesson.durationMinutes} د",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
        modifier = Modifier
            .width(126.dp)
            .heightIn(min = 90.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
