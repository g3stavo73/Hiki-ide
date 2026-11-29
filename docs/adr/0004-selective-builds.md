# 0004. Component boundaries and selective builds

- Status: accepted
- Date: 2026-11-29
- Deciders: Hiki maintainers

## Context

A monorepo makes coordinated change easy but makes every CI run expensive if everything always
builds. Contributors should not wait for the Android build to validate a Rust change, and the
Android app should not compile engine internals.

## Decision

Keep strict component boundaries and build selectively:

- Each component is a separate Cargo package, npm workspace or the single Gradle module.
- Dependencies only point downwards: `core` <- engines <- `api` <- SDKs/hosts.
- `tools/hiki_dev` maps changed paths to affected components and runs only their checks on pull
  requests.
- The default branch and release candidates run the full workspace build and test matrix.

## Consequences

- Pull request feedback stays fast for localized changes.
- Boundary violations surface as build failures rather than architecture drift.
- The path-to-component map must be maintained when components are added.
- Some integration failures only appear in the full build, so the default branch remains the
  authoritative gate.

## Alternatives considered

- **Always build everything.** Rejected: slow feedback and wasted CI capacity.
- **Bazel or Nx for fine-grained caching.** Deferred: extra tooling complexity before the build
  graph is stable. Revisit when the number of components grows.
- **No explicit boundaries, rely on review.** Rejected: boundaries erode without enforcement.
