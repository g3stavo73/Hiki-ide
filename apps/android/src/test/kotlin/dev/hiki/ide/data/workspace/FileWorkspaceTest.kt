package dev.hiki.ide.data.workspace

import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileWorkspaceTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var workspace: FileWorkspace

    @Before
    fun setUp() {
        workspace = FileWorkspace(temporaryFolder.newFolder("workspace"))
    }

    @Test
    fun writesAndReadsUtf8Content() {
        workspace.createFile("src/Main.kt", "val greeting = \"olá\"\n")

        assertEquals("val greeting = \"olá\"\n", workspace.read("src/Main.kt"))
        assertTrue(File(workspace.root, "src/Main.kt").isFile)
    }

    @Test
    fun listsDirectoriesBeforeFiles() {
        workspace.createDirectory("src")
        workspace.createFile("README.md")

        assertEquals(listOf("src", "README.md"), workspace.entries().map { it.name })
        assertTrue(workspace.entries().first().isDirectory)
    }

    @Test
    fun rejectsPathsThatEscapeTheRoot() {
        assertThrows(IOException::class.java) { workspace.read("../outside.txt") }
        assertThrows(IOException::class.java) { workspace.createFile("src/../../outside.txt") }
    }

    @Test
    fun refusesToOverwriteExistingFiles() {
        workspace.createFile("notes.md", "one")

        val error = assertThrows(IOException::class.java) { workspace.createFile("notes.md", "two") }

        assertEquals("notes.md already exists", error.message)
    }

    @Test
    fun renamesInsideTheSameDirectory() {
        workspace.createFile("docs/draft.md", "hello")

        val newPath = workspace.rename("docs/draft.md", "final.md")

        assertEquals("docs/final.md", newPath)
        assertFalse(workspace.exists("docs/draft.md"))
        assertEquals("hello", workspace.read("docs/final.md"))
    }

    @Test
    fun deletesDirectoriesRecursively() {
        workspace.createFile("src/deep/File.kt", "fun main() {}")

        workspace.delete("src")

        assertFalse(workspace.exists("src"))
        assertTrue(workspace.listFiles().isEmpty())
    }

    @Test
    fun searchesEveryTextFile() {
        workspace.createFile("a.md", "first line\nhello world\n")
        workspace.createFile("src/B.kt", "// hello from Kotlin\n")

        val matches = workspace.search("hello")

        assertEquals(2, matches.size)
        assertEquals("a.md", matches.first().path)
        assertEquals(2, matches.first().lineNumber)
        assertEquals("src/B.kt", matches.last().path)
    }

    @Test
    fun hidesBuildAndToolingDirectories() {
        workspace.createFile("build/output.txt", "generated")
        workspace.createFile(".git/HEAD", "ref")
        workspace.createFile("src/Main.kt", "fun main() {}")

        assertEquals(listOf("src/Main.kt"), workspace.listFiles())
    }

    @Test
    fun rejectsBinaryFiles() {
        File(workspace.root, "blob.bin").writeBytes(byteArrayOf(1, 0, 2, 3))

        assertThrows(IOException::class.java) { workspace.read("blob.bin") }
    }
}
