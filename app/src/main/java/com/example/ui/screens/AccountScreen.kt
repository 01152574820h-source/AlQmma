package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.EGYPTIAN_SUBJECTS
import com.example.data.EgyptLocations
import com.example.data.ExamAttempt
import com.example.data.Grade
import com.example.data.LeaderboardEntry
import com.example.data.LocalAccountMeta
import com.example.data.OWNER_USERNAME
import com.example.data.OfflineMediaManager
import com.example.data.StudentLocation
import com.example.data.StudyTask
import com.example.data.TaskPriority
import com.example.data.Track
import com.example.data.UserProfile
import com.example.data.VerificationStatus
import com.example.ui.components.AccountVerificationDialog
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaEmptyState
import com.example.ui.components.AlQimmaGradientButton
import com.example.ui.components.AlQimmaSectionHeader
import com.example.ui.components.AlQimmaXpRing
import com.example.ui.components.CreatorSubmissionSheet
import com.example.ui.components.EgyptLocationPicker
import com.example.ui.components.StudentAchievement
import com.example.ui.components.VerifiedHandleBadge
import com.example.ui.components.accentTextColor
import com.example.ui.components.computeAchievements
import com.example.ui.components.computeStudentLevel
import com.example.ui.theme.AccentBronze
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentSilver
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.QimmaPrimaryDeep
import com.example.ui.theme.StatusDangerDark
import com.example.ui.theme.StatusSuccessDark

