package dev.hiki.ide.ui.editor

import dev.hiki.ide.data.ProjectRepository
import dev.hiki.ide.data.ProjectSummary
import dev.hiki.ide.data.workspace.CommandResult
import dev.hiki.ide.data.workspace.CommandRunner
import dev.hiki.ide.data.workspace.WorkspaceRepository
import dev.hiki.ide.testing.FakeHikiBridge
import dev.hiki.ide.testing.FakeHikiLocalStore
import dev.hiki.ide.testing.MainDispatcherRule
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val project = ProjectSummary("hiki-demo", "Hiki Demo", "application", "/work/hiki-demo")

    private fun viewModel(
        projects: List<ProjectSummary> = listOf(project),
        runner: CommandRunner = CommandRunner { _, directory -> CommandResult(0, "ran in ${directory.name}") },
        projectId: String = project.id,
    ): Pair<EditorViewModel, WorkspaceRepository> {
        val workspaces = WorkspaceRepository(temporaryFolder.newFolder())
        val viewModel = EditorViewModel(
            projectId = projectId,
            repository = ProjectRepository(FakeHikiBridge(projects), FakeHikiLocalStore(projects)),
            workspaces = workspaces,
            runner = runner,
            ioDispatcher = dispatcher,
        )
        return viewModel to workspaces
    }

    @Test
    fun opensTheWorkspaceAndTheReadme() = runTest(dispatcher) {
        val (viewModel, workspaces) = viewModel()

        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals("README.md", state.activePath)
        assertTrue(state.files.contains("src/Main.kt"))
        assertTrue(File(workspaces.pathFor(project.id), "src/Main.kt").isFile)
    }

    @Test
    fun reportsMissingProjects() = runTest(dispatcher) {
        val (viewModel, _) = viewModel(projects = emptyList(), projectId = "nope")

        advanceUntilIdle()

        assertNull(viewModel.state.value.project)
        assertNotNull(viewModel.state.value.message)
    }

    @Test
    fun savesTheActiveBufferToDisk() = runTest(dispatcher) {
        val (viewModel, workspaces) = viewModel()
        advanceUntilIdle()

        viewModel.updateActiveText("edited on a phone\n")
        viewModel.save()
        advanceUntilIdle()

        val file = File(workspaces.pathFor(project.id), "README.md")
        assertEquals("edited on a phone\n", file.readText())
        assertFalse(viewModel.state.value.active!!.isDirty)
    }

    @Test
    fun createsFilesAndOpensThem() = runTest(dispatcher) {
        val (viewModel, workspaces) = viewModel()
        advanceUntilIdle()

        viewModel.createFile("", "notes.md")
        advanceUntilIdle()

        assertTrue(viewModel.state.value.files.contains("notes.md"))
        assertEquals("notes.md", viewModel.state.value.activePath)
        assertTrue(File(workspaces.pathFor(project.id), "notes.md").isFile)
    }

    @Test
    fun createsFoldersAndNestedFiles() = runTest(dispatcher) {
        val (viewModel, workspaces) = viewModel()
        advanceUntilIdle()

        viewModel.createDirectory("src", "model")
        advanceUntilIdle()

        assertTrue(viewModel.state.value.tree.any { it.path == "src/model" && it.isDirectory })

        viewModel.createFile("src/model", "Project.kt")
        advanceUntilIdle()

        assertTrue(File(workspaces.pathFor(project.id), "src/model/Project.kt").isFile)
        assertEquals("src/model/Project.kt", viewModel.state.value.activePath)
    }

    @Test
    fun renamesFilesAndFollowsTheOpenTab() = runTest(dispatcher) {
        val (viewModel, workspaces) = viewModel()
        advanceUntilIdle()
        viewModel.createFile("", "draft.md")
        advanceUntilIdle()

        viewModel.requestRename("draft.md")
        viewModel.confirmRename("final.md")
        advanceUntilIdle()

        assertTrue(viewModel.state.value.files.contains("final.md"))
        assertEquals("final.md", viewModel.state.value.activePath)
        assertTrue(File(workspaces.pathFor(project.id), "final.md").isFile)
    }

    @Test
    fun deletesFilesAndClosesTheirTabs() = runTest(dispatcher) {
        val (viewModel, workspaces) = viewModel()
        advanceUntilIdle()
        viewModel.createFile("", "temp.md")
        advanceUntilIdle()

        viewModel.requestDelete("temp.md")
        viewModel.confirmDelete()
        advanceUntilIdle()

        assertFalse(File(workspaces.pathFor(project.id), "temp.md").exists())
        assertFalse(viewModel.state.value.files.contains("temp.md"))
        assertEquals("README.md", viewModel.state.value.activePath)
    }

    @Test
    fun asksBeforeDiscardingDirtyTabs() = runTest(dispatcher) {
        val (viewModel, _) = viewModel()
        advanceUntilIdle()

        viewModel.updateActiveText("unsaved")
        viewModel.requestClose("README.md")

        assertEquals("README.md", viewModel.state.value.pendingClose)
        assertTrue(viewModel.state.value.openFiles.isNotEmpty())

        viewModel.confirmClose(save = false)

        assertTrue(viewModel.state.value.openFiles.isEmpty())
    }

    @Test
    fun savesBeforeClosingWhenAsked() = runTest(dispatcher) {
        val (viewModel, workspaces) = viewModel()
        advanceUntilIdle()

        viewModel.updateActiveText("keep me\n")
        viewModel.requestClose("README.md")
        viewModel.confirmClose(save = true)
        advanceUntilIdle()

        assertEquals("keep me\n", File(workspaces.pathFor(project.id), "README.md").readText())
        assertTrue(viewModel.state.value.openFiles.isEmpty())
    }

    @Test
    fun streamsCommandOutputIntoTheTerminal() = runTest(dispatcher) {
        val (viewModel, _) = viewModel(
            runner = CommandRunner { _, _ -> CommandResult(0, "hello\n") },
        )
        advanceUntilIdle()

        viewModel.runCommand("echo hi")
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.terminalOpen)
        assertFalse(state.isRunning)
        assertTrue(state.terminal.any { it.kind == TerminalKind.Command && it.text == "$ echo hi" })
        assertTrue(state.terminal.any { it.kind == TerminalKind.Output && it.text == "hello" })
    }

    @Test
    fun marksFailingCommandsAsErrors() = runTest(dispatcher) {
        val (viewModel, _) = viewModel(
            runner = CommandRunner { _, _ -> CommandResult(2, "no such file") },
        )
        advanceUntilIdle()

        viewModel.runCommand("cat missing.txt")
        advanceUntilIdle()

        assertTrue(viewModel.state.value.terminal.any { it.kind == TerminalKind.Error && it.text == "no such file" })
    }

    @Test
    fun quickOpenRanksWorkspaceFiles() = runTest(dispatcher) {
        val (viewModel, _) = viewModel()
        advanceUntilIdle()

        viewModel.openQuickOpen()
        viewModel.onQuickOpenQueryChange("main")

        assertTrue(viewModel.state.value.quickOpenVisible)
        assertEquals("src/Main.kt", viewModel.state.value.quickOpenResults.first())

        viewModel.closeQuickOpen()

        assertFalse(viewModel.state.value.quickOpenVisible)
    }

    @Test
    fun togglesTreeExpansion() = runTest(dispatcher) {
        val (viewModel, _) = viewModel()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.tree.any { it.path == "src" })

        viewModel.toggleDirectory("src")
        advanceUntilIdle()

        assertTrue(viewModel.state.value.tree.any { it.path == "src/Main.kt" })
    }
}
