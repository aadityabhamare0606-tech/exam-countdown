package com.lakshya.exam.data

import org.json.JSONArray
import org.json.JSONObject

/** A subject you study. [date] = its own exam day (epoch day), or null. */
data class Subject(val id: Int, val name: String, val color: Int, val date: Long? = null) {
    fun json(): JSONObject = JSONObject().put("id", id).put("n", name).put("c", color).apply { if (date != null) put("d", date) }
    companion object {
        fun of(o: JSONObject) = Subject(o.getInt("id"), o.getString("n"), o.optInt("c"), if (o.has("d")) o.getLong("d") else null)
    }
}

/** One finished focus session. */
data class Session(val day: Long, val subjectId: Int, val minutes: Int) {
    fun json(): JSONObject = JSONObject().put("d", day).put("s", subjectId).put("m", minutes)
    companion object { fun of(o: JSONObject) = Session(o.getLong("d"), o.getInt("s"), o.getInt("m")) }
}

/** A weekly timetable block. [dow] 1 = Monday ... 7 = Sunday; times are minutes after midnight. */
/** A timetable block. Repeats every week on [dow], unless [onDay] is set: then it's only on that date (a carried-forward block). */
data class Slot(val id: Int, val dow: Int, val start: Int, val minutes: Int, val subjectId: Int, val kind: Int = Kind.THEORY, val onDay: Long? = null) {
    val end get() = start + minutes
    fun json(): JSONObject = JSONObject().put("id", id).put("w", dow).put("st", start).put("m", minutes).put("s", subjectId).put("k", kind)
        .apply { if (onDay != null) put("od", onDay) }
    companion object {
        fun of(o: JSONObject) = Slot(o.getInt("id"), o.getInt("w"), o.getInt("st"), o.getInt("m"), o.getInt("s"), o.optInt("k", Kind.THEORY), if (o.has("od")) o.getLong("od") else null)
    }
}

/** What happened to a block on a given day. */
object Done {
    const val NONE = 0
    const val DONE = 1
    const val SKIPPED = 2
    const val MOVED = 3
}

/** How a block looks on Home right now. */
enum class BlockView { UPCOMING, NOW, MISSED, DONE, SKIPPED, MOVED }

/** What a study block is for. */
object Kind {
    const val THEORY = 0     // learn something new
    const val QUESTIONS = 1  // practise problems / past papers
    const val REVISION = 2   // go over it again
    val ALL = listOf(THEORY, QUESTIONS, REVISION)
}

/** The running focus timer. [endAt] when running; [remainingMs] when paused. */
/** rest = true while a break is counting down after a focus block. */
data class TimerState(val subjectId: Int, val plannedMin: Int, val endAt: Long, val remainingMs: Long, val paused: Boolean, val rest: Boolean = false, val slot: Int = -1) {
    fun json(): JSONObject = JSONObject().put("s", subjectId).put("p", plannedMin).put("e", endAt).put("r", remainingMs).put("z", paused).put("b", rest).put("sl", slot)
    fun remaining(now: Long): Long = if (paused) remainingMs else (endAt - now).coerceAtLeast(0)
    companion object {
        fun of(o: JSONObject) = TimerState(o.getInt("s"), o.getInt("p"), o.getLong("e"), o.getLong("r"), o.getBoolean("z"), o.optBoolean("b", false), o.optInt("sl", -1))
    }
}

internal fun <T> parseList(s: String?, f: (JSONObject) -> T): List<T> = runCatching {
    val a = JSONArray(s ?: "[]")
    (0 until a.length()).map { f(a.getJSONObject(it)) }
}.getOrDefault(emptyList())

internal fun <T> toJsonList(l: List<T>, f: (T) -> JSONObject): String = JSONArray().apply { l.forEach { put(f(it)) } }.toString()

/** Sensible starting subjects for each exam, so the user doesn't have to type them. */
fun defaultSubjects(exam: String): List<Pair<String, java.time.LocalDate?>> {
    val d = { m: Int, day: Int -> java.time.LocalDate.of(2027, m, day) }
    return when (exam) {
        "JEE Main", "JEE Advanced" -> listOf("Physics" to null, "Chemistry" to null, "Maths" to null)
        "NEET" -> listOf("Physics" to null, "Chemistry" to null, "Biology" to null)
        // CBSE 2027 date sheet (main papers)
        "Class 10 Boards" -> listOf("Maths" to d(2, 17), "Science" to d(2, 22), "English" to d(2, 26), "Social Science" to d(3, 8), "Hindi" to null)
        "Class 12 Boards" -> listOf("Physics" to null, "Chemistry" to null, "Maths" to null, "Biology" to null, "English" to null)
        "UPSC Prelims" -> listOf("Polity" to null, "History" to null, "Geography" to null, "Economy" to null, "Current Affairs" to null)
        "GATE" -> listOf("Core subject" to null, "Engineering Maths" to null, "Aptitude" to null)
        "CUET" -> listOf("English" to null, "Domain subject" to null, "General Test" to null)
        "SSC CGL", "Bank PO" -> listOf("Quant" to null, "Reasoning" to null, "English" to null, "GK" to null)
        "CAT" -> listOf("Quant" to null, "DILR" to null, "VARC" to null)
        "CA" -> listOf("Accounts" to null, "Law" to null, "Tax" to null)
        else -> listOf("Revision" to null, "Practice" to null)
    }
}
