# Screenshot Testing (opt-in)

**Opt-in only.** Use this file only when the user explicitly asks to set up, update or review
screenshot tests or the screenshot gallery. Otherwise don't read it and don't set any of this up.

The stack is Roborazzi + Robolectric + ComposablePreviewScanner. It runs on the JVM, with no emulator.
It captures every `@Preview` across the form factors, densities, font scales, themes and locales the
project supports. It also builds a navigable HTML gallery per display combo in `docs/screenshots/`.
All of this complements [testing.md](testing.md) and replaces none of it.

The user's words in the request (`phone only`, `skip RTL`, `update`, `review`) override anything detected.

Assets (`$S` below) are in `.standards/screenshot-testing/`, reached through the consuming app's
`.standards` symlink. From inside the Standards repo, use `steering/<android|kmp>/screenshot-testing/`.

## Done when

1. `./gradlew :<ui>:recordScreenshots` captures every `@Preview` × matrix combo to
   `docs/screenshots/<module>/<package as folders>/<Name>/<combo>.png`. These files **are** the baselines, and they are committed.
   Layout mirrors the source: `<module>` is the Gradle module folder that owns the scan root (`SCAN_ROOTS` in the test),
   `<Name>` the function minus `Preview`, plus `_<name>` for `@Preview(name = …)`.
2. `./gradlew :<ui>:screenshotGallery` (also run by `recordScreenshots`) writes `docs/screenshots/index.html` (tree by module/package,
   every combo of a composable side by side), one navigable `docs/screenshots/_combos/<combo>.html` per combo, and AI review sheets in `<ui>/build/screenshot-sheets/`.
3. `./gradlew :<ui>:verifyScreenshots` passes.
4. The report (format at the end) is sent. Then stop. Don't fix UI bugs you find. List them instead.

**Always create the Gradle tasks (MUST).** Every setup ends with two stable tasks in the UI module:
`recordScreenshots` (record goldens + gallery) and `verifyScreenshots` (compare against goldens). The
gallery template registers both; on a flavored module set `extra["screenshots.variant"] = "<Flavor>Debug"`
before applying it. Never leave the user with only the raw, flavor-specific `*Roborazzi<Variant>` names.
Also create one pair **per preview module**, `recordScreenshots<Module>` / `verifyScreenshots<Module>`
(e.g. `:app:recordScreenshotsInsights`), by setting `extra["screenshots.modules"] = mapOf("<Module>" to "<package>", …)`
before applying the template. One harness, no per-module test copies: each task narrows the scan to that package.
`-PskipScreenshots` on a test task runs plain unit tests without the screenshot matrix.

## Token budget rules (MUST)

- **Detect with `$S/detect.sh` only.** Never `Read` manifests, build files or the version catalog whole. Use `grep -n` and then `sed -n 'a,bp'` on just the lines you will edit.
- **Copy templates with `cp`, then fill placeholders with `sed`.** Never retype a template. Hand-write only `ScreenshotMatrix.combos` and the Gradle and catalog lines.
- **Keep Gradle output short.** Always use `-q --console=plain ... 2>&1 | tail -30`. On failure, run `grep -E "FAILED|e: |error:|Exception" | head -20`. Never paste whole logs.
- **Never open a single screenshot `.png`.** Visual review happens only through `build/screenshot-sheets/*.png` (12 shots per sheet, ≤1500 px), and only:
  - after the first record, and
  - when the user says `review`.

  Do the review in **one subagent** that reads the sheets and returns at most 10 lines (`sheet → screen → problem`). The images never enter the main context.
- **On verify failures:** list them with `ls <ui>/build/outputs/roborazzi/*_compare.png | head`. Open at most 3 `_compare` images, in the subagent, and only if the user asks why.
- **Write no per-screen tests.** Previews drive everything. More coverage means more previews, not more test code.
- **Install nothing beyond the 4 libraries below.** Don't set up CI unless asked.

## 1. Detect

Run `bash $S/detect.sh` from the project root. It prints `key=value` facts. Decide from them:

| Fact | Decision |
|---|---|
| `app_modules`, `preview_modules`, `kmp` | The test module is the app module: its test classpath includes every library it depends on. Scan packages are the namespaces of the modules in `preview_modules` that the app depends on (`scanPackageTrees` takes several), **excluding Kolt**. KMP: the module with the android target, and tests go in `androidUnitTest`. |
| `compose_previews=0` but `xml_layouts>0` | Views app. Use the Views fallback (section 6). |
| `wear` / `tv` / `large_screen` / `desktop_target` | Which catalog groups to use (section 2). Phone is used unless the app is wear-only or tv-only. |
| `portrait_locked == activities` | Skip landscape phone combos. |
| `target_sdk >= 36` and no large-screen support | Android 16 ignores orientation and resize locks on screens ≥600 dp. Add `tablet-xhdpi-light` as a sanity combo, unless the user said phone only. |
| `rtl=yes` | Add the RTL combo. |
| `locales` non-empty | Add one combo with the locale whose strings are longest. Use `wc -c` across the `strings.xml` files; German, Finnish or Russian usually win. |
| `dark_theme=no` | Drop every `-dark` combo. |
| `existing_screenshot_tooling` non-empty | **Update mode**: extend what exists, don't re-scaffold, and don't add a second tool. |

