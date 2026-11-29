# Hiki IDE brand assets

The mark is two folded panels — violet on the left, blue on the right — joined by a darker band.
It reads as an `H` and as two pages meeting at a shared spine.

## Files

| File                  | Use                                                      |
| --------------------- | -------------------------------------------------------- |
| `hiki-mark.svg`       | Icon only, transparent background, any colour surface    |
| `hiki-logo-light.svg` | Full lockup for light backgrounds                        |
| `hiki-logo-dark.svg`  | Full lockup for dark backgrounds                         |
| `hiki-logo-card.svg`  | Dark presentation card (social previews, store listings) |

## Palette

| Token      | Hex       | Use                                  |
| ---------- | --------- | ------------------------------------ |
| Violet 500 | `#8A4BF6` | Left panel, gradient start           |
| Violet 600 | `#7736EE` | Left panel, gradient end             |
| Violet 700 | `#6D3BF5` | `IDE` wordmark, primary actions      |
| Blue 500   | `#5B7DFB` | Right panel, gradient start          |
| Blue 600   | `#3E5EDE` | Right panel, gradient end, secondary |
| Band       | `#5D2FDB` | Connecting band, gradient start      |
| Band deep  | `#4C21C6` | Connecting band, gradient end        |
| Ink        | `#16121F` | `Hiki` wordmark on light backgrounds |
| Night      | `#0B0A12` | Dark surface                         |

## Rules

- Keep clear space of at least half the mark's width on every side.
- Minimum size: 24 px for the mark, 120 px wide for the full lockup.
- Do not recolour the panels, rotate the mark, add outlines, or place it on a low-contrast photo.
- Use the light lockup on light surfaces and the dark lockup on dark surfaces; the mark alone works
  on either.
- The wordmark uses Poppins SemiBold with a `-2` letter-spacing. Substitute Montserrat or the system
  geometric sans only when Poppins is unavailable.

## Android

The launcher icon is an adaptive icon built from the same geometry:
`apps/android/src/main/res/drawable/ic_launcher_foreground.xml`, with a monochrome layer for themed
icons.

All assets in this directory are licensed under the Apache License 2.0, like the rest of the
repository.
