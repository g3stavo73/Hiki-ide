"""Structural validation for the schemas and extension manifests."""

from __future__ import annotations

import json
import re
from pathlib import Path
from typing import Any

VERSION_RE = re.compile(r"^\d+\.\d+\.\d+$")
ID_RE = re.compile(r"^[a-z0-9-]+(\.[a-z0-9-]+)+$")
PERMISSIONS = {"workspace.read", "workspace.write", "process.spawn", "network"}
ENTRY_KINDS = {"typescript", "javascript", "wasm"}
REQUIRED_FIELDS = ("id", "name", "version", "publisher", "api", "permissions", "entry")


def load_json(path: Path) -> Any:
    """Loads a JSON file, raising ValueError with the path on failure."""
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except json.JSONDecodeError as error:
        raise ValueError(f"{path}: invalid JSON: {error}") from error


def validate_manifest(data: Any) -> list[str]:
    """Returns a list of problems with an extension manifest."""
    if not isinstance(data, dict):
        return ["manifest must be a JSON object"]

    problems: list[str] = []
    for field in REQUIRED_FIELDS:
        if field not in data:
            problems.append(f"missing required field `{field}`")
    if problems:
        return problems

    if not isinstance(data["id"], str) or not ID_RE.match(data["id"]):
        problems.append("id must be a reverse-DNS identifier")
    if not isinstance(data["name"], str) or not data["name"].strip():
        problems.append("name must be a non-empty string")
    if not isinstance(data["version"], str) or not VERSION_RE.match(data["version"]):
        problems.append("version must be MAJOR.MINOR.PATCH")
    if not isinstance(data["publisher"], str) or not data["publisher"].strip():
        problems.append("publisher must be a non-empty string")

    api = data.get("api")
    if not isinstance(api, dict) or set(api) != {"min", "max"}:
        problems.append("api must contain exactly `min` and `max`")
    else:
        minimum, maximum = api["min"], api["max"]
        if not isinstance(minimum, str) or not VERSION_RE.match(minimum):
            problems.append("api.min must be MAJOR.MINOR.PATCH")
        if not isinstance(maximum, str) or not VERSION_RE.match(maximum):
            problems.append("api.max must be MAJOR.MINOR.PATCH")
        if (
            isinstance(minimum, str)
            and isinstance(maximum, str)
            and VERSION_RE.match(minimum)
            and VERSION_RE.match(maximum)
            and _tuple(minimum) > _tuple(maximum)
        ):
            problems.append("api.min must not be greater than api.max")

    permissions = data.get("permissions")
    if not isinstance(permissions, list):
        problems.append("permissions must be an array")
    else:
        unknown = sorted({str(item) for item in permissions} - PERMISSIONS)
        if unknown:
            problems.append(f"unknown permissions: {', '.join(unknown)}")
        if len(set(permissions)) != len(permissions):
            problems.append("permissions must not contain duplicates")

    entry = data.get("entry")
    if not isinstance(entry, dict) or set(entry) != {"kind", "main"}:
        problems.append("entry must contain exactly `kind` and `main`")
    else:
        if entry["kind"] not in ENTRY_KINDS:
            problems.append("entry.kind must be typescript, javascript or wasm")
        main = entry["main"]
        if not isinstance(main, str) or not main:
            problems.append("entry.main must be a non-empty string")
        elif main.startswith("/") or ".." in main:
            problems.append("entry.main must be relative and stay inside the extension")

    return problems


def _tuple(version: str) -> tuple[int, int, int]:
    major, minor, patch = version.split(".")
    return int(major), int(minor), int(patch)
