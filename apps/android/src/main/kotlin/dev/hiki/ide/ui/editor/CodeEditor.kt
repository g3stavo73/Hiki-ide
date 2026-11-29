package dev.hiki.ide.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hiki.ide.ui.EditorTab
import dev.hiki.ide.ui.cursorPosition

private val CodeLineHeight = 22.sp

/** Editable code surface with a synchronized line-number gutter and syntax colors. */
@Composable
fun CodeEditor(
    tab: EditorTab,
    onContentChange: (String) -> Unit,
    onCursorChange: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var value by remember(tab.id) { mutableStateOf(TextFieldValue(tab.content)) }
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    val codeStyle = MaterialTheme.typography.bodyMedium.copy(
        fontFamily = FontFamily.Monospace,
        fontSize = 13.sp,
        lineHeight = CodeLineHeight,
        letterSpacing = 0.sp,
    )
    val palette = syntaxPalette()
    val transformation = remember(tab.language, palette) {
        SyntaxHighlightTransformation(tab.language, palette)
    }
    val lineCount = tab.content.count { it == '\n' } + 1
    val maxLineLength = tab.content.lineSequence().maxOfOrNull { it.length } ?: 1
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val contentWidth = remember(maxLineLength, codeStyle, density) {
        val measured = measurer.measure(
            text = AnnotatedString("M".repeat(maxLineLength.coerceAtLeast(1))),
            style = codeStyle,
        )
        with(density) { measured.size.width.toDp() + 56.dp }
    }

    LaunchedEffect(tab.id) {
        val (line, column) = cursorPosition(tab.content, value.selection.start)
        onCursorChange(line, column)
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(verticalScroll),
    ) {
        Column(
            modifier = Modifier.padding(start = 12.dp, end = 10.dp, top = 16.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.End,
        ) {
            repeat(lineCount) { index ->
                Text(
                    text = "${index + 1}",
                    style = codeStyle.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f),
                        textAlign = TextAlign.End,
                    ),
                )
            }
        }
        Box(modifier = Modifier.horizontalScroll(horizontalScroll)) {
            BasicTextField(
                value = value,
                onValueChange = { next ->
                    value = next
                    onContentChange(next.text)
                    val (line, column) = cursorPosition(next.text, next.selection.start)
                    onCursorChange(line, column)
                },
                modifier = Modifier
                    .width(contentWidth)
                    .padding(top = 16.dp, bottom = 24.dp),
                textStyle = codeStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                visualTransformation = transformation,
            )
        }
    }
}

@Composable
private fun syntaxPalette(): SyntaxPalette {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (dark) {
        SyntaxPalette(
            keyword = Color(0xFFC4A7FF),
            string = Color(0xFF9CE5B0),
            comment = Color(0xFF8E879E),
            number = Color(0xFFFFC978),
            annotation = Color(0xFF7CC7FF),
            type = Color(0xFF8FD3FF),
            function = Color(0xFFF2C879),
            heading = Color(0xFFC4A7FF),
            link = Color(0xFF7CC7FF),
        )
    } else {
        SyntaxPalette(
            keyword = Color(0xFF5B2BD6),
            string = Color(0xFF0F7B4D),
            comment = Color(0xFF7A7488),
            number = Color(0xFF9A5B00),
            annotation = Color(0xFF0061A4),
            type = Color(0xFF00639B),
            function = Color(0xFF8A4B00),
            heading = Color(0xFF5B2BD6),
            link = Color(0xFF0061A4),
        )
    }
}
