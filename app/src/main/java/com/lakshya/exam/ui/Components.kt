package com.lakshya.exam.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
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
    if (C.light) background(Color.White.copy(alpha = 0.78f), shape).border(1.dp, C.tint(0.08f), shape)
    else background(C.tint(0.07f), shape).border(1.dp, C.tint(0.1f), shape)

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
        Text(text, color = if (filled) C.OnAccent else C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Chip(text: String, selected: Boolean, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .height(44.dp)
            .background(if (selected) accent else C.tint(0.06f), shape)
            .border(1.dp, if (selected) accent else C.tint(0.1f), shape)
            .press(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) C.OnAccent else C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

enum class Icon { BACK, SETTINGS, SHARE, PLUS, HOME, TIMER, PLAN, ME, CLOSE }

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
                Icon.CLOSE -> { l(0.2f, 0.2f, 0.8f, 0.8f); l(0.8f, 0.2f, 0.2f, 0.8f) }
                Icon.SETTINGS -> listOf(0.22f to 0.65f, 0.5f to 0.3f, 0.78f to 0.55f).forEach { (y, k) ->
                    l(0.08f, y, 0.92f, y)
                    drawCircle(C.Text, 3.dp.toPx(), Offset(k * s, y * s))
                }
                else -> drawTab(icon, C.Text, w)
            }
        }
    }
}


/** Line icons for the bottom tabs. */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTab(icon: Icon, color: Color, w: Float) {
    val s = size.width
    val stroke = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = StrokeCap.Round)
    fun l(a: Float, b: Float, c: Float, d: Float) = drawLine(color, Offset(a * s, b * s), Offset(c * s, d * s), w, StrokeCap.Round)
    when (icon) {
        Icon.HOME -> { l(0.12f, 0.48f, 0.5f, 0.14f); l(0.5f, 0.14f, 0.88f, 0.48f); l(0.22f, 0.4f, 0.22f, 0.88f); l(0.78f, 0.4f, 0.78f, 0.88f); l(0.22f, 0.88f, 0.78f, 0.88f) }
        Icon.TIMER -> { drawCircle(color, s * 0.36f, Offset(s * 0.5f, s * 0.56f), style = stroke); l(0.5f, 0.56f, 0.5f, 0.36f); l(0.38f, 0.08f, 0.62f, 0.08f) }
        Icon.PLAN -> {
            drawRoundRect(color, Offset(s * 0.12f, s * 0.2f), androidx.compose.ui.geometry.Size(s * 0.76f, s * 0.68f), androidx.compose.ui.geometry.CornerRadius(s * 0.1f), style = stroke)
            l(0.12f, 0.42f, 0.88f, 0.42f); l(0.32f, 0.1f, 0.32f, 0.28f); l(0.68f, 0.1f, 0.68f, 0.28f)
        }
        Icon.ME -> { drawCircle(color, s * 0.18f, Offset(s * 0.5f, s * 0.32f), style = stroke); drawArc(color, 180f, 180f, false, Offset(s * 0.16f, s * 0.6f), androidx.compose.ui.geometry.Size(s * 0.68f, s * 0.6f), style = stroke) }
        else -> Unit
    }
}

@Composable
fun BottomBar(tab: Int, labels: List<String>, onTab: (Int) -> Unit) {
    val icons = listOf(Icon.HOME, Icon.TIMER, Icon.PLAN, Icon.ME)
    androidx.compose.foundation.layout.Row(
        androidx.compose.ui.Modifier
            .fillMaxWidth()
            .background(C.Ink2.copy(alpha = 0.96f))
            .navigationBarsPadding()
            .padding(vertical = 8.dp),
    ) {
        icons.forEachIndexed { i, ic ->
            val selected = i == tab
            androidx.compose.foundation.layout.Column(
                androidx.compose.ui.Modifier
                    .weight(1f)
                    .press { onTab(i) }
                    .semantics { contentDescription = labels[i]; role = Role.Tab }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    androidx.compose.ui.Modifier
                        .size(width = 56.dp, height = 30.dp)
                        .background(if (selected) C.tint(0.12f) else Color.Transparent, RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(androidx.compose.ui.Modifier.size(22.dp)) { drawTab(ic, if (selected) C.Text else C.Faint, 2.dp.toPx()) }
                }
                Text(labels[i], color = if (selected) C.Text else C.Faint, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}


/** A soft card with a small label on top. */
@Composable
fun Card(label: String? = null, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Column(modifier.fillMaxWidth().glass().padding(18.dp)) {
        if (label != null) {
            Text(label, color = C.Faint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
        }
        content()
    }
}


/** Two tiles that preview Light and Dark. */
@Composable
fun ThemePicker(selected: Int, onPick: (Int) -> Unit) {
    androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
        LOOKS.forEachIndexed { i, look ->
            val sel = i == selected
            val shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
            androidx.compose.foundation.layout.Column(
                androidx.compose.ui.Modifier
                    .weight(1f)
                    .border(if (sel) 2.5.dp else 1.dp, if (sel) C.accents[0] else C.tint(0.14f), shape)
                    .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(look.glow.copy(alpha = 0.6f), look.top, look.glow2.copy(alpha = 0.6f))), shape)
                    .press { onPick(i) }
                    .padding(14.dp),
            ) {
                // mini card preview
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier.fillMaxWidth().height(34.dp)
                        .background(look.surface.copy(alpha = if (look.light) 0.9f else 0.85f), androidx.compose.foundation.shape.RoundedCornerShape(10.dp)),
                )
                androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(10.dp))
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(androidx.compose.ui.res.stringResource(look.name), color = look.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = androidx.compose.ui.Modifier.weight(1f))
                    if (sel) Text("✓", color = C.accents[0], fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
