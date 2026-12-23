package com.lakshya.exam.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Press feedback: a small scale-down plus a light tick. */
fun Modifier.press(haptic: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
    val h = LocalHapticFeedback.current
    graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = source, indication = null) {
            if (haptic) h.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

fun Modifier.glass(shape: Shape = RoundedCornerShape(24.dp)) =
    background(Color.White.copy(alpha = 0.06f), shape).border(1.dp, Color.White.copy(alpha = 0.1f), shape)

@Composable
fun BigButton(text: String, accent: Color, modifier: Modifier = Modifier, filled: Boolean = true, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier
            .height(60.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .then(if (filled) Modifier.background(accent, shape) else Modifier.glass(shape))
            .then(if (enabled) Modifier.press(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (filled) Color(0xFF120A02) else C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Chip(text: String, selected: Boolean, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .height(44.dp)
            .background(if (selected) accent else Color.White.copy(alpha = 0.06f), shape)
            .border(1.dp, if (selected) accent else Color.White.copy(alpha = 0.1f), shape)
            .press(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) Color(0xFF120A02) else C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

enum class Icon { BACK, SETTINGS, SHARE, PLUS }

@Composable
fun IconButton(icon: Icon, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .size(46.dp)
            .glass(CircleShape)
            .press(onClick = onClick)
            .semantics { contentDescription = label; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(20.dp)) {
            val s = size.width
            val w = 2.dp.toPx()
            fun l(a: Float, b: Float, c: Float, d: Float) = drawLine(C.Text, Offset(a * s, b * s), Offset(c * s, d * s), w, StrokeCap.Round)
            when (icon) {
                Icon.BACK -> { l(0.15f, 0.5f, 0.85f, 0.5f); l(0.15f, 0.5f, 0.45f, 0.2f); l(0.15f, 0.5f, 0.45f, 0.8f) }
                Icon.PLUS -> { l(0.5f, 0.12f, 0.5f, 0.88f); l(0.12f, 0.5f, 0.88f, 0.5f) }
                Icon.SHARE -> { l(0.5f, 0.1f, 0.5f, 0.62f); l(0.5f, 0.1f, 0.3f, 0.3f); l(0.5f, 0.1f, 0.7f, 0.3f); l(0.16f, 0.5f, 0.16f, 0.9f); l(0.16f, 0.9f, 0.84f, 0.9f); l(0.84f, 0.9f, 0.84f, 0.5f) }
                Icon.SETTINGS -> listOf(0.22f to 0.65f, 0.5f to 0.3f, 0.78f to 0.55f).forEach { (y, k) ->
                    l(0.08f, y, 0.92f, y)
                    drawCircle(C.Text, 3.dp.toPx(), Offset(k * s, y * s))
                }
            }
        }
    }
}
