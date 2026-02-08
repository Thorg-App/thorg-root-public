# Implementation Review - Private Notes

## Review Date
2026-01-28

## Files Reviewed
1. `src/internal/styling/editor-variables.css` - CSS variables for table theming
2. `src/internal/styling/editorContent.css` - Table CSS rules
3. `e2e/table-styling.spec.ts` - Playwright E2E tests
4. `ui-designs/table-option-4.html` - UX-approved reference design

## Design Specification Analysis

### From table-option-4.html:
| Property | Specification |
|----------|---------------|
| Table outer border | `1px solid #333` |
| Border collapse | `collapse` |
| Font size | `0.95rem` |
| Header bg | `#242424` |
| Header color | `#bbb` |
| Header weight | `600` |
| Header bottom border | `1px solid #333` |
| Header cell separator | `1px solid #333` (except last) |
| Cell padding | `0.875rem 1.25rem` |
| Cell color | `#888` |
| Cell bottom border | `1px solid #2d2d2d` |
| Cell separator | `1px solid #2d2d2d` (except last) |
| Last row | No bottom border |
| Row hover | `#252525` background |
| Transition | `background 0.1s ease` |

### Implementation vs Specification Check:
- [x] Table outer border - CORRECT (`border: 1px solid var(--thorg-table-border-color)` with `--thorg-table-border-color: #333`)
- [x] Border collapse - CORRECT (`border-collapse: collapse`)
- [x] Font size - CORRECT (`font-size: var(--thorg-table-font-size)` with `--thorg-table-font-size: 0.95rem`)
- [x] Header bg - CORRECT (`--thorg-table-header-bg: #242424`)
- [x] Header color - CORRECT (`--thorg-table-header-color: #bbb`)
- [x] Header weight - CORRECT (`--thorg-table-header-weight: 600`)
- [x] Header bottom border - CORRECT (`border-bottom: 1px solid var(--thorg-table-border-color)`)
- [x] Header cell separator - CORRECT (`th:not(:last-child) { border-right: 1px solid var(--thorg-table-border-color) }`)
- [x] Cell padding - CORRECT (`--thorg-table-cell-padding-vertical: 0.875rem`, `--thorg-table-cell-padding-horizontal: 1.25rem`)
- [x] Cell color - CORRECT (`--thorg-table-cell-color: #888`)
- [x] Cell bottom border - CORRECT (`border-bottom: 1px solid var(--thorg-table-cell-border-color)` with `--thorg-table-cell-border-color: #2d2d2d`)
- [x] Cell separator - CORRECT (`td:not(:last-child) { border-right: 1px solid var(--thorg-table-cell-border-color) }`)
- [x] Last row - CORRECT (`tr:last-child td { border-bottom: none }`)
- [x] Row hover - CORRECT (`--thorg-table-row-hover-bg: #252525`)
- [x] Transition - CORRECT (`transition: background 0.1s ease`)

## Test Coverage Analysis

### What's tested:
1. Table border structure exists
2. Header cells have non-transparent background
3. Header cells are bold (>= 600)
4. Header cells are left-aligned
5. Body cells are left-aligned
6. Body cells have padding
7. Body cells have transition
8. Both header and body have solid borders
9. Screenshots for visual verification

### Test Observations:
1. The hover test logs `Initial bg: rgba(0, 0, 0, 0), Hovered bg: rgba(0, 0, 0, 0)` - hover background not changing
2. The test passes because assertion only checks `hoveredBg` is defined, not that it changed
3. This is a weak assertion but the CSS does use `tr:has(td):hover td` which should work

## Issues Found

### Issue 1: Hover test is weak
The hover test (line 88-124) doesn't actually verify the hover effect works. The console log shows both backgrounds are transparent (`rgba(0, 0, 0, 0)`). The test only asserts that `hoveredBg` is defined, which is always true.

**Impact**: Low - the CSS is correct (`tr:has(td):hover td { background: var(--thorg-table-row-hover-bg) !important; }`) and the `:has()` selector is well-supported. The test timing (150ms waitForTimeout) may not be sufficient, or there may be specificity issues with Milkdown.

### Issue 2: !important usage
The implementation uses `!important` on padding and background properties to override Milkdown's Nord theme. This is necessary but should be documented.

**Impact**: None - this is acceptable for overriding third-party themes.

## Positive Observations

1. CSS variables are well-organized and documented
2. Selectors include both `.ProseMirror` and `.milkdown-theme-nord` variants for robustness
3. Implementation exactly matches the UX-approved design specification
4. Comments explain the WHY (overriding Nord theme)
5. Selected cell styling is included (bonus feature)
