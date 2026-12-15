# UI Layout & Components

Mandatory defaults for every screen, unless the user's request says otherwise:

- **Edge-to-edge.** Content draws behind the system bars (Android 15+
  enforces it; call `SystemChrome.setEnabledSystemUIMode(SystemUiMode.edgeToEdge)`
  for older). Never a letterboxed or opaque-bar-bounded window.
- **Insets, always.** Edge-to-edge is not an excuse to clip: use `SafeArea`
  or `MediaQuery.paddingOf`/`viewPaddingOf`/`viewInsetsOf` (keyboard). Scroll
  views pad via their `padding` (`ListView(padding: …)`) so content scrolls
  under the bars but its last item stays reachable. `Scaffold` body handles
  the keyboard (`resizeToAvoidBottomInset`) — don't hand-roll it.
- **App bar only when needed.** No title/actions → no `AppBar`. When one is
  needed use the design-system app bar (a plain M3 `AppBar` wrapper) with the
  standard back button and plain action buttons. No collapsing/large/custom
  variant and no non-standard nav control (hamburger, custom glyph) unless the
  user explicitly asks.
- **Design-system widgets only.** Buttons, text fields, dropdowns, switches,
  dividers, sheets come from `design_system/components` and follow its tokens.
  Raw Material widgets (`ElevatedButton`, `TextField`, …) only where the
  design system has no equivalent, and then wrap them in the design system
  rather than styling inline. Check `design_system/` before reaching for
  Material.
- **Hairline dividers.** Separate rows/sections with the design-system
  divider (1 logical px, `tokens.divider` color) — not thick lines, not a raw
  `Divider` with ad-hoc color. Cell/card borders use the same color at 1 px.
- **Adaptive layout.** Use `LayoutBuilder`/`MediaQuery.sizeOf` breakpoints
  (compact < 600, medium 600–839, expanded ≥ 840 dp); content max-width on
  large screens; never hard-code device sizes. Prefer `Expanded`/`Flexible`/
  `Wrap` over fixed widths so large text scale doesn't overflow.
- **Sizes the user states** (dp) are for Pixel-class density — adapt for other
  screens via tokens, don't copy literally.
- **Keys and `const`.** `const` constructors wherever possible; stable
  `ValueKey`s for list items; no `Widget _buildX()` helper methods — extract
  a small `StatelessWidget` instead.
