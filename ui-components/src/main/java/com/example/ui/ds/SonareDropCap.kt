package com.example.ui.ds

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.graphics.Color

/**
 * Drop-cap helper for reading text (Sonare tokens v1, 7 Dec 2026).
 *
 * This is a raised initial, not a multi-line drop cap: the first letter is set in Instrument Serif at
 * [DROP_CAP_SCALE] times the body size, in the accent text colour, and stays on the first line. A true
 * wrapped drop cap needs custom layout and was left out on purpose: it cannot be verified without a
 * device. Screen readers read the text unchanged (the initial is a span, not a separate node).
 */
const val DROP_CAP_SCALE = 2.1f

/** Index of the first letter or digit of [text] (skipping opening quotes and dashes), or -1. */
fun dropCapIndex(text: String): Int = text.indexOfFirst { it.isLetterOrDigit() }

/**
 * [text] with the first letter styled as an initial: [dropCapStyle] is applied to that one character only.
 * Returns the plain text when it has no letter or digit.
 */
fun sonareDropCapText(text: String, dropCapStyle: SpanStyle): AnnotatedString {
    val at = dropCapIndex(text)
    if (at < 0) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text.substring(0, at))
        withStyle(dropCapStyle) { append(text[at]) }
        append(text.substring(at + 1))
    }
}

/**
 * Reading paragraph with a raised initial. [style] should be one of the `SonareType.reading*` roles; the
 * initial is [DROP_CAP_SCALE] times its size, in Instrument Serif Regular (never bold), in [initialColor].
 */
@Composable
fun SonareDropCapText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = SonareType.readingMd,
    color: Color = SonareColor.TextPrimary,
    initialColor: Color = SonareColor.AccentText
) {
    val annotated = remember(text, style.fontSize, initialColor) {
        sonareDropCapText(
            text,
            SpanStyle(
                fontFamily = InstrumentSerifFamily,
                fontWeight = FontWeight.Normal,
                fontStyle = FontStyle.Normal,
                fontSize = style.fontSize * DROP_CAP_SCALE,
                color = initialColor
            )
        )
    }
    Text(text = annotated, style = style, color = color, modifier = modifier)
}
