package kolt.composekmp.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

/**
 * Material 3 scheme from a [seed] colour, built from HCT tonal palettes (see [Hct]).
 *
 * Tones (light / dark): primary 40/80, onPrimary 100/20, primaryContainer 90/30, onPrimaryContainer 10/90
 * (same for secondary, tertiary, error); surface 98/6 with containers tinted by the neutral palette;
 * outline 50/60, outlineVariant 80/30. Palettes: primary = seed hue, chroma clamped to 36..64;
 * secondary = same hue, chroma 16; tertiary = hue+60, chroma 24; neutral chroma 6; neutral variant 8;
 * error = fixed (hue 25, chroma 84). Tone gaps of 50+ between every on/background pair keep WCAG AA.
 */
fun seedColorScheme(seed: Color, dark: Boolean): ColorScheme {
    val hct = Hct.fromArgb(seed.toArgb())
    val pri = TonalPalette(hct.hue, hct.chroma.coerceIn(36.0, 64.0))
    val sec = TonalPalette(hct.hue, 16.0)
    val ter = TonalPalette(hct.hue + 60.0, 24.0)
    val neu = TonalPalette(hct.hue, 6.0)
    val nv = TonalPalette(hct.hue, 8.0)
    val err = TonalPalette(25.0, 84.0)
    fun TonalPalette.c(t: Int) = Color(tone(t))
    return if (dark) darkColorScheme(
        primary = pri.c(80), onPrimary = pri.c(20), primaryContainer = pri.c(30), onPrimaryContainer = pri.c(90),
        inversePrimary = pri.c(40),
        secondary = sec.c(80), onSecondary = sec.c(20), secondaryContainer = sec.c(30), onSecondaryContainer = sec.c(90),
        tertiary = ter.c(80), onTertiary = ter.c(20), tertiaryContainer = ter.c(30), onTertiaryContainer = ter.c(90),
        error = err.c(80), onError = err.c(20), errorContainer = err.c(30), onErrorContainer = err.c(90),
        background = neu.c(6), onBackground = neu.c(90), surface = neu.c(6), onSurface = neu.c(90),
        surfaceVariant = nv.c(30), onSurfaceVariant = nv.c(80), surfaceTint = pri.c(80),
        inverseSurface = neu.c(90), inverseOnSurface = neu.c(20),
        outline = nv.c(60), outlineVariant = nv.c(30),
        surfaceBright = neu.c(24), surfaceDim = neu.c(6),
        surfaceContainerLowest = neu.c(4), surfaceContainerLow = neu.c(10), surfaceContainer = neu.c(12),
        surfaceContainerHigh = neu.c(17), surfaceContainerHighest = neu.c(22),
    ) else lightColorScheme(
        primary = pri.c(40), onPrimary = pri.c(100), primaryContainer = pri.c(90), onPrimaryContainer = pri.c(10),
        inversePrimary = pri.c(80),
        secondary = sec.c(40), onSecondary = sec.c(100), secondaryContainer = sec.c(90), onSecondaryContainer = sec.c(10),
        tertiary = ter.c(40), onTertiary = ter.c(100), tertiaryContainer = ter.c(90), onTertiaryContainer = ter.c(10),
        error = err.c(40), onError = err.c(100), errorContainer = err.c(90), onErrorContainer = err.c(10),
        background = neu.c(98), onBackground = neu.c(10), surface = neu.c(98), onSurface = neu.c(10),
        surfaceVariant = nv.c(90), onSurfaceVariant = nv.c(30), surfaceTint = pri.c(40),
        inverseSurface = neu.c(20), inverseOnSurface = neu.c(95),
        outline = nv.c(50), outlineVariant = nv.c(80),
        surfaceBright = neu.c(98), surfaceDim = neu.c(87),
        surfaceContainerLowest = neu.c(100), surfaceContainerLow = neu.c(96), surfaceContainer = neu.c(94),
        surfaceContainerHigh = neu.c(92), surfaceContainerHighest = neu.c(90),
    )
}

internal fun contrast(a: Color, b: Color): Float {
    val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
    return (hi + 0.05f) / (lo + 0.05f)
}
