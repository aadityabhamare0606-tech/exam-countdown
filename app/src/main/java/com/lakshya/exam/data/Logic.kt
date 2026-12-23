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

    fun slotsOn(slots: List<Slot>, dow: Int): List<Slot> = slots.filter { it.dow == dow }.sortedBy { it.start }

    /** The next timetable block that starts after [now], with its start time. */
    fun nextSlot(slots: List<Slot>, now: LocalDateTime): Pair<Slot, LocalDateTime>? {
        if (slots.isEmpty()) return null
        for (add in 0..7) {
            val date = now.toLocalDate().plusDays(add.toLong())
            val dow = date.dayOfWeek.value
            slotsOn(slots, dow).forEach { s ->
                val at = date.atTime(s.start / 60, s.start % 60)
                if (at.isAfter(now)) return s to at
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

    /** 10-minute break, but a longer 20-minute one after every 3rd block of the day. */
    fun breakMinutes(blocksToday: Int): Int = if (blocksToday > 0 && blocksToday % 3 == 0) 20 else 10

    /** Today's next block that isn't already half over. */
    fun nextToday(slots: List<Slot>, dow: Int, nowMin: Int): Slot? =
        slotsOn(slots, dow).firstOrNull { it.start + it.minutes / 2 > nowMin }
}
