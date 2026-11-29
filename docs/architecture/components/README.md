# Component specifications

Each component owns one responsibility and one boundary. Specifications are normative: a change that
alters a public surface must update the matching document in the same pull request.

| Component           | Specification                              | Crate / package                            |
| ------------------- | ------------------------------------------ | ------------------------------------------ |
| Android application | [android.md](android.md)                   | `apps/android`                             |
| Hiki Core           | [hiki-core.md](hiki-core.md)               | `hiki-core`                                |
| Hiki API            | [hiki-api.md](hiki-api.md)                 | `hiki-api`                                 |
| Hiki Engine         | [hiki-engine.md](hiki-engine.md)           | `hiki-engine`                              |
| Editor Engine       | [editor-engine.md](editor-engine.md)       | `hiki-editor-engine`                       |
| Extension Engine    | [extension-engine.md](extension-engine.md) | `hiki-extension-engine`                    |
| SDKs                | [sdk.md](sdk.md)                           | `hiki-sdk`, `sdk/typescript`, `sdk/python` |
| Native FFI          | [native-ffi.md](native-ffi.md)             | `crates/hiki-ffi`                          |
| Linux environment   | [linux.md](linux.md)                       | `tools`, `debian`                          |

## Boundary checklist

When adding or changing a component, confirm:

1. It depends only on lower layers in the [overview](../overview.md).
2. It has its own tests and can be built alone.
3. Its public surface is documented here and, if it is part of the API, in
   [hiki-api.md](hiki-api.md).
4. It introduces no competing implementation of an existing subsystem.
5. It compiles with the workspace lints and passes `hiki-dev lint`.
