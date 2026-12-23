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

class PlannerTest {
    private val subs = listOf(
        com.lakshya.exam.data.Subject(1, "Maths", 0, 120),
        com.lakshya.exam.data.Subject(2, "Science", 1, 125),
        com.lakshya.exam.data.Subject(3, "English", 2, null),
    )

    @org.junit.Test fun buildsEveryChosenDay() {
        val p = com.lakshya.exam.data.Planner.build(subs, examDay = 160, today = 100, days = setOf(1, 2, 3, 4, 5, 6), startMin = 18 * 60, dailyMin = 180, block = 60, breakMin = 10)
        org.junit.Assert.assertEquals(18, p.size)
        org.junit.Assert.assertEquals(setOf(1, 2, 3, 4, 5, 6), p.map { it.dow }.toSet())
        org.junit.Assert.assertEquals(18 * 60 + 70, p[1].start) // 60 min block + 10 min break
    }

    @org.junit.Test fun noSubjectTwiceInARow() {
        val p = com.lakshya.exam.data.Planner.build(subs, 160, 100, setOf(1), 9 * 60, 300)
        p.zipWithNext().forEach { (a, b) -> org.junit.Assert.assertNotEquals(a.subjectId, b.subjectId) }
    }

    @org.junit.Test fun closeToExamMeansMoreRevision() {
        val far = com.lakshya.exam.data.Planner.build(subs, 300, 100, (1..7).toSet(), 9 * 60, 240)
        val near = com.lakshya.exam.data.Planner.build(subs, 120, 100, (1..7).toSet(), 9 * 60, 240)
        val rev = { l: List<com.lakshya.exam.data.Slot> -> l.count { it.kind == com.lakshya.exam.data.Kind.REVISION } }
        org.junit.Assert.assertTrue(rev(near) > rev(far))
    }

    @org.junit.Test fun neverPastLateNight() {
        val p = com.lakshya.exam.data.Planner.build(subs, 160, 100, setOf(1), 21 * 60, 300)
        org.junit.Assert.assertTrue(p.all { it.end <= 23 * 60 + 30 })
    }

    @org.junit.Test fun leftoverBecomesShortBlock() {
        org.junit.Assert.assertEquals(listOf(60, 60, 30), com.lakshya.exam.data.Planner.blockLengths(150, 60))
        org.junit.Assert.assertEquals(listOf(45), com.lakshya.exam.data.Planner.blockLengths(45, 60))
    }
}

class BreakTest {
    @org.junit.Test fun longBreakEveryThird() {
        org.junit.Assert.assertEquals(listOf(10, 10, 20, 10, 10, 20), (1..6).map { com.lakshya.exam.data.Logic.breakMinutes(it, 10) })
    }

    @org.junit.Test fun plannerLeavesLongerBreakAfterThirdBlock() {
        val subs = listOf(com.lakshya.exam.data.Subject(1, "A", 0), com.lakshya.exam.data.Subject(2, "B", 1))
        val p = com.lakshya.exam.data.Planner.build(subs, 200, 100, setOf(1), 9 * 60, 200, 50, 10) // 4 x 50 min
        org.junit.Assert.assertEquals(listOf(540, 600, 660, 730), p.map { it.start })
    }

    @org.junit.Test fun nextTodaySkipsBlocksHalfOver() {
        val s = listOf(com.lakshya.exam.data.Slot(1, 3, 600, 50, 1), com.lakshya.exam.data.Slot(2, 3, 660, 50, 2))
        org.junit.Assert.assertEquals(1, com.lakshya.exam.data.Logic.nextToday(s, 3, 610)?.id)
        org.junit.Assert.assertEquals(2, com.lakshya.exam.data.Logic.nextToday(s, 3, 630)?.id)
        org.junit.Assert.assertNull(com.lakshya.exam.data.Logic.nextToday(s, 3, 700))
    }
}

class CarryTest {
    private val L = com.lakshya.exam.data.Logic
    @org.junit.Test fun defaultBreakIs15AndLongIs30() {
        org.junit.Assert.assertEquals(listOf(15, 15, 30), (1..3).map { L.breakMinutes(it) })
    }
    @org.junit.Test fun oneOffOnlyOnItsDay() {
        val s = listOf(com.lakshya.exam.data.Slot(1, 3, 600, 50, 1), com.lakshya.exam.data.Slot(2, 3, 900, 50, 1, onDay = 500))
        org.junit.Assert.assertEquals(2, L.slotsOn(s, 3, 500).size)
        org.junit.Assert.assertEquals(1, L.slotsOn(s, 3, 507).size)
        org.junit.Assert.assertEquals(1, L.slotsOn(s, 3).size)
    }
    @org.junit.Test fun laterTodayGoesAfterLastBlock() {
        val today = listOf(com.lakshya.exam.data.Slot(1, 3, 600, 50, 1), com.lakshya.exam.data.Slot(2, 3, 700, 50, 1))
        org.junit.Assert.assertEquals(765, L.laterToday(today, 680, 50, 15))   // after 11:40 block ends at 12:30 + 15
        org.junit.Assert.assertEquals(800, L.laterToday(today, 790, 50, 15))   // nothing later: now + ~5 min
        org.junit.Assert.assertNull(L.laterToday(today, 23 * 60, 50, 15))      // too late tonight
    }
    @org.junit.Test fun viewStates() {
        val b = com.lakshya.exam.data.Slot(1, 3, 600, 50, 1)
        org.junit.Assert.assertEquals(com.lakshya.exam.data.BlockView.UPCOMING, L.view(b, 0, 590))
        org.junit.Assert.assertEquals(com.lakshya.exam.data.BlockView.NOW, L.view(b, 0, 610))
        org.junit.Assert.assertEquals(com.lakshya.exam.data.BlockView.MISSED, L.view(b, 0, 660))
        org.junit.Assert.assertEquals(com.lakshya.exam.data.BlockView.DONE, L.view(b, 1, 660))
    }
}
