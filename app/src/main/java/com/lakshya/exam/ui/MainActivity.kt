package com.lakshya.exam.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.lakshya.exam.App
import com.lakshya.exam.R
import com.lakshya.exam.data.Exam
import com.lakshya.exam.timer.FocusTimer
import com.lakshya.exam.widget.CountdownWidget
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_TAB = "tab"
        const val EXTRA_SUBJECT = "subject"
        const val EXTRA_MINUTES = "minutes"
        const val EXTRA_AUTO = "auto"
        const val EXTRA_SLOT = "slot"
    }

    private val askNotif = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    /** A deep link from a notification: which tab, and maybe a subject + length for the timer. */
    private val link = MutableStateFlow<Intent?>(null)
    private val day = MutableStateFlow(java.time.LocalDate.now().toEpochDay())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        link.value = intent
        setContent { LakshyaTheme { val d by day.collectAsState(); val light = C.light; androidx.compose.runtime.LaunchedEffect(light) { enableEdgeToEdge(if (light) androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) else androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)) }; androidx.compose.runtime.key(d) { Root(link, onAskNotifications = ::askForNotifications) } } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        link.value = intent
    }

    override fun onResume() {
        super.onResume()
        CountdownWidget.updateAll(this) // the day may have changed
        day.value = java.time.LocalDate.now().toEpochDay()
        FocusTimer.complete(this) // finish a timer that ran out while the app was away
    }

    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT >= 33) askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

/** Picked from Home/notification: start the timer with this subject and length. */
data class FocusRequest(val subjectId: Int, val minutes: Int, val auto: Boolean = false, val slot: Int = -1)

@Composable
private fun Root(link: MutableStateFlow<Intent?>, onAskNotifications: () -> Unit) {
    val store = App.store
    val onboarded by store.onboarded.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Exam?>(null) } // id < 0 = new exam
    var focusRequest by remember { mutableStateOf<FocusRequest?>(null) }

    val intent by link.collectAsState()
    androidx.compose.runtime.LaunchedEffect(intent) {
        val i = intent ?: return@LaunchedEffect
        if (i.hasExtra(MainActivity.EXTRA_TAB)) tab = i.getIntExtra(MainActivity.EXTRA_TAB, 0)
        if (i.hasExtra(MainActivity.EXTRA_SUBJECT)) {
            focusRequest = FocusRequest(i.getIntExtra(MainActivity.EXTRA_SUBJECT, 0), i.getIntExtra(MainActivity.EXTRA_MINUTES, 50), i.getBooleanExtra(MainActivity.EXTRA_AUTO, false), i.getIntExtra(MainActivity.EXTRA_SLOT, -1))
        }
        link.value = null
    }

    BackHandler(enabled = editing != null || tab != 0) { if (editing != null) editing = null else tab = 0 }

    Box(
        Modifier.fillMaxSize().background(C.bg).drawBehind {
            // a soft coloured glow in the top corner so screens never feel flat
            val a = if (C.light) 0.55f else 0.22f
            val r1 = size.width * 1.1f
            val c1 = Offset(size.width * 1.0f, size.height * 0.0f)
            drawCircle(Brush.radialGradient(listOf(C.look.glow.copy(alpha = a), Color.Transparent), center = c1, radius = r1), radius = r1, center = c1)
            val r2 = size.width * 1.2f
            val c2 = Offset(0f, size.height * 0.95f)
            drawCircle(Brush.radialGradient(listOf(C.look.glow2.copy(alpha = a), Color.Transparent), center = c2, radius = r2), radius = r2, center = c2)
        },
    ) {
        if (!onboarded) {
            OnboardingFlow(onDone = { onAskNotifications(); store.finishOnboarding() })
            return@Box
        }
        val e = editing
        if (e != null) {
            EditExamScreen(e.takeIf { it.id >= 0 }, first = false, onDone = { editing = null }, onBack = { editing = null })
            return@Box
        }
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                AnimatedContent(tab, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, label = "tab") { t ->
                    when (t) {
                        0 -> HomeScreen(
                            onAddExam = { editing = Exam(-1, "", "", 0, 0) },
                            onFocus = { req -> focusRequest = req; tab = 1 },
                            onPlan = { tab = 2 },
                        )
                        1 -> TimerScreen(request = focusRequest, onRequestUsed = { focusRequest = null })
                        2 -> PlanScreen()
                        else -> MeScreen(onEditExam = { editing = it })
                    }
                }
            }
            BottomBar(
                tab,
                listOf(stringResource(R.string.tab_home), stringResource(R.string.tab_focus), stringResource(R.string.tab_plan), stringResource(R.string.tab_me)),
            ) { tab = it }
        }
    }
}
