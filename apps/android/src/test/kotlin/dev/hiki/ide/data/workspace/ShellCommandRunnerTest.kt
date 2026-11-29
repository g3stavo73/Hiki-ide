package dev.hiki.ide.data.workspace

import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class ShellCommandRunnerTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val runner = ShellCommandRunner(shell = "/bin/sh")

    @Before
    fun requirePosixShell() {
        assumeTrue("needs a POSIX shell", File("/bin/sh").canExecute())
    }

    @Test
    fun runsCommandsInsideTheWorkspace() = runTest {
        val project = temporaryFolder.newFolder("hiki-project")

        val result = runner.run("pwd; echo hello", project)

        assertTrue(result.isSuccess)
        assertEquals(0, result.exitCode)
        assertTrue(result.output.contains("hello"))
        assertTrue(result.output.contains(project.name))
    }

    @Test
    fun reportsFailingExitCodes() = runTest {
        val result = runner.run("exit 3", temporaryFolder.newFolder())

        assertEquals(3, result.exitCode)
    }

    @Test
    fun capturesStandardError() = runTest {
        val result = runner.run("echo boom 1>&2", temporaryFolder.newFolder())

        assertTrue(result.output.contains("boom"))
    }

    @Test
    fun seesFilesCreatedByTheEditor() = runTest {
        val project = temporaryFolder.newFolder("project")
        File(project, "notes.md").writeText("from the editor")

        val result = runner.run("cat notes.md", project)

        assertEquals("from the editor", result.output.trim())
    }
}
