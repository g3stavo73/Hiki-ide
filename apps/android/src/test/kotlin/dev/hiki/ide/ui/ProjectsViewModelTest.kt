package dev.hiki.ide.ui

import dev.hiki.ide.data.HikiBridge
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsProjectsOnInit() = runTest {
        val bridge = InMemoryHikiBridge(
            listOf(ProjectSummary(id = "demo", name = "Demo", kind = "application")),
        )

        val viewModel = ProjectsViewModel(bridge)

        assertEquals(1, viewModel.uiState.value.projects.size)
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun createsProject() = runTest {
        val viewModel = ProjectsViewModel(InMemoryHikiBridge())

        viewModel.createProject("My App")

        assertEquals(listOf("my-app"), viewModel.uiState.value.projects.map { it.id })
    }

    @Test
    fun ignoresBlankNames() = runTest {
        val viewModel = ProjectsViewModel(InMemoryHikiBridge())

        viewModel.createProject("   ")

        assertTrue(viewModel.uiState.value.projects.isEmpty())
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun surfacesBridgeErrors() = runTest {
        val failing = object : HikiBridge {
            override suspend fun listProjects(): List<ProjectSummary> = error("boom")

            override suspend fun createProject(name: String): ProjectSummary = error("boom")
        }

        val viewModel = ProjectsViewModel(failing)

        assertEquals("boom", viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
