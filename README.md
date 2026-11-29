# Hiki IDE

<p align="center">
  <img src="docs/brand/hiki-mark.svg" alt="Hiki IDE mark" width="112" />
</p>

Hiki IDE is an open-source Android development platform. The Android application, the Hiki API,
the Hiki Core, the editor and extension engines, the SDKs, the Linux development environment and
all supporting tooling live in this single repository and evolve together.

> One platform. One repository. One unified ecosystem.

## What is in this repository

| Area                | Path                           | Language                | Responsibility                                                 |
| ------------------- | ------------------------------ | ----------------------- | -------------------------------------------------------------- |
| Android application | `apps/android`                 | Kotlin, Jetpack Compose | User interface, Android platform integration, lifecycle        |
| Hiki Core           | `crates/hiki-core`             | Rust                    | Projects, workspaces, domain model, shared primitives          |
| Hiki API            | `crates/hiki-api`              | Rust                    | Versioned, language-independent service contracts              |
| Hiki Engine         | `crates/hiki-engine`           | Rust                    | Engine registry, coordination, health and capability reporting |
| Editor Engine       | `crates/hiki-editor-engine`    | Rust                    | Document buffers, edits, undo/redo                             |
| Extension Engine    | `crates/hiki-extension-engine` | Rust                    | Extension manifests, permissions, compatibility                |
| Rust SDK            | `crates/hiki-sdk`              | Rust                    | Ergonomic client over the Hiki API                             |
| Native FFI          | `crates/hiki-ffi`              | C, Rust                 | Stable C ABI for non-Rust consumers                            |
| TypeScript SDK      | `sdk/typescript`               | TypeScript              | Extension authoring and tooling client                         |
| Python SDK          | `sdk/python`                   | Python                  | Automation and test client                                     |
| Extensions          | `extensions`                   | TypeScript              | Example and first-party extensions                             |
| Linux environment   | `tools`, `debian`              | Bash, Debian packaging  | Bootstrap script and Debian packaging                          |
| Tooling             | `tools/hiki_dev`               | Python                  | Monorepo task runner and checks                                |
| Architecture        | `docs`                         | Markdown                | Charter, specifications, decisions                             |
| Brand               | `docs/brand`                   | SVG                     | Mark, lockups, palette and usage rules                         |

## Quick start

Requirements: Rust (stable, see `rust-toolchain.toml`), Node.js 20+, Python 3.11+, JDK 17 and the
Android SDK for the application module, plus `bash` for the Linux environment.

```bash
# Rust workspace: build, test, lint
cargo build --workspace
cargo test --workspace
cargo clippy --workspace --all-targets -- -D warnings

# TypeScript SDK and extensions
npm install
npm run build --workspaces
npm test --workspaces

# Python tooling and SDK
python -m pip install -e '.[dev]'
hiki-dev doctor
pytest

# Android application (requires JDK 17 and the Android SDK)
gradle -p apps/android assembleDebug
gradle -p apps/android testDebugUnitTest
```

`hiki-dev` is the preferred entry point because it runs the same commands CI runs:

```bash
hiki-dev doctor            # verify toolchains and repository layout
hiki-dev fmt --check       # rustfmt, prettier and ruff formatting
hiki-dev lint              # clippy, ruff, tsc and markdownlint
hiki-dev test              # cargo test, npm test and pytest
hiki-dev build --selective # build only components affected by changed paths
```

## Android front end

The Compose application is an adaptive IDE rather than a project browser. It includes a compact
bottom-navigation layout and a wide rail/explorer/editor/inspector workspace, a searchable command
palette, a tabbed code editor with line numbers and language-aware syntax highlighting, explorer
filtering, terminal/problems/build panels, engine and extension inspection, a source outline, theme
modes and Material You dynamic color. Workspace data and preview builds currently come from the
in-memory bridge; the same UI boundary is ready for the JNI-backed `libhiki_ffi` bridge.

See [`apps/android/README.md`](apps/android/README.md) for the front-end architecture and build
commands.

## Repository principles

- **Android is the product.** Hiki IDE ships as a native Kotlin and Jetpack Compose application.
  There is no browser edition; TypeScript serves extensions and tooling.
- **One platform.** Components share contracts and a lifecycle; a change is evaluated against the
  whole ecosystem.
- **Modular by design.** Every component keeps its own boundaries, tests and interfaces.
- **Selective builds.** Components build and test independently; the full workspace build stays
  possible and is exercised by CI.
- **Language-independent API.** The Hiki API contract is not tied to Rust, even though Rust is its
  primary implementation.
- **Open ecosystem.** Extensions add functionality; specialized distributions may fork this
  repository or build on it, within the Apache License 2.0 terms.

## Documentation

- [Architecture overview](docs/architecture/overview.md)
- [Monorepo charter](docs/architecture/charter.md)
- [Technology stack](docs/architecture/technology-stack.md)
- [Component specifications](docs/architecture/components/README.md)
- [Brand assets and palette](docs/brand/README.md)
- [Architecture decision records](docs/adr/README.md)
- [Contributing](CONTRIBUTING.md)
- [Governance](docs/governance.md)

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).
