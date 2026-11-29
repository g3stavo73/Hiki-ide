# Editor Engine (`crates/hiki-editor-engine`)

## Purpose

Text document state for the editor: buffers, positions, edits and undo/redo. It is UI-agnostic and
is driven exclusively through the Hiki API.

## Responsibilities

- Open, close and track documents by opaque document id.
- Apply single and batch edits with deterministic revision numbers.
- Undo and redo stacks with bounded history.
- Line/column to byte-offset conversion with UTF-8 safety.

## Non-goals

- No syntax highlighting, language servers or file watching in v1.
- No UI state: selection and scroll belong to the application.

## Data model

| Type         | Description                                            |
| ------------ | ------------------------------------------------------ |
| `DocumentId` | Opaque identifier                                      |
| `Revision`   | Monotonic counter per document                         |
| `Position`   | Zero-based line and UTF-16 column (Android-compatible) |
| `Range`      | Start and end position                                 |
| `Edit`       | Range plus replacement text                            |
| `Document`   | Text, revision, undo and redo stacks                   |

## Rules

- Every applied edit increments the revision; stale edits are rejected with `stale_revision`.
- Ranges are validated against the document; out-of-range edits fail without mutating state.
- Operations are atomic: a batch either applies fully or not at all.
- UTF-16 columns match Android's text model so the app does not need its own conversion.

## Testing

Unit tests cover insertion, deletion, replacement, multi-edit batches, undo/redo, stale revisions,
out-of-range edits and non-ASCII text.
