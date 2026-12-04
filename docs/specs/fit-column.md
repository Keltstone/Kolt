# Fit column + fit hero (no overlap on short screens)

Goal: full-height screens never overlap on short windows (small phones, "Display size: Larger", big font scale, landscape); they flex, then scroll.
Behaviour:
- `KoltFitColumn`: a Column at least as tall as its viewport. Weighted children (`FillerSpacer`, `KoltFitHero`) share the leftover height; when content is taller than the viewport, weights get 0 and the column scrolls. Replaces "fillMaxSize Column + weight spacer", which overflows into its siblings once content exceeds the height.
- `ColumnScope.KoltFitHero(maxSize, minSize)`: weighted square slot for an avatar/illustration: size = min(maxSize, leftover height); hidden below `minSize`. Content receives the chosen size.
Contracts:
- `fun KoltFitColumn(modifier = Modifier, scrollState = rememberScrollState(), horizontalAlignment = Start, content: @Composable ColumnScope.() -> Unit)`.
- `fun ColumnScope.KoltFitHero(maxSize: Dp, minSize: Dp = Kolt.layout.minTouchTarget, modifier = Modifier, content: @Composable (Dp) -> Unit)`.
Edge:
- Works because Column sizes weights against its min height when max height is unbounded (verticalScroll): `heightIn(min = viewport)` keeps weights meaningful.
- Don't nest inside another vertical scroller (unbounded viewport -> no fill, plain scroll).
- Insets: caller applies system-bar padding outside (the column only sees the space it is given).
Where: `libs/compose-kmp/src/commonMain/kotlin/kolt/composekmp/components/core/KoltFitColumn.kt`.
Status: done (compiled via BizUp includeBuild; not device-tested)
