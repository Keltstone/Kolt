package kolt.composekmp.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Reference values: material-color-utilities Cam16 / Hct tests (sRGB primaries, white, black). */
class HctTest {
    private fun near(expected: Double, actual: Double, tol: Double, what: String) =
        assertTrue(abs(expected - actual) <= tol, "$what expected $expected got $actual")

    private fun check(argb: Int, hue: Double, chroma: Double, tone: Double) {
        val h = Hct.fromArgb(argb)
        near(hue, h.hue, 0.1, "hue")
        near(chroma, h.chroma, 0.1, "chroma")
        near(tone, h.tone, 0.1, "tone")
    }

    @Test fun redGreenBlueMatchReference() {
        check(0xFFFF0000.toInt(), 27.408, 113.357, 53.237)
        check(0xFF00FF00.toInt(), 142.139, 108.410, 87.737)
        check(0xFF0000FF.toInt(), 282.788, 87.230, 32.302)
    }

    @Test fun whiteAndBlack() {
        check(0xFFFFFFFF.toInt(), 209.492, 2.869, 100.0)
        assertEquals(0xFF000000.toInt(), Hct.solve(0.0, 0.0, 0.0))
        assertEquals(0xFFFFFFFF.toInt(), Hct.solve(0.0, 0.0, 100.0))
    }

    @Test fun solveRoundTripsInGamutColours() {
        for (argb in listOf(0xFF0B57D0.toInt(), 0xFF6750A4.toInt(), 0xFF2E7D32.toInt(), 0xFFE65100.toInt(), 0xFF8AB4F8.toInt())) {
            val h = Hct.fromArgb(argb)
            val back = Hct.fromArgb(Hct.solve(h.hue, h.chroma, h.tone))
            near(h.tone, back.tone, 0.5, "tone ${argb.toString(16)}")
            near(h.hue, back.hue, 1.5, "hue ${argb.toString(16)}")
            near(h.chroma, back.chroma, 2.5, "chroma ${argb.toString(16)}")
        }
    }

    @Test fun toneIsExactForAnyHueAndChroma() {
        for (hue in listOf(0.0, 60.0, 120.0, 200.0, 280.0, 340.0)) for (t in listOf(10, 30, 50, 80, 95)) {
            val argb = Hct.solve(hue, 60.0, t.toDouble())
            near(t.toDouble(), Hct.fromArgb(argb).tone, 0.6, "tone h=$hue t=$t")
        }
    }
}

class SeedSchemeReferenceTest {
    private fun near(expected: Int, actual: Color, tol: Int = 3) {
        val a = actual.toArgb()
        for (shift in listOf(16, 8, 0)) {
            val d = abs(((expected shr shift) and 0xFF) - ((a shr shift) and 0xFF))
            assertTrue(d <= tol, "expected ${expected.toUInt().toString(16)} got ${a.toUInt().toString(16)}")
        }
    }

    /** Material baseline (seed #6750A4) published colours: primary/secondary/tertiary/container/outline tones. */
    @Test fun baselineSeedReproducesPublishedMaterialPalette() {
        val s = seedColorScheme(Color(0xFF6750A4), false)
        near(0xFF6750A4.toInt(), s.primary, 1)
        near(0xFF625B71.toInt(), s.secondary, 1)
        near(0xFF7D5260.toInt(), s.tertiary, 2)
        near(0xFFEADDFF.toInt(), s.primaryContainer)
        near(0xFF79747E.toInt(), s.outline)
        near(0xFFCAC4D0.toInt(), s.outlineVariant)
        near(0xFFFEF7FF.toInt(), s.surface, 4) // neutral tint differs slightly (chroma 6 vs hand-tuned baseline)
    }
}
