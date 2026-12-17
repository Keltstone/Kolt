#!/usr/bin/env bash
# App-vs-golden screenshot baseline engine (Android device/emulator). App-specific parts live in the app's baseline.config. Docs: screenshot-testing.md
# Usage: baseline.sh [flags] [screen ...]      (no screens = every registry row with app=Y)
#   --profile a,b|all   device profiles (profiles.conf)       default phone-compact
#   --theme light|dark|both                                   default both
#   --font 1.0,1.3      font scales                           default 1.0
#   --matrix small|full small = defaults; full = all profiles x both themes x FULL_FONTS (asks to confirm)
#   --update-goldens    (re)record goldens for the selection; asks to confirm (or --yes). Never done on mismatch.
#   --no-app            compare against the newest complete run's captures (no device)
#   --install           BUILD_CMD + adb install first (explicit approval to build/install)
#   --serial S          adb serial (else the only emulator; physical devices only when given)
#   --restore           put the device back to its saved pre-run state (after a kill -9)
#   --selftest          config/registry/state-parser/restore checks, no device
#   --coverage  --gen-fixtures  --skip-version-check  --keep N  --yes  --help
set -euo pipefail
TOOL_VERSION=2.0.0
ENGINE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
die() { echo "baseline: $*" >&2; exit 1; }
ROOT="${ROOT:-$(git rev-parse --show-toplevel 2>/dev/null || pwd)}"; export ROOT
CONFIG="${BASELINE_CONFIG:-$ROOT/scripts/baseline/baseline.config}"

# ---- args ----
PROFILE_ARG=""; THEME_ARG=""; FONT_ARG=""; MATRIX=small; UPDATE=0; NOAPP=0; INSTALL=0; YES=0; RESTORE=0; SELFTEST=0; COVERAGE=0; GENFIX=0; SKIPVER=0; KEEPARG=""; ONLY=()
while [ $# -gt 0 ]; do case "$1" in
  --profile) PROFILE_ARG="${2:?}"; shift;; --theme) THEME_ARG="${2:?}"; shift;; --font) FONT_ARG="${2:?}"; shift;; --matrix) MATRIX="${2:?}"; shift;;
  --serial) SERIAL="${2:?}"; shift;; --keep) KEEPARG="${2:?}"; shift;; --update-goldens) UPDATE=1;; --no-app) NOAPP=1;; --install) INSTALL=1;; --yes) YES=1;;
  --restore) RESTORE=1;; --selftest) SELFTEST=1;; --coverage) COVERAGE=1;; --gen-fixtures) GENFIX=1;; --skip-version-check) SKIPVER=1;;
  -h|--help) sed -n '2,17p' "${BASH_SOURCE[0]}"; exit 0;; -*) die "unknown flag $1 (see --help)";; *) ONLY+=("$1");; esac; shift; done
case "$MATRIX" in small|full) ;; *) die "--matrix small|full";; esac

# ---- env file (KEY=VALUE, only fills unset vars) then config ----
if [ -f "$ROOT/.baseline.env" ]; then
  while IFS='=' read -r k v; do case "$k" in ''|\#*) ;; *[!A-Za-z0-9_]*) ;; *) [ -n "${!k+x}" ] || export "$k=${v%\"}" ;; esac; done < <(sed -E 's/^[[:space:]]*//; s/="/=/' "$ROOT/.baseline.env")
