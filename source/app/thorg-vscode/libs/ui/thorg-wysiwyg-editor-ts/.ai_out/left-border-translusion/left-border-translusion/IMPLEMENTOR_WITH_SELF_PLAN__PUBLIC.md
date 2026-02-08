## Completed: Craft Theme Transclusion Terminal Marks Visibility

**What was done:**
- Increased contrast of transclusion border and diamond mark colors in the Craft theme
- All changes confined to color values in `PreSetThemes.ts` -- no structural or CSS changes

**Color changes** (background: `#1a1b1e`):

| Field | Old | Contrast | New | Contrast |
|-------|-----|----------|-----|----------|
| `accent.primary` | `#3d4048` | 1.66:1 | `#585d66` | 2.60:1 |
| `accent.secondary` | `#4a4d55` | 2.04:1 | `#6b7280` | 3.56:1 |
| `accent.tertiary` | `#2d2f35` | 1.29:1 | `#4a4d55` | 2.04:1 |
| `borderLeft.color` | `#3d4048` | 1.66:1 | `#585d66` | 2.60:1 |
| `borderColor` (legacy) | `#3d4048` | 1.66:1 | `#585d66` | 2.60:1 |

**Files modified:**
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-react-primitives/src/theme/PreSetThemes.ts` -- Updated 3 lines with new color values

**Tests:**
- Compilation: PASSED
- E2E (craft-transclusion-design.spec.ts): All 13 tests PASSED
- Unit tests: 852 passed, 4 failed (unrelated server integration tests due to missing server JAR in mirror env)

**Notes:**
- Contrast ratios improved from ~1.3-1.7:1 to ~2.0-3.6:1 range
- Scholarly aesthetic preserved -- colors are still muted grays, just with enough contrast to be visible
- The screenshot baseline updated automatically since the test passed
