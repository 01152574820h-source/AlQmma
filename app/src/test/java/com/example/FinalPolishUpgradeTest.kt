package com.example

import com.example.data.AppNotificationCategory
import com.example.data.Community
import com.example.data.CommunityType
import com.example.data.CurriculumSeed
import com.example.data.DirectChat
import com.example.data.FriendRequest
import com.example.data.NotificationCenterEngine
import com.example.data.NotificationPreferences
import com.example.data.canonicalPairId
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinalPolishUpgradeTest {

    @Test
    fun localBundledCompetitionsIsStrictlyEmpty() {
        assertTrue(
            "Fake/bundled competitions must never be seeded locally",
            CurriculumSeed.localBundledCompetitions().isEmpty(),
        )
    }

    @Test
    fun canonicalPairIdIsSymmetricAndDeterministic() {
        val idAB = canonicalPairId("uid_alpha", "uid_beta")
        val idBA = canonicalPairId("uid_beta", "uid_alpha")
        assertEquals(idAB, idBA)
        assertNotEquals(idAB, canonicalPairId("uid_alpha", "uid_gamma"))
    }

    @Test
    fun notificationsIncludePendingFriendRequestsOnly() {
        val pending = FriendRequest(
            id = "u1__u2",
            fromUid = "u1",
            fromName = "أحمد محمد",
            toUid = "u2",
            toName = "سارة علي",
            status = "PENDING",
        )
        val accepted = FriendRequest(
            id = "u3__u2",
            fromUid = "u3",
            fromName = "يوسف خالد",
            toUid = "u2",
            toName = "سارة علي",
            status = "ACCEPTED",
        )

        val items = NotificationCenterEngine.buildNotifications(
            announcements = emptyList(),
            lessons = emptyList(),
            library = emptyList(),
            exams = emptyList(),
            tickets = emptyList(),
            questions = emptyList(),
            preferences = NotificationPreferences(friendsEnabled = true),
            readIds = emptySet(),
            dismissedIds = emptySet(),
            pendingFriendRequests = listOf(pending, accepted),
        )

        assertEquals(1, items.size)
        assertEquals(AppNotificationCategory.FRIENDS, items.first().category)
        assertTrue(items.first().targetFriendsTab)
        assertTrue(items.first().title.contains("أحمد محمد"))
    }

    @Test
    fun officialChannelPreferenceAndTypeRecognized() {
        assertEquals(CommunityType.CHANNEL, CommunityType.safeParse("CHANNEL"))
        val prefsDisabled = NotificationPreferences(friendsEnabled = false)
        val items = NotificationCenterEngine.buildNotifications(
            announcements = emptyList(),
            lessons = emptyList(),
            library = emptyList(),
            exams = emptyList(),
            tickets = emptyList(),
            questions = emptyList(),
            preferences = prefsDisabled,
            readIds = emptySet(),
            dismissedIds = emptySet(),
            pendingFriendRequests = listOf(
                FriendRequest(id = "a__b", fromUid = "a", fromName = "عمر", toUid = "b", status = "PENDING"),
            ),
        )
        assertTrue(items.isEmpty())
    }

    @Test
    fun directChatUnreadTracksSenderAndLastReadTimestamp() {
        val chat = DirectChat(
            id = "u1__u2",
            participantIds = listOf("u1", "u2"),
            participantNames = mapOf("u1" to "أحمد", "u2" to "سارة"),
            lastMessage = "السلام عليكم",
            lastSenderUid = "u2",
            lastMessageAt = Timestamp(200L, 0),
            lastReadAt = mapOf("u1" to Timestamp(150L, 0), "u2" to Timestamp(200L, 0)),
        )
        assertTrue(chat.hasUnreadFor("u1"))
        assertFalse(chat.hasUnreadFor("u2"))

        val readChat = chat.copy(lastReadAt = mapOf("u1" to Timestamp(200L, 0)))
        assertFalse(readChat.hasUnreadFor("u1"))
    }

    @Test
    fun communityModeratorCheckMatchesOnlyAssignedUids() {
        val community = Community(
            id = "grp_physics",
            name = "فيزياء تالتة ثانوي",
            moderatorUids = listOf("mod_1", "mod_2"),
        )
        assertTrue(community.isModerator("mod_1"))
        assertFalse(community.isModerator("student_9"))
        assertFalse(community.isModerator(""))
    }

    @Test
    fun notificationsAggregateAcceptedFriendUnreadDmAndPinnedChannel() {
        val acceptedOut = FriendRequest(
            id = "u1__u2",
            fromUid = "u1",
            fromName = "أنا",
            toUid = "u2",
            toName = "كريم",
            status = "ACCEPTED",
            updatedAt = Timestamp(300L, 0),
        )
        val unreadDm = DirectChat(
            id = "u1__u2",
            participantIds = listOf("u1", "u2"),
            participantNames = mapOf("u1" to "أنا", "u2" to "كريم"),
            lastMessage = "عندك ملخص الفصل التالت؟",
            lastSenderUid = "u2",
            lastMessageAt = Timestamp(400L, 0),
            lastReadAt = mapOf("u1" to Timestamp(100L, 0)),
        )
        val pinnedChannel = Community(
            id = "ch_official",
            name = "القناة الرسمية",
            communityType = CommunityType.CHANNEL.name,
            pinnedNotice = "مراجعة نهائية الساعة 8 مساءً",
            updatedAt = Timestamp(500L, 0),
        )

        val items = NotificationCenterEngine.buildNotifications(
            announcements = emptyList(),
            lessons = emptyList(),
            library = emptyList(),
            exams = emptyList(),
            tickets = emptyList(),
            questions = emptyList(),
            preferences = NotificationPreferences(
                friendsEnabled = true,
                directMessagesEnabled = true,
                communityPostsEnabled = true,
            ),
            readIds = emptySet(),
            dismissedIds = emptySet(),
            acceptedOutgoingRequests = listOf(acceptedOut),
            directChats = listOf(unreadDm),
            communities = listOf(pinnedChannel),
            currentUid = "u1",
        )

        assertTrue(items.any { it.category == AppNotificationCategory.FRIENDS && it.title.contains("كريم") })
        assertTrue(items.any { it.category == AppNotificationCategory.DIRECT_MESSAGE && it.targetDirectChatId == "u1__u2" })
        assertTrue(items.any { it.category == AppNotificationCategory.COMMUNITY && it.targetCommunityId == "ch_official" })
    }
}