fi
[ -f "$CONFIG" ] && { set +u; . "$CONFIG"; set -u; } || { [ $SELFTEST = 1 ] || die "config not found: $CONFIG (copy baseline.config.example, or set BASELINE_CONFIG)"; }
: "${BASE:=$ROOT/tests/baseline}" "${PROFILES_FILE:=$ENGINE/profiles.conf}" "${REGISTRY:=$ROOT/scripts/baseline/registry.tsv}" "${KEEP_RUNS:=5}" "${FIXED_TODAY:=2025-12-17}"
: "${PASS_PCT:=3}" "${BLOCK_PCT:=20}" "${THRESH:=40}" "${FULL_FONTS:=1.0,1.3}" "${PROTO_WIDTH_DP:=360}" "${PROTO_URL:=http://localhost:8766/index.html}" "${PKG:=}" "${LAUNCH_ARGS:=}"
: "${LAUNCH_TILE_ARGS:=--ei debug_scroll_px {px}}" "${SRC_DIRS:=}" "${PROTO_DIR:=}" "${PROTO_ADAPTER:=}" "${WARMUP_SCREEN:=}" "${SECS_PER_CAPTURE:=25}"
[ -n "$KEEPARG" ] && KEEP_RUNS="$KEEPARG"
GOLD="${GOLD:-$BASE/golden}"; RUNS="$BASE/runs"; STATE_DIR="${STATE_DIR:-$BASE/.state}"; SERIAL="${SERIAL:-}"
export BASE GOLD PROTO_URL PROTO_ADAPTER FIXED_TODAY PROTO_WIDTH_DP THRESH PASS_PCT BLOCK_PCT STATE_DIR TOOL_VERSION
. "$ENGINE/device-state.sh"

# ---- tables ----
reg_rows() { grep -v '^#' "$REGISTRY" | awk -F'|' '$1!="" && $6=="Y"'; }                       # app-registered rows
profile_rows() { grep -v '^#' "$PROFILES_FILE" | awk -F'|' 'NF>=3 && $1!=""'; }
profile_field() { profile_rows | awk -F'|' -v n="$1" -v f="$2" '$1==n{print $f}'; }
dp_width() { local s; s="$(profile_field "$1" 2)"; echo $(( ${s%x*} * 160 / $(profile_field "$1" 3) )); }
src_of() { # profile font -> proto|app
  if [ "$(dp_width "$1")" = "$PROTO_WIDTH_DP" ] && [ "$2" = 1.0 ] && [ -n "$PROTO_ADAPTER" ] && [ -f "$PROTO_ADAPTER" ]; then echo proto; else echo app; fi
}

# ---- selftest / restore / coverage / gen-fixtures: no device selection needed ----
if [ $SELFTEST = 1 ]; then exec bash "$ENGINE/selftest.sh" "$ENGINE" "$CONFIG"; fi
if [ $RESTORE = 1 ]; then command -v adb >/dev/null || die "adb not on PATH"; restore_all; exit $?; fi
if [ $COVERAGE = 1 ]; then
  awk -F'|' '!/^#/ && $1!=""{t++; if($6=="Y")y++} END{printf "registry %d states; app registered %d (%.0f%%)\n",t,y,100*y/t}' "$REGISTRY"
  awk -F'|' '!/^#/ && $1!="" && $6!="Y"{printf "  missing: %s %s\n",$1,($7!=""?"["$7"]":"")}' "$REGISTRY"; exit 0
fi
if [ $GENFIX = 1 ]; then [ -n "${FIXTURE_GEN_CMD:-}" ] || die "FIXTURE_GEN_CMD not set in config"; (cd "$ROOT" && eval "$FIXTURE_GEN_CMD"); exit $?; fi

