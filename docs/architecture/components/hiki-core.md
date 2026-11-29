# Hiki Core (`crates/hiki-core`)

## Purpose

The domain model and shared primitives of the platform. Everything that describes a Hiki project,
workspace, file or identifier lives here, independent of transport and UI.

## Responsibilities

- Project and workspace model: identifiers, names, roots, settings.
- File and path primitives that are safe to move across the API boundary.
- Platform error type (`hiki_core::Error`) and result alias.
- Shared value objects: `ProjectId`, `WorkspaceId`, `LanguageId`, `ProjectKind`.
- Validation rules for names, paths and settings.

## Non-goals

- No I/O beyond validation, no Android types, no serialization format decisions beyond `serde`
  derives, no engine orchestration.

## Public surface

| Item                       | Description                                        |
| -------------------------- | -------------------------------------------------- |
| `Project`                  | Identity, name, kind, root path and workspace list |
| `Workspace`                | Named collection of project folders                |
| `ProjectId`, `WorkspaceId` | Opaque, validated identifiers                      |
| `Error`                    | Typed platform error with stable `code()` strings  |

## Rules

- Identifiers are opaque to consumers. Never parse or construct them from user input directly;
  use the provided constructors.
- Validation happens at construction. Invalid state must be unrepresentable.
- `serde` derives are part of the wire contract when the type crosses the API; changing field
  names is a breaking API change.

## Testing

Unit tests cover identifier validation, path normalisation and error codes. Property-style tests
are welcome for parsers.
