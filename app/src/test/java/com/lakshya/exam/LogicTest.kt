package com.lakshya.exam

import com.lakshya.exam.data.Logic
import com.lakshya.exam.data.Session
import com.lakshya.exam.data.Slot
import com.lakshya.exam.data.TimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class LogicTest {
    private val t = 20_000L

    @Test fun daysLeftCountsWholeDays() {
        assertEquals(47, Logic.daysLeft(t + 47, t))
        assertEquals(0, Logic.daysLeft(t, t))
    }

    @Test fun streakEndsTodayOrYesterday() {
        assertEquals(3, Logic.streak(setOf(t, t - 1, t - 2), t))
        assertEquals(2, Logic.streak(setOf(t - 1, t - 2), t))
        assertEquals(0, Logic.streak(setOf(t - 2, t - 3), t))
    }

    @Test fun bestStreak() = assertEquals(4, Logic.best(setOf(1, 2, 3, 4, 8, 9)))

    @Test fun minutesAndWeek() {
        val s = listOf(Session(t, 1, 25), Session(t, 2, 50), Session(t - 1, 1, 30))
        assertEquals(75, Logic.minutesOn(s, t))
        assertEquals(listOf(0, 0, 0, 0, 0, 30, 75), Logic.weekMinutes(s, t))
        assertEquals(mapOf(1 to 55, 2 to 50), Logic.perSubject(s))
    }

    @Test fun nextSlotFindsTodayThenNextWeek() {
        // Wednesday 23 Dec 2026, 10:00
        val now = LocalDateTime.of(2026, 12, 23, 10, 0)
        val slots = listOf(Slot(1, 3, 9 * 60, 60, 1), Slot(2, 3, 18 * 60, 60, 2), Slot(3, 1, 7 * 60, 60, 1))
        assertEquals(2, Logic.nextSlot(slots, now)!!.first.id)
        val late = LocalDateTime.of(2026, 12, 23, 20, 0)
        assertEquals(3, Logic.nextSlot(slots, late)!!.first.id) // Monday morning
        assertNull(Logic.nextSlot(emptyList(), now))
    }

    @Test fun timerRemaining() {
        assertEquals(60_000, TimerState(1, 25, 1_060_000, 0, false).remaining(1_000_000))
        assertEquals(5_000, TimerState(1, 25, 0, 5_000, true).remaining(9_999_999))
        assertEquals(0, TimerState(1, 25, 1_000, 0, false).remaining(2_000))
    }

    @Test fun formats() {
        assertEquals("1h 20m", Logic.hm(80))
        assertEquals("2h", Logic.hm(120))
        assertEquals("45m", Logic.hm(45))
        assertEquals("07:05", Logic.clock(425))
    }
}
