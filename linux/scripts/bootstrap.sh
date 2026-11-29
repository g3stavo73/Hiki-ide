#!/usr/bin/env bash
# Installs the toolchains required to build Hiki on Debian.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
readonly ROOT
ASSUME_YES=false
DRY_RUN=false

usage() {
    cat <<'USAGE'
Usage: bootstrap.sh [--yes] [--dry-run]

Installs build-essential, pkg-config, Python, Node.js, JDK 17, shellcheck and the Rust toolchain.
Requires sudo unless run as root. Without --yes, missing packages are reported but not installed.
USAGE
}

for argument in "$@"; do
    case "${argument}" in
        --yes) ASSUME_YES=true ;;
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

run() {
    echo "+ $*"
    if [[ "${DRY_RUN}" == true ]]; then
        return 0
    fi
    "$@"
}

sudo_prefix=()
if [[ "${EUID}" -ne 0 ]]; then
    sudo_prefix=(sudo)
fi

packages=(build-essential pkg-config python3 python3-venv nodejs npm openjdk-17-jdk-headless shellcheck)
missing=()
for package in "${packages[@]}"; do
    if ! dpkg-query -W -f='${Status}' "${package}" 2>/dev/null | grep -q "install ok installed"; then
        missing+=("${package}")
    fi
done

if [[ "${#missing[@]}" -gt 0 ]]; then
    echo "missing packages: ${missing[*]}"
    if [[ "${ASSUME_YES}" == true ]]; then
        run "${sudo_prefix[@]}" apt-get update
        run "${sudo_prefix[@]}" apt-get install -y "${missing[@]}"
    else
        echo "re-run with --yes to install them" >&2
    fi
else
    echo "system packages: ok"
fi

if command -v cargo >/dev/null 2>&1; then
    echo "rust: $(cargo --version)"
else
    echo "rust: not installed"
    if [[ "${ASSUME_YES}" == true ]]; then
        run bash -c 'curl --proto "=https" --tlsv1.2 -sSf https://sh.rustup.rs | sh -s -- -y --profile minimal'
        echo "add \$HOME/.cargo/bin to PATH or source \$HOME/.cargo/env"
    else
        echo "re-run with --yes to install Rust through rustup" >&2
    fi
fi

echo
echo "Next: ${ROOT}/linux/scripts/build.sh"
