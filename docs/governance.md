# Governance

## Authority

This repository is the authoritative location for Hiki source code, specifications, decisions,
tests and standards. Discussions that change the platform happen in issues; decisions are recorded
as ADRs in `docs/adr`.

## Roles

- **Maintainers** merge changes, manage releases and own the roadmap.
- **Component owners** review changes in their area and are listed in `.github/CODEOWNERS`.
- **Contributors** submit issues and pull requests under `CONTRIBUTING.md`.

## Decision making

1. Proposals start as an issue describing the problem, constraints and alternatives.
2. Cross-cutting or contract-changing proposals require an ADR. ADRs are merged before the
   implementation.
3. Maintainers seek rough consensus. If consensus fails, maintainers decide and record the
   rationale in the ADR.

## Compatibility policy

- The Hiki API follows semantic versioning. Additive changes are minor; breaking changes require a
  major version and a migration note.
- Extensions declare the host API version range they support. The Extension Engine refuses
  incompatible extensions with a clear error.
- Internal Rust crates are versioned together and are not a stable public API.

## Releases

- Releases are cut from the default branch with a signed tag: `vMAJOR.MINOR.PATCH`.
- Release notes are generated from Conventional Commits and reviewed by maintainers.
- The Android application, crates and SDKs are released together with a shared version.

## Forks and specialized distributions

Forks are welcome. A specialized distribution must keep the Apache 2.0 license, preserve
attribution, and must not present itself as the official Hiki IDE release.
