"""Tests for the affected-component mapping."""

from __future__ import annotations

import unittest

from hiki_dev.affected import COMPONENTS, components_for


class AffectedTest(unittest.TestCase):
    def test_maps_rust_paths(self) -> None:
        self.assertEqual(components_for(["crates/hiki-core/src/lib.rs"]), ["rust"])
        self.assertEqual(components_for(["native/hiki-ffi/src/lib.rs"]), ["rust"])

    def test_maps_multiple_components(self) -> None:
        affected = components_for(["crates/hiki-api/src/lib.rs", "apps/android/build.gradle.kts"])
        self.assertEqual(affected, ["android", "rust"])

    def test_maps_typescript_and_docs(self) -> None:
        self.assertEqual(
            components_for(["sdk/typescript/src/index.ts", "docs/architecture/overview.md"]),
            ["docs", "typescript"],
        )

    def test_unknown_paths_affect_everything(self) -> None:
        self.assertEqual(components_for(["unknown/file.txt"]), sorted(COMPONENTS))

    def test_no_changes_affect_everything(self) -> None:
        self.assertEqual(components_for([]), sorted(COMPONENTS))


if __name__ == "__main__":
    unittest.main()
