# Implementation: Phase A+B+C -- Theme Flexibility Extension

## Summary

Implemented Phase A (type & variable foundation), Phase B (CSS migration), and Phase C (test fixtures & Playwright E2E tests) from the approved plan. All vitest (641 tests, 39 files) and Playwright E2E (65 tests) pass.

## What Was Implemented

### Phase A: Type & Variable Foundation

| Step | File | Changes |
|------|------|---------|
| A1 | `ThemeProperties.ts` | Added `BorderEdge`, `TransclusionSourcePillTheme`, `TransclusionTerminalMarksTheme` interfaces. Updated `EditorTableTheme` (replaced `borderColor`/`cellBorderColor` with per-side `BorderEdge` fields). Extended `EditorTransclusionTheme` with per-side borders, appearance, sourcePill, terminalMarks, headerLineDisplay. Added `borderWidth` to `EditorBlockquoteTheme`. |
| A2 | `EditorThemeDefaults.ts` | Added `EDITOR_TRANSCLUSION_LAYOUT_DEFAULTS`, `EDITOR_TRANSCLUSION_SOURCE_PILL_DEFAULTS`, `EDITOR_TRANSCLUSION_TERMINAL_MARKS_DEFAULTS`, `EDITOR_BLOCKQUOTE_BORDER_WIDTH_DEFAULT`. |
| A3 | `PreSetThemes.ts` | Updated Craft theme: scholarly tables (horizontal rules only), scholarly transclusions (left-border, diamond marks, source pill with "source:" prefix), blockquote borderWidth. |
| A3b | `mockThemes.ts` | Updated both light and dark mock themes to satisfy new interface requirements. |
| A4 | `useApplyThemeVariables.ts` | Added ~35 new CSS variable mappings. Kept all existing legacy transclusion variable lines (108-114). Removed `--thorg-table-border-color` and `--thorg-table-cell-border-color` (consumers migrated). Added `--thorg-editor-blockquote-border-width`. |
| A4b | `useApplyThemeVariables.test.ts` | Added 7 new test cases for per-side borders, transclusion appearance, source pill, terminal marks, legacy variable preservation, and blockquote border-width. Updated table test to remove old variable assertions. |

### Phase B: CSS Migration

| Step | File | Changes |
|------|------|---------|
| B1 | `editor-variables.css` | Added fallback defaults for all new CSS variables (transclusion per-side, pill, terminal marks, blockquote border-width). Removed `--thorg-table-border-color` and `--thorg-table-cell-border-color`. |
| B2 | `editorContent.css` | Migrated table th/td borders from single variables to per-side width+color variables. |
| B3 | `standardTransclusion.css` | Replaced hardcoded container styles with CSS variables. Added terminal marks pseudo-elements. Added source pill prefix pseudo-element. Added header line display control. Added table-cell context border resets and terminal mark hiding. Added nesting level `border-left-color` overrides. |
| B4 | `editorContent.css` | Blockquote: migrated from `--thorg-editor-transclusion-border` to `--thorg-editor-blockquote-border-width` + `--thorg-editor-blockquote-border-color` + `--thorg-editor-blockquote-text-color`. |
| B5 | `editorContent.css` | Inline code: migrated from `color-mix(--thorg-editor-transclusion-border)` to `--thorg-editor-code-border-color`. |
| B6 | `tableControls.css` | Migrated from `--thorg-editor-transclusion-header-background` to `--thorg-editor-surface-dark`. |

### Phase C: Test Fixtures & Playwright E2E

