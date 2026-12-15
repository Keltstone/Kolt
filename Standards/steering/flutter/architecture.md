# Clean Architecture — Flutter

## Layers

```
Presentation (widgets, Bloc/Cubit)
        │  depends on
        ▼
   Domain (UseCases, entities, repository interfaces, Failure — pure Dart)
        ▲  implements
        │
     Data
        ├── RepositoryImpl   (implements the Domain interface; depends on DataSource(s) only)
        └── DataSource       (the only classes allowed to touch dio/drift/sqflite/shared_preferences/platform channels)
```

Dependency direction is one-way: `presentation` and `data` depend on `domain`.
`domain` is pure Dart — no `package:flutter`, `dart:ui`, `dio`, `drift` — so it
is testable with plain `dart test`, no widget binding.

**The call chain is strict and every link is mandatory — no skipping a layer,
and no layer depends on another instance of its own layer:**
`Bloc → UseCase → Repository (abstract) → RepositoryImpl → DataSource →
originator (dio / drift / shared_preferences / MethodChannel)`.

- A `UseCase` may depend on any number of `Repository` interfaces — never on
  another `UseCase`.
- A `RepositoryImpl` may depend on its own `DataSource`(s) — never on another
  `Repository`, and never on `dio`, `drift` or `SharedPreferences` directly.
- A `DataSource` wraps exactly one originator — never another `DataSource`.

Cross-repository orchestration happens one level up, in a `UseCase` that takes
both repositories as constructor params, so every `UseCase` is testable with
N small fakes — see [testing.md](testing.md).

A project with one thin integration may collapse `Repository`+`DataSource`
into one interface-fronted class, but the `Bloc → UseCase → interface`
boundary stays. Don't invent layers for pass-through logic you don't have.

## Project layout

Feature-first, layers inside each feature. Start as one package with folders;
split into pub-workspace packages per [modularization.md](modularization.md)
when a boundary needs compiler enforcement or a second consumer appears. Apply
[principles.md](principles.md) (SOLID etc.) to every class you add here.

```
lib/
  main.dart                     entry; calls bootstrap, runApp
  app/                          App widget, router, DI composition root, flavors — wiring only
  core/                         cross-feature pure utilities: Failure, Result, extensions, logger
  design_system/                tokens, ThemeExtension, shared widgets, l10n (see theming.md)
  features/
    devices/
      domain/                   entities, repository interface, usecases/
      data/                     repository_impl, datasources/, dto/ + mappers
      presentation/
        list/                   list_contract.dart, list_bloc.dart, list_route.dart, list_screen.dart
        detail/                 …
test/                           mirrors lib/ exactly
```

- `app/` contains only wiring: entry, router, DI, flavor config. No screens,
  UseCases or repositories.
- Features never import another feature's `data` or `presentation`. Shared
  domain types a second feature needs move to `core/` (or a shared domain
  package); cross-feature navigation goes through the router, not imports.
- Import with `package:` paths, never relative `../../` across layers.
  Relative imports only within the same folder.

## UseCase shape

One public action per `UseCase`, invoked as a function via `call`:

```dart
class ObserveDevices {
  const ObserveDevices(this._repository);
  final DeviceRepository _repository;

  Stream<List<Device>> call() => _repository.watch();
}
```

- Name by verb; suffix `UseCase` only if the project already does.
- No Flutter types, no `BuildContext`. Return `Future`/`Stream`; the Bloc owns
  subscription lifetime.

## Data layer: Repository → DataSource → originator

- `DataSource` catches platform/library exceptions (`DioException`,
  `SocketException`, `DatabaseException`, `PlatformException`) and rethrows or
  returns a domain `Failure` at its boundary. Nothing above it catches a raw
  library exception.
- Error style: `Result<T>` (sealed `Success`/`Err`) or throwing `Failure`
  subclasses — pick one per project and use it everywhere; don't mix.
- DTOs stay in `data/`; mappers convert to domain entities. Entities never
  carry `fromJson`/`toJson` for a wire format.
- Streams from an originator clean up on cancel (`onCancel`/`StreamController`
  closed, platform listener removed).

## Dependency injection

Constructor injection of abstract types, composed once in `app/di.dart`.
`get_it` (optionally with `injectable`) is allowed **only** as the composition
root's registry; the registered graph is the only place `GetIt` appears.
Everything else receives its dependencies as constructor parameters, so tests
pass fakes. No `static final instance` singletons outside the root.

## Immutability & models

`@immutable`, `final` fields, `const` constructors. Entities/State use
`Equatable` (or `freezed` where the project already adopted it — don't mix
both in one project). Dart 3 `sealed class` + `switch` expressions for closed
hierarchies (events, failures, UI states) so the analyzer enforces
exhaustiveness.

## Concurrency

Heavy CPU work (large JSON parse, image processing) goes to `Isolate.run` /
`compute`, never on the UI isolate. Async APIs are cancellation-aware: stop
work when the consumer unsubscribes (`StreamSubscription.cancel`, `dio`
`CancelToken`).

## Build-time config

No secrets or environment values in source. Use `--dart-define-from-file`
(git-ignored per-env JSON) read via `String.fromEnvironment` behind a single
`AppConfig` class in `app/`, or flavors. `firebase_options.dart` with real
keys follows rule 20 in `AGENTS.md`.

## Reuse over duplication

Extract once real duplication shows up (rule of three — two if error-prone):
a Bloc mixin, a widget, a design-system component, a domain function. Prefer
composition over inheritance. Don't leave an extracted helper unused.

## File size — split by responsibility

Soft cap ~400 lines, hard cap 600 per `.dart` file. Past the soft cap, split
before adding more: one widget or screen section per file, private helpers in
a sibling file, same folder. Size-driven and separate from the duplication
rule. Generated files excluded.

## Rules

1. Layer rules above are enforced by the architecture test in
   [tooling.md](tooling.md) — fix violations, don't suppress.
2. `domain` has zero Flutter/IO-library imports.
3. No same-layer dependencies (UseCase→UseCase, Repo→Repo, DataSource→DataSource).
4. Errors cross layers as `Failure`, never raw library exceptions.
5. Every stream/subscription is cancellable and cleans up its originator.
