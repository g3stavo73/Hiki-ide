#!/usr/bin/env bash
# Builds every Hiki component, or only those affected by recent changes.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
readonly ROOT
SELECTIVE=false
SINCE="origin/main"
DRY_RUN=false

usage() {
    cat <<'USAGE'
Usage: build.sh [--selective] [--since REF] [--dry-run]

Builds the platform through hiki-dev. With --selective, only components affected by changes since
REF (default: origin/main) are built.
USAGE
}

while [[ "$#" -gt 0 ]]; do
    case "$1" in
        --selective) SELECTIVE=true ;;
        --since)
            SINCE="${2:?--since requires a git revision}"
            shift
            ;;
        --dry-run) DRY_RUN=true ;;
        --help | -h)
            usage
            exit 0
            ;;
        *)
            echo "unknown argument: $1" >&2
            usage >&2
            exit 2
            ;;
    esac
    shift
done

hiki_dev() {
    PYTHONPATH="${ROOT}/tools/dev/src" python3 -m hiki_dev "$@"
}

arguments=(build)
if [[ "${SELECTIVE}" == true ]]; then
    arguments+=(--selective --since "${SINCE}")
fi
if [[ "${DRY_RUN}" == true ]]; then
    arguments+=(--dry-run)
fi

cd "${ROOT}"
hiki_dev "${arguments[@]}"
