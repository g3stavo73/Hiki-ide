#!/usr/bin/env bash
# Runs the full Hiki test suite.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
readonly ROOT
ANDROID=false
DRY_RUN=false

usage() {
    cat <<'USAGE'
Usage: test.sh [--android] [--dry-run]

Runs cargo test, npm test and pytest. With --android, also runs Android unit tests when Gradle and
the Android SDK are available.
USAGE
}

for argument in "$@"; do
    case "${argument}" in
        --android) ANDROID=true ;;
        --dry-run) DRY_RUN=true ;;
        --help | -h)
            usage
            exit 0
            ;;
        *)
            echo "unknown argument: ${argument}" >&2
            usage >&2
            exit 2
            ;;
    esac
done

arguments=(test)
if [[ "${ANDROID}" == true ]]; then
    arguments+=(--android)
fi
if [[ "${DRY_RUN}" == true ]]; then
    arguments+=(--dry-run)
fi

cd "${ROOT}"
PYTHONPATH="${ROOT}/tools/dev/src" python3 -m hiki_dev "${arguments[@]}"
