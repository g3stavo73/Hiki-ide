# SDKs

## Purpose

Give developers in supported languages first-class access to the Hiki API without writing Rust.
Three SDKs ship in the monorepo and are versioned with the platform.

| SDK        | Path              | Language   | Audience                                  |
| ---------- | ----------------- | ---------- | ----------------------------------------- |
| Rust       | `crates/hiki-sdk` | Rust       | Native integrations, tests, FFI consumers |
| TypeScript | `sdk/typescript`  | TypeScript | Extensions, tooling, automation           |
| Python     | `sdk/python`      | Python     | Automation, test infrastructure           |

## Shared contract

All SDKs implement the same model:

```text
Client -> Transport -> Request -> Hiki API -> Response -> Client
```

- `Transport` is an interface: in-process (tests), C ABI (native hosts), future local IPC.
- Requests and responses use the envelopes defined in `hiki-api`.
- Errors surface as typed exceptions/errors carrying the stable API error code.
- SDKs never reimplement platform logic; they serialize, transport and deserialize.

## Rules

- Adding an operation means updating the Rust contract, the JSON schema and all SDKs together.
- SDKs stay dependency-light: Rust uses the workspace crates, TypeScript has no runtime
  dependencies, Python uses the standard library.
- Public surfaces are documented and covered by tests that run against a fake transport.
- Version numbers match the platform release.

## Testing

Each SDK has unit tests for request encoding, response decoding, error mapping and version
negotiation. The same behaviours are covered in all three languages, so a contract change is
visible in each SDK.
