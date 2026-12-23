package com.lakshya.exam.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lakshya.exam.App
import com.lakshya.exam.R
import com.lakshya.exam.data.Exam
import com.lakshya.exam.data.Logic
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onEdit: (Exam) -> Unit) {
    val store = App.store
    val exams by store.exams.collectAsState()
    val reminder by store.reminder.collectAsState()
    val studied by store.studied.collectAsState()
    val accent = C.accent(store.current()?.color ?: 0)
    val ctx = LocalContext.current
    val timeFmt = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(Icon.BACK, stringResource(R.string.back), onClick = onBack)
            Text(stringResource(R.string.settings), color = C.Text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 16.dp))
        }

        Spacer(Modifier.height(28.dp))
        Text(stringResource(R.string.my_exams), color = C.Dim, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        exams.forEach { e ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .glass()
                    .press(haptic = false) { onEdit(e) }
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(e.emoji, fontSize = 22.sp)
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(e.name, color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text(LocalDate.ofEpochDay(e.date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)), color = C.Faint, fontSize = 13.sp)
                }
                val left = Logic.daysLeft(e.date, LocalDate.now().toEpochDay())
                Text(if (left >= 0) "$left" else "✓", color = C.accent(e.color), fontSize = 22.sp, fontWeight = FontWeight.Light)
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.daily_reminder), color = C.Dim, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(stringResource(R.string.off), reminder < 0, accent) { store.setReminder(-1) }
            listOf(7 * 60, 18 * 60, 20 * 60, 22 * 60).forEach { m ->
                Chip(LocalTime.of(m / 60, m % 60).format(timeFmt), reminder == m, accent) { store.setReminder(m) }
            }
        }

        Spacer(Modifier.height(28.dp))
        Row(Modifier.fillMaxWidth().glass().padding(20.dp)) {
            Column(Modifier.weight(1f)) {
                Text("${studied.size}", color = C.Text, fontSize = 28.sp, fontWeight = FontWeight.Light)
                Text(stringResource(R.string.days_studied), color = C.Faint, fontSize = 13.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("🔥 ${Logic.best(studied)}", color = C.Text, fontSize = 28.sp, fontWeight = FontWeight.Light)
                Text(stringResource(R.string.best_streak), color = C.Faint, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(28.dp))
        Text(
            "Lakshya " + runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull().orEmpty(),
            color = C.Faint, fontSize = 12.sp,
        )
        Spacer(Modifier.height(40.dp))
    }
}
