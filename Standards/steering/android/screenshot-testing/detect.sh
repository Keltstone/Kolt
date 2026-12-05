#!/usr/bin/env bash
# Screenshot-test facts for the Gradle project in the current dir. One key=value per line, no file dumps.
set -u
X=(--exclude-dir=build --exclude-dir=.gradle --exclude-dir=.git --exclude-dir=.idea --exclude-dir=node_modules --exclude-dir=.claude --exclude-dir=build-logic --exclude-dir=buildSrc)
g()   { grep -rIE "${X[@]}" "$@" . 2>/dev/null; }                 # g [grep opts] pattern
yn()  { [ -n "$(g -l "$@" | head -1)" ] && echo yes || echo no; }
cnt() { g -ho "$@" | wc -l | tr -d ' '; }
dirs(){ find . -type d \( "$@" \) -not -path '*/build/*' -not -path '*/.claude/*' 2>/dev/null | head -1; }

# App module = has a launcher activity (works with convention plugins too).
echo "app_modules=$(g -l --include=AndroidManifest.xml 'android\.intent\.category\.(LAUNCHER|LEANBACK_LAUNCHER)' | sed -E 's|^\./||; s|/src/.*||' | sort -u | tr '\n' ' ')"
echo "preview_modules=$(g -l --include=*.kt '@Preview([^A-Za-z]|$)' | sed -E 's|^\./||; s|/src/.*||' | sort | uniq -c | sort -rn | awk '{printf "%s(%s) ", $2, $1}')"
echo "kmp=$(yn --include=build.gradle.kts 'kotlin\("multiplatform"\)|kotlin[.-]multiplatform')"
echo "namespaces=$(g -ho --include=build.gradle.kts 'namespace *= *"[^"]+"' | sed -E 's/.*"(.*)"/\1/' | sort -u | tr '\n' ' ')"
echo "compose_previews=$(cnt --include=*.kt '@Preview([^A-Za-z]|$)')"
echo "screen_composables=$(g -ho --include=*.kt 'fun [A-Z][A-Za-z0-9_]*Screen\(' | sort -u | wc -l | tr -d ' ')"
echo "xml_layouts=$(find . -path '*/res/layout*/*.xml' -not -path '*/build/*' -not -path '*/.claude/*' 2>/dev/null | wc -l | tr -d ' ')"
echo "activities=$(cnt --include=AndroidManifest.xml '<activity')"
echo "portrait_locked=$(cnt --include=AndroidManifest.xml 'screenOrientation="(portrait|sensorPortrait|userPortrait)"')"
echo "wear=$(yn --include=AndroidManifest.xml 'android\.hardware\.type\.watch')"
echo "tv=$(yn --include=AndroidManifest.xml 'leanback|LEANBACK_LAUNCHER')"
ls_dir=$(dirs -name 'values-sw[6-9]*' -o -name 'layout-sw[6-9]*' -o -name 'values-w[6-9]*' -o -name 'layout-w[6-9]*')
ls_kt=$(g -l --include=*.kt 'WindowSizeClass|currentWindowAdaptiveInfo|NavigationSuiteScaffold|ListDetailPaneScaffold|SupportingPaneScaffold' | head -1)
echo "large_screen=$([ -n "$ls_dir$ls_kt" ] && echo yes || echo no)"
echo "desktop_target=$(yn --include=build.gradle.kts 'compose\.desktop|jvm\("desktop"\)')"
echo "rtl=$(yn --include=AndroidManifest.xml 'supportsRtl="true"')"
echo "locales=$(find . -type f -name strings.xml -path '*values-*' -not -path '*/build/*' -not -path '*/.claude/*' 2>/dev/null \
  | sed -E -e 's|.*/values-([a-z]{2,3}(-r[A-Z]{2})?)/strings\.xml$|\1|' -e t -e d | sort -u | tr '\n' ' ')"
dk_kt=$(g -l --include=*.kt 'isSystemInDarkTheme|darkColorScheme|darkColors\(' | head -1)
echo "dark_theme=$([ -n "$(dirs -name 'values-night*')$dk_kt" ] && echo yes || echo no)"
echo "target_sdk=$(g -ho --include=*.kts --include=*.toml 'targetSdk[A-Za-z]* *=? *"?[0-9]+' | grep -oE '[0-9]+$' | sort -n | tail -1)"
echo "compile_sdk=$(g -ho --include=*.kts --include=*.toml 'compileSdk[A-Za-z]* *=? *"?[0-9]+' | grep -oE '[0-9]+$' | sort -n | tail -1)"
echo "existing_screenshot_tooling=$(g -l --include=*.kts --include=*.toml 'roborazzi|paparazzi|com\.android\.compose\.screenshot' | tr '\n' ' ')"
echo "existing_matrix=$(find . -name ScreenshotMatrix.kt -not -path '*/build/*' -not -path '*/.claude/*' 2>/dev/null | head -1)"
echo "version_catalog=$([ -f gradle/libs.versions.toml ] && echo yes || echo no)"
echo "build_logic=$(ls -d build-logic buildSrc 2>/dev/null | tr '\n' ' ')"
echo "lint_tools=$(g -lo --include=*.kts --include=*.toml 'ktlint|detekt|spotless' | head -3 | tr '\n' ' ')"
echo "host_os=$(uname -s)"
