package kolt.composekmp.theme

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Material's HCT colour space: CAM16 hue and chroma + CIE L* tone, under the default sRGB / D65
 * viewing conditions (same as material-color-utilities). Implemented here so Kolt needs no extra
 * dependency; checked against the published CAM16 reference values in `HctTest`.
 *
 * ponytail: hue/chroma solver is the iterative J-search (not the newer closed-form HctSolver):
 * same results to within ~1 RGB step; swap for HctSolver if bit-exact output is ever needed.
 */
internal data class Hct(val hue: Double, val chroma: Double, val tone: Double) {
    fun toArgb(): Int = solve(hue, chroma, tone)

    companion object {
        fun fromArgb(argb: Int): Hct {
            val r = linearized((argb shr 16) and 0xFF)
            val g = linearized((argb shr 8) and 0xFF)
            val b = linearized(argb and 0xFF)
            val x = 0.41233895 * r + 0.35762064 * g + 0.18051042 * b
            val y = 0.2126 * r + 0.7152 * g + 0.0722 * b
            val z = 0.01932141 * r + 0.11916382 * g + 0.95034478 * b
            val rD = V.rgbD[0] * (0.401288 * x + 0.650173 * y - 0.051461 * z)
            val gD = V.rgbD[1] * (-0.250268 * x + 1.204414 * y + 0.045854 * z)
            val bD = V.rgbD[2] * (-0.002079 * x + 0.048952 * y + 0.953127 * z)
            fun adapt(d: Double): Double {
                val f = (V.fl * abs(d) / 100.0).pow(0.42)
                return sign(d) * 400.0 * f / (f + 27.13)
            }
            val rA = adapt(rD); val gA = adapt(gD); val bA = adapt(bD)
            val a = (11.0 * rA - 12.0 * gA + bA) / 11.0
            val bb = (rA + gA - 2.0 * bA) / 9.0
            val u = (20.0 * rA + 20.0 * gA + 21.0 * bA) / 20.0
            val p2 = (40.0 * rA + 20.0 * gA + bA) / 20.0
            var hue = atan2(bb, a) * 180.0 / PI
            if (hue < 0) hue += 360.0
            val j = 100.0 * (p2 * V.nbb / V.aw).pow(V.c * V.z)
            val huePrime = if (hue < 20.14) hue + 360.0 else hue
            val eHue = 0.25 * (cos(huePrime * PI / 180.0 + 2.0) + 3.8)
            val p1 = 50000.0 / 13.0 * eHue * V.nc * V.ncb
            val t = p1 * hypot(a, bb) / (u + 0.305)
            val alpha = t.pow(0.9) * (1.64 - 0.29.pow(V.n)).pow(0.73)
            return Hct(hue, alpha * sqrt(j / 100.0), lstarFromY(y))
        }

        /** Nearest in-gamut sRGB colour; chroma is reduced when (hue, tone) cannot reach it. */
        fun solve(hue: Double, chroma: Double, tone: Double): Int {
            if (chroma < 1.0 || tone <= 0.0 || tone >= 100.0) return gray(tone)
            val h = ((hue % 360.0) + 360.0) % 360.0
            val y = yFromLstar(tone)
            var low = 0.0
            var high = chroma
            var mid = chroma
            var answer: Int? = null
            var first = true
            while (abs(low - high) >= 0.4) {
                val found = byJ(h * PI / 180.0, mid, y)
                if (found != null) {
                    if (first) return found
                    answer = found
                    low = mid
                } else {
                    high = mid
                }
                first = false
                mid = low + (high - low) / 2.0
            }
            return answer ?: gray(tone)
        }

        private fun byJ(hueRad: Double, chroma: Double, y: Double): Int? {
            var j = sqrt(y) * 11.0
            val tInner = 1.0 / (1.64 - 0.29.pow(V.n)).pow(0.73)
            val eHue = 0.25 * (cos(hueRad + 2.0) + 3.8)
            val p1 = eHue * (50000.0 / 13.0) * V.nc * V.ncb
            val hSin = sin(hueRad)
            val hCos = cos(hueRad)
            for (i in 0 until 5) {
                val jN = j / 100.0
                val alpha = if (chroma == 0.0 || j == 0.0) 0.0 else chroma / sqrt(jN)
                val t = (alpha * tInner).pow(1.0 / 0.9)
                val p2 = V.aw * jN.pow(1.0 / V.c / V.z) / V.nbb
                val gamma = 23.0 * (p2 + 0.305) * t / (23.0 * p1 + 11.0 * t * hCos + 108.0 * t * hSin)
                val a = gamma * hCos
                val b = gamma * hSin
                val rS = unadapt((460.0 * p2 + 451.0 * a + 288.0 * b) / 1403.0)
                val gS = unadapt((460.0 * p2 - 891.0 * a - 261.0 * b) / 1403.0)
                val bS = unadapt((460.0 * p2 - 220.0 * a - 6300.0 * b) / 1403.0)
                val m = V.linFromScaled
                val lr = m[0] * rS + m[1] * gS + m[2] * bS
                val lg = m[3] * rS + m[4] * gS + m[5] * bS
                val lb = m[6] * rS + m[7] * gS + m[8] * bS
                if (lr < 0 || lg < 0 || lb < 0) return null
                val fnj = 0.2126 * lr + 0.7152 * lg + 0.0722 * lb
                if (fnj <= 0) return null
                if (i == 4 || abs(fnj - y) < 0.002) {
                    if (lr > 100.01 || lg > 100.01 || lb > 100.01) return null
                    return argb(delinearized(lr), delinearized(lg), delinearized(lb))
                }
                j -= (fnj - y) * j / (2.0 * fnj)
            }
            return null
        }

        private fun unadapt(adapted: Double): Double {
            val abs = abs(adapted)
            return sign(adapted) * max(0.0, 27.13 * abs / (400.0 - abs)).pow(1.0 / 0.42)
        }

        private fun gray(tone: Double): Int {
            val v = delinearized(yFromLstar(tone))
            return argb(v, v, v)
        }

        private fun argb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

        fun yFromLstar(l: Double): Double =
            if (l > 8.0) ((l + 16.0) / 116.0).pow(3.0) * 100.0 else l / (24389.0 / 27.0) * 100.0

        fun lstarFromY(y: Double): Double {
            val yn = y / 100.0
            return if (yn <= 216.0 / 24389.0) 24389.0 / 27.0 * yn else 116.0 * cbrt(yn) - 16.0
        }

        private fun linearized(c: Int): Double {
            val n = c / 255.0
            return (if (n <= 0.040449936) n / 12.92 else ((n + 0.055) / 1.055).pow(2.4)) * 100.0
        }

        private fun delinearized(l: Double): Int {
            val n = l / 100.0
            val d = if (n <= 0.0031308) n * 12.92 else 1.055 * n.pow(1.0 / 2.4) - 0.055
            return (d * 255.0).roundToInt().coerceIn(0, 255)
        }
    }

