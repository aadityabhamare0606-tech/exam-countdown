package com.lakshya.exam.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lakshya.exam.App
import com.lakshya.exam.R
import com.lakshya.exam.data.Logic
import com.lakshya.exam.data.BlockView
import com.lakshya.exam.data.Done
import com.lakshya.exam.share.ShareCard
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun HomeScreen(onAddExam: () -> Unit, onFocus: (FocusRequest?) -> Unit, onPlan: () -> Unit) {
    val ctx = LocalContext.current
    val store = App.store
    val name by store.name.collectAsState()
    val exams by store.exams.collectAsState()
    val selected by store.selected.collectAsState()
    val studied by store.studied.collectAsState()
    val sessions by store.sessions.collectAsState()
    val subjects by store.subjects.collectAsState()
    val slots by store.slots.collectAsState()
    val goal by store.goal.collectAsState()
    val exam = exams.firstOrNull { it.id == selected } ?: exams.firstOrNull()
    val accent = C.accent(exam?.color ?: 0)
    val today = LocalDate.now().toEpochDay()
    val todayMin = Logic.minutesOn(sessions, today)
    val streak = Logic.streak(studied, today)
    val lines = stringArrayResource(R.array.daily_lines)

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(14.dp))
        // Greeting + add exam
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(greetingFor(LocalTime.now().hour)), color = C.Faint, fontSize = 15.sp)
                Text(name.ifBlank { "Lakshya" }, color = C.Text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
            }
            IconButton(Icon.PLUS, stringResource(R.string.add_exam), onClick = onAddExam)
        }
        if (exams.size > 1) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                exams.forEach { e -> Chip("${e.emoji} ${e.name}", e.id == exam?.id, C.accent(e.color)) { store.select(e.id) } }
            }
        }

        Spacer(Modifier.height(18.dp))
        if (exam != null) Countdown(exam.id, exam.name, exam.date, exam.tentative, accent, streak) { left ->
            ShareCard.share(ctx, left, exam.name, streak, android.graphics.Color.argb(255, (accent.red * 255).toInt(), (accent.green * 255).toInt(), (accent.blue * 255).toInt()))
        }

        // Subject-wise exam dates (e.g. CBSE papers)
        val dated = subjects.filter { it.date != null && it.date >= today }.sortedBy { it.date }
        if (dated.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                dated.forEach { s ->
                    Column(Modifier.glass(RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text("${s.date!! - today}", color = C.accent(s.color), fontSize = 22.sp, fontWeight = FontWeight.Light)
                        Text(s.name, color = C.Dim, fontSize = 12.sp)
                    }
                }
            }
        }

        // Today: goal ring + streak + week
        Spacer(Modifier.height(12.dp))
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GoalRing(todayMin, goal, accent)
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Text(stringResource(R.string.today), color = C.Faint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("${Logic.hm(todayMin)} / ${Logic.hm(goal)}", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🔥 $streak", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(10.dp))
                        Logic.week(studied, today).forEachIndexed { i, on ->
                            Box(Modifier.padding(start = 5.dp).size(if (i == 6) 11.dp else 8.dp).background(if (on) accent else C.tint(0.12f), CircleShape))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            val done = today in studied
            Text(
                stringResource(if (done) R.string.done_today else R.string.mark_studied),
                color = if (done) C.Mint else C.Dim,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.press { store.setStudied(today, !done) }.padding(vertical = 4.dp),
            )
        }

        // Today's plan
        Spacer(Modifier.height(12.dp))
        TodayPlan(onFocus, onPlan)

        // Line of the day
        Spacer(Modifier.height(12.dp))
        Text(
            "“" + lines[Logic.lineOfDay(today, lines.size)] + "”",
            color = C.Dim,
            fontSize = 15.sp,
            fontStyle = FontStyle.Italic,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        )

        if (exam != null && Logic.daysLeft(exam.date, today) in 0..2) {
            Spacer(Modifier.height(8.dp))
            Checklist(exam.id, accent)
        }

        Spacer(Modifier.height(16.dp))
        BigButton("▶  " + stringResource(R.string.start_focus), accent, Modifier.fillMaxWidth()) { onFocus(null) }
        Spacer(Modifier.height(24.dp))
    }
}

private fun greetingFor(h: Int) = when (h) {
    in 4..11 -> R.string.good_morning
    in 12..16 -> R.string.good_afternoon
    else -> R.string.good_evening
}

