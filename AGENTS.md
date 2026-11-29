# Agent guide

This file is for AI agents and new contributors working in the Hiki IDE monorepo.

## Ground rules

- One repository holds the whole platform. Do not create sibling repositories or vendored copies
  of a component to work around a build issue.
- Hiki IDE is a native Android product. Do not add a browser edition, web UI, WebView shell or a
  second application entry point. TypeScript stays in tooling, extensions and language bindings.
- Keep component boundaries: the Android app talks to the Hiki API, not to engine internals.
- The Hiki API contract must stay language-independent. Adding a Rust type does not change the
  public contract until the contract in `crates/hiki-api` and the SDKs agree.
- `unsafe` is denied by the workspace lint. The FFI crate and the FFI integration test opt out
  explicitly and document each block with a `SAFETY:` comment.

## Commands

Run `npm install` and `python -m pip install -e '.[dev]'` once so `hiki-dev` and the Node
tools are available. Without installing, use `PYTHONPATH=tools python -m hiki_dev <command>`.

| Task                             | Command                                    |
| -------------------------------- | ------------------------------------------ |
| Verify toolchains                | `hiki-dev doctor`                          |
| Format                           | `hiki-dev fmt`                             |
| Lint                             | `hiki-dev lint`                            |
| Test everything runnable locally | `hiki-dev test`                            |
| Rust only                        | `cargo test --workspace`                   |
| Android unit tests               | `gradle -p apps/android testDebugUnitTest` |
| TypeScript                       | `npm test --workspaces`                    |
| Python                           | `pytest`                                   |
| Affected components only         | `hiki-dev build --selective`               |

## Conventions

- Rust: `cargo fmt`, clippy pedantic, `Result` with typed errors from `thiserror`, no panics in
  library code.
- Kotlin: Jetpack Compose, immutable UI state, view models expose `StateFlow`.
- TypeScript: ESM, strict mode, no `any` in public API surface.
- Python: standard library first, type hints, `ruff` clean.
- Commits: Conventional Commits (`feat(api): ...`, `fix(editor): ...`), one logical change each.
- Every behaviour change ships with a test. Documentation-only changes do not need tests.

## Where things go

- New public API operation: `crates/hiki-api` + SDK types + `docs/architecture/components/hiki-api.md`.
- New engine: implement `hiki_engine::Engine` and register it in the engine registry.
- New extension capability: `crates/hiki-extension-engine` manifest + schema in
  `crates/hiki-extension-engine/schema/`.
- Cross-cutting decision: add an ADR in `docs/adr` before implementing.
