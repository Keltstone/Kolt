# Font sizes: one scale for every screen width

Goal: text size follows only the user's font scale and display size, never a width bucket.
Behaviour:
- `androidMain/res/values/dimens.xml` `font_size_*` = the standard scale (medium 14sp, medium_large 16sp, large 18sp, ...), same as `DefaultDimens.kt` (non-Android) and the former `values-sw400dp` set.
- No width-qualified font overrides: a <400dp-wide window (small phone, or "Display size: Larger" on a normal phone) used to get 1-4sp smaller text, i.e. text shrank when the user asked for bigger.
Edge: apps on <400dp windows see text 1-4sp larger than before; layouts must flex (see fit-column.md).
Where: `libs/compose-kmp/src/androidMain/res/values/dimens.xml` (+ `values-sw400dp/dimens.xml`, now identical for fonts).
Status: done (BizUp on Pixel 7a at 360dp wide: in-call + blocked numbers fit)
