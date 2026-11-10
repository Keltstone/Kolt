package kolt.composekmp.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

internal expect val platformTextStyleNoPadding: PlatformTextStyle?

object TextStyles {
    val NoPaddingStyle = TextStyle(
        platformStyle = platformTextStyleNoPadding,
    )
}

val TextStyle.noPadding: TextStyle
    get() = this.copy(
        platformStyle = platformTextStyleNoPadding
    )

/**
 * Switches this [TextStyle] to the Roboto font family (bundled with compose-utils).
 *
 * Useful for one-off overrides when the theme-level font is something else:
 * ```kotlin
 * KoltText(
 *     text = "Label".toUiText(),
 *     style = Kolt.typography.textSmall.roboto
 * )
 * ```
 */
val TextStyle.roboto: TextStyle
    get() = this.copy(fontFamily = GoogleFonts.robotoFamily)

/**
 * Switches this [TextStyle] to the Noto Sans font family (bundled with compose-utils).
 *
 * Useful for one-off overrides when you want Noto Sans on a specific text element
 * without changing the whole theme:
 * ```kotlin
 * KoltText(
 *     text = "മലയാളം".toUiText(),
 *     style = Kolt.typography.textMedium.noto
 * )
 * ```
 */
val TextStyle.noto: TextStyle
    get() = this.copy(fontFamily = GoogleFonts.notoFamily)


