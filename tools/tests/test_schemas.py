"""Tests for extension manifest validation."""

from __future__ import annotations

import json
import unittest
from pathlib import Path

from hiki_dev.schemas import validate_manifest

ROOT = Path(__file__).resolve().parents[2]


def valid_manifest() -> dict[str, object]:
    return {
        "id": "dev.hiki.hello-world",
        "name": "Hello World",
        "version": "0.1.0",
        "publisher": "hiki",
        "api": {"min": "1.0.0", "max": "1.99.0"},
        "permissions": ["workspace.read"],
        "entry": {"kind": "typescript", "main": "dist/index.js"},
    }


class ManifestValidationTest(unittest.TestCase):
    def test_accepts_repository_manifest(self) -> None:
        manifest = json.loads(
            (ROOT / "extensions" / "hello-world" / "manifest.json").read_text(encoding="utf-8")
        )
        self.assertEqual(validate_manifest(manifest), [])

    def test_requires_fields(self) -> None:
        problems = validate_manifest({"id": "dev.hiki.hello"})
        self.assertTrue(any("missing required field" in problem for problem in problems))

    def test_rejects_unknown_permission(self) -> None:
        manifest = valid_manifest()
        manifest["permissions"] = ["root.everything"]
        problems = validate_manifest(manifest)
        self.assertTrue(any("unknown permissions" in problem for problem in problems))

    def test_rejects_inverted_range(self) -> None:
        manifest = valid_manifest()
        manifest["api"] = {"min": "2.0.0", "max": "1.0.0"}
        problems = validate_manifest(manifest)
        self.assertTrue(any("greater than" in problem for problem in problems))

    def test_rejects_escaping_entry(self) -> None:
        manifest = valid_manifest()
        manifest["entry"] = {"kind": "typescript", "main": "../evil.js"}
        problems = validate_manifest(manifest)
        self.assertTrue(any("relative" in problem for problem in problems))

    def test_rejects_bad_id(self) -> None:
        manifest = valid_manifest()
        manifest["id"] = "Hello"
        problems = validate_manifest(manifest)
        self.assertTrue(any("reverse-DNS" in problem for problem in problems))


if __name__ == "__main__":
    unittest.main()
