package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CommunityMessage
import com.example.data.CurriculumSeed
import com.example.data.EgyptLocations
import com.example.data.Grade
import com.example.data.LocalSocialStore
import com.example.data.StudentLocation
import com.example.data.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EgyptSchoolsAndCommunitiesTest {

    private fun ctx(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun all27GovernoratesAndSchoolsForAlWastaArePresent() {
        assertEquals(27, EgyptLocations.GOVERNORATES.size)
        val wastaSchools = EgyptLocations.schoolsFor("الواسطى")
        assertTrue(wastaSchools.any { it.contains("الواسطى") })
        assertTrue(wastaSchools.size >= 4)

        // Fallback works for any Egyptian district without curated override
        val genericSchools = EgyptLocations.schoolsFor("دمنهور")
        assertTrue(genericSchools.isNotEmpty())
    }

    @Test
    fun generatedGroupIdsAreAsciiFirestoreSafeAndDeterministic() {
        val idPattern = Regex("^loc_(gov|dist|school)_[a-zA-Z0-9_]+$")
        val loc1 = StudentLocation("بني سويف", "الواسطى", "مدرسة الواسطى الثانوية بنين")
        val loc2 = StudentLocation("بني سويف", "الواسطي", "مدرسه الواسطي الثانويه بنين")

        val g1 = EgyptLocations.buildLocalGroups(loc1, Grade.THIRD)
        val g2 = EgyptLocations.buildLocalGroups(loc2, Grade.THIRD)
        assertEquals(3, g1.size)
        g1.forEach { comm ->
            assertTrue("Non-ASCII Firestore ID: ${comm.id}", idPattern.matches(comm.id))
            assertEquals("Expected honest 0 initial members for ${comm.id}", 0L, comm.memberCount)
        }
        assertEquals(g1[0].id, g2[0].id)
        assertEquals(g1[1].id, g2[1].id)
        assertEquals(g1[2].id, g2[2].id)
    }

    @Test
    fun bundledCommunitiesStartWithHonestZeroMembers() {
        val bundled = CurriculumSeed.localBundledCommunities()
        assertTrue(bundled.isNotEmpty())
        bundled.forEach { comm ->
            assertEquals("Expected honest 0 members on ${comm.id}", 0L, comm.memberCount)
        }

        val seeded = CurriculumSeed.sampleCommunities("owner_uid")
        seeded.forEach { (_, fields) ->
            assertEquals(0L, fields["memberCount"])
        }
    }

    @Test
    fun formatArabicMembersHandlesZeroOneTwoFewAndMany() {
        assertEquals("0 عضو • كن أول من ينضم", EgyptLocations.formatArabicMembers(0L))
        assertEquals("عضو واحد", EgyptLocations.formatArabicMembers(1L))
        assertEquals("عضوان", EgyptLocations.formatArabicMembers(2L))
        assertEquals("5 أعضاء", EgyptLocations.formatArabicMembers(5L))
        assertEquals("15 عضو", EgyptLocations.formatArabicMembers(15L))
    }

    @Test
    fun localCommunityMembershipIsAtomicAndIdempotent() {
        val context = ctx()
        val commId = "test_honest_group_1"
        val userA = "student_a"
        val userB = "student_b"

        assertEquals(0L, LocalSocialStore.getLocalCommunityMemberCount(context, commId))

        // First join: 0 -> 1
        assertTrue(LocalSocialStore.joinLocalCommunity(context, commId, userA))
        assertEquals(1L, LocalSocialStore.getLocalCommunityMemberCount(context, commId))
        assertTrue(commId in LocalSocialStore.getJoinedCommunityIds(context, userA))

        // Double join by same user stays 1
        assertFalse(LocalSocialStore.joinLocalCommunity(context, commId, userA))
        assertEquals(1L, LocalSocialStore.getLocalCommunityMemberCount(context, commId))

        // Second user joins: 1 -> 2
        assertTrue(LocalSocialStore.joinLocalCommunity(context, commId, userB))
        assertEquals(2L, LocalSocialStore.getLocalCommunityMemberCount(context, commId))

        // Leave A: 2 -> 1
        assertTrue(LocalSocialStore.leaveLocalCommunity(context, commId, userA))
        assertEquals(1L, LocalSocialStore.getLocalCommunityMemberCount(context, commId))
        assertFalse(commId in LocalSocialStore.getJoinedCommunityIds(context, userA))

        // Leave A again is a no-op
        assertFalse(LocalSocialStore.leaveLocalCommunity(context, commId, userA))
        assertEquals(1L, LocalSocialStore.getLocalCommunityMemberCount(context, commId))

        // Leave B: 1 -> 0
        assertTrue(LocalSocialStore.leaveLocalCommunity(context, commId, userB))
        assertEquals(0L, LocalSocialStore.getLocalCommunityMemberCount(context, commId))
    }

    @Test
    fun localMessagesDeleteAndReactionsToggleProperly() {
        val context = ctx()
        val commId = "test_chat_reactions_1"
        val msg = CommunityMessage(
            id = "m_101",
            authorUid = "student_a",
            authorName = "أحمد",
            authorRole = UserRole.STUDENT.name,
            body = "شرح ممتاز للدرس!",
        )

        val listAfterAdd = LocalSocialStore.appendLocalCommunityMessage(context, commId, msg)
        assertEquals(1, listAfterAdd.size)

        // Add reaction
        val r1 = LocalSocialStore.toggleLocalMessageReaction(context, commId, "m_101", "student_a", "👍")
        assertEquals("👍", r1["m_101"]?.get("student_a"))

        // Switch reaction
        val r2 = LocalSocialStore.toggleLocalMessageReaction(context, commId, "m_101", "student_a", "🔥")
        assertEquals("🔥", r2["m_101"]?.get("student_a"))

        // Toggle same reaction off
        val r3 = LocalSocialStore.toggleLocalMessageReaction(context, commId, "m_101", "student_a", "🔥")
        assertFalse(r3.containsKey("m_101"))

        // Delete message
        val listAfterDelete = LocalSocialStore.deleteLocalCommunityMessage(context, commId, "m_101")
        assertTrue(listAfterDelete.isEmpty())
    }
}
