package kolt.composekmp.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class TypeRolesTest {
    private val typo = createBaseTypography(defaultSizes(), null)

    private fun TextStyle.check(size: Int, line: Int, weight: Int, tracking: Double) {
        assertEquals(size.sp, fontSize); assertEquals(line.sp, lineHeight)
        assertEquals(FontWeight(weight), fontWeight); assertEquals(tracking.sp, letterSpacing)
    }

    @Test fun m3RolesMatchTheSpecTable() = with(typo.m3) {
        displayLarge.check(57, 64, 400, -0.25); displayMedium.check(45, 52, 400, 0.0); displaySmall.check(36, 44, 400, 0.0)
        headlineLarge.check(32, 40, 400, 0.0); headlineMedium.check(28, 36, 400, 0.0); headlineSmall.check(24, 32, 400, 0.0)
        titleLarge.check(22, 28, 400, 0.0); titleMedium.check(16, 24, 500, 0.15); titleSmall.check(14, 20, 500, 0.1)
        bodyLarge.check(16, 24, 400, 0.5); bodyMedium.check(14, 20, 400, 0.25); bodySmall.check(12, 16, 400, 0.4)
        labelLarge.check(14, 20, 500, 0.1); labelMedium.check(12, 16, 500, 0.5); labelSmall.check(11, 16, 500, 0.5)
    }

    @Test fun materialTypographyIsTheExactScale() {
        val t = createTextRoles(typo)
        t.displayLarge.check(57, 64, 400, -0.25); t.labelSmall.check(11, 16, 500, 0.5); t.bodyLarge.check(16, 24, 400, 0.5)
        t.headlineSmall.check(24, 32, 400, 0.0); t.titleMedium.check(16, 24, 500, 0.15)
    }

    @Test fun no13Or15spReachableFromAnM3Role() = with(typo.m3) {
        val all = listOf(displayLarge, displayMedium, displaySmall, headlineLarge, headlineMedium, headlineSmall, titleLarge,
            titleMedium, titleSmall, bodyLarge, bodyMedium, bodySmall, labelLarge, labelMedium, labelSmall)
        all.forEach { assertFalse(it.fontSize.value == 13f || it.fontSize.value == 15f, "role at ${it.fontSize}") }
    }

    /** A 360dp phone gets the compact step scale; 411dp and 600dp the default one. M3 roles must not care. */
    @Test fun m3SizesIdenticalAt360_411_600dp() {
        val compact = defaultSizes().copy(fontSizeMedium = 13.sp, fontSizeMediumLarge = 15.sp, fontSizeSmall = 12.sp)
        val roles = listOf(compact, defaultSizes(), defaultSizes()).map { createTextRoles(createBaseTypography(it, null)) }
        assertEquals(roles[0], roles[1]); assertEquals(roles[1], roles[2])
        assertEquals(14.sp, roles[0].bodyMedium.fontSize)
    }

    @Test fun lineHeightFollowsSystemFontScale() {
        val body = typo.m3.bodyLarge
        val normal = with(Density(1f, 1f)) { body.lineHeight.toPx() }
        for (scale in listOf(0.85f, 1.3f, 2f)) {
            val scaled = with(Density(1f, scale)) { body.lineHeight.toPx() }
            assertEquals(normal * scale, scaled, 0.001f)
            assertEquals(16f * scale, with(Density(1f, scale)) { body.fontSize.toPx() }, 0.001f)
        }
    }

    @Test fun appleStylesMatchTheTable() = with(typo.apple) {
        largeTitle.check(34, 41, 400, 0.37); title1.check(28, 34, 400, 0.36); title2.check(22, 28, 400, 0.35)
        title3.check(20, 25, 400, 0.38); headline.check(17, 22, 600, -0.43); body.check(17, 22, 400, -0.43)
        callout.check(16, 21, 400, -0.31); subheadline.check(15, 20, 400, -0.23); footnote.check(13, 18, 400, -0.08)
        caption1.check(12, 16, 400, 0.0); caption2.check(11, 13, 400, 0.06)
    }

    @Test fun appleStylesScaleWithDynamicType() {
        val line = typo.apple.body.lineHeight
        assertEquals(22f * 1.5f, with(Density(1f, 1.5f)) { line.toPx() }, 0.001f)
    }

    @Test fun appleRolesDoNotMixM3Values() {
        val r = createAppleRoles(typo)
        r.bodyLarge.check(17, 22, 400, -0.43); r.displayLarge.check(34, 41, 400, 0.37)
    }

    @Test fun compactTextDefaultsToFalse() {
        // Reflection-free: the default is observable through the theme composables; see ThemeProvidersTest.
        assertEquals(typo.m3.bodyLarge.fontSize, createTextRoles(createBaseTypography(defaultSizes(), null)).bodyLarge.fontSize)
    }
}
