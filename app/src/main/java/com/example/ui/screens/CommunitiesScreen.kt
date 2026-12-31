package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.Locale
import com.example.core.UiState
import com.example.data.AccessLevel
import com.example.data.BlockedUser
import com.example.data.COMMUNITY_REACTION_EMOJIS
import com.example.data.Community
import com.example.data.CommunityMessage
import com.example.data.CommunityType
import com.example.data.DirectChat
import com.example.data.DirectMessage
import com.example.data.EgyptLocations
import com.example.data.FriendRequest
import com.example.data.LeaderboardEntry
import com.example.data.OWNER_USERNAME
import com.example.data.StudentLocation
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.canonicalPairId
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaEmptyState
import com.example.ui.components.AlQimmaErrorState
import com.example.ui.components.AlQimmaGradientButton
import com.example.ui.components.AlQimmaLoadingBox
import com.example.ui.components.AlQimmaSearchBar
import com.example.ui.components.EgyptLocationPicker
import com.example.ui.components.accentTextColor
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.QimmaPrimaryDeep
import com.example.ui.theme.StatusDangerDark

private val QUICK_GROUP_REPLIES = listOf(
    "عندي سؤال في الدرس",
    "مين عنده ملخص؟",
    "ممكن شرح الفكرة دي؟",
    "بالتوفيق يا أبطال 🔥",
)

