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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import android.content.Intent
import android.provider.Settings
import com.lakshya.exam.reminder.BrandFix
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeScreen(onEditExam: (Exam) -> Unit) {
    val ctx = LocalContext.current
    val store = App.store
    val name by store.name.collectAsState()
    val exams by store.exams.collectAsState()
    val sessions by store.sessions.collectAsState()
    val studied by store.studied.collectAsState()
    val goal by store.goal.collectAsState()
    val reminder by store.reminder.collectAsState()
    val subjects by store.subjects.collectAsState()
    val accent = C.accent(store.current()?.color ?: 0)
    val today = LocalDate.now().toEpochDay()

    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(18.dp))
        Text(name.ifBlank { stringResource(R.string.tab_me) }, color = C.Text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(16.dp))

        // Reminders can't reach a student who turned notifications off: show one tap to fix it.
        var notifOn by remember { mutableStateOf(NotificationManagerCompat.from(ctx).areNotificationsEnabled()) }
        val owner = LocalLifecycleOwner.current
        DisposableEffect(owner) {
            val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) notifOn = NotificationManagerCompat.from(ctx).areNotificationsEnabled() }
            owner.lifecycle.addObserver(obs)
            onDispose { owner.lifecycle.removeObserver(obs) }
        }
        if (!notifOn) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 12.dp).glass(RoundedCornerShape(18.dp)).press {
                    runCatching {
                        ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("🔕", fontSize = 20.sp)
                Text(stringResource(R.string.notif_off), color = C.Text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
                Text(stringResource(R.string.turn_on), color = accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Phones that kill background apps: one tap to keep reminders on time.
        val brand = remember { BrandFix.brand() }
        var brandDone by remember { mutableStateOf(BrandFix.done(ctx)) }
        if (brand != null && !brandDone && reminder >= 0) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 12.dp).glass(RoundedCornerShape(18.dp)).press {
                    BrandFix.open(ctx); brandDone = true
                }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("⏰", fontSize = 20.sp)
                Text(stringResource(R.string.brand_fix, brand), color = C.Text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
                Text(stringResource(R.string.turn_on), color = accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // This week
        val week = Logic.weekMinutes(sessions, today)
        val max = (week.maxOrNull() ?: 0).coerceAtLeast(goal).coerceAtLeast(1)
        val letters = stringResource(R.string.day_letters).split(",")
        Card(label = stringResource(R.string.this_week) + " · " + Logic.hm(week.sum())) {
            Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                week.forEachIndexed { i, m ->
                    val dow = LocalDate.ofEpochDay(today - 6 + i).dayOfWeek.value
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Box(
                            Modifier
                                .width(18.dp)
                                .height((100f * m / max).coerceAtLeast(4f).dp)
                                .background(if (m >= goal) accent else accent.copy(alpha = if (m > 0) 0.55f else 0.15f), RoundedCornerShape(6.dp)),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(letters[dow - 1], color = if (i == 6) C.Text else C.Faint, fontSize = 11.sp)
                    }
                }
            }
        }

        // Per subject
        val per = Logic.perSubject(sessions)
        if (per.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            val top = per.values.maxOrNull() ?: 1
            Card(label = stringResource(R.string.by_subject)) {
                subjects.filter { (per[it.id] ?: 0) > 0 }.sortedByDescending { per[it.id] }.forEach { s ->
                    val m = per[s.id] ?: 0
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(s.name, color = C.Text, fontSize = 15.sp, modifier = Modifier.width(110.dp))
                        Box(Modifier.weight(1f).height(8.dp).background(C.tint(0.08f), RoundedCornerShape(4.dp))) {
                            Box(Modifier.fillMaxWidth(m.toFloat() / top).height(8.dp).background(C.accent(s.color), RoundedCornerShape(4.dp)))
                        }
                        Text(Logic.hm(m), color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp))
                    }
                }
            }
        }

        // Today's sessions — remove one counted by mistake
        val todays = sessions.filter { it.day == today }
        if (todays.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Card(label = stringResource(R.string.today_sessions)) {
                todays.reversed().forEach { s ->
                    val subj = store.subject(s.subjectId)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.padding(end = 12.dp).width(8.dp).height(8.dp).background(C.accent(subj?.color ?: 0), RoundedCornerShape(4.dp)))
                        Text(subj?.name ?: "—", color = C.Text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text(Logic.hm(s.minutes), color = C.Dim, fontSize = 14.sp)
                        IconButton(Icon.CLOSE, stringResource(R.string.delete)) { store.removeSession(s) }
                    }
                }
            }
        }

        // Totals
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat(Logic.hm(sessions.sumOf { it.minutes }), stringResource(R.string.total_time), Modifier.weight(1f))
            Stat("${studied.size}", stringResource(R.string.days_studied), Modifier.weight(1f))
            Stat("🔥 ${Logic.best(studied)}", stringResource(R.string.best_streak), Modifier.weight(1f))
        }

        // Exams
        Spacer(Modifier.height(26.dp))
        Label(stringResource(R.string.my_exams))
        exams.forEach { e ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp).glass().press(haptic = false) { onEditExam(e) }.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(e.emoji, fontSize = 22.sp)
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(e.name, color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(LocalDate.ofEpochDay(e.date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)), color = C.Faint, fontSize = 13.sp)
                }
                val left = Logic.daysLeft(e.date, today)
                Text(if (left >= 0) "$left" else "✓", color = C.accent(e.color), fontSize = 22.sp, fontWeight = FontWeight.Light)
            }
        }
        BigButton("+  " + stringResource(R.string.add_exam), accent, Modifier.fillMaxWidth(), filled = false) { onEditExam(Exam(-1, "", "", 0, 0)) }

        // Settings
        Spacer(Modifier.height(26.dp))
        Label(stringResource(R.string.theme))
        ThemePicker(C.theme) { C.theme = it; store.setTheme(it) }
        Spacer(Modifier.height(20.dp))
        // Study rhythm: how long to focus, how long to rest
        Label(stringResource(R.string.rhythm))
        val focusMin by store.focusMin.collectAsState()
        val breakMin by store.breakMin.collectAsState()
        Text(stringResource(R.string.focus_len), color = C.Faint, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FOCUS_CHOICES.forEach { m -> Chip("$m min", focusMin == m, accent) { store.setFocusMin(m) } }
        }
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.break_len), color = C.Faint, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BREAK_CHOICES.forEach { m -> Chip("$m min", breakMin == m, accent) { store.setBreakMin(m) } }
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.rhythm_hint, com.lakshya.exam.data.Logic.longBreak(breakMin)), color = C.Faint, fontSize = 12.sp)
        Spacer(Modifier.height(20.dp))
        Label(stringResource(R.string.daily_goal))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(60, 120, 180, 240, 360, 480).forEach { m -> Chip(Logic.hm(m), goal == m, accent) { store.setGoal(m) } }
        }
        Spacer(Modifier.height(20.dp))
        Label(stringResource(R.string.daily_reminder))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(7 * 60, 18 * 60, 20 * 60, 22 * 60).forEach { m -> Chip(Logic.clock(m), reminder == m, accent) { store.setReminder(m) } }
            Chip(stringResource(R.string.off), reminder < 0, accent) { store.setReminder(-1) }
        }

        Spacer(Modifier.height(28.dp))
        Text(
            "Lakshya " + runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull().orEmpty() + " · " + stringResource(R.string.no_ads),
            color = C.Faint, fontSize = 12.sp,
        )
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun Label(text: String) {
    Text(text, color = C.Dim, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(modifier.glass().padding(14.dp)) {
        Text(value, color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Light, maxLines = 1)
        Text(label, color = C.Faint, fontSize = 12.sp, maxLines = 1)
    }
}
