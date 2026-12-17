# Screenshot Testing (opt-in)

**Opt-in only.** Use this file only when the user explicitly asks to set up, update or review
screenshot tests or the screenshot gallery. Otherwise don't read it and don't set any of this up.

**While fixing a screen, run the screenshot/baseline check for that screen only** (pass its name to
the runner, e.g. `scripts/baseline/baseline.sh <screen>`; add `--no-app` to re-diff last captures).
Run the full suite only at the start (to find failures) and at the end (to confirm no regressions).
The runner is the shared engine in [Prototype baseline engine](#prototype-baseline-engine-option-2) below.

(The sections below are the Roborazzi path; Step 0 covers the prototype-baseline alternative.)

The stack is Roborazzi + Robolectric + ComposablePreviewScanner. It runs on the JVM, with no emulator.
It captures every `@Preview` across the form factors, densities, font scales, themes and locales the
project supports. It also builds a navigable HTML gallery per display combo in `docs/screenshots/`.
All of this complements [testing.md](testing.md) and replaces none of it.

The user's words in the request (`phone only`, `skip RTL`, `update`, `review`) override anything detected.

Assets (`$S` below) are in `.standards/screenshot-testing/`, reached through the consuming app's
`.standards` symlink. From inside the Standards repo, use `steering/<android|kmp>/screenshot-testing/`.

## Step 0: ask which kind (MUST, before anything else)

"Screenshot tests" can mean two different things. If the user did not say which, ask once, then follow only that path:

1. **Roborazzi/Paparazzi style** (this file, sections below): JVM, no device, goldens are the app's own earlier
   screenshots. Catches *regressions* ("did this screen change?"). It cannot say whether the screen is right.
2. **Prototype baseline**: goldens are screenshots of an HTML prototype, compared with the app captured on a
   device. Measures *fidelity* ("how close is the app to the design?") as a percentage per screen.
   Pick this when the project has an HTML prototype as design source of truth.

**When to bring this up** (both are suggestions; never set anything up without a yes):
- **Setting up a project**, or the user asks for screenshot tests: ask which kind (above) and offer the Kolt debug-screens module.
- **Before you take screenshots of the running app yourself** (to verify UI, compare with a prototype, sweep screens): stop and suggest
  the scripted route first. Say it costs tokens each time and that a one-time setup (debug screens + `baseline.sh`) lets the user run
  the capture and you read only the report. If the project has no debug-screens entry yet, offer to add it. Proceed with manual
  screenshots only if the user declines.

**Debug entry = Kolt `debug-screens`** (`libs/debug-screens`, artifact `io.github.keltstone.kolt:debug-screens`; README there). It is KMP
(`commonMain` registry + `DebugScreenHost`, `androidMain` `KoltDebugScreenActivity`, `desktopMain` `debugScreensMain`; iOS later) and
cheap in Android-only projects: add the dependency to the debug configuration, subclass `KoltDebugScreenActivity` in `src/debug`
(exported in the debug manifest), register screens with `debugScreens { screen("name") { scenario -> ... } }`, done. In a KMP project put
the registry and fixtures in a shared debug source set so every platform reuses one set of fake data. Extras: `debug_screen`,
`debug_dark`, `debug_scenario`. Never ship the entry activity in release.

For option 2 do not use sections 1-6 below. Instead:
- **Advise the user first**: the prototype must be a pixel-exact replica of the intended app screens, or the
  percentage is meaningless. One platform per prototype, fixed device preset (e.g. 360dp wide), every screen
  state reachable by id (e.g. `?state=<id>&dark=1` or a state selector), no animation, clock or live data.
  If the prototype is not like that yet, say so and have the prototype fixed before building the baseline.
- The app needs a way to launch any screen directly: the Kolt `debug-screens` entry above (or an equivalent debug-only
  activity), so no tap-navigation is scripted.
- Use the shared engine `$S/baseline/` (below); don't write a per-app script. Add only the app's `baseline.config`, registry and
  prototype adapter. It captures on device with `adb screencap`, records prototype goldens with Playwright, and compares with Pillow.
  Needs a per-project screen map (the registry: `app screen | prototype state`).
- **Data must match**: the app's debug/preview fixtures must copy the prototype's sample data verbatim (names, strings,
  counts, toggles, dates). A text difference vs the prototype is a fixture bug, not a design bug: fix the fixture first.
  List each screen's sample data in the prototype or the project's baseline spec.
- Report **two scores**: strict (blur ~2px, tolerates font antialiasing only) and layout match (blur ~8px, ignores glyph/data
  differences, keeps layout/colour/sizes). Low strict + high layout = data/text mismatch; both low = real design drift.
- Prototype goldens are committed and **re-recorded only on request or when a prototype changed**, never on every run.
- Never run the capture yourself to "check": the user runs the script; you read only the verdict table (`verdict.txt`) and, for a failure, its diff image.
- The prototype stays read-only for the script and for you (only its owner edits it).

## Prototype baseline engine (option 2)

Engine: `$S/baseline/` (`baseline.sh`, `compare.py`, `blocks.py`, `proto_capture.py`, `device-state.sh`, `selftest.sh`, `profiles.conf`,
`baseline.config.example`). One engine for every app; app-specific parts live in the app. Reference app: Calendar `scripts/baseline/`.

**App side** (`scripts/baseline/`): `baseline.config` (copy `baseline.config.example`: package, launch intent template, registry path, prototype
URL/dir/adapter, fixed date, source dirs, build command), `registry.tsv`, `proto_adapter.js`, optional `thresholds.tsv`, `masks.tsv`, `gen_*_fixture.py`,
and a 3-line `baseline.sh` wrapper that sets `ROOT`, `BASELINE_CONFIG` and execs `.standards/screenshot-testing/baseline/baseline.sh`.
`.baseline.env` (repo root, gitignored, `KEY=VALUE`) overrides any config var, e.g. `PROTO_URL`, `SERIAL`. Gitignore `tests/baseline/runs/` and `tests/baseline/.state/`; commit `tests/baseline/golden/`.

**Flags** (`baseline.sh --help`):

| Flag | Meaning |
|---|---|
| `[screen ...]` | limit to registry screens (rows with app=Y); none = all |
| `--profile a,b\|all` | device profiles from `profiles.conf`; default `phone-compact` |
| `--theme light\|dark\|both` | default `both` |
| `--font 1.0,1.3` | font scales; default `1.0` |
| `--matrix small\|full` | small = the defaults above. `full` = all profiles x both themes x `FULL_FONTS`; prints capture count + time estimate, asks to confirm |
| `--update-goldens` | record goldens for the selection. Asks to confirm, or `--yes`. Never automatic, never on mismatch. Missing golden = `NOGOLDEN`, not auto-created |
| `--no-app` | no device: re-compare the newest complete run's captures |
| `--install` | run `BUILD_CMD` + `adb install` first. This is the explicit build/install approval; never pass it for the user |
| `--serial S` | adb serial. Without it: the only ready emulator; a physical device is never touched unless `S` is given |
| `--restore` | put the device back from its saved pre-run state (after kill -9 / crash) |
| `--selftest` | no device: config, registry, profiles, state parse, restore (save/mutate/restore, kill -9 + `--restore`, INT/TERM), preflight refusals |
| `--coverage` / `--gen-fixtures` | registry coverage / run `FIXTURE_GEN_CMD` |
| `--skip-version-check` `--keep N` `--yes` | skip installed-app freshness / keep N runs (default 5) / answer yes |

**Safety.** Before touching anything it records wm size + density overrides, font scale, night mode, animation scales, demo mode, rotation
(`tests/baseline/.state/<serial>.state`, plain `KEY=VALUE`, never sourced) and restores exactly those on EXIT/INT/TERM. A killed run (kill -9) leaves the
file: the next run refuses to start until `baseline.sh --restore`. Restore is idempotent. Preflight (nothing modified on failure): adb state must be `device`
(unauthorized/offline print the fix), one target, app installed and not older than `SRC_DIRS` (optional `EXPECTED_VERSION_CMD`), prototype reachable
(only when recording prototype goldens; auto-served from `PROTO_DIR` as server root, `PROTO_URL` default `http://localhost:8766/index.html`).
Each run writes a new `tests/baseline/runs/<ts>/`; old runs are pruned only after a run completes, keeping `KEEP_RUNS`.

**Profiles** (`profiles.conf`, `name|WxH|dpi|status_px|nav_px`; blank bars scale from 118/72 px at 480 dpi): `phone-compact` 1080x2400@480, `phone-large` 1440x3120@560,
`small` 720x1280@320, `tablet` 1600x2560@320. To add one: append a line (an app may point `PROFILES_FILE` at its own file).

**Goldens**: `golden/<profile>/<theme>/font<f>/<screen>.png` + `manifest.json` (profile, size, dpi, font, theme, date, tool version, device/app version when
captured on device, per-screen source). Source rule: a profile whose dp width equals `PROTO_WIDTH_DP` at font 1.0 uses the prototype (design fidelity);
any other profile/font uses the app's own accepted capture (regression only: it cannot say the screen is right). Volatile content: status clock frozen
via demo mode and system bars cropped; `FIXED_TODAY` is passed to the app as `{today}` in `LAUNCH_ARGS` (the debug entry must honour it) and freezes `Date`
in the prototype; `masks.tsv` (`screen|profile or *|x0,y0,x1,y1` in dp) paints regions grey in both images.

**Comparison**: a capture passes when strict diff <= `PASS_PCT` (3) and the worst ink block (`blocks.py`: text lines/cards found in the golden) <= `BLOCK_PCT` (20);
per-screen overrides in `thresholds.tsv` (`screen|pass_pct|block_pct`). Output is one compact table (screen x profile/theme: `PASS|FAIL|WARN|MISSING|NOGOLDEN` + diff %),
then one line per failure with diff %, worst block (y range), and the diff image path. No inline images; `report.json` has everything. A scroll-length mismatch is flagged as likely sample data, not design.
Diagnose drift: `python3 blocks.py <run dir> <profile/theme/fontX> <screen>`.

**Add a screen**: add a registry row (`name|state patch JSON|scenario|tall px or tile|body or phone|Y|note|setup JS`), register the same name in the app's debug entry,
run `baseline.sh <name> --update-goldens`, then `baseline.sh <name>`. **Add a profile**: line in `profiles.conf`, then `--profile <name> --update-goldens`.
**New app**: copy `baseline.config.example`, write registry + `proto_adapter.js` (defines `window.__bl`: `apply(patch, dark, js)`, `body()`, `phone()`, `expandCss`), add the wrapper, run `--selftest`.

## Done when

1. `./gradlew :<ui>:recordScreenshots` captures every `@Preview` × matrix combo to
   `docs/screenshots/<module>/<package as folders>/<Name>/<combo>.png`. These files **are** the baselines, and they are committed.
   Layout mirrors the source: `<module>` is the Gradle module folder that owns the scan root (`SCAN_ROOTS` in the test),
   `<Name>` the function minus `Preview`, plus `_<name>` for `@Preview(name = …)`.
2. `./gradlew :<ui>:screenshotGallery` (also run by `recordScreenshots`) writes `docs/screenshots/index.html` (tree by module/package,
   every combo of a composable side by side), one navigable `docs/screenshots/_combos/<combo>.html` per combo, and AI review sheets in `<ui>/build/screenshot-sheets/`.
3. Changed-screens review works (section 4b): after a record, `git status` on `docs/screenshots` lists what changed and
   before|after pairs are built for review. **No pass/fail gate**: screens change on purpose all the time, so
   committing the PNGs together with the code *is* accepting the change, and git history is the tracker.
   `verifyScreenshots` stays available for manual use only; never wire it into CI or the default test run.
4. The report (format at the end) is sent. Then stop. Don't fix UI bugs you find. List them instead.

**Always create the Gradle tasks (MUST).** Every setup ends with two stable tasks in the UI module:
`recordScreenshots` (record goldens + gallery) and `verifyScreenshots` (compare against goldens; manual use only, never a gate). The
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
- **Changed-screens review:** review only the before|after pairs of PNGs changed vs `HEAD` (section 4b), in one subagent, ≤15 lines. Never re-review unchanged screens.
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

1. Have one subagent review the sheets (rules above). This first full review is the only one over every screen.
2. Tell the user to commit `docs/screenshots` with the setup: that commit is the baseline for every later review.

### 4b. Changed-screens review (every later record)

Add this to the project's test runner script (or a small `scripts/` one if none exists), run after each record:

```bash
git status --porcelain -uall -- docs/screenshots   # ' M' changed, '??' new, ' D' removed (PNG only)
git show "HEAD:$f" > before.png                     # per changed PNG
magick before.png "$f" -resize x900 +append +repage -resize '1200x>' "<ui>/build/screenshot-review/<path with / as __>.png"
```

Print the changed/new/removed list and counts, then offer an AI review of the pairs (`claude -p --allowedTools Read "…"`,
≤15 lines: what changed, anything broken). The user decides: intended means commit the PNGs with the code; not intended
means that screen regressed. No baseline yet (nothing committed) means say so and stop.
CI runs unit tests with `-PskipScreenshots` only. Without a verify gate, CI no longer needs to match the recording OS.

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
Commands: ./gradlew :<ui>:recordScreenshots (then changed-screens review) | per module: :<ui>:recordScreenshots<Module> | manual only: verifyScreenshots
```
