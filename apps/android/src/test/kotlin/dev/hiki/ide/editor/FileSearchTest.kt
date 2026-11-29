package dev.hiki.ide.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileSearchTest {

    private val files = listOf(
        "docs/main.md",
        "src/Other.kt",
        "src/Main.kt",
        "src/ui/EditorScreen.kt",
    )

    @Test
    fun ranksTheFileNameMatchFirst() {
        val ranked = FileSearch.rank("main", files)

        assertEquals("src/Main.kt", ranked.first())
        assertEquals("Main.kt", ranked.first().substringAfterLast('/'))
    }

    @Test
    fun matchesSubsequencesAcrossDirectories() {
        val ranked = FileSearch.rank("scr", files)

        assertTrue(ranked.contains("src/ui/EditorScreen.kt"))
    }

    @Test
    fun emptyQueryReturnsFilesInOrder() {
        assertEquals(files, FileSearch.rank("", files))
    }

    @Test
    fun unmatchedQueryReturnsNothing() {
        assertTrue(FileSearch.rank("zzz", files).isEmpty())
    }

    @Test
    fun respectsTheLimit() {
        assertEquals(2, FileSearch.rank("", files, limit = 2).size)
    }
}
