package com.lakshya.exam.data

import org.json.JSONArray
import org.json.JSONObject

/** One exam you are counting down to. [date] is an epoch day. */
data class Exam(val id: Int, val name: String, val emoji: String, val date: Long, val color: Int, val tentative: Boolean = false) {
    fun toJson() = JSONObject().put("id", id).put("n", name).put("e", emoji).put("d", date).put("c", color).put("t", tentative)

    companion object {
        fun fromJson(o: JSONObject) = Exam(o.getInt("id"), o.getString("n"), o.optString("e", "📘"), o.getLong("d"), o.optInt("c", 0), o.optBoolean("t", false))
        fun listFrom(s: String?): List<Exam> = runCatching {
            val a = JSONArray(s ?: "[]")
            (0 until a.length()).map { fromJson(a.getJSONObject(it)) }
        }.getOrDefault(emptyList())
        fun listTo(l: List<Exam>): String = JSONArray().apply { l.forEach { put(it.toJson()) } }.toString()
    }
}

/**
 * Popular Indian exams with the latest announced start date (checked 23 Dec 2026).
 * [date] null = not announced yet, the user picks. [tentative] = official but "may change".
 * Update these when new calendars come out.
 */
data class Preset(val name: String, val emoji: String, val date: java.time.LocalDate? = null, val tentative: Boolean = false)

val PRESETS = listOf(
    Preset("JEE Main", "🧪", java.time.LocalDate.of(2027, 1, 22), tentative = true), // NTA calendar, Session 1
    Preset("Class 10 Boards", "📘", java.time.LocalDate.of(2027, 2, 16)),          // CBSE date sheet
    Preset("Class 12 Boards", "📗", java.time.LocalDate.of(2027, 2, 16)),          // CBSE date sheet
    Preset("GATE", "⚙️", java.time.LocalDate.of(2027, 2, 6), tentative = true),     // IIT Madras
    Preset("UPSC Prelims", "🏛️", java.time.LocalDate.of(2027, 5, 23), tentative = true), // UPSC calendar 2027
    Preset("NEET", "🩺"),          // not announced yet
    Preset("JEE Advanced", "⚛️"),
    Preset("CUET", "🎓"),
    Preset("SSC CGL", "📝"),
    Preset("Bank PO", "🏦"),
    Preset("CAT", "📈"),
    Preset("CA", "📊"),
)
