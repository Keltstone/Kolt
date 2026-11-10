package kolt.composekmp.components.core.text

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import kolt.composekmp.theme.Kolt
import kolt.composekmp.wrappers.UiText
import kolt.composekmp.wrappers.asAnnotatedString

@Composable
fun KoltText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Kolt.typography.m3.bodyMedium,
    color: Color = Kolt.colors.onMainSurface,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    selectable: Boolean = false,
    onTextLayout: (TextLayoutResult) -> Unit = {},
) {
    val textContent = @Composable {
        Text(
            text = text,
            modifier = modifier.offset(y = Kolt.flags.notoFontPadding),
            style = style,
            letterSpacing = letterSpacing,
            color = color,
            textDecoration = textDecoration,
            textAlign = textAlign,
            lineHeight = lineHeight,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            onTextLayout = onTextLayout
        )
    }
    if (selectable) {
        SelectionContainer { textContent() }
    } else {
        textContent()
    }
}

@Composable
fun KoltText(
    text: UiText,
    modifier: Modifier = Modifier,
    style: TextStyle = Kolt.typography.m3.bodyMedium,
    color: Color = Kolt.colors.onMainSurface,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    isHtml: Boolean = false,
    selectable: Boolean = false,
    onTextLayout: (TextLayoutResult) -> Unit = {},
) {
    val textContent = @Composable {
        Text(
            text = text.asAnnotatedString(isHtml),
            modifier = modifier.offset(y = Kolt.flags.notoFontPadding),
            style = style,
            letterSpacing = letterSpacing,
            color = color,
            textDecoration = textDecoration,
            textAlign = textAlign,
            lineHeight = lineHeight,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            onTextLayout = onTextLayout
        )
    }
    if (selectable) {
        SelectionContainer { textContent() }
    } else {
        textContent()
    }
}

@Composable
fun KoltText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = Kolt.typography.m3.bodyMedium,
    color: Color = Kolt.colors.onMainSurface,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    selectable: Boolean = false,
    onTextLayout: (TextLayoutResult) -> Unit = {},
) {
    val textContent = @Composable {
        Text(
            text = text,
            modifier = modifier.offset(y = Kolt.flags.notoFontPadding),
            style = style,
            letterSpacing = letterSpacing,
            color = color,
            textDecoration = textDecoration,
            textAlign = textAlign,
            lineHeight = lineHeight,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            onTextLayout = onTextLayout,
        )
    }
    if (selectable) {
        SelectionContainer { textContent() }
    } else {
        textContent()
    }
}
