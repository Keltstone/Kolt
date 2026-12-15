package kolt.debugscreens

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable

/** Same as above, reading [DebugScreenExtras] from [intent]. */
@Composable
fun DebugScreenHost(
    registry: DebugScreenRegistry,
    intent: Intent,
    theme: @Composable (dark: Boolean, content: @Composable () -> Unit) -> Unit,
) = DebugScreenHost(
    registry = registry,
    screen = intent.getStringExtra(DebugScreenExtras.SCREEN).orEmpty(),
    dark = intent.getBooleanExtra(DebugScreenExtras.DARK, false),
    scenario = intent.getIntExtra(DebugScreenExtras.SCENARIO, 0),
    theme = theme,
)

/**
 * Ready-made entry point. Subclass it in a DEBUG-ONLY source set (never ship it), declare it in that
 * source set's manifest with `android:exported="true"`, then:
 * `adb shell am start -n <pkg>/<Subclass> --es debug_screen NAME --ez debug_dark true --ei debug_scenario 0`
 */
abstract class KoltDebugScreenActivity : ComponentActivity() {
    protected abstract val screens: DebugScreenRegistry

    /** The app's real theme, so the screen looks as in production. */
    @Composable
    protected abstract fun Theme(dark: Boolean, content: @Composable () -> Unit)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        render(intent)
    }

    private fun render(intent: Intent) = setContent {
        DebugScreenHost(screens, intent) { dark, content -> Theme(dark, content) }
    }
}
