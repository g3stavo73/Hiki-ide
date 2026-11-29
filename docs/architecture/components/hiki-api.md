# Hiki API (`crates/hiki-api`)

## Purpose

The public, versioned, language-independent contract of the platform. This is the only supported
entry point for the Android application, SDKs, tooling and specialized distributions.

## Responsibilities

- Define request and response envelopes and every operation.
- Define stable error codes and their mapping from `hiki_core::Error`.
- Define the `Handler` boundary that engine implementations satisfy.
- Publish the contract version and the capability list.

## Contract shape

```text
Request  { "api": "hiki", "version": 1, "id": "<request-id>", "op": { ... } }
Response { "api": "hiki", "version": 1, "id": "<request-id>", "status": "ok", "result": { ... } }
Error    { "api": "hiki", "version": 1, "id": "<request-id>", "status": "error", "error": { "code", "message" } }
```

Operations are tagged enums so that every language can implement them without Rust knowledge.
The JSON schema in `crates/hiki-api/schema/hiki-api.schema.json` mirrors this contract and is validated in CI.

## Operations (v1)

| Operation              | Request                      | Response                        |
| ---------------------- | ---------------------------- | ------------------------------- |
| `system_capabilities`  | –                            | API version, engine descriptors |
| `project_create`       | name, kind, root             | project                         |
| `project_list`         | –                            | projects                        |
| `project_get`          | project id                   | project                         |
| `document_open`        | project id, path             | document id, text, revision     |
| `document_apply_edits` | document id, revision, edits | new revision                    |
| `extension_install`    | manifest                     | extension id, status            |

## Compatibility

- Additive fields and new operations are minor changes.
- Removing a field, changing a type or changing semantics requires a new major `version` and an ADR.
- Unknown operations and unknown fields fail request deserialization and return `protocol_error`,
  so contract drift is caught early.

## Non-goals

- No business logic beyond dispatch and mapping. Engines implement behaviour.
- No transport assumptions: in-process, FFI and future IPC all carry the same envelopes.

## Testing

Round-trip serialization tests for every operation, golden JSON fixtures beside the schema, and
compatibility tests that assert the published version.
