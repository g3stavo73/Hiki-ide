# Android application (`apps/android`)

## Purpose

The primary Hiki IDE experience on Android. Kotlin and Jetpack Compose own presentation, platform
integration and lifecycle; the platform logic stays in Rust behind the Hiki API.

## Responsibilities

- Compose UI: project browser, editor surface, extension manager.
- Android integration: intents, storage access framework, notifications, permissions.
- Lifecycle and state holders: view models exposing immutable state via `StateFlow`.
- Binding to the Hiki API through the native FFI boundary.

`HikiBridge` is the only dependency the UI receives. `InMemoryHikiBridge` keeps the app runnable
until the JNI bridge over `libhiki_ffi` is packaged; swapping it does not change the UI or view
model.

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
- Min SDK 26, target and compile SDK from `apps/android/gradle/libs.versions.toml`.

## Testing

Unit tests (`src/test`) cover view models and formatters with coroutine test dispatchers.
Instrumentation tests cover top-level screens through the Compose test rule.
