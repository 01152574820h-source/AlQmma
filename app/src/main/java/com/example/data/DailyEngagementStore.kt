package com.example.data

import android.content.Context
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Pure, testable daily streak & check-in calculator using real epoch-day values.
 * Guarantees idempotency: a student can claim the daily bonus strictly ONCE per calendar day.
 */
object DailyCheckInLogic {
    const val DAILY_CHECKIN_XP_BONUS = 15L

    data class State(
        val streakDays: Long,
        val lastCheckInEpochDay: Long,
        val checkedInDaysMask: Set<Long>, // Last 7 calendar days checked in
        val totalBonusXp: Long,
    ) {
        fun isCheckedInToday(todayEpochDay: Long): Boolean = lastCheckInEpochDay == todayEpochDay

        fun effectiveStreak(todayEpochDay: Long): Long = when {
            lastCheckInEpochDay == todayEpochDay -> streakDays.coerceAtLeast(1L)
            lastCheckInEpochDay == todayEpochDay - 1L -> streakDays.coerceAtLeast(1L)
            else -> 0L
        }
    }

    data class ClaimResult(
        val claimedNow: Boolean,
        val xpAwarded: Long,
        val newState: State,
    )

    fun currentEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        // Normalize to local midnight so Egyptian timezone (UTC+2/3) matches the user's actual day.
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return TimeUnit.MILLISECONDS.toDays(cal.timeInMillis + cal.timeZone.getOffset(cal.timeInMillis))
    }

    fun claimToday(current: State, todayEpochDay: Long): ClaimResult {
        if (current.lastCheckInEpochDay == todayEpochDay) {
            return ClaimResult(claimedNow = false, xpAwarded = 0L, newState = current)
        }
        val nextStreak = if (current.lastCheckInEpochDay == todayEpochDay - 1L) {
            current.streakDays.coerceAtLeast(0L) + 1L
        } else {
            1L
        }
        val recentMask = (current.checkedInDaysMask + todayEpochDay)
            .filter { it >= todayEpochDay - 14L }
            .toSet()
        // Milestone bonus on every 7th consecutive day!
        val xpAwarded = if (nextStreak % 7L == 0L) DAILY_CHECKIN_XP_BONUS + 35L else DAILY_CHECKIN_XP_BONUS
        return ClaimResult(
            claimedNow = true,
            xpAwarded = xpAwarded,
            newState = State(
                streakDays = nextStreak,
                lastCheckInEpochDay = todayEpochDay,
                checkedInDaysMask = recentMask,
                totalBonusXp = current.totalBonusXp + xpAwarded,
            ),
        )
    }

    fun lastSevenDaysStatus(state: State, todayEpochDay: Long): List<Pair<Long, Boolean>> =
        (6 downTo 0).map { daysAgo ->
            val day = todayEpochDay - daysAgo
            day to (day in state.checkedInDaysMask)
        }
}

/**
 * Per-account SharedPreferences persistence for real daily check-ins and streaks.
 */
object DailyEngagementStore {
    private const val PREF_NAME = "alqimma_daily_engagement"

    private fun key(accountKey: String, field: String): String {
        val safe = accountKey.ifBlank { "default" }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return "${safe}_$field"
    }

    fun load(context: Context, accountKey: String): DailyCheckInLogic.State {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val streak = prefs.getLong(key(accountKey, "streak"), 0L)
        val lastDay = prefs.getLong(key(accountKey, "last_day"), -1L)
        val bonusXp = prefs.getLong(key(accountKey, "bonus_xp"), 0L)
        val daysRaw = prefs.getString(key(accountKey, "days_mask"), "").orEmpty()
        val daysSet = daysRaw.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .toSet()
        return DailyCheckInLogic.State(
            streakDays = streak,
            lastCheckInEpochDay = lastDay,
            checkedInDaysMask = daysSet,
            totalBonusXp = bonusXp,
        )
    }

    fun claimToday(
        context: Context,
        accountKey: String,
        todayEpochDay: Long = DailyCheckInLogic.currentEpochDay(),
    ): DailyCheckInLogic.ClaimResult {
        val current = load(context, accountKey)
        val result = DailyCheckInLogic.claimToday(current, todayEpochDay)
        if (result.claimedNow) {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putLong(key(accountKey, "streak"), result.newState.streakDays)
                .putLong(key(accountKey, "last_day"), result.newState.lastCheckInEpochDay)
                .putLong(key(accountKey, "bonus_xp"), result.newState.totalBonusXp)
                .putString(key(accountKey, "days_mask"), result.newState.checkedInDaysMask.joinToString(","))
                .apply()
        }
        return result
    }
}
