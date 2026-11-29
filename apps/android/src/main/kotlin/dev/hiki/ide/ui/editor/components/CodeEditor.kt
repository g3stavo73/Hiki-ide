package dev.hiki.ide.ui.editor.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hiki.ide.editor.Language
import dev.hiki.ide.editor.SyntaxColors
import dev.hiki.ide.editor.SyntaxHighlightTransformation
import dev.hiki.ide.ui.theme.HikiTheme
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Monospace code area with syntax colours and a line-number gutter.
 *
 * The gutter is measured with the same [TextStyle] and width as the text field, so wrapped lines
 * keep their numbers aligned with the logical line they start.
 */
@Composable
fun CodeEditor(
    text: String,
    language: Language,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val syntaxColors = remember(scheme) {
        SyntaxColors(
            keyword = scheme.primary,
            string = scheme.tertiary,
            comment = scheme.onSurfaceVariant.copy(alpha = 0.75f),
            number = scheme.secondary,
        )
    }
    val transformation = remember(language, syntaxColors) {
        SyntaxHighlightTransformation(language, syntaxColors)
    }
    val textStyle = MaterialTheme.typography.bodyMedium.copy(
        fontFamily = FontFamily.Monospace,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        color = scheme.onSurface,
    )
    val gutterStyle = textStyle.copy(color = scheme.onSurfaceVariant.copy(alpha = 0.6f))
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val lineHeightPx = with(density) { textStyle.lineHeight.toPx() }
    val lineCount = text.count { it == '\n' } + 1
    val gutterWidth = with(density) { (lineCount.toString().length * 8 + 14).dp }
    val gutterWidthPx = with(density) { gutterWidth.roundToPx() }
    val textPadding = with(density) { CODE_PADDING.roundToPx() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val textWidthPx = max(1, constraints.maxWidth - gutterWidthPx - textPadding * 2)
        val layout = remember(text, textWidthPx, textStyle) {
            measurer.measure(
                text = AnnotatedString(text),
                style = textStyle,
                constraints = Constraints(maxWidth = textWidthPx),
                softWrap = true,
                maxLines = Int.MAX_VALUE,
            )
        }
        val contentHeight = with(density) { max(layout.size.height, lineHeightPx.roundToInt()).toDp() }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
        ) {
            Canvas(
                modifier = Modifier
                    .width(gutterWidth)
                    .height(contentHeight),
            ) {
                var visualLine = 0
                for (index in 0 until layout.lineCount) {
                    val start = layout.getLineStart(index)
                    val startsLogicalLine = index == 0 || (start > 0 && text[start - 1] == '\n')
                    if (!startsLogicalLine) {
                        continue
                    }
                    visualLine += 1
                    val label = measurer.measure(
                        text = AnnotatedString(visualLine.toString()),
                        style = gutterStyle,
                    )
                    drawText(
                        textLayoutResult = label,
                        topLeft = Offset(
                            x = size.width - label.size.width - 6.dp.toPx(),
                            y = layout.getLineTop(index),
                        ),
                    )
                }
            }
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = CODE_PADDING),
                textStyle = textStyle,
                cursorBrush = SolidColor(scheme.primary),
                visualTransformation = transformation,
                readOnly = readOnly,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                ),
                maxLines = Int.MAX_VALUE,
                minLines = 1,
            )
        }
    }
}

private val CODE_PADDING = 8.dp

@Preview(showBackground = true, heightDp = 240)
@Composable
private fun CodeEditorPreview() {
    HikiTheme(dynamicColor = false) {
        CodeEditor(
            text = """
                package demo

                // Greets the world
                fun main() {
                    val greeting = "Hello from Hiki IDE"
                    println(greeting)
                }
            """.trimIndent(),
            language = Language.Kotlin,
            onTextChange = {},
        )
    }
}