# ---- selection -> job list ----
[ -f "$REGISTRY" ] || die "registry not found: $REGISTRY"; [ -f "$PROFILES_FILE" ] || die "profiles file not found: $PROFILES_FILE"
if [ ${#ONLY[@]} -gt 0 ]; then for s in "${ONLY[@]}"; do reg_rows | cut -d'|' -f1 | grep -qx "$s" || die "screen '$s' not in registry with app=Y"; done; fi
ALLP="$(profile_rows | cut -d'|' -f1 | paste -sd, -)"
if [ "$MATRIX" = full ]; then : "${PROFILE_ARG:=all}" "${THEME_ARG:=both}" "${FONT_ARG:=$FULL_FONTS}"; else : "${PROFILE_ARG:=phone-compact}" "${THEME_ARG:=both}" "${FONT_ARG:=1.0}"; fi
[ "$PROFILE_ARG" = all ] && PROFILE_ARG="$ALLP"
case "$THEME_ARG" in light) THEMES="light";; dark) THEMES="dark";; both) THEMES="light dark";; *) die "--theme light|dark|both";; esac
for p in ${PROFILE_ARG//,/ }; do [ -n "$(profile_field "$p" 1)" ] || die "unknown profile '$p' (have: $ALLP)"; done
for f in ${FONT_ARG//,/ }; do case "$f" in [0-9]*.[0-9]*|[0-9]) ;; *) die "bad font '$f'";; esac; done
SCREENS="$(reg_rows | cut -d'|' -f1)"; [ ${#ONLY[@]} -gt 0 ] && SCREENS="$(printf '%s\n' "${ONLY[@]}")"
[ -n "$SCREENS" ] || die "no screens (registry rows with app=Y)"
JOBS_TXT="$(for p in ${PROFILE_ARG//,/ }; do for f in ${FONT_ARG//,/ }; do for s in $SCREENS; do for t in $THEMES; do echo "$p|$t|$f|$s|$(src_of "$p" "$f")"; done; done; done; done)"
NCAP="$(echo "$JOBS_TXT" | wc -l | tr -d ' ')"
# which jobs need the device: compare = all; update = only app-source ones
if [ $UPDATE = 1 ]; then NDEV="$(echo "$JOBS_TXT" | grep -c '|app$' || true)"; else NDEV=$NCAP; fi; [ $NOAPP = 1 ] && NDEV=0
NPROTO="$(echo "$JOBS_TXT" | grep -c '|proto$' || true)"
EST=$(( NDEV * SECS_PER_CAPTURE / 60 + 1 ))
echo "plan: $NCAP captures ($(echo "$SCREENS" | wc -w | tr -d ' ') screens x profiles ${PROFILE_ARG} x themes ${THEMES// /+} x fonts ${FONT_ARG}); device captures $NDEV, ~${EST} min; verdict table ~$((NCAP * 12 / 10 + 60)) tokens to read"
confirm() {
  [ $YES = 1 ] && return 0; [ -t 0 ] || die "$1 needs confirmation: run interactively or pass --yes"
  local a; read -r -p "$1 [y/N] " a; [ "$a" = y ] || die "cancelled (nothing changed)"
}
if [ $UPDATE = 1 ]; then confirm "overwrite goldens for the selection above ($NCAP images under $GOLD)?"; elif [ "$MATRIX" = full ]; then confirm "run the FULL matrix ($NCAP captures, ~${EST} min device time)?"; fi

# ---- preflight: fail fast, nothing modified ----
command -v python3 >/dev/null || die "python3 not found"
NEEDPROTO=0; [ $UPDATE = 1 ] && [ "$NPROTO" -gt 0 ] && NEEDPROTO=1
if [ "$NDEV" -gt 0 ]; then
  command -v adb >/dev/null || die "adb not on PATH (install platform-tools)"
  [ -n "$PKG" ] && [ -n "$LAUNCH_ARGS" ] || die "PKG / LAUNCH_ARGS missing in $CONFIG"
  LIST="$(adb devices 2>/dev/null | tr -d '\r' | awk 'NF==2 && $1!="List" && $1!~/^\*/{print $1" "$2}')"
  [ -n "$LIST" ] || die "no adb devices. Start an emulator or connect a device (adb devices)."
  if [ -n "$SERIAL" ]; then
    st="$(awk -v s="$SERIAL" '$1==s{print $2}' <<<"$LIST")"
  else
    EMUS="$(awk '$1~/^emulator-/ && $2=="device"{print $1}' <<<"$LIST")"; n="$(grep -c . <<<"$EMUS" || true)"
    if [ "$n" = 1 ]; then SERIAL="$EMUS"; st=device
    elif [ "$n" -gt 1 ]; then die "several emulators ready ($(echo $EMUS)); pass --serial / SERIAL=<one>"
    else
      PHYS="$(awk '$1!~/^emulator-/{print $1" ("$2")"}' <<<"$LIST" | paste -sd, -)"
      die "no ready emulator. ${PHYS:+Physical device(s) present: $PHYS. They are never used unless you pass --serial <serial>. }Start an emulator or pass --serial."
    fi
  fi
  case "${st:-}" in
    device) ;;
    "") die "serial '$SERIAL' not listed by adb devices";;
    unauthorized) die "device $SERIAL is unauthorized. Fix: unlock it, accept the 'Allow USB debugging' prompt (Always allow), then retry. If no prompt: adb kill-server; replug the cable; adb devices. Nothing was changed.";;
    offline) die "device $SERIAL is offline. Fix: adb kill-server && adb start-server; replug / restart the emulator. Nothing was changed.";;
    *) die "device $SERIAL state '$st' is not 'device'";;
  esac
  export ANDROID_SERIAL="$SERIAL"
  [ "$(A shell getprop sys.boot_completed | tr -d '\r')" = 1 ] || die "$SERIAL has not finished booting"
  [ ! -e "$(state_file)" ] || die "saved device state exists for $SERIAL (previous run killed?). Run: baseline.sh --restore"
  if [ $INSTALL = 1 ]; then
    (cd "$ROOT" && eval "$BUILD_CMD") && A install -r -t "$ROOT/$APK_PATH" >/dev/null || die "build/install failed"
  fi
  apk="$(A shell pm path "$PKG" | tr -d '\r' | head -1 | sed 's/^package://')"
  [ -n "$apk" ] || die "$PKG is not installed on $SERIAL. Install a debug build (or pass --install)."
  if [ $SKIPVER = 0 ]; then
    if [ -n "$SRC_DIRS" ]; then
      inst="$(A shell stat -c %Y "$apk" | tr -d '\r')"
      newest="$(cd "$ROOT" && python3 -I - $SRC_DIRS <<'PY'
