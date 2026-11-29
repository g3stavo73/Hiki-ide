package dev.hiki.ide.ui

import dev.hiki.ide.data.FileLanguage
import dev.hiki.ide.data.WorkspaceFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdeLogicTest {

    @Test
    fun filtersCommandsByKeyword() {
        val result = HikiCommands.filtered("write")

        assertEquals(listOf("save"), result.map { it.id })
    }

    @Test
    fun computesCursorLineAndColumn() {
        val text = "first\nsecond\nthird"

        assertEquals(1 to 1, cursorPosition(text, 0))
        assertEquals(1 to 6, cursorPosition(text, 5))
        assertEquals(2 to 1, cursorPosition(text, 6))
        assertEquals(3 to 6, cursorPosition(text, text.length))
    }

    @Test
    fun visibleFilesRespectCollapsedDirectories() {
        val files = listOf(
            WorkspaceFile("a", "a", null, true),
            WorkspaceFile("a/one.kt", "one.kt", "a", false, FileLanguage.Kotlin),
            WorkspaceFile("b", "b", null, true),
            WorkspaceFile("b/two.rs", "two.rs", "b", false, FileLanguage.Rust),
        )

        assertEquals(listOf("a", "b"), visibleWorkspaceFiles(files, emptySet()).map { it.path })
        assertEquals(
            listOf("a", "a/one.kt", "b"),
            visibleWorkspaceFiles(files, setOf("a")).map { it.path },
        )
    }

    @Test
    fun outlineFindsDeclarations() {
        val source = """
            class Project
            fun build() = Unit
            val name = "Hiki"
        """.trimIndent()

        val symbols = outlineSymbols(source)

        assertEquals(listOf("Project", "build", "name"), symbols.map { it.name })
        assertTrue(symbols.all { it.line > 0 })
    }
}
