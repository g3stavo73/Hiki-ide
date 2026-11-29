# Android application

Kotlin + Jetpack Compose application layer of Hiki IDE. This is the product front end: an adaptive,
single-activity IDE shell backed by the `HikiBridge` API boundary.

## Front end

The Compose UI currently provides:

- Adaptive shell: compact bottom navigation below 840dp, navigation rail plus explorer, editor and
  inspector panes above it, and a three-pane workspace on wide screens.
- Command palette with searchable file, view, build and settings commands.
- Tabbed editor with line numbers, a monospace surface, cursor tracking and a lightweight
  language-aware syntax highlighter for Kotlin, Rust, Gradle, JSON, Markdown and shell.
- Explorer with directory expansion, file filtering and changed-file markers.
- Terminal, problems and preview-build panels with an animated build progress model.
- Inspector for project metadata, Rust engine health, extensions and a source outline.
- Status bar, light/dark/system themes and Material You dynamic color on supported devices.
- Project switching and creation backed by the data layer.

The UI is stateless. `HikiApp` receives `IdeUiState` and `IdeActions`; `IdeViewModel` owns the state
and coordinates workspace operations.

## Requirements

- JDK 17 or newer
- Android SDK with platform 36 and build tools installed
- `ANDROID_HOME` or `local.properties` pointing at the SDK

The Gradle wrapper JAR is not committed. Generate it once with a local Gradle installation:

```bash
gradle wrapper --gradle-version 8.10.2
```

Run Gradle from this directory (`apps/android`); it is a self-contained Gradle project. CI uses
`gradle/actions/setup-gradle`, which provides Gradle without the wrapper.

## Build and test

```bash
gradle assembleDebug
gradle testDebugUnitTest
gradle connectedDebugAndroidTest   # requires a device or emulator
```

The repository helper exposes the same checks:

```bash
./hiki-dev test --android
```

## Structure

```text
src/main/kotlin/dev/hiki/ide/
├── HikiApplication.kt     Process-wide dependency holder
├── MainActivity.kt        Compose host and edge-to-edge setup
├── data/                  HikiBridge contract and in-memory implementation
└── ui/
    ├── HikiApp.kt         Adaptive shell
    ├── IdeTopBar.kt       Project switcher, theme and actions
    ├── IdeStatusBar.kt    Branch, cursor and language status
    ├── ExplorerPane.kt    Workspace tree and filtering
    ├── EditorPane.kt      Tabs, breadcrumb and editor host
    ├── BottomPanel.kt     Terminal, problems and build output
    ├── InspectorPane.kt   Project, engines, extensions and outline
    ├── CommandPalette.kt  Searchable command surface
    ├── NewProjectDialog.kt
    ├── IdeUiState.kt      UI state, commands and pure helpers
    ├── IdeViewModel.kt    State holder and workspace coordination
    ├── editor/            Code surface and syntax highlighter
    └── theme/             Material 3 theme, typography and shapes
```

## Native bridge

`InMemoryHikiBridge` keeps the application runnable today. It is replaced by a JNI bridge over
`libhiki_ffi` (`crates/hiki-ffi`), which speaks the same JSON contract. The UI and view model do not
change when that swap happens.

## Platform and ABI policy

`minSdk` is 35 (Android 15), and `targetSdk` and `compileSdk` are 36 (Android 16). The app is pure
Kotlin today, so it carries no native libraries. When JNI packaging lands it must ship per-ABI splits
for `arm64-v8a`, `armeabi-v7a` and `x86_64` rather than assuming every device is ARM64.
