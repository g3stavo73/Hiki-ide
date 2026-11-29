"""hiki-dev: task runner for the Hiki IDE monorepo."""

from __future__ import annotations

import argparse
import json
import shutil
import subprocess
import sys
import tomllib
from pathlib import Path
from typing import Any

from hiki_dev.affected import COMPONENTS, changed_files, components_for
from hiki_dev.schemas import load_json, validate_manifest

ROOT = Path(__file__).resolve().parents[2]

REQUIRED_TOOLS = ("cargo", "node", "npm", "python3")
OPTIONAL_TOOLS = ("java", "gradle", "shellcheck")

REQUIRED_PATHS = (
    "Cargo.toml",
    "pyproject.toml",
    "package.json",
    "apps/android/settings.gradle.kts",
    "apps/android",
    "crates/hiki-core",
    "crates/hiki-api",
    "crates/hiki-engine",
    "crates/hiki-editor-engine",
    "crates/hiki-extension-engine",
    "crates/hiki-sdk",
    "crates/hiki-ffi",
    "crates/hiki-integration-tests",
    "sdk/typescript",
    "sdk/python",
    "extensions",
    "tools/hiki_dev",
    "docs",
)


def run(command: list[str], *, dry_run: bool = False) -> int:
    """Runs a command from the repository root and returns its exit code."""
    print("$ " + " ".join(command), flush=True)
    if dry_run:
        return 0
    return subprocess.run(command, cwd=ROOT, check=False).returncode


def tool(name: str) -> str | None:
    return shutil.which(name)


def module_tool(module: str, name: str) -> list[str] | None:
    """Returns the command for a Python tool installed as a module, if available."""
    if tool(name):
        return [name]
    result = subprocess.run(
        [sys.executable, "-m", module, "--version"], capture_output=True, check=False
    )
    return [sys.executable, "-m", module] if result.returncode == 0 else None


def local_bin(name: str) -> list[str] | None:
    candidate = ROOT / "node_modules" / ".bin" / name
    return [str(candidate)] if candidate.exists() else None


def step(label: str, command: list[str], *, dry_run: bool) -> int:
    print(f"\n== {label} ==", flush=True)
    return run(command, dry_run=dry_run)


def finish(label: str, code: int) -> int:
    print(f"\n{label}: {'ok' if code == 0 else 'failed'}", flush=True)
    return code


def cmd_doctor(args: argparse.Namespace) -> int:
    print(f"Repository: {ROOT}\n")
    missing = 0

    print("Toolchains:")
    for name in REQUIRED_TOOLS + OPTIONAL_TOOLS:
        path = tool(name)
        required = name in REQUIRED_TOOLS
        status = path or ("MISSING (required)" if required else "not installed (optional)")
        print(f"  {'ok  ' if path else 'fail'}  {name:<12} {status}")
        if required and not path:
            missing += 1

    print("\nLayout:")
    for relative in REQUIRED_PATHS:
        exists = (ROOT / relative).exists()
        print(f"  {'ok  ' if exists else 'fail'}  {relative}")
        if not exists:
            missing += 1

    ruff = module_tool("ruff", "ruff")
    print(f"\n  {'ok  ' if ruff else 'fail'}  {'ruff':<12} {' '.join(ruff) if ruff else 'MISSING'}")
    if ruff is None:
        missing += 1

    print("\nAndroid module requires JDK 17 and the Android SDK; they are optional here.")
    return 1 if missing else 0


def cmd_fmt(args: argparse.Namespace) -> int:
    check = args.check
    codes: list[int] = []

    if tool("cargo"):
        codes.append(
            step(
                "rustfmt",
                ["cargo", "fmt", "--all"] + (["--", "--check"] if check else []),
                dry_run=args.dry_run,
            )
        )

    ruff = module_tool("ruff", "ruff")
    if ruff is not None:
        codes.append(
            step(
                "ruff format",
                [*ruff, "format"]
                + (["--check"] if check else [])
                + ["tools/hiki_dev", "sdk/python"],
                dry_run=args.dry_run,
            )
        )

    prettier = local_bin("prettier")
    if prettier is not None:
        codes.append(
            step(
                "prettier",
                [*prettier, "--check" if check else "--write", "."],
                dry_run=args.dry_run,
            )
        )

    return finish("fmt", max(codes, default=0))