**Kolt is never screenshotted.** Kolt libraries (`Kolt/libs`, `kolt.*` packages, and any local copy or legacy fork of a
Kolt module, e.g. `utils/compose-utils`) are tested in the Kolt repo, not in the app. Leave their packages out of
`scanPackageTrees` and `screenshots.modules`, and don't add their previews to `SKIP`; they are simply out of scope.

## 2. Matrix catalog

Choose rows, then write them into `ScreenshotMatrix.combos`.

Combos are **pairwise, not cartesian**: each axis (size, density, font, theme, locale, orientation) is stressed somewhere without multiplying every axis.

- `all=true`: every preview. This is used for the baseline row of each group.
- `all=false`: only previews whose function name contains `Screen`.

Densities are spread over mdpi to xxxhdpi across rows. Ids follow `<device>-<density>-<theme>[-font<x>][-<locale>]`.

**Phone**

| id | w×h dp | density | extras | why |
|---|---|---|---|---|
| `phone-xxhdpi-light` | 411×891 | xxhdpi | all=true | baseline, Pixel class |
| `phone-xxhdpi-dark` | 411×891 | xxhdpi | night | dark theme |
| `phone_small-hdpi-light-font1.3` | 360×640 | hdpi | font 1.3 | budget phone with bigger text |
| `phone_small-mdpi-light-font2` | 320×568 | mdpi | font 2.0 | worst-case clipping and overflow |
| `phone_large-xxxhdpi-dark` | 430×932 | xxxhdpi | night | large phone, top density |
| `phone_land-xxhdpi-light` | 891×411 | xxhdpi | | landscape; skip if portrait-locked |
| `phone-xxhdpi-light-ar` | 411×891 | xxhdpi | locale `ar` | RTL; only if `rtl=yes` |
| `phone-xxhdpi-light-<loc>` | 411×891 | xxhdpi | locale | longest translation; only if `locales` is set |

**Large screen** (`large_screen=yes`, or the sdk 36 sanity row)

| id | w×h dp | density | extras |
|---|---|---|---|
| `foldable-xxhdpi-light` | 673×841 | xxhdpi | all=true |
| `tablet-xhdpi-light` | 800×1280 | xhdpi | |
| `tablet_land-xhdpi-dark` | 1280×800 | xhdpi | night |
| `tablet_land-xhdpi-light-font1.5` | 1280×800 | xhdpi | font 1.5 |

**Wear** (`wear=yes`): `uiMode="watch"`, `round=true`, all=true