| Step | File | Changes |
|------|------|---------|
| C1 | `test-fixtures.ts` | Added 3 new fixtures: `craft-table` (3-col, 4-row scholarly table), `craft-transclusion` (single transclusion for scholarly design), `craft-transclusion-nested` (nested transclusions for nesting levels). Updated `FixtureId` type. |
| C2 | `e2e/craft-table-design.spec.ts` | NEW: 6 Playwright E2E tests verifying Craft table scholarly appearance. Screenshot baseline + computed style assertions for header border (2px bottom, 0px right), body border (1px bottom, 0px right), and 0px border-radius. |
| C3 | `e2e/craft-transclusion-design.spec.ts` | NEW: 12 Playwright E2E tests verifying Craft transclusion scholarly appearance. Screenshot baseline + computed style assertions for: container borders (1px left only), 0px border-radius, no box-shadow, source pill (small-caps, transparent bg, no border, "source:" prefix), gradient lines hidden, terminal diamond marks visible. |
| C4a | `e2e/transclusion-table-cell.spec.ts` | Updated "keeps background color" test: changed assertion from "not transparent" to "has a resolved value" (Craft theme legitimately uses transparent background). |
| C4b | `e2e/table-styling.spec.ts` | Updated header styling test: relaxed background assertion to accept transparent (Craft scholarly design). Updated hover variable test: expanded regex to accept `rgba()` format in addition to hex. |
| C4c | `editorContent.css` | Fixed CSS specificity: added `.milkdown` ancestor prefix on `.milkdown-theme-nord table` and `.milkdown-theme-nord.prose table` selectors to beat Tailwind prose `@media` rule that was overriding `border-radius` with `var(--radius-lg)`. |

## Decisions & Deviations

### From Phase A+B

1. **Removed per-side border width-only defaults from `EDITOR_TABLE_LAYOUT_DEFAULTS`**: The plan's Section 3.5 suggested defaults with only `width` (no `color`). Since `BorderEdge` requires both fields and color is always theme-specific, including partial defaults would cause TypeScript errors when spread before explicit values. Each theme defines its own complete `BorderEdge` objects instead. This is cleaner and more explicit.

2. **Mock themes updated alongside Phase A3**: The plan did not explicitly mention `mockThemes.ts`, but since both mock themes (`mockLightTheme`, `mockDarkTheme`) use `satisfies ThemeProperties`, they required updates to compile. Added per-side borders, transclusion layout/pill/terminal defaults, and blockquote borderWidth.

3. **Naming convention comment**: The reviewer noted new variables use `--thorg-transclusion-*` (no `editor-`) while old use `--thorg-editor-transclusion-*`. This is documented implicitly by the CSS file structure. No explicit comment added (follows existing convention without over-commenting).

### From Phase C

4. **CSS specificity fix for table border-radius**: Discovered that the Tailwind prose theme (milkdown) has a `@media (min-width: 40rem) { .milkdown-theme-nord.prose table { border-radius: var(--radius-lg); } }` rule that was overriding our `border-radius: var(--thorg-table-border-radius)` due to source order (same specificity). Fixed by adding `.milkdown` ancestor to the table container selectors, giving them higher specificity. This was a pre-existing issue that only surfaced when the Craft theme set `borderRadius: '0'`.

5. **Existing test updates for Craft theme compatibility**: The `table-styling.spec.ts` and `transclusion-table-cell.spec.ts` tests had assertions that assumed non-transparent backgrounds (pre-Craft assumptions). Updated to be theme-agnostic: header background can be any value (including transparent for scholarly design), hover variable can be in `rgba()` format, and transclusion background can be transparent.

6. **One assert per test**: Split the plan's combined assertions into individual test cases (e.g., separate tests for left border width, top border width, right border width, etc.) following the project's BDD testing guidelines.

### Review Feedback Fixes

7. **DRY: Extracted repeated test setup into `beforeEach`**:
   - `craft-table-design.spec.ts`: Moved `gotoWithFixture` + `waitForTable` into `test.beforeEach`; shared `table` locator via `let` at describe scope. Reduced 6 repetitions to 1.
   - `craft-transclusion-design.spec.ts`: Moved `gotoWithFixture` to outer `test.beforeEach`. Used nested `test.describe` blocks for "container styling" (8 tests sharing `transclusion` locator) and "source pill styling" (4 tests sharing `pill` locator), each with their own `beforeEach`. The header line test stands alone since it has unique locator logic.

8. **Removed unused import**: Removed `waitForEditorReady` from `craft-transclusion-design.spec.ts` (called internally by `gotoWithFixture`).

## Verification Results

- `npm run test` -- PASS (641 tests, 39 test files)
- `npx playwright test` -- PASS (65 tests)
- All 18 new E2E tests pass (6 table + 12 transclusion)
- All pre-existing E2E tests pass (47 tests, including updated assertions)
- Screenshot baselines captured for `craft-table-scholarly.png` and `craft-transclusion-scholarly.png`
