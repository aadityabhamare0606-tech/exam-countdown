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
import com.lakshya.exam.data.Logic
import com.lakshya.exam.data.Slot
import com.lakshya.exam.data.Subject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
private fun dayLetters() = stringResource(R.string.day_letters).split(",")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanScreen() {
    val store = App.store
    val slots by store.slots.collectAsState()
    val subjects by store.subjects.collectAsState()
    val todayDow = LocalDate.now().dayOfWeek.value
    var day by remember { mutableIntStateOf(todayDow) }
    var addingSlot by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<Subject?>(null) }
    val letters = dayLetters()
    val accent = C.accents[0]

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.timetable), color = C.Text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(16.dp))

        // Week strip
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            (1..7).forEach { d ->
                val sel = d == day
                val count = slots.count { it.dow == d }
                Column(
                    Modifier
                        .size(width = 42.dp, height = 58.dp)
                        .background(if (sel) accent else Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
                        .press { day = d },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(letters[d - 1], color = if (sel) Color(0xFF120A02) else if (d == todayDow) C.Text else C.Dim, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.size(6.dp).background(if (count > 0) (if (sel) Color(0xFF120A02) else accent) else Color.Transparent, CircleShape))
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        val list = Logic.slotsOn(slots, day)
        if (list.isEmpty()) {
            Text(stringResource(R.string.no_blocks), color = C.Dim, fontSize = 15.sp, modifier = Modifier.padding(vertical = 18.dp))
        }
        list.forEach { s ->
            val subj = store.subject(s.subjectId)
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp).glass(RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(width = 4.dp, height = 36.dp).background(C.accent(subj?.color ?: 0), RoundedCornerShape(2.dp)))
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(subj?.name ?: "", color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("${Logic.clock(s.start)} – ${Logic.clock(s.end)}", color = C.Faint, fontSize = 13.sp)
                }
                IconButton(Icon.CLOSE, stringResource(R.string.delete)) { store.setSlots(slots.filter { it.id != s.id }) }
            }
        }
        BigButton("+  " + stringResource(R.string.add_block), accent, Modifier.fillMaxWidth(), filled = false, enabled = subjects.isNotEmpty()) { addingSlot = true }

        // Subjects (with their own exam dates)
        Spacer(Modifier.height(30.dp))
        Text(stringResource(R.string.subjects), color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        val today = LocalDate.now().toEpochDay()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            subjects.forEach { s ->
                val suffix = s.date?.let { d -> if (d >= today) " · ${d - today}d" else " ✓" } ?: ""
                Chip(s.name + suffix, false, C.accent(s.color)) { editingSubject = s }
            }
            Chip("+ " + stringResource(R.string.subject), false, accent) {
                editingSubject = Subject(store.newSubjectId(), "", subjects.size)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.subject_hint), color = C.Faint, fontSize = 12.sp)
        Spacer(Modifier.height(32.dp))
    }

    if (addingSlot) AddSlotDialog(defaultDay = day, onDismiss = { addingSlot = false })
    editingSubject?.let { SubjectDialog(it) { editingSubject = null } }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddSlotDialog(defaultDay: Int, onDismiss: () -> Unit) {
    val store = App.store
    val subjects = store.subjects.value
    var subjectId by remember { mutableIntStateOf(subjects.firstOrNull()?.id ?: 0) }
    var length by remember { mutableIntStateOf(60) }
    var days by remember { mutableStateOf(setOf(defaultDay)) }
    val time = rememberTimePickerState(initialHour = 18, initialMinute = 0, is24Hour = true)
    val letters = dayLetters()
    val accent = C.accent(store.subject(subjectId)?.color ?: 0)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Ink2,
        title = { Text(stringResource(R.string.add_block), color = C.Text) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.forEach { s -> Chip(s.name, s.id == subjectId, C.accent(s.color)) { subjectId = s.id } }
                }
                Spacer(Modifier.height(14.dp))
                TimePicker(state = time)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30, 60, 90, 120).forEach { m -> Chip(Logic.hm(m), length == m, accent) { length = m } }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    (1..7).forEach { d ->
                        val on = d in days
                        Box(
                            Modifier.size(32.dp).background(if (on) accent else Color.White.copy(alpha = 0.08f), CircleShape)
                                .press { days = if (on && days.size > 1) days - d else days + d },
                            contentAlignment = Alignment.Center,
                        ) { Text(letters[d - 1], color = if (on) Color(0xFF120A02) else C.Dim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                var id = store.newSlotId()
                val start = time.hour * 60 + time.minute
                val added = days.map { d -> Slot(id++, d, start, length, subjectId) }
                store.setSlots(store.slots.value + added)
                onDismiss()
            }) { Text(stringResource(R.string.save), color = accent) }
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
        title = { Text(stringResource(R.string.subject), color = C.Text) },
        text = {
            Column {
                Box(Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(14.dp)) {
                    if (name.isEmpty()) Text(stringResource(R.string.subject_name), color = C.Faint, fontSize = 16.sp)
                    BasicTextField(
                        value = name,
                        onValueChange = { if (it.length <= 22) name = it },
                        singleLine = true,
                        textStyle = TextStyle(color = C.Text, fontSize = 16.sp),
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
                        color = Color(0xFFFF6B6B),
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
            }) { Text(stringResource(R.string.save), color = accent) }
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
