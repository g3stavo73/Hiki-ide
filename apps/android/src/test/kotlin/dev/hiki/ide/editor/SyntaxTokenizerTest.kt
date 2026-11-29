package dev.hiki.ide.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyntaxTokenizerTest {

    private fun tokensOf(code: String, language: Language): List<Pair<TokenKind, String>> =
        SyntaxTokenizer.tokenize(code, language).map { it.kind to code.substring(it.start, it.end) }

    @Test
    fun findsKotlinKeywordsStringsAndComments() {
        val code = "val name = \"hiki\" // greet\n"

        val tokens = tokensOf(code, Language.Kotlin)

        assertTrue(tokens.contains(TokenKind.Keyword to "val"))
        assertTrue(tokens.contains(TokenKind.String to "\"hiki\""))
        assertTrue(tokens.contains(TokenKind.Comment to "// greet"))
    }

    @Test
    fun ignoresIdentifiersThatAreNotKeywords() {
        val tokens = tokensOf("name = greeting + other", Language.Kotlin)

        assertTrue(tokens.isEmpty())
    }

    @Test
    fun highlightsNumbers() {
        val tokens = tokensOf("val count = 42 + 3.5", Language.Kotlin)

        assertEquals(listOf("42", "3.5"), tokens.filter { it.first == TokenKind.Number }.map { it.second })
    }

    @Test
    fun spansBlockCommentsAcrossLines() {
        val code = "/* first\nsecond */\nval x = 1"
        val comments = SyntaxTokenizer.tokenize(code, Language.Kotlin)
            .filter { it.kind == TokenKind.Comment }

        assertEquals(1, comments.size)
        assertEquals("/* first\nsecond */", code.substring(comments.first().start, comments.first().end))
    }

    @Test
    fun usesHashCommentsForShell() {
        val tokens = tokensOf("echo hi # say hi", Language.Shell)

        assertTrue(tokens.contains(TokenKind.Keyword to "echo"))
        assertTrue(tokens.contains(TokenKind.Comment to "# say hi"))
    }

    @Test
    fun highlightsJsonLiterals() {
        val code = """{"enabled": true, "count": 3}"""

        val tokens = tokensOf(code, Language.Json)

        assertTrue(tokens.contains(TokenKind.Keyword to "true"))
        assertTrue(tokens.contains(TokenKind.String to "\"enabled\""))
        assertTrue(tokens.contains(TokenKind.Number to "3"))
    }

    @Test
    fun plainTextProducesNoTokens() {
        assertTrue(SyntaxTokenizer.tokenize("fun main() {}", Language.Plain).isEmpty())
    }

    @Test
    fun tokenRangesStayInsideTheCode() {
        val code = "fun main() {\n  println(\"hi\")\n}\n"

        val tokens = SyntaxTokenizer.tokenize(code, Language.Kotlin)

        assertFalse(tokens.isEmpty())
        assertTrue(tokens.all { it.start >= 0 && it.end <= code.length && it.start < it.end })
    }
}
