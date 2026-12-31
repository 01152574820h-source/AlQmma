package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.DirectChat
import com.example.data.DirectMessage
import com.example.data.FriendRequest
import com.example.data.Grade
import com.example.data.LeaderboardEntry
import com.example.data.canonicalPairId
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaEmptyState
import com.example.ui.components.AlQimmaErrorState
import com.example.ui.components.AlQimmaLoadingBox
import com.example.ui.components.accentTextColor
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.StatusDangerDark
import com.example.ui.theme.StatusSuccessDark
import com.example.ui.theme.StatusWarningDark
import java.text.SimpleDateFormat
import java.util.Locale

private enum class FriendDirectoryStatus {
    NONE,
    PENDING_OUT,
    PENDING_IN,
    ACCEPTED,
}

@Composable
fun FriendsChatContent(
    currentUid: String,
    searchQuery: String,
    isGuestMode: Boolean,
    isOnline: Boolean,
    onRequireOnline: () -> Unit,
    onRequireSignIn: (() -> Unit)?,
    leaderboardEntries: List<LeaderboardEntry>,
    incomingRequests: List<FriendRequest>,
    outgoingRequests: List<FriendRequest>,
    directChats: List<DirectChat>,
    onSendFriendRequest: (toUid: String, toName: String) -> Unit,
    onRespondFriendRequest: (FriendRequest, Boolean) -> Unit,
    onOpenDirectChat: (otherUid: String, otherName: String) -> Unit,
    onSelectExistingChat: (DirectChat) -> Unit,
) {
    if (isGuestMode || currentUid.isBlank()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AlQimmaEmptyState(
                    title = "المراسلة الخاصة للأعضاء فقط",
                    message = "سجّل الدخول بحساب Google لإرسال طلبات صداقة وفتح محادثات خاصة آمنة مع زملائك.",
                    icon = Icons.Rounded.Lock,
                )
                if (onRequireSignIn != null) {
                    Button(
                        onClick = onRequireSignIn,
                        colors = ButtonDefaults.buttonColors(containerColor = QimmaPrimary),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("friends_signin_button"),
                    ) {
                        Text("تسجيل الدخول بـ Google", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    var section by remember { mutableIntStateOf(0) }
    val pendingIncoming = remember(incomingRequests) {
        incomingRequests.filter { it.status == "PENDING" }
    }
    val acceptedPairIds = remember(incomingRequests, outgoingRequests, directChats) {
        val set = mutableSetOf<String>()
        incomingRequests.filter { it.status == "ACCEPTED" }.forEach { set.add(it.id) }
        outgoingRequests.filter { it.status == "ACCEPTED" }.forEach { set.add(it.id) }
        directChats.forEach { set.add(it.id) }
        set
    }
    val pendingOutPairIds = remember(outgoingRequests) {
        outgoingRequests.filter { it.status == "PENDING" }.map { it.id }.toSet()
    }
    val pendingInByPairId = remember(pendingIncoming) {
        pendingIncoming.associateBy { it.id }
    }
    val q = searchQuery.trim()
    val directory = remember(leaderboardEntries, currentUid, q) {
        leaderboardEntries
            .filter { it.userId.isNotBlank() && it.userId != currentUid }
            .distinctBy { it.userId }
            .filter {
                q.isEmpty() || it.displayName.contains(q, ignoreCase = true) ||
                    Grade.safeParse(it.grade).labelAr.contains(q, ignoreCase = true)
            }
            .sortedByDescending { it.xp }
    }
    val filteredChats = remember(directChats, currentUid, q) {
        directChats.filter { chat ->
            if (q.isEmpty()) return@filter true
            val otherUid = chat.participantIds.firstOrNull { it != currentUid }.orEmpty()
            val otherName = chat.participantNames[otherUid].orEmpty()
            otherName.contains(q, ignoreCase = true) || chat.lastMessage.contains(q, ignoreCase = true)
        }
    }

    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (!isOnline) {
            OfflineMessagingBanner(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = section == 0,
                    onClick = { section = 0 },
                    label = { Text("المحادثات (${directChats.size})") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("friends_filter_chats"),
                )
            }
            item {
                FilterChip(
                    selected = section == 1,
                    onClick = { section = 1 },
                    label = {
                        Text(
                            if (pendingIncoming.isNotEmpty()) "طلبات واردة (${pendingIncoming.size})"
                            else "طلبات واردة",
                            fontWeight = if (pendingIncoming.isNotEmpty()) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("friends_filter_requests"),
                )
            }
            item {
                FilterChip(
                    selected = section == 2,
                    onClick = { section = 2 },
                    label = { Text("بحث وإضافة صديق") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("friends_filter_directory"),
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (section) {
                0 -> {
                    if (filteredChats.isEmpty()) {
                        item(key = "empty_direct_chats") {
                            AlQimmaEmptyState(
                                title = "لا توجد محادثات خاصة بعد",
                                message = "ابحث عن زميلك من «بحث وإضافة صديق» أو من داخل الجروبات، وبمجرد قبوله طلب الصداقة تفتح المحادثة الخاصة فوراً.",
                                icon = Icons.AutoMirrored.Rounded.Chat,
                            )
                        }
                    } else {
                        items(filteredChats, key = { it.id }) { chat ->
                            val otherUid = chat.participantIds.firstOrNull { it != currentUid }.orEmpty()
                            val otherName = chat.participantNames[otherUid]?.ifBlank { "طالب القمة" } ?: "طالب القمة"
                            val timeLabel = chat.updatedAt?.toDate()?.let { d ->
                                runCatching { timeFmt.format(d) }.getOrNull()
                            }.orEmpty()
                            AlQimmaCard(
                                onClick = { onSelectExistingChat(chat) },
                                modifier = Modifier.testTag("direct_chat_item_${chat.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(QimmaPrimary.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = otherName.firstOrNull()?.toString() ?: "ط",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = accentTextColor(),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = otherName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (timeLabel.isNotBlank()) {
                                                Text(
                                                    text = timeLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = chat.lastMessage.ifBlank { "صديق جديد — اضغط لبدء المحادثة الخاصة" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (pendingIncoming.isEmpty()) {
                        item(key = "empty_friend_requests") {
                            AlQimmaEmptyState(
                                title = "لا توجد طلبات صداقة واردة",
                                message = "عندما يرسل لك أحد زملائك طلب صداقة سيظهر هنا وفي جرس الإشعارات لتقبله أو ترفضه.",
                                icon = Icons.Rounded.People,
                            )
                        }
                    } else {
                        items(pendingIncoming, key = { it.id }) { req ->
                            AlQimmaCard(
                                borderColor = QimmaGold.copy(alpha = 0.45f),
                                modifier = Modifier.testTag("friend_request_card_${req.id}"),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(QimmaGold.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonAdd,
                                                contentDescription = null,
                                                tint = QimmaGold,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = req.fromName.ifBlank { "طالب القمة" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "يريد إضافتك كصديق لفتح محادثة خاصة",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Button(
                                            onClick = {
                                                if (!isOnline) onRequireOnline()
                                                else onRespondFriendRequest(req, true)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = StatusSuccessDark),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("accept_friend_${req.id}"),
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("قبول", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                if (!isOnline) onRequireOnline()
                                                else onRespondFriendRequest(req, false)
                                            },
                                            border = BorderStroke(1.dp, StatusDangerDark.copy(alpha = 0.5f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDangerDark),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("reject_friend_${req.id}"),
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("رفض", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item(key = "directory_privacy_hint") {
                        Surface(
                            color = QimmaPrimary.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, QimmaPrimary.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = accentTextColor(), modifier = Modifier.size(18.dp))
                                Text(
                                    text = "لا يمكن بدء محادثة خاصة مع أي طالب إلا بعد إرسال طلب صداقة وموافقته.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    if (directory.isEmpty()) {
                        item(key = "empty_directory") {
                            AlQimmaEmptyState(
                                title = "لا يوجد طلاب مطابقون",
                                message = "جرّب البحث باسم آخر أو انتظر انضمام طلاب جدد إلى لوحة الشرف.",
                                icon = Icons.Rounded.People,
                            )
                        }
                    } else {
                        items(directory, key = { it.userId }) { entry ->
                            val pairId = canonicalPairId(currentUid, entry.userId)
                            val incoming = pendingInByPairId[pairId]
                            val status = when {
                                pairId in acceptedPairIds -> FriendDirectoryStatus.ACCEPTED
                                incoming != null -> FriendDirectoryStatus.PENDING_IN
                                pairId in pendingOutPairIds -> FriendDirectoryStatus.PENDING_OUT
                                else -> FriendDirectoryStatus.NONE
                            }
                            AlQimmaCard(
                                modifier = Modifier.testTag("directory_student_${entry.userId}"),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(AccentCyan.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = entry.displayName.firstOrNull()?.toString() ?: "ط",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AccentCyan,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.displayName.ifBlank { "طالب القمة" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${Grade.safeParse(entry.grade).labelAr} • ${entry.xp} XP",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                    when (status) {
                                        FriendDirectoryStatus.ACCEPTED -> {
                                            Button(
                                                onClick = {
                                                    if (!isOnline) onRequireOnline()
                                                    else onOpenDirectChat(entry.userId, entry.displayName)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = QimmaPrimary),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("open_dm_${entry.userId}"),
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("مراسلة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        FriendDirectoryStatus.PENDING_OUT -> {
                                            AlQimmaBadge(
                                                text = "بانتظار القبول",
                                                containerColor = StatusWarningDark.copy(alpha = 0.16f),
                                                contentColor = StatusWarningDark,
                                                icon = Icons.Rounded.Schedule,
                                            )
                                        }

                                        FriendDirectoryStatus.PENDING_IN -> {
                                            Button(
                                                onClick = {
                                                    if (!isOnline) onRequireOnline()
                                                    else incoming?.let { onRespondFriendRequest(it, true) }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccessDark),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("accept_dir_${entry.userId}"),
                                            ) {
                                                Text("قبول", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        FriendDirectoryStatus.NONE -> {
                                            OutlinedButton(
                                                onClick = {
                                                    if (!isOnline) onRequireOnline()
                                                    else onSendFriendRequest(entry.userId, entry.displayName)
                                                },
                                                border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.7f)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = QimmaGold),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("send_friend_${entry.userId}"),
                                            ) {
                                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("طلب صداقة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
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
fun DirectChatThreadScreen(
    chat: DirectChat,
    currentUid: String,
    isOnline: Boolean,
    messagesState: UiState<List<DirectMessage>>,
    onRequireOnline: () -> Unit,
    onBack: () -> Unit,
    onSendMessage: (body: String, replyToSnippet: String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var text by remember(chat.id) { mutableStateOf("") }
    var replyTarget by remember(chat.id) { mutableStateOf<DirectMessage?>(null) }
    val otherUid = remember(chat, currentUid) {
        chat.participantIds.firstOrNull { it != currentUid }.orEmpty()
    }
    val otherName = remember(chat, otherUid) {
        chat.participantNames[otherUid]?.ifBlank { "طالب القمة" } ?: "طالب القمة"
    }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.US) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("dm_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(QimmaPrimary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = otherName.firstOrNull()?.toString() ?: "ط",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentTextColor(),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = otherName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isOnline) AccentEmerald else StatusDangerDark),
                        )
                        Text(
                            text = if (isOnline) "محادثة خاصة • أصدقاء القمة" else "غير متصل بالإنترنت",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOnline) AccentEmerald else StatusDangerDark,
                            maxLines = 1,
                        )
                    }
                }
                AlQimmaBadge(
                    text = "خاص",
                    containerColor = QimmaGold.copy(alpha = 0.18f),
                    contentColor = QimmaGold,
                    icon = Icons.Rounded.Lock,
                )
            }
        }

        if (!isOnline) {
            OfflineMessagingBanner(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
        }

        Box(modifier = Modifier.weight(1f)) {
            when (messagesState) {
                is UiState.Loading -> AlQimmaLoadingBox("جاري تحميل المحادثة الخاصة...")
                is UiState.Error -> Box(Modifier.padding(16.dp)) { AlQimmaErrorState(messagesState.message) }
                is UiState.Success -> {
                    if (messagesState.data.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            AlQimmaEmptyState(
                                title = "ابدأ المحادثة مع $otherName",
                                message = "أصبحتما صديقين في القمة — هذه المحادثة خاصة بكما فقط.",
                                icon = Icons.AutoMirrored.Rounded.Chat,
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(messagesState.data, key = { it.id }) { msg ->
                                val isMine = msg.senderUid == currentUid
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomStart = if (isMine) 16.dp else 4.dp,
                                            bottomEnd = if (isMine) 4.dp else 16.dp,
                                        ),
                                        color = if (isMine) QimmaPrimary else MaterialTheme.colorScheme.surfaceContainer,
                                        border = if (!isMine) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                                        modifier = Modifier.fillMaxWidth(0.82f),
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            if (msg.replyToSnippet.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (isMine) Color.White.copy(alpha = 0.16f) else QimmaPrimary.copy(alpha = 0.08f),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isMine) QimmaGold.copy(alpha = 0.65f) else accentTextColor().copy(alpha = 0.3f),
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(bottom = 6.dp),
                                                ) {
                                                    Text(
                                                        text = msg.replyToSnippet,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isMine) Color.White.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = msg.body,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                            )
                                            val timeLabel = msg.createdAt?.toDate()?.let { d ->
                                                runCatching { timeFormatter.format(d) }.getOrNull()
                                            }
                                            if (!timeLabel.isNullOrBlank()) {
                                                Spacer(Modifier.height(3.dp))
                                                Text(
                                                    text = timeLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isMine) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                                    modifier = Modifier.align(Alignment.End),
                                                )
                                            }
                                        }
                                    }
                                    TextButton(
                                        onClick = { replyTarget = msg },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("dm_reply_${msg.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Reply,
                                            contentDescription = "رد على الرسالة",
                                            tint = accentTextColor(),
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("رد", style = MaterialTheme.typography.labelSmall, color = accentTextColor())
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
            Column(modifier = Modifier.fillMaxWidth()) {
                AnimatedVisibility(visible = replyTarget != null) {
                    val rt = replyTarget
                    if (rt != null) {
                        Surface(
                            color = QimmaPrimary.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, QimmaPrimary.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, tint = accentTextColor(), modifier = Modifier.size(18.dp))
                                Text(
                                    text = rt.body.trim().take(120),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { replyTarget = null },
                                    modifier = Modifier.testTag("dm_cancel_reply"),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "إلغاء الرد", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = {
                            Text(
                                if (!isOnline) "اتصل بالإنترنت لإرسال الرسائل الخاصة"
                                else "اكتب رسالة خاصة لـ $otherName..."
                            )
                        },
                        enabled = isOnline,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dm_message_input"),
                        shape = RoundedCornerShape(16.dp),
                        maxLines = 3,
                    )
                    IconButton(
                        onClick = {
                            if (!isOnline) {
                                onRequireOnline()
                            } else if (text.isNotBlank()) {
                                onSendMessage(text.trim(), replyTarget?.body?.trim()?.take(140).orEmpty())
                                text = ""
                                replyTarget = null
                            }
                        },
                        enabled = text.isNotBlank() || !isOnline,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (isOnline && text.isNotBlank()) QimmaPrimary
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .testTag("dm_send_button"),
                    ) {
                        Icon(
                            imageVector = if (isOnline) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.CloudOff,
                            contentDescription = if (isOnline) "إرسال" else "غير متصل بالإنترنت",
                            tint = if (isOnline && text.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun OfflineMessagingBanner(modifier: Modifier = Modifier) {
    Surface(
        color = StatusDangerDark.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, StatusDangerDark.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = StatusDangerDark,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "يجب الاتصال بالإنترنت لإرسال الرسائل والردود. يمكنك تصفح الرسائل المحملة حالياً.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
