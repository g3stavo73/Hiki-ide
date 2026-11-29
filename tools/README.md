# Developer tools

Everything needed to work on the monorepo from one entry point: `hiki-dev`, the Linux bootstrap
script, and the Debian packaging that turns the C ABI into an installable package.

## hiki-dev

```bash
python -m pip install -e '.[dev]'
hiki-dev doctor
hiki-dev fmt --check
hiki-dev lint
hiki-dev test
hiki-dev build --selective
```

Without installing, run it through the interpreter:

```bash
PYTHONPATH=tools python -m hiki_dev doctor
```

### Commands

| Command                             | What it does                                                             |
| ----------------------------------- | ------------------------------------------------------------------------ |
| `doctor`                            | Checks toolchains and the expected repository layout                     |
| `fmt [--check]`                     | rustfmt, ruff format and prettier                                        |
| `lint`                              | clippy, ruff, tsc, markdownlint, `bash -n`, shellcheck and schema checks |
| `test [--android]`                  | cargo test, npm test and pytest; Android unit tests with `--android`     |
| `build [--selective] [--since REF]` | Builds every component or only those affected by changed paths           |
| `schemas`                           | Validates the JSON schemas and every extension manifest                  |
| `licenses`                          | Verifies that every component declares Apache-2.0                        |
| `repo-map`                          | Prints the component-to-path mapping                                     |

### Selective builds

`hiki-dev build --selective --since origin/main` maps changed paths to components using
`affected.py`. Unknown paths fall back to building everything, so a new top-level directory is never
silently skipped.

## Linux bootstrap

`bootstrap.sh` installs the Debian packages and toolchains the workspace needs: build tools, Python,
Node.js, JDK 17, shellcheck and Rust. It is idempotent, requires `--yes` to install anything, and
supports `--dry-run`.

```bash
tools/bootstrap.sh --dry-run
sudo tools/bootstrap.sh --yes
```

Build and test through `hiki-dev`; the bootstrap script does not duplicate those commands.

## Debian packaging

The `debian/` directory stays at the repository root because Debian tooling expects it in the source
tree it builds. It produces the `hiki-ffi` package: the C ABI shared library and its header.

```bash
sudo apt install debhelper cargo rustc
dpkg-buildpackage -us -uc -b
```

The package installs `libhiki_ffi.so` and `/usr/include/hiki.h`, so native hosts and the Android JNI
bridge link against the same ABI.
