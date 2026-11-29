package dev.hiki.ide.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import dev.hiki.ide.data.FileLanguage

/** Colors used by the lightweight syntax highlighter. */
data class SyntaxPalette(
    val keyword: Color,
    val string: Color,
    val comment: Color,
    val number: Color,
    val annotation: Color,
    val type: Color,
    val function: Color,
    val heading: Color,
    val link: Color,
)

private data class TokenRule(val regex: Regex, val style: SpanStyle)

private val kotlinKeywords = listOf(
    "as", "break", "class", "continue", "do", "else", "false", "for", "fun", "if", "in",
    "interface", "is", "null", "object", "package", "return", "super", "this", "throw", "true",
    "try", "typealias", "typeof", "val", "var", "when", "while", "by", "catch", "constructor",
    "delegate", "dynamic", "field", "file", "finally", "get", "import", "init", "param",
    "property", "receiver", "set", "setparam", "where", "actual", "abstract", "annotation",
    "companion", "const", "crossinline", "data", "enum", "expect", "external", "final", "infix",
    "inline", "inner", "internal", "lateinit", "noinline", "open", "operator", "out", "override",
    "private", "protected", "public", "reified", "sealed", "suspend", "tailrec", "vararg",
).joinToString("|")

private val rustKeywords = listOf(
    "as", "async", "await", "break", "const", "continue", "crate", "dyn", "else", "enum",
    "extern", "false", "fn", "for", "if", "impl", "in", "let", "loop", "match", "mod", "move",
    "mut", "pub", "ref", "return", "self", "Self", "static", "struct", "super", "trait", "true",
    "type", "unsafe", "use", "where", "while", "union",
).joinToString("|")

private val shellKeywords = listOf(
    "if", "then", "else", "elif", "fi", "for", "while", "do", "done", "case", "esac", "function",
    "in", "select", "until", "time", "coproc", "export", "local", "readonly", "return", "exit",
).joinToString("|")

private fun kotlinRules(palette: SyntaxPalette): List<TokenRule> = listOf(
    TokenRule(Regex("""//[^\n]*|/\*[\s\S]*?\*/"""), SpanStyle(color = palette.comment)),
    TokenRule(Regex("""\"(?:\\.|[^\"\\])*\"|'(?:\\.|[^'\\])*'"""), SpanStyle(color = palette.string)),
    TokenRule(Regex("""@[A-Za-z_][A-Za-z0-9_]*"""), SpanStyle(color = palette.annotation)),
    TokenRule(Regex("""\b(?:0x[0-9A-Fa-f]+|\d+(?:\.\d+)?[fFdDlL]?)\b"""), SpanStyle(color = palette.number)),
    TokenRule(
        Regex("""\b(?:$kotlinKeywords)\b"""),
        SpanStyle(color = palette.keyword, fontWeight = FontWeight.SemiBold),
    ),
    TokenRule(Regex("""\b[A-Z][A-Za-z0-9_]*\b"""), SpanStyle(color = palette.type)),
    TokenRule(Regex("""\b[a-z][A-Za-z0-9_]*(?=\()"""), SpanStyle(color = palette.function)),
)

private fun rustRules(palette: SyntaxPalette): List<TokenRule> = listOf(
    TokenRule(Regex("""//[^\n]*|/\*[\s\S]*?\*/"""), SpanStyle(color = palette.comment)),
    TokenRule(Regex("""\"(?:\\.|[^\"\\])*\"|'(?:\\.|[^'\\])*'"""), SpanStyle(color = palette.string)),
    TokenRule(Regex("""#!?\[[^\]]*]"""), SpanStyle(color = palette.annotation)),
    TokenRule(Regex("""\b(?:0x[0-9A-Fa-f]+|\d+(?:\.\d+)?(?:[fF]32|[fF]64|[iu](?:8|16|32|64|128|size))?)\b"""), SpanStyle(color = palette.number)),
    TokenRule(
        Regex("""\b(?:$rustKeywords)\b"""),
        SpanStyle(color = palette.keyword, fontWeight = FontWeight.SemiBold),
    ),
    TokenRule(Regex("""\b[A-Z][A-Za-z0-9_]*\b"""), SpanStyle(color = palette.type)),
    TokenRule(Regex("""\b[a-z_][A-Za-z0-9_]*(?=\s*\()"""), SpanStyle(color = palette.function)),
)

