# Flutter (Dart) Agent Steering

This is the **Flutter** steering set — the project has a `pubspec.yaml` that
depends on the `flutter` SDK and **no** Gradle/Kotlin or SwiftPM-only build at
its root. If it is a KMP/Android Gradle repo or a pure Swift package, stop and
read the matching set instead — see the root `AGENTS.md` for the detection rule.

Kotlin/Gradle/Compose/Kolt and Swift/SwiftUI rules do **not** apply here. Read
this before generating any code. These rules are mandatory, not suggestions —
an AI agent (Claude, Gemini, or otherwise) must follow them by default without
being re-asked per task.

## Load steering files on demand, not upfront

The tl;dr below is enough to keep code compliant in general. Don't read any
file in this directory speculatively — each one is only worth its tokens
right before you touch the area it covers:

| Read this file... | ...right before you | Skip if |
|---|---|---|
| [architecture.md](architecture.md) | create/restructure a feature or package, place a class in `domain`/`data`/`presentation`, write a UseCase/Repository/DataSource, wire DI, or you're about to write a second/third copy of some logic | you're only editing inside an existing correctly-placed file |
| [principles.md](principles.md) | write or review any non-trivial class, interface, or abstraction; decide whether to add an interface/base class/abstraction; or a change touches SOLID, error handling, value objects, time/plugins/IO | a trivial edit (rename, copy tweak, one-line fix) |
| [modularization.md](modularization.md) | add/split/move a package, change `pubspec.yaml` dependencies between packages, add a feature, or touch the barrel/public API or DI registration | you're editing inside one existing package without changing its imports across packages |
| [presentation.md](presentation.md) | write/edit a `Bloc`/`Cubit`, its `State`/`Event`, or a widget that talks to one | the change is widget-only inside an already-compliant screen |
| [navigation.md](navigation.md) | add a route/screen, touch `go_router`, redirects, deep links, or nested/shell navigation | navigation isn't part of the task |
| [theming.md](theming.md) | add a color/dimension/font/user-facing string/asset, or touch the theme package | you're just referencing an existing token |
| [ui.md](ui.md) | build or edit any screen UI: safe area/insets, app bar, which widgets to use, dividers, adaptive layout | the change is non-visual (domain/data/Bloc logic) |
| [testing.md](testing.md) | write a unit/bloc/widget/golden test, or reach for a mocking library | the task has no test-writing in it |
| [tooling.md](tooling.md) | set up or edit `analysis_options.yaml`, lint/architecture-test config, codegen, or `flutter analyze` failures need fixing | not touching lint/arch-test config |
| [release.md](release.md) | prepare a build for release: version bump, flavors, obfuscation, signing, store checklist, staged rollout | the task is ordinary feature/bug work |

There is no `kolt-libs.md` here: `Kolt/libs` is Kotlin and not reusable from
Dart. Do not look for it, and do not port Kolt modules.

Keep it cheap: don't re-read a file already loaded this session unless you
edited it; follow a link only when the tl;dr's one line doesn't settle the
question. If this list keeps growing past ~20, split it into "every time" vs.
"on demand" tiers instead of appending.

If this file was reached through a `.standards` symlink in a consuming repo
(see `scripts/link-standards.sh`), the table links resolve to
`.standards/<file>.md` from that repo's root.

## Working rules — headlines always apply (any stack)

Caveman ultra + Ponytail ultra stay on, and follow the stack's best current
standards. `git status` before any git state change and never lose uncommitted
work; commit at logical boundaries (when asked); **never delete a file or run
a destructive command without explicit confirmation**; stay in scope; verify
and report honestly. Docs live under `docs/`: compact recovery specs in
`docs/specs/` (commit locally *before* a new feature or major behaviour
change), user docs in `docs/user/` (only when the user asks).

Read the full [rules.md](rules.md) **only when a trigger fires** — a commit,
branch/PR or other git state change; a delete or other destructive command; a
dependency or tooling change; writing/updating a spec or doc; or you're
stuck/unsure how to proceed. Not at session start; once read, don't re-read.

## Non-negotiables (tl;dr)

One line each; the linked doc holds the detail — open it only if the line doesn't settle the question.

