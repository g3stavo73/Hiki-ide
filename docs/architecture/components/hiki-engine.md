# Hiki Engine (`crates/hiki-engine`)

## Purpose

Coordination layer. It owns the registry of engines, their lifecycle and capability reporting, and
routes API operations to the component that implements them.

## Responsibilities

- `Engine` trait: identifier, version, capabilities, health.
- `EngineRegistry`: registration, lookup and duplicate detection.
- Dispatch of API requests to the right engine.
- Aggregate health and capability snapshots for the API.

## Non-goals

- It does not implement editing or extension logic; those are separate engines.
- It does not know about Android, networking or persistence.

## Public surface

| Item               | Description                                      |
| ------------------ | ------------------------------------------------ |
| `Engine`           | Trait implemented by every engine                |
| `EngineDescriptor` | Static metadata: id, name, version, capabilities |
| `EngineRegistry`   | Registration and lookup                          |
| `EngineError`      | Typed coordination errors                        |

## Rules

- Engines are registered once; duplicates are an error, not a silent override.
- Every engine is `Send + Sync` and stateless at the registry level. State belongs to the engine
  implementation.
- The registry is deterministic: capability listings are sorted by engine id.

## Testing

Registry tests cover registration, duplicate detection, sorted listings and health aggregation.
