## QA Report: Craft Theme Transclusion Terminal Marks Visibility

### Test Environment
- URL: `http://localhost:5174/?fixture=craft-transclusion`
- Browser: Chromium (via Playwright MCP)
- Date: 2026-02-07
- Branch: `left-border-translusion`

### Summary

The change increases the contrast of transclusion border and diamond terminal mark colors in the Craft theme by modifying 3 lines in `PreSetThemes.ts`. All new color values are correctly applied and render as expected. The scholarly aesthetic is fully preserved.

---

### New Requirements Verification

#### Requirement 1: Diamond terminal marks should be clearly visible
- **Status**: PASS
- **Steps taken**: Navigated to `/?fixture=craft-transclusion`, located the `.standardTransclusion` element, inspected `::before` (top diamond) and `::after` (bottom diamond) pseudo-elements via `getComputedStyle`.
- **Expected**: Diamond marks rendered with `#585d66` border color on `#1a1b1e` background, with `display: block`.
- **Actual**:
  - `::before` display = `block`, borderColor = `rgb(88, 93, 102)` = `#585d66` (correct)
  - `::after` display = `block`, borderColor = `rgb(88, 93, 102)` = `#585d66` (correct)
  - Background = `rgb(26, 27, 30)` = `#1a1b1e` (correct, matching page bg for outlined diamond effect)
  - Size = 7px, borderWidth = 1px, transform = 45deg rotation (diamond shape)
  - Position = absolute, top/bottom offset of -3.5px, left offset of -3.5px (centered on border)
- **Evidence**: `screenshot_04_transclusion_with_diamonds.png`, `screenshot_05_top_diamond_closeup.png`, `screenshot_06_bottom_diamond_closeup.png`

#### Requirement 2: Subtle but visible left border line
- **Status**: PASS
- **Steps taken**: Inspected computed styles of `.standardTransclusion` container.
- **Expected**: 1px solid left border in `#585d66`.
- **Actual**: `borderLeftWidth: 1px`, `borderLeftStyle: solid`, `borderLeftColor: rgb(88, 93, 102)` = `#585d66`. Other borders are 0px (top, right, bottom).
- **Evidence**: `screenshot_07_transclusion_2x.png`, `screenshot_10_wysiwyg_panel_full.png`

#### Requirement 3: Contrast improvement from old values
- **Status**: PASS
- **Steps taken**: Computed WCAG 2.0 contrast ratios in-browser for old and new color values against the `#1a1b1e` background.
- **Expected**: Significantly improved contrast ratios.
- **Actual**:

| Field | Old Hex | Old Contrast | New Hex | New Contrast | Improvement |
|-------|---------|-------------|---------|-------------|-------------|
| accent.primary | `#3d4048` | 1.66:1 | `#585d66` | 2.60:1 | +57% |
| accent.secondary | `#4a4d55` | 2.04:1 | `#6b7280` | 3.56:1 | +75% |
| accent.tertiary | `#2d2f35` | 1.29:1 | `#4a4d55` | 2.04:1 | +58% |

#### Requirement 4: Scholarly aesthetic maintained
- **Status**: PASS
- **Steps taken**: Visual inspection of full transclusion rendering including source pill, border, diamonds, content area, and surrounding text.
- **Expected**: Muted, scholarly appearance -- no garish or out-of-place elements.
- **Actual**:
  - Source pill: small-caps "source:" prefix in `rgb(107, 114, 128)`, link text in warm `rgb(184, 160, 122)`, transparent background, no border.
  - Container: no border-radius, no box-shadow, transparent background.
  - Header gradient lines: display = none.
  - Colors remain muted grays, just with enough contrast to be distinguishable.
- **Evidence**: `screenshot_09_source_pill_closeup.png`, `screenshot_10_wysiwyg_panel_full.png`

---

### Regression Testing

#### Area: Craft Transclusion E2E Tests (13 tests)
- **Why tested**: Direct target of the change -- these tests validate the transclusion rendering.
- **Status**: PASS (13/13 passed)
- **Details**: All property assertions (border widths, border-radius, box-shadow, diamond display, source pill font-variant, background, border, prefix) passed. Screenshot baseline also passed.

#### Area: Craft Table Design E2E Tests (6 tests)
- **Why tested**: Same theme (Craft), shared `PreSetThemes.ts` file -- table styling could have been affected.
- **Status**: PASS (5/6 passed, 1 pre-existing failure)
- **Details**: The one screenshot failure (`craft-table-scholarly.png`) is a **pre-existing environment issue** -- confirmed by running the same test without the branch changes. The failure is a 4px size difference in rendered table dimensions due to font rendering in this Docker/Linux environment. All 5 assertion-based tests passed. No regression.

#### Area: Full E2E Suite (65 tests)
- **Why tested**: Broad regression sweep -- changes to theme color values could theoretically propagate.
- **Status**: PASS (64/65 passed, 1 pre-existing failure)
- **Details**: Only the same pre-existing craft-table screenshot failure. All 64 other tests passed, including mermaid interactions, mermaid paste, mermaid scroll positioning, table navigation, table styling, transclusion-table-cell, and wiki-link tests.

---

### Issues Found

#### BLOCKING
None.

#### MAJOR
None.

#### MINOR
- **Pre-existing**: `craft-table-design.spec.ts` screenshot test fails in this environment due to font rendering differences (384x225 expected vs 380x220 actual). This is NOT caused by this branch. Consider adding a `maxDiffPixelRatio` tolerance to the screenshot assertion, or regenerating the baseline in the current environment.

---

### Screenshots Index
| # | Description | Filename |
|---|-------------|----------|
| 1 | Full page with both panels | `screenshot_01_full_page_craft_transclusion.png` |
| 2 | Transclusion container zoomed | `screenshot_02_transclusion_container_zoomed.png` |
| 3 | Transclusion with border visible | `screenshot_03_transclusion_with_border.png` |
| 4 | Transclusion with diamond marks (padded) | `screenshot_04_transclusion_with_diamonds.png` |
| 5 | Top diamond closeup | `screenshot_05_top_diamond_closeup.png` |
| 6 | Bottom diamond closeup | `screenshot_06_bottom_diamond_closeup.png` |
| 7 | Transclusion 2x resolution | `screenshot_07_transclusion_2x.png` |
| 8 | OLD baseline from master (for comparison) | `screenshot_08_OLD_baseline.png` |
| 9 | Source pill closeup | `screenshot_09_source_pill_closeup.png` |
| 10 | Full WYSIWYG panel | `screenshot_10_wysiwyg_panel_full.png` |

---

### Verdict
- [x] **APPROVED FOR RELEASE** -- All requirements met, no regressions found

All four requirements verified:
1. Diamond terminal marks are visually distinguishable (contrast improved 57-75%)
2. Left border is subtle but visible at 1px solid `#585d66`
3. Color values match specification exactly (`rgb(88, 93, 102)` = `#585d66`)
4. Scholarly Craft design aesthetic is maintained (muted grays, no garish elements)

E2E test results: 64/65 passed (1 pre-existing environment-specific screenshot failure unrelated to this change).