1. **Dart 3, sound null safety, strict analysis.** `analysis_options.yaml` enables `strict-casts`, `strict-inference`, `strict-raw-types`. No `dynamic` without a one-line justification; no `!` force-unwrap, `late` abuse, or `as` casts outside a documented invariant. See [tooling.md](tooling.md).
2. Clean architecture, strict call chain, no skipped layers: `Widget → Bloc/Cubit → UseCase → Repository (abstract, domain) → RepositoryImpl → DataSource → originator (dio/drift/sqflite/shared_preferences/platform channel)`. Domain is pure Dart — no `package:flutter`, no `dart:ui`, no `dio`/`drift`. Platform exceptions map to a domain `Failure` at the `DataSource` boundary — never caught raw above it. See [architecture.md](architecture.md).
3. No same-layer dependencies: a `UseCase` never depends on another `UseCase`; a `RepositoryImpl` never on another `Repository`; a `DataSource` never on another `DataSource`. Shared logic between peers is a plain, non-suffixed function or class.
4. **State management is `flutter_bloc`** (`Bloc` when there are distinct events, `Cubit` for simple state). `State` is an immutable `Equatable` class (or sealed hierarchy), `Event` a `sealed class`; one-shot work is a state field consumed via `BlocListener` and cleared. `State`/`Event` live together in one `<screen>_contract.dart`. Never `setState` for anything beyond ephemeral widget-local UI (animation, focus, text controllers), never `ChangeNotifier`/`Provider`/`GetX`/`Riverpod` mixed in beside Bloc. See [presentation.md](presentation.md).
5. One folder per screen under `presentation/` (e.g. `presentation/devices/`) holding that screen's `*_contract.dart`, `*_bloc.dart`, `*_route.dart`, and `*_screen.dart` — never a flat `presentation/` shared by every screen.
6. The Bloc is created by a `BlocProvider` in the **Route widget** for its route — never inside the stateless screen widget, never above the router. The stateless screen widget receives only `state`, `onEvent`/callbacks, and resolved navigation callbacks. It never sees a `Bloc`, a `BuildContext`-looked-up service, or a router. It must be previewable/golden-testable with fake data alone.
7. Navigation is **`go_router`** (typed routes via `go_router_builder`), one `GoRouter` for the whole app, owned at the root. Widgets and Blocs never call `Navigator.push`/`context.go` directly — the Route widget resolves navigation state into router calls. See [navigation.md](navigation.md).
8. `async/await`, `Future`, `Stream` for all async work — never raw callbacks/`.then` chains. Every `StreamSubscription`, `Timer`, `AnimationController`, `TextEditingController` and `FocusNode` is **cancelled/disposed** in `dispose()`/`close()`. Never use a `BuildContext` after an `await` without a `mounted` check.
9. Dependencies injected through constructors (abstract-typed), composed in **one** root (`get_it` registrations in `di.dart`, or manual wiring in `main`). No `GetIt.I<…>()`/service-locator calls inside widgets, Blocs, UseCases or repositories — only in the composition root. No singletons, no global mutable state.
10. Immutability: `final` fields, `const` constructors wherever possible, `@immutable` on State/Event/models. Collections in `State` are never mutated in place — copy (`List.unmodifiable`, `copyWith`).
11. Theme lives in its own package/folder (`ThemeData` + `ThemeExtension` tokens, Material 3). **No hardcoded colors/dimensions/text styles/user-facing strings** outside the theme/l10n: `Theme.of(context)`/the token extension, and `flutter gen-l10n` ARB files for text. Secrets/env via `--dart-define-from-file`, never in source. See [theming.md](theming.md).
12. Accessibility is required, not optional polish: `Semantics`/`semanticLabel` on every meaningful image/icon (`ExcludeSemantics` if decorative), ≥48×48 logical-pixel touch targets, no layout that breaks at large system text scale (`MediaQuery.textScalerOf`) — never clamp it away without reason.
13. Layout uses `SafeArea`/`MediaQuery` insets, `LayoutBuilder`/breakpoints for adaptive widths, never fixed pixel screen sizes. See [ui.md](ui.md).
14. Extract a widget/helper/bloc mixin once real duplication shows up (rule of three — two if error-prone) — not speculatively, and not left unused after extraction. Prefer small `StatelessWidget` classes over helper methods that return widgets (`Widget _buildX()`), and `const` widgets over rebuilds.
15. Unit/bloc tests use `flutter_test` + `bloc_test`; fakes over mocks by default (`mocktail` only when a fake is disproportionate). Widget tests use the screen's stateless widget with fake state. Goldens only when the user asks. See [testing.md](testing.md).
16. Rules 1–3, 5, 7, 8, 9, 11, 22, 23 are analyzer/lint/architecture-test enforced — `scripts/check.sh` (`dart format --set-exit-if-changed` → `flutter analyze --fatal-infos` → `flutter test`) must pass; don't hand-wave a violation as "will fix in review". Only 12 (partly), 13, 14, 18, 21 and 24 stay judgment calls. See [tooling.md](tooling.md) (ready-made `templates/architecture_test.dart`).
17. Input UX: a screen that collects input uses a **bottom sheet** for at most 2 data points, a **full screen** for more — unless the user specified otherwise. **Dialogs** are for messages and confirm/cancel choices only, never data entry.
18. If a task is ambiguous, the right scope is unclear, or you're several attempts deep retrying variations of the same fix — stop and ask the user. Don't expand scope, add speculative abstraction, or keep guessing to route around a blocker.
19. **File size: soft cap ~400 lines per `.dart` file, hard cap 600.** Past the soft cap, split by responsibility — one widget/section per file, private helpers in sibling files, same feature folder. Generated files (`*.g.dart`, `*.freezed.dart`) are excluded and never hand-edited or committed unless the project already commits them.
20. **Pre-commit exposure check — every commit, no exceptions.** Before `git commit`/`git push`, scan the staged diff and any new untracked files for: (a) internal/local paths (`/Users/…`, home dirs, internal hostnames/URLs, project or client folder names); (b) secrets (API keys, tokens, passwords, keystores/`key.properties`, `.env`, `google-services.json`/`GoogleService-Info.plist`, `firebase_options.dart` with real keys, signing certs/provisioning profiles, `local.properties`); (c) personal data (emails, phone numbers, real names, device/account IDs). If anything matches: **stop, list each item (`file:line`), warn the user, and commit only with their express approval for each item** — a blanket "commit it" does not cover them. Prefer redacting, or gitignoring + untracking, over approval. Once pushed it is public — removing it later needs a history rewrite + force-push.
21. **SOLID is a review gate.** Single responsibility (describe each class in one sentence without "and"), open/closed (extend via a new implementation or sealed case, never a repeated `switch`/`if` ladder on the same discriminator), Liskov (every implementation, fakes included, honours the interface's documented contract — no `UnimplementedError` in a concrete impl), interface segregation (small role-shaped interfaces, repository per aggregate, widgets take only what they use), dependency inversion (domain owns the interface, detail implements it, constructor-injected). See [principles.md](principles.md).
22. **Modularize by pub package once a seam is real.** Domain packages are pure Dart (no `flutter` in `pubspec.yaml`); the package graph is acyclic and inward (`app → ui/data → domain → core`); `ui` never depends on `data`; features never import another feature's `data`/`ui`; each package exposes one barrel and keeps the rest under `src/` — no `package:x/src/…` imports across packages; `app/` is wiring only. Small apps stay one package with layered folders. See [modularization.md](modularization.md).
23. **Isolate the volatile behind interfaces you own:** time (`Clock`, never `DateTime.now()` in logic), randomness/IDs, network/DB/files/prefs, platform plugins (permissions, connectivity, notifications…), logging/analytics/crash, feature flags. No plugin or SDK import in `domain` or `presentation`; adapters live in `data`/`platform`.
24. **Make illegal states unrepresentable; no primitive obsession.** Sealed unions over flag soups (`isLoading`+`error`+`data`), enums/sealed over magic strings, value objects (`extension type DeviceId`, `Money`, `Email`) validated at construction instead of raw `String`/`int` crossing layers, no `Map<String, dynamic>` outside DTOs/mappers, wire DTO ≠ domain entity ≠ UI model. Complexity limits (≤5 constructor deps, ~40-line functions, cyclomatic ≤10, ~80-line `build()`) trigger a split, not a lint suppression.
25. **Record structural decisions.** A new package, a state/DI/router choice, a dependency category, or any deliberate deviation from this steering gets a short ADR in `docs/specs/adr-NNN-title.md` and the user's approval before it lands.