@Suppress("DEPRECATION") // alias getters read the deprecated steps on purpose
data class BaseTextStyles(
    val baseTextStyle: TextStyle = TextStyle.Default,
    @Deprecated("Use body.minimum (or title.minimum).", ReplaceWith("body.minimum"))
    val textMinimum: TextStyle = TextStyle.Default,
    @Deprecated("Use body.tiny (or title.tiny).", ReplaceWith("body.tiny"))
    val textTiny: TextStyle = TextStyle.Default,
    @Deprecated("Use body.xxxSmall (or title.xxxSmall).", ReplaceWith("body.xxxSmall"))
    val textXXXSmall: TextStyle = TextStyle.Default,
    @Deprecated("Use body.xxSmall (or title.xxSmall).", ReplaceWith("body.xxSmall"))
    val textXXSmall: TextStyle = TextStyle.Default,
    @Deprecated("Use body.xSmall (or title.xSmall).", ReplaceWith("body.xSmall"))
    val textXSmall: TextStyle = TextStyle.Default,
    @Deprecated("Use body.xSmallMedium (or title.xSmallMedium).", ReplaceWith("body.xSmallMedium"))
    val textXSmallMedium: TextStyle = TextStyle.Default,
    @Deprecated("Use body.small (or title.small).", ReplaceWith("body.small"))
    val textSmall: TextStyle = TextStyle.Default,
    @Deprecated("Use body.smallMedium (or title.smallMedium).", ReplaceWith("body.smallMedium"))
    val textSmallMedium: TextStyle = TextStyle.Default,
    @Deprecated("Use body.medium (or title.medium).", ReplaceWith("body.medium"))
    val textMedium: TextStyle = TextStyle.Default,
    @Deprecated("Use body.mediumMid (or title.mediumMid).", ReplaceWith("body.mediumMid"))
    val textMediumMid: TextStyle = TextStyle.Default,
    @Deprecated("Use body.mediumLarge (or title.mediumLarge).", ReplaceWith("body.mediumLarge"))
    val textMediumLarge: TextStyle = TextStyle.Default,
    @Deprecated("Use body.large (or title.large).", ReplaceWith("body.large"))
    val textLarge: TextStyle = TextStyle.Default,
    @Deprecated("Use body.xLarge (or title.xLarge).", ReplaceWith("body.xLarge"))
    val textXLarge: TextStyle = TextStyle.Default,
    @Deprecated("Use body.xxLarge (or title.xxLarge).", ReplaceWith("body.xxLarge"))
    val textXXLarge: TextStyle = TextStyle.Default,
    @Deprecated("Use body.xxxLarge (or title.xxxLarge).", ReplaceWith("body.xxxLarge"))
    val textXXXLarge: TextStyle = TextStyle.Default,
    @Deprecated("Use body.big (or title.big).", ReplaceWith("body.big"))
    val textBig: TextStyle = TextStyle.Default,
    @Deprecated("Use body.xBig (or title.xBig).", ReplaceWith("body.xBig"))
    val textXBig: TextStyle = TextStyle.Default,
    @Deprecated("Use body.huge (or title.huge).", ReplaceWith("body.huge"))
    val textHuge: TextStyle = TextStyle.Default,
    @Deprecated("Use body.giant (or title.giant).", ReplaceWith("body.giant"))
    val textGiant: TextStyle = TextStyle.Default,
    // Appended last (not in scale order) so existing positional args / componentN() stay stable.
    /** [Sizes.fontSizeMediumLargeMid] — between [textMediumLarge] and [textLarge]. */
    @Deprecated("Use body.mediumLargeMid (or title.mediumLargeMid).", ReplaceWith("body.mediumLargeMid"))
    val textMediumLargeMid: TextStyle = TextStyle.Default,
    /** [Sizes.fontSizeXLargeMid] — between [textXLarge] and [textXXLarge]. */
    @Deprecated("Use body.xLargeMid (or title.xLargeMid).", ReplaceWith("body.xLargeMid"))
    val textXLargeMid: TextStyle = TextStyle.Default,
) {
    // ── Title / body sets ─────────────────────────────────────────────────────
    // The full scale under each role, weight via the extensions below
    // (e.g. Kolt.typography.title.xLarge.bold). Both reference the text* styles above, so
    // no extra TextStyle copies; they diverge once titles get their own font. Body
    // properties, not constructor params, so equals()/componentN()/copy() are unchanged.

    /** Every step of the scale, for titles and headings. */
    val title: TextScale = TextScale(this)
    /** Every step of the scale, for running text. Same styles as the `text*` steps. */
    val body: TextScale = TextScale(this)

    /** The exact Material 3 type scale. The way to style text on Android. */
    val m3: M3TextRoles = M3TextRoles(baseTextStyle)
    /** The Apple text styles (Dynamic Type). The way to style text on iOS. */
    val apple: AppleTextRoles = AppleTextRoles(baseTextStyle)

    // ── Material3-compatible aliases ──────────────────────────────────────────
    // These allow components designed with M3 typography names to work with the
    // Kolt theme without mechanical find-and-replace in each file.
    // The mappings follow rough visual equivalence (M3 body scale ≈ Kolt
    // text scale shifted by ~2 steps).

    /** M3 alias → [textXXSmall] */
    @Deprecated("Not the exact M3 role; use m3.labelSmall.", ReplaceWith("m3.labelSmall"))
    val bodyXXXSmall: TextStyle get() = body.xxSmall
    /** M3 alias → [textXSmall] */
    @Deprecated("Not the exact M3 role; use m3.labelSmall.", ReplaceWith("m3.labelSmall"))
    val bodyXSmall: TextStyle get() = body.xSmall
    /** M3 alias → [textSmall] */
    @Deprecated("Not the exact M3 role; use m3.bodySmall.", ReplaceWith("m3.bodySmall"))
    val bodySmall: TextStyle get() = body.small
    /** M3 alias → [textMedium] */
    @Deprecated("Not the exact M3 role; use m3.bodyMedium.", ReplaceWith("m3.bodyMedium"))
    val bodyMedium: TextStyle get() = body.medium
    /** M3 alias → [textMediumMid] */
    @Deprecated("Not the exact M3 role; use m3.bodyLarge.", ReplaceWith("m3.bodyLarge"))
    val bodyMediumLarge: TextStyle get() = body.mediumMid
    /** M3 alias → [textLarge] */
    @Deprecated("Not the exact M3 role; use m3.bodyLarge.", ReplaceWith("m3.bodyLarge"))
    val bodyLarge: TextStyle get() = body.large
    /** M3 alias → [textSmall] */
    @Deprecated("Not the exact M3 role; use m3.labelSmall.", ReplaceWith("m3.labelSmall"))
    val labelSmall: TextStyle get() = body.small
    /** M3 alias → [textSmallMedium] */
    @Deprecated("Not the exact M3 role; use m3.labelMedium.", ReplaceWith("m3.labelMedium"))
    val labelMedium: TextStyle get() = body.smallMedium
    /** M3 alias → [textMedium] */
    @Deprecated("Not the exact M3 role; use m3.labelLarge.", ReplaceWith("m3.labelLarge"))
    val labelLarge: TextStyle get() = body.medium
    /** M3 alias → [textMediumLarge] */
    @Deprecated("Not the exact M3 role; use m3.titleSmall.", ReplaceWith("m3.titleSmall"))
    val titleSmall: TextStyle get() = body.mediumLarge
    /** M3 alias → [textLarge] */
    @Deprecated("Not the exact M3 role; use m3.titleMedium.", ReplaceWith("m3.titleMedium"))
    val titleMedium: TextStyle get() = body.large
    /** M3 alias → [textXLarge] */
    @Deprecated("Not the exact M3 role; use m3.titleLarge.", ReplaceWith("m3.titleLarge"))
    val titleLarge: TextStyle get() = body.xLarge
    /** M3 alias → [textXXLarge] */
    @Deprecated("Not the exact M3 role; use m3.headlineSmall.", ReplaceWith("m3.headlineSmall"))
    val headlineSmall: TextStyle get() = body.xxLarge
    /** M3 alias → [textXXXLarge] */
    @Deprecated("Not the exact M3 role; use m3.headlineMedium.", ReplaceWith("m3.headlineMedium"))
    val headlineMedium: TextStyle get() = body.xxxLarge
    /** M3 alias → [textBig] */
    @Deprecated("Not the exact M3 role; use m3.displaySmall.", ReplaceWith("m3.displaySmall"))
    val displaySmall: TextStyle get() = body.big
}

