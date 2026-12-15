# Preparing for Release

Only when asked to prepare a release — not for ordinary feature work.

## 1. Freeze & clean

- Working tree clean, `scripts/check.sh` green on the release commit.
- Remove debug logging, debug-only UI (`kDebugMode`), and TODOs that block
  shipping.
- Run the pre-commit exposure check (rule 20 in `AGENTS.md`) across the whole
  tree, not just the diff.

## 2. Version bump

- `pubspec.yaml` `version: x.y.z+build` — semver name, monotonically
  increasing build number (becomes Android `versionCode` / iOS
  `CFBundleVersion`). One place only; override per-build with
  `--build-name`/`--build-number` in CI if needed.
- Update the changelog.

## 3. Release build configuration

- Flavors (`dev`/`staging`/`prod`) with separate app ids, config and
  `--dart-define-from-file=config/prod.json`. No dev endpoints, test keys or
  verbose logging in prod.
- Obfuscate and keep symbols: `flutter build appbundle --release --obfuscate
  --split-debug-info=build/symbols`; upload symbols to crash reporting.
- Android: R8/minify on, `key.properties` + keystore outside the repo,
  `targetSdk` current, correct permissions only. iOS: signing via Xcode
  automatic/Match, privacy manifest + usage-description strings present.
- App icons and splash generated for every flavor.

## 4. One round of performance optimization

- Profile once in **profile mode** (`flutter run --profile`) with DevTools
  (frame timeline, memory, rebuild counts) on a realistic data load; fix only
  what's measurably bad (jank > 16 ms frames, rebuild storms, leaks).
- Check shader/first-frame jank on target devices (Impeller is default;
  verify on the oldest supported device).
- Confirm subscriptions, timers and controllers are disposed (no leaks across
  navigation).

## 5. Whole-journey tests

- Run unit/widget tests and `integration_test` smoke for main journeys on the
  oldest supported Android API / iOS version and the latest.
- Manually exercise first-run: permission prompts, offline/no-network, deep
  links, large text scale, dark mode, rotation/tablet layout.

## 6. Store & compliance

- Play Console: Data Safety form, target-API compliance, app bundle signed by
  Play App Signing. App Store Connect: privacy nutrition labels, ATT only if
  tracking, review notes + demo account if gated.
- Screenshots, descriptions, age rating, and privacy policy URL current.

## 7. Staged rollout

Internal testing → closed/TestFlight beta → staged production (e.g. 5% → 20%
→ 100%), watching crash-free rate and ANRs before widening.

## 8. Tag & close

Tag `vX.Y.Z`, attach the artifacts, archive the obfuscation symbols
(`build/symbols`), update the changelog.

## Agent rules

- Never put keystores, `key.properties`, signing certs, provisioning
  profiles, store credentials or API keys in the repo or in chat.
- Don't publish, tag-push, or upload a build without explicit user approval.
