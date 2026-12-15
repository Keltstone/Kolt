# Presentation: State / Event (Bloc, unidirectional)

`flutter_bloc`. `Bloc` when the screen has distinct events; `Cubit` for simple
state transitions. One Bloc/Cubit per screen. Never mix in `ChangeNotifier`,
`Provider`, `GetX`, `Riverpod` or `setState`-driven business state.

## Contract

State and Event live together in one `<screen>_contract.dart` per screen:

```dart
@immutable
class DevicesState extends Equatable {
  const DevicesState({
    this.devices = const [],
    this.isLoading = false,
    this.error,
    this.pendingNavigation,
  });

  final List<DeviceItem> devices;
  final bool isLoading;
  final String? error;
  final DeviceId? pendingNavigation; // one-shot: consumed then cleared

  DevicesState copyWith({/* … */}) => /* … */;

  @override
  List<Object?> get props => [devices, isLoading, error, pendingNavigation];
}

sealed class DevicesEvent { const DevicesEvent(); }
final class DevicesStarted extends DevicesEvent { const DevicesStarted(); }
final class DeviceSelected extends DevicesEvent { const DeviceSelected(this.id); final DeviceId id; }
final class DevicesRetried extends DevicesEvent { const DevicesRetried(); }
```

- `State` is the single source of truth for the UI: immutable, `Equatable`,
  `copyWith`. Prefer modelling things as state; one-shot effects
  (navigation, snackbar) are a nullable state field that the Route widget
  consumes in `BlocListener` and the Bloc clears with an explicit event
  (`NavigationHandled`) — never a second public `Stream`.
- `Event` is a `sealed class` of everything the user/system can do; past-tense
  names (`DeviceSelected`).
- Exhaustive `switch` over sealed types; no default branch that hides new cases.

## Bloc

```dart
class DevicesBloc extends Bloc<DevicesEvent, DevicesState> {
  DevicesBloc({required ObserveDevices observeDevices})
      : _observeDevices = observeDevices,
        super(const DevicesState()) {
    on<DevicesStarted>(_onStarted);
    on<DeviceSelected>(_onSelected);
  }
  final ObserveDevices _observeDevices;

  Future<void> _onStarted(DevicesStarted e, Emitter<DevicesState> emit) =>
      emit.forEach(_observeDevices(), onData: (d) => state.copyWith(devices: d, isLoading: false));
}
```

- Depends on UseCases (abstract or concrete class) — never a repository,
  `dio`, `SharedPreferences`, or `BuildContext`.
- Constructor is **cheap and side-effect-free** — no I/O, no subscriptions.
  Start work from an initial event dispatched by the Route.
- Use `emit.forEach`/`emit.onEach` for streams so cancellation is automatic;
  any manual `StreamSubscription`/`Timer` is cancelled in `close()`.
- Concurrency per event via `bloc_concurrency` transformers (`restartable()`
  for search, `droppable()` for submit) — choose deliberately, don't leave the
  default for events that can overlap.
- Never `emit` after `close`; never `await` then touch `BuildContext`.

## No logic in widgets

Widgets are dumb, passive, state-hoisted: layout and callbacks only. No
filtering, mapping, formatting decisions or business rules in `build` — those
belong in the Bloc or domain. Ephemeral widget-local UI state only
(`AnimationController`, `TextEditingController`, focus, scroll) may use
`StatefulWidget`/`setState`, and must be disposed.

## Wiring: Route owns the Bloc; screen is stateless

```dart
class DevicesRoute extends StatelessWidget {
  const DevicesRoute({super.key, required this.onOpenDetail});
  final void Function(DeviceId) onOpenDetail;

  @override
  Widget build(BuildContext context) {
    return BlocProvider(
      create: (_) => DevicesBloc(observeDevices: di<ObserveDevices>())..add(const DevicesStarted()),
      child: BlocConsumer<DevicesBloc, DevicesState>(
        listenWhen: (p, c) => c.pendingNavigation != null && p.pendingNavigation != c.pendingNavigation,
        listener: (context, s) {
          onOpenDetail(s.pendingNavigation!);
          context.read<DevicesBloc>().add(const NavigationHandled());
        },
        builder: (context, state) => DevicesScreen(
          state: state,
          onEvent: context.read<DevicesBloc>().add,
        ),
      ),
    );
  }
}
```

- The Route is the **only** place that touches `BlocProvider`, `BlocConsumer`,
  `context.read`, and the DI root. (`di<…>()` appears only in a Route's
  `create`, or the Route receives a factory — the composition root owns the
  graph.)
- The screen takes `state`, `onEvent`, and navigation callbacks only — never
  the Bloc, router or `BuildContext`-resolved services. It must render in a
  widget test/golden with fake data alone.
- Use `BlocSelector`/`buildWhen` on hot paths so unrelated parts don't rebuild.

## Collections and performance

- `const` widgets and constructors everywhere possible.
- Big lists: `ListView.builder`/`SliverList` with stable `ValueKey`s; never
  build all children eagerly.
- Streams faster than the UI can draw (logs, sensors): batch/throttle in the
  Bloc before emitting; cap retained items.
- Heavy work off the UI isolate (`Isolate.run`).

## Accessibility

- `Semantics`/`semanticLabel`/`tooltip` on every meaningful control/image;
  `ExcludeSemantics` on decorative ones.
- Touch targets ≥48×48 logical px; respect system text scale and bold text.

## Checklist for any new screen

- [ ] `<screen>_contract.dart` with State/Event
- [ ] Bloc/Cubit with cheap constructor; streams via `emit.forEach`
- [ ] Route owns `BlocProvider` + listener; screen stateless
- [ ] Widget test / golden with fake state
- [ ] Semantics, strings in ARB, tokens not literals
- [ ] Controllers/subscriptions disposed; no `BuildContext` use after `await`
