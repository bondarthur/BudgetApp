package com.bondarthur.budgetapp.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import java.util.Locale

val Palette = listOf(
    0xFFE8846B, // coral
    0xFF4FB3A9, // teal
    0xFFF2B950, // amber
    0xFF86B878, // sage
    0xFF9A8FD0, // lavender
    0xFF6D9BD1, // slate blue
    0xFFE08FAF, // rose
    0xFFC68B59, // tan
    0xFF8E9AAF, // blue gray
    0xFFB07AA8  // plum
).map { Color(it) }

val Accent = Color(0xFF2FA79B)
val Bg = Color(0xFFFAF8F5)
val Surface = Color(0xFFFFFFFF)
val Ink = Color(0xFF2B2A28)
val Muted = Color(0xFF8A8A85)
val OkGreen = Color(0xFF6FBF73)
val WarnOrange = Color(0xFFF2A33C)
val OverRed = Color(0xFFE5645A)
val Hairline = Color(0xFFECE8E2)

fun catColor(i: Int): Color = Palette[((i % Palette.size) + Palette.size) % Palette.size]

fun statusColor(cat: Color, budget: Double?, spent: Double): Color {
    if (budget == null || budget <= 0.0) return cat
    val ratio = spent / budget
    return when {
        ratio >= 1.0 -> OverRed
        ratio >= 0.9 -> WarnOrange
        else -> cat
    }
}

fun money(v: Double): String = "$" + String.format(Locale.US, "%,.2f", v)
fun moneyShort(v: Double): String = "$" + String.format(Locale.US, "%,.0f", v)

@Composable
fun BudgetTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            background = Bg,
            onBackground = Ink,
            surface = Surface,
            onSurface = Ink,
            primary = Accent,
            onPrimary = Color.White,
            secondary = Accent,
            onSecondary = Color.White,
            outline = Hairline,
            surfaceVariant = Color(0xFFF1EDE7),
            onSurfaceVariant = Muted
        ),
        content = content
    )
}
