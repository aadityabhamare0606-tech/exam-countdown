package com.lakshya.exam.ui

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lakshya.exam.App
import com.lakshya.exam.R
import com.lakshya.exam.data.Logic
import com.lakshya.exam.share.ShareCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun HomeScreen(onSettings: () -> Unit, onAdd: () -> Unit) {
    val ctx = LocalContext.current
    val store = App.store
    val exams by store.exams.collectAsState()
    val selected by store.selected.collectAsState()
    val studied by store.studied.collectAsState()
    val exam = exams.firstOrNull { it.id == selected } ?: exams.first()
    val accent = C.accent(exam.color)
    val today = LocalDate.now().toEpochDay()
    val left = Logic.daysLeft(exam.date, today)
    val doneToday = today in studied
    val streak = Logic.streak(studied, today)

    // Count up to the number when the screen opens: a small moment of delight.
    var target by remember(exam.id) { mutableIntStateOf(0) }
    LaunchedEffect(exam.id, left) { target = left.coerceAtLeast(0).toInt() }
    val shown by animateIntAsState(target, tween(900), label = "days")

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(0f to C.Ink, 0.55f to C.Ink2, 1f to accent.copy(alpha = 0.35f))),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    exams.forEach { e ->
                        Chip("${e.emoji} ${e.name}", e.id == exam.id, C.accent(e.color)) { store.select(e.id) }
                    }
                    IconButton(Icon.PLUS, stringResource(R.string.add_exam), onClick = onAdd)
                }
                Spacer(Modifier.width(10.dp))
                IconButton(Icon.SETTINGS, stringResource(R.string.settings), onClick = onSettings)
            }

            Spacer(Modifier.weight(1f))

            when {
                left > 0 -> {
                    Text(
                        "$shown",
                        fontSize = 150.sp,
                        fontWeight = FontWeight.Thin,
                        color = C.Text,
                        lineHeight = 150.sp,
                    )
                    Text(
                        stringResource(if (left == 1L) R.string.day_to else R.string.days_to, exam.name),
                        color = C.Dim,
                        fontSize = 20.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                left == 0L -> {
                    Text("🍀", fontSize = 90.sp)
                    Text(stringResource(R.string.exam_today), color = C.Text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                }
                else -> {
                    Text("✓", fontSize = 110.sp, color = C.Mint, fontWeight = FontWeight.Thin)
                    Text(stringResource(R.string.exam_done, exam.name), color = C.Dim, fontSize = 20.sp, textAlign = TextAlign.Center)
                }
            }
            if (left > 0) {
                // Live ticking time to exam day, like the big foreign countdown apps.
                val now by rememberTick()
                val examStart = LocalDate.ofEpochDay(exam.date).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                val secs = ((examStart - now) / 1000).coerceAtLeast(0) % 86_400
                Text(
                    "%02d:%02d:%02d".format(secs / 3600, secs % 3600 / 60, secs % 60),
                    color = accent,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                LocalDate.ofEpochDay(exam.date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)) +
                    if (exam.tentative) " · " + stringResource(R.string.may_change) else "",
                color = C.Faint,
                fontSize = 14.sp,
            )
            if (left in 0..2) {
                Spacer(Modifier.height(18.dp))
                Checklist(exam.id, accent)
            }

            Spacer(Modifier.weight(1f))

            // Streak + last 7 days
            Row(
                Modifier
                    .fillMaxWidth()
                    .glass()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (streak > 0) "🔥 $streak" else "🔥 0", color = C.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Logic.week(studied, today).forEachIndexed { i, on ->
                    Box(
                        Modifier
                            .padding(start = 8.dp)
                            .size(if (i == 6) 16.dp else 12.dp)
                            .background(if (on) accent else Color.White.copy(alpha = 0.12f), CircleShape),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            BigButton(
                text = stringResource(if (doneToday) R.string.done_today else R.string.studied_today),
                accent = accent,
                filled = !doneToday,
                modifier = Modifier.fillMaxWidth(),
            ) { store.setStudied(today, !doneToday) }

            if (left >= 0) {
                Text(
                    stringResource(R.string.share),
                    color = C.Dim,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .press { ShareCard.share(ctx, left, exam.name, streak, android.graphics.Color.argb(255, (accent.red * 255).toInt(), (accent.green * 255).toInt(), (accent.blue * 255).toInt())) }
                        .padding(16.dp),
                )
            } else {
                Spacer(Modifier.height(24.dp))
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}


@Composable
private fun rememberTick(): androidx.compose.runtime.State<Long> {
    val state = remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            state.longValue = System.currentTimeMillis()
            kotlinx.coroutines.delay(1_000)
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
    Column(
        Modifier
            .fillMaxWidth()
            .glass()
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Text(stringResource(R.string.checklist), color = C.Dim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 6.dp))
        items.forEachIndexed { i, res ->
            val on = i in done
            Row(
                Modifier
                    .fillMaxWidth()
                    .press { App.store.toggleCheck(examId, i) }
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(22.dp)
                        .background(if (on) accent else Color.White.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) { if (on) Text("✓", color = Color(0xFF120A02), fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                Text(stringResource(res), color = if (on) C.Faint else C.Text, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}
