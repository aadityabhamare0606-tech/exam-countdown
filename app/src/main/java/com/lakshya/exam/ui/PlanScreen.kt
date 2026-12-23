package com.lakshya.exam.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lakshya.exam.App
import com.lakshya.exam.R
import com.lakshya.exam.data.Kind
import com.lakshya.exam.data.Logic
import com.lakshya.exam.data.Planner
import com.lakshya.exam.data.Slot
import com.lakshya.exam.data.Subject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

val FOCUS_CHOICES = listOf(25, 40, 50, 60, 90)
val BREAK_CHOICES = listOf(5, 10, 15, 20)

@Composable
fun dayLetters() = stringResource(R.string.day_letters).split(",")

fun kindLabel(ctx: android.content.Context, kind: Int): String = ctx.getString(
    when (kind) { Kind.QUESTIONS -> R.string.kind_questions; Kind.REVISION -> R.string.kind_revision; else -> R.string.kind_theory },
)

@Composable
fun kindName(kind: Int) = stringResource(
    when (kind) { Kind.QUESTIONS -> R.string.kind_questions; Kind.REVISION -> R.string.kind_revision; else -> R.string.kind_theory },
)

/** Small label that says what a block is for. */
@Composable
fun KindTag(kind: Int) {
    val col = when (kind) { Kind.QUESTIONS -> C.accent(2); Kind.REVISION -> C.accent(1); else -> C.accent(4) }
    Text(
        kindName(kind),
        color = col,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.background(col.copy(alpha = 0.12f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanScreen() {
    val store = App.store
    val slots by store.slots.collectAsState()
    val subjects by store.subjects.collectAsState()
    val todayDow = LocalDate.now().dayOfWeek.value
    var day by remember { mutableIntStateOf(todayDow) }
    var editing by remember { mutableStateOf<Slot?>(null) }   // id -1 = new block
    var auto by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<Subject?>(null) }
    val letters = dayLetters()
    val accent = C.accents[0]

    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.timetable), color = C.Text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        if (slots.isEmpty()) {
            // First visit: two clear ways to start.
            ChoiceCard("✨", stringResource(R.string.auto_title), stringResource(R.string.auto_sub), accent, filled = true) { auto = true }
            Spacer(Modifier.height(12.dp))
            ChoiceCard("✏️", stringResource(R.string.own_title), stringResource(R.string.own_sub), accent, filled = false) {
                editing = Slot(-1, day, 18 * 60, store.focusMin.value, subjects.firstOrNull()?.id ?: 0)
            }
            Spacer(Modifier.height(18.dp))
            KindLegend()
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigButton("✨  " + stringResource(R.string.remake), accent, Modifier.weight(1f), filled = false) { auto = true }
                BigButton("+  " + stringResource(R.string.add_block_short), accent, Modifier.weight(1f), enabled = subjects.isNotEmpty()) {
                    editing = Slot(-1, day, (Logic.slotsOn(slots, day).lastOrNull()?.let { it.end + store.breakMin.value } ?: 18 * 60).coerceAtMost(22 * 60), store.focusMin.value, subjects.firstOrNull()?.id ?: 0)
                }
            }
            Spacer(Modifier.height(18.dp))

            // Week strip with the number of blocks per day
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                (1..7).forEach { d ->
                    val sel = d == day
                    val mins = slots.filter { it.dow == d }.sumOf { it.minutes }
                    Column(
                        Modifier
                            .size(width = 44.dp, height = 62.dp)
                            .background(if (sel) accent else C.tint(0.06f), RoundedCornerShape(16.dp))
                            .press { day = d },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(letters[d - 1], color = if (sel) C.OnAccent else if (d == todayDow) C.Text else C.Dim, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(if (mins > 0) "${mins / 60}h" else "–", color = if (sel) C.OnAccent.copy(alpha = 0.8f) else C.Faint, fontSize = 11.sp)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            val list = Logic.slotsOn(slots, day, if (day == todayDow) LocalDate.now().toEpochDay() else LocalDate.now().plusDays(((day - todayDow + 7) % 7).toLong()).toEpochDay())
            if (list.isEmpty()) Text(stringResource(R.string.no_blocks), color = C.Dim, fontSize = 15.sp, modifier = Modifier.padding(vertical = 18.dp))
            list.forEach { s ->
                val subj = store.subject(s.subjectId)
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp).glass(RoundedCornerShape(20.dp)).press { editing = s }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.width(52.dp)) {
                        Text(Logic.clock(s.start), color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(Logic.hm(s.minutes), color = C.Faint, fontSize = 12.sp)
                    }
                    Box(Modifier.padding(horizontal = 12.dp).size(width = 4.dp, height = 38.dp).background(C.accent(subj?.color ?: 0), RoundedCornerShape(2.dp)))
                    Column(Modifier.weight(1f)) {
                        Text(subj?.name ?: "—", color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KindTag(s.kind)
                            if (s.onDay != null) Text("  " + stringResource(R.string.carried), color = C.Faint, fontSize = 12.sp)
                        }
                    }
                    Text("›", color = C.Faint, fontSize = 22.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            KindLegend()
        }

        // Subjects, each with its own paper date
        Spacer(Modifier.height(30.dp))
        Text(stringResource(R.string.subjects), color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        val today = LocalDate.now().toEpochDay()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            subjects.forEach { s ->
                val suffix = s.date?.let { d -> if (d >= today) " · ${d - today}d" else " ✓" } ?: ""
                Chip(s.name + suffix, false, C.accent(s.color)) { editingSubject = s }
            }
            Chip("+ " + stringResource(R.string.subject), false, accent) { editingSubject = Subject(store.newSubjectId(), "", subjects.size) }
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.subject_hint), color = C.Faint, fontSize = 12.sp)
        Spacer(Modifier.height(32.dp))
    }

    editing?.let { SlotDialog(it) { editing = null } }
    if (auto) AutoPlanDialog(onDone = { d -> auto = false; if (d != null) day = d })
    editingSubject?.let { SubjectDialog(it) { editingSubject = null } }
}

@Composable
private fun ChoiceCard(icon: String, title: String, sub: String, accent: Color, filled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.fillMaxWidth()
            .then(if (filled) Modifier.background(accent, shape) else Modifier.glass(shape))
            .press(onClick = onClick)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(icon, fontSize = 26.sp)
        Column(Modifier.weight(1f).padding(start = 16.dp)) {
            Text(title, color = if (filled) C.OnAccent else C.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(sub, color = if (filled) C.OnAccent.copy(alpha = 0.82f) else C.Dim, fontSize = 14.sp, lineHeight = 19.sp)
        }
    }
}

/** One line so every student knows what the three kinds mean. */
@Composable
private fun KindLegend() {
    Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(18.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Kind.THEORY to R.string.kind_theory_hint, Kind.QUESTIONS to R.string.kind_questions_hint, Kind.REVISION to R.string.kind_revision_hint).forEach { (k, hint) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(92.dp)) { KindTag(k) }
                Text(stringResource(hint), color = C.Dim, fontSize = 13.sp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AutoPlanDialog(onDone: (Int?) -> Unit) {
    val store = App.store
    val subjects = store.subjects.value
    val exam = store.current()
    val today = LocalDate.now().toEpochDay()
    val left = exam?.let { it.date - today } ?: 60L
    var days by remember { mutableStateOf(setOf(1, 2, 3, 4, 5, 6)) }
    var start by remember { mutableIntStateOf(18 * 60) }
    var hours by remember { mutableIntStateOf((store.goal.value / 60).coerceIn(1, 8)) }
    var block by remember { mutableIntStateOf(store.focusMin.value) }
    var rest by remember { mutableIntStateOf(store.breakMin.value) }
    val accent = C.accents[0]
    val letters = dayLetters()
    val preview = Planner.build(subjects, exam?.date ?: (today + 60), today, days, start, hours * 60, block, rest, firstId = store.newSlotId())
    val hasPlan = store.slots.value.isNotEmpty()

    AlertDialog(
        onDismissRequest = { onDone(null) },
        containerColor = C.Ink2,
        title = { Text(stringResource(R.string.auto_title), color = C.Text, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Label2(stringResource(R.string.study_days))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    (1..7).forEach { d ->
                        val on = d in days
                        Box(
                            Modifier.size(34.dp).background(if (on) accent else C.tint(0.08f), CircleShape).press { days = if (on && days.size > 1) days - d else days + d },
                            contentAlignment = Alignment.Center,
                        ) { Text(letters[d - 1], color = if (on) C.OnAccent else C.Dim, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                Label2(stringResource(R.string.start_at))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(6, 9, 14, 16, 18, 20).forEach { h -> Chip(Logic.clock(h * 60), start == h * 60, accent) { start = h * 60 } }
                }
                Label2(stringResource(R.string.hours_day))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..8).forEach { h -> Chip("${h}h", hours == h, accent) { hours = h } }
                }
                Label2(stringResource(R.string.focus_len))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FOCUS_CHOICES.forEach { m -> Chip("$m min", block == m, accent) { block = m } }
                }
                Label2(stringResource(R.string.break_len))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BREAK_CHOICES.forEach { m -> Chip("$m min", rest == m, accent) { rest = m } }
                }
                Spacer(Modifier.height(16.dp))
                // Tell the student what the plan will focus on, in plain words.
                val focus = stringResource(when { left > 90 -> R.string.focus_theory; left > 30 -> R.string.focus_mix; else -> R.string.focus_revision })
                Text(stringResource(R.string.auto_preview, preview.size, focus), color = C.Dim, fontSize = 14.sp, lineHeight = 20.sp)
                if (hasPlan) {
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.auto_replace_note), color = C.Faint, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = preview.isNotEmpty(), onClick = {
                store.setFocusMin(block)
                store.setBreakMin(rest)
                // keep any carried (today-only) blocks, replace the weekly plan
                store.setSlots(store.slots.value.filter { it.onDay != null } + preview)
                onDone(LocalDate.now().dayOfWeek.value)
            }) { Text(stringResource(R.string.make_plan), color = accent, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = { onDone(null) }) { Text(stringResource(android.R.string.cancel), color = C.Dim) } },
    )
}

@Composable
private fun Label2(t: String) {
    Spacer(Modifier.height(16.dp))
    Text(t, color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(8.dp))
}

/** Add a new block (id -1) or edit/delete an existing one. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SlotDialog(initial: Slot, onDismiss: () -> Unit) {
    val store = App.store
    val subjects = store.subjects.value
    val isNew = initial.id < 0
    var subjectId by remember { mutableIntStateOf(initial.subjectId.takeIf { id -> subjects.any { it.id == id } } ?: subjects.firstOrNull()?.id ?: 0) }
    var kind by remember { mutableIntStateOf(initial.kind) }
    var length by remember { mutableIntStateOf(initial.minutes) }
    var days by remember { mutableStateOf(setOf(initial.dow)) }
    val time = rememberTimePickerState(initialHour = initial.start / 60, initialMinute = initial.start % 60, is24Hour = true)
    val letters = dayLetters()
    val accent = C.accent(store.subject(subjectId)?.color ?: 0)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Ink2,
        title = { Text(stringResource(if (isNew) R.string.add_block else R.string.edit_block), color = C.Text, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.forEach { s -> Chip(s.name, s.id == subjectId, C.accent(s.color)) { subjectId = s.id } }
                }
                Label2(stringResource(R.string.what_kind))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Kind.ALL.forEach { k -> Chip(kindName(k), kind == k, accent) { kind = k } }
                }
                Spacer(Modifier.height(14.dp))
                TimePicker(state = time)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (FOCUS_CHOICES + length).distinct().sorted().forEach { m -> Chip(Logic.hm(m), length == m, accent) { length = m } }
                }
                if (isNew) {
                    Label2(stringResource(R.string.repeat_on))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        (1..7).forEach { d ->
                            val on = d in days
                            Box(
                                Modifier.size(32.dp).background(if (on) accent else C.tint(0.08f), CircleShape).press { days = if (on && days.size > 1) days - d else days + d },
                                contentAlignment = Alignment.Center,
                            ) { Text(letters[d - 1], color = if (on) C.OnAccent else C.Dim, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                } else {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        stringResource(R.string.delete),
                        color = Color(0xFFE5484D),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.press { store.setSlots(store.slots.value.filter { it.id != initial.id }); onDismiss() }.padding(vertical = 6.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = subjects.isNotEmpty(), onClick = {
                val start = time.hour * 60 + time.minute
                val rest = store.slots.value.filter { it.id != initial.id }
                var id = store.newSlotId()
                val add = if (isNew) days.map { d -> Slot(id++, d, start, length, subjectId, kind) }
                else listOf(initial.copy(start = start, minutes = length, subjectId = subjectId, kind = kind))
                store.setSlots(rest + add)
                onDismiss()
            }) { Text(stringResource(R.string.save), color = accent, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel), color = C.Dim) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubjectDialog(initial: Subject, onDismiss: () -> Unit) {
    val store = App.store
    var name by remember { mutableStateOf(initial.name) }
    var date by remember { mutableStateOf(initial.date) }
    var picking by remember { mutableStateOf(false) }
    val accent = C.accent(initial.color)
    val isNew = store.subject(initial.id) == null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Ink2,
        title = { Text(stringResource(R.string.subject), color = C.Text, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Box(Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(14.dp)) {
                    if (name.isEmpty()) Text(stringResource(R.string.subject_name), color = C.Faint, fontSize = 16.sp)
                    BasicTextField(
                        value = name,
                        onValueChange = { if (it.length <= 22) name = it },
                        singleLine = true,
                        textStyle = TextStyle(color = C.Text, fontSize = 16.sp, fontFamily = Jakarta),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Chip(
                        date?.let { LocalDate.ofEpochDay(it).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)) } ?: stringResource(R.string.paper_date),
                        date != null,
                        accent,
                    ) { picking = true }
                    if (date != null) {
                        Spacer(Modifier.width(8.dp))
                        Text("✕", color = C.Dim, fontSize = 16.sp, modifier = Modifier.press { date = null }.padding(8.dp))
                    }
                }
                if (!isNew) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        stringResource(R.string.delete),
                        color = Color(0xFFE5484D),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.press { store.deleteSubject(initial.id); onDismiss() }.padding(vertical = 6.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                store.saveSubject(initial.copy(name = name.trim(), date = date))
                onDismiss()
            }) { Text(stringResource(R.string.save), color = accent, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel), color = C.Dim) } },
    )

    if (picking) {
        val minUtc = LocalDate.now().atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(date ?: LocalDate.now().plusMonths(1).toEpochDay()).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
            selectableDates = object : androidx.compose.material3.SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= minUtc
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay() }
                    picking = false
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(android.R.string.cancel)) } },
        ) { DatePicker(state = state, title = null, headline = null, showModeToggle = false) }
    }
}
