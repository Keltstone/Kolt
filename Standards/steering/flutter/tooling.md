# Enforcement tooling

Rules that can fail a build must fail a build. Don't leave them to review.

## Analyzer (`analysis_options.yaml`)

```yaml
include: package:very_good_analysis/analysis_options.yaml   # or flutter_lints
analyzer:
  language:
    strict-casts: true
    strict-inference: true
    strict-raw-types: true
  exclude: ["**/*.g.dart", "**/*.freezed.dart", "lib/l10n/**"]
  errors:
    invalid_annotation_target: ignore
linter:
  rules:
    - always_use_package_imports       # no cross-layer relative imports
    - avoid_dynamic_calls
    - avoid_print                      # use the logger
    - cancel_subscriptions
    - close_sinks
    - use_build_context_synchronously  # no context after await
    - prefer_const_constructors
    - prefer_final_fields
    - unawaited_futures
    - public_member_api_docs: false
    - implementation_imports            # barrel-only cross-package imports
    - avoid_catches_without_on_clauses  # typed catch, errors mapped once
    - avoid_positional_boolean_parameters
    - prefer_final_locals
    - sort_pub_dependencies
    - one_member_abstracts: false       # single-method contracts are fine
```

`flutter analyze --fatal-infos --fatal-warnings` in CI and pre-commit.

## Architecture rules

Use `dart_code_metrics`-successor `dcm`, `import_lint`, or `custom_lint` to
fail on forbidden imports; if none installed, a small `test/architecture_test.dart`
scanning `lib/**` source text is enough to start:

- `lib/features/*/domain/**` must not import `package:flutter`, `dart:ui`,
  `dio`, `drift`, `sqflite`, `shared_preferences`, or any `data`/`presentation`.
- `data/**` must not import `presentation/**`; `presentation/**` must not
  import `data/**` (except the DI root in `app/`).
- No feature imports another feature's `data`/`presentation`.
- No UseCase constructor param whose type ends `UseCase`/another usecase; no
  RepositoryImpl param ending `Repository`; no DataSource param ending
  `DataSource`.
- `GetIt`/`di<` only under `app/` and Route widgets' `create`.
- One `*_contract.dart` per screen folder.
- **Package graph (workspace):** parse every `pubspec.yaml`; assert
  `*_domain`/`core` have no `flutter`/`dio`/`drift` dependency, the graph is
  acyclic, `*_ui` ↛ `*_data`, no feature → another feature's `_data`/`_ui`,
  and `app` is the only package depending on both.
- No `package:<other>/src/…` imports (lint `implementation_imports`).
- No `DateTime.now()`/`Random()` in `domain`/`presentation` (inject `Clock`/`Random`).
- No plugin/SDK import in `domain`/`presentation`; no `UnimplementedError`/
  `UnsupportedError` in a class that implements a domain interface.
- No `Map<String, dynamic>` outside `data/dto` and mappers.
- No `setState` outside `StatefulWidget`s that own only controllers (flag for
  review), no `Navigator.push`/`context.go` in Blocs/screens, no
  `Color(0x…)`/`TextStyle(fontSize:` outside `design_system/`.

**Ready-made:** copy [templates/architecture_test.dart](templates/architecture_test.dart)
to `test/architecture_test.dart` (needs only `package:test`). It implements all
checks above — layer purity, cross-feature imports, same-layer deps, GetIt
placement, one contract per screen, `DateTime.now()`/`Random`, raw maps,
`UnimplementedError`, direct navigation, hardcoded colors, file-size caps, and
(when `packages/` exists) the pubspec package graph incl. cycles. Failures print
root-relative paths. Tune the knobs at the top of the file; add a project rule
there rather than suppressing a violation.

## Formatting

`dart format --set-exit-if-changed .` — format is checked, not argued about.
Line length: Dart default 80 (or project-set, committed in
`analysis_options.yaml` via `formatter: page_width:`).

## Codegen

`build_runner` only for what the project already uses (`freezed`,
`json_serializable`, `go_router_builder`, `injectable`, `drift`). Commit
generated files **only** if the project already does; otherwise gitignore and
generate in CI/`scripts/check.sh` via
`dart run build_runner build --delete-conflicting-outputs`. Never hand-edit
generated files. Dependencies are added with `flutter pub add`, kept at
caret-pinned versions, `pubspec.lock` committed for apps.

## Wiring

A single script (`scripts/check.sh`) runs: `dart format --set-exit-if-changed`
→ `flutter analyze --fatal-infos` → `flutter test`. That is the "`check`" of
this project; it must pass before commit.

## Keep failure output cheap

Analyze/test only what you touched while iterating
(`flutter analyze lib/features/x`, `flutter test test/features/x`,
`flutter test --name "…"`); run the full `check` before commit. Pipe through
`tail`/`grep` for the decisive line.
