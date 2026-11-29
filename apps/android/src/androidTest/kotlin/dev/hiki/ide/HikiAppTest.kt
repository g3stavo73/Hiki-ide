package dev.hiki.ide

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.hiki.ide.ui.HikiApp
import dev.hiki.ide.ui.ProjectsUiState
import dev.hiki.ide.ui.theme.HikiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HikiAppTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsEmptyState() {
        composeRule.setContent {
            HikiTheme(dynamicColor = false) {
                HikiApp(state = ProjectsUiState(), onCreateProject = {})
            }
        }

        composeRule.onNodeWithText("No projects yet. Create one to get started.")
            .assertIsDisplayed()
    }
}
