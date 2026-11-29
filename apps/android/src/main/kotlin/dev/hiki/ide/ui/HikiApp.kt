package dev.hiki.ide.ui

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import dev.hiki.ide.ui.navigation.HikiDestination
import dev.hiki.ide.ui.navigation.ProjectDetailDestination
import dev.hiki.ide.ui.navigation.ProjectsDestination
import dev.hiki.ide.ui.navigation.SettingsDestination
import dev.hiki.ide.ui.projects.ProjectDetailRoute
import dev.hiki.ide.ui.projects.ProjectsRoute
import dev.hiki.ide.ui.settings.SettingsRoute
import dev.hiki.ide.ui.theme.LocalExpressiveMotion
import dev.hiki.ide.ui.theme.spatialSpec

/**
 * Application shell.
 *
 * [NavigationSuiteScaffold] adapts between a short navigation bar on phones and a wide navigation
 * rail on tablets, foldables and desktop windows.
 */
@Composable
fun HikiApp(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val expressiveMotion = LocalExpressiveMotion.current

    NavigationSuiteScaffold(
        modifier = modifier,
        navigationSuiteItems = {
            HikiDestination.entries.forEach { destination ->
                val selected = currentDestination
                    ?.hierarchy
                    ?.any { it.hasRoute(destination.route::class) } == true
                item(
                    selected = selected,
                    onClick = { navController.navigateToTopLevel(destination.route) },
                    icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                    label = { Text(stringResource(destination.label)) },
                )
            }
        },
    ) {
        NavHost(
            navController = navController,
            startDestination = ProjectsDestination,
            enterTransition = {
                fadeIn(tween(180)) + slideIntoContainer(
                    towards = SlideDirection.Start,
                    animationSpec = spatialSpec(expressiveMotion),
                )
            },
            exitTransition = { fadeOut(tween(140)) },
            popEnterTransition = {
                fadeIn(tween(180)) + slideIntoContainer(
                    towards = SlideDirection.End,
                    animationSpec = spatialSpec(expressiveMotion),
                )
            },
            popExitTransition = { fadeOut(tween(140)) },
        ) {
            composable<ProjectsDestination> {
                ProjectsRoute(
                    onOpenProject = { projectId ->
                        navController.navigate(ProjectDetailDestination(projectId))
                    },
                )
            }
            composable<ProjectDetailDestination> { entry ->
                val destination = entry.toRoute<ProjectDetailDestination>()
                ProjectDetailRoute(
                    projectId = destination.projectId,
                    onBack = { navController.popBackStack() },
                )
            }
            composable<SettingsDestination> {
                SettingsRoute()
            }
        }
    }
}

private fun NavHostController.navigateToTopLevel(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
