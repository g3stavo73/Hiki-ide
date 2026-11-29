# Architecture overview

Hiki IDE is layered. Each layer depends only on the layers below it, and the public boundary is the
Hiki API.

```text
┌──────────────────────────────────────────────────────────────────────┐
│ apps/android            Kotlin + Jetpack Compose UI, Android platform │
├──────────────────────────────────────────────────────────────────────┤
│ SDKs                    TypeScript (extensions, tooling), Python      │
│                         (automation, tests), Rust (hiki-sdk)          │
├──────────────────────────────────────────────────────────────────────┤
│ Hiki API                Versioned, language-independent contracts     │
├──────────────────────────────────────────────────────────────────────┤
│ Hiki Engine             Engine registry, coordination, capabilities   │
│   ├── Editor Engine     Buffers, edits, undo/redo                     │
│   └── Extension Engine  Manifests, permissions, compatibility         │
├──────────────────────────────────────────────────────────────────────┤
│ Hiki Core               Projects, workspaces, domain primitives       │
├──────────────────────────────────────────────────────────────────────┤
│ Native infrastructure   C ABI (hiki-ffi), Linux environment           │
└──────────────────────────────────────────────────────────────────────┘
```

## Components

| Component        | Path                           | Depends on                            |
| ---------------- | ------------------------------ | ------------------------------------- |
| Hiki Core        | `crates/hiki-core`             | nothing                               |
| Editor Engine    | `crates/hiki-editor-engine`    | core                                  |
| Extension Engine | `crates/hiki-extension-engine` | core                                  |
| Hiki Engine      | `crates/hiki-engine`           | core, editor-engine, extension-engine |
| Hiki API         | `crates/hiki-api`              | core, engine                          |
| Rust SDK         | `crates/hiki-sdk`              | api, core                             |
| Native FFI       | `crates/hiki-ffi`              | api, core                             |
| TypeScript SDK   | `sdk/typescript`               | API contract (JSON)                   |
| Python SDK       | `sdk/python`                   | API contract (JSON)                   |
| Android app      | `apps/android`                 | API contract (via FFI/JNI)            |

Dependency direction is enforced: lower layers never import higher layers, and the Android
application never links engine internals directly.

## Public boundary

The Hiki API is the only supported entry point for platform consumers:

- Every operation is described by a versioned request/response contract in `crates/hiki-api` and
  mirrored in `crates/hiki-api/schema/hiki-api.schema.json` and the SDK type definitions.
- Contracts are transport-neutral. In-process calls, the C ABI and future local IPC carry the same
  messages.
- Consumers in any supported language use generated or hand-written bindings; they do not need to
  write Rust.
- Additive changes are backward compatible within a major version. Removing or re-typing a field
  requires a new major contract version and an ADR.

## Cross-cutting rules

- **Errors** are typed. `hiki-core::Error` is the platform error; the API maps it to stable codes.
- **Identifiers** are opaque strings owned by the core, never parsed by consumers.
- **State** lives in the core. UI and SDK objects are views over API results, not parallel models.
- **Concurrency**: engines are `Send + Sync`; the API layer owns serialization at the boundary.
- **No panics across boundaries.** The FFI crate catches unwinds; the API returns errors.

## Selective builds

Components are independent Cargo packages, npm workspaces and a single Gradle module. CI builds and
tests only affected components on pull requests and the whole workspace on the default branch. See
`tools/hiki_dev` for the affected-path mapping.
