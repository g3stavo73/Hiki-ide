## Summary

<!-- What changed and why. One or two paragraphs. -->

## Components touched

- [ ] Hiki Core
- [ ] Hiki API
- [ ] Hiki Engine
- [ ] Editor Engine
- [ ] Extension Engine
- [ ] SDKs
- [ ] Android application
- [ ] Native FFI
- [ ] Linux / packaging
- [ ] Tooling / CI
- [ ] Documentation

## Compatibility

<!-- Additive, breaking, or no contract change. Link the ADR for breaking changes. -->

## Verification

<!-- Commands run, screenshots, or a note explaining why a check does not apply. -->

```bash
hiki-dev fmt --check
hiki-dev lint
hiki-dev test
```

## Checklist

- [ ] Tests cover the behaviour change (or the change is documentation-only)
- [ ] Public API changes update `docs/architecture/components/hiki-api.md` and both SDKs
- [ ] New dependencies are justified and Apache-2.0 compatible
- [ ] No secrets or generated binaries are included