// Not @Composable: pure mapping, no composition reads — keeps it unit-testable from commonTest.
internal fun createBaseTypography(baseSize: Sizes, fontFamily: FontFamily?): BaseTextStyles {
    val baseTextStyle = TextStyle.Default.copy(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        platformStyle = platformTextStyleNoPadding
    )
    return BaseTextStyles(
        baseTextStyle = baseTextStyle,
        textMinimum = baseTextStyle.copy(
            fontSize = baseSize.fontSizeMinimum
        ),
        textTiny = baseTextStyle.copy(
            fontSize = baseSize.fontSizeTiny
        ),
        textXXXSmall = baseTextStyle.copy(
            fontSize = baseSize.fontSizeXXXSmall
        ),
        textXXSmall = baseTextStyle.copy(
            fontSize = baseSize.fontSizeXXSmall
        ),
        textXSmall = baseTextStyle.copy(
            fontSize = baseSize.fontSizeXSmall
        ),
        textXSmallMedium = baseTextStyle.copy(
            fontSize = baseSize.fontSizeXSmallMedium
        ),
        textSmall = baseTextStyle.copy(
            fontSize = baseSize.fontSizeSmall
        ),
        textSmallMedium = baseTextStyle.copy(
            fontSize = baseSize.fontSizeSmallMedium
        ),
        textMedium = baseTextStyle.copy(
            fontSize = baseSize.fontSizeMedium
        ),
        textMediumMid = baseTextStyle.copy(
            fontSize = baseSize.fontSizeMediumMid
        ),
        textMediumLarge = baseTextStyle.copy(
            fontSize = baseSize.fontSizeMediumLarge
        ),
        textLarge = baseTextStyle.copy(
            fontSize = baseSize.fontSizeLarge
        ),
        textXLarge = baseTextStyle.copy(
            fontSize = baseSize.fontSizeXLarge
        ),
        textXXLarge = baseTextStyle.copy(
            fontSize = baseSize.fontSizeXXLarge
        ),
        textXXXLarge = baseTextStyle.copy(
            fontSize = baseSize.fontSizeXXXLarge
        ),
        textBig = baseTextStyle.copy(
            fontSize = baseSize.fontSizeBig
        ),
        textXBig = baseTextStyle.copy(
            fontSize = baseSize.fontSizeXBig
        ),
        textHuge = baseTextStyle.copy(
            fontSize = baseSize.fontSizeHuge
        ),
        textGiant = baseTextStyle.copy(
            fontSize = baseSize.fontSizeGiant
        ),
        textMediumLargeMid = baseTextStyle.copy(
            fontSize = baseSize.fontSizeMediumLargeMid
        ),
        textXLargeMid = baseTextStyle.copy(
            fontSize = baseSize.fontSizeXLargeMid
        ),

    )
}