| id | w×h dp | density | extras |
|---|---|---|---|
| `wear_small-xhdpi` | 192×192 | xhdpi | |
| `wear_large-xhdpi-font1.24` | 227×227 | xhdpi | font 1.24 (Wear's largest) |

**TV** (`tv=yes`): `tv-xhdpi`, 960×540, xhdpi, `uiMode="television"`, night (TV is dark by default), all=true.

**Desktop** (`desktop_target=yes`): `desktop-1024x768-light` (all=true), `desktop-1440x900-dark`, `desktop-1920x1080-light-font1.5`. These need the desktop harness in section 5b.

## 3. Wire up (Kotlin standards)

Follow the project's own conventions:

- Kotlin DSL.
- `AGENTS.md`, [tooling.md](tooling.md) and [kolt-libs.md](kolt-libs.md) still apply. Previews must wrap content in the app theme, so `Kolt.colors`/`Kolt.sizes` resolve the same way they do at runtime.
- Version catalog if `version_catalog=yes`.
- A convention plugin if `build_logic` exists and other modules use one; otherwise the UI module's `build.gradle.kts`.
- No wildcard imports.
- If ktlint, detekt or spotless are configured, run them on the new files.

**Versions.** Look up the latest stable of each library, one call per library, and print only the version:

```bash
curl -s "https://search.maven.org/solrsearch/select?q=g:io.github.takahirom.roborazzi+AND+a:roborazzi&rows=1&wt=json" | grep -o '"latestVersion":"[^"]*"'
```

Do the same for `g:io.github.sergio-sastre.ComposablePreviewScanner a:android` and `g:org.robolectric a:robolectric`.

**Catalog / dependencies**, in the test source set (`testImplementation`, or `androidUnitTest.dependencies` for KMP):

- plugin `io.github.takahirom.roborazzi`
- `io.github.takahirom.roborazzi:roborazzi`
- `io.github.takahirom.roborazzi:roborazzi-compose`
- `io.github.sergio-sastre.ComposablePreviewScanner:android`
- `org.robolectric:robolectric`
- `androidx.compose.ui:ui-test-junit4`
- `debugImplementation("androidx.compose.ui:ui-test-manifest")`
- `junit:junit`, unless already present

**UI module build file:**

```kotlin
plugins { alias(libs.plugins.roborazzi) }
android { testOptions { unitTests { isIncludeAndroidResources = true } } }
extra["screenshots.variant"] = "Debug" // flavored: e.g. "FreeDebug"
extra["screenshots.modules"] = mapOf("App" to "<ns>", "Feature" to "<feature ns>") // one entry per preview_modules namespace
apply(from = rootProject.file("gradle/screenshot-gallery.gradle.kts")) // registers recordScreenshots / verifyScreenshots
```

**Files.** Use `src/test/kotlin`, or `src/androidUnitTest/kotlin` for KMP. Package: `<namespace>.screenshots`.

```bash
cp $S/templates/screenshot-gallery.gradle.kts gradle/
cp $S/templates/ScreenshotMatrix.kt $S/templates/ScreenshotMatrixTest.kt <ui>/src/test/kotlin/<pkg path>/screenshots/
```

Then use `sed` to fill these placeholders:

- `__PACKAGE__`: the namespace.
- `__SCAN_ROOTS__`: each preview package mapped to its module folder (`"a.b" to "app", "c.d" to "feature/x"`).
- `__SDK__`: the highest SDK that the resolved Robolectric supports, and ≤ compileSdk.

Write the chosen rows into `combos`.

Also:

- Add `docs/screenshots/**/*.png binary` to `.gitattributes`.
- If the first record is over 50 MB, tell the user and suggest Git LFS. Don't set it up.

## 4. Record, gallery, review

```bash
./gradlew :<ui>:recordScreenshots -q --console=plain 2>&1 | tail -30
```

**If a preview fails:**

- A crash from DI, network or ViewModel in a preview means the composable isn't stateless. That is an
  **architecture violation, not a test problem**: a screen or component must never call `hiltViewModel()`,
  `EntryPointAccessors` or any other DI lookup (see [presentation-mvi.md](presentation-mvi.md) rules 6–8).
  Fix the composable: move the ViewModel into the Route composable and pass state + lambdas down; a
  cross-cutting service (e.g. a call placer) is resolved once at the app root and provided through a
  `CompositionLocal` whose default is null/no-op, so previews render without DI. `SKIP` is not a fix for this.
- A capture that hangs usually means an infinite animation.

`SKIP` only what can't reasonably be made previewable (e.g. a hanging third-party view). Add its function name to
`SKIP` in the test, note it for the report and go on. Fix at most 3 setup errors before stopping to report.

**Then:**

1. Run `verifyScreenshots` once. It must pass on the same OS that recorded. Roborazzi output differs slightly between macOS and Linux, so record on the OS that verifies (usually CI's).
2. Have one subagent review the sheets (rules above).

## 5. Coverage gaps (report them; add previews only if the user agrees)

Find `Screen` composables that have no preview:

```bash
comm -23 <(grep -rhoE --include=*.kt 'fun [A-Z][A-Za-z0-9_]*Screen\(' . | sort -u | sed -E 's/fun |\(//g') \
         <(grep -rhoE --include=*.kt -A3 '@Preview' . | grep -oE '[A-Z][A-Za-z0-9_]*Screen\(' | sort -u | tr -d '(')
```

Report the count and up to 10 names. A preview for each one, using the stateless `XScreen(state, onEvent)` with fake state, is the cheapest way to raise coverage.

**5b. Desktop** (KMP desktop target only): add `io.github.takahirom.roborazzi:roborazzi-compose-desktop` to `desktopTest`. Capture the common previews (ComposablePreviewScanner `jvm` artifact) at each desktop combo's window size into the same `docs/screenshots/<module>/…/<Name>/<combo>.png` layout. The gallery task picks them up as they are.

## 6. Views fallback (no Compose previews)

Write one parameterized Robolectric test over the launchable activities:

```kotlin
ActivityScenario.launch(cls).onActivity { it.window.decorView.captureRoboImage(path) }
```

Use the same matrix, the same file layout and the same gallery. Activities that crash without intent extras are skipped and listed in the report.

## Report (≤15 lines, nothing else)

```
Form factors: phone[, large, wear, tv, desktop]   Combos: N   Previews: P   Shots: total
Gallery: docs/screenshots/index.html
Skipped previews: k (names…)      Screens without preview: m (top names…)
Sheet review: <subagent's ≤10 lines, or "not run">
Commands: ./gradlew :<ui>:recordScreenshots | :<ui>:verifyScreenshots | per module: :<ui>:recordScreenshots<Module> / verifyScreenshots<Module>
```
