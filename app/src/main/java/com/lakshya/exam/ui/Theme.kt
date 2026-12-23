package com.lakshya.exam.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.lakshya.exam.R

/** One look for the whole app. Light themes use dark text; dark themes use light text. */
data class Look(
    val name: Int,
    val light: Boolean,
    val top: Color,
    val bottom: Color,
    val glow: Color,
    val surface: Color,
    val text: Color,
)

val LOOKS = listOf(
    Look(R.string.th_day, true, Color(0xFFFFF8F0), Color(0xFFFFE8D6), Color(0xFFFFB37A), Color(0xFFFFFCF8), Color(0xFF221C2E)),
    Look(R.string.th_lavender, true, Color(0xFFF7F3FF), Color(0xFFE7DEFF), Color(0xFFB79CFF), Color(0xFFFDFBFF), Color(0xFF231942)),
    Look(R.string.th_ocean, false, Color(0xFF0A2342), Color(0xFF123A63), Color(0xFF2EC4B6), Color(0xFF14365A), Color(0xFFF1F7FF)),
    Look(R.string.th_sunset, false, Color(0xFF2A1748), Color(0xFF5C2457), Color(0xFFFF8A3D), Color(0xFF3A1E52), Color(0xFFFFF4EE)),
    Look(R.string.th_forest, false, Color(0xFF0E2620), Color(0xFF1A4030), Color(0xFFB4E33D), Color(0xFF173A2E), Color(0xFFF0FFF6)),
    Look(R.string.th_night, false, Color(0xFF0B0D1A), Color(0xFF17192E), Color(0xFF9B7BFF), Color(0xFF15172A), Color(0xFFF4F2FF)),
)

object C {
    var theme by mutableIntStateOf(0)
    val look get() = LOOKS[theme.coerceIn(0, LOOKS.lastIndex)]
    val light get() = look.light

    val Ink get() = look.top
    val Ink2 get() = look.surface
    val Text get() = look.text
    val Dim get() = look.text.copy(alpha = 0.72f)
    val Faint get() = look.text.copy(alpha = if (light) 0.5f else 0.42f)
    val Mint get() = if (light) Color(0xFF14A06A) else Color(0xFF4ADE9B)
    /** Soft fill/border for cards, chips and tracks, readable on light and dark. */
    fun tint(a: Float) = if (light) Color(0xFF2A1F3D).copy(alpha = a * 0.9f) else Color.White.copy(alpha = a)
    val bg get() = Brush.verticalGradient(listOf(look.top, look.bottom))

    private val darkAccents = listOf(
        Color(0xFFFF8A3D), Color(0xFF9B7BFF), Color(0xFF2EC4B6),
        Color(0xFFFF5C8A), Color(0xFF4DA3FF), Color(0xFFB4E33D),
    )
    // Slightly deeper on light backgrounds so text in accent stays readable.
    private val lightAccents = listOf(
        Color(0xFFF26B1D), Color(0xFF7B5CF0), Color(0xFF119C90),
        Color(0xFFE53E70), Color(0xFF2B7FE0), Color(0xFF6E9E12),
    )
    val accents get() = if (light) lightAccents else darkAccents
    fun accent(i: Int) = accents.let { it[((i % it.size) + it.size) % it.size] }
    /** Text on a filled accent button. */
    val OnAccent get() = if (light) Color.White else Color(0xFF120A02)
}

@Composable
fun LakshyaTheme(content: @Composable () -> Unit) {
    val d = LocalDensity.current
    val scheme = if (C.light) lightColorScheme(primary = C.accents[0], background = C.Ink, surface = C.Ink2, onSurface = C.Text, surfaceContainerHigh = C.Ink2)
    else darkColorScheme(primary = C.accents[0], background = C.Ink, surface = C.Ink2, onSurface = C.Text, surfaceContainerHigh = C.Ink2)
    // Respect bigger text, but cap it so the huge number never breaks the layout.
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceIn(0.85f, 1.25f))) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
