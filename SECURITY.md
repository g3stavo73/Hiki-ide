# Security policy

## Reporting a vulnerability

Do not open a public issue for a security problem. Report it privately through GitHub Security
Advisories ("Report a vulnerability" on the repository Security tab), or by email to
`security@hiki.dev`.

Include the affected component, a reproduction, and the impact you believe it has. We aim to
acknowledge reports within three business days and to publish a fix and advisory once a patch is
available.

## Supported versions

Hiki is pre-1.0. Security fixes land on the default branch and in the latest release only.

## Scope notes for this repository

- The extension engine executes third-party code. Treat extension manifests and permission grants
  as a security boundary: report any path where an extension can exceed its declared permissions.
- The C ABI in `crates/hiki-ffi` is a trust boundary. Panics must never cross it, and every pointer
  argument is validated.
- The Linux environment scripts run with the developer's privileges. Report any script that
  escalates or writes outside the workspace without confirmation.
