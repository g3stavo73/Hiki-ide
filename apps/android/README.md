# Android application

Kotlin and Jetpack Compose application layer of Hiki IDE. The UI is stateless: screens render
immutable state and report events; view models own state and talk to `ProjectRepository`, which
caches through DataStore and writes through to a `HikiBridge`.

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

## Structure

```text
src/main/kotlin/dev/hiki/ide/
├── HikiApplication.kt        Process-wide dependency holder
├── AppContainer.kt           Dependency graph provided through a CompositionLocal
├── MainActivity.kt           Compose host, splash screen and theme wiring
├── data/                     HikiBridge, JSON envelope, repository and local store
└── ui/                       Screens, view models, navigation and theme
```

## Native bridge

`InMemoryHikiBridge` keeps the application runnable today. It is replaced by a JNI bridge over
`libhiki_ffi` (`crates/hiki-ffi`), which speaks the same JSON contract; `JsonHikiBridge` already
implements that envelope, so only the `HikiTransport` changes. The UI and view models do not change
when that swap happens.
