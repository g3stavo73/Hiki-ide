package dev.hiki.ide.ui.projects

import dev.hiki.ide.data.ProjectRepository
import dev.hiki.ide.data.ProjectSummary
import dev.hiki.ide.testing.FakeHikiBridge
import dev.hiki.ide.testing.FakeHikiLocalStore
import dev.hiki.ide.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private val project = ProjectSummary("hiki-demo", "Hiki Demo", "application", "/work/hiki-demo")

    private fun viewModel(store: FakeHikiLocalStore): ProjectDetailViewModel = ProjectDetailViewModel(
        projectId = project.id,
        repository = ProjectRepository(FakeHikiBridge(listOf(project)), store),
        store = store,
    )

    @Test
    fun loadsProjectAndStoredNote() = runTest(dispatcher) {
        val store = FakeHikiLocalStore(
            projects = listOf(project),
            notes = mapOf(project.id to "hello"),
        )
        val viewModel = viewModel(store)
        backgroundScope.launch { viewModel.uiState.collect { } }
        runCurrent()

        assertEquals(project, viewModel.uiState.value.project)
        assertEquals("hello", viewModel.uiState.value.note)
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun savesNoteAfterDebounce() = runTest(dispatcher) {
        val store = FakeHikiLocalStore(projects = listOf(project))
        val viewModel = viewModel(store)
        backgroundScope.launch { viewModel.uiState.collect { } }
        runCurrent()

        viewModel.onNoteChange("draft")
        runCurrent()

        assertEquals("", store.noteValue(project.id))
        assertFalse(viewModel.uiState.value.isSaved)

        advanceTimeBy(200)
        runCurrent()

        assertEquals("", store.noteValue(project.id))

        advanceTimeBy(300)
        runCurrent()

        assertEquals("draft", store.noteValue(project.id))
        assertTrue(viewModel.uiState.value.isSaved)
    }
}
