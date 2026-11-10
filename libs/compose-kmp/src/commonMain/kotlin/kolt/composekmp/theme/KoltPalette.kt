package kolt.composekmp.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Named seed colours. Each yields a full HCT scheme (light and dark) via [scheme]. */
enum class KoltSeed(val color: Color) {
    /** Google-blue seed of the KeelPass prototype; pins its published primary/container/surface values. */
    KeelPassBlue(Color(0xFF0B57D0)),
    Teal(Color(0xFF00897B)),
    Green(Color(0xFF2E7D32)),
    Purple(Color(0xFF6750A4)),
    Orange(Color(0xFFE65100)),
    Rose(Color(0xFFD81B60));

    fun scheme(dark: Boolean): ColorScheme {
        val s = seedColorScheme(color, dark)
        if (this != KeelPassBlue) return s
        // Prototype values (hand-picked, not on one HCT palette): pinned so the preset reproduces them exactly.
        return if (dark) s.copy(
            primary = Color(0xFF8AB4F8), primaryContainer = Color(0xFF004494),
            surface = Color(0xFF111318), background = Color(0xFF111318),
        ) else s.copy(
            primary = Color(0xFF0B57D0), primaryContainer = Color(0xFFD3E3FD),
            surface = Color(0xFFF8F9FD), background = Color(0xFFF8F9FD),
        )
    }
}

/**
 * The colour choice for [KoltTheme]: a fixed named seed scheme, or [Expressive]. Nothing else.
 * Dynamic (wallpaper / system accent) colour is used only for [Expressive]; the default is
 * `Fixed(KoltSeed.KeelPassBlue)`.
 */
sealed interface KoltPalette {
    /** A fixed seed scheme; identical on every device. */
    data class Fixed(val seed: KoltSeed) : KoltPalette

    /**
     * Wallpaper colours on Android 12+, the system accent on iOS (systemBlue), the KeelPass Blue seed
     * where the platform offers neither (older Android, desktop, web).
     */
    data object Expressive : KoltPalette

    companion object {
        val Default: KoltPalette = Fixed(KoltSeed.KeelPassBlue)
    }
}

@Composable
internal fun KoltPalette.resolve(dark: Boolean): ColorScheme = when (this) {
    is KoltPalette.Fixed -> seed.scheme(dark)
    KoltPalette.Expressive -> wallpaperColorScheme(dark) ?: KoltSeed.KeelPassBlue.scheme(dark)
}
