package kolt.composekmp.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Apple text styles at the default Dynamic Type size, with Apple's default tracking (SF Pro):
 * `Kolt.typography.apple.body`. Units are sp, so they scale with the system / Dynamic Type size.
 * Do not mix with [M3TextRoles].
 *
 * | style | size/line | weight | tracking |
 * |---|---|---|---|
 * | largeTitle | 34/41 | regular | +0.37 |
 * | title1 / title2 / title3 | 28/34, 22/28, 20/25 | regular | +0.36, +0.35, +0.38 |
 * | headline | 17/22 | semibold | -0.43 |
 * | body | 17/22 | regular | -0.43 |
 * | callout / subheadline | 16/21, 15/20 | regular | -0.31, -0.23 |
 * | footnote | 13/18 | regular | -0.08 |
 * | caption1 / caption2 | 12/16, 11/13 | regular | 0, +0.06 |
 */
class AppleTextRoles internal constructor(private val base: TextStyle) {
    private fun r(size: Int, line: Int, tracking: Double, weight: FontWeight = FontWeight.Normal) =
        base.copy(fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.sp, fontWeight = weight)

    val largeTitle = r(34, 41, 0.37)
    val title1 = r(28, 34, 0.36)
    val title2 = r(22, 28, 0.35)
    val title3 = r(20, 25, 0.38)
    val headline = r(17, 22, -0.43, FontWeight.SemiBold)
    val body = r(17, 22, -0.43)
    val callout = r(16, 21, -0.31)
    val subheadline = r(15, 20, -0.23)
    val footnote = r(13, 18, -0.08)
    val caption1 = r(12, 16, 0.0)
    val caption2 = r(11, 13, 0.06)
}

/** HIG styles as Material roles, so Material components inside [AppleTheme] get HIG sizes. */
internal fun createAppleRoles(steps: BaseTextStyles): Typography = steps.apple.let {
    Typography(
        displayLarge = it.largeTitle, displayMedium = it.largeTitle, displaySmall = it.title1,
        headlineLarge = it.title1, headlineMedium = it.title2, headlineSmall = it.title3,
        titleLarge = it.title3, titleMedium = it.headline, titleSmall = it.subheadline.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = it.body, bodyMedium = it.subheadline, bodySmall = it.footnote,
        labelLarge = it.callout.copy(fontWeight = FontWeight.Medium), labelMedium = it.caption1, labelSmall = it.caption2,
    )
}
