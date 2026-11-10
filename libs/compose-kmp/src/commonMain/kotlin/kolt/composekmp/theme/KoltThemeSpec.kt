package kolt.composekmp.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember

/**
 * Everything a Kolt theme decides. Presets and app customisations are `(spec) -> spec.copy(...)`:
 * shared values (4dp spacing scale, type steps, font) stay in the base and are never repeated.
 */
data class KoltThemeSpec(
    val colors: BaseColors,
    val sizes: Sizes,
    val typography: BaseTextStyles,
    val layout: KoltLayout,
)

/** What a platform theme adds on top of the shared base. Internal: apps use [customize] instead. */
internal class KoltPreset(
    /** null keeps the Kolt palette and the enclosing Material scheme. */
    val scheme: ColorScheme? = null,
    val roles: (BaseTextStyles) -> Typography = ::createTextRoles,
    val shapes: Shapes? = null,
    val ripple: Boolean = true,
    val spec: (KoltThemeSpec, Typography) -> KoltThemeSpec,
)

/**
 * Wraps [CompositionBaseProvider] (Kolt.* defaults, fonts, dark mode untouched), then re-provides
 * the locals with [preset] and the app's [customize] applied.
 * [compactText] = false (the default on every theme) keeps the font steps at their unscaled values; true keeps
 * the Android <400dp step down-scaling. The M3 / Apple roles are never width-scaled either way. Only font
 * sizes change with this flag: paddings, icons and radii are untouched.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KoltThemeProvider(
    isDarkTheme: Boolean?,
    font: AppFont,
    compactText: Boolean,
    preset: KoltPreset,
    customize: (KoltThemeSpec) -> KoltThemeSpec,
    content: @Composable () -> Unit,
) {
    CompositionBaseProvider(isDarkTheme = isDarkTheme, font = font) {
        val current = KoltThemeSpec(Kolt.colors, Kolt.sizes, Kolt.typography, Kolt.layout)
        val uiSizes = if (compactText) Kolt.uiSizes else Kolt.uiSizes.withDefaultFonts(defaultUiSizes())
        val base = if (compactText) current else {
            val sizes = current.sizes.withDefaultFonts(defaultSizes())
            current.copy(sizes = sizes, typography = createBaseTypography(sizes, current.typography.baseTextStyle.fontFamily))
        }
        val spec = remember(base, preset, customize) {
            customize(preset.spec(base, preset.roles(base.typography)))
        }
        CompositionLocalProvider(
            LocalColors provides spec.colors,
            LocalUiColors provides spec.colors.toUiColors(),
            LocalSizes provides spec.sizes,
            LocalUiSizes provides uiSizes,
            LocalTypography provides spec.typography,
            LocalLayout provides spec.layout,
            LocalRippleConfiguration provides if (preset.ripple) LocalRippleConfiguration.current else null,
        ) {
            MaterialTheme(
                colorScheme = preset.scheme ?: MaterialTheme.colorScheme,
                typography = remember(spec.typography) { preset.roles(spec.typography) },
                shapes = preset.shapes ?: MaterialTheme.shapes,
                content = content,
            )
        }
    }
}

private fun Sizes.withDefaultFonts(d: Sizes) = copy(
    fontSizeMinimum = d.fontSizeMinimum, fontSizeTiny = d.fontSizeTiny, fontSizeXXXSmall = d.fontSizeXXXSmall,
    fontSizeXXSmall = d.fontSizeXXSmall, fontSizeXSmall = d.fontSizeXSmall, fontSizeXSmallMedium = d.fontSizeXSmallMedium,
    fontSizeSmall = d.fontSizeSmall, fontSizeSmallMedium = d.fontSizeSmallMedium, fontSizeMedium = d.fontSizeMedium,
    fontSizeMediumMid = d.fontSizeMediumMid, fontSizeMediumLarge = d.fontSizeMediumLarge, fontSizeLarge = d.fontSizeLarge,
    fontSizeXLarge = d.fontSizeXLarge, fontSizeXXLarge = d.fontSizeXXLarge, fontSizeXXXLarge = d.fontSizeXXXLarge,
    fontSizeBig = d.fontSizeBig, fontSizeXBig = d.fontSizeXBig, fontSizeHuge = d.fontSizeHuge, fontSizeGiant = d.fontSizeGiant,
    fontSizeMediumLargeMid = d.fontSizeMediumLargeMid, fontSizeXLargeMid = d.fontSizeXLargeMid,
)

private fun UiSizes.withDefaultFonts(d: UiSizes) = copy(
    fontSizeMinimum = d.fontSizeMinimum, fontSizeTiny = d.fontSizeTiny, fontSizeXXXSmall = d.fontSizeXXXSmall,
    fontSizeXXSmall = d.fontSizeXXSmall, fontSizeXSmall = d.fontSizeXSmall, fontSizeXSmallMedium = d.fontSizeXSmallMedium,
    fontSizeSmall = d.fontSizeSmall, fontSizeSmallMedium = d.fontSizeSmallMedium, fontSizeMedium = d.fontSizeMedium,
    fontSizeMediumMid = d.fontSizeMediumMid, fontSizeMediumLarge = d.fontSizeMediumLarge, fontSizeLarge = d.fontSizeLarge,
    fontSizeXLarge = d.fontSizeXLarge, fontSizeXXLarge = d.fontSizeXXLarge, fontSizeXXXLarge = d.fontSizeXXXLarge,
    fontSizeBig = d.fontSizeBig, fontSizeXBig = d.fontSizeXBig, fontSizeHuge = d.fontSizeHuge, fontSizeGiant = d.fontSizeGiant,
    fontSizeMediumLargeMid = d.fontSizeMediumLargeMid, fontSizeXLargeMid = d.fontSizeXLargeMid,
)
