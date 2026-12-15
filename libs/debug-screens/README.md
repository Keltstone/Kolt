# Kolt Debug Screens

Launch any registered Compose screen with fixed fake data (Android: `adb`; desktop: CLI args), no login or navigation. KMP-ready (`commonMain` + `androidMain` + `desktopMain`), but costs an Android-only app just one dependency, one subclass and the registrations. Used by the
prototype-baseline screenshot flow (`Standards/steering/android/screenshot-testing.md`): one script can drive any app.

```kotlin
// debug source set only
class DebugActivity : KoltDebugScreenActivity() {
    override val screens = debugScreens {
        screen("vault_list") { VaultListScreen(state = FakeVault.list, onIntent = {}) }
        screen("incall") { scenario -> InCallScreen(uiState = FakeCalls.all[scenario], onEvent = {}) }
    }
    @Composable override fun Theme(dark: Boolean, content: @Composable () -> Unit) = AppTheme(dark, content)
}
```
Declare it in `src/debug/AndroidManifest.xml` with `android:exported="true"`, then:
`adb shell am start -n <pkg>/.DebugActivity --es debug_screen vault_list --ez debug_dark true --ei debug_scenario 0`

Rules: debug-only (never ship the activity), fixtures copy the prototype's sample data verbatim, callbacks are no-ops,
no real services. Apps that already own the entry activity can call `DebugScreenHost(registry, intent, theme)` instead.
Extras: `debug_screen` (name), `debug_dark` (boolean), `debug_scenario` (int).

Desktop: `fun main(args: Array<String>) = debugScreensMain(registry, args) { dark, content -> AppTheme(dark, content) }`, run with
`--debug-screen NAME [--debug-dark] [--debug-scenario N] [--debug-size 360x780]` from a debug-only main. In a KMP app put the registry
and fixtures in a shared debug source set. iOS entry is not built yet.
