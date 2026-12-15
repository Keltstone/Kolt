# Theme / Design System

A dedicated `design_system/` folder (or `packages/design_system`) owns every
visual constant and shared widget. Everything else references it.

## Shape

```
design_system/
  tokens/      app_colors.dart  app_spacing.dart  app_radius.dart  app_typography.dart
  components/  reusable stateless widgets (AppButton, AppTextField, AppDivider …)
  theme.dart   ThemeData (light/dark, Material 3) + ThemeExtension<AppTokens>
l10n/          app_en.arb, app_<locale>.arb  (flutter gen-l10n)
assets/        images/, fonts/ — declared in pubspec.yaml
```

Expose tokens through `ThemeExtension`:

```dart
@immutable
class AppTokens extends ThemeExtension<AppTokens> {
  const AppTokens({required this.spacing, required this.divider /* … */});
  final AppSpacing spacing;
  final Color divider;
  @override AppTokens copyWith({/* … */}) => /* … */;
  @override AppTokens lerp(AppTokens? o, double t) => /* … */;
}
extension TokensX on BuildContext {
  AppTokens get tokens => Theme.of(this).extension<AppTokens>()!;
}
// usage: context.tokens.spacing.md
```

## Rules

1. **No hardcoded colors, dimensions, text styles or user-facing strings**
   outside `design_system/` and `l10n/`. Use `Theme.of(context).colorScheme` /
   `textTheme` or the token extension; spacing/radius from tokens — not
   `Color(0xFF…)`, `EdgeInsets.all(12)`, or `TextStyle(fontSize: 14)`.
2. Material 3 (`useMaterial3: true`), `ColorScheme.fromSeed` or an explicit
   `ColorScheme` per brightness. Never branch on `Brightness` to pick RGB in
   a widget — define light and dark schemes once.
3. Strings live in ARB files and are read via generated `AppLocalizations`
   (`context.l10n.xxx`); use ICU plurals/placeholders, never string
   concatenation. No literals in widgets for user-visible text.
4. Support dark mode, text scaling, bold text, and reduced motion
   (`MediaQuery.disableAnimationsOf`). Don't clamp text scale without reason.
5. Fonts and images are declared in `pubspec.yaml`; reference assets through
   generated constants (`flutter_gen`) or one `Assets` class, not scattered
   string paths.
6. Shared components are small, stateless, take only values + callbacks, and
   are covered by a widget test/golden with fake data.
7. Icons: Material Symbols (`Icons.*`) or a single icon set, always with a
   `semanticLabel`/`tooltip` when interactive.
8. Platform look: Material by default; use `.adaptive` constructors
   (`Switch.adaptive`, `CircularProgressIndicator.adaptive`) where native feel
   matters — don't fork per-platform widget trees without a stated reason.
