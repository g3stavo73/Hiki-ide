# Architecture decision records

ADRs capture decisions that shape the platform. They are immutable once accepted: supersede an ADR
with a new one rather than editing history.

| ADR                                      | Title                                     | Status   |
| ---------------------------------------- | ----------------------------------------- | -------- |
| [0001](0001-unified-monorepo.md)         | Develop Hiki IDE as a unified monorepo    | Accepted |
| [0002](0002-language-stack.md)           | Language responsibilities and boundaries  | Accepted |
| [0003](0003-language-independent-api.md) | Language-independent Hiki API contract    | Accepted |
| [0004](0004-selective-builds.md)         | Component boundaries and selective builds | Accepted |

## Template

```markdown
# NNNN. Title

- Status: proposed | accepted | superseded by NNNN
- Date: YYYY-MM-DD
- Deciders: names

## Context

What problem forces a decision, including constraints.

## Decision

What we will do.

## Consequences

Positive, negative and follow-up effects.

## Alternatives considered

What else was on the table and why it lost.
```