@Composable
fun AccountScreen(
    profile: UserProfile?,
    isAdmin: Boolean,
    previewAsStudent: Boolean,
    darkTheme: Boolean,
    tasksState: UiState<List<StudyTask>>,
    attemptsState: UiState<List<ExamAttempt>> = UiState.Success(emptyList()),
    leaderboardState: UiState<List<LeaderboardEntry>>,
    onToggleTheme: (Boolean) -> Unit,
    onTogglePreviewAsStudent: (Boolean) -> Unit,
    onUpdateProfile: (String, Grade, Track, String) -> Unit,
    onOpenRedeemCode: () -> Unit,
    onOpenOwnerDashboard: () -> Unit,
    onOpenParentMode: () -> Unit,
    onOpenSupport: () -> Unit,
    onAddTask: (String, String, String, TaskPriority) -> Unit,
    onToggleTask: (String, Boolean) -> Unit,
    onDeleteTask: (String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: (() -> Unit)? = null,
    localMeta: LocalAccountMeta = LocalAccountMeta(),
    onSaveMeta: (LocalAccountMeta) -> Unit = {},
    onOpenPlans: () -> Unit = onOpenRedeemCode,
    onOpenOfflineHub: () -> Unit = {},
    onLocationSaved: (StudentLocation) -> Unit = {},
    cloudSubmissions: List<com.example.data.CloudShortSubmission> = emptyList(),
    onCloudSubmitReel: ((title: String, subject: String, grade: com.example.data.GradeScope, durationSec: Int, takeaway: String, videoUrl: String, bioNote: String) -> Unit)? = null,
    onNotify: (String) -> Unit = {},
    lessonsState: UiState<List<com.example.data.Lesson>> = UiState.Success(emptyList()),
    unreadNotificationsCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onOpenTeachers: () -> Unit = {},
    acceptedFriends: List<Pair<String, String>> = emptyList(),
    blockedUsers: List<com.example.data.BlockedUser> = emptyList(),
    onRemoveFriend: (String) -> Unit = {},
    onBlockUser: (String, String) -> Unit = { _, _ -> },
    onUnblockUser: (String) -> Unit = {},
    onOpenDirectChatWithFriend: (String, String) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showAddTask by remember { mutableStateOf(false) }
    var showVerificationDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showFriendsDialog by remember { mutableStateOf(false) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    var showCreatorSheet by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    val hasPro = profile?.hasProAccess == true
    val accountIdForCreator = profile?.userId?.ifBlank { localMeta.username } ?: localMeta.username
    val allLessons = (lessonsState as? UiState.Success)?.data.orEmpty()
    val watchedIds = remember(accountIdForCreator, allLessons.size) {
        com.example.data.WatchAndDownloadStore.getWatchedLessonIds(context, accountIdForCreator)
    }
    val followedCount = remember(accountIdForCreator) {
        com.example.data.TeachersStore.getFollowedTeachers(context, accountIdForCreator).size
    }
    val dateFmt = remember { java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.forLanguageTag("ar")) }
    val joinedLabel = remember(profile?.createdAt) {
        profile?.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "غير مسجل"
    }
    val expiryLabel = remember(profile?.subscriptionExpiresAt) {
        profile?.subscriptionExpiresAt?.toDate()?.let { dateFmt.format(it) }
    }

    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val attempts = (attemptsState as? UiState.Success)?.data.orEmpty()
    val levelInfo = remember(profile?.xp) { computeStudentLevel(profile?.xp ?: 0L) }
    val achievements = remember(profile, attempts, tasks) {
        computeAchievements(profile, attempts, tasks)
    }
    val unlockedCount = achievements.count { it.unlocked }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
            listOf("حسابي", "خطة المذاكرة", "المتصدرون").forEachIndexed { idx, label ->
                Tab(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    text = { Text(label, maxLines = 1, fontWeight = if (tab == idx) FontWeight.Bold else FontWeight.Normal) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }

        when (tab) {
            0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Upgraded Profile Hero with Royal Blue + Curved Gold Arch (matches Screenshot #1)
                    item {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                width = if (hasPro) 2.dp else 1.2.dp,
                                color = if (hasPro) QimmaGold else QimmaPrimary.copy(0.32f),
                            ),
                            shadowElevation = if (hasPro) 10.dp else 4.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(148.dp),
                                ) {
                                    // Deep Royal Blue sky backdrop + smooth curved arch & gold ribbon
                                    val archFillColor = MaterialTheme.colorScheme.surfaceContainer
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val w = size.width
                                        val h = size.height
                                        drawRect(
                                            brush = Brush.verticalGradient(
                                                if (hasPro) listOf(Color(0xFF0A2463), QimmaPrimaryDeep, NavyDeep)
                                                else listOf(QimmaPrimary, QimmaPrimaryDeep, NavyDeep)
                                            ),
                                            size = size,
                                        )
                                        // Lower curved mask matching card surface
                                        val archPath = Path().apply {
                                            moveTo(0f, h * 0.78f)
                                            quadraticTo(w * 0.5f, h * 0.42f, w, h * 0.78f)
                                            lineTo(w, h)
                                            lineTo(0f, h)
                                            close()
                                        }
                                        // Gold ribbon along the curve
                                        val goldLine = Path().apply {
                                            moveTo(0f, h * 0.78f)
                                            quadraticTo(w * 0.5f, h * 0.42f, w, h * 0.78f)
                                        }
                                        drawPath(
                                            path = archPath,
                                            color = archFillColor,
                                        )
                                        drawPath(
                                            path = goldLine,
                                            color = QimmaGold,
                                            style = Stroke(width = 5.dp.toPx()),
                                        )
                                    }

                                    // Header title row
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "حسابي الشخصي",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                        )
                                        if (isAdmin) {
                                            AlQimmaBadge(text = "المالك", containerColor = QimmaGold, contentColor = NavyDeep)
                                        } else {
                                            AlQimmaBadge(
                                                text = levelInfo.titleAr,
                                                containerColor = Color.White.copy(0.2f),
                                                contentColor = Color.White,
                                            )
                                        }
                                    }

                                    // Centered Avatar / XP Ring riding the golden curve
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainer)
                                            .padding(4.dp),
                                    ) {
                                        AlQimmaXpRing(
                                            level = levelInfo.level,
                                            progress = levelInfo.progress,
                                            ringSize = 78.dp,
                                        )
                                    }
                                }

                                // Centered Identity & Golden VIP Pill
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text(
                                        text = profile?.displayName?.ifBlank { "طالب القمة" } ?: "طالب القمة",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    VerifiedHandleBadge(
                                        username = localMeta.username.ifBlank { if (isAdmin) OWNER_USERNAME else "student" },
                                        verified = isAdmin || localMeta.verificationStatus == VerificationStatus.VERIFIED,
                                    )
                                    Text(
                                        text = "${profile?.gradeEnum?.labelAr ?: ""} • ${profile?.trackEnum?.labelAr ?: ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    // Golden VIP Crown Pill
                                    Surface(
                                        shape = RoundedCornerShape(100.dp),
                                        color = if (hasPro) QimmaGold else QimmaPrimary.copy(alpha = 0.14f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (hasPro) QimmaGold else QimmaPrimary.copy(alpha = 0.4f),
                                        ),
                                        shadowElevation = if (hasPro) 4.dp else 0.dp,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.WorkspacePremium,
                                                contentDescription = null,
                                                tint = if (hasPro) NavyDeep else accentTextColor(),
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = if (hasPro) "مشترك مميز" else (profile?.planEnum?.labelAr ?: "عضو القمة"),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (hasPro) NavyDeep else accentTextColor(),
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = { showEditProfile = true },
                                            border = BorderStroke(1.dp, QimmaPrimary.copy(0.55f)),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp),
                                        ) {
                                            Text("تعديل البيانات", color = accentTextColor(), fontWeight = FontWeight.Bold)
                                        }
                                        AlQimmaGradientButton(
                                            text = "تفعيل كود",
                                            icon = Icons.Rounded.Key,
                                            goldAccent = true,
                                            onClick = onOpenRedeemCode,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("account_redeem_button"),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Real Student Center Telemetry Card (NO fake progress)
                    item {
                        val scopeLessons = remember(allLessons, profile?.grade, profile?.track, localMeta.system, localMeta.baccalaureateTrack, localMeta.selectedBacElective) {
                            val g = profile?.gradeEnum
                            val t = profile?.trackEnum
                            if (g == null || t == null) allLessons
                            else allLessons.filter {
                                com.example.data.CurriculumFilter.matchesLesson(it, localMeta.system, g, t, localMeta.baccalaureateTrack, localMeta.selectedBacElective)
                            }
                        }
                        val doneInScope = scopeLessons.count { it.id in watchedIds }
                        val remaining = (scopeLessons.size - doneInScope).coerceAtLeast(0)
                        val offlineLabel = remember { OfflineMediaManager.totalOfflineStorageLabel(context) }

                        AlQimmaCard(borderColor = QimmaPrimary.copy(alpha = 0.35f)) {
                            AlQimmaSectionHeader(
                                title = "مركز الطالب وإحصائياتي",
                                subtitle = "تاريخ التسجيل: $joinedLabel" + (if (expiryLabel != null) " • انتهاء الاشتراك: $expiryLabel" else ""),
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                ProfileMetricBox("مكتملة", "$doneInScope", AccentEmerald, Modifier.weight(1f))
                                ProfileMetricBox("متبقية", "$remaining", QimmaElectric, Modifier.weight(1f))
                                ProfileMetricBox("امتحانات", "${attempts.size}", QimmaGold, Modifier.weight(1f))
                                ProfileMetricBox("متابَعون", "$followedCount", QimmaPrimary, Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "مساحة المحفوظات أوفلاين: $offlineLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (attempts.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Text("آخر الأنشطة التعليمية", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                attempts.take(3).forEach { att ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "اختبار: ${att.examTitle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "${att.percent}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (att.passed) AccentEmerald else QimmaGold,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Dynamic Achievements Showcase
                    item {
                        AlQimmaSectionHeader(
                            title = "أوسمة القمة ($unlockedCount/${achievements.size})",
                            subtitle = "تُفتح تلقائياً مع تقدمك في الدروس والامتحانات",
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            achievements.chunked(3).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowItems.forEach { badge ->
                                        AchievementTile(badge = badge, modifier = Modifier.weight(1f))
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // Subject Mastery Breakdown (real exam attempts grouped by subject)
                    if (attempts.isNotEmpty()) {
                        item {
                            val masteryBySubject = remember(attempts) {
                                attempts.groupBy { it.subject.ifBlank { "مادة أخرى" } }
                                    .map { (subj, list) ->
                                        Triple(subj, list.map { it.percent }.average().toInt(), list.size)
                                    }
                                    .sortedByDescending { it.second }
                            }
                            AlQimmaCard(borderColor = QimmaElectric.copy(alpha = 0.35f)) {
                                AlQimmaSectionHeader(
                                    title = "تحليل مستواك في المواد",
                                    subtitle = "مبني على نتائجك الحقيقية في ${attempts.size} اختبار",
                                )
                                Spacer(Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    masteryBySubject.forEach { (subj, avg, count) ->
                                        val barColor = when {
                                            avg >= 80 -> AccentEmerald
                                            avg >= 60 -> QimmaGold
                                            else -> QimmaPrimary
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    "$subj ($count)",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Text(
                                                    "$avg%",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = barColor,
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { (avg / 100f).coerceIn(0f, 1f) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(7.dp)
                                                    .clip(RoundedCornerShape(100.dp)),
                                                color = barColor,
                                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isAdmin) {
                        item {
                            AlQimmaCard(
                                borderColor = QimmaGold.copy(0.55f),
                                onClick = onOpenOwnerDashboard,
                                modifier = Modifier.testTag("account_owner_dashboard_card"),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(28.dp))
                                        Column {
                                            Text("لوحة تحكم المالك", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text("مولد أكواد الاشتراكات، الدروس، الامتحانات، المجموعات والطلاب", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    AlQimmaBadge(text = "فتح", containerColor = QimmaGold, contentColor = NavyDeep)
                                }
                            }
                        }
                        item {
                            AlQimmaCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("معاينة التطبيق كطالب", style = MaterialTheme.typography.titleSmall)
                                        Text("إخفاء أزرار المالك مؤقتاً لتجربة واجهة الطالب", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = previewAsStudent, onCheckedChange = onTogglePreviewAsStudent)
                                }
                            }
                        }
                    }

                    item {
                        val offlineSize = remember { OfflineMediaManager.totalOfflineStorageLabel(context) }
                        val dataSaverOn = remember { OfflineMediaManager.isDataSaverEnabled(context) }
                        val isVerified = isAdmin || localMeta.verificationStatus == VerificationStatus.VERIFIED
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Dark mode toggle row inside unified card
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 58.dp)
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(QimmaPrimary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            if (darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                            contentDescription = null,
                                            tint = accentTextColor(),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Text(
                                        text = if (darkTheme) "الوضع الداكن" else "الوضع الفاتح",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Switch(checked = darkTheme, onCheckedChange = onToggleTheme)
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                AccountMenuRow(
                                    icon = Icons.Rounded.MovieCreation,
                                    iconTint = QimmaGold,
                                    title = "كن صانع محتوى في القمة",
                                    subtitle = "ارفع ريلز تعليمية باسمك واحصل على شارة التوثيق",
                                    badge = "ارفع ريل",
                                    badgeColor = QimmaGold,
                                    onClick = { showCreatorSheet = true },
                                    testTag = "account_creator_program_card",
                                )
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                AccountMenuRow(
                                    icon = Icons.Rounded.CloudOff,
                                    iconTint = AccentEmerald,
                                    title = "المحفوظات أوفلاين وتوفير الباقة",
                                    subtitle = "المساحة: $offlineSize • توفير الباقة: ${if (dataSaverOn) "مفعّل" else "إيقاف"}",
                                    badge = "إدارة",
                                    badgeColor = AccentEmerald,
                                    onClick = onOpenOfflineHub,
                                    testTag = "account_offline_hub_card",
                                )
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                AccountMenuRow(
                                    icon = Icons.AutoMirrored.Rounded.Send,
                                    iconTint = QimmaGold,
                                    title = "الاشتراكات والأكواد",
                                    subtitle = "استعرض باقات القمة VIP وتواصل للتفعيل الفوري",
                                    badge = "الخطط",
                                    badgeColor = QimmaGold,
                                    onClick = onOpenPlans,
                                    testTag = "account_plans_card",
                                )
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                AccountMenuRow(
                                    icon = Icons.Rounded.Verified,
                                    iconTint = if (isVerified) QimmaGold else accentTextColor(),
                                    title = "توثيق الحساب (@username)",
                                    subtitle = if (isVerified) "حسابك موثّق بالشارة الذهبية" else "اطلب توثيق اسم المستخدم الخاص بك",
                                    badge = if (isVerified) "موثّق" else localMeta.verificationStatus.labelAr,
                                    badgeColor = if (isVerified) QimmaGold else accentTextColor(),
                                    onClick = { showVerificationDialog = true },
                                    testTag = "account_verification_card",
                                )
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                AccountMenuRow(
                                    icon = Icons.Rounded.FamilyRestroom,
                                    iconTint = QimmaGold,
                                    title = "وضع ولي الأمر ومشاركة التقرير",
                                    subtitle = "ملخص مستوى الطالب ودرجات الامتحانات والمهام",
                                    onClick = onOpenParentMode,
                                )
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                AccountMenuRow(
                                    icon = Icons.Rounded.Notifications,
                                    iconTint = QimmaGold,
                                    title = "الإشعارات والتنبيهات",
                                    subtitle = "المحاضرات، الملفات، الامتحانات، وردود الإدارة",
                                    badge = if (unreadNotificationsCount > 0) "$unreadNotificationsCount جديد" else null,
                                    badgeColor = QimmaGold,
                                    onClick = onOpenNotifications,
                                    testTag = "account_notifications_card",
                                )
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                AccountMenuRow(
                                    icon = Icons.Rounded.School,
                                    iconTint = QimmaElectric,
                                    title = "المدرسون والمتابعة",
                                    subtitle = "تصفّح مدرّسي صفك (${followedCount} متابَع)",
                                    onClick = onOpenTeachers,
                                    testTag = "account_teachers_card",
                                )
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                AccountMenuRow(
                                    icon = Icons.Rounded.People,
                                    iconTint = AccentEmerald,
                                    title = "إدارة الأصدقاء",
                                    subtitle = if (acceptedFriends.isEmpty()) "لا يوجد أصدقاء مضافون بعد" else "${acceptedFriends.size} صديق • مراسلة أو حذف أو حظر",
                                    badge = if (acceptedFriends.isNotEmpty()) "${acceptedFriends.size}" else null,
                                    badgeColor = AccentEmerald,
                                    onClick = { showFriendsDialog = true },
                                    testTag = "account_friends_card",
                                )
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                AccountMenuRow(
                                    icon = Icons.Rounded.Block,
                                    iconTint = StatusDangerDark,
                                    title = "المستخدمون المحظورون",
                                    subtitle = if (blockedUsers.isEmpty()) "لا توجد حسابات محظورة" else "${blockedUsers.size} محظور • اضغط لإلغاء الحظر",
                                    onClick = { showBlockedDialog = true },
                                    testTag = "account_blocked_card",
                                )
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                AccountMenuRow(
                                    icon = Icons.Rounded.Security,
                                    iconTint = AccentEmerald,
                                    title = "الخصوصية والأمان وكلمة المرور",
                                    subtitle = "إدارة أمان حساب Google وربط الصف والمسار",
                                    onClick = { showPrivacyDialog = true },
                                    testTag = "account_privacy_card",
                                )
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                AccountMenuRow(
                                    icon = Icons.Rounded.SupportAgent,
                                    iconTint = accentTextColor(),
                                    title = "الدعم والمساعدة • اسأل المعلم",
                                    subtitle = "أرسل سؤالك أو افتح تذكرة دعم وتابع الرد فوراً",
                                    onClick = onOpenSupport,
                                )
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = { showSignOutConfirm = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StatusDangerDark,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("تسجيل الخروج", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    if (onDeleteAccount != null) {
                        item {
                            TextButton(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("delete_account_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "حذف الحساب وبياناته نهائياً",
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                val doneCount = tasks.count { it.completed }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (tasks.isNotEmpty()) {
                        item {
                            AlQimmaCard(borderColor = AccentEmerald.copy(0.4f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("نسبة إنجاز خطتك", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    AlQimmaBadge(
                                        text = "$doneCount / ${tasks.size}",
                                        containerColor = AccentEmerald.copy(0.18f),
                                        contentColor = AccentEmerald,
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { doneCount.toFloat() / tasks.size.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(100.dp)),
                                    color = AccentEmerald,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                )
                            }
                        }
                    }
                    item {
                        AlQimmaGradientButton(
                            text = "إضافة مهمة مذاكرة جديدة",
                            icon = Icons.Rounded.Add,
                            onClick = { showAddTask = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (tasks.isEmpty()) {
                        item {
                            AlQimmaEmptyState(
                                title = "خطتك فاضية حالياً",
                                message = "نظّم يومك وأضف الدروس والمراجعات اللي ناوي تخلصها.",
                            )
                        }
                    } else {
                        items(tasks, key = { it.id }) { task ->
                            AlQimmaCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    IconButton(onClick = { onToggleTask(task.id, !task.completed) }) {
                                        Icon(
                                            imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = "تبديل الحالة",
                                            tint = if (task.completed) StatusSuccessDark else accentTextColor(),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${task.subject} • ${task.dueLabel} • أولوية ${task.priorityEnum.labelAr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { onDeleteTask(task.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف المهمة", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                val leaders = (leaderboardState as? UiState.Success)?.data.orEmpty()
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (leaders.isEmpty()) {
                        item {
                            AlQimmaEmptyState(
                                title = "دوري المتفوقين",
                                message = "أكمل دروسك وحل الامتحانات لتتصدر قائمة أبطال القمة!",
                                icon = Icons.Rounded.EmojiEvents,
                            )
                        }
                    } else {
                        if (leaders.size >= 2) {
                            item {
                                PodiumCard(
                                    entries = leaders.take(3).map { Triple(it.displayName, "${it.xp} XP", "${it.streakDays} يوم") },
                                )
                            }
                        }
                        itemsIndexed(leaders, key = { _, item -> item.id }) { idx, entry ->
                            val medalColor = when (idx) {
                                0 -> QimmaGold
                                1 -> AccentSilver
                                2 -> AccentBronze
                                else -> QimmaElectric
                            }
                            AlQimmaCard(borderColor = if (idx < 3) medalColor.copy(0.45f) else MaterialTheme.colorScheme.outlineVariant) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(medalColor.copy(0.18f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("${idx + 1}", style = MaterialTheme.typography.titleMedium, color = medalColor, fontWeight = FontWeight.Bold)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${Grade.safeParse(entry.grade).labelAr} • ${Track.safeParse(entry.track).labelAr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    AlQimmaBadge(
                                        text = "${entry.xp} XP",
                                        containerColor = QimmaGold.copy(0.18f),
                                        contentColor = QimmaGold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditProfile && profile != null) {
        EditProfileDialog(
            profile = profile,
            onDismiss = { showEditProfile = false },
            onSave = { name, grade, track, school, loc ->
                onUpdateProfile(name, grade, track, school)
                onLocationSaved(loc)
                showEditProfile = false
            },
        )
    }

    if (showAddTask) {
        AddStudyTaskDialog(
            onDismiss = { showAddTask = false },
            onAdd = { title, subj, due, priority ->
                onAddTask(title, subj, due, priority)
                showAddTask = false
            },
        )
    }

    if (showVerificationDialog) {
        val currentStatus = if (isAdmin) VerificationStatus.VERIFIED else localMeta.verificationStatus
        val currentHandle = localMeta.username.ifBlank { if (isAdmin) OWNER_USERNAME else "student" }
        AccountVerificationDialog(
            currentStatus = currentStatus,
            username = currentHandle,
            displayName = profile?.displayName?.ifBlank { "طالب القمة" } ?: "طالب القمة",
            gradeLabel = "${profile?.gradeEnum?.labelAr ?: ""} • ${profile?.trackEnum?.labelAr ?: ""}",
            onSubmit = { handle, note ->
                onSaveMeta(
                    localMeta.copy(
                        username = handle,
                        verificationStatus = if (isAdmin) VerificationStatus.VERIFIED else VerificationStatus.PENDING,
                        verificationNote = note,
                    )
                )
            },
            onDismiss = { showVerificationDialog = false },
        )
    }

    if (showDeleteConfirm && onDeleteAccount != null) {
        DeleteAccountConfirmDialog(
            onConfirm = {
                showDeleteConfirm = false
                onDeleteAccount()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }

    if (showCreatorSheet) {
        CreatorSubmissionSheet(
            creatorId = accountIdForCreator,
            creatorName = profile?.displayName?.ifBlank { "طالب القمة" } ?: "طالب القمة",
            creatorUsername = localMeta.username.ifBlank { if (isAdmin) OWNER_USERNAME else "student" },
            cloudSubmissions = cloudSubmissions,
            onCloudSubmit = onCloudSubmitReel,
            onDismiss = { showCreatorSheet = false },
            onSubmitted = { msg -> onNotify(msg) },
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("الخصوصية والأمان") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "• تسجيل الدخول محمي عبر Google Sign-In، ويمكنك إدارة كلمة المرور أو التحقق بخطوتين مباشرة من إعدادات حساب Google الخاص بك.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "• بياناتك الدراسية ونتائجك ومهامك معزولة بالكامل لحسابك فقط ولا يمكن لأي مستخدم آخر الاطلاع عليها.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "• الصف والمسار يربطان المحتوى والمذكرات والامتحانات بحسابك بدقة لمنع اختلاط المواد.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("حسناً") }
            },
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = StatusDangerDark) },
            title = { Text("تأكيد تسجيل الخروج") },
            text = { Text("هل تريد تسجيل الخروج من حسابك؟ ستبقى جميع بياناتك ونتائجك محفوظة بأمان على السحابة عند العودة.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = StatusDangerDark),
                    modifier = Modifier.testTag("confirm_sign_out_button"),
                ) { Text("تسجيل الخروج", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("إلغاء") }
            },
        )
    }

    if (showFriendsDialog) {
        AlertDialog(
            onDismissRequest = { showFriendsDialog = false },
            title = { Text("إدارة الأصدقاء (${acceptedFriends.size})") },
            text = {
                if (acceptedFriends.isEmpty()) {
                    Text(
                        "لا يوجد أصدقاء مضافون حالياً. يمكنك البحث عن زملائك وإرسال طلب صداقة من قسم المجتمعات ← الأصدقاء والخاص.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        acceptedFriends.forEach { (friendUid, friendName) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = friendName.ifBlank { "طالب القمة" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = {
                                            showFriendsDialog = false
                                            onOpenDirectChatWithFriend(friendUid, friendName)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) { Text("مراسلة") }
                                    IconButton(
                                        onClick = { onRemoveFriend(friendUid) },
                                    ) {
                                        Icon(Icons.Rounded.PersonRemove, contentDescription = "حذف الصديق", tint = StatusDangerDark)
                                    }
                                    IconButton(
                                        onClick = { onBlockUser(friendUid, friendName) },
                                    ) {
                                        Icon(Icons.Rounded.Block, contentDescription = "حظر المستخدم", tint = StatusDangerDark)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFriendsDialog = false }) { Text("إغلاق") }
            },
        )
    }

    if (showBlockedDialog) {
        AlertDialog(
            onDismissRequest = { showBlockedDialog = false },
            title = { Text("المستخدمون المحظورون (${blockedUsers.size})") },
            text = {
                if (blockedUsers.isEmpty()) {
                    Text(
                        "لا يوجد مستخدمون محظورون حالياً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        blockedUsers.forEach { bu ->
                            val targetUid = bu.blockedUid.ifBlank { bu.id }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = bu.blockedName.ifBlank { targetUid },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = { onUnblockUser(targetUid) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) { Text("إلغاء الحظر", color = AccentEmerald) }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBlockedDialog = false }) { Text("إغلاق") }
            },
        )
    }
}

@Composable
private fun ProfileMetricBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = accent, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun AccountMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    badge: String? = null,
    badgeColor: Color = QimmaGold,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    val mod = Modifier
        .fillMaxWidth()
        .heightIn(min = 62.dp)
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 10.dp)
    Row(
        modifier = if (testTag != null) mod.testTag(testTag) else mod,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (badge != null) {
            AlQimmaBadge(
                text = badge,
                containerColor = badgeColor.copy(alpha = 0.18f),
                contentColor = badgeColor,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun AchievementTile(badge: StudentAchievement, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.alpha(if (badge.unlocked) 1f else 0.6f),
        shape = RoundedCornerShape(16.dp),
        color = if (badge.unlocked) badge.accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (badge.unlocked) badge.accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(badge.accent.copy(alpha = if (badge.unlocked) 0.24f else 0.1f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (badge.unlocked) badge.icon else Icons.Rounded.Lock,
                    contentDescription = badge.title,
                    tint = if (badge.unlocked) badge.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = badge.title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = badge.progressText,
                style = MaterialTheme.typography.labelSmall,
                color = if (badge.unlocked) badge.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DeleteAccountConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تأكيد حذف الحساب", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.ExtraBold) },
        text = {
            Text(
                "سيتم حذف حسابك وكل مهامك وسجل امتحاناتك نهائياً من هذا الجهاز ولا يمكن التراجع. أما تسجيل الخروج العادي فيحفظ كل بياناتك لتعود لها بكلمة سرك لاحقاً.",
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            OutlinedButton(
                onClick = onConfirm,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_delete_account_button"),
            ) {
                Text("حذف نهائي", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}

@Composable
fun RedeemCodeDialog(
    onDismiss: () -> Unit,
    onRedeem: (String) -> Unit,
) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تفعيل كود الاشتراك") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "أدخل كود الاشتراك الذي حصلت عليه من إدارة منصة القمة أو الأدمن:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase() },
                    placeholder = { Text("QM-XXXX-XXXX") },
                    textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("redeem_code_input"),
                    shape = RoundedCornerShape(12.dp),
                )
            }
        },
        confirmButton = {
            AlQimmaGradientButton(
                text = "تفعيل الآن",
                goldAccent = true,
                enabled = code.trim().length >= 4,
                onClick = {
                    onRedeem(code.trim())
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_redeem_button"),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (String, Grade, Track, String, StudentLocation) -> Unit,
) {
    val context = LocalContext.current
    val ownerKey = profile.userId.ifBlank { profile.id }.ifBlank { "default" }
    var name by remember { mutableStateOf(profile.displayName) }
    var location by remember(ownerKey) { mutableStateOf(EgyptLocations.loadLocation(context, ownerKey)) }
    var grade by remember { mutableStateOf(profile.gradeEnum) }
    var track by remember { mutableStateOf(profile.trackEnum) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل بيانات الطالب") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("الصف الدراسي", style = MaterialTheme.typography.labelMedium)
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
                Text("الشعبة", style = MaterialTheme.typography.labelMedium)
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
                EgyptLocationPicker(
                    location = location,
                    onLocationChange = { location = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val savedSchool = location.toSchoolStorageString().ifBlank { profile.school }
                    if (location.governorate.isNotBlank() || location.schoolName.isNotBlank()) {
                        EgyptLocations.saveLocation(context, ownerKey, location)
                    }
                    onSave(name, grade, track, savedSchool, location)
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        },
    )
}

@Composable
private fun AddStudyTaskDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, TaskPriority) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(EGYPTIAN_SUBJECTS.first()) }
    var due by remember { mutableStateOf("اليوم 8:00 م") }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("مهمة مذاكرة جديدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان المهمة") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("الموعد") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EGYPTIAN_SUBJECTS.take(6)) { s ->
                        FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.labelAr) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = { onAdd(title, subject, due, priority) },
            ) { Text("إضافة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}
