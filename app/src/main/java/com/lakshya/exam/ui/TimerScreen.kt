package com.lakshya.exam.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lakshya.exam.App
import com.lakshya.exam.R
import com.lakshya.exam.data.Logic
import com.lakshya.exam.timer.FocusTimer
import java.time.LocalDate


@Composable
fun TimerScreen(request: FocusRequest?, onRequestUsed: () -> Unit) {
    val ctx = LocalContext.current
    val store = App.store
    val subjects by store.subjects.collectAsState()
    val timer by store.timer.collectAsState()
    val sessions by store.sessions.collectAsState()
    val now by rememberTick()

    var subjectId by remember { mutableIntStateOf(subjects.firstOrNull()?.id ?: 0) }
    val focusDefault by store.focusMin.collectAsState()
    val breakBase by store.breakMin.collectAsState()
    var minutes by remember { mutableIntStateOf(store.focusMin.value) }
    var slotId by remember { mutableIntStateOf(-1) }
    LaunchedEffect(request) {
        if (request == null) return@LaunchedEffect
        // A tap on "next block" ends any break and (if asked) starts focusing straight away.
        if (timer?.rest == true) FocusTimer.stop(ctx)
        if (store.timer.value == null) {
            subjectId = request.subjectId
            minutes = request.minutes
            slotId = request.slot
            if (request.auto && store.subject(request.subjectId) != null) FocusTimer.start(ctx, request.subjectId, request.minutes, request.slot)
        }
        onRequestUsed()
    }

    // Fall back to the first subject if the picked one was deleted.
    if (subjects.none { it.id == subjectId }) subjects.firstOrNull()?.let { subjectId = it.id }
    val t = timer
    val running = t != null && !t.paused
    val activeSubject = store.subject(t?.subjectId ?: subjectId)
    val resting = t?.rest == true
    val accent = if (resting) C.Mint else C.accent(activeSubject?.color ?: 0)
    val remaining = t?.remaining(now) ?: minutes * 60_000L
    val total = (t?.plannedMin ?: minutes) * 60_000L
    val progress = 1f - remaining.toFloat() / total.coerceAtLeast(1)

    // Finish on screen the moment it hits zero.
    LaunchedEffect(running, remaining <= 0) { if (running && remaining <= 0) FocusTimer.complete(ctx) }

    // Focus mode: keep the screen on while the timer runs.
    val view = LocalView.current
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.tab_focus), color = C.Text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth())

        Spacer(Modifier.height(14.dp))
        // Subject picker (locked while a session runs)
        if (!resting) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            subjects.forEach { s ->
                Chip(s.name, (t?.subjectId ?: subjectId) == s.id, C.accent(s.color)) { if (t == null) subjectId = s.id }
            }
        }

        if (subjects.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.need_subject), color = C.Dim, fontSize = 14.sp, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = 14.dp.toPx()
                val tl = Offset(w / 2, w / 2)
                val sz = Size(size.width - w, size.height - w)
                drawArc(C.tint(0.08f), 0f, 360f, false, tl, sz, style = Stroke(w))
                if (t != null) drawArc(accent, -90f, 360f * progress.coerceIn(0.002f, 1f), false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val secs = (remaining + 999) / 1000
                Text("%02d:%02d".format(secs / 60, secs % 60), color = C.Text, fontSize = 64.sp, fontWeight = FontWeight.Thin)
                Text(
                    when {
                        t == null -> activeSubject?.name ?: ""
                        resting -> stringResource(R.string.break_label)
                        t.paused -> stringResource(R.string.paused)
                        else -> activeSubject?.name ?: ""
                    },
                    color = C.Dim,
                    fontSize = 16.sp,
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        if (t == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf(25, 50, 90) + focusDefault + minutes).distinct().sorted().forEach { m -> Chip("$m min", minutes == m, accent) { minutes = m } }
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.then_break, breakBase), color = C.Faint, fontSize = 13.sp)
        } else if (resting) {
            // One calm tip for the break.
            val tips = androidx.compose.ui.res.stringArrayResource(R.array.break_tips)
            Text(tips[(t.endAt / 60_000L % tips.size).toInt()], color = C.Dim, fontSize = 16.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.height(44.dp))
        } else {
            Spacer(Modifier.height(44.dp))
        }

        Spacer(Modifier.weight(1f))
        when {
            t == null -> BigButton("▶  " + stringResource(R.string.start_timer), accent, Modifier.fillMaxWidth(), enabled = activeSubject != null) {
                FocusTimer.start(ctx, subjectId, minutes, slotId)
                slotId = -1
            }
            resting -> BigButton(stringResource(R.string.skip_break), accent, Modifier.fillMaxWidth(), filled = false) { FocusTimer.stop(ctx) }
            else -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigButton(stringResource(if (t.paused) R.string.resume else R.string.pause), accent, Modifier.weight(1f)) {
                    if (t.paused) FocusTimer.resume(ctx) else FocusTimer.pause(ctx)
                }
                BigButton(stringResource(R.string.stop), accent, Modifier.weight(1f), filled = false) { FocusTimer.stop(ctx) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.today) + " · " + Logic.hm(Logic.minutesOn(sessions, LocalDate.now().toEpochDay())),
            color = C.Faint,
            fontSize = 14.sp,
        )
        Spacer(Modifier.height(18.dp))
    }
}
