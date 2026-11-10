package kolt.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kolt.composekmp.theme.AppleTheme
import kolt.composekmp.theme.Kolt
import kolt.composekmp.theme.KoltPalette
import kolt.composekmp.theme.KoltSeed
import kolt.composekmp.theme.KoltTheme

/** Every theme (6 seeds + Expressive), light and dark, then every M3 and Apple type role. */
@Composable
fun ThemesTypeShowcase() {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        ThemeGallery()
        TypeRolesSheet(apple = false)
        AppleTheme(isDarkTheme = false) { TypeRolesSheet(apple = true) }
    }
}

private val palettes: List<Pair<String, KoltPalette>> =
    KoltSeed.entries.map { it.name to KoltPalette.Fixed(it) } + ("Expressive" to KoltPalette.Expressive)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeGallery() {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for ((name, palette) in palettes) for (dark in listOf(false, true)) {
            KoltTheme(isDarkTheme = dark, palette = palette) { ThemeCard("$name · ${if (dark) "dark" else "light"}") }
        }
    }
}

@Composable
private fun ThemeCard(title: String) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.width(250.dp).background(c.surface, RoundedCornerShape(12.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = Kolt.typography.m3.titleMedium, color = c.onSurface)
        Text("Body text on surface, with a tint you barely see.", style = Kolt.typography.m3.bodyMedium, color = c.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Swatch("Pri", c.primary, c.onPrimary); Swatch("Sec", c.secondary, c.onSecondary)
            Swatch("Ter", c.tertiary, c.onTertiary); Swatch("Err", c.error, c.onError)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Swatch("PriC", c.primaryContainer, c.onPrimaryContainer); Swatch("SecC", c.secondaryContainer, c.onSecondaryContainer)
            Swatch("TerC", c.tertiaryContainer, c.onTertiaryContainer)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (s in listOf(c.surfaceContainerLowest, c.surfaceContainerLow, c.surfaceContainer, c.surfaceContainerHigh, c.surfaceContainerHighest))
                Box(Modifier.width(36.dp).height(24.dp).background(s, RoundedCornerShape(4.dp)))
        }
    }
}

@Composable
private fun Swatch(label: String, bg: Color, fg: Color) {
    Box(Modifier.width(52.dp).height(32.dp).background(bg, RoundedCornerShape(6.dp)), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Text(label, style = Kolt.typography.m3.labelSmall, color = fg)
    }
}

@Composable
fun TypeRolesSheet(apple: Boolean) {
    val t = Kolt.typography
    val roles: List<Pair<String, TextStyle>> = if (apple) with(t.apple) {
        listOf("largeTitle" to largeTitle, "title1" to title1, "title2" to title2, "title3" to title3, "headline" to headline,
            "body" to body, "callout" to callout, "subheadline" to subheadline, "footnote" to footnote, "caption1" to caption1, "caption2" to caption2)
    } else with(t.m3) {
        listOf("displayLarge" to displayLarge, "displayMedium" to displayMedium, "displaySmall" to displaySmall,
            "headlineLarge" to headlineLarge, "headlineMedium" to headlineMedium, "headlineSmall" to headlineSmall,
            "titleLarge" to titleLarge, "titleMedium" to titleMedium, "titleSmall" to titleSmall,
            "bodyLarge" to bodyLarge, "bodyMedium" to bodyMedium, "bodySmall" to bodySmall,
            "labelLarge" to labelLarge, "labelMedium" to labelMedium, "labelSmall" to labelSmall)
    }
    Column(Modifier.fillMaxWidth().background(Color.White).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(if (apple) "Apple text styles" else "Material 3 type scale", color = Color.Black, style = Kolt.typography.m3.labelLarge)
        for ((name, style) in roles) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(
                    "${style.fontSize.value.toInt()}/${style.lineHeight.value.toInt()} w${style.fontWeight?.weight} ${style.letterSpacing.value}",
                    Modifier.width(150.dp), color = Color.Gray, style = Kolt.typography.m3.labelSmall,
                )
                Text(name, color = Color.Black, style = style)
            }
        }
    }
}
