package com.lakshya.exam.data

/**
 * Builds a weekly timetable for the student.
 * - Far from the exam: mostly new theory. Close to it: mostly questions and revision.
 * - Subjects whose own paper comes sooner get more blocks.
 * - No subject twice in a row on the same day (when there are 2+ subjects).
 */
object Planner {
    const val BREAK = 10
    const val LONG_BREAK = 20
    private const val LATEST_END = 23 * 60 + 30

    /** Share of Theory / Questions / Revision for this many days left. */
    fun mix(daysLeft: Long): IntArray = when {
        daysLeft > 90 -> intArrayOf(5, 3, 2)
        daysLeft > 30 -> intArrayOf(3, 4, 3)
        else -> intArrayOf(1, 4, 5)
    }

    /** How many blocks one day gets: full blocks, plus a shorter one if 30+ minutes are left over. */
    fun blockLengths(dailyMin: Int, block: Int): List<Int> {
        val l = MutableList(dailyMin / block) { block }
        val rest = dailyMin % block
        if (rest >= 30 || l.isEmpty()) l += rest.coerceAtLeast(30)
        return l
    }

    fun build(
        subjects: List<Subject>,
        examDay: Long,
        today: Long,
        days: Set<Int>,
        startMin: Int,
        dailyMin: Int,
        block: Int = 50,
        breakMin: Int = BREAK,
        firstId: Int = 1,
    ): List<Slot> {
        if (subjects.isEmpty() || days.isEmpty()) return emptyList()
        val kindPick = Smooth(mix(examDay - today).toList())
        val subjPick = Smooth(subjects.map { s ->
            val left = s.date?.let { it - today }
            when {
                left == null || left < 0 -> 2
                left <= 14 -> 4
                left <= 30 -> 3
                else -> 2
            }
        })
        var id = firstId
        val out = mutableListOf<Slot>()
        for (dow in (1..7).filter { it in days }) {
            var t = startMin
            var last = -1
            for ((k, len) in blockLengths(dailyMin, block).withIndex()) {
                if (t + len > LATEST_END) break
                var i = subjPick.next()
                if (i == last && subjects.size > 1) i = subjPick.next()
                last = i
                out += Slot(id++, dow, t, len, subjects[i].id, kindPick.next())
                t += len + if ((k + 1) % 3 == 0) Logic.longBreak(breakMin) else breakMin
            }
        }
        return out
    }

    /** Smooth weighted round-robin: spreads choices evenly by weight, always the same result. */
    private class Smooth(private val w: List<Int>) {
        private val cur = IntArray(w.size)
        private val total = w.sum()
        fun next(): Int {
            for (i in w.indices) cur[i] += w[i]
            val pick = cur.indices.maxBy { cur[it] }
            cur[pick] -= total
            return pick
        }
    }
}
