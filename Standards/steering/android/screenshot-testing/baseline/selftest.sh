#!/usr/bin/env bash
# baseline.sh --selftest: no real device. Validates config/registry/profiles, state save/parse/restore (fake adb), kill/INT recovery, preflight refusals.
ENGINE="$1"; CONFIG="$2"; fails=0; n=0
ok() { n=$((n+1)); echo "ok   $1"; }; bad() { n=$((n+1)); fails=$((fails+1)); echo "FAIL $1"; }
chk() { if eval "$2" >/dev/null 2>&1; then ok "$1"; else bad "$1"; fi; }
T="$(mktemp -d)"; trap 'rm -rf "$T"' EXIT

# ---- 1. app config + registry + profiles (the real ones) ----
ROOTD="${ROOT:-$PWD}"
if [ -f "$CONFIG" ]; then
  ( set +u; ROOT="$ROOTD"; . "$CONFIG"
    [ -n "$PKG" ] || { echo "PKG empty"; exit 1; }
    case "$LAUNCH_ARGS" in *'{screen}'*'{dark}'*) ;; *) echo "LAUNCH_ARGS needs {screen} and {dark}"; exit 1;; esac
    [ -f "$REGISTRY" ] || { echo "registry missing: $REGISTRY"; exit 1; }
    [ -z "${PROTO_ADAPTER:-}" ] || [ -f "$PROTO_ADAPTER" ] || { echo "PROTO_ADAPTER missing: $PROTO_ADAPTER"; exit 1; }
    for f in "${THRESHOLDS_FILE:-}" "${MASKS_FILE:-}" "${PROFILES_FILE:-}"; do [ -z "$f" ] || [ -f "$f" ] || { echo "missing $f"; exit 1; }; done
    echo "$REGISTRY" > "$T/reg"; echo "${PROFILES_FILE:-$ENGINE/profiles.conf}" > "$T/prof"; ) > "$T/cfg.out" 2>&1 && ok "config loads ($CONFIG)" || { bad "config: $(cat "$T/cfg.out")"; }
else bad "no config at $CONFIG"; fi
[ -f "$T/reg" ] && REG="$(cat "$T/reg")" || REG=""; PROF="$(cat "$T/prof" 2>/dev/null || echo "$ENGINE/profiles.conf")"
if [ -n "$REG" ]; then
  python3 -I - "$REG" <<'PY' && ok "registry parses" || bad "registry invalid (above)"
import json, re, sys
seen = set(); bad = 0
for i, l in enumerate(open(sys.argv[1]), 1):
    if l.startswith('#') or not l.strip(): continue
    f = l.rstrip('\n').split('|')
    def e(m): global bad; bad += 1; print(f'  line {i} ({f[0]}): {m}')
    if len(f) < 6: e('needs >= 6 columns'); continue
    if f[0] in seen: e('duplicate name')
    seen.add(f[0])
    try: json.loads(f[1])
    except ValueError: e('patch is not JSON')
    if f[2] and not f[2].isdigit(): e('scenario not numeric')
    if f[3] and not (f[3].isdigit() or f[3] == 'tile'): e('tall must be px or tile')
    if f[4] not in ('', 'body', 'phone'): e('capture must be body|phone')
    if f[5] not in ('Y', 'N'): e('app flag must be Y|N')
sys.exit(1 if bad else 0)
PY
fi
python3 -I - "$PROF" <<'PY' && ok "profiles parse" || bad "profiles invalid"
import re, sys
for l in open(sys.argv[1]):
    if l.startswith('#') or not l.strip(): continue
    f = l.rstrip('\n').split('|')
    assert re.fullmatch(r'[\w-]+', f[0]) and re.fullmatch(r'\d+x\d+', f[1]) and f[2].isdigit(), l
PY

# ---- 2. fake adb (state kept in files) ----
FAKE="$T/dev"; mkdir -p "$FAKE/s" "$T/bin"
cat > "$T/bin/adb" <<'ADB'
#!/usr/bin/env bash
F="${FAKE_DEV:?}"; [ "$1" = -s ] && shift 2
if [ "$1" = devices ]; then echo "List of devices attached"; cat "$F/devices" 2>/dev/null; echo; exit 0; fi
[ "$1" = shell ] && shift
case "$*" in
  "wm size") echo "Physical size: 1080x2400"; [ -f "$F/size" ] && echo "Override size: $(cat "$F/size")";;
  "wm size reset") rm -f "$F/size";; "wm size "*) echo "$3" > "$F/size";;
  "wm density") echo "Physical density: 420"; [ -f "$F/dens" ] && echo "Override density: $(cat "$F/dens")";;
  "wm density reset") rm -f "$F/dens";; "wm density "*) echo "$3" > "$F/dens";;
  "settings get "*) [ -f "$F/s/$3.$4" ] && cat "$F/s/$3.$4" || echo null;;
  "settings put "*) echo "$5" > "$F/s/$3.$4";; "settings delete "*) rm -f "$F/s/$3.$4";;
  "cmd uimode night") echo "Night mode: $(cat "$F/night" 2>/dev/null || echo no)";; "cmd uimode night "*) echo "$4" > "$F/night";;
  "getprop sys.boot_completed") echo 1;;
