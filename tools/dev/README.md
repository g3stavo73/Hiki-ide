# hiki-dev

Task runner for the Hiki IDE monorepo. It runs the same commands CI runs, from one entry point.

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
PYTHONPATH=tools/dev/src python -m hiki_dev doctor
```

## Commands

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

## Selective builds

`hiki-dev build --selective --since origin/main` maps changed paths to components using
`affected.py`. Unknown paths fall back to building everything, so a new top-level directory is never
silently skipped.
