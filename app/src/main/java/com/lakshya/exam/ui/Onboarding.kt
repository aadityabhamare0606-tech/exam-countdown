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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lakshya.exam.App
import com.lakshya.exam.R
import com.lakshya.exam.data.Logic

/** Three quick questions: your name, your exam, your daily goal. */
@Composable
fun OnboardingFlow(onDone: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    when (step) {
        0 -> IntroStep { step = 1 }
        1 -> NameStep { step = 2 }
        2 -> EditExamScreen(null, first = true, onDone = { step = 3 }, onBack = { step = 1 }, stepLabel = "2 / 3")
        else -> GoalStep(onDone)
    }
}

/** First screen: why this is the only app a student needs. */
@Composable
private fun IntroStep(onNext: () -> Unit) {
    val accent = C.accents[0]
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(56.dp))
            Text("🎯", fontSize = 52.sp)
            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.intro_title), color = C.Text, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 40.sp)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.intro_sub), color = C.Dim, fontSize = 17.sp, lineHeight = 24.sp)
            Spacer(Modifier.height(32.dp))
            listOf(
                Triple(Icon.HOME, R.string.intro_1, R.string.intro_1s),
                Triple(Icon.PLAN, R.string.intro_2, R.string.intro_2s),
                Triple(Icon.TIMER, R.string.intro_3, R.string.intro_3s),
                Triple(Icon.ME, R.string.intro_4, R.string.intro_4s),
            ).forEach { (icon, t, sub) ->
                Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).background(accent.copy(alpha = 0.12f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        androidx.compose.foundation.Canvas(Modifier.size(22.dp)) { drawTab(icon, accent, 2.dp.toPx()) }
                    }
                    Column(Modifier.padding(start = 16.dp)) {
                        Text(stringResource(t), color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(stringResource(sub), color = C.Dim, fontSize = 14.sp, lineHeight = 19.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        BigButton(stringResource(R.string.get_started), accent, Modifier.fillMaxWidth(), onClick = onNext)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.intro_free), color = C.Faint, fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun StepDots(current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) { i ->
            Box(Modifier.size(if (i == current) 22.dp else 8.dp, 8.dp).background(if (i <= current) C.accents[0] else C.tint(0.15f), CircleShape))
        }
    }
}

@Composable
private fun NameStep(onNext: () -> Unit) {
    var name by remember { mutableStateOf(App.store.name.value) }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 24.dp),
    ) {
      // Content scrolls; the Next button stays pinned above the keyboard, even on small phones.
      Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(40.dp))
        StepDots(0)
        Spacer(Modifier.height(56.dp))
        Text("🎯", fontSize = 56.sp)
        Spacer(Modifier.height(12.dp))
        Text("Lakshya", color = C.Text, fontSize = 40.sp, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.tagline), color = C.Dim, fontSize = 17.sp)
        Spacer(Modifier.height(36.dp))
        Text(stringResource(R.string.ask_name), color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().glass(RoundedCornerShape(18.dp)).padding(horizontal = 18.dp, vertical = 18.dp)) {
            if (name.isEmpty()) Text(stringResource(R.string.your_name), color = C.Faint, fontSize = 18.sp)
            BasicTextField(
                value = name,
                onValueChange = { if (it.length <= 20) name = it },
                singleLine = true,
                textStyle = TextStyle(color = C.Text, fontSize = 18.sp, fontFamily = Jakarta),
                cursorBrush = SolidColor(C.accents[0]),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (name.isNotBlank()) { App.store.setName(name.trim()); onNext() } }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(16.dp))
      }
        Spacer(Modifier.height(12.dp))
        BigButton(stringResource(R.string.next), C.accents[0], Modifier.fillMaxWidth(), enabled = name.isNotBlank()) {
            App.store.setName(name.trim())
            onNext()
        }
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalStep(onDone: () -> Unit) {
    val store = App.store
    var goal by remember { mutableIntStateOf(store.goal.value) }
    var reminder by remember { mutableIntStateOf(store.reminder.value) }
    val accent = C.accent(store.current()?.color ?: 0)
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(48.dp))
        StepDots(2)
        Spacer(Modifier.height(40.dp))
        Text(stringResource(R.string.ask_goal), color = C.Text, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(16.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(60, 120, 180, 240, 360, 480).forEach { m -> Chip(Logic.hm(m), goal == m, accent) { goal = m } }
        }
        Spacer(Modifier.height(36.dp))
        Text(stringResource(R.string.ask_reminder), color = C.Text, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(16.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(7 * 60, 18 * 60, 20 * 60, 22 * 60).forEach { m -> Chip(Logic.clock(m), reminder == m, accent) { reminder = m } }
            Chip(stringResource(R.string.off), reminder < 0, accent) { reminder = -1 }
        }
        Spacer(Modifier.height(36.dp))
        Text(stringResource(R.string.ask_theme), color = C.Text, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(16.dp))
        ThemePicker(C.theme) { C.theme = it; store.setTheme(it) }
        Spacer(Modifier.height(32.dp))
        BigButton(stringResource(R.string.lets_go), accent, Modifier.fillMaxWidth()) {
            store.setGoal(goal)
            store.setReminder(reminder)
            onDone()
        }
        Spacer(Modifier.height(24.dp))
    }
}
