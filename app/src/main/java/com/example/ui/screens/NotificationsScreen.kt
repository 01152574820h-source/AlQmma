package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AlQimmaNotificationHelper
import com.example.data.AppNotificationCategory
import com.example.data.AppNotificationItem
import com.example.data.NotificationPreferences
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaEmptyState
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.QimmaPrimaryDeep
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationsScreen(
    items: List<AppNotificationItem>,
    preferences: NotificationPreferences,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDismiss: (String) -> Unit,
    onSavePreferences: (NotificationPreferences) -> Unit,
    onOpenLessonId: (String) -> Unit,
    onOpenExamId: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenFriends: () -> Unit = {},
    onOpenDirectChatId: (String) -> Unit = {},
    onOpenCommunityId: (String) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var hasOsPermission by remember {
        mutableStateOf(AlQimmaNotificationHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasOsPermission = granted || AlQimmaNotificationHelper.hasNotificationPermission(context)
        if (hasOsPermission) {
            AlQimmaNotificationHelper.ensureChannels(context)
        }
    }
    var selectedCategory by remember { mutableStateOf<AppNotificationCategory?>(null) }
    var showPrefs by remember { mutableStateOf(false) }

    val filtered = remember(items, selectedCategory) {
        if (selectedCategory == null) items else items.filter { it.category == selectedCategory }
    }
    val unreadCount = remember(items) { items.count { !it.isRead } }
    val dateFmt = remember { SimpleDateFormat("dd MMM • HH:mm", Locale.forLanguageTag("ar")) }

    Column(modifier = Modifier.fillMaxSize()) {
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            tint = Color.White,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                "الإشعارات",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                            if (unreadCount > 0) {
                                AlQimmaBadge(
                                    text = "$unreadCount جديد",
                                    containerColor = QimmaGold,
                                    contentColor = NavyDeep,
                                )
                            }
                        }
                        Text(
                            text = "تنبيهات المحاضرات، الملفات، الامتحانات، وردود الإدارة",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onMarkAllRead,
                        enabled = unreadCount > 0,
                        modifier = Modifier.testTag("notifications_mark_all_read"),
                    ) {
                        Icon(
                            Icons.Rounded.DoneAll,
                            contentDescription = "تحديد الكل كمقروء",
                            tint = if (unreadCount > 0) QimmaGold else Color.White.copy(alpha = 0.35f),
                        )
                    }
                    IconButton(
                        onClick = { showPrefs = true },
                        modifier = Modifier.testTag("notifications_prefs_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "إعدادات الإشعارات",
                            tint = Color.White,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(QimmaGold.copy(alpha = 0.32f)),
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                val selected = selectedCategory == null
                Surface(
                    onClick = { selectedCategory = null },
                    shape = RoundedCornerShape(100.dp),
                    color = if (selected) QimmaPrimary else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (selected) QimmaGold.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "الكل (${items.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            items(AppNotificationCategory.entries) { cat ->
                val count = items.count { it.category == cat }
                val selected = selectedCategory == cat
                Surface(
                    onClick = { selectedCategory = cat },
                    shape = RoundedCornerShape(100.dp),
                    color = if (selected) QimmaPrimary else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (selected) QimmaGold.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (count > 0) "${cat.labelAr} ($count)" else cat.labelAr,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        if (!hasOsPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = QimmaGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = QimmaGold,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "إشعارات الهاتف متوقفة",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "فعّل الإذن لتصلك الرسائل وطلبات الصداقة ومنشورات القنوات فوراً.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(
                        onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("enable_device_notifications_button"),
                    ) {
                        Text("تفعيل", fontWeight = FontWeight.ExtraBold, color = QimmaGold)
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                AlQimmaEmptyState(
                    title = "لا توجد إشعارات حالياً",
                    message = "كل تنبيهات المحاضرات والامتحانات والملفات الجديدة ستظهر هنا فور إضافتها.",
                    icon = Icons.Rounded.NotificationsNone,
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { item ->
                    val (icon, tint) = when (item.category) {
                        AppNotificationCategory.LECTURE -> Icons.Rounded.PlayCircle to QimmaElectric
                        AppNotificationCategory.PDF -> Icons.Rounded.PictureAsPdf to QimmaGold
                        AppNotificationCategory.EXAM -> Icons.Rounded.Quiz to AccentCyan
                        AppNotificationCategory.ADMIN -> Icons.Rounded.Campaign to AccentRose
                        AppNotificationCategory.APP_UPDATE -> Icons.Rounded.SystemUpdate to AccentEmerald
                        AppNotificationCategory.STUDY_REMINDER -> Icons.Rounded.Schedule to QimmaPrimary
                        AppNotificationCategory.FRIENDS -> Icons.Rounded.PersonAdd to QimmaGold
                        AppNotificationCategory.DIRECT_MESSAGE -> Icons.AutoMirrored.Rounded.Chat to AccentEmerald
                        AppNotificationCategory.COMMUNITY -> Icons.Rounded.Campaign to QimmaGold
                    }

                    Surface(
                        onClick = {
                            onMarkRead(item.id)
                            when {
                                item.targetDirectChatId != null -> onOpenDirectChatId(item.targetDirectChatId)
                                item.targetCommunityId != null -> onOpenCommunityId(item.targetCommunityId)
                                item.targetFriendsTab -> onOpenFriends()
                                item.targetLessonId != null -> onOpenLessonId(item.targetLessonId)
                                item.targetExamId != null -> onOpenExamId(item.targetExamId)
                                item.targetLibraryId != null -> onOpenLibrary()
                            }
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = if (item.isRead) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            width = if (item.isRead) 1.dp else 1.5.dp,
                            color = if (item.isRead) MaterialTheme.colorScheme.outlineVariant.copy(0.55f) else tint.copy(0.68f),
                        ),
                        tonalElevation = if (item.isRead) 0.dp else 3.dp,
                        modifier = Modifier.fillMaxWidth().testTag("notification_card_${item.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (!item.isRead) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(tint),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tint.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (!item.isRead) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(tint),
                                        )
                                    }
                                    AlQimmaBadge(
                                        text = item.category.labelAr,
                                        containerColor = tint.copy(0.16f),
                                        contentColor = tint,
                                    )
                                    if (item.timestampMs > 0L) {
                                        Text(
                                            text = dateFmt.format(Date(item.timestampMs)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (item.isRead) FontWeight.SemiBold else FontWeight.ExtraBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { onDismiss(item.id) },
                                modifier = Modifier.testTag("dismiss_notification_${item.id}"),
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف الإشعار",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPrefs) {
        var draft by remember(preferences) { mutableStateOf(preferences) }
        AlertDialog(
            onDismissRequest = { showPrefs = false },
            title = { Text("التحكم في أنواع الإشعارات") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NotificationPrefRow("تنبيهات على الهاتف (إشعارات النظام)", draft.deviceAlertsEnabled) { enabled ->
                        draft = draft.copy(deviceAlertsEnabled = enabled)
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasOsPermission) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    NotificationPrefRow("الرسائل الخاصة من الأصدقاء", draft.directMessagesEnabled) {
                        draft = draft.copy(directMessagesEnabled = it)
                    }
                    NotificationPrefRow("طلبات الصداقة وقبولها", draft.friendsEnabled) {
                        draft = draft.copy(friendsEnabled = it)
                    }
                    NotificationPrefRow("منشورات القنوات والمجموعات المثبتة", draft.communityPostsEnabled) {
                        draft = draft.copy(communityPostsEnabled = it)
                    }
                    NotificationPrefRow("إشعارات المحاضرات الجديدة", draft.lecturesEnabled) {
                        draft = draft.copy(lecturesEnabled = it)
                    }
                    NotificationPrefRow("إشعارات المذكرات والملفات", draft.pdfsEnabled) {
                        draft = draft.copy(pdfsEnabled = it)
                    }
                    NotificationPrefRow("إشعارات الامتحانات المتاحة", draft.examsEnabled) {
                        draft = draft.copy(examsEnabled = it)
                    }
                    NotificationPrefRow("إعلانات الإدارة وردود الدعم", draft.adminEnabled) {
                        draft = draft.copy(adminEnabled = it)
                    }
                    NotificationPrefRow("تحديثات التطبيق", draft.appUpdatesEnabled) {
                        draft = draft.copy(appUpdatesEnabled = it)
                    }
                    NotificationPrefRow("تذكيرات الدراسة الاختيارية", draft.studyRemindersEnabled) {
                        draft = draft.copy(studyRemindersEnabled = it)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSavePreferences(draft)
                        showPrefs = false
                    },
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showPrefs = false }) { Text("إلغاء") }
            },
        )
    }
}

@Composable
private fun NotificationPrefRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
