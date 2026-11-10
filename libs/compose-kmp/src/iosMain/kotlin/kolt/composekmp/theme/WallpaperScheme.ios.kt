package kolt.composekmp.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

// iOS exposes no user accent colour to apps; the system tint is systemBlue.
@Composable
internal actual fun wallpaperColorScheme(isDark: Boolean): ColorScheme? =
    seedColorScheme(if (isDark) AppleBlueDark else AppleBlueLight, isDark)
