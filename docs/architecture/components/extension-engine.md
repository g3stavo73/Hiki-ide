# Extension Engine (`crates/hiki-extension-engine`)

## Purpose

Defines what an extension is, what it may do, and whether it can run on this host. Execution
mechanics are intentionally separate from this contract.

## Responsibilities

- Parse and validate extension manifests (`crates/hiki-extension-engine/schema/extension-manifest.schema.json`).
- Model permissions and refuse undeclared capabilities.
- Check host API compatibility ranges before installation.
- Track installed extensions and their enabled state.

## Manifest (v1)

```json
{
  "id": "dev.hiki.hello-world",
  "name": "Hello World",
  "version": "0.1.0",
  "publisher": "hiki",
  "api": { "min": "1.0.0", "max": "1.99.0" },
  "permissions": ["workspace.read"],
  "entry": { "kind": "typescript", "main": "dist/index.js" }
}
```

## Permission model

Permissions are declared, never implied. The engine grants only what the manifest lists and the
user approves. Unknown permissions are rejected, so a host update cannot silently widen access.

## Non-goals

- No sandbox implementation, module loader or process isolation in this crate.
- No network access, no filesystem writes.

## Rules

- Manifest ids are reverse-DNS and immutable across versions.
- Version ranges are inclusive and validated with semantic-version rules.
- Installation is idempotent per id and version; downgrades require an explicit request.

## Testing

Manifest parsing tests (valid, missing fields, unknown permissions, malformed ranges), compatibility
matrix tests and idempotent installation tests.
