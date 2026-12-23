package com.lakshya.exam.ui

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lakshya.exam.App
import com.lakshya.exam.R
import com.lakshya.exam.data.Exam
import com.lakshya.exam.data.PRESETS
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditExamScreen(initial: Exam?, first: Boolean, onDone: () -> Unit, onBack: () -> Unit) {
    val store = App.store
    val colorIndex = initial?.color ?: store.exams.value.size
    val accent = C.accent(colorIndex)
    val isPreset = PRESETS.any { it.first == initial?.name }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var emoji by remember { mutableStateOf(initial?.emoji ?: "") }
    var custom by remember { mutableStateOf(initial != null && !isPreset) }
    var date by remember { mutableStateOf(initial?.date?.let { LocalDate.ofEpochDay(it) }) }
    var picking by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val canSave = name.isNotBlank() && date != null

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        if (!first) IconButton(Icon.BACK, stringResource(R.string.back), onClick = onBack) else Spacer(Modifier.height(46.dp))
        Spacer(Modifier.height(24.dp))
        if (first) {
            Text("🎯", fontSize = 44.sp)
            Spacer(Modifier.height(8.dp))
        }
        Text(stringResource(R.string.which_exam), color = C.Text, fontSize = 30.sp, fontWeight = FontWeight.SemiBold)

        Spacer(Modifier.height(20.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PRESETS.forEach { (n, e) ->
                Chip("$e $n", !custom && name == n, accent) { custom = false; name = n; emoji = e }
            }
            Chip("✏️ " + stringResource(R.string.other), custom, accent) {
                custom = true
                if (PRESETS.any { it.first == name }) name = ""
                emoji = "✏️"
            }
        }
        if (custom) {
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .glass(RoundedCornerShape(18.dp))
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            ) {
                if (name.isEmpty()) Text(stringResource(R.string.exam_name), color = C.Faint, fontSize = 17.sp)
                BasicTextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) name = it },
                    singleLine = true,
                    textStyle = TextStyle(color = C.Text, fontSize = 17.sp),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(28.dp))
        Text(stringResource(R.string.exam_date), color = C.Dim, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        BigButton(
            text = date?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)) ?: stringResource(R.string.pick_date),
            accent = accent,
            filled = false,
            modifier = Modifier.fillMaxWidth(),
        ) { picking = true }

        Spacer(Modifier.height(36.dp))
        BigButton(stringResource(R.string.start), accent, Modifier.fillMaxWidth(), enabled = canSave) {
            store.save(Exam(initial?.id ?: store.newId(), name.trim(), emoji.ifBlank { "📘" }, date!!.toEpochDay(), colorIndex))
            onDone()
        }
        if (initial != null && store.exams.value.size > 1) {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.delete),
                    color = androidx.compose.ui.graphics.Color(0xFFFF6B6B),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .press { store.delete(initial.id); onDone() }
                        .padding(16.dp),
                )
            }
        }
        Spacer(Modifier.height(32.dp))
    }

    if (picking) {
        val minUtc = today.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (date ?: today.plusMonths(3)).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= minUtc
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    picking = false
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(android.R.string.cancel)) } },
        ) { DatePicker(state = state, title = null, headline = null, showModeToggle = false) }
    }
}
