package dev.hiki.ide.editor

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import java.util.concurrent.ConcurrentHashMap

enum class TokenKind { Comment, String, Keyword, Number }

data class Token(val start: Int, val end: Int, val kind: TokenKind)

/** Splits source code into the spans worth colouring. */
object SyntaxTokenizer {

    private val cache = ConcurrentHashMap<Language, Regex>()

    fun tokenize(code: String, language: Language): List<Token> {
        if (code.isEmpty()) {
            return emptyList()
        }
        val pattern = cache.getOrPut(language) { patternFor(language) }
        if (pattern.pattern.isEmpty()) {
            return emptyList()
        }
        return pattern.findAll(code).mapNotNull { match ->
            val kind = when {
                match.groupOrNull("comment") != null -> TokenKind.Comment
                match.groupOrNull("string") != null -> TokenKind.String
                match.groupOrNull("number") != null -> TokenKind.Number
                match.groupOrNull("word") != null ->
                    if (match.value in language.keywords) TokenKind.Keyword else return@mapNotNull null
                else -> return@mapNotNull null
            }
            Token(match.range.first, match.range.last + 1, kind)
        }.toList()
    }

    private fun MatchResult.groupOrNull(name: String): MatchGroup? =
        try {
            groups[name]
        } catch (_: IllegalArgumentException) {
            null
        }

    private fun patternFor(language: Language): Regex {
        val alternatives = mutableListOf<String>()

        val comments = buildList {
            language.lineComment?.let { add("${Regex.escape(it)}[^\\n]*") }
            language.blockComment?.let { (open, close) ->
                add("${Regex.escape(open)}[\\s\\S]*?${Regex.escape(close)}")
            }
        }
        if (comments.isNotEmpty()) {
            alternatives += "(?<comment>${comments.joinToString("|")})"
        }

        val strings = buildList {
            add("\"(?:\\\\.|[^\"\\\\])*\"")
            if (language.singleQuotedStrings) {
                add("'(?:\\\\.|[^'\\\\])*'")
            }
            if (language.backtickStrings) {
                add("`(?:\\\\.|[^`\\\\])*`")
            }
        }
        alternatives += "(?<string>${strings.joinToString("|")})"
        alternatives += "(?<number>(?<![\\w.])\\d+(?:\\.\\d+)?)"
        if (language.keywords.isNotEmpty()) {
            alternatives += "(?<word>[A-Za-z_][A-Za-z0-9_]*)"
        }
        if (alternatives.isEmpty()) {
            return Regex("")
        }
        return Regex(alternatives.joinToString("|"))
    }
}

/** Colours used by [SyntaxHighlightTransformation]. */
@Immutable
data class SyntaxColors(
    val keyword: Color,
    val string: Color,
    val comment: Color,
    val number: Color,
)

/** Paints [SyntaxTokenizer] spans on top of the text without changing its offsets. */
class SyntaxHighlightTransformation(
    private val language: Language,
    private val colors: SyntaxColors,
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val tokens = SyntaxTokenizer.tokenize(text.text, language)
        if (tokens.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val highlighted = buildAnnotatedString {
            append(text)
            tokens.forEach { token ->
                addStyle(SpanStyle(color = colorFor(token.kind)), token.start, token.end)
            }
        }
        return TransformedText(highlighted, OffsetMapping.Identity)
    }

    private fun colorFor(kind: TokenKind): Color = when (kind) {
        TokenKind.Comment -> colors.comment
        TokenKind.String -> colors.string
        TokenKind.Keyword -> colors.keyword
        TokenKind.Number -> colors.number
    }

    override fun equals(other: Any?): Boolean =
        other is SyntaxHighlightTransformation && other.language == language && other.colors == colors

    override fun hashCode(): Int = 31 * language.hashCode() + colors.hashCode()
}
