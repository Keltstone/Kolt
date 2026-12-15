package kolt.debugscreens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Intent extras every Kolt app uses, so one script (adb) can drive any of them. */
object DebugScreenExtras {
    /** Registered screen name. */
    const val SCREEN = "debug_screen"

    /** Boolean: dark theme. Default false. */
    const val DARK = "debug_dark"

    /** Int: optional variant of a screen (an index into the app's own list of fake states). Default 0. */
    const val SCENARIO = "debug_scenario"
}

/** Screen name -> composable taking the scenario index. Build one per app with [debugScreens]. */
class DebugScreenRegistry internal constructor(
    private val screens: Map<String, @Composable (scenario: Int) -> Unit>,
) {
    val names: List<String> get() = screens.keys.toList()
    fun contentOrNull(name: String): (@Composable (scenario: Int) -> Unit)? = screens[name]
}

class DebugScreenRegistryBuilder {
    private val screens = linkedMapOf<String, @Composable (scenario: Int) -> Unit>()

    /** Register a screen. [content] gets fake data and no-op callbacks; it must not touch real services. */
    fun screen(name: String, content: @Composable (scenario: Int) -> Unit) {
        require(screens.put(name, content) == null) { "Duplicate debug screen: $name" }
    }

    internal fun build() = DebugScreenRegistry(screens)
}

fun debugScreens(block: DebugScreenRegistryBuilder.() -> Unit): DebugScreenRegistry =
    DebugScreenRegistryBuilder().apply(block).build()

/**
 * Renders the registered [screen] inside the app's [theme]. Unknown name shows the list of valid names.
 * Platform entry points (Android activity/Intent, desktop `debugScreensMain`) call this; apps with their own entry call it directly.
 */
@Composable
fun DebugScreenHost(
    registry: DebugScreenRegistry,
    screen: String,
    dark: Boolean,
    scenario: Int,
    theme: @Composable (dark: Boolean, content: @Composable () -> Unit) -> Unit,
) {
    theme(dark) {
        val content = registry.contentOrNull(screen)
        if (content != null) {
            Box(Modifier.fillMaxSize()) { content(scenario) }
        } else {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                BasicText("Unknown debug screen \"$screen\". Valid: ${registry.names.joinToString()}")
            }
        }
    }
}
