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
        0 -> NameStep { step = 1 }
        1 -> EditExamScreen(null, first = true, onDone = { step = 2 }, onBack = { step = 0 }, stepLabel = "2 / 3")
        else -> GoalStep(onDone)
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
                textStyle = TextStyle(color = C.Text, fontSize = 18.sp),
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
