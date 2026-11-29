# 0003. Language-independent Hiki API contract

- Status: accepted
- Date: 2026-11-29
- Deciders: Hiki maintainers

## Context

Rust implements the Hiki API, but consumers include Kotlin, TypeScript and Python. Exposing Rust
types directly would force every consumer to understand Rust ownership, generate unstable bindings
and rebuild whenever an internal type changes.

Extensions and specialized distributions also need a contract that outlives any single host
implementation.

## Decision

Define the public API as a versioned, transport-neutral JSON contract:

- Request and response envelopes carry `api`, `version`, `id` and a tagged `op`/`result`.
- The contract is implemented in `crates/hiki-api`, mirrored in `crates/hiki-api/schema/hiki-api.schema.json`, and
  hand-written in the SDKs.
- Transports (in-process, C ABI, future local IPC) carry the same messages without altering them.
- Error codes are stable strings owned by the contract, not Rust enum names.
- Compatibility is additive within a major version; breaking changes require a new version and an
  ADR.

## Consequences

- Any language can consume Hiki services without writing Rust.
- Serialization cost exists at every boundary; large payloads must be paged or streamed in future
  revisions.
- The contract is validated by golden fixtures and cross-SDK tests, catching drift early.
- Rust internals can evolve without breaking consumers as long as the contract holds.

## Alternatives considered

- **Expose Rust types via `cdylib` + `bindgen`.** Rejected: unstable ABI, language lock-in, poor fit
  for TypeScript and Python.
- **gRPC/protobuf as the primary contract.** Deferred: adds a code-generation dependency and
  runtime; JSON is simpler for extensions and tooling. Revisit if streaming requirements grow.
- **Per-language hand-written APIs without a shared contract.** Rejected: guaranteed drift.