import os, sys
m = 0
for d in sys.argv[1:]:
    for r, ds, fs in os.walk(d):
        ds[:] = [x for x in ds if x not in ('build', '.gradle', '.git')]
        for f in fs:
            if f.endswith(('.kt', '.kts', '.xml', '.java', '.json', '.properties')):
                try: m = max(m, int(os.path.getmtime(os.path.join(r, f))))
                except OSError: pass
print(m)
PY
)"
      [ "$newest" -le "$((inst + 2))" ] || die "installed $PKG is older than the working tree ($(( (newest - inst) / 60 )) min). Rebuild + install, or pass --install. (--skip-version-check to override)"
    fi
    if [ -n "${EXPECTED_VERSION_CMD:-}" ]; then
      exp="$(cd "$ROOT" && eval "$EXPECTED_VERSION_CMD")"; have="$(A shell dumpsys package "$PKG" | grep -E 'versionName=|versionCode=' | tr -d '\r')"
      grep -qF -- "$exp" <<<"$have" || die "installed version does not contain '$exp' (have: $(echo $have)). Rebuild + install."
    fi
  fi
fi
SRV=""
if [ $NEEDPROTO = 1 ]; then
  [ -f "$PROTO_ADAPTER" ] || die "PROTO_ADAPTER not found: $PROTO_ADAPTER"
  if ! curl -sf -o /dev/null "$PROTO_URL"; then
    [ -d "$PROTO_DIR" ] || die "prototype not reachable at $PROTO_URL and PROTO_DIR ($PROTO_DIR) not a directory. Serve the prototype or set PROTO_URL in .baseline.env."
    PORT="$(sed -E 's|^[a-z]+://[^:/]+:([0-9]+).*|\1|' <<<"$PROTO_URL")"; case "$PORT" in *[!0-9]*|"") die "PROTO_URL needs an explicit port to auto-serve: $PROTO_URL";; esac
    python3 -m http.server "$PORT" --bind 127.0.0.1 --directory "$PROTO_DIR" >/dev/null 2>&1 & SRV=$!; sleep 1
    curl -sf -o /dev/null "$PROTO_URL" || { kill "$SRV" 2>/dev/null || true; die "prototype not reachable at $PROTO_URL (server root $PROTO_DIR)"; }
  fi
fi
[ $NOAPP = 0 ] || { PREV="$(ls -d "$RUNS"/[0-9]*/ 2>/dev/null | sed 's|/$||' | while read -r d; do [ -f "$d/.complete" ] && echo "$d"; done | sort | tail -1)"; [ -n "$PREV" ] || die "--no-app: no complete earlier run in $RUNS"; }

