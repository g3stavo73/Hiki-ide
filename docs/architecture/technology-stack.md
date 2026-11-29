# Technology stack

Each language has a defined responsibility. Adding a language requires an ADR and a technical
justification; competing implementations of the same subsystem are not allowed.

| Language                | Responsibility                                                              | Where                          |
| ----------------------- | --------------------------------------------------------------------------- | ------------------------------ |
| Kotlin                  | Android application, native UI, platform integration, lifecycle             | `apps/android`                 |
| Jetpack Compose         | Principal UI framework                                                      | `apps/android`                 |
| Rust                    | Hiki Core, Hiki API implementation, engines, performance-sensitive services | `crates/*`                     |
| C                       | Low-level native infrastructure, stable ABI, Rust/native boundary           | `crates/hiki-ffi`              |
| Java                    | JVM interoperability, Android/JVM library compatibility                     | `apps/android` interop         |
| C++                     | Specialized native components and existing C++ libraries only               | `crates/` (justified per use)  |
| TypeScript / JavaScript | Extensions, developer tooling, automation, bindings                         | `sdk/typescript`, `extensions` |
| Python                  | Development utilities, automation, test infrastructure                      | `tools/hiki_dev`, `sdk/python` |
| Bash                    | Linux environment, Debian integration, workflow scripts                     | `tools/bootstrap.sh`, `debian` |
| XML                     | Android resources, manifests, configuration formats                         | `apps/android`                 |

## Rules

- Rust is the primary implementation language of the core and engines. C++ does not replace it.
- Kotlin owns the Android application layer; business logic belongs in Rust behind the API.
- The product interface is native Kotlin and Compose. HTML, CSS, JavaScript and WebView are not
  application UI technologies; TypeScript is limited to tooling, extensions and bindings.
- The public API contract is language-independent even though Rust implements it.
- Scripting languages are for tooling and extensions, not for core services.
- Every dependency must be license-compatible with Apache 2.0 and recorded in the component
  manifest.

## Toolchain versions

| Tool                  | Version           | Source of truth                          |
| --------------------- | ----------------- | ---------------------------------------- |
| Rust                  | stable, MSRV 1.82 | `rust-toolchain.toml`, `Cargo.toml`      |
| Node.js               | 20+               | `package.json` `engines`                 |
| Python                | 3.11+             | `pyproject.toml`                         |
| JDK                   | 17                | `apps/android/gradle/libs.versions.toml` |
| Android Gradle Plugin | 8.7               | `apps/android/gradle/libs.versions.toml` |
