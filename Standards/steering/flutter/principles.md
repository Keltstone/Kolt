# Design Principles — SOLID and friends (mandatory)

These are review gates, not suggestions. A change that violates one is not
done. Each principle below has the Flutter-specific shape and a concrete test
you can apply.

## SOLID

### S — Single Responsibility: one reason to change
| Unit | Its one job | Smell |
|---|---|---|
| Widget | Lay out given state, raise callbacks | filtering/mapping/formatting/business rule in `build` |
| Bloc/Cubit | Turn events into states via UseCases | calls `dio`, touches `BuildContext`, formats strings |
| UseCase | One business action (`call`) | two public methods, or orchestrates UI concerns |
| Repository(Impl) | Coordinate data sources for one aggregate | does mapping rules inline, caches *and* retries *and* parses |
| DataSource | Talk to exactly one originator | wraps two plugins |
| Mapper | Convert one shape to another | does I/O |

Test: describe the class in one sentence without "and". Two reasons to change
(a UI redesign *and* an API change both force edits) = split.

### O — Open/Closed: extend by adding, not editing
- Closed variation → `sealed class` + exhaustive `switch`; adding a case makes
  the compiler list every place to update.
- Open variation (strategies, providers, payment methods, exporters) → an
  interface plus a new implementation registered in DI; no `if (type == …)`
  ladders or `switch` on a string/enum spread across files.
- Same `switch` on the same discriminator in 3+ places = polymorphism missing.

### L — Liskov Substitution: implementations honour the contract
- Every implementation (real, fake, in-memory, cached) returns the same
  `Failure` types, nullability, ordering and stream semantics (completes,
  errors, cancels) the interface documents. Document those on the interface.
- No `throw UnimplementedError()`/`UnsupportedError` in a concrete
  implementation of a domain interface; if a method can't be supported the
  interface is too wide (→ I).
- Don't strengthen preconditions or weaken guarantees in a subtype. Fakes in
  tests obey the same contract, or they prove nothing.
- Prefer composition over inheritance; `extends` only for `State`
  hierarchies, `Equatable`-style bases and framework classes.

### I — Interface Segregation: small, role-shaped contracts
- Repository per aggregate/role, not one `AppRepository`. Split read/write
  (`DeviceReader`, `DeviceWriter`) when consumers differ.
- A UseCase/Bloc depends on the narrowest interface that covers its needs.
- Widgets take only the values and callbacks they use — not the whole
  `State` or `Bloc` (use a view-data class or `BlocSelector`).
- An interface where an implementer leaves methods empty is too fat.

### D — Dependency Inversion: depend on abstractions you own
- High-level policy (domain) owns the interface; low-level detail (data,
  platform) implements it. Source dependency points *against* data flow.
- Use `abstract interface class` for contracts; inject through constructors;
  compose in one root ([architecture.md](architecture.md#dependency-injection)).
- Never `new`/construct a collaborator, call a static, or look up `GetIt`
  inside business code. Statics/singletons are not injectable → not allowed.

## Isolate the volatile

Anything that changes or is non-deterministic sits behind an interface in
`core`/domain, implemented outside:

| Volatile thing | Abstraction |
|---|---|
| Time | `Clock` (`package:clock` or own) — never `DateTime.now()` in logic |
| Randomness / IDs | `IdGenerator`, `Random` injected |
| Network, DB, files, prefs | DataSource over `dio`/`drift`/`shared_preferences` |
| Platform plugins (permissions, connectivity, camera, notifications) | `*Service` interface in `core`/domain, adapter in `platform/` |
| Logging / analytics / crash | `Logger`, `Analytics` interfaces; no direct SDK calls in features |
| Feature flags / remote config | `FeatureFlags` interface |

## Other mandates

- **Separation of concerns / high cohesion, low coupling.** A folder/package
  has one theme; its public API is small; its internals are private.
- **YAGNI & KISS.** No interface with one implementation *unless* it is a
  layer boundary (Repository, DataSource, platform service) or enables a
  fake in tests. No generic frameworks, base classes or config for needs that
  don't exist yet.
- **DRY — rule of three** (two if error-prone). Duplicate twice, extract on the
  third. Never extract speculatively; never leave the extraction unused.
- **Composition over inheritance.** Mixins/helpers/collaborators, not deep
  class trees. No `BaseBloc`/`BaseScreen` god-base; one shallow, justified base
  at most.
- **Law of Demeter.** Talk to direct collaborators only: no
  `a.b.c.d.doThing()` chains reaching through objects. Pass what's needed.
- **Tell, don't ask.** Put behaviour next to the data it uses (entity
  methods, value objects), not in external `if`s that interrogate fields.
- **Command–query separation.** A method either changes state (returns
  `void`/`Result`) or returns data; not both silently.
- **Make illegal states unrepresentable.** Sealed unions
  (`Loading | Content | Failure`) over `isLoading + error + data` flag soups;
  `enum`/sealed over magic strings and ints; non-nullable by default.
- **Value objects over primitives.** `extension type DeviceId(String value)`,
  `Money`, `Email` — validated at construction; no raw `String id` crossing
  layers; no `Map<String, dynamic>` outside DTOs/mappers.
- **Immutability & purity.** Domain functions are pure where possible;
  entities/State are immutable; side effects live in DataSources and Blocs.
- **Single source of truth.** Each piece of data has one owner (repository or
  Bloc state). UI derives, never duplicates. Caches are an implementation
  detail of the repository, invisible above it.
- **Fail fast, handle errors once.** Validate at trust boundaries (DTO parse,
  user input, deep-link params). Map exceptions to `Failure` at the
  DataSource; the Bloc turns `Failure` into user-facing state; nobody swallows
  an error with an empty `catch`. No `catch (e)` without a type unless
  rethrown/mapped.
- **Explicit over implicit.** Named parameters for >2 args, no boolean
  "flag" parameters that switch behaviour (split the method or use an enum),
  no stringly-typed APIs, no hidden global state.
- **Boundaries own translation.** Wire shape (DTO) ≠ domain entity ≠ UI model.
  Map at each boundary; never pass a DTO into a widget or an entity into JSON.

## Size & complexity limits (judgment-checked; lint where available)

| Thing | Soft limit | Over it → |
|---|---|---|
| Constructor dependencies | 5 | class has >1 responsibility; split |
| Function/method length | ~40 lines | extract |
| Cyclomatic complexity | ≤ 10 | extract / polymorphism |
| `build()` method | ~80 lines | extract `StatelessWidget`s |
| Parameters | ≤ 4 positional; use named/params object beyond | group into a value object |
| Nesting depth | ≤ 3 | early return / extract |
| File | 400 (hard 600) lines | split by responsibility |

## Decision records

Any decision that shapes structure (new package, new dependency category,
state/DI/router choice, a deliberate rule deviation) gets a short ADR in
`docs/specs/adr-NNN-title.md`: context, decision, consequences. A deviation
from this steering is allowed only with an ADR and the user's approval.

## Review checklist (run mentally before finishing a change)

- [ ] Each new class: one-sentence responsibility, no "and"
- [ ] Depends on interfaces it needs, injected, no statics/`GetIt`/`DateTime.now()`
- [ ] No new `switch`/`if` ladder duplicating an existing discriminator
- [ ] Implementations obey their interface's documented contract
- [ ] No fat interface, no unused methods
- [ ] Illegal states unrepresentable; value objects not primitives
- [ ] Errors mapped once at the boundary, none swallowed
- [ ] Within size/complexity limits; no god class/widget
