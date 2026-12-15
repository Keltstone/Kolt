# Testing

`flutter_test` (+ `test` for pure-Dart packages) and `bloc_test`. Run with
`flutter test`.

## Where tests live

`test/` mirrors `lib/` one-to-one:

```
test/features/devices/domain/       UseCases (pure Dart, fake repositories)
test/features/devices/data/         DataSources: error mapping, DTO mappers; RepositoryImpls
test/features/devices/presentation/ Blocs (bloc_test) + screen widget tests
integration_test/                   whole-journey smoke only
```

Domain and Bloc tests need no widget binding, no real network/disk.

## Domain: fakes over mocks

Hand-written fakes implementing the repository interface; no mocking library
by default.

```dart
class FakeDeviceRepository implements DeviceRepository {
  final controller = StreamController<List<Device>>();
  @override Stream<List<Device>> watch() => controller.stream;
}

test('emits devices', () {
  final repo = FakeDeviceRepository();
  expectLater(ObserveDevices(repo)(), emits([Device.sample]));
  repo.controller.add([Device.sample]);
});
```

`mocktail` only when a fake would be disproportionate (large interface, one
call verified). No codegen mocking (`mockito` + build_runner) by default.

## Data: inject the originator

Test a DataSource's error mapping by injecting a fake/stubbed originator
(`dio` with a custom `HttpClientAdapter`, in-memory `drift` db, fake
`SharedPreferences.setMockInitialValues`). Assert the `Failure` produced per
mapped exception. Never hit the real network in unit tests.

## Bloc: drive Events, assert States

```dart
blocTest<DevicesBloc, DevicesState>(
  'loads devices on start',
  build: () => DevicesBloc(observeDevices: ObserveDevices(FakeDeviceRepository.with([Device.sample]))),
  act: (b) => b.add(const DevicesStarted()),
  expect: () => [DevicesState(devices: [DeviceItem.sample])],
);
```

- Inject fakes via constructor; no global state or `GetIt` in tests.
- Time: `fakeAsync`/inject a clock; never `Future.delayed`-based waits.
- Cancellation: assert the fake's stream has no listener after `bloc.close()`.

## Widget tests

Test the **stateless screen** with fake `state` and a recording `onEvent`;
find by `Semantics`/`Key`/text (accessibility labels double as a11y checks).
Wrap in the app theme + `AppLocalizations` delegates. Verify at large text
scale (`tester.platformDispatcher.textScaleFactorTestValue`) for any new
screen.

## Golden tests

Opt-in only: when the user asks. Use `matchesGoldenFile` on the stateless
screen with fixed fonts/size/theme; goldens are generated on one platform
(CI) to avoid cross-OS pixel diffs. Never set up unprompted.

## Integration tests (optional)

`integration_test` for main-journey smoke on a device/emulator only.

## Rules

1. Domain/Bloc tests in `test/` mirroring `lib/`; `bloc_test` for Blocs.
2. Fakes over mocks; no real network/disk/platform channel in unit tests.
3. Every new UseCase and Bloc event path gets a test; DataSource error
   mapping gets a test per mapped exception.
4. No `sleep`/real-time waits; inject clocks or use `fakeAsync`.
5. Tests run in parallel across files — no shared mutable globals.
