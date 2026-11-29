package dev.hiki.ide.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * In-memory implementation of [HikiBridge].
 *
 * It keeps the application runnable before the JNI bridge to `libhiki_ffi` is packaged. The
 * contract and state shape match the Hiki API, so swapping the implementation does not change the
 * UI. Workspace contents are preview data until the native bridge is connected.
 */
class InMemoryHikiBridge(
    initialProjects: List<ProjectSummary> = emptyList(),
) : HikiBridge {

    private val mutex = Mutex()
    private val projects = initialProjects.toMutableList()
    private val documents = demoDocuments()

    override suspend fun listProjects(): List<ProjectSummary> = mutex.withLock { projects.toList() }

    override suspend fun createProject(name: String): ProjectSummary {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Project name must not be blank" }

        return mutex.withLock {
            val project = ProjectSummary(id = slug(trimmed), name = trimmed, kind = "application")
            if (projects.none { it.id == project.id }) {
                projects += project
            }
            project
        }
    }

    override suspend fun openWorkspace(projectId: String): WorkspaceSnapshot {
        val project = mutex.withLock { projects.firstOrNull { it.id == projectId } }
            ?: return WorkspaceSnapshot()
        return if (project.id == DEMO_PROJECT_ID) demoSnapshot() else minimalSnapshot(project)
    }

    override suspend fun readDocument(projectId: String, path: String): EditorDocument =
        documents[path] ?: EditorDocument(
            path = path,
            title = path.substringAfterLast('/'),
            language = FileLanguage.fromPath(path),
            content = "// $path\n// Preview document. The JNI bridge will provide the real contents.\n",
        )

    private fun minimalSnapshot(project: ProjectSummary): WorkspaceSnapshot = WorkspaceSnapshot(
        files = listOf(
            WorkspaceFile("README.md", "README.md", null, false, FileLanguage.Markdown),
            WorkspaceFile("build.gradle.kts", "build.gradle.kts", null, false, FileLanguage.Gradle),
        ),
        documents = listOf(
            EditorDocument(
                path = "README.md",
                title = "README.md",
                language = FileLanguage.Markdown,
                content = "# ${project.name}\n\nCreated in Hiki IDE.\n\n## Next steps\n\n- Connect the JNI bridge.\n- Add source files.\n",
            ),
        ),
        terminal = listOf(
            TerminalEntry("${project.name}  main", TerminalTone.Prompt),
            TerminalEntry("Workspace created. JNI bridge is not connected yet.", TerminalTone.Warning),
        ),
        engines = demoEngines(),
        git = GitInfo(branch = "main"),
    )

    private fun demoSnapshot(): WorkspaceSnapshot = WorkspaceSnapshot(
        files = demoFiles(),
        documents = documents.values.toList(),
        terminal = listOf(
            TerminalEntry("hiki-demo  main", TerminalTone.Prompt),
            TerminalEntry("Rust workspace loaded: 8 crates", TerminalTone.Success),
            TerminalEntry("Kotlin 2.0.21 · Compose 2024.11 · Gradle 8.10.2", TerminalTone.Muted),
            TerminalEntry("JNI bridge: not packaged; workspace data is preview-only", TerminalTone.Warning),
        ),
        problems = listOf(
            Problem(
                ProblemSeverity.Warning,
                "Unused parameter: modifier",
                "app/src/main/kotlin/dev/hiki/ide/ui/HikiApp.kt",
                42,
            ),
            Problem(
                ProblemSeverity.Info,
                "Rust engine health is reported by hiki-ffi",
                "crates/hiki-core/src/lib.rs",
                12,
            ),
        ),
        extensions = listOf(
            ExtensionInfo("dev.hiki.kotlin", "Kotlin language", "0.1.0", true, "Compose and Kotlin language support"),
            ExtensionInfo("dev.hiki.rust", "Rust language", "0.1.0", true, "Rust syntax and engine diagnostics"),
            ExtensionInfo("dev.hiki.git", "Git integration", "0.1.0", false, "Branch, diff and commit workflow"),
        ),
        engines = demoEngines(),
        git = GitInfo(branch = "main", ahead = 1, modified = 3),
    )

    private fun demoEngines(): List<EngineInfo> = listOf(
        EngineInfo("Hiki Core", "0.1.0", true, "Projects, workspaces, domain model"),
        EngineInfo("Editor Engine", "0.1.0", true, "Buffers, edits, undo/redo"),
        EngineInfo("Extension Engine", "0.1.0", true, "Manifests, permissions, compatibility"),
        EngineInfo("Native FFI", "0.1.0", false, "JNI packaging pending"),
    )

    private fun slug(name: String): String =
        name.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifEmpty { "project" }

    companion object {
        const val DEMO_PROJECT_ID = "hiki-demo"
    }
}

