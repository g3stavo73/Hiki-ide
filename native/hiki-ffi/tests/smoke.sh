#!/usr/bin/env bash
# Builds the C ABI and runs the C smoke test against the shared library.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
readonly ROOT
readonly BINARY="${ROOT}/target/hiki-ffi-smoke"

cargo build -p hiki-ffi --manifest-path "${ROOT}/Cargo.toml"
cc -std=c11 -Wall -Wextra -Werror \
    -I "${ROOT}/native/hiki-ffi/include" \
    "${ROOT}/native/hiki-ffi/tests/smoke.c" \
    -L "${ROOT}/target/debug" -lhiki_ffi \
    -o "${BINARY}"
LD_LIBRARY_PATH="${ROOT}/target/debug${LD_LIBRARY_PATH:+:${LD_LIBRARY_PATH}}" "${BINARY}"
echo "hiki-ffi smoke test: ok"
