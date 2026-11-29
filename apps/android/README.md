# Android application

Kotlin and Jetpack Compose application layer of Hiki IDE. The UI is stateless: screens render
immutable state and report events; view models own state and talk to `ProjectRepository`, which
caches through DataStore and writes through to a `HikiBridge`.

Projects are real directories on the device: the explorer lists them, the editor reads and writes
them, and the integrated shell runs commands inside them.

## Requirements

- JDK 21
- Android SDK with platform 36 and build tools installed
- `ANDROID_HOME` or `local.properties` pointing at the SDK

The Gradle wrapper JAR is not committed. Generate it once with a local Gradle installation:

```bash
gradle wrapper --gradle-version 8.14.8
```

Run Gradle from this directory (`apps/android`); it is a self-contained Gradle project. CI uses
`gradle/actions/setup-gradle`, which provides Gradle without the wrapper.

## Build and test

```bash
gradle assembleDebug
gradle testDebugUnitTest
gradle assembleDebugAndroidTest
gradle connectedDebugAndroidTest   # requires a device or emulator
```

## Platform baseline

- Minimum SDK 35 (Android 15), target and compile SDK 36 (Android 16).
- Resizable and orientation agnostic; the navigation suite and project grid adapt to the window.
- Edge-to-edge by default, predictive back enabled, 16 KB native page alignment for release.

## IDE features

- Explorer with lazy folders, new file, new folder, rename and delete.
- Tabbed editor with line numbers, syntax highlighting, dirty tracking and explicit save.
- Languages highlighted out of the box: Kotlin, Java, TypeScript, JavaScript, Python, Rust, Shell,
  JSON, TOML, YAML, XML and Markdown; anything else opens as plain text.
- Quick open across the workspace, fuzzy matched on the file name.
- Integrated shell that runs real commands with the project directory as its working directory.
- Build script shortcut: the play button runs `scripts/build.sh` when the project has one.

Hardware keyboard shortcuts: `Ctrl+S` save, `Ctrl+Shift+S` save all, `Ctrl+P` quick open, `Ctrl+W`
close tab, `Ctrl+B` toggle explorer and `Ctrl+J` toggle the terminal.

## Workspace storage

Each project lives in `Android/data/dev.hiki.ide/files/workspaces/<project-id>` (app-specific
external storage). No storage permission is required, and the shell and the editor address the same
files. Deleting the application data deletes the workspaces.

## Structure

```text
src/main/kotlin/dev/hiki/ide/
├── HikiApplication.kt        Process-wide dependency holder
├── AppContainer.kt           Dependency graph provided through a CompositionLocal
├── MainActivity.kt           Compose host, splash screen and theme wiring
├── data/
│   ├── ...                   HikiBridge, JSON envelope, repository and local store
│   └── workspace/            FileWorkspace, project seeding and the shell runner
├── editor/                   Language detection, syntax tokenizer and fuzzy file search
└── ui/                       Screens, view models, navigation and theme
```

## Native bridge

`InMemoryHikiBridge` keeps the application runnable today. It is replaced by a JNI bridge over
`libhiki_ffi` (`crates/hiki-ffi`), which speaks the same JSON contract; `JsonHikiBridge` already
implements that envelope, so only the `HikiTransport` changes. The UI and view models do not change
when that swap happens.
