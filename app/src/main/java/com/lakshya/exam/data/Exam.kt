package com.lakshya.exam.data

import org.json.JSONArray
import org.json.JSONObject

/** One exam you are counting down to. [date] is an epoch day. */
data class Exam(val id: Int, val name: String, val emoji: String, val date: Long, val color: Int) {
    fun toJson() = JSONObject().put("id", id).put("n", name).put("e", emoji).put("d", date).put("c", color)

    companion object {
        fun fromJson(o: JSONObject) = Exam(o.getInt("id"), o.getString("n"), o.optString("e", "📘"), o.getLong("d"), o.optInt("c", 0))
        fun listFrom(s: String?): List<Exam> = runCatching {
            val a = JSONArray(s ?: "[]")
            (0 until a.length()).map { fromJson(a.getJSONObject(it)) }
        }.getOrDefault(emptyList())
        fun listTo(l: List<Exam>): String = JSONArray().apply { l.forEach { put(it.toJson()) } }.toString()
    }
}

/** Popular Indian exams. The user picks the date, because official dates change every year. */
val PRESETS = listOf(
    "JEE Main" to "🧪", "JEE Advanced" to "⚛️", "NEET" to "🩺", "CUET" to "🎓",
    "Class 10 Boards" to "📘", "Class 12 Boards" to "📗", "UPSC Prelims" to "🏛️",
    "SSC CGL" to "📝", "Bank PO" to "🏦", "CAT" to "📈", "GATE" to "⚙️", "CA" to "📊",
)
