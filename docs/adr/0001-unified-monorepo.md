# 0001. Develop Hiki IDE as a unified monorepo

- Status: accepted
- Date: 2026-11-29
- Deciders: Hiki maintainers

## Context

Hiki IDE consists of an Android application, a Rust core, several engines, a public API, SDKs, native
infrastructure, a Linux environment and tooling. These components change together: an API change
needs SDK updates, engine changes need app updates, and a release must ship a compatible set.

Splitting them into separate repositories would require version coordination, cross-repository pull
requests, duplicated CI configuration and vendored copies to test integration. It would also make
atomic changes across components impractical.

## Decision

Develop, test and release the entire platform from one Git monorepository. Every component keeps its
own directory, build manifest and tests, but shares one history, one CI pipeline and one release
process.

## Consequences

- Cross-component changes are atomic and reviewable in one pull request.
- A single CI pipeline can validate integration as well as isolated components.
- The repository grows large; clone size and CI time must be managed with selective builds.
- Contributors need a heavier local toolchain; `linux/scripts/bootstrap.sh` and `hiki-dev doctor`
  reduce the setup cost.
- Access control is repository-wide; component-level ownership is expressed with `CODEOWNERS`
  rather than separate repositories.

## Alternatives considered

- **Polyrepo with published packages.** Rejected: version skew and cross-repository changes outweigh
  isolation benefits at this stage.
- **Monorepo with git submodules.** Rejected: submodules reintroduce independent histories and are
  error-prone for contributors.
- **Hybrid: core repo plus separate app repo.** Rejected: the app is the primary consumer of every
  core change, so it must be tested in the same pipeline.
