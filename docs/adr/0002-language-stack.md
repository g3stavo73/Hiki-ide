# 0002. Language responsibilities and boundaries

- Status: accepted
- Date: 2026-11-29
- Deciders: Hiki maintainers

## Context

The platform spans mobile UI, performance-sensitive services, native interoperability and scripting.
Using one language everywhere is not practical: Android UI requires Kotlin, native reliability
favours Rust, and extension authoring favours TypeScript.

Without explicit boundaries, the same subsystem gets implemented twice in different languages,
creating divergent behaviour and duplicated maintenance.

## Decision

Assign each language a single area of responsibility:

- **Kotlin + Jetpack Compose**: Android application, UI, platform integration, lifecycle.
- **Rust**: Hiki Core, Hiki API implementation, engines and performance-sensitive services.
- **C**: stable ABI and low-level native boundary (`crates/hiki-ffi`).
- **Java**: JVM interoperability where direct Java APIs are required.
- **C++**: only for specialized native components or existing C++ libraries, with justification.
- **TypeScript/JavaScript**: extensions, developer tooling, automation and bindings.
- **Python**: development utilities, automation and test infrastructure.
- **Bash**: Linux environment and Debian integration.
- **XML**: Android resources and manifests.

Rust remains the primary implementation language of the core. Adding a language requires an ADR.

## Consequences

- Each subsystem has one implementation and one owner language.
- Build tooling must support several toolchains; bootstrap and CI jobs are language-specific.
- Interop boundaries (C ABI, JSON contracts) need explicit ownership and tests.
- C++ cannot quietly become a second core implementation.

## Alternatives considered

- **Kotlin-only.** Rejected: poor fit for a portable core shared with Linux and future platforms.
- **Rust-only with a native UI.** Rejected: Android UI quality and platform integration require
  Kotlin and Compose.
- **TypeScript core.** Rejected: memory footprint, startup time and native interoperability.
