# Contributing to Hiki IDE

Thank you for helping build Hiki. This repository is the single source of truth for the platform,
so contributions are expected to keep the whole ecosystem coherent.

## Before you start

- Read the [monorepo charter](docs/architecture/charter.md) and the
  [architecture overview](docs/architecture/overview.md).
- For anything that changes a public contract, open an issue or add an ADR first.
- Check the [code of conduct](CODE_OF_CONDUCT.md).

## Development workflow

1. Fork the repository and create a topic branch: `feat/<area>-<summary>` or `fix/<area>-<summary>`.
2. Make the smallest coherent change. Coordinated changes across components are welcome; split
   unrelated refactors into separate pull requests.
3. Add or update tests. Components must stay independently testable.
4. Run the checks CI runs:

   ```bash
   hiki-dev fmt --check
   hiki-dev lint
   hiki-dev test
   ```

5. Commit with Conventional Commits. Example: `feat(editor-engine): support multi-cursor edits`.
6. Open a pull request describing the change, the components touched and the compatibility impact.

## Pull request expectations

- Green CI, including the selective build job when only some components change.
- A test for every behaviour change.
- Public API changes update `docs/architecture/components/hiki-api.md` and both SDKs.
- New dependencies need a short justification in the pull request: license, maintenance, size.
- No secrets, credentials or generated binaries in the diff.

## Component ownership

Each component has a specification in `docs/architecture/components` that names its responsibilities
and boundaries. Reviewers with expertise in the touched component are requested automatically by the
`CODEOWNERS` file.

## License

By contributing you agree that your contribution is licensed under the Apache License 2.0, and that
you have the right to submit it.
