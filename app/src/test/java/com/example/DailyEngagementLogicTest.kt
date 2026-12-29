package com.example

import com.example.data.DailyCheckInLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyEngagementLogicTest {

    @Test
    fun claimToday_isIdempotentOnSameCalendarDay() {
        val initial = DailyCheckInLogic.State(
            streakDays = 0L,
            lastCheckInEpochDay = -1L,
            checkedInDaysMask = emptySet(),
            totalBonusXp = 0L,
        )
        val first = DailyCheckInLogic.claimToday(initial, todayEpochDay = 100L)
        assertTrue(first.claimedNow)
        assertEquals(1L, first.newState.streakDays)
        assertEquals(DailyCheckInLogic.DAILY_CHECKIN_XP_BONUS, first.xpAwarded)

        val second = DailyCheckInLogic.claimToday(first.newState, todayEpochDay = 100L)
        assertFalse(second.claimedNow)
        assertEquals(0L, second.xpAwarded)
        assertEquals(1L, second.newState.streakDays)
    }

    @Test
    fun consecutiveDay_incrementsStreakAndRewardsDay7Bonus() {
        var state = DailyCheckInLogic.State(0L, -1L, emptySet(), 0L)
        var lastXp = 0L
        for (day in 200L..206L) {
            val res = DailyCheckInLogic.claimToday(state, todayEpochDay = day)
            assertTrue(res.claimedNow)
            state = res.newState
            lastXp = res.xpAwarded
        }
        assertEquals(7L, state.streakDays)
        assertEquals(DailyCheckInLogic.DAILY_CHECKIN_XP_BONUS + 35L, lastXp)
    }

    @Test
    fun missedDay_resetsStreakToOne() {
        val prev = DailyCheckInLogic.State(
            streakDays = 5L,
            lastCheckInEpochDay = 300L,
            checkedInDaysMask = setOf(300L),
            totalBonusXp = 75L,
        )
        val afterGap = DailyCheckInLogic.claimToday(prev, todayEpochDay = 302L)
        assertTrue(afterGap.claimedNow)
        assertEquals(1L, afterGap.newState.streakDays)
    }

    @Test
    fun lastSevenDaysStatus_returnsOrderedSevenEntriesEndingToday() {
        val state = DailyCheckInLogic.State(
            streakDays = 2L,
            lastCheckInEpochDay = 500L,
            checkedInDaysMask = setOf(499L, 500L),
            totalBonusXp = 30L,
        )
        val window = DailyCheckInLogic.lastSevenDaysStatus(state, todayEpochDay = 500L)
        assertEquals(7, window.size)
        assertEquals(494L, window.first().first)
        assertFalse(window.first().second)
        assertEquals(500L, window.last().first)
        assertTrue(window.last().second)
    }
}
