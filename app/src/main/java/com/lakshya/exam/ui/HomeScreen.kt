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
            .background(Brush.verticalGradient(0f to C.Ink, 0.6f to C.Ink2, 1f to accent.copy(alpha = 0.18f)))
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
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
                            Box(Modifier.padding(start = 5.dp).size(if (i == 6) 11.dp else 8.dp).background(if (on) accent else Color.White.copy(alpha = 0.12f), CircleShape))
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
        val todaySlots = Logic.slotsOn(slots, LocalDate.now().dayOfWeek.value)
        Card(label = stringResource(R.string.todays_plan)) {
            if (todaySlots.isEmpty()) {
                Text(stringResource(R.string.no_plan), color = C.Dim, fontSize = 15.sp, modifier = Modifier.press(onClick = onPlan).padding(vertical = 4.dp))
            } else {
                val nowMin = LocalTime.now().let { it.hour * 60 + it.minute }
                todaySlots.forEach { s ->
                    val subj = store.subject(s.subjectId)
                    val past = s.end <= nowMin
                    Row(
                        Modifier.fillMaxWidth().press { onFocus(FocusRequest(s.subjectId, s.minutes.coerceAtMost(90))) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(10.dp).background(C.accent(subj?.color ?: 0).copy(alpha = if (past) 0.35f else 1f), CircleShape))
                        Text(
                            "${Logic.clock(s.start)}  ${subj?.name ?: ""}",
                            color = if (past) C.Faint else C.Text,
                            fontSize = 16.sp,
                            modifier = Modifier.weight(1f).padding(start = 12.dp),
                        )
                        Text(Logic.hm(s.minutes), color = C.Faint, fontSize = 13.sp)
                        if (!past) Text("  ▶", color = C.accent(subj?.color ?: 0), fontSize = 14.sp)
                    }
                }
            }
        }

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
            drawArc(Color.White.copy(alpha = 0.1f), 0f, 360f, false, tl, sz, style = Stroke(w))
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
                Box(Modifier.size(22.dp).background(if (on) accent else Color.White.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                    if (on) Text("✓", color = Color(0xFF120A02), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Text(stringResource(res), color = if (on) C.Faint else C.Text, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}