private fun demoFiles(): List<WorkspaceFile> = listOf(
    WorkspaceFile("app", "app", null, true),
    WorkspaceFile("app/src", "src", "app", true),
    WorkspaceFile("app/src/main", "main", "app/src", true),
    WorkspaceFile("app/src/main/kotlin", "kotlin", "app/src/main", true),
    WorkspaceFile("app/src/main/kotlin/dev", "dev", "app/src/main/kotlin", true),
    WorkspaceFile("app/src/main/kotlin/dev/hiki", "hiki", "app/src/main/kotlin/dev", true),
    WorkspaceFile("app/src/main/kotlin/dev/hiki/ide", "ide", "app/src/main/kotlin/dev/hiki", true),
    WorkspaceFile(
        "app/src/main/kotlin/dev/hiki/ide/MainActivity.kt",
        "MainActivity.kt",
        "app/src/main/kotlin/dev/hiki/ide",
        false,
        FileLanguage.Kotlin,
        FileChange.Modified,
    ),
    WorkspaceFile("app/src/main/kotlin/dev/hiki/ide/ui", "ui", "app/src/main/kotlin/dev/hiki/ide", true),
    WorkspaceFile(
        "app/src/main/kotlin/dev/hiki/ide/ui/HikiApp.kt",
        "HikiApp.kt",
        "app/src/main/kotlin/dev/hiki/ide/ui",
        false,
        FileLanguage.Kotlin,
    ),
    WorkspaceFile("app/src/main/kotlin/dev/hiki/ide/data", "data", "app/src/main/kotlin/dev/hiki/ide", true),
    WorkspaceFile(
        "app/src/main/kotlin/dev/hiki/ide/data/HikiBridge.kt",
        "HikiBridge.kt",
        "app/src/main/kotlin/dev/hiki/ide/data",
        false,
        FileLanguage.Kotlin,
    ),
    WorkspaceFile("crates", "crates", null, true),
    WorkspaceFile("crates/hiki-core", "hiki-core", "crates", true),
    WorkspaceFile("crates/hiki-core/src", "src", "crates/hiki-core", true),
    WorkspaceFile(
        "crates/hiki-core/src/lib.rs",
        "lib.rs",
        "crates/hiki-core/src",
        false,
        FileLanguage.Rust,
    ),
    WorkspaceFile("docs", "docs", null, true),
    WorkspaceFile("docs/architecture", "architecture", "docs", true),
    WorkspaceFile(
        "docs/architecture/overview.md",
        "overview.md",
        "docs/architecture",
        false,
        FileLanguage.Markdown,
    ),
    WorkspaceFile("README.md", "README.md", null, false, FileLanguage.Markdown, FileChange.Added),
    WorkspaceFile("build.gradle.kts", "build.gradle.kts", null, false, FileLanguage.Gradle),
    WorkspaceFile("settings.gradle.kts", "settings.gradle.kts", null, false, FileLanguage.Gradle),
)

