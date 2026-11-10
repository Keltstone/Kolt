package kolt.composekmp.theme

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ThemeProvidersTest {

    @Test
    fun defaultProviderKeepsNeutralLayout() = runComposeUiTest {
        var layout: KoltLayout? = null
        var primary: androidx.compose.ui.graphics.Color? = null
        setContent { CompositionBaseProvider(isDarkTheme = false) { layout = Kolt.layout; primary = Kolt.colors.primary } }
        assertEquals(KoltLayout(), layout)
        assertEquals(getLightColors().primary, primary)
    }

    @Test
    fun koltThemeAppliesSchemeAndCustomize() = runComposeUiTest {
        var layout: KoltLayout? = null
        var primary: androidx.compose.ui.graphics.Color? = null
        var side: androidx.compose.ui.unit.Dp? = null
        setContent {
            KoltTheme(
                isDarkTheme = false, colorScheme = M3Schemes.blue(false),
                customize = { it.copy(layout = it.layout.copy(screenSide = 28.dp)) },
            ) { layout = Kolt.layout; primary = Kolt.colors.primary; side = Kolt.sizes.paddingMedium }
        }
        assertEquals(28.dp, layout?.screenSide)
        assertEquals(56.dp, layout?.ctaPrimaryHeight)
        assertEquals(28.sp, layout?.screenTitle?.fontSize)
        assertEquals(M3Schemes.blue(false).primary, primary)
        assertEquals(16.dp, side)
    }

    @Test
    fun koltThemeWithoutArgsIsFixedKeelPassBlueNotDynamic() = runComposeUiTest {
        var primary: androidx.compose.ui.graphics.Color? = null
        setContent { KoltTheme(isDarkTheme = false) { primary = Kolt.colors.primary } }
        assertEquals(KoltSeed.KeelPassBlue.scheme(false).primary, primary)
    }

    @Test
    fun expressiveFallsBackToKeelPassBlueWithoutDynamicColour() = runComposeUiTest {
        var primary: androidx.compose.ui.graphics.Color? = null
        setContent { KoltTheme(isDarkTheme = true, palette = KoltPalette.Expressive) { primary = Kolt.colors.primary } }
        assertEquals(KoltSeed.KeelPassBlue.scheme(true).primary, primary) // desktop has no wallpaper/accent
    }

    @Test
    fun namedSeedAndCompactTextFlagLeaveM3RolesUntouched() = runComposeUiTest {
        var teal: androidx.compose.ui.graphics.Color? = null
        val sizes = mutableListOf<androidx.compose.ui.unit.TextUnit>()
        setContent {
            KoltTheme(isDarkTheme = false, palette = KoltPalette.Fixed(KoltSeed.Teal)) { teal = Kolt.colors.primary; sizes += Kolt.typography.m3.bodyLarge.fontSize }
            KoltTheme(isDarkTheme = false, compactText = true) { sizes += Kolt.typography.m3.bodyLarge.fontSize }
        }
        assertEquals(KoltSeed.Teal.scheme(false).primary, teal)
        assertEquals(listOf(16.sp, 16.sp), sizes)
    }

    @Test
    fun appleThemeProvidesAppleLayoutAndDarkTint() = runComposeUiTest {
        var layout: KoltLayout? = null
        var primary: androidx.compose.ui.graphics.Color? = null
        setContent { AppleTheme(isDarkTheme = true) { layout = Kolt.layout; primary = Kolt.colors.primary } }
        assertEquals(16.dp, layout?.screenSide)
        assertEquals(TitleStyle.Large, layout?.titleStyle)
        assertEquals(AppleBlueDark, primary)
    }
}
