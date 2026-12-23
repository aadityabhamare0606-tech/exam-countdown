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

/** Light or dark. Two soft colour washes keep the background from feeling flat. */
data class Look(
    val name: Int,
    val light: Boolean,
    val top: Color,
    val bottom: Color,
    val glow: Color,
    val surface: Color,
    val text: Color,
    val glow2: Color,
)

val LOOKS = listOf(
    // Warm paper with a peach wash top-right and a soft sky wash bottom-left.
    Look(R.string.th_light, true, Color(0xFFFBF8F3), Color(0xFFF4EFE7), Color(0xFFFFC9A3), Color(0xFFFFFDFA), Color(0xFF1C1A22), Color(0xFFC7DDF2)),
    // Deep ink (not purple), with a low amber wash and a low teal wash.
    Look(R.string.th_dark, false, Color(0xFF0F1217), Color(0xFF161B23), Color(0xFFB4561E), Color(0xFF1A2029), Color(0xFFF3F1EC), Color(0xFF1F5F66)),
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

/** Plus Jakarta Sans (open licence). Hindi falls back to the phone's Devanagari font. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val Jakarta = androidx.compose.ui.text.font.FontFamily(
    listOf(200, 300, 400, 500, 600, 700, 800).map { w ->
        androidx.compose.ui.text.font.Font(
            R.font.plus_jakarta,
            androidx.compose.ui.text.font.FontWeight(w),
            variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(androidx.compose.ui.text.font.FontVariation.weight(w)),
        )
    },
)

private val JakartaType = androidx.compose.material3.Typography().let { t ->
    fun androidx.compose.ui.text.TextStyle.j() = copy(fontFamily = Jakarta)
    androidx.compose.material3.Typography(
        displayLarge = t.displayLarge.j(), displayMedium = t.displayMedium.j(), displaySmall = t.displaySmall.j(),
        headlineLarge = t.headlineLarge.j(), headlineMedium = t.headlineMedium.j(), headlineSmall = t.headlineSmall.j(),
        titleLarge = t.titleLarge.j(), titleMedium = t.titleMedium.j(), titleSmall = t.titleSmall.j(),
        bodyLarge = t.bodyLarge.j(), bodyMedium = t.bodyMedium.j(), bodySmall = t.bodySmall.j(),
        labelLarge = t.labelLarge.j(), labelMedium = t.labelMedium.j(), labelSmall = t.labelSmall.j(),
    )
}

@Composable
fun LakshyaTheme(content: @Composable () -> Unit) {
    val d = LocalDensity.current
    val scheme = if (C.light) lightColorScheme(primary = C.accents[0], background = C.Ink, surface = C.Ink2, onSurface = C.Text, surfaceContainerHigh = C.Ink2, onPrimary = C.OnAccent, primaryContainer = C.accents[0].copy(alpha = 0.18f), onPrimaryContainer = C.Text, secondaryContainer = C.accents[0].copy(alpha = 0.18f), onSecondaryContainer = C.Text, tertiaryContainer = C.accents[0].copy(alpha = 0.18f), onTertiaryContainer = C.Text, surfaceContainerHighest = C.tint(0.08f), surfaceVariant = C.tint(0.08f), onSurfaceVariant = C.Dim)
    else darkColorScheme(primary = C.accents[0], background = C.Ink, surface = C.Ink2, onSurface = C.Text, surfaceContainerHigh = C.Ink2, onPrimary = C.OnAccent, primaryContainer = C.accents[0].copy(alpha = 0.18f), onPrimaryContainer = C.Text, secondaryContainer = C.accents[0].copy(alpha = 0.18f), onSecondaryContainer = C.Text, tertiaryContainer = C.accents[0].copy(alpha = 0.18f), onTertiaryContainer = C.Text, surfaceContainerHighest = C.tint(0.08f), surfaceVariant = C.tint(0.08f), onSurfaceVariant = C.Dim)
    // Respect bigger text, but cap it so the huge number never breaks the layout.
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceIn(0.85f, 1.25f))) {
        MaterialTheme(colorScheme = scheme, typography = JakartaType, content = content)
    }
}
