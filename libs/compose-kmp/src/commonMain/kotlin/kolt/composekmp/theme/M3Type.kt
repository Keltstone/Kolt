package kolt.composekmp.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * The Material 3 type scale, exact: `Kolt.typography.m3.bodyLarge`. The documented way to style text
 * on Android. Size / line height (sp), weight, tracking (sp):
 *
 * | role | size/line | weight | tracking |
 * |---|---|---|---|
 * | displayLarge / Medium / Small | 57/64, 45/52, 36/44 | 400 | -0.25, 0, 0 |
 * | headlineLarge / Medium / Small | 32/40, 28/36, 24/32 | 400 | 0 |
 * | titleLarge / Medium / Small | 22/28, 16/24, 14/20 | 400, 500, 500 | 0, +0.15, +0.1 |
 * | bodyLarge / Medium / Small | 16/24, 14/20, 12/16 | 400 | +0.5, +0.25, +0.4 |
 * | labelLarge / Medium / Small | 14/20, 12/16, 11/16 | 500 | +0.1, +0.5, +0.5 |
 *
 * Never scaled by window width; units are sp, so they follow the system font size.
 */
class M3TextRoles internal constructor(private val base: TextStyle) {
    private fun r(size: Int, line: Int, tracking: Double, weight: FontWeight = FontWeight.Normal) =
        base.copy(fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.sp, fontWeight = weight)

    val displayLarge = r(57, 64, -0.25)
    val displayMedium = r(45, 52, 0.0)
    val displaySmall = r(36, 44, 0.0)
    val headlineLarge = r(32, 40, 0.0)
    val headlineMedium = r(28, 36, 0.0)
    val headlineSmall = r(24, 32, 0.0)
    val titleLarge = r(22, 28, 0.0)
    val titleMedium = r(16, 24, 0.15, FontWeight.Medium)
    val titleSmall = r(14, 20, 0.1, FontWeight.Medium)
    val bodyLarge = r(16, 24, 0.5)
    val bodyMedium = r(14, 20, 0.25)
    val bodySmall = r(12, 16, 0.4)
    val labelLarge = r(14, 20, 0.1, FontWeight.Medium)
    val labelMedium = r(12, 16, 0.5, FontWeight.Medium)
    val labelSmall = r(11, 16, 0.5, FontWeight.Medium)
}

/** Material `Typography` for `MaterialTheme`: the exact M3 scale in the Kolt font. */
internal fun createTextRoles(steps: BaseTextStyles): Typography = steps.m3.let {
    Typography(
        displayLarge = it.displayLarge, displayMedium = it.displayMedium, displaySmall = it.displaySmall,
        headlineLarge = it.headlineLarge, headlineMedium = it.headlineMedium, headlineSmall = it.headlineSmall,
        titleLarge = it.titleLarge, titleMedium = it.titleMedium, titleSmall = it.titleSmall,
        bodyLarge = it.bodyLarge, bodyMedium = it.bodyMedium, bodySmall = it.bodySmall,
        labelLarge = it.labelLarge, labelMedium = it.labelMedium, labelSmall = it.labelSmall,
    )
}