@Composable
fun CommunitiesScreen(
    profile: UserProfile?,
    isAdmin: Boolean,
    communitiesState: UiState<List<Community>>,
    activeCommunity: Community?,
    messagesState: UiState<List<CommunityMessage>>,
    onOpenCommunity: (Community?) -> Unit,
    onJoinCommunity: (Community) -> Unit,
    onLeaveCommunity: (String) -> Unit = {},
    onSendMessage: (Community, String, CommunityMessage?) -> Unit,
    onDeleteMessage: (String, String) -> Unit = { _, _ -> },
    isMemberOfActive: Boolean = false,
    joinedCommunityIds: Set<String> = emptySet(),
    reactionsByMessage: Map<String, Map<String, Int>> = emptyMap(),
    myReactions: Map<String, String> = emptyMap(),
    onToggleReaction: (String, String) -> Unit = { _, _ -> },
    studentLocation: StudentLocation = StudentLocation(),
    onSaveLocation: ((StudentLocation) -> Unit)? = null,
    onOpenRedeemCode: () -> Unit,
    isGuestMode: Boolean = false,
    onRequireSignIn: (() -> Unit)? = null,
    onOpenCompetitions: (() -> Unit)? = null,
    isOnline: Boolean = true,
    onRequireOnline: () -> Unit = {},
    initialTab: Int = 0,
    leaderboardEntries: List<LeaderboardEntry> = emptyList(),
    incomingRequests: List<FriendRequest> = emptyList(),
    outgoingRequests: List<FriendRequest> = emptyList(),
    directChats: List<DirectChat> = emptyList(),
    activeDirectChat: DirectChat? = null,
    directMessagesState: UiState<List<DirectMessage>> = UiState.Success(emptyList()),
    onSelectDirectChat: (DirectChat?) -> Unit = {},
    onSendFriendRequest: (String, String) -> Unit = { _, _ -> },
    onRespondFriendRequest: (FriendRequest, Boolean) -> Unit = { _, _ -> },
    onOpenDirectChat: (String, String) -> Unit = { _, _ -> },
    onSendDirectMessage: (String, String, String) -> Unit = { _, _, _ -> },
    onSendDirectMessageFull: ((String, String, String, String, String, String) -> Unit)? = null,
    onSendMessageWithAttachment: ((Community, String, CommunityMessage?, String, String, String) -> Unit)? = null,
    onPinMessage: ((String, String) -> Unit)? = null,
    blockedUsers: List<BlockedUser> = emptyList(),
    onRemoveFriend: (String) -> Unit = {},
    onBlockUser: (String, String) -> Unit = { _, _ -> },
    onMarkDirectChatRead: (String) -> Unit = {},
) {
    if (activeDirectChat != null) {
        DirectChatThreadScreen(
            chat = activeDirectChat,
            currentUid = profile?.userId.orEmpty(),
            isOnline = isOnline,
            messagesState = directMessagesState,
            onRequireOnline = onRequireOnline,
            onBack = { onSelectDirectChat(null) },
            onSendMessage = { body, replySnippet, attachLabel, attachUrl, attachType ->
                if (onSendDirectMessageFull != null) {
                    onSendDirectMessageFull(activeDirectChat.id, body, replySnippet, attachLabel, attachUrl, attachType)
                } else {
                    onSendDirectMessage(activeDirectChat.id, body, replySnippet)
                }
            },
            onMarkChatRead = onMarkDirectChatRead,
            onRemoveFriend = onRemoveFriend,
            onBlockUser = onBlockUser,
        )
        return
    }

    if (activeCommunity != null) {
        CommunityChatScreen(
            community = activeCommunity,
            currentUid = profile?.userId.orEmpty(),
            isAdmin = isAdmin,
            isGuestMode = isGuestMode,
            isMember = isMemberOfActive,
            isOnline = isOnline,
            onRequireOnline = onRequireOnline,
            onRequireSignIn = onRequireSignIn,
            messagesState = messagesState,
            reactionsByMessage = reactionsByMessage,
            myReactions = myReactions,
            onToggleReaction = onToggleReaction,
            incomingRequests = incomingRequests,
            outgoingRequests = outgoingRequests,
            directChats = directChats,
            blockedUsers = blockedUsers,
            onSendFriendRequest = onSendFriendRequest,
            onOpenDirectChat = onOpenDirectChat,
            onBlockUser = onBlockUser,
            onPinMessage = onPinMessage,
            onBack = { onOpenCommunity(null) },
            onJoin = { onJoinCommunity(activeCommunity) },
            onLeave = { onLeaveCommunity(activeCommunity.id) },
            onSendMessage = { text, replyTo, attachLabel, attachUrl, attachType ->
                if (onSendMessageWithAttachment != null) {
                    onSendMessageWithAttachment(activeCommunity, text, replyTo, attachLabel, attachUrl, attachType)
                } else {
                    onSendMessage(activeCommunity, text, replyTo)
                }
            },
            onDeleteMessage = { messageId -> onDeleteMessage(activeCommunity.id, messageId) },
        )
        return
    }

    var tab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var searchQuery by remember { mutableStateOf("") }
    var showLocationEditor by remember { mutableStateOf(false) }
    var draftLocation by remember(studentLocation) { mutableStateOf(studentLocation) }

    val hasPro = profile?.hasProAccess == true
    val q = searchQuery.trim()
    val pendingIncomingCount = remember(incomingRequests) {
        incomingRequests.count { it.status == "PENDING" }
    }
    val tabLabels = remember(pendingIncomingCount) {
        listOf(
            "الكل",
            "مدرستي ومنطقتي",
            "المواد",
            "القنوات",
            if (pendingIncomingCount > 0) "الأصدقاء والخاص ($pendingIncomingCount)" else "الأصدقاء والخاص",
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = Color.Transparent,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(QimmaPrimaryDeep, NavyDeep)
                    )
                ),
        ) {
            Column {
                PrimaryScrollableTabRow(
                    selectedTabIndex = tab,
                    containerColor = Color.Transparent,
                    contentColor = QimmaGold,
                    edgePadding = 12.dp,
                    divider = {},
                ) {
                    tabLabels.forEachIndexed { idx, label ->
                        val selected = tab == idx
                        Tab(
                            selected = selected,
                            onClick = { tab = idx },
                            text = {
                                Text(
                                    label,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (selected) QimmaGold else Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("communities_tab_$idx"),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(QimmaGold.copy(alpha = 0.28f)),
                )
            }
        }

        Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
            AlQimmaSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "ابحث عن مدرسة أو مركز أو مادة أو قناة...",
            )
        }

        if (onOpenCompetitions != null) {
            Surface(
                onClick = onOpenCompetitions,
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, QimmaGold.copy(alpha = 0.58f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(QimmaPrimaryDeep, NavyDeep)
                        )
                    )
                    .testTag("communities_competitions_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(QimmaGold.copy(alpha = 0.24f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = QimmaGold,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "المسابقات والتحديات الحية",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = QimmaGold,
                        )
                        Text(
                            "نافس أبطال دفعتك وارفع ترتيبك في القمة",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.82f),
                        )
                    }
                }
            }
        }

        if (tab == 4) {
            FriendsChatContent(
                currentUid = profile?.userId.orEmpty(),
                searchQuery = searchQuery,
                isGuestMode = isGuestMode,
                isOnline = isOnline,
                onRequireOnline = onRequireOnline,
                onRequireSignIn = onRequireSignIn,
                leaderboardEntries = leaderboardEntries,
                incomingRequests = incomingRequests,
                outgoingRequests = outgoingRequests,
                directChats = directChats,
                onSendFriendRequest = onSendFriendRequest,
                onRespondFriendRequest = onRespondFriendRequest,
                onOpenDirectChat = onOpenDirectChat,
                onSelectExistingChat = { onSelectDirectChat(it) },
                blockedUsers = blockedUsers,
                onRemoveFriend = onRemoveFriend,
                onBlockUser = onBlockUser,
            )
            return@Column
        }

        when (communitiesState) {
            is UiState.Loading -> AlQimmaLoadingBox("جاري تحميل المجموعات والقنوات...")
            is UiState.Error -> Box(Modifier.padding(16.dp)) { AlQimmaErrorState(communitiesState.message) }
            is UiState.Success -> {
                val filtered = communitiesState.data.filter { comm ->
                    val isLoc = comm.id.startsWith("loc_")
                    val isChannel = comm.typeEnum == CommunityType.CHANNEL
                    val tabOk = when (tab) {
                        1 -> isLoc
                        2 -> !isLoc && !isChannel
                        3 -> isChannel
                        else -> true
                    }
                    val queryOk = q.isEmpty() ||
                        comm.name.contains(q, true) ||
                        comm.subject.contains(q, true) ||
                        comm.description.contains(q, true)
                    tabOk && queryOk
                }.sortedBy {
                    when {
                        it.id.startsWith("loc_school_") -> 0
                        it.id.startsWith("loc_dist_") -> 1
                        it.id.startsWith("loc_gov_") -> 2
                        it.id == "ch_alqimma_official" -> 3
                        it.typeEnum == CommunityType.CHANNEL -> 4
                        else -> 5
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Inline Egypt Location & School Group Setup Card (shown in tab 1 or when not set in tab 0)
                    if (onSaveLocation != null && (tab == 1 || (tab == 0 && !studentLocation.isComplete))) {
                        item(key = "egypt_location_card") {
                            SchoolLocationHeaderCard(
                                studentLocation = studentLocation,
                                expanded = showLocationEditor || !studentLocation.isComplete,
                                draftLocation = draftLocation,
                                onToggleExpand = { showLocationEditor = !showLocationEditor },
                                onDraftChange = { draftLocation = it },
                                onSave = {
                                    if (draftLocation.isComplete) {
                                        onSaveLocation(draftLocation)
                                        showLocationEditor = false
                                    }
                                },
                            )
                        }
                    }

                    if (filtered.isEmpty()) {
                        item(key = "empty_communities") {
                            AlQimmaEmptyState(
                                title = if (tab == 1 && !studentLocation.isComplete) {
                                    "حدّد محافظتك ومركزك ومدرستك أولاً"
                                } else {
                                    "لا توجد مجموعات أو قنوات مطابقة"
                                },
                                message = if (tab == 1 && !studentLocation.isComplete) {
                                    "اختر من جميع محافظات مصر الـ 27 ومراكزها (مثل الواسطى - بني سويف) لتظهر جروبات مدرستك الحقيقية فوراً."
                                } else {
                                    "جرّب تغيير البحث أو اختيار تبويب آخر."
                                },
                                icon = if (tab == 1) Icons.Rounded.School else Icons.Rounded.Groups,
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { comm ->
                            val isChannel = comm.typeEnum == CommunityType.CHANNEL
                            val isSchoolGroup = comm.id.startsWith("loc_school_")
                            val isDistrictOrGov = comm.id.startsWith("loc_dist_") || comm.id.startsWith("loc_gov_")
                            val isOfficial = comm.id == "ch_alqimma_official" || isChannel
                            val accent = when {
                                isSchoolGroup -> AccentEmerald
                                isOfficial -> QimmaGold
                                else -> AccentCyan
                            }
                            val locked = comm.accessLevel == AccessLevel.PRO.name && !hasPro
                            val isJoined = comm.id in joinedCommunityIds
                            val memberLabel = EgyptLocations.formatArabicMembers(comm.memberCount)

                            AlQimmaCard(
                                borderColor = accent.copy(
                                    alpha = if (comm.id == "ch_alqimma_official" || isSchoolGroup) 0.6f else 0.35f
                                ),
                                onClick = {
                                    if (locked) onOpenRedeemCode() else onOpenCommunity(comm)
                                },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val coverUrl = comm.coverImageUrl.trim()
                                        if (!locked && (coverUrl.startsWith("https://", true) || coverUrl.startsWith("http://", true))) {
                                            AsyncImage(
                                                model = coverUrl,
                                                contentDescription = comm.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = when {
                                                    locked -> Icons.Rounded.Lock
                                                    isSchoolGroup -> Icons.Rounded.School
                                                    isDistrictOrGov -> Icons.Rounded.LocationOn
                                                    isChannel -> Icons.Rounded.Campaign
                                                    else -> Icons.Rounded.Groups
                                                },
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(25.dp),
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            AlQimmaBadge(
                                                text = when {
                                                    comm.id == "ch_alqimma_official" -> "قناة رسمية"
                                                    isSchoolGroup -> "جروب مدرستي"
                                                    comm.id.startsWith("loc_dist_") -> "مركزي"
                                                    comm.id.startsWith("loc_gov_") -> "محافظتي"
                                                    else -> comm.typeEnum.labelAr
                                                },
                                                containerColor = accent.copy(0.18f),
                                                contentColor = accent,
                                            )
                                            if (comm.requiredForContent) {
                                                AlQimmaBadge(
                                                    text = "مطلوبة",
                                                    containerColor = QimmaGold.copy(0.2f),
                                                    contentColor = QimmaGold,
                                                    icon = Icons.Rounded.Lock,
                                                )
                                            }
                                            if (!isSchoolGroup && !isDistrictOrGov) {
                                                AlQimmaBadge(text = comm.subject)
                                            }
                                            if (isJoined) {
                                                AlQimmaBadge(
                                                    text = "منضم ✓",
                                                    containerColor = AccentEmerald.copy(0.18f),
                                                    contentColor = AccentEmerald,
                                                )
                                            }
                                            if (comm.accessLevel == AccessLevel.PRO.name) {
                                                AlQimmaBadge(
                                                    text = "VIP",
                                                    containerColor = QimmaGold.copy(0.2f),
                                                    contentColor = QimmaGold,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                comm.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (isOfficial) {
                                                TelegramVerifiedCircle(size = 18.dp)
                                            }
                                        }
                                        Text(
                                            comm.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                "$memberLabel • ${comm.gradeScopeEnum.labelAr}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (comm.memberCount > 0L) AccentEmerald else accentTextColor(),
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            if (isOfficial || isSchoolGroup || isDistrictOrGov) {
                                                Icon(
                                                    imageVector = Icons.Rounded.WorkspacePremium,
                                                    contentDescription = "مالك المنصة",
                                                    tint = QimmaGold,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = "@$OWNER_USERNAME",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = QimmaGold,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                )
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
private fun SchoolLocationHeaderCard(
    studentLocation: StudentLocation,
    expanded: Boolean,
    draftLocation: StudentLocation,
    onToggleExpand: () -> Unit,
    onDraftChange: (StudentLocation) -> Unit,
    onSave: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AccentEmerald.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = AccentEmerald,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (studentLocation.isComplete) {
                            "جروبات منطقتك ومدرستك"
                        } else {
                            "انضم لجروب مدرستك ومركزك ومحافظتك"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (studentLocation.isComplete) {
                            studentLocation.displaySummary
                        } else {
                            "يدعم جميع محافظات مصر الـ 27 والمراكز والمدارس"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(
                    onClick = onToggleExpand,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("toggle_school_location_editor"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditLocationAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (expanded) "إخفاء" else "تعديل")
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EgyptLocationPicker(
                        location = draftLocation,
                        onLocationChange = onDraftChange,
                    )
                    AlQimmaGradientButton(
                        text = "حفظ وتحديث جروبات مدرستي",
                        onClick = onSave,
                        enabled = draftLocation.isComplete,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_school_location_button"),
                    )
                }
            }
        }
    }
}

@Composable
fun TelegramVerifiedCircle(size: androidx.compose.ui.unit.Dp = 18.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(QimmaGold),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = "توثيق رسمي",
            tint = NavyDeep,
            modifier = Modifier.size(size * 0.72f),
        )
    }
}

@Composable
private fun CommunityChatScreen(
    community: Community,
    currentUid: String,
    isAdmin: Boolean,
    isGuestMode: Boolean = false,
    isMember: Boolean = false,
    isOnline: Boolean = true,
    onRequireOnline: () -> Unit = {},
    onRequireSignIn: (() -> Unit)? = null,
    messagesState: UiState<List<CommunityMessage>>,
    reactionsByMessage: Map<String, Map<String, Int>> = emptyMap(),
    myReactions: Map<String, String> = emptyMap(),
    onToggleReaction: (String, String) -> Unit = { _, _ -> },
    incomingRequests: List<FriendRequest> = emptyList(),
    outgoingRequests: List<FriendRequest> = emptyList(),
    directChats: List<DirectChat> = emptyList(),
    blockedUsers: List<BlockedUser> = emptyList(),
    onSendFriendRequest: (String, String) -> Unit = { _, _ -> },
    onOpenDirectChat: (String, String) -> Unit = { _, _ -> },
    onBlockUser: (String, String) -> Unit = { _, _ -> },
    onPinMessage: ((String, String) -> Unit)? = null,
    onBack: () -> Unit,
    onJoin: () -> Unit,
    onLeave: () -> Unit,
    onSendMessage: (String, CommunityMessage?, String, String, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var text by remember { mutableStateOf("") }
    var pendingLeaveConfirm by remember { mutableStateOf(false) }
    var reactionPickerMsgId by remember { mutableStateOf<String?>(null) }
    var replyTarget by remember(community.id) { mutableStateOf<CommunityMessage?>(null) }
    var showAttachDialog by remember { mutableStateOf(false) }
    var selectedSender by remember { mutableStateOf<CommunityMessage?>(null) }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.US) }

    val blockedIds = remember(blockedUsers) {
        blockedUsers.map { it.blockedUid.ifBlank { it.id } }.filter { it.isNotBlank() }.toSet()
    }
    val isChannel = community.typeEnum == CommunityType.CHANNEL
    val canModerate = !isGuestMode && (isAdmin || community.isModerator(currentUid))
    val canPost = !isGuestMode && (canModerate || !isChannel)

    // Auto-join students into official channels so membership is mandatory and seamless.
    LaunchedEffect(community.id, isChannel, isMember, isGuestMode, isOnline) {
        if (isChannel && !isMember && !isGuestMode && isOnline) {
            onJoin()
        }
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
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            tint = Color.White,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background((if (isChannel) QimmaGold else AccentCyan).copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val headerCover = community.coverImageUrl.trim()
                        if (headerCover.startsWith("https://", true) || headerCover.startsWith("http://", true)) {
                            AsyncImage(
                                model = headerCover,
                                contentDescription = community.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                            )
                        } else {
                            Icon(
                                imageVector = if (isChannel) Icons.Rounded.Campaign else Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = if (isChannel) QimmaGold else AccentCyan,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                community.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (isChannel || community.id == "ch_alqimma_official") {
                                TelegramVerifiedCircle(size = 17.dp)
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                "${community.typeEnum.labelAr} • ${EgyptLocations.formatArabicMembers(community.memberCount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (community.memberCount > 0L) AccentEmerald else Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                            )
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = "المالك",
                                tint = QimmaGold,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "@$OWNER_USERNAME",
                                style = MaterialTheme.typography.labelSmall,
                                color = QimmaGold,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                    if (isChannel) {
                        AlQimmaBadge(
                            text = "عضو رسمي إلزامي",
                            containerColor = QimmaGold,
                            contentColor = NavyDeep,
                            icon = Icons.Rounded.Lock,
                        )
                    } else if (isMember) {
                        OutlinedButton(
                            onClick = { pendingLeaveConfirm = true },
                            shape = RoundedCornerShape(100.dp),
                            border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.8f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentEmerald),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("community_joined_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "منضم",
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("منضم", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        AlQimmaGradientButton(
                            text = "انضمام",
                            onClick = onJoin,
                            goldAccent = true,
                            modifier = Modifier.testTag("community_join_button"),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(QimmaGold.copy(alpha = 0.3f)),
                )
            }
        }

        if (community.pinnedNotice.isNotBlank()) {
            Surface(
                color = QimmaGold.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = QimmaGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        community.pinnedNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (messagesState) {
                is UiState.Loading -> AlQimmaLoadingBox("جاري تحميل الرسائل...")
                is UiState.Error -> Box(Modifier.padding(16.dp)) { AlQimmaErrorState(messagesState.message) }
                is UiState.Success -> {
                    if (messagesState.data.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            AlQimmaEmptyState(
                                title = if (isChannel) "لا توجد منشورات بعد" else "ابدأ أول نقاش في المجموعة",
                                message = if (isChannel) {
                                    "ستظهر هنا إعلانات ومنشورات إدارة المنصة."
                                } else {
                                    "اسأل زملاءك أو شارك ملخصاً مفيداً، وتفاعل بالإيموجي مع الرسائل."
                                },
                                icon = if (isChannel) Icons.Rounded.Campaign else Icons.Rounded.Groups,
                            )
                        }
                    } else {
                        val visibleMessages = messagesState.data.filter { it.authorUid !in blockedIds }
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(visibleMessages, key = { it.id }) { msg ->
                                val isMine = currentUid.isNotBlank() && msg.authorUid == currentUid
                                val isAdminMsg = msg.authorRole == UserRole.ADMIN.name
                                val isModMsg = community.isModerator(msg.authorUid)
                                val canDelete = !isGuestMode && (isMine || canModerate)
                                val msgReactions = reactionsByMessage[msg.id].orEmpty()
                                val myEmoji = myReactions[msg.id]
                                val pickerOpen = reactionPickerMsgId == msg.id

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = if (isChannel) {
                                        Alignment.CenterHorizontally
                                    } else if (isMine) {
                                        Alignment.End
                                    } else {
                                        Alignment.Start
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = if (isChannel) {
                                            Arrangement.Center
                                        } else if (isMine) {
                                            Arrangement.End
                                        } else {
                                            Arrangement.Start
                                        },
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        if (!isChannel && !isMine) {
                                            val avatarAccent = if (isAdminMsg) QimmaGold else AccentCyan
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(avatarAccent.copy(alpha = 0.2f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = msg.authorName.firstOrNull()?.toString() ?: "ط",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = avatarAccent,
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(
                                                topStart = 16.dp,
                                                topEnd = 16.dp,
                                                bottomStart = if (isMine && !isChannel) 16.dp else 4.dp,
                                                bottomEnd = if (isMine && !isChannel) 4.dp else 16.dp,
                                            ),
                                            color = when {
                                                isAdminMsg -> QimmaGold.copy(0.14f)
                                                isMine -> QimmaPrimary
                                                else -> MaterialTheme.colorScheme.surfaceContainer
                                            },
                                            border = if (isAdminMsg) {
                                                BorderStroke(1.dp, QimmaGold.copy(0.45f))
                                            } else if (!isMine) {
                                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            } else null,
                                            modifier = Modifier.fillMaxWidth(if (isChannel) 1f else 0.82f),
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clickable(enabled = !isMine && !isAdminMsg && msg.authorUid.isNotBlank() && !isGuestMode) {
                                                                selectedSender = msg
                                                            },
                                                    ) {
                                                        Text(
                                                            text = msg.authorName,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = when {
                                                                isAdminMsg -> QimmaGold
                                                                isMine -> Color.White.copy(0.92f)
                                                                else -> accentTextColor()
                                                            },
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        if (isAdminMsg) {
                                                            TelegramVerifiedCircle(size = 15.dp)
                                                        } else if (isModMsg) {
                                                            AlQimmaBadge(
                                                                text = "مشرف",
                                                                containerColor = AccentEmerald.copy(0.18f),
                                                                contentColor = AccentEmerald,
                                                            )
                                                        }
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        if (canModerate && onPinMessage != null) {
                                                            IconButton(
                                                                onClick = { onPinMessage(community.id, msg.body.take(180)) },
                                                                modifier = Modifier.testTag("pin_msg_${msg.id}"),
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.PushPin,
                                                                    contentDescription = "تثبيت الرسالة",
                                                                    tint = if (isMine && !isAdminMsg) Color.White.copy(0.85f) else QimmaGold,
                                                                    modifier = Modifier.size(18.dp),
                                                                )
                                                            }
                                                        }
                                                        if (canDelete) {
                                                            IconButton(
                                                                onClick = { onDeleteMessage(msg.id) },
                                                                modifier = Modifier.testTag("delete_msg_${msg.id}"),
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                                    contentDescription = "حذف الرسالة",
                                                                    tint = if (isMine && !isAdminMsg) {
                                                                        Color.White.copy(alpha = 0.8f)
                                                                    } else {
                                                                        StatusDangerDark
                                                                    },
                                                                    modifier = Modifier.size(18.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                if (msg.replyToSnippet.isNotBlank()) {
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = if (isMine && !isAdminMsg) {
                                                            Color.White.copy(alpha = 0.16f)
                                                        } else {
                                                            QimmaPrimary.copy(alpha = 0.08f)
                                                        },
                                                        border = BorderStroke(
                                                            width = 1.dp,
                                                            color = if (isMine && !isAdminMsg) {
                                                                QimmaGold.copy(alpha = 0.65f)
                                                            } else {
                                                                accentTextColor().copy(alpha = 0.35f)
                                                            },
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 4.dp),
                                                    ) {
                                                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                                            if (msg.replyToAuthorName.isNotBlank()) {
                                                                Text(
                                                                    text = "رد على ${msg.replyToAuthorName}",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = if (isMine && !isAdminMsg) QimmaGold else accentTextColor(),
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                )
                                                            }
                                                            Text(
                                                                text = msg.replyToSnippet,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isMine && !isAdminMsg) {
                                                                    Color.White.copy(alpha = 0.86f)
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                                },
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(Modifier.height(2.dp))
                                                if (msg.attachmentUrl.isNotBlank()) {
                                                    MessageAttachmentBubble(
                                                        label = msg.attachmentLabel,
                                                        url = msg.attachmentUrl,
                                                        type = msg.attachmentType,
                                                        onDarkSurface = isMine && !isAdminMsg,
                                                    )
                                                    Spacer(Modifier.height(6.dp))
                                                }
                                                if (msg.body.isNotBlank()) {
                                                    Text(
                                                        text = msg.body,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = if (isMine && !isAdminMsg) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                                val timeLabel = msg.createdAt?.toDate()?.let { d ->
                                                    runCatching { timeFormatter.format(d) }.getOrNull()
                                                }
                                                if (!timeLabel.isNullOrBlank()) {
                                                    Spacer(Modifier.height(3.dp))
                                                    Text(
                                                        text = timeLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isMine && !isAdminMsg) {
                                                            Color.White.copy(alpha = 0.72f)
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                                        },
                                                        modifier = Modifier.align(Alignment.End),
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Live Emoji Reactions Bar + Add Reaction button
                                    Row(
                                        modifier = Modifier.padding(top = 4.dp, start = if (!isChannel && !isMine) 38.dp else 0.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        COMMUNITY_REACTION_EMOJIS.forEach { emoji ->
                                            val count = msgReactions[emoji] ?: 0
                                            val selected = myEmoji == emoji
                                            if (count > 0 || pickerOpen) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (selected) {
                                                        QimmaGold.copy(alpha = 0.24f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                                    },
                                                    border = BorderStroke(
                                                        width = 1.dp,
                                                        color = if (selected) {
                                                            QimmaGold
                                                        } else {
                                                            MaterialTheme.colorScheme.outlineVariant
                                                        },
                                                    ),
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(50))
                                                        .clickable {
                                                            onToggleReaction(msg.id, emoji)
                                                            reactionPickerMsgId = null
                                                        }
                                                        .testTag("react_${msg.id}_$emoji"),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    ) {
                                                        Text(emoji, style = MaterialTheme.typography.labelMedium)
                                                        if (count > 0) {
                                                            Text(
                                                                "$count",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (selected) QimmaGold else MaterialTheme.colorScheme.onSurface,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (canPost && !isChannel) {
                                            IconButton(
                                                onClick = { replyTarget = msg },
                                                modifier = Modifier.testTag("reply_msg_${msg.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                                                    contentDescription = "الرد على الرسالة",
                                                    tint = accentTextColor(),
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            if (!isMine && !isAdminMsg && msg.authorUid.isNotBlank() && currentUid.isNotBlank()) {
                                                val pairId = canonicalPairId(currentUid, msg.authorUid)
                                                val isFriend = pairId in acceptedPairIds
                                                val isPending = pairId in pendingOutPairIds
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (isFriend) AccentEmerald.copy(alpha = 0.14f) else QimmaGold.copy(alpha = 0.14f),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isFriend) AccentEmerald.copy(alpha = 0.5f) else QimmaGold.copy(alpha = 0.5f),
                                                    ),
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(50))
                                                        .clickable(enabled = !isPending) {
                                                            if (!isOnline) {
                                                                onRequireOnline()
                                                            } else if (isFriend) {
                                                                onOpenDirectChat(msg.authorUid, msg.authorName)
                                                            } else {
                                                                onSendFriendRequest(msg.authorUid, msg.authorName)
                                                            }
                                                        }
                                                        .testTag("msg_friend_action_${msg.id}"),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.PersonAdd,
                                                            contentDescription = null,
                                                            tint = if (isFriend) AccentEmerald else QimmaGold,
                                                            modifier = Modifier.size(14.dp),
                                                        )
                                                        Text(
                                                            text = when {
                                                                isFriend -> "مراسلة"
                                                                isPending -> "مُرسل"
                                                                else -> "طلب صداقة"
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isFriend) AccentEmerald else QimmaGold,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                reactionPickerMsgId = if (pickerOpen) null else msg.id
                                            },
                                            modifier = Modifier.testTag("open_reactions_${msg.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AddReaction,
                                                contentDescription = "تفاعل مع الرسالة",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
            if (canPost) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (!isOnline) {
                        OfflineMessagingBanner(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                    if (!isChannel) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(QUICK_GROUP_REPLIES) { chipText ->
                                AssistChip(
                                    onClick = { text = chipText },
                                    label = { Text(chipText, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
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
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                                        contentDescription = null,
                                        tint = accentTextColor(),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "الرد على ${rt.authorName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = accentTextColor(),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = rt.body.trim().take(120),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = { replyTarget = null },
                                        modifier = Modifier.testTag("cancel_reply_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "إلغاء الرد",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(
                            onClick = {
                                if (!isOnline) onRequireOnline()
                                else showAttachDialog = true
                            },
                            modifier = Modifier.testTag("community_attach_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AttachFile,
                                contentDescription = "إرفاق صورة أو ملف",
                                tint = accentTextColor(),
                            )
                        }
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it },
                            placeholder = {
                                Text(
                                    when {
                                        !isOnline -> "اتصل بالإنترنت لإرسال الرسائل والردود"
                                        isChannel -> "اكتب منشوراً للقناة..."
                                        replyTarget != null -> "اكتب ردك هنا..."
                                        else -> "اكتب رسالة للمجموعة..."
                                    }
                                )
                            },
                            enabled = isOnline,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("community_message_input"),
                            shape = RoundedCornerShape(16.dp),
                            maxLines = 3,
                        )
                        IconButton(
                            onClick = {
                                if (!isOnline) {
                                    onRequireOnline()
                                } else if (text.isNotBlank()) {
                                    onSendMessage(text, replyTarget, "", "", "")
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
                                .testTag("community_send_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "إرسال",
                                tint = if (isOnline && text.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else if (isChannel) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TelegramVerifiedCircle(size = 16.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "عضو رسمي إلزامي • النشر للمالك (@$OWNER_USERNAME) فقط، تفاعل أسفل أي منشور",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "للمشاركة في النقاش سجّل الدخول بـ Google",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    if (onRequireSignIn != null) {
                        TextButton(
                            onClick = onRequireSignIn,
                            colors = ButtonDefaults.textButtonColors(contentColor = QimmaGold),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("تسجيل الدخول", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }

    if (pendingLeaveConfirm && !isChannel) {
        AlertDialog(
            onDismissRequest = { pendingLeaveConfirm = false },
            icon = {
                Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, tint = StatusDangerDark)
            },
            title = { Text("مغادرة ${community.typeEnum.labelAr}؟") },
            text = {
                Text("سيتم إلغاء انضمامك من «${community.name}» وتحديث عدد الأعضاء الحقيقي مباشرة.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingLeaveConfirm = false
                        onLeave()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = StatusDangerDark),
                ) { Text("مغادرة") }
            },
            dismissButton = {
                TextButton(onClick = { pendingLeaveConfirm = false }) { Text("إلغاء") }
            },
        )
    }

    if (showAttachDialog) {
        AttachmentComposerDialog(
            onDismiss = { showAttachDialog = false },
            onSend = { caption, label, url, type ->
                showAttachDialog = false
                onSendMessage(
                    caption.ifBlank { if (type == "IMAGE") "صورة مرفقة" else label.ifBlank { "ملف مرفق" } },
                    replyTarget,
                    label,
                    url,
                    type,
                )
                replyTarget = null
            },
        )
    }

    val senderMsg = selectedSender
    if (senderMsg != null) {
        val pairId = canonicalPairId(currentUid, senderMsg.authorUid)
        val isFriend = pairId in acceptedPairIds
        val isPending = pairId in pendingOutPairIds
        AlertDialog(
            onDismissRequest = { selectedSender = null },
            title = { Text(senderMsg.authorName.ifBlank { "طالب القمة" }, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isFriend) "أنتما صديقان في القمة." else "أرسل طلب صداقة لفتح محادثة خاصة، أو احظر المستخدم لإخفاء رسائله.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = {
                            if (!isOnline) onRequireOnline()
                            else {
                                onBlockUser(senderMsg.authorUid, senderMsg.authorName)
                                selectedSender = null
                            }
                        },
                        border = BorderStroke(1.dp, StatusDangerDark.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDangerDark),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حظر المستخدم")
                    }
                }
            },
            confirmButton = {
                if (isFriend) {
                    TextButton(
                        onClick = {
                            if (!isOnline) onRequireOnline()
                            else {
                                onOpenDirectChat(senderMsg.authorUid, senderMsg.authorName)
                                selectedSender = null
                            }
                        },
                    ) { Text("فتح المحادثة") }
                } else if (!isPending) {
                    TextButton(
                        onClick = {
                            if (!isOnline) onRequireOnline()
                            else {
                                onSendFriendRequest(senderMsg.authorUid, senderMsg.authorName)
                                selectedSender = null
                            }
                        },
                    ) { Text("طلب صداقة") }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedSender = null }) { Text("إغلاق") }
            },
        )
    }
}
