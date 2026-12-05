package kolt.composekmp.components.core

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import kolt.composekmp.theme.Kolt

/**
 * Full-height column that never overlaps: at least as tall as the space it is given, so weighted
 * children ([FillerSpacer], [KoltFitHero]) share the leftover height; when the content is taller
 * (small phone, large display size or font scale, landscape) the weights get 0 and it scrolls.
 *
 * Use instead of `Column(Modifier.fillMaxSize())` + `weight` spacer, which squeezes the last
 * children and draws them over the ones above once the content no longer fits.
 * Apply system-bar insets outside it. Don't nest it inside another vertical scroller.
 */
@Composable
fun KoltFitColumn(
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier) {
        // Unbounded height under verticalScroll: Column then sizes weights against its min height.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .heightIn(min = maxHeight),
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
    }
}

/**
 * Weighted square slot for a hero avatar/illustration inside [KoltFitColumn]: takes the leftover
 * height, shows [content] at `min(maxSize, leftover)`, and nothing when that is below [minSize].
 */
@Composable
fun ColumnScope.KoltFitHero(
    maxSize: Dp,
    modifier: Modifier = Modifier,
    minSize: Dp = Kolt.layout.minTouchTarget,
    content: @Composable (size: Dp) -> Unit,
) {
    BoxWithConstraints(modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        val size = min(maxSize, min(maxWidth, maxHeight))
        if (size >= minSize) content(size)
    }
}