def cmd_lint(args: argparse.Namespace) -> int:
    codes: list[int] = []

    if tool("cargo"):
        codes.append(
            step(
                "clippy",
                ["cargo", "clippy", "--workspace", "--all-targets", "--", "-D", "warnings"],
                dry_run=args.dry_run,
            )
        )

    ruff = module_tool("ruff", "ruff")
    if ruff is not None:
        codes.append(
            step(
                "ruff check",
                [*ruff, "check", "tools/hiki_dev", "tools/tests", "sdk/python"],
                dry_run=args.dry_run,
            )
        )

    if (ROOT / "node_modules").exists():
        codes.append(
            step("typescript", ["npm", "run", "typecheck", "--workspaces"], dry_run=args.dry_run)
        )

    markdownlint = local_bin("markdownlint-cli2")
    if markdownlint is not None:
        codes.append(
            step(
                "markdownlint",
                [
                    *markdownlint,
                    "README.md",
                    "CONTRIBUTING.md",
                    "SECURITY.md",
                    "CODE_OF_CONDUCT.md",
                    "AGENTS.md",
                    "docs/**/*.md",
                ],
                dry_run=args.dry_run,
            )
        )

    smoke = ROOT / "crates" / "hiki-ffi" / "tests" / "smoke.sh"
    if tool("cc") and smoke.exists():
        codes.append(step("ffi smoke", ["bash", str(smoke)], dry_run=args.dry_run))

    scripts = sorted((ROOT / "tools").glob("*.sh"))
    for script in scripts:
        codes.append(
            step(f"bash -n {script.name}", ["bash", "-n", str(script)], dry_run=args.dry_run)
        )
        if tool("shellcheck"):
            codes.append(
                step(
                    f"shellcheck {script.name}",
                    ["shellcheck", str(script)],
                    dry_run=args.dry_run,
                )
            )

    codes.append(cmd_schemas(args))
    return finish("lint", max(codes, default=0))


def cmd_test(args: argparse.Namespace) -> int:
    codes: list[int] = []

    if tool("cargo"):
        codes.append(step("cargo test", ["cargo", "test", "--workspace"], dry_run=args.dry_run))

    if (ROOT / "node_modules").exists():
        codes.append(step("npm test", ["npm", "test", "--workspaces"], dry_run=args.dry_run))

    codes.append(step("pytest", [sys.executable, "-m", "pytest"], dry_run=args.dry_run))

    if args.android:
        if tool("gradle"):
            codes.append(
                step(
                    "android unit tests",
                    ["gradle", "-p", "apps/android", "testDebugUnitTest"],
                    dry_run=args.dry_run,
                )
            )
        else:
            print("\nandroid: skipped (gradle not installed)")

    return finish("test", max(codes, default=0))


def cmd_build(args: argparse.Namespace) -> int:
    if args.selective:
        changed = changed_files(ROOT, args.since)
        components = components_for(changed)
        print(f"Changed files since {args.since}: {len(changed)}")
        for path in changed:
            print(f"  {path}")
        print(f"Affected components: {', '.join(components)}")
    else:
        components = sorted(COMPONENTS)

    codes: list[int] = []
    for component in components:
        if component == "rust" and tool("cargo"):
            codes.append(
                step("rust build", ["cargo", "build", "--workspace"], dry_run=args.dry_run)
            )
        elif component == "typescript" and (ROOT / "node_modules").exists():
            codes.append(
                step(
                    "typescript build",
                    ["npm", "run", "build", "--workspaces"],
                    dry_run=args.dry_run,
                )
            )
        elif component == "android":
            if tool("gradle"):
                codes.append(
                    step(
                        "android build",
                        ["gradle", "-p", "apps/android", "assembleDebug"],
                        dry_run=args.dry_run,
                    )
                )
            else:
                print("\nandroid: skipped (gradle not installed)")
        elif component == "python":
            codes.append(
                step(
                    "python compile",
                    [sys.executable, "-m", "compileall", "-q", "tools/hiki_dev", "sdk/python/src"],
                    dry_run=args.dry_run,
                )
            )
        else:
            print(f"\n{component}: no build step")

    return finish("build", max(codes, default=0))


