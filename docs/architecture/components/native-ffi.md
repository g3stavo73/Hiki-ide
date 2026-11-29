# Native FFI (`crates/hiki-ffi`)

## Purpose

A small, stable C ABI that lets Kotlin/JNI, C, C++ and other native hosts call the Hiki API without
linking Rust crates or knowing Rust types.

## Exported surface

| Function                               | Description                                       |
| -------------------------------------- | ------------------------------------------------- |
| `hiki_abi_version()`                   | Returns the C ABI version                         |
| `hiki_api_version()`                   | Returns the Hiki API major version                |
| `hiki_dispatch(request, out_response)` | Handles a JSON request, allocates a JSON response |
| `hiki_string_free(string)`             | Frees a string allocated by the library           |

Ownership rules: the library allocates every returned string; the caller frees it exactly once with
`hiki_string_free`. Null pointers are rejected and produce a JSON error response.

## Safety

- Every `extern "C"` function validates pointers and lengths.
- Unwinds never cross the boundary: calls run inside `catch_unwind` and map panics to a
  `panic` error code.
- No global mutable state; the dispatcher creates a request-scoped handler.
- `unsafe` is permitted only in this crate, with a `SAFETY:` comment on every block.

## Header

`crates/hiki-ffi/include/hiki.h` is the single source of truth for hosts. It is installed by the
Linux packaging and consumed by the Android JNI bridge.

## Testing

Rust tests call the exported functions through the ABI, including null pointers, malformed JSON,
empty strings and repeated free-safety patterns. A C smoke test builds against the header in CI.
