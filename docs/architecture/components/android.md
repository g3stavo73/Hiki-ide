# Android application (`apps/android`)

## Purpose

The primary Hiki IDE experience on Android. Kotlin and Jetpack Compose own presentation, platform
integration and lifecycle; platform logic stays in Rust behind the Hiki API.

## Platform baseline

| Property    | Value                                             |
| ----------- | ------------------------------------------------- |
| Minimum SDK | 35 (Android 15)                                   |
| Target SDK  | 36 (Android 16)                                   |
| Compile SDK | 36                                                |
| JDK         | 21                                                |
| Kotlin      | 2.4, with the Compose compiler plugin             |
| UI          | Jetpack Compose with Material 3 (`material3` 1.4) |

Android 15 is the floor: the application relies on enforced edge-to-edge, the predictive back
contract and 16 KB native page alignment. Android 16 is the reference platform: the app is
resizable, orientation agnostic and adaptive from phone to tablet, foldable and desktop windowing.

## Responsibilities

- Compose UI: project browser, IDE workspace (file explorer, tabbed editor, integrated shell),
  settings.
- Adaptive presentation: short navigation bar on phones, wide navigation rail on large screens.
- Android integration: splash screen, edge-to-edge insets, clipboard, haptics, predictive back.
- Lifecycle and state holders: view models exposing immutable state via `StateFlow`.
- Binding to the Hiki API through the native FFI boundary, with an offline-first local cache.
- Real workspace editing: projects are directories on the device, every save writes the file back,
  and the integrated shell runs commands in the same directory.

## Non-goals

- No business logic that belongs to the core or engines.
- No compiler or language server in the app process: the shell runs build scripts, the Hiki API
  owns platform semantics.
- No engine internals: only the API contract is visible.

## Structure

```text
apps/android/src/main/kotlin/dev/hiki/ide/
├── HikiApplication.kt        Application entry point
├── AppContainer.kt           Manual dependency graph and CompositionLocal
├── MainActivity.kt           Edge-to-edge Compose host, splash screen, theme
├── data/
│   ├── HikiBridge.kt         API boundary and project payload
│   ├── JsonHikiBridge.kt     JSON envelope over the FFI transport
│   ├── InMemoryHikiBridge.kt Runnable fallback
│   ├── ProjectRepository.kt  Offline-first cache with write-through
│   ├── local/                DataStore cache and user settings
│   └── workspace/            FileWorkspace, project directories and the shell runner
├── editor/                   Language detection, syntax tokenizer and fuzzy file search
└── ui/
    ├── HikiApp.kt            NavigationSuiteScaffold and type-safe NavHost
    ├── AppViewModel.kt       Applies settings to the window theme
    ├── navigation/           `@Serializable` destinations
    ├── projects/             Project grid, create sheet and view model
    ├── editor/               IDE screen, view model, editor, explorer and terminal components
    ├── settings/             Theme, dynamic colour and motion settings
    ├── components/           Shared cards and sheets
    └── theme/                Colour, type, shape and motion tokens
```

## State and data flow

`HikiBridge` speaks the language-independent Hiki API. `InMemoryHikiBridge` keeps the application
runnable until the JNI shim over `libhiki_ffi` is packaged; `JsonHikiBridge` already encodes the
request/response envelopes, so the swap is a transport change only.

`ProjectRepository` is offline-first: the DataStore cache feeds the UI, `refresh` reconciles it with
the platform and `createProject` writes through to both sides. Failures keep the cached list and
surface a retryable error.

The IDE workspace is real storage, not a mock. `WorkspaceRepository` maps each project id to a
directory under the app-specific external files directory; `FileWorkspace` performs the reads,
writes, renames, deletes and text search inside that root and rejects paths that escape it.
`ShellCommandRunner` executes `/system/bin/sh -c` with the workspace as the working directory, so
the integrated terminal sees exactly the files the editor writes, with the app sandbox as the
privilege boundary.

`EditorViewModel` publishes one immutable `EditorUiState` per operation: tree, open tabs, active
buffer, terminal transcript and dialogs all update together. `SyntaxTokenizer` turns the active
buffer into colour spans behind a `VisualTransformation`, which keeps cursor offsets intact.

View models expose `StateFlow` with `SharingStarted.WhileSubscribed(5_000)`. One-off effects travel
on a `Channel` exposed as `Flow` or a `message` field consumed by the snackbar. The project query and
kind filter survive process death through `SavedStateHandle`.

## Modern Android features in use

- Type-safe Navigation Compose routes declared as `@Serializable` destinations.
- `NavigationSuiteScaffold` for adaptive navigation and `GridCells.Adaptive` for the project grid.
- Material 3 Expressive motion: spring-based container transitions, switchable in settings.
- Material You dynamic colour, with light, dark and system modes persisted in DataStore.
- Predictive back, edge-to-edge insets, per-app locale config and the splash screen API.
- Line-numbered code editor with syntax highlighting for Kotlin, Java, TypeScript, JavaScript,
  Python, Rust, Shell, JSON, TOML, YAML, XML and Markdown, plus dirty tracking and explicit save.
- Quick open (`Ctrl+P`), save (`Ctrl+S`), save all (`Ctrl+Shift+S`), close tab (`Ctrl+W`), explorer
  (`Ctrl+B`) and terminal (`Ctrl+J`) for hardware keyboards.
- Integrated shell with command history in the transcript, output/error colouring, stop and clear.
- File management from the explorer: new file, new folder, rename and delete.
- 16 KB native page alignment and R8 full mode with resource shrinking for release builds.
- kotlinx.serialization for the Hiki API envelope and the local project cache.

## Rules

- UI state is immutable data classes; composables are pure functions of that state.
- Long-running work happens off the main thread; view models expose `StateFlow`.
- Every new screen has a preview and a unit test for its state holder.
- Strings live in `res/values/strings.xml`; no hard-coded user-facing text.
- Minimum SDK 35, target and compile SDK from `apps/android/build.gradle.kts`.

## Testing

Unit tests (`src/test`) cover view models, the repository and the JSON bridge with coroutine test
dispatchers. Instrumentation tests (`src/androidTest`) cover top-level screens through the Compose
test rule.
