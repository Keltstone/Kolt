# Modularization (Dart pub workspace)

Modules are **pub packages**. A package boundary is the only boundary the
compiler/pub resolver enforces: a package cannot import what its `pubspec.yaml`
doesn't depend on. Use that — don't rely on folder discipline for anything
that matters.

## When to split

| Project size | Structure |
|---|---|
| Small (one team, ≤ ~3 features, no second consumer) | **One package**, layered folders per [architecture.md](architecture.md). Architecture test enforces the layer rules. |
| Anything larger, a second app/consumer, or a boundary that keeps being violated | **Pub workspace**: root `pubspec.yaml` with `workspace:` listing every package; each member has `resolution: workspace`. |

Start small; split along the seams already visible in the folders. Don't
pre-split speculatively (YAGNI), and don't let a one-package app grow past the
point where the architecture test is the only thing holding the layers up.

## Package taxonomy

```
app/                          thin shell: main, DI composition root, router assembly, flavors. Depends on everything; nothing depends on it.
packages/
  core/                       pure Dart: Failure, Result, Clock, logger interface, extensions. No Flutter. Depends on nothing.
  design_system/              Flutter: tokens, ThemeExtension, shared widgets, l10n base. Depends on core only if needed.
  platform/                   Flutter: adapters that wrap plugins behind core/domain interfaces (permissions, connectivity, storage).
  <feature>_domain/           PURE DART: entities, repository interfaces, UseCases. pubspec has NO flutter dependency.
  <feature>_data/             RepositoryImpl, DataSources, DTOs, mappers. Depends on <feature>_domain (+ core, + IO libs).
  <feature>_ui/               Screens, Blocs, routes. Depends on <feature>_domain, design_system, core. Never on *_data.
```

A feature may be collapsed into one `<feature>` package with
`lib/src/{domain,data,presentation}` while small; split into the three above
when the layer boundary needs compiler enforcement or a second consumer
appears. Domain is the first to be split out — it is the one that must stay
pure, and a pubspec with no `flutter` dependency makes that a compile error.

## Dependency rules (acyclic, inward)

```
app → <feature>_ui → <feature>_domain → core
app → <feature>_data → <feature>_domain → core
<feature>_ui → design_system → (core)
platform → core / <feature>_domain interfaces
```

1. **Acyclic.** No cycles, ever. A cycle means a missing abstraction — extract
   the shared interface into the lower package.
2. **Depend inward / on abstractions.** `_ui` and `_data` depend on `_domain`;
   `_domain` depends on nothing but `core`. `_ui` never depends on `_data`;
   `_data` never depends on `_ui`. Only `app/` sees both.
3. **Features don't depend on each other's `_data` or `_ui`.** Cross-feature
   needs go through (a) the other feature's `_domain` public interface wired in
   `app/` DI, (b) a shared type promoted to `core`, or (c) a router
   navigation — never a direct import of another feature's implementation.
4. **`app/` is wiring only.** No UseCases, screens, repositories or business
   logic. It builds the DI graph, assembles the `GoRouter` from each
   feature's route definitions, and selects the flavor.
5. **Platform plugins sit behind an interface** defined in `core` or the
   feature's `_domain` and implemented in `platform/` or `_data`. No plugin
   import in `_domain` or `_ui` (see [principles.md](principles.md#isolate-the-volatile)).

## Public API per package

- One barrel file `lib/<package>.dart` exports the **public API only**.
  Everything else lives under `lib/src/` and is never imported from another
  package (`package:x/src/...` is forbidden — lint `implementation_imports`).
- Export the minimum: interfaces, entities, route definitions, a DI
  registration function (`registerDevicesData(GetIt)`). Don't export
  implementations the consumer should only get via DI.
- Prefer Dart 3 class modifiers to express intent: `abstract interface class`
  for contracts, `sealed` for closed hierarchies, `final class` for
  implementations not meant to be extended, `base`/`final` to prevent
  accidental subclassing across packages.
- A package's `pubspec.yaml` declares only what it uses (`dependency_validator`
  / `dart pub deps` check it); `publish_to: none` for internal packages.

## Per-package contents

- Each package owns its own `test/` (mirror of `lib/src`), its own
  `analysis_options.yaml` that `include`s one shared root options file, and
  its own codegen (`build_runner`) config. Tests for a package run without
  starting the app (`dart test` for pure-Dart packages — domain tests are
  fast and Flutter-free).
- Shared lint config lives once at the repo root
  (`analysis_options_base.yaml`); packages include it — never copy-paste.
- Localization: a feature's strings live in the feature's own ARB (or a
  single l10n package for small apps); no feature reads another's.

## Composition

Each `_data`/`_ui` package exposes a registration function; `app/di.dart`
calls them in order. That is the only place `GetIt` appears (rule 9 in
`AGENTS.md`). Routes: each `_ui` package exports `List<RouteBase> get
<feature>Routes`; `app/router.dart` concatenates them — features never reach
into the router.

## Tooling

- `flutter pub get` once at the workspace root resolves everything.
- Run per-package: `dart test`/`flutter test` inside the package, plus a root
  `scripts/check.sh` that loops every package (or `melos run check`).
- Architecture test additionally asserts each package's pubspec dependency
  list against the allowed graph above (see [tooling.md](tooling.md)).

## Rules

1. Domain packages have no `flutter` dependency in `pubspec.yaml`.
2. Package graph is acyclic and follows the arrows above; verified in CI.
3. Cross-package imports use only the barrel; no `src/` imports.
4. No feature imports another feature's `_data`/`_ui`.
5. `app/` contains only wiring.
6. Don't split until a seam is real; don't stay single-package once the
   architecture test is the sole guard against violations.
