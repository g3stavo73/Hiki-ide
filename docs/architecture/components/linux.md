# Linux environment (`tools`, `debian`)

## Purpose

Provide the reproducible Debian-based development environment that builds and runs Hiki, and the
packaging that turns the C ABI into an installable artifact.

## Responsibilities

- `tools/bootstrap.sh`: install toolchains (Rust, Node, Python, JDK, Android SDK, native build
  tools) idempotently.
- `tools/hiki_dev`: the single build, test, lint and format entry point. It replaces the former
  per-task shell wrappers.
- Root `debian/`: Debian packaging for the FFI library and development files (the source package
  must live at the workspace root to build the Rust workspace).

## Rules

- Scripts are POSIX-friendly `bash` with `set -euo pipefail`, quoted variables and no implicit
  network calls beyond documented package installs.
- Scripts support `--help` and `--dry-run` where they mutate state.
- No script writes outside the workspace unless it is a documented package installation and the user
  passed `--yes`.
- Debian packaging must not vendor dependencies that violate Apache 2.0 compatibility.

## Testing

`bash -n` and `shellcheck` run in CI for every script in `tools/`. Packaging is built in a container
job and installed into a clean image to verify the file list and the C header installation.