/**
 * The whole Kolt size scale under one role. **Android UI uses [M3TextRoles] (`Kolt.typography.m3`) only**;
 * steps whose size is not an M3 size (6-10, 13, 15, 17, 18, 20, 40, 48 sp) are deprecated and kept for
 * compatibility. The surviving steps equal M3 sizes only when `compactText = false` (the default).
 * Properties reference [BaseTextStyles]' `text*`
 * styles directly (no copies). New steps go at the end, like the constructor params.
 */
@Suppress("DEPRECATION") // reads the text* storage; public API is this class
class TextScale internal constructor(steps: BaseTextStyles) {
    @Deprecated("Not an M3 size. Use Kolt.typography.m3.labelSmall.", ReplaceWith("Kolt.typography.m3.labelSmall", "kolt.composekmp.theme.Kolt"))
    val minimum: TextStyle = steps.textMinimum
    @Deprecated("Not an M3 size. Use Kolt.typography.m3.labelSmall.", ReplaceWith("Kolt.typography.m3.labelSmall", "kolt.composekmp.theme.Kolt"))
    val tiny: TextStyle = steps.textTiny
    @Deprecated("Not an M3 size. Use Kolt.typography.m3.labelSmall.", ReplaceWith("Kolt.typography.m3.labelSmall", "kolt.composekmp.theme.Kolt"))
    val xxxSmall: TextStyle = steps.textXXXSmall
    @Deprecated("Not an M3 size. Use Kolt.typography.m3.labelSmall.", ReplaceWith("Kolt.typography.m3.labelSmall", "kolt.composekmp.theme.Kolt"))
    val xxSmall: TextStyle = steps.textXXSmall
    @Deprecated("Not an M3 size. Use Kolt.typography.m3.labelSmall.", ReplaceWith("Kolt.typography.m3.labelSmall", "kolt.composekmp.theme.Kolt"))
    val xSmall: TextStyle = steps.textXSmall
    val xSmallMedium: TextStyle = steps.textXSmallMedium
    val small: TextStyle = steps.textSmall
    @Deprecated("Not an M3 size. Use Kolt.typography.m3.labelMedium.", ReplaceWith("Kolt.typography.m3.labelMedium", "kolt.composekmp.theme.Kolt"))
    val smallMedium: TextStyle = steps.textSmallMedium
    val medium: TextStyle = steps.textMedium
    @Deprecated("Not an M3 size. Use Kolt.typography.m3.bodyMedium.", ReplaceWith("Kolt.typography.m3.bodyMedium", "kolt.composekmp.theme.Kolt"))
    val mediumMid: TextStyle = steps.textMediumMid
    val mediumLarge: TextStyle = steps.textMediumLarge
    @Deprecated("Not an M3 size. Use Kolt.typography.m3.bodyLarge.", ReplaceWith("Kolt.typography.m3.bodyLarge", "kolt.composekmp.theme.Kolt"))
    val mediumLargeMid: TextStyle = steps.textMediumLargeMid
    @Deprecated("Not an M3 size. Use Kolt.typography.m3.titleMedium.", ReplaceWith("Kolt.typography.m3.titleMedium", "kolt.composekmp.theme.Kolt"))
    val large: TextStyle = steps.textLarge
    @Deprecated("Not an M3 size. Use Kolt.typography.m3.titleLarge.", ReplaceWith("Kolt.typography.m3.titleLarge", "kolt.composekmp.theme.Kolt"))
    val xLarge: TextStyle = steps.textXLarge
    val xLargeMid: TextStyle = steps.textXLargeMid
    val xxLarge: TextStyle = steps.textXXLarge
    val xxxLarge: TextStyle = steps.textXXXLarge
    val big: TextStyle = steps.textBig
    val xBig: TextStyle = steps.textXBig
    @Deprecated("Not an M3 size. Use Kolt.typography.m3.displayMedium.", ReplaceWith("Kolt.typography.m3.displayMedium", "kolt.composekmp.theme.Kolt"))
    val huge: TextStyle = steps.textHuge
    @Deprecated("Not an M3 size. Use Kolt.typography.m3.displayLarge.", ReplaceWith("Kolt.typography.m3.displayLarge", "kolt.composekmp.theme.Kolt"))
    val giant: TextStyle = steps.textGiant
}

