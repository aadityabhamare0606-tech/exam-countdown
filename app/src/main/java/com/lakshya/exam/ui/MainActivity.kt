package com.lakshya.exam.ui

import android.Manifest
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.lakshya.exam.App
import com.lakshya.exam.data.Exam
import com.lakshya.exam.widget.CountdownWidget

class MainActivity : ComponentActivity() {
    private val askNotif = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { LakshyaTheme { Root(onFirstExamSaved = ::askForNotifications) } }
    }

    override fun onResume() {
        super.onResume()
        CountdownWidget.updateAll(this) // the day may have changed
    }

    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT >= 33) askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

/** null = home; else editing that exam (id < 0 = new). */
private data class Nav(val settings: Boolean = false, val edit: Exam? = null)

@Composable
private fun Root(onFirstExamSaved: () -> Unit) {
    val exams by App.store.exams.collectAsState()
    var nav by remember { mutableStateOf(Nav()) }
    BackHandler(enabled = nav != Nav() && exams.isNotEmpty()) { nav = Nav() }

    Box(Modifier.fillMaxSize().background(C.Ink)) {
        val target = when {
            exams.isEmpty() -> "first"
            nav.edit != null -> "edit"
            nav.settings -> "settings"
            else -> "home"
        }
        AnimatedContent(target, transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) }, label = "nav") { t ->
            when (t) {
                "first" -> EditExamScreen(null, first = true, onDone = { onFirstExamSaved(); nav = Nav() }, onBack = {})
                "edit" -> EditExamScreen(nav.edit?.takeIf { it.id >= 0 }, first = false, onDone = { nav = Nav() }, onBack = { nav = Nav() })
                "settings" -> SettingsScreen(onBack = { nav = Nav() }, onEdit = { nav = Nav(edit = it) })
                else -> HomeScreen(
                    onSettings = { nav = Nav(settings = true) },
                    onAdd = { nav = Nav(edit = Exam(-1, "", "", 0, 0)) },
                )
            }
        }
    }
}