def cmd_schemas(args: argparse.Namespace) -> int:
    print("\n== schemas ==", flush=True)
    problems: list[str] = []

    schema_paths = (
        ROOT / "crates" / "hiki-api" / "schema" / "hiki-api.schema.json",
        ROOT / "crates" / "hiki-extension-engine" / "schema" / "extension-manifest.schema.json",
    )
    for path in schema_paths:
        try:
            schema = load_json(path)
        except (OSError, ValueError) as error:
            problems.append(str(error))
            continue
        if not isinstance(schema, dict) or "$schema" not in schema:
            problems.append(f"{path}: missing `$schema`")

    for manifest_path in sorted((ROOT / "extensions").glob("*/manifest.json")):
        try:
            manifest = load_json(manifest_path)
        except (OSError, ValueError) as error:
            problems.append(str(error))
            continue
        problems.extend(
            f"{manifest_path.relative_to(ROOT)}: {problem}"
            for problem in validate_manifest(manifest)
        )

    for problem in problems:
        print(f"  fail  {problem}")
    if not problems:
        print("  ok    all schemas and extension manifests are valid")
    return 1 if problems else 0


def cmd_licenses(args: argparse.Namespace) -> int:
    print("\n== licenses ==", flush=True)
    findings: list[tuple[str, str]] = []

    cargo = tomllib.loads((ROOT / "Cargo.toml").read_text(encoding="utf-8"))
    findings.append(("Cargo.toml", cargo["workspace"]["package"]["license"]))

    pyproject = tomllib.loads((ROOT / "pyproject.toml").read_text(encoding="utf-8"))
    findings.append(("pyproject.toml", _license_text(pyproject["project"]["license"])))

    for manifest in sorted(ROOT.glob("sdk/*/pyproject.toml")):
        data = tomllib.loads(manifest.read_text(encoding="utf-8"))
        findings.append(
            (str(manifest.relative_to(ROOT)), _license_text(data["project"]["license"]))
        )

    manifests = [
        ROOT / "package.json",
        *sorted(ROOT.glob("sdk/*/package.json")),
        *sorted(ROOT.glob("extensions/*/package.json")),
    ]
    for manifest in manifests:
        data: dict[str, Any] = json.loads(manifest.read_text(encoding="utf-8"))
        findings.append((str(manifest.relative_to(ROOT)), str(data.get("license", "MISSING"))))

    problems = 0
    for origin, license_name in findings:
        ok = license_name == "Apache-2.0"
        problems += 0 if ok else 1
        print(f"  {'ok  ' if ok else 'fail'}  {origin:<34} {license_name}")

    return 1 if problems else 0


def _license_text(value: Any) -> str:
    if isinstance(value, dict):
        return str(value.get("text", "MISSING"))
    return str(value)


def cmd_repo_map(args: argparse.Namespace) -> int:
    print("Components and their path prefixes:\n")
    for component, prefixes in sorted(COMPONENTS.items()):
        print(f"  {component:<12} {', '.join(prefixes)}")
    return 0


def build_parser() -> argparse.ArgumentParser:
    common = argparse.ArgumentParser(add_help=False)
    common.add_argument(
        "--dry-run", action="store_true", help="print commands without running them"
    )

    parser = argparse.ArgumentParser(prog="hiki-dev", description=__doc__, parents=[common])
    subparsers = parser.add_subparsers(dest="command", required=True)

    def command(name: str, help_text: str) -> argparse.ArgumentParser:
        return subparsers.add_parser(name, help=help_text, parents=[common])

    command("doctor", "verify toolchains and repository layout")
    command("repo-map", "show components and their paths")
    command("licenses", "check declared licenses")
    command("schemas", "validate schemas and extension manifests")

    fmt = command("fmt", "format every language")
    fmt.add_argument("--check", action="store_true", help="fail instead of rewriting files")

    command("lint", "run every linter")

    test = command("test", "run every test suite")
    test.add_argument("--android", action="store_true", help="also run Android unit tests")

    build = command("build", "build the platform")
    build.add_argument("--selective", action="store_true", help="build only affected components")
    build.add_argument("--since", default="origin/main", help="git revision for selective builds")

    return parser


def main(argv: list[str] | None = None) -> int:
    parser = build_parser()
    args = parser.parse_args(argv)

    commands = {
        "doctor": cmd_doctor,
        "fmt": cmd_fmt,
        "lint": cmd_lint,
        "test": cmd_test,
        "build": cmd_build,
        "schemas": cmd_schemas,
        "licenses": cmd_licenses,
        "repo-map": cmd_repo_map,
    }
    return commands[args.command](args)


if __name__ == "__main__":
    raise SystemExit(main())
