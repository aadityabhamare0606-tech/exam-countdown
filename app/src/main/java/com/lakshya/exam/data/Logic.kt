package com.lakshya.exam.data

/** Pure date logic, kept free of Android so it can be unit tested. */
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
}
