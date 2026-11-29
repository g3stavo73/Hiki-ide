# Linux environment (`linux`)

## Purpose

Provide the reproducible Debian-based development environment that builds and runs Hiki, and the
packaging that turns the workspace into installable artifacts.

## Responsibilities

- `scripts/bootstrap.sh`: install toolchains (Rust, Node, Python, JDK, Android SDK, native build
  tools) idempotently.
- `scripts/build.sh`: build every component, with `--selective` support.
- `scripts/test.sh`: run the full test suite.
- Root `debian/`: Debian packaging for the FFI library and development files (the source
  package must live at the workspace root to build the Rust workspace).
- Shell completion and environment defaults for the Hiki CLI.

## Rules

- Scripts are POSIX-friendly `bash` with `set -euo pipefail`, quoted variables and no implicit
  network calls beyond documented package installs.
- Every script supports `--help` and `--dry-run` where it mutates state.
- No script writes outside the workspace unless it is a documented package installation and the user
  passed `--yes`.
- Debian packaging must not vendor dependencies that violate Apache 2.0 compatibility.

## Testing

`bash -n` and `shellcheck` run in CI for every script. Packaging is built in a container job and
installed into a clean image to verify the file list and the C header installation.