private fun shellRules(palette: SyntaxPalette): List<TokenRule> = listOf(
    TokenRule(Regex("""#[^\n]*"""), SpanStyle(color = palette.comment)),
    TokenRule(Regex("""\"(?:\\.|[^\"\\])*\"|'[^']*'"""), SpanStyle(color = palette.string)),
    TokenRule(Regex("""\$\{?[A-Za-z_][A-Za-z0-9_]*\}?"""), SpanStyle(color = palette.annotation)),
    TokenRule(
        Regex("""\b(?:$shellKeywords)\b"""),
        SpanStyle(color = palette.keyword, fontWeight = FontWeight.SemiBold),
    ),
)

private fun jsonRules(palette: SyntaxPalette): List<TokenRule> = listOf(
    TokenRule(Regex("""//[^\n]*"""), SpanStyle(color = palette.comment)),
    TokenRule(Regex("""\"(?:\\.|[^\"\\])*\"(?=\s*:)"""), SpanStyle(color = palette.keyword)),
    TokenRule(Regex("""\"(?:\\.|[^\"\\])*\""""), SpanStyle(color = palette.string)),
    TokenRule(Regex("""\b(?:true|false|null)\b"""), SpanStyle(color = palette.annotation)),
    TokenRule(Regex("""-?\b\d+(?:\.\d+)?(?:[eE][+-]?\d+)?\b"""), SpanStyle(color = palette.number)),
)

private fun markdownRules(palette: SyntaxPalette): List<TokenRule> = listOf(
    TokenRule(Regex("""^#{1,6} .*$""", RegexOption.MULTILINE), SpanStyle(color = palette.heading, fontWeight = FontWeight.Bold)),
    TokenRule(Regex("""```[\s\S]*?```"""), SpanStyle(color = palette.string)),
    TokenRule(Regex("""`[^`\n]+`"""), SpanStyle(color = palette.string)),
    TokenRule(Regex("""\*\*[^*\n]+\*\*"""), SpanStyle(color = palette.type, fontWeight = FontWeight.Bold)),
    TokenRule(Regex("""\[[^\]]+]\([^)]+\)"""), SpanStyle(color = palette.link)),
    TokenRule(Regex("""^\s*[-*+] .*$""", RegexOption.MULTILINE), SpanStyle(color = palette.function)),
)

private fun gradleRules(palette: SyntaxPalette): List<TokenRule> = listOf(
    TokenRule(Regex("""//[^\n]*|/\*[\s\S]*?\*/"""), SpanStyle(color = palette.comment)),
    TokenRule(Regex("""\"(?:\\.|[^\"\\])*\""""), SpanStyle(color = palette.string)),
    TokenRule(Regex("""\b(?:plugins|android|defaultConfig|buildTypes|dependencies|repositories|compileSdk|minSdk|targetSdk|versionCode|versionName|namespace|applicationId|implementation|alias|libs|plugins|kotlin|compose)\b"""), SpanStyle(color = palette.keyword, fontWeight = FontWeight.SemiBold)),
    TokenRule(Regex("""\b\d+\b"""), SpanStyle(color = palette.number)),
    TokenRule(Regex("""\b[A-Z][A-Za-z0-9_]*\b"""), SpanStyle(color = palette.type)),
)

private fun rulesFor(language: FileLanguage, palette: SyntaxPalette): List<TokenRule> = when (language) {
    FileLanguage.Kotlin -> kotlinRules(palette)
    FileLanguage.Rust -> rustRules(palette)
    FileLanguage.Gradle -> gradleRules(palette)
    FileLanguage.Json -> jsonRules(palette)
    FileLanguage.Markdown -> markdownRules(palette)
    FileLanguage.Shell -> shellRules(palette)
    FileLanguage.Text -> emptyList()
}

/** Applies non-overlapping token spans in priority order. */
fun highlight(text: String, language: FileLanguage, palette: SyntaxPalette): AnnotatedString {
    if (text.isEmpty() || language == FileLanguage.Text) return AnnotatedString(text)
    val builder = AnnotatedString.Builder(text)
    val covered = BooleanArray(text.length)
    for (rule in rulesFor(language, palette)) {
        for (match in rule.regex.findAll(text)) {
            val start = match.range.first
            val end = match.range.last + 1
            if (end <= start) continue
            if ((start until end).any { covered[it] }) continue
            builder.addStyle(rule.style, start, end)
            for (index in start until end) covered[index] = true
        }
    }
    return builder.toAnnotatedString()
}

/** Visual transformation that keeps offsets identical while adding syntax colors. */
class SyntaxHighlightTransformation(
    private val language: FileLanguage,
    private val palette: SyntaxPalette,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText = TransformedText(
        text = highlight(text.text, language, palette),
        offsetMapping = OffsetMapping.Identity,
    )
}
