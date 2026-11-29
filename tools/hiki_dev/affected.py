"""Maps changed paths to the components that must be rebuilt."""

from __future__ import annotations

import subprocess
from collections.abc import Iterable
from pathlib import Path

# Component name -> path prefixes that affect it.
COMPONENTS: dict[str, tuple[str, ...]] = {
    "rust": (
        "crates/",
        "Cargo.toml",
        "Cargo.lock",
        "rust-toolchain.toml",
        "rustfmt.toml",
        "clippy.toml",
    ),
    "android": ("apps/android/",),
    "typescript": (
        "sdk/typescript/",
        "extensions/",
        "package.json",
        "package-lock.json",
        ".prettierrc.json",
        ".prettierignore",
    ),
    "python": ("sdk/python/", "tools/", "pyproject.toml"),
    "docs": (
        "docs/",
        "README.md",
        "CONTRIBUTING.md",
        "SECURITY.md",
        "CODE_OF_CONDUCT.md",
        "AGENTS.md",
        "NOTICE",
    ),
    "packaging": ("debian/",),
    "ci": (".github/",),
}


def components_for(paths: Iterable[str]) -> list[str]:
    """Returns affected components, or every component when nothing matches."""
    paths = list(paths)
    if not paths:
        return sorted(COMPONENTS)

    affected = {
        component
        for path in paths
        for component, prefixes in COMPONENTS.items()
        if any(path == prefix or path.startswith(prefix) for prefix in prefixes)
    }
    return sorted(affected) or sorted(COMPONENTS)


def changed_files(root: Path, since: str) -> list[str]:
    """Returns files changed since `since`, falling back to the previous commit."""
    for revision in (since, "HEAD~1"):
        result = subprocess.run(
            ["git", "diff", "--name-only", f"{revision}...HEAD"],
            cwd=root,
            capture_output=True,
            text=True,
            check=False,
        )
        if result.returncode == 0:
            return [line for line in result.stdout.splitlines() if line.strip()]
    return []
