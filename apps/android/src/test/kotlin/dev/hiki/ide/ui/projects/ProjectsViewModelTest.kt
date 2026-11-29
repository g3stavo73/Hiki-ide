package dev.hiki.ide.ui.projects

import androidx.lifecycle.SavedStateHandle
import dev.hiki.ide.data.ProjectRepository
import dev.hiki.ide.data.ProjectSummary
import dev.hiki.ide.data.workspace.WorkspaceRepository
import dev.hiki.ide.testing.FakeHikiBridge
import dev.hiki.ide.testing.FakeHikiLocalStore
import dev.hiki.ide.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val demo = ProjectSummary("hiki-demo", "Hiki Demo", "application", "/work/hiki-demo")
    private val core = ProjectSummary("hiki-core", "Hiki Core", "library", "/work/hiki-core")
    private val notes = ProjectSummary("hiki-notes", "Notes", "application", "/work/hiki-notes")

    private fun viewModel(
        bridge: FakeHikiBridge = FakeHikiBridge(listOf(demo, core, notes)),
        store: FakeHikiLocalStore = FakeHikiLocalStore(),
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        workspaces: WorkspaceRepository = WorkspaceRepository(temporaryFolder.newFolder()),
    ): ProjectsViewModel = ProjectsViewModel(
        repository = ProjectRepository(bridge, store),
        savedStateHandle = savedStateHandle,
        workspaces = workspaces,
        ioDispatcher = dispatcher,
    )

    @Test
    fun loadsProjectsFromBridge() = runTest(dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect { } }
        runCurrent()

        assertEquals(listOf("hiki-demo", "hiki-core", "hiki-notes"), viewModel.uiState.value.projects.map { it.id })
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun filtersByQuery() = runTest(dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect { } }
        runCurrent()

        viewModel.onQueryChange("core")
        runCurrent()

        assertEquals("core", viewModel.uiState.value.query)
        assertEquals(listOf("hiki-core"), viewModel.uiState.value.visibleProjects.map { it.id })
    }

    @Test
    fun filtersByKind() = runTest(dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect { } }
        runCurrent()

        viewModel.onKindSelected("library")
        runCurrent()

        assertEquals(listOf("application", "library"), viewModel.uiState.value.kinds)
        assertEquals(listOf("hiki-core"), viewModel.uiState.value.visibleProjects.map { it.id })

        viewModel.onKindSelected(null)
        runCurrent()

        assertEquals(3, viewModel.uiState.value.visibleProjects.size)
    }

    @Test
    fun restoresQueryFromSavedState() = runTest(dispatcher) {
        val viewModel = viewModel(
            savedStateHandle = SavedStateHandle(mapOf("projects.query" to "notes")),
        )
        backgroundScope.launch { viewModel.uiState.collect { } }
        runCurrent()

        assertEquals("notes", viewModel.uiState.value.query)
        assertEquals(listOf("hiki-notes"), viewModel.uiState.value.visibleProjects.map { it.id })
    }

    @Test
    fun createsProjectAndEmitsEvent() = runTest(dispatcher) {
        val store = FakeHikiLocalStore()
        val viewModel = viewModel(bridge = FakeHikiBridge(), store = store)
        backgroundScope.launch { viewModel.uiState.collect { } }
        runCurrent()

        val event = async { viewModel.events.first() }
        viewModel.createProject("My App")
        advanceUntilIdle()

        assertEquals(ProjectsEvent.Created("My App"), event.await())
        assertEquals(listOf("my-app"), store.projects.first().map { it.id })
    }

    @Test
    fun createProjectSeedsRealWorkspaceFiles() = runTest(dispatcher) {
        val workspaces = WorkspaceRepository(temporaryFolder.newFolder())
        val viewModel = viewModel(workspaces = workspaces)
        backgroundScope.launch { viewModel.uiState.collect { } }
        runCurrent()

        viewModel.createProject("My App")
        advanceUntilIdle()

        val root = File(workspaces.pathFor("my-app"))
        assertTrue(File(root, "README.md").isFile)
        assertTrue(File(root, "src/Main.kt").isFile)
        assertTrue(File(root, "scripts/build.sh").isFile)
    }

    @Test
    fun ignoresBlankNames() = runTest(dispatcher) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect { } }
        runCurrent()

        viewModel.createProject("   ")
        advanceUntilIdle()

        assertEquals(3, viewModel.uiState.value.projects.size)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun surfacesRefreshFailure() = runTest(dispatcher) {
        val bridge = FakeHikiBridge().apply { failure = IllegalStateException("boom") }
        val viewModel = viewModel(bridge = bridge)
        backgroundScope.launch { viewModel.uiState.collect { } }
        runCurrent()

        assertEquals("boom", viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun refreshShowsPullToRefreshIndicator() = runTest(dispatcher) {
        val bridge = FakeHikiBridge(listOf(demo)).apply { delayMs = 100 }
        val viewModel = viewModel(bridge = bridge)
        backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.refresh()
        runCurrent()

        assertTrue(viewModel.uiState.value.isRefreshing)

        advanceTimeBy(150)
        runCurrent()

        assertFalse(viewModel.uiState.value.isRefreshing)
    }

    @Test
    fun keepsCachedProjectsWhenRefreshFails() = runTest(dispatcher) {
        val store = FakeHikiLocalStore(projects = listOf(demo))
        val bridge = FakeHikiBridge().apply { failure = IllegalStateException("offline") }
        val viewModel = viewModel(bridge = bridge, store = store)
        backgroundScope.launch { viewModel.uiState.collect { } }
        runCurrent()

        assertEquals(listOf("hiki-demo"), viewModel.uiState.value.projects.map { it.id })
        assertEquals("offline", viewModel.uiState.value.errorMessage)
    }
}
