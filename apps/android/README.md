# Android application

Kotlin + Jetpack Compose application layer of Hiki IDE. The UI is stateless: `HikiApp` renders
`ProjectsUiState` and reports events; `ProjectsViewModel` owns state and talks to a `HikiBridge`.

## Requirements

- JDK 17
- Android SDK with platform 35 and build tools installed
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

## Structure

```text
src/main/kotlin/dev/hiki/ide/
├── HikiApplication.kt     Process-wide dependency holder
├── MainActivity.kt        Compose host
├── data/                  HikiBridge and its in-memory implementation
└── ui/                    Screen, view model, theme
```

## Native bridge

`InMemoryHikiBridge` keeps the application runnable today. It is replaced by a JNI bridge over
`libhiki_ffi` (`crates/hiki-ffi`), which speaks the same JSON contract. The UI and view model do not
change when that swap happens.
