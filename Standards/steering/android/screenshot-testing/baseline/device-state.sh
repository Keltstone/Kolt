#!/usr/bin/env bash
# Device state save/restore for baseline.sh. Sourced; needs: SERIAL, STATE_DIR. adb is looked up on PATH (selftest shadows it).
# State file = plain KEY=VALUE lines (never sourced/eval'd). __NULL__ = setting was unset.
A() { adb -s "$SERIAL" "$@" </dev/null; }
state_file() { echo "$STATE_DIR/${1:-$SERIAL}.state"; }

_get() { local v; v="$(A shell settings get "$1" "$2" 2>/dev/null | tr -d '\r')"; { [ -z "$v" ] || [ "$v" = null ]; } && v=__NULL__; echo "$v"; }
_put() { # ns key value|__NULL__
  if [ "$3" = __NULL__ ]; then A shell settings delete "$1" "$2" >/dev/null; else A shell settings put "$1" "$2" "$3" >/dev/null; fi
}
_override() { # wm size|density -> override value or empty (empty = no override)
  A shell wm "$1" 2>/dev/null | tr -d '\r' | sed -n 's/^Override [a-z]*: *//p' | tail -1
}

SETTINGS_KEYS="system:font_scale system:accelerometer_rotation system:user_rotation global:window_animation_scale global:transition_animation_scale global:animator_duration_scale global:sysui_demo_allowed global:sysui_demo_on"

save_state() {
  local f; f="$(state_file)"; mkdir -p "$STATE_DIR"
  [ ! -e "$f" ] || { echo "stale state file $f (previous run killed?). Run: baseline.sh --restore" >&2; return 1; }
  local night; night="$(A shell cmd uimode night 2>/dev/null | tr -d '\r' | sed -n 's/^Night mode: *//p' | head -1)"
  {
    echo "serial=$SERIAL"; echo "saved_at=$(date +%Y%m%d%H%M%S)"
    echo "wm_size=$(_override size)"; echo "wm_density=$(_override density)"
    echo "night=${night:-__NULL__}"
    local kv; for kv in $SETTINGS_KEYS; do echo "${kv%%:*}.${kv#*:}=$(_get "${kv%%:*}" "${kv#*:}")"; done
  } > "$f.tmp" && mv "$f.tmp" "$f"
}

# Restore from the state file of $1 (serial; default $SERIAL). Idempotent: no file = nothing to do. File removed only if every step succeeded.
restore_state() {
  local ser="${1:-$SERIAL}" f; f="$(state_file "$ser")"
  [ -f "$f" ] || { echo "no saved state for $ser (nothing to restore)"; return 0; }
  local SERIAL="$ser" fail=0 k v
  while IFS='=' read -r k v; do
    case "$k" in
      wm_size) if [ -n "$v" ]; then A shell wm size "$v" >/dev/null || fail=1; else A shell wm size reset >/dev/null || fail=1; fi;;
      wm_density) if [ -n "$v" ]; then A shell wm density "$v" >/dev/null || fail=1; else A shell wm density reset >/dev/null || fail=1; fi;;
      night) case "$v" in yes|no|auto) A shell cmd uimode night "$v" >/dev/null || fail=1;; __NULL__) ;; *) echo "warn: night mode '$v' not restorable, left as is" >&2;; esac;;
      system.*|global.*) [ "$k" = global.sysui_demo_on ] && continue; _put "${k%%.*}" "${k#*.}" "$v" || fail=1;;
    esac
  done < "$f"
  # demo mode: leave it only if it was on before
  [ "$(sed -n 's/^global.sysui_demo_on=//p' "$f")" = 1 ] || A shell am broadcast -a com.android.systemui.demo -e command exit >/dev/null 2>&1 || true
  A shell am force-stop "${PKG:-none}" >/dev/null 2>&1 || true
  if [ $fail = 0 ]; then rm -f "$f"; echo "restored $ser"; else echo "RESTORE INCOMPLETE for $ser; state kept: $f (device offline? retry --restore)" >&2; return 1; fi
}

restore_all() { # every saved state under STATE_DIR (used by --restore)
  local f rc=0 n=0; [ -d "$STATE_DIR" ] || { echo "nothing to restore"; return 0; }
  for f in "$STATE_DIR"/*.state; do [ -e "$f" ] || continue; n=$((n+1)); restore_state "$(sed -n 's/^serial=//p' "$f")" || rc=1; done
  [ $n -gt 0 ] || echo "nothing to restore"; return $rc
}