@Composable
private fun Countdown(id: Int, name: String, date: Long, tentative: Boolean, accent: Color, streak: Int, onShare: (Long) -> Unit) {
    val today = LocalDate.now().toEpochDay()
    val left = Logic.daysLeft(date, today)
    var target by remember(id) { mutableIntStateOf(0) }
    LaunchedEffect(id, left) { target = left.coerceAtLeast(0).toInt() }
    val shown by animateIntAsState(target, tween(900), label = "days")

    Box(Modifier.fillMaxWidth().glass(RoundedCornerShape(28.dp)).padding(vertical = 22.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            when {
                left > 0 -> {
                    Text("$shown", fontSize = 104.sp, fontWeight = FontWeight.Thin, color = C.Text, lineHeight = 104.sp)
                    Text(stringResource(if (left == 1L) R.string.day_to else R.string.days_to, name), color = C.Dim, fontSize = 18.sp, textAlign = TextAlign.Center)
                    val now by rememberTick()
                    val start = LocalDate.ofEpochDay(date).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val secs = ((start - now) / 1000).coerceAtLeast(0) % 86_400
                    Text("%02d:%02d:%02d".format(secs / 3600, secs % 3600 / 60, secs % 60), color = accent, fontSize = 17.sp, fontFamily = FontFamily.Monospace)
                }
                left == 0L -> {
                    Text("🍀", fontSize = 72.sp)
                    Text(stringResource(R.string.exam_today), color = C.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                }
                else -> {
                    Text("✓", fontSize = 90.sp, color = C.Mint, fontWeight = FontWeight.Thin)
                    Text(stringResource(R.string.exam_done, name), color = C.Dim, fontSize = 18.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                LocalDate.ofEpochDay(date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)) +
                    if (tentative) " · " + stringResource(R.string.may_change) else "",
                color = C.Faint,
                fontSize = 13.sp,
            )
        }
        if (left >= 0) IconButton(Icon.SHARE, stringResource(R.string.share), Modifier.align(Alignment.TopEnd).padding(end = 12.dp)) { onShare(left) }
    }
}

@Composable
fun GoalRing(minutes: Int, goal: Int, accent: Color, size: Int = 64) {
    val p by animateFloatAsState((minutes.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f), tween(700), label = "goal")
    Box(Modifier.size(size.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 7.dp.toPx()
            val tl = Offset(w / 2, w / 2)
            val sz = Size(this.size.width - w, this.size.height - w)
            drawArc(C.tint(0.1f), 0f, 360f, false, tl, sz, style = Stroke(w))
            if (p > 0f) drawArc(accent, -90f, 360f * p, false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
        }
        Text(if (p >= 1f) "✓" else "${(p * 100).toInt()}%", color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun rememberTick(): State<Long> {
    val state = remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            state.longValue = System.currentTimeMillis()
            delay(1_000)
        }
    }
    return state
}

/** Shown in the last 2 days: tick off what to carry. */
@Composable
private fun Checklist(examId: Int, accent: Color) {
    val version by App.store.checksVersion.collectAsState()
    val done = remember(version, examId) { App.store.checks(examId) }
    val items = listOf(R.string.chk_admit, R.string.chk_id, R.string.chk_pens, R.string.chk_water, R.string.chk_early)
    Card(label = stringResource(R.string.checklist)) {
        items.forEachIndexed { i, res ->
            val on = i in done
            Row(Modifier.fillMaxWidth().press { App.store.toggleCheck(examId, i) }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(22.dp).background(if (on) accent else C.tint(0.1f), CircleShape), contentAlignment = Alignment.Center) {
                    if (on) Text("✓", color = C.OnAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Text(stringResource(res), color = if (on) C.Faint else C.Text, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}


/**
 * Today's blocks with their state. A block that passed without being done shows simple choices:
 * I did it / Later today / Tomorrow / Skip. Nothing is lost and the student never feels stuck.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun TodayPlan(onFocus: (FocusRequest?) -> Unit, onPlan: () -> Unit) {
    val store = App.store
    val slots by store.slots.collectAsState()
    val states by store.states.collectAsState()
    val breakMin by store.breakMin.collectAsState()
    val tick = rememberTick()
    val nowMin by remember { androidx.compose.runtime.derivedStateOf { java.time.Instant.ofEpochMilli(tick.value).atZone(ZoneId.systemDefault()).toLocalTime().let { it.hour * 60 + it.minute } } }
    val date = LocalDate.now()
    val today = date.toEpochDay()
    val list = Logic.slotsOn(slots, date.dayOfWeek.value, today)
    val stateOf = { sl: com.lakshya.exam.data.Slot -> states["$today:${sl.id}"] ?: Done.NONE }
    val done = list.count { stateOf(it) == Done.DONE }
    var open by remember { androidx.compose.runtime.mutableIntStateOf(-1) } // which missed block shows its choices

    Card(label = stringResource(R.string.todays_plan) + if (list.isNotEmpty()) "  ·  " + stringResource(R.string.done_count, done, list.size) else "") {
        if (list.isEmpty()) {
            Text(stringResource(R.string.no_plan), color = C.Dim, fontSize = 15.sp, modifier = Modifier.press(onClick = onPlan).padding(vertical = 4.dp))
            return@Card
        }
        list.forEach { s ->
            val subj = store.subject(s.subjectId)
            val col = C.accent(subj?.color ?: 0)
            val view = Logic.view(s, stateOf(s), nowMin)
            val faded = view == BlockView.DONE || view == BlockView.SKIPPED || view == BlockView.MOVED
            val shape = RoundedCornerShape(14.dp)
            Column(
                Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    .then(if (view == BlockView.NOW) Modifier.background(col.copy(alpha = 0.10f), shape) else Modifier)
                    .press {
                        when (view) {
                            BlockView.UPCOMING, BlockView.NOW -> onFocus(FocusRequest(s.subjectId, s.minutes.coerceAtMost(120), auto = view == BlockView.NOW, slot = s.id))
                            BlockView.MISSED -> open = if (open == s.id) -1 else s.id
                            else -> {}
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 9.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // state mark
                    Box(
                        Modifier.size(20.dp).background(
                            when (view) { BlockView.DONE -> C.Mint; BlockView.MISSED -> Color(0xFFE5484D).copy(alpha = 0.15f); else -> col.copy(alpha = if (faded) 0.25f else 0.18f) },
                            CircleShape,
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            when (view) { BlockView.DONE -> "✓"; BlockView.MISSED -> "!"; BlockView.SKIPPED -> "–"; BlockView.MOVED -> "→"; else -> "" },
                            color = when (view) { BlockView.DONE -> Color.White; BlockView.MISSED -> Color(0xFFE5484D); else -> C.Dim },
                            fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            subj?.name ?: "—",
                            color = if (faded) C.Faint else C.Text,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (view == BlockView.DONE) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                        )
                        Text(
                            "${Logic.clock(s.start)}–${Logic.clock(s.end)} · " + when (view) {
                                BlockView.NOW -> stringResource(R.string.now_label)
                                BlockView.MISSED -> stringResource(R.string.missed_label)
                                BlockView.SKIPPED -> stringResource(R.string.skipped_label)
                                BlockView.MOVED -> stringResource(R.string.moved_label)
                                BlockView.DONE -> stringResource(R.string.done_label)
                                else -> kindName(s.kind)
                            } + if (s.onDay != null) " · " + stringResource(R.string.carried) else "",
                            color = when (view) { BlockView.MISSED -> Color(0xFFE5484D); BlockView.NOW -> col; else -> C.Faint },
                            fontSize = 13.sp,
                        )
                    }
                    if (view == BlockView.UPCOMING || view == BlockView.NOW) {
                        Box(Modifier.size(34.dp).background(if (view == BlockView.NOW) col else col.copy(alpha = 0.14f), CircleShape), contentAlignment = Alignment.Center) {
                            Text("▶", color = if (view == BlockView.NOW) Color.White else col, fontSize = 13.sp)
                        }
                    }
                }
                // Choices for a missed block
                if (view == BlockView.MISSED && open == s.id) {
                    Spacer(Modifier.height(10.dp))
                    val later = Logic.laterToday(Logic.slotsOn(slots, date.dayOfWeek.value, today), nowMin, s.minutes, breakMin)
                    androidx.compose.foundation.layout.FlowRow(
                        Modifier.padding(start = 32.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Chip(stringResource(R.string.act_done), false, C.Mint) {
                            store.addSession(com.lakshya.exam.data.Session(today, s.subjectId, s.minutes))
                            store.setState(today, s.id, Done.DONE); open = -1
                        }
                        if (later != null) Chip(stringResource(R.string.act_later, Logic.clock(later)), false, col) {
                            store.setSlots(store.slots.value + s.copy(id = store.newSlotId(), start = later, onDay = today, dow = date.dayOfWeek.value))
                            store.setState(today, s.id, Done.MOVED); open = -1
                        }
                        Chip(stringResource(R.string.act_tomorrow), false, col) {
                            val t = date.plusDays(1)
                            val start = Logic.tomorrowStart(Logic.slotsOn(store.slots.value, t.dayOfWeek.value, t.toEpochDay()), s.minutes, breakMin)
                            store.setSlots(store.slots.value + s.copy(id = store.newSlotId(), start = start, onDay = t.toEpochDay(), dow = t.dayOfWeek.value))
                            store.setState(today, s.id, Done.MOVED); open = -1
                        }
                        Chip(stringResource(R.string.act_skip), false, C.Faint) { store.setState(today, s.id, Done.SKIPPED); open = -1 }
                    }
                }
            }
        }
        val missed = list.count { Logic.view(it, stateOf(it), nowMin) == BlockView.MISSED }
        if (missed > 0 && open == -1) {
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.missed_hint), color = C.Faint, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
        }
    }
}
