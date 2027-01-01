package com.emrobinso.lazycaptions.core

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) { SYSTEM("Sistem"), LIGHT("Terang"), DARK("Gelap") }

fun isDark(mode: ThemeMode, systemDark: Boolean) = when (mode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/** Satu palet oranye untuk Compose dan tampilan bubble (ARGB). */
class Pal(
    val primary: Int, val onPrimary: Int, val container: Int, val onContainer: Int,
    val bg: Int, val card: Int, val cardHigh: Int, val onBg: Int, val muted: Int,
    val outline: Int, val outlineSoft: Int, val error: Int, val onError: Int, val errorContainer: Int,
)

private fun c(v: Long) = v.toInt()

val LIGHT_PAL = Pal(
    primary = c(0xFFC2410C), onPrimary = c(0xFFFFFFFF), container = c(0xFFFFDBC8), onContainer = c(0xFF3A1500),
    bg = c(0xFFFFF8F5), card = c(0xFFFCEDE4), cardHigh = c(0xFFF6E3D8), onBg = c(0xFF241913), muted = c(0xFF594137),
    outline = c(0xFF8D7165), outlineSoft = c(0xFFE1BFB1), error = c(0xFFBA1A1A), onError = c(0xFFFFFFFF),
    errorContainer = c(0xFFFFDAD6),
)
val DARK_PAL = Pal(
    primary = c(0xFFFFB68C), onPrimary = c(0xFF522300), container = c(0xFF753400), onContainer = c(0xFFFFDBC8),
    bg = c(0xFF1A120D), card = c(0xFF271E19), cardHigh = c(0xFF322823), onBg = c(0xFFF0DFD7), muted = c(0xFFE1BFB1),
    outline = c(0xFFA88A7D), outlineSoft = c(0xFF594137), error = c(0xFFFFB4AB), onError = c(0xFF690005),
    errorContainer = c(0xFF93000A),
)

/** Warna bubble sama di terang dan gelap. */
val BUBBLE_COLOR = c(0xFFE8590C)

fun palette(dark: Boolean) = if (dark) DARK_PAL else LIGHT_PAL

/** Semua peran diisi agar tidak ada ungu bawaan yang tersisa. */
fun colorScheme(dark: Boolean): ColorScheme {
    val p = palette(dark)
    val inv = palette(!dark)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = Color(p.primary), onPrimary = Color(p.onPrimary),
        primaryContainer = Color(p.container), onPrimaryContainer = Color(p.onContainer),
        inversePrimary = Color(inv.primary),
        secondary = Color(p.primary), onSecondary = Color(p.onPrimary),
        secondaryContainer = Color(p.container), onSecondaryContainer = Color(p.onContainer),
        tertiary = Color(p.primary), onTertiary = Color(p.onPrimary),
        tertiaryContainer = Color(p.container), onTertiaryContainer = Color(p.onContainer),
        background = Color(p.bg), onBackground = Color(p.onBg),
        surface = Color(p.bg), onSurface = Color(p.onBg),
        surfaceVariant = Color(p.cardHigh), onSurfaceVariant = Color(p.muted),
        surfaceTint = Color(p.primary),
        inverseSurface = Color(inv.bg), inverseOnSurface = Color(inv.onBg),
        error = Color(p.error), onError = Color(p.onError),
        errorContainer = Color(p.errorContainer), onErrorContainer = Color(p.onBg),
        outline = Color(p.outline), outlineVariant = Color(p.outlineSoft),
        surfaceBright = Color(if (dark) p.cardHigh else p.bg), surfaceDim = Color(if (dark) p.bg else p.cardHigh),
        surfaceContainerLowest = Color(p.bg), surfaceContainerLow = Color(p.card),
        surfaceContainer = Color(p.card), surfaceContainerHigh = Color(p.cardHigh),
        surfaceContainerHighest = Color(p.cardHigh),
    )
}