esac; exit 0
ADB
chmod +x "$T/bin/adb"
snap() { (cd "$FAKE" && for f in size dens night s/*; do [ -f "$f" ] && echo "$f=$(cat "$f")" || echo "$f=-"; done | sort); }
init() { rm -rf "$FAKE"; mkdir -p "$FAKE/s"; echo 440 > "$FAKE/dens"; echo yes > "$FAKE/night"; echo 1.15 > "$FAKE/s/system.font_scale"; echo 0.5 > "$FAKE/s/global.window_animation_scale"; echo "emulator-5554	device" > "$FAKE/devices"; }
mutate='A shell wm size 720x1280; A shell wm density 320; A shell settings put system font_scale 1.0; A shell cmd uimode night no; A shell settings put global window_animation_scale 0; A shell settings put global sysui_demo_allowed 1'
export FAKE_DEV="$FAKE" PATH="$T/bin:$PATH"; SERIAL=emulator-5554; STATE_DIR="$T/state"; PKG=x.y
export SERIAL STATE_DIR PKG; . "$ENGINE/device-state.sh"

# A: save -> mutate -> restore == original; restore twice is a no-op
init; before="$(snap)"; save_state; eval "$mutate"; [ "$(snap)" != "$before" ] || bad "mutation had no effect (test broken)"
restore_state >/dev/null; [ "$(snap)" = "$before" ] && ok "restore returns exact state (size none, density 440, font 1.15, night yes, anim 0.5, demo unset)" || { bad "restore differs"; diff <(echo "$before") <(snap); }
restore_state >/dev/null && [ ! -e "$(state_file)" ] && ok "restore idempotent (second call no-op, state file gone)" || bad "second restore"
# B: stale state file blocks a new save (would record a modified device as original)
init; save_state; if save_state 2>/dev/null; then bad "stale state not refused"; else ok "stale state file refused"; fi; rm -f "$(state_file)"
# C: kill -9 mid-run, then the real CLI --restore
init; before="$(snap)"
bash -c ". '$ENGINE/device-state.sh'; save_state; $mutate; kill -9 \$\$" 2>/dev/null || true
[ "$(snap)" != "$before" ] || bad "kill -9 case: nothing mutated"
printf 'BASE="%s"\nPKG=x.y\n' "$T/base-unused" > "$T/c.config"; mkdir -p "$T/base-unused"
STATE_DIR="$T/state" BASELINE_CONFIG="$T/c.config" bash "$ENGINE/baseline.sh" --restore >/dev/null 2>&1; [ "$(snap)" = "$before" ] && ok "kill -9 then --restore returns exact state" || { bad "kill -9 then --restore"; diff <(echo "$before") <(snap); }
# D: SIGINT / SIGTERM run the EXIT restore
for sig in INT TERM; do
  init; before="$(snap)"
  bash -c ". '$ENGINE/device-state.sh'; trap 'restore_state' EXIT; trap 'exit 130' INT TERM; save_state; $mutate; kill -$sig \$\$; sleep 5" >/dev/null 2>&1 || true
  [ "$(snap)" = "$before" ] && ok "SIG$sig restores via trap" || bad "SIG$sig restore"
done
# E: preflight refusals change nothing (mini app config)
mkdir -p "$T/app"; printf 'ok|{"a":1}|0||body|Y||\n' > "$T/app/registry.tsv"
printf 'BASE="%s"\nPKG=x.y\nLAUNCH_ARGS="-n x.y/.A --es debug_screen {screen} --ez debug_dark {dark}"\nREGISTRY="%s"\nSRC_DIRS=\n' "$T/app/base" "$T/app/registry.tsv" > "$T/app/baseline.config"
run() { env -u SERIAL ROOT="$T/app" BASELINE_CONFIG="$T/app/baseline.config" bash "$ENGINE/baseline.sh" "$@" 2>&1; }
init; printf 'R5CT1\tunauthorized\n' > "$FAKE/devices"; before="$(snap)"
out="$(run --serial R5CT1)"; echo "$out" | grep -q 'unauthorized.*Fix' && [ "$(snap)" = "$before" ] && [ ! -d "$T/app/base/runs" ] && ok "unauthorized device: preflight fails with fix, nothing changed" || { bad "unauthorized preflight: $out"; }
init; printf 'R5CT1\tdevice\n' > "$FAKE/devices"; out="$(run)"; echo "$out" | grep -q 'never used unless' && ok "physical device not used without --serial" || bad "physical guard: $out"
init; printf 'emulator-5554\tdevice\nemulator-5556\tdevice\nR5CT1\tdevice\n' > "$FAKE/devices"; out="$(run)"; echo "$out" | grep -q 'several emulators' && ok "ambiguous emulators refused" || bad "emulator ambiguity: $out"
init; printf 'emulator-5554\tdevice\n' > "$FAKE/devices"; mkdir -p "$STATE_DIR"; echo serial=emulator-5554 > "$STATE_DIR/emulator-5554.state"
out="$(STATE_DIR="$STATE_DIR" run)"; echo "$out" | grep -q -- '--restore' && ok "leftover state blocks a new run" || bad "leftover state guard: $out"
echo "$n checks, $fails failed"; [ $fails = 0 ]
