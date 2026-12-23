package com.lakshya.exam

import com.lakshya.exam.data.Logic
import org.junit.Assert.assertEquals
import org.junit.Test

class LogicTest {
    private val t = 20_000L

    @Test fun daysLeftCountsWholeDays() {
        assertEquals(47, Logic.daysLeft(t + 47, t))
        assertEquals(0, Logic.daysLeft(t, t))
        assertEquals(-3, Logic.daysLeft(t - 3, t))
    }

    @Test fun streakEndsTodayOrYesterday() {
        assertEquals(3, Logic.streak(setOf(t, t - 1, t - 2), t))
        assertEquals(2, Logic.streak(setOf(t - 1, t - 2), t)) // today not marked yet: keep the streak
        assertEquals(0, Logic.streak(setOf(t - 2, t - 3), t)) // missed yesterday: broken
        assertEquals(0, Logic.streak(emptySet(), t))
    }

    @Test fun bestStreak() {
        assertEquals(4, Logic.best(setOf(1, 2, 3, 4, 8, 9)))
        assertEquals(0, Logic.best(emptySet()))
    }

    @Test fun weekDots() {
        assertEquals(listOf(false, false, false, false, true, false, true), Logic.week(setOf(t, t - 2), t))
    }
}
