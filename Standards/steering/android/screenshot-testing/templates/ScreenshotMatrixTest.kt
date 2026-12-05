package __PACKAGE__.screenshots

import android.app.Application
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import sergio.sastre.composable.preview.scanner.android.AndroidComposablePreviewScanner
import sergio.sastre.composable.preview.scanner.android.AndroidPreviewInfo
import sergio.sastre.composable.preview.scanner.core.preview.ComposablePreview

/**
 * Every @Preview under the [SCAN_ROOTS] packages x every [ScreenshotMatrix] combo.
 * Record: ./gradlew recordRoborazziDebug   Verify: ./gradlew verifyRoborazziDebug
 * Output: docs/screenshots/<combo>/<Preview>.png (these are the committed baselines).
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Plain Application: skips the app's DI/analytics init, previews must be stateless anyway.
@Config(sdk = [__SDK__], application = Application::class)
class ScreenshotMatrixTest(private val shot: Shot) {

    class Shot(val combo: Combo, val preview: ComposablePreview<AndroidPreviewInfo>) {
        val name: String = shotName(preview)
        override fun toString(): String = "${combo.id}/$name"
    }

    @Test
    fun capture() {
        RuntimeEnvironment.setQualifiers(shot.combo.qualifiers)
        RuntimeEnvironment.setFontScale(shot.combo.fontScale)
        captureRoboImage("$OUT_DIR/${shot.name}/${shot.combo.id}.png") { shot.preview() }
    }

    companion object {
        /** Preview function names that crash or hang (stateful / infinite animation). Listed in the report. */
        private val SKIP: Set<String> = setOf()

        /** Scan root package -> Gradle module folder that owns it (first path segment of every shot). Kolt: never. */
        private val SCAN_ROOTS: Map<String, String> = mapOf(__SCAN_ROOTS__)

        // Per-module tasks (recordScreenshots<Module>) narrow this via "screenshots.packages".
        private val SCAN_PACKAGES: Array<String> = System.getProperty("screenshots.packages")
            ?.split(",")?.toTypedArray()
            ?: SCAN_ROOTS.keys.toTypedArray()

        private val OUT_DIR: String = requireNotNull(System.getProperty("screenshots.dir")) {
            "screenshots.dir not set: apply gradle/screenshot-gallery.gradle.kts in this module"
        }

        // One capture per preview function: the matrix supplies the variants, so multipreview duplicates are dropped.
        private val previews: List<ComposablePreview<AndroidPreviewInfo>> = AndroidComposablePreviewScanner()
            .scanPackageTrees(*SCAN_PACKAGES)
            .includePrivatePreviews()
            .getPreviews()
            .distinctBy { shotName(it) }
            .filterNot { it.methodName in SKIP }
            .also { list ->
                val dupes = list.groupBy { shotName(it) }.filterValues { it.size > 1 }.keys
                require(dupes.isEmpty()) { "Preview names must be unique (they are file paths): $dupes" }
            }

        /**
         * Folder for one composable, mirroring its source: `<module>/<full package as folders>/<Method minus "Preview">[_<@Preview name>]`,
         * e.g. `app/com/example/ui/home/HomeScreen`; each combo is a `<combo>.png` inside it.
         */
        private fun shotName(preview: ComposablePreview<AndroidPreviewInfo>): String {
            val pkg = preview.declaringClass.substringBeforeLast('.')
            val root = SCAN_ROOTS.keys.filter { pkg == it || pkg.startsWith("$it.") }.maxByOrNull { it.length }
            val module = SCAN_ROOTS[root] ?: "other"
            val variant = preview.previewInfo.name.takeIf { it.isNotBlank() }?.let { "_" + it.replace(Regex("[^A-Za-z0-9]+"), "_") }.orEmpty()
            return "$module/${pkg.replace('.', '/')}/${preview.methodName.removeSuffix("Preview")}$variant"
        }

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun shots(): List<Shot> = ScreenshotMatrix.combos.flatMap { combo ->
            previews.filter { combo.all || "Screen" in it.methodName }.map { Shot(combo, it) }
        }
    }
}