# ---- from here on things change ----
VENV="$ROOT/build/.baseline-venv"
if [ ! -x "$VENV/bin/python" ]; then python3 -m venv "$VENV"; "$VENV/bin/pip" -q install playwright pillow; fi
PY="$VENV/bin/python"
OUT="$RUNS/$(date +%Y%m%d%H%M%S)"; mkdir -p "$OUT" "$GOLD"; export OUT
if [ $NOAPP = 1 ]; then APP_DIR="$PREV/app"; else APP_DIR="$OUT/app"; fi; export APP_DIR
echo "$JOBS_TXT" > "$OUT/jobs.tsv"; export JOBS="$OUT/jobs.tsv" PROFILES="$PROFILES_FILE" REG="$REGISTRY" THRESHOLDS_FILE="${THRESHOLDS_FILE:-}" MASKS_FILE="${MASKS_FILE:-}"

DEVICE_TOUCHED=0
cleanup() {
  trap - EXIT INT TERM
  [ -z "$SRV" ] || kill "$SRV" 2>/dev/null || true
  [ $DEVICE_TOUCHED = 0 ] || restore_state || true
}
trap cleanup EXIT; trap 'exit 130' INT; trap 'exit 143' TERM

md5_file() { if command -v md5 >/dev/null 2>&1; then md5 -q "$1"; else md5sum "$1" | awk '{print $1}'; fi; }
launch() { # screen dark scenario [scroll px]
  local a="$LAUNCH_ARGS"; a="${a//\{screen\}/$1}"; a="${a//\{dark\}/$2}"; a="${a//\{scenario\}/$3}"; a="${a//\{today\}/$FIXED_TODAY}"
  [ -n "${4:-}" ] && a="$a ${LAUNCH_TILE_ARGS//\{px\}/$4}"
  A shell "am start $a" >/dev/null
}
capture_all() {
  local W H dens top nav th
  save_state; DEVICE_TOUCHED=1
  A shell settings put global sysui_demo_allowed 1 >/dev/null; A shell am broadcast -a com.android.systemui.demo -e command enter >/dev/null
  A shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 1200 >/dev/null
  A shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false >/dev/null
  A shell settings put system accelerometer_rotation 0 >/dev/null; A shell settings put system user_rotation 0 >/dev/null
  for s in window_animation_scale transition_animation_scale animator_duration_scale; do A shell settings put global $s 0 >/dev/null; done
  printf '{"device":"%s","serial":"%s","android":"%s","app_version":"%s","tool_version":"%s","golden_dir":"%s","date":"%s"}\n' \
    "$(A shell getprop ro.product.model | tr -d '\r')" "$SERIAL" "$(A shell getprop ro.build.version.release | tr -d '\r')" \
    "$(A shell dumpsys package "$PKG" | tr -d '\r' | sed -n 's/^ *versionName=//p' | head -1)" "$TOOL_VERSION" "$GOLD" "$(date +%Y-%m-%dT%H:%M:%S)" > "$OUT/run.json"
  local lastp="" lastf="" first=1
  while IFS='|' read -r -u3 p theme f name src; do
    [ "$UPDATE" = 1 ] && [ "$src" = proto ] && continue
    dark=false; [ "$theme" = dark ] && dark=true
    row="$(reg_rows | awk -F'|' -v n="$name" '$1==n')"; scen="$(cut -d'|' -f3 <<<"$row")"; tall="$(cut -d'|' -f4 <<<"$row")"
    sz="$(profile_field "$p" 2)"; W="${sz%x*}"; H="${sz#*x}"; dens="$(profile_field "$p" 3)"
    top="$(profile_field "$p" 4)"; nav="$(profile_field "$p" 5)"; top="${top:-$(( 118 * dens / 480 ))}"; nav="${nav:-$(( 72 * dens / 480 ))}"
    if [ "$p/$f" != "$lastp/$lastf" ]; then
      A shell wm size "${W}x${H}" >/dev/null; A shell wm density "$dens" >/dev/null; A shell settings put system font_scale "$f" >/dev/null; sleep 2; lastp="$p"; lastf="$f"
    fi
    if [ $first = 1 ]; then launch "${WARMUP_SCREEN:-$name}" false 0 || true; sleep 10; first=0; fi   # cold start renders grey: warm up once
    tile=0; [ "$tall" = tile ] && { tile=1; tall=""; }
    th="$H"; [ -n "$tall" ] && th=$(( tall * dens / 480 )); A shell wm size "${W}x${th}" >/dev/null
    d="$APP_DIR/$p/$theme/font$f"; mkdir -p "$d"; stem="$d/$name"; tmp="$d/.tmp_$name.png"; warn=""
    rm -f "$stem".warn "$stem".f*.png "$stem".tiles "$tmp"
    A shell am force-stop "$PKG"; sleep 0.5; launch "$name" "$dark" "${scen:-0}"
    sleep 2.5; prev=""; stable=0; ms=2500
    while [ $ms -lt 15000 ]; do
      sleep 0.7; ms=$((ms + 700)); A exec-out screencap -p > "$tmp"; cur="$(md5_file "$tmp")"
      [ -n "$prev" ] && [ "$cur" = "$prev" ] && { stable=1; break; }; prev="$cur"
    done
    mv "$tmp" "$stem.png"
    [ -z "$(A shell pidof "$PKG" | tr -d '\r')" ] && { echo "CRASH $name $p/$theme (app not running; see adb logcat)"; warn="CRASH"; }
    [ $stable -eq 0 ] && { echo "UNSTABLE $name $p/$theme"; warn="${warn:+$warn,}UNSTABLE"; }
    pf="$stem.png"; i=0
    if [ $tile = 1 ]; then
      STEP=$(( ${TILE_STEP:-2000} * dens / 480 )); echo "{\"step\":$STEP}" > "$stem.tiles"
      while [ $i -lt ${TILE_MAX:-10} ]; do i=$((i+1))
        A shell am force-stop "$PKG"; sleep 0.5; launch "$name" "$dark" "${scen:-0}" $((i*STEP))
        sleep 5; fr="$stem.f$i.png"; tprev=""; tms=0
        while [ $tms -lt 8000 ]; do A exec-out screencap -p > "$fr"; tcur="$(md5_file "$fr")"; [ "$tcur" = "$tprev" ] && break; tprev="$tcur"; sleep 0.8; tms=$((tms+800)); done
        [ "$(md5_file "$fr")" = "$(md5_file "$pf")" ] && { rm -f "$fr"; break; }; pf="$fr"
      done
    else
      steps=${MAX_STEPS:-14}; [ -n "${tall:-}" ] && steps=${TALL_STEPS:-3}
      while [ $i -lt $steps ]; do i=$((i+1))
        A shell input swipe $((W/2)) $((H*73/100)) $((W/2)) $((H*31/100)) 1500; sleep 1.3
        fr="$stem.f$i.png"; A exec-out screencap -p > "$fr"
        [ "$(md5_file "$fr")" = "$(md5_file "$pf")" ] && { rm -f "$fr"; break; }; pf="$fr"
      done
    fi
    echo "{\"top_px\":$top,\"nav_px\":$nav}" > "$stem.json"
    [ -n "$warn" ] && printf '%s' "$warn" > "$stem.warn"
  done 3<<< "$JOBS_TXT"
  restore_state
  DEVICE_TOUCHED=0
}
[ "$NDEV" -gt 0 ] && capture_all
[ -f "$OUT/run.json" ] || printf '{"golden_dir":"%s","tool_version":"%s"}\n' "$GOLD" "$TOOL_VERSION" > "$OUT/run.json"

rc=0
if [ $UPDATE = 1 ]; then
  [ "$NPROTO" -gt 0 ] && { "$PY" -I "$ENGINE/proto_capture.py" || rc=1; }
  MODE=update "$PY" -I "$ENGINE/compare.py" || rc=1
else
  MODE=compare "$PY" -I "$ENGINE/compare.py" || rc=1
fi
# prune only after a run that got this far
touch "$OUT/.complete"
python3 -I - "$RUNS" "$KEEP_RUNS" <<'PY'
import os, re, shutil, sys
t, keep = sys.argv[1], int(sys.argv[2])
runs = sorted(n for n in os.listdir(t) if re.fullmatch(r'[0-9]{12,14}', n) and os.path.isdir(os.path.join(t, n)) and not os.path.islink(os.path.join(t, n)))
for n in runs[:-keep] if keep > 0 else []: shutil.rmtree(os.path.join(t, n)); print('pruned old run', n)
PY
exit $rc
