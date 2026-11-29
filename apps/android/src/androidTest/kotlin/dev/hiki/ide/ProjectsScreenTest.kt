package dev.hiki.ide

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.hiki.ide.data.ProjectSummary
import dev.hiki.ide.ui.projects.ProjectsScreen
import dev.hiki.ide.ui.projects.ProjectsUiState
import dev.hiki.ide.ui.theme.HikiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProjectsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setScreen(
        state: ProjectsUiState,
        onOpenProject: (String) -> Unit = {},
    ) {
        composeRule.setContent {
            HikiTheme(dynamicColor = false, expressiveMotion = false) {
                ProjectsScreen(
                    state = state,
                    snackbarHostState = remember { SnackbarHostState() },
                    onQueryChange = {},
                    onKindSelected = {},
                    onRefresh = {},
                    onCreateProject = {},
                    onOpenProject = onOpenProject,
                )
            }
        }
    }

    @Test
    fun showsEmptyState() {
        setScreen(ProjectsUiState(isLoading = false))

        composeRule.onNodeWithText("No projects yet").assertIsDisplayed()
    }

    @Test
    fun showsProjectAndOpensIt() {
        val project = ProjectSummary(
            id = "hiki-demo",
            name = "Hiki Demo",
            kind = "application",
            root = "/work/hiki-demo",
        )
        var opened: String? = null

        setScreen(
            state = ProjectsUiState(projects = listOf(project), isLoading = false),
            onOpenProject = { opened = it },
        )

        composeRule.onNodeWithText("Hiki Demo").assertIsDisplayed()
        composeRule.onNodeWithText("Hiki Demo").performClick()

        assertEquals("hiki-demo", opened)
    }
}
