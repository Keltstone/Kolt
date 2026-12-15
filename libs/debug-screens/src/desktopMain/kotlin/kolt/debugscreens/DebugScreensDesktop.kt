package kolt.debugscreens

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

/**
 * Desktop entry: `main(args) = debugScreensMain(registry, args) { dark, content -> AppTheme(dark, content) }`.
 * Args: `--debug-screen NAME [--debug-dark] [--debug-scenario N] [--debug-size 360x780]` (size in dp).
 * Run it from a debug-only main (a separate Gradle JavaExec/`run` task), never the shipped one.
 */
fun debugScreensMain(
    registry: DebugScreenRegistry,
    args: Array<String>,
    theme: @Composable (dark: Boolean, content: @Composable () -> Unit) -> Unit,
) {
    fun value(flag: String) = args.indexOf(flag).takeIf { it >= 0 }?.let { args.getOrNull(it + 1) }
    val screen = value("--debug-screen").orEmpty()
    val dark = "--debug-dark" in args
    val scenario = value("--debug-scenario")?.toIntOrNull() ?: 0
    val (w, h) = (value("--debug-size") ?: "360x780").split("x").map { it.toInt() }
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Debug: $screen",
            state = rememberWindowState(size = DpSize(w.dp, h.dp)),
        ) { DebugScreenHost(registry, screen, dark, scenario, theme) }
    }
}
