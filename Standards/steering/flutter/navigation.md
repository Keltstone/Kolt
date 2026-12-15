# Navigation (go_router)

`go_router` with typed routes (`go_router_builder`). One `GoRouter` for the
whole app, created in `app/router.dart`. No `Navigator.push`/`Navigator.of`
imperative stacks outside dialogs/bottom sheets.

## Choose the structure by app shape

| App shape | Use |
|---|---|
| Linear/drill-down screens | flat `GoRoute`s, `context.push` for stack, `context.go` for replace |
| Bottom bar / tabs with preserved state | `StatefulShellRoute.indexedStack` |
| Auth-gated app | top-level `redirect` driven by an auth state `Listenable` (`refreshListenable`) |
| Modal flows | `showModalBottomSheet`/`showDialog` (see rule 17 in `AGENTS.md`) |

## Typed routes

```dart
@TypedGoRoute<DevicesRoute>(path: '/devices', routes: [TypedGoRoute<DeviceDetailRoute>(path: ':id')])
class DevicesRouteData extends GoRouteData {
  @override
  Widget build(BuildContext context, GoRouterState state) =>
      DevicesRoute(onOpenDetail: (id) => DeviceDetailRouteData(id).push(context));
}
```

Path/query params are parsed into typed fields; never pass domain objects
through `extra` (not deep-linkable, lost on restore).

## Rules

1. One navigation root. Features contribute route definitions; they don't
   create their own competing `Router`/`MaterialApp`.
2. Navigation is **callback-only** outside the Route widget: screens get
   `onOpenDetail: (DeviceId) -> void`, never a router or `BuildContext` to
   navigate with.
3. The Route widget resolves Bloc one-shot state into router calls (see
   [presentation.md](presentation.md)); Blocs never touch the router or
   `BuildContext`.
4. Deep links: declared in `GoRoute` paths + platform config (Android intent
   filters/App Links, iOS Associated Domains). Validate params; unknown or
   malformed links go to an `errorBuilder` / safe home, never crash.
5. Redirects are pure and fast (read state, return a path) — no I/O, no
   `await` network calls inside `redirect`.
6. Pop with a result via `context.pop(result)`; the caller's Route widget
   turns the result into an Event for its Bloc.
7. Android back is automatic with `go_router`; for intercepting back use
   `PopScope`, never `WillPopScope` (deprecated).
8. Restore only UI position (tab index, scroll) via `RestorationMixin` /
   shell state — never business data.
