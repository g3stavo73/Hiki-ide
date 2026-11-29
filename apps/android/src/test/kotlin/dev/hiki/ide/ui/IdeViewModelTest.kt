package dev.hiki.ide.ui

import dev.hiki.ide.data.InMemoryHikiBridge
import dev.hiki.ide.data.ProjectSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class IdeViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun demoBridge(): InMemoryHikiBridge = InMemoryHikiBridge(
        listOf(
            ProjectSummary(
                id = InMemoryHikiBridge.DEMO_PROJECT_ID,
                name = "Hiki Demo",
                kind = "application",
            ),
        ),
    )

    @Test
    fun loadsWorkspaceOnInit() = runTest {
        val viewModel = IdeViewModel(demoBridge())

        val state = viewModel.uiState.value
        assertEquals(1, state.projects.size)
        assertTrue(state.files.isNotEmpty())
        assertTrue(state.tabs.isNotEmpty())
        assertNotNull(state.activeTabId)
        assertTrue(state.engines.isNotEmpty())
    }

    @Test
    fun createsAndOpensProject() = runTest {
        val viewModel = IdeViewModel(demoBridge())

        viewModel.createProject("My App")

        val state = viewModel.uiState.value
        assertEquals("my-app", state.activeProjectId)
        assertTrue(state.projects.any { it.id == "my-app" })
        assertTrue(state.tabs.isNotEmpty())
    }

    @Test
    fun openingExistingFileActivatesTab() = runTest {
        val viewModel = IdeViewModel(demoBridge())

        viewModel.openFile("README.md")

        assertEquals("README.md", viewModel.uiState.value.activeTabId)
    }

    @Test
    fun editingMarksDirtyAndSaveClearsIt() = runTest {
        val viewModel = IdeViewModel(demoBridge())
        val active = requireNotNull(viewModel.uiState.value.activeTab())

        viewModel.updateActiveContent(active.content + "\n// change")

        assertTrue(requireNotNull(viewModel.uiState.value.activeTab()).isDirty)
        viewModel.saveActiveTab()
        assertFalse(requireNotNull(viewModel.uiState.value.activeTab()).isDirty)
        assertTrue(viewModel.uiState.value.terminal.any { it.text.contains("saved") })
    }

    @Test
    fun commandsTogglePanels() = runTest {
        val viewModel = IdeViewModel(demoBridge())
        val explorerBefore = viewModel.uiState.value.isExplorerVisible

        viewModel.executeCommand("toggle-explorer")
        assertEquals(!explorerBefore, viewModel.uiState.value.isExplorerVisible)

        viewModel.selectBottomPanel(BottomPanel.Problems)
        viewModel.executeCommand("toggle-terminal")
        assertTrue(viewModel.uiState.value.isBottomPanelOpen)
        assertEquals(BottomPanel.Terminal, viewModel.uiState.value.bottomPanel)
    }
}