val TextStyle.thin get() = this.copy(fontWeight = FontWeight.Thin)
val TextStyle.extraLight get() = this.copy(fontWeight = FontWeight.ExtraLight)
val TextStyle.light get() = this.copy(fontWeight = FontWeight.Light)
val TextStyle.normal get() = this.copy(fontWeight = FontWeight.Normal)
val TextStyle.medium get() = this.copy(fontWeight = FontWeight.Medium)
val TextStyle.semiBold get() = this.copy(fontWeight = FontWeight.SemiBold)
val TextStyle.bold get() = this.copy(fontWeight = FontWeight.Bold)
val TextStyle.extraBold get() = this.copy(fontWeight = FontWeight.ExtraBold)
val TextStyle.black get() = this.copy(fontWeight = FontWeight.Black)

/** Opt-in line height as a multiple of the style's own font size (1.5f = 150%); steps keep the platform default otherwise. */
fun TextStyle.withLineHeight(multiplier: Float = 1.5f) = copy(lineHeight = multiplier.em)

/** Opt-in letter spacing as a multiple of the style's own font size (0.04f = 4%); negative tightens. */
fun TextStyle.withLetterSpacing(multiplier: Float) = copy(letterSpacing = multiplier.em)



val TextStyle.italic get() = this.copy(fontStyle = FontStyle.Italic)
val TextStyle.thinItalic get() = this.copy(fontWeight = FontWeight.Thin, fontStyle = FontStyle.Italic)
val TextStyle.extraLightItalic get() = this.copy(fontWeight = FontWeight.ExtraLight, fontStyle = FontStyle.Italic)
val TextStyle.lightItalic get() = this.copy(fontWeight = FontWeight.Light, fontStyle = FontStyle.Italic)
val TextStyle.mediumItalic get() = this.copy(fontWeight = FontWeight.Medium, fontStyle = FontStyle.Italic)
val TextStyle.semiBoldItalic get() = this.copy(fontWeight = FontWeight.SemiBold, fontStyle = FontStyle.Italic)
val TextStyle.boldItalic get() = this.copy(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)
val TextStyle.extraBoldItalic get() = this.copy(fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic)
val TextStyle.blackItalic get() = this.copy(fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)

val LocalTypography  by lazy { staticCompositionLocalOf { BaseTextStyles() } }

