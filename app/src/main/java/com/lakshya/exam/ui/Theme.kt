package com.lakshya.exam.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

object C {
    val Ink = Color(0xFF0B0D1A)
    val Ink2 = Color(0xFF15172A)
    val Text = Color(0xFFF4F2FF)
    val Dim = Color(0xB3F4F2FF)
    val Faint = Color(0x66F4F2FF)
    val Mint = Color(0xFF4ADE9B)
    val accents = listOf(
        Color(0xFFFF8A3D), Color(0xFF9B7BFF), Color(0xFF2EC4B6),
        Color(0xFFFF5C8A), Color(0xFF4DA3FF), Color(0xFFB4E33D),
    )
    fun accent(i: Int) = accents[((i % accents.size) + accents.size) % accents.size]
}

@Composable
fun LakshyaTheme(content: @Composable () -> Unit) {
    val d = LocalDensity.current
    // Respect bigger text, but cap it so the huge number never breaks the layout.
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceIn(0.85f, 1.25f))) {
        MaterialTheme(colorScheme = darkColorScheme(primary = C.accents[0], background = C.Ink, surface = C.Ink2), content = content)
    }
}
