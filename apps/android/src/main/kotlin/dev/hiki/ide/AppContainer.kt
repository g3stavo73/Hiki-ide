package dev.hiki.ide

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import dev.hiki.ide.data.HikiBridge
import dev.hiki.ide.data.InMemoryHikiBridge
import dev.hiki.ide.data.ProjectRepository
import dev.hiki.ide.data.local.DataStoreHikiLocalStore
import dev.hiki.ide.data.local.HikiLocalStore
import dev.hiki.ide.data.workspace.CommandRunner
import dev.hiki.ide.data.workspace.ShellCommandRunner
import dev.hiki.ide.data.workspace.WorkspaceRepository
import java.io.File

/** Process-wide dependency graph; the single place that wires data sources to consumers. */
class AppContainer(context: Context) {
    val localStore: HikiLocalStore = DataStoreHikiLocalStore(context)

    private val bridge: HikiBridge = InMemoryHikiBridge()

    private val workspaceBase: File =
        (context.getExternalFilesDir(null) ?: context.filesDir).resolve("workspaces")

    val workspaces = WorkspaceRepository(workspaceBase)

    val commandRunner: CommandRunner = ShellCommandRunner()

    val projectRepository = ProjectRepository(bridge, localStore)
}

/** Provides the [AppContainer] to the composition without passing it through every screen. */
val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("No AppContainer provided. Wrap the UI in CompositionLocalProvider.")
}
