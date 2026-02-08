## Plan

**Goal**: Increase visibility of Craft theme transclusion terminal marks (diamonds) and left border by adjusting color values.

**Steps**:
1. [x] Read PreSetThemes.ts, CSS files, useApplyThemeVariables.ts to understand flow
2. [x] Calculate contrast ratios for current and candidate colors
3. [x] Edit PreSetThemes.ts: Update accent.primary, accent.secondary, accent.tertiary, borderLeft.color, borderColor
4. [x] Run compilation to verify - PASSED
5. [x] Run E2E tests - all 13 PASSED (including screenshot)
6. [x] Run unit tests - 852 passed, 4 failed (unrelated server integration tests)

**Color Changes** (against background #1a1b1e):
| Field | Old | Old Contrast | New | New Contrast |
|-------|-----|--------------|-----|--------------|
| accent.primary | #3d4048 | 1.66:1 | #585d66 | 2.60:1 |
| accent.secondary | #4a4d55 | 2.04:1 | #6b7280 | 3.56:1 |
| accent.tertiary | #2d2f35 | 1.29:1 | #4a4d55 | 2.04:1 |
| borderLeft.color | #3d4048 | 1.66:1 | #585d66 | 2.60:1 |
| borderColor (legacy) | #3d4048 | 1.66:1 | #585d66 | 2.60:1 |

**Status**: COMPLETE
