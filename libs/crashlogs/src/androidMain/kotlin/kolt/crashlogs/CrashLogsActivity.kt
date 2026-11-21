package kolt.crashlogs

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge

/** Opened by the crash notification via [ACTION_VIEW_CRASHLOGS] (also launchable directly). */
class CrashLogsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Blue app bar sits under the status bar: always light status icons.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        setContent { CrashLogsScreen(onBack = ::finish) }
    }
}