private fun demoDocuments(): Map<String, EditorDocument> = listOf(
    EditorDocument(
        path = "app/src/main/kotlin/dev/hiki/ide/MainActivity.kt",
        title = "MainActivity.kt",
        language = FileLanguage.Kotlin,
        content = """
            package dev.hiki.ide

            import android.os.Bundle
            import androidx.activity.ComponentActivity
            import androidx.activity.compose.setContent
            import androidx.activity.enableEdgeToEdge
            import androidx.activity.viewModels
            import androidx.compose.runtime.getValue
            import androidx.lifecycle.compose.collectAsStateWithLifecycle
            import dev.hiki.ide.ui.HikiApp
            import dev.hiki.ide.ui.IdeViewModel
            import dev.hiki.ide.ui.theme.HikiTheme

            /** Hosts the Compose tree and the IDE state holder. */
            class MainActivity : ComponentActivity() {

                private val viewModel: IdeViewModel by viewModels {
                    IdeViewModel.factory((application as HikiApplication).bridge)
                }

                override fun onCreate(savedInstanceState: Bundle?) {
                    super.onCreate(savedInstanceState)
                    enableEdgeToEdge()
                    setContent {
                        val state by viewModel.uiState.collectAsStateWithLifecycle()
                        HikiTheme(themeMode = state.themeMode) {
                            HikiApp(state = state, actions = viewModel.actions())
                        }
                    }
                }
            }
        """.trimIndent(),
    ),
    EditorDocument(
        path = "app/src/main/kotlin/dev/hiki/ide/ui/HikiApp.kt",
        title = "HikiApp.kt",
        language = FileLanguage.Kotlin,
        content = """
            package dev.hiki.ide.ui

            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier

            /** Adaptive IDE shell: rail, explorer, editor, inspector and bottom panel. */
            @Composable
            fun HikiApp(
                state: IdeUiState,
                actions: IdeActions,
                modifier: Modifier = Modifier,
            ) {
                // The shell chooses a compact bottom navigation or an expanded multi-pane layout.
            }
        """.trimIndent(),
    ),
    EditorDocument(
        path = "app/src/main/kotlin/dev/hiki/ide/data/HikiBridge.kt",
        title = "HikiBridge.kt",
        language = FileLanguage.Kotlin,
        content = """
            package dev.hiki.ide.data

            /** Boundary between the UI and the Hiki API. */
            interface HikiBridge {
                suspend fun listProjects(): List<ProjectSummary>
                suspend fun createProject(name: String): ProjectSummary
                suspend fun openWorkspace(projectId: String): WorkspaceSnapshot
                suspend fun readDocument(projectId: String, path: String): EditorDocument
            }
        """.trimIndent(),
    ),
    EditorDocument(
        path = "crates/hiki-core/src/lib.rs",
        title = "lib.rs",
        language = FileLanguage.Rust,
        content = """
            //! Core domain model for Hiki IDE.

            use serde::{Deserialize, Serialize};

            #[derive(Debug, Clone, Serialize, Deserialize)]
            pub struct Project {
                pub id: String,
                pub name: String,
                pub root: String,
            }

            impl Project {
                pub fn new(id: impl Into<String>, name: impl Into<String>, root: impl Into<String>) -> Self {
                    Self { id: id.into(), name: name.into(), root: root.into() }
                }
            }
        """.trimIndent(),
    ),
    EditorDocument(
        path = "docs/architecture/overview.md",
        title = "overview.md",
        language = FileLanguage.Markdown,
        content = """
            # Architecture overview

            Hiki IDE is a native Android application. Kotlin and Jetpack Compose own presentation,
            Android integration and lifecycle; the platform logic lives in Rust behind the Hiki API.

            ## Layers

            - Android app: Compose UI, view models, platform services.
            - Hiki API: versioned, language-independent contracts.
            - Hiki Engine: engine registry and coordination.
            - Hiki Core: projects, workspaces and domain primitives.
            - Native infrastructure: C ABI, Linux environment and Debian integration.
        """.trimIndent(),
    ),
    EditorDocument(
        path = "README.md",
        title = "README.md",
        language = FileLanguage.Markdown,
        content = """
            # Hiki IDE

            One platform. One repository. One unified ecosystem.

            Hiki IDE is a native Android development environment built with Kotlin, Jetpack Compose,
            Rust and a Linux runtime. The Android application is the product; there is no browser
            edition.
        """.trimIndent(),
    ),
    EditorDocument(
        path = "build.gradle.kts",
        title = "build.gradle.kts",
        language = FileLanguage.Gradle,
        content = """
            plugins {
                alias(libs.plugins.android.application)
                alias(libs.plugins.kotlin.android)
                alias(libs.plugins.kotlin.compose)
            }

            android {
                namespace = "dev.hiki.ide"
                compileSdk = 35

                defaultConfig {
                    applicationId = "dev.hiki.ide"
                    minSdk = 34
                    targetSdk = 35
                }
            }
        """.trimIndent(),
    ),
    EditorDocument(
        path = "settings.gradle.kts",
        title = "settings.gradle.kts",
        language = FileLanguage.Gradle,
        content = """
            pluginManagement {
                repositories {
                    google()
                    mavenCentral()
                    gradlePluginPortal()
                }
            }

            dependencyResolutionManagement {
                repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
                repositories {
                    google()
                    mavenCentral()
                }
            }

            rootProject.name = "hiki-android"
        """.trimIndent(),
    ),
).associateBy { it.path }
