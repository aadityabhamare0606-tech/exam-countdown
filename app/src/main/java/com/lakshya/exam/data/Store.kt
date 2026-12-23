package com.lakshya.exam.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Everything the app saves: exams, the selected one, study days and the reminder time. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("lakshya", Context.MODE_PRIVATE)

    private val _exams = MutableStateFlow(Exam.listFrom(prefs.getString("exams", null)))
    val exams: StateFlow<List<Exam>> = _exams

    private val _selected = MutableStateFlow(prefs.getInt("selected", -1))
    val selected: StateFlow<Int> = _selected

    private val _studied = MutableStateFlow(prefs.getStringSet("studied", emptySet())!!.mapNotNull { it.toLongOrNull() }.toSet())
    val studied: StateFlow<Set<Long>> = _studied

    /** Minutes after midnight for the daily reminder, -1 = off. */
    private val _reminder = MutableStateFlow(prefs.getInt("reminder", 20 * 60))
    val reminder: StateFlow<Int> = _reminder

    var onChange: () -> Unit = {}

    fun current(): Exam? = _exams.value.firstOrNull { it.id == _selected.value } ?: _exams.value.firstOrNull()

    fun save(e: Exam) {
        val list = _exams.value.filter { it.id != e.id } + e
        _exams.value = list.sortedBy { it.date }
        prefs.edit().putString("exams", Exam.listTo(_exams.value)).apply()
        select(e.id)
    }

    fun delete(id: Int) {
        _exams.value = _exams.value.filter { it.id != id }
        prefs.edit().putString("exams", Exam.listTo(_exams.value)).apply()
        if (_selected.value == id) select(_exams.value.firstOrNull()?.id ?: -1) else onChange()
    }

    fun select(id: Int) {
        _selected.value = id
        prefs.edit().putInt("selected", id).apply()
        onChange()
    }

    fun newId(): Int = (_exams.value.maxOfOrNull { it.id } ?: 0) + 1

    @Synchronized
    fun setStudied(day: Long, on: Boolean) {
        val next = if (on) _studied.value + day else _studied.value - day
        _studied.value = next
        prefs.edit().putStringSet("studied", next.map { it.toString() }.toSet()).apply()
        onChange()
    }

    /** Exam-day checklist: ticked item indexes for one exam. */
    private val _checks = MutableStateFlow(0)
    val checksVersion: StateFlow<Int> = _checks
    fun checks(examId: Int): Set<Int> = prefs.getStringSet("chk_$examId", emptySet())!!.mapNotNull { it.toIntOrNull() }.toSet()
    fun toggleCheck(examId: Int, item: Int) {
        val cur = checks(examId)
        val next = if (item in cur) cur - item else cur + item
        prefs.edit().putStringSet("chk_$examId", next.map { it.toString() }.toSet()).apply()
        _checks.value++
    }

    fun setReminder(min: Int) {
        _reminder.value = min
        prefs.edit().putInt("reminder", min).apply()
        onChange()
    }
}
