package com.example

import com.example.data.AppNotificationCategory
import com.example.data.CommunityType
import com.example.data.CurriculumSeed
import com.example.data.FriendRequest
import com.example.data.NotificationCenterEngine
import com.example.data.NotificationPreferences
import com.example.data.canonicalPairId
import org.junit.Assert.assertEquals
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
}
