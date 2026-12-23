package com.lakshya.exam.data

import java.time.LocalDateTime

/** Pure logic, free of Android so it can be unit tested. */
object Logic {
    fun daysLeft(examDay: Long, today: Long): Long = examDay - today

    /** Days in a row ending today (or yesterday, if today isn't marked yet). */
    fun streak(days: Set<Long>, today: Long): Int {
        var d = if (today in days) today else today - 1
        var n = 0
        while (d in days) { n++; d-- }
        return n
    }

    fun best(days: Set<Long>): Int {
        var best = 0
        var run = 0
        var prev = Long.MIN_VALUE
        for (d in days.sorted()) {
            run = if (d == prev + 1) run + 1 else 1
            if (run > best) best = run
            prev = d
        }
        return best
    }

    /** Last 7 days, oldest first: true if studied. */
    fun week(days: Set<Long>, today: Long): List<Boolean> = (6 downTo 0).map { (today - it) in days }

    fun minutesOn(sessions: List<Session>, day: Long): Int = sessions.filter { it.day == day }.sumOf { it.minutes }

    /** Minutes per day for the last 7 days, oldest first. */
    fun weekMinutes(sessions: List<Session>, today: Long): List<Int> = (6 downTo 0).map { minutesOn(sessions, today - it) }

    fun perSubject(sessions: List<Session>): Map<Int, Int> = sessions.groupBy { it.subjectId }.mapValues { (_, v) -> v.sumOf { it.minutes } }

    /** Weekly blocks for this weekday, plus one-off blocks for [day] if given. */
    fun slotsOn(slots: List<Slot>, dow: Int, day: Long? = null): List<Slot> =
        slots.filter { (it.onDay == null && it.dow == dow) || (day != null && it.onDay == day) }.sortedBy { it.start }

    /** The next timetable block that starts after [now], with its start time. */
    fun nextSlot(slots: List<Slot>, now: LocalDateTime, skip: (Slot, Long) -> Boolean = { _, _ -> false }): Pair<Slot, LocalDateTime>? {
        if (slots.isEmpty()) return null
        for (add in 0..7) {
            val date = now.toLocalDate().plusDays(add.toLong())
            val dow = date.dayOfWeek.value
            slotsOn(slots, dow, date.toEpochDay()).forEach { s ->
                val at = date.atTime(s.start / 60, s.start % 60)
                if (at.isAfter(now) && !skip(s, date.toEpochDay())) return s to at
            }
        }
        return null
    }

    /** "1h 20m", "45m", "0m". */
    fun hm(min: Int): String = when {
        min >= 60 && min % 60 == 0 -> "${min / 60}h"
        min >= 60 -> "${min / 60}h ${min % 60}m"
        else -> "${min}m"
    }

    fun clock(min: Int): String = "%02d:%02d".format(min / 60 % 24, min % 60)

    /** Same line for everyone on the same day; changes every day. */
    fun lineOfDay(day: Long, count: Int): Int = Math.floorMod(day, count.toLong()).toInt()

    /** The student's break, but every 3rd one is longer (double, max 30 min) so the mind stays fresh. */
    fun breakMinutes(blocksToday: Int, base: Int = 15): Int =
        if (blocksToday > 0 && blocksToday % 3 == 0) (base * 2).coerceAtMost(30).coerceAtLeast(base) else base

    fun longBreak(base: Int) = (base * 2).coerceAtMost(30).coerceAtLeast(base)

    /** Today's next block that isn't already half over and isn't done/skipped/moved. */
    fun nextToday(slots: List<Slot>, dow: Int, nowMin: Int, day: Long? = null, state: (Slot) -> Int = { Done.NONE }): Slot? =
        slotsOn(slots, dow, day).firstOrNull { it.start + it.minutes / 2 > nowMin && state(it) == Done.NONE }

    fun view(s: Slot, state: Int, nowMin: Int): BlockView = when (state) {
        Done.DONE -> BlockView.DONE
        Done.SKIPPED -> BlockView.SKIPPED
        Done.MOVED -> BlockView.MOVED
        else -> when {
            nowMin >= s.end -> BlockView.MISSED
            nowMin >= s.start -> BlockView.NOW
            else -> BlockView.UPCOMING
        }
    }

    private const val LATEST = 23 * 60 + 30

    /** Start time for a block carried to later today, or null if it no longer fits. */
    fun laterToday(today: List<Slot>, nowMin: Int, minutes: Int, breakMin: Int): Int? {
        val afterNow = ((nowMin + 5 + 4) / 5) * 5
        val afterLast = today.filter { it.end > nowMin }.maxOfOrNull { it.end + breakMin } ?: 0
        val start = maxOf(afterNow, afterLast)
        return start.takeIf { it + minutes <= LATEST }
    }

    /** Start time for a block carried to tomorrow: after tomorrow's last block, or 18:00. */
    fun tomorrowStart(tomorrow: List<Slot>, minutes: Int, breakMin: Int): Int =
        (tomorrow.maxOfOrNull { it.end + breakMin } ?: 18 * 60).coerceAtMost(LATEST - minutes)
}
