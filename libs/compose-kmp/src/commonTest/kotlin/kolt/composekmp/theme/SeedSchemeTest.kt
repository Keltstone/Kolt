package kolt.composekmp.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SeedSchemeTest {
    private fun pairs(s: ColorScheme): List<Triple<String, Color, Color>> {
        val surfaces = listOf(
            "surface" to s.surface, "surfaceDim" to s.surfaceDim, "surfaceBright" to s.surfaceBright,
            "container" to s.surfaceContainer, "containerLowest" to s.surfaceContainerLowest, "containerLow" to s.surfaceContainerLow,
            "containerHigh" to s.surfaceContainerHigh, "containerHighest" to s.surfaceContainerHighest,
        )
        return buildList {
            add(Triple("onPrimary/primary", s.onPrimary, s.primary))
            add(Triple("onPrimaryContainer/primaryContainer", s.onPrimaryContainer, s.primaryContainer))
            add(Triple("onSecondary/secondary", s.onSecondary, s.secondary))
            add(Triple("onSecondaryContainer/secondaryContainer", s.onSecondaryContainer, s.secondaryContainer))
            add(Triple("onTertiary/tertiary", s.onTertiary, s.tertiary))
            add(Triple("onTertiaryContainer/tertiaryContainer", s.onTertiaryContainer, s.tertiaryContainer))
            add(Triple("onError/error", s.onError, s.error))
            add(Triple("onErrorContainer/errorContainer", s.onErrorContainer, s.errorContainer))
            add(Triple("onBackground/background", s.onBackground, s.background))
            add(Triple("inverseOnSurface/inverseSurface", s.inverseOnSurface, s.inverseSurface))
            add(Triple("onSurfaceVariant/surfaceVariant", s.onSurfaceVariant, s.surfaceVariant))
            surfaces.forEach { (n, c) ->
                add(Triple("onSurface/$n", s.onSurface, c)); add(Triple("onSurfaceVariant/$n", s.onSurfaceVariant, c))
                add(Triple("primary/$n", s.primary, c)); add(Triple("error/$n", s.error, c)) // accent text on surfaces
            }
            add(Triple("outline/surface (3:1 UI)", s.outline, s.surface))
        }
    }

    private fun scheme(seed: KoltSeed, dark: Boolean) = seed.scheme(dark)

    @Test fun everyPresetPassesWcagAa() {
        println("CONTRAST seed mode | min text pair | ratio | lowest UI pair")
        for (seed in KoltSeed.entries) for (dark in listOf(false, true)) {
            val all = pairs(scheme(seed, dark))
            val text = all.filter { !it.first.startsWith("outline") }
            for ((name, fg, bg) in text) {
                val min = if (name.startsWith("primary/") || name.startsWith("error/")) 3f else 4.5f // accent on surface: large/UI use
                assertTrue(contrast(fg, bg) >= min, "$seed dark=$dark $name = ${contrast(fg, bg)}")
            }
            val (n, f, b) = all.last()
            assertTrue(contrast(f, b) >= 3f, "$seed dark=$dark $n = ${contrast(f, b)}")
            val worst = text.filter { !it.first.startsWith("primary/") && !it.first.startsWith("error/") }.minBy { contrast(it.second, it.third) }
            val k = scheme(seed, dark)
            fun r(a: Color, b: Color) = (contrast(a, b) * 100).toInt() / 100f
            println("TABLE $seed ${if (dark) "dark" else "light"} | onSurface/surface ${r(k.onSurface, k.surface)} | onPrimary/primary ${r(k.onPrimary, k.primary)} | onPrimaryContainer/container ${r(k.onPrimaryContainer, k.primaryContainer)} | onSurfaceVariant/surface ${r(k.onSurfaceVariant, k.surface)} | primary/surface ${r(k.primary, k.surface)} | error/surface ${r(k.error, k.surface)} | outline/surface ${r(k.outline, k.surface)}")
            println("CONTRAST $seed ${if (dark) "dark" else "light"} | ${worst.first} | ${contrast(worst.second, worst.third)} | outline ${contrast(f, b)}")
        }
    }

    @Test fun surfacesAreNearNeutral() {
        for (seed in KoltSeed.entries) for (dark in listOf(false, true)) {
            val c = scheme(seed, dark).surface
            val spread = maxOf(c.red, c.green, c.blue) - minOf(c.red, c.green, c.blue)
            assertTrue(spread < 0.06f, "$seed dark=$dark surface spread $spread")
        }
    }

    @Test fun keelPassBluePinsPrototype() {
        val l = scheme(KoltSeed.KeelPassBlue, false); val d = scheme(KoltSeed.KeelPassBlue, true)
        assertEquals(Color(0xFFF8F9FD), l.surface); assertEquals(Color(0xFF111318), d.surface)
        assertEquals(Color(0xFF0B57D0), l.primary); assertEquals(Color(0xFF8AB4F8), d.primary)
        assertEquals(Color(0xFFD3E3FD), l.primaryContainer); assertEquals(Color(0xFF004494), d.primaryContainer)
    }

    @Test fun mappingTones() {
        // primary 40/80, onPrimary 100/20, primaryContainer 90/30, onPrimaryContainer 10/90, outline 50/60, outlineVariant 80/30.
        fun tone(c: Color) = Hct.fromArgb(c.toArgb()).tone
        val l = scheme(KoltSeed.Teal, false); val d = scheme(KoltSeed.Teal, true)
        listOf(l.primary to 40.0, l.onPrimary to 100.0, l.primaryContainer to 90.0, l.onPrimaryContainer to 10.0,
            l.surface to 98.0, l.outline to 50.0, l.outlineVariant to 80.0,
            d.primary to 80.0, d.onPrimary to 20.0, d.primaryContainer to 30.0, d.onPrimaryContainer to 90.0,
            d.surface to 6.0, d.outline to 60.0, d.outlineVariant to 30.0,
        ).forEach { (c, t) -> assertTrue(kotlin.math.abs(tone(c) - t) < 1.0, "expected tone $t got ${tone(c)}") }
    }

    @Test fun defaultPaletteIsFixedKeelPassBlue() {
        assertEquals(KoltPalette.Fixed(KoltSeed.KeelPassBlue), KoltPalette.Default)
        assertEquals(6, KoltSeed.entries.size)
    }
}
