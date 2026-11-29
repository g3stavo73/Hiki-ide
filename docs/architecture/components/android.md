# Android application (`apps/android`)

## Purpose

The primary Hiki IDE experience on Android. Kotlin and Jetpack Compose own presentation, platform
integration and lifecycle; the platform logic stays in Rust behind the Hiki API.

## Responsibilities

- Compose UI: adaptive workspace shell, code editor, inspector and extension manager.
- Android integration: intents, storage access framework, notifications, permissions.
- Lifecycle and state holders: view models exposing immutable state via `StateFlow`.
- Binding to the Hiki API through the native FFI boundary.

`HikiBridge` is the only dependency the UI receives. `InMemoryHikiBridge` keeps the app runnable
until the JNI bridge over `libhiki_ffi` is packaged; swapping it does not change the UI or view
model.

## Current implementation

Implemented: single-activity adaptive Compose shell with compact bottom navigation and expanded
rail/explorer/editor/inspector panes, project switching and creation, command palette, tabbed code
editor with line numbers and language-aware syntax highlighting, explorer filtering, terminal,
problems and preview-build panels, engine and extension inspector, source outline, light/dark/system
themes, dynamic color, status bar, brand theme and launcher icon. `HikiBridge` is backed by
`InMemoryHikiBridge`, so projects do not survive process death.

Not yet implemented: JNI bridge and native library packaging, real Gradle/JNI build execution,
terminal process transport, extension host execution, project persistence and multi-ABI native
artifacts.

## Non-goals

- No business logic that belongs to the core or engines.
- No direct file parsing, project model duplication or editor buffer implementation.
- No engine internals: only the API contract is visible.

## Structure

```text
apps/android/src/main/kotlin/dev/hiki/ide/
├── HikiApplication.kt      Application entry point and dependency holder
├── MainActivity.kt         Hosts the Compose tree
├── data/                   HikiBridge boundary and its implementations
└── ui/                     Composables, view models, theme
```

## Rules

- UI state is immutable data classes; composables are pure functions of that state.
- Long-running work happens off the main thread; view models expose `StateFlow`.
- Every new screen has a preview and a unit test for its state holder.
- Strings live in `res/values/strings.xml`; no hard-coded user-facing text.
- Min SDK 35 (Android 15); target and compile SDK are 36 (Android 16) and are set in
  `apps/android/build.gradle.kts`.
- Native packaging must target `arm64-v8a`, `armeabi-v7a` and `x86_64`; do not assume ARM64 only.

## Testing

Unit tests (`src/test`) cover view models and formatters with coroutine test dispatchers.
Instrumentation tests cover top-level screens through the Compose test rule.