    /** Default viewing conditions: sRGB, D65 white, 200 lux, L*50 background, average surround. */
    private object V {
        val n: Double
        val aw: Double
        val nbb: Double
        val ncb: Double
        val c: Double
        val nc: Double
        val z: Double
        val fl: Double
        val rgbD: DoubleArray
        /** Row-major 3x3: CAM16 scaled-discounted cone response -> linear sRGB (0..100). */
        val linFromScaled: DoubleArray

        init {
            val white = doubleArrayOf(95.047, 100.0, 108.883)
            val la = 200.0 / PI * yFromLstar(50.0) / 100.0
            val rW = 0.401288 * white[0] + 0.650173 * white[1] - 0.051461 * white[2]
            val gW = -0.250268 * white[0] + 1.204414 * white[1] + 0.045854 * white[2]
            val bW = -0.002079 * white[0] + 0.048952 * white[1] + 0.953127 * white[2]
            val f = 1.0 // average surround (2.0 / 10 + 0.8)
            c = 0.69
            nc = f
            val d = (f * (1.0 - (1.0 / 3.6) * exp((-la - 42.0) / 92.0))).coerceIn(0.0, 1.0)
            rgbD = doubleArrayOf(d * (100.0 / rW) + 1.0 - d, d * (100.0 / gW) + 1.0 - d, d * (100.0 / bW) + 1.0 - d)
            val k = 1.0 / (5.0 * la + 1.0)
            val k4 = k * k * k * k
            val k4F = 1.0 - k4
            fl = k4 * la + 0.1 * k4F * k4F * cbrt(5.0 * la)
            n = yFromLstar(50.0) / white[1]
            z = 1.48 + sqrt(n)
            nbb = 0.725 / n.pow(0.2)
            ncb = nbb
            fun af(w: Double, dd: Double): Double {
                val x = (fl * dd * w / 100.0).pow(0.42)
                return 400.0 * x / (x + 27.13)
            }
            aw = (40.0 * af(rW, rgbD[0]) + 20.0 * af(gW, rgbD[1]) + af(bW, rgbD[2])) / 20.0 * nbb

            // scaled = (fl/100) * diag(rgbD) * M16 * XYZ(linRGB); invert it once.
            val xyz = arrayOf(
                doubleArrayOf(0.41233895, 0.35762064, 0.18051042),
                doubleArrayOf(0.2126, 0.7152, 0.0722),
                doubleArrayOf(0.01932141, 0.11916382, 0.95034478),
            )
            val m16 = arrayOf(
                doubleArrayOf(0.401288, 0.650173, -0.051461),
                doubleArrayOf(-0.250268, 1.204414, 0.045854),
                doubleArrayOf(-0.002079, 0.048952, 0.953127),
            )
            val fwd = DoubleArray(9)
            for (r in 0..2) for (cc in 0..2) {
                var s = 0.0
                for (k2 in 0..2) s += m16[r][k2] * xyz[k2][cc]
                fwd[r * 3 + cc] = s * rgbD[r] * fl / 100.0
            }
            linFromScaled = invert3(fwd)
        }

        private fun invert3(m: DoubleArray): DoubleArray {
            val (a, b, c) = Triple(m[0], m[1], m[2])
            val (d, e, f) = Triple(m[3], m[4], m[5])
            val (g, h, i) = Triple(m[6], m[7], m[8])
            val det = a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g)
            return doubleArrayOf(
                (e * i - f * h) / det, (c * h - b * i) / det, (b * f - c * e) / det,
                (f * g - d * i) / det, (a * i - c * g) / det, (c * d - a * f) / det,
                (d * h - e * g) / det, (b * g - a * h) / det, (a * e - b * d) / det,
            )
        }
    }
}

/** One hue/chroma, any tone: Material's tonal palette. */
internal class TonalPalette(val hue: Double, val chroma: Double) {
    private val cache = HashMap<Int, Int>()
    fun tone(t: Int): Int = cache.getOrPut(t) { Hct.solve(hue, chroma, t.toDouble()) }
}
