package com.lakshya.exam.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject

/** Everything the app saves, in one place. Each list is a StateFlow so screens update by themselves. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("lakshya", Context.MODE_PRIVATE)
    var onChange: () -> Unit = {}

    // Profile
    private val _name = MutableStateFlow(prefs.getString("name", "") ?: "")
    val name: StateFlow<String> = _name
    private val _goal = MutableStateFlow(prefs.getInt("goal", 240)) // daily study goal, minutes
    val goal: StateFlow<Int> = _goal
    private val _onboarded = MutableStateFlow(prefs.getBoolean("onboarded", prefs.contains("exams")))
    val onboarded: StateFlow<Boolean> = _onboarded

    private val _theme = MutableStateFlow(
        if (prefs.contains("look")) prefs.getInt("look", 0) else if (prefs.getInt("theme", 0) >= 2) 1 else 0,
    )
    val theme: StateFlow<Int> = _theme
    fun setTheme(v: Int) { _theme.value = v; prefs.edit().putInt("look", v).apply() }

    fun setName(v: String) { _name.value = v; prefs.edit().putString("name", v).apply() }
    private val _focus = MutableStateFlow(prefs.getInt("focus", 50))
    val focusMin: StateFlow<Int> = _focus
    fun setFocusMin(v: Int) { _focus.value = v; prefs.edit().putInt("focus", v).apply() }

    private val _break = MutableStateFlow(prefs.getInt("break", 15))
    val breakMin: StateFlow<Int> = _break
    fun setBreakMin(v: Int) { _break.value = v; prefs.edit().putInt("break", v).apply() }

    fun setGoal(v: Int) { _goal.value = v; prefs.edit().putInt("goal", v).apply() }
    fun finishOnboarding() { _onboarded.value = true; prefs.edit().putBoolean("onboarded", true).apply(); onChange() }

    // Exams
    private val _exams = MutableStateFlow(Exam.listFrom(prefs.getString("exams", null)))
    val exams: StateFlow<List<Exam>> = _exams
    private val _selected = MutableStateFlow(prefs.getInt("selected", -1))
    val selected: StateFlow<Int> = _selected

    fun current(): Exam? = _exams.value.firstOrNull { it.id == _selected.value } ?: _exams.value.firstOrNull()

    fun save(e: Exam) {
        val first = _exams.value.isEmpty()
        _exams.value = (_exams.value.filter { it.id != e.id } + e).sortedBy { it.date }
        prefs.edit().putString("exams", Exam.listTo(_exams.value)).apply()
        if (first && _subjects.value.isEmpty()) {
            defaultSubjects(e.name).forEachIndexed { i, (n, d) -> saveSubject(Subject(i + 1, n, i, d?.toEpochDay())) }
        }
        select(e.id)
    }

    fun delete(id: Int) {
        _exams.value = _exams.value.filter { it.id != id }
        prefs.edit().putString("exams", Exam.listTo(_exams.value)).apply()
        if (_selected.value == id) select(_exams.value.firstOrNull()?.id ?: -1) else onChange()
    }

    fun select(id: Int) { _selected.value = id; prefs.edit().putInt("selected", id).apply(); onChange() }
    fun newId(): Int = (_exams.value.maxOfOrNull { it.id } ?: 0) + 1

    // Subjects
    private val _subjects = MutableStateFlow(parseList(prefs.getString("subjects", null), Subject::of))
    val subjects: StateFlow<List<Subject>> = _subjects
    fun subject(id: Int): Subject? = _subjects.value.firstOrNull { it.id == id }
    fun newSubjectId(): Int = (_subjects.value.maxOfOrNull { it.id } ?: 0) + 1
    fun saveSubject(s: Subject) {
        val list = _subjects.value.toMutableList()
        val i = list.indexOfFirst { it.id == s.id }
        if (i >= 0) list[i] = s else list += s
        _subjects.value = list
        prefs.edit().putString("subjects", toJsonList(list) { it.json() }).apply()
    }
    fun deleteSubject(id: Int) {
        _subjects.value = _subjects.value.filter { it.id != id }
        prefs.edit().putString("subjects", toJsonList(_subjects.value) { it.json() }).apply()
        setSlots(_slots.value.filter { it.subjectId != id })
    }

    // Timetable
    // One-off (carried) blocks from past days are dropped on start.
    private val _slots = MutableStateFlow(
        parseList(prefs.getString("slots", null), Slot::of).filter { it.onDay == null || it.onDay >= java.time.LocalDate.now().toEpochDay() },
    )

    /** Block states per day: "day:slotId" -> Done.*. Older than 30 days is forgotten. */
    private val _states = MutableStateFlow(
        runCatching {
            val o = org.json.JSONObject(prefs.getString("bstates", "{}")!!)
            val min = java.time.LocalDate.now().toEpochDay() - 30
            o.keys().asSequence().filter { it.substringBefore(':').toLongOrNull()?.let { d -> d >= min } == true }.associateWith { o.getInt(it) }
        }.getOrDefault(emptyMap()),
    )
    val states: StateFlow<Map<String, Int>> = _states
    fun state(day: Long, slotId: Int): Int = _states.value["$day:$slotId"] ?: Done.NONE

    @Synchronized
    fun setState(day: Long, slotId: Int, v: Int) {
        _states.value = _states.value + ("$day:$slotId" to v)
        prefs.edit().putString("bstates", org.json.JSONObject(_states.value).toString()).apply()
        onChange()
    }
    val slots: StateFlow<List<Slot>> = _slots
    fun newSlotId(): Int = (_slots.value.maxOfOrNull { it.id } ?: 0) + 1
    fun setSlots(l: List<Slot>) {
        _slots.value = l.sortedWith(compareBy({ it.dow }, { it.start }))
        prefs.edit().putString("slots", toJsonList(_slots.value) { it.json() }).apply()
        onChange()
    }

    // Study log
    private val _sessions = MutableStateFlow(parseList(prefs.getString("sessions", null), Session::of))
    val sessions: StateFlow<List<Session>> = _sessions
    private val _studied = MutableStateFlow(prefs.getStringSet("studied", emptySet())!!.mapNotNull { it.toLongOrNull() }.toSet())
    val studied: StateFlow<Set<Long>> = _studied

    @Synchronized
    fun addSession(s: Session) {
        _sessions.value = _sessions.value + s
        prefs.edit().putString("sessions", toJsonList(_sessions.value) { it.json() }).apply()
        if (Logic.minutesOn(_sessions.value, s.day) >= 10) setStudied(s.day, true) else onChange()
    }

    /** Remove a session counted by mistake. */
    @Synchronized
    fun removeSession(s: Session) {
        val i = _sessions.value.indexOf(s)
        if (i < 0) return
        _sessions.value = _sessions.value.toMutableList().also { it.removeAt(i) }
        prefs.edit().putString("sessions", toJsonList(_sessions.value) { it.json() }).apply()
        onChange()
    }

    @Synchronized
    fun setStudied(day: Long, on: Boolean) {
        val next = if (on) _studied.value + day else _studied.value - day
        _studied.value = next
        prefs.edit().putStringSet("studied", next.map { it.toString() }.toSet()).apply()
        onChange()
    }

    // Focus timer
    private val _timer = MutableStateFlow(prefs.getString("timer", null)?.let { runCatching { TimerState.of(JSONObject(it)) }.getOrNull() })
    val timer: StateFlow<TimerState?> = _timer
    @Synchronized
    fun setTimer(t: TimerState?) {
        _timer.value = t
        prefs.edit().apply { if (t == null) remove("timer") else putString("timer", t.json().toString()) }.apply()
    }

    // Daily reminder, minutes after midnight (-1 = off)
    private val _reminder = MutableStateFlow(prefs.getInt("reminder", 20 * 60))
    val reminder: StateFlow<Int> = _reminder
    fun setReminder(min: Int) { _reminder.value = min; prefs.edit().putInt("reminder", min).apply(); onChange() }

    // Exam-day checklist
    private val _checks = MutableStateFlow(0)
    val checksVersion: StateFlow<Int> = _checks
    fun checks(examId: Int): Set<Int> = prefs.getStringSet("chk_$examId", emptySet())!!.mapNotNull { it.toIntOrNull() }.toSet()
    fun toggleCheck(examId: Int, item: Int) {
        val cur = checks(examId)
        val next = if (item in cur) cur - item else cur + item
        prefs.edit().putStringSet("chk_$examId", next.map { it.toString() }.toSet()).apply()
        _checks.value++
    }
}
