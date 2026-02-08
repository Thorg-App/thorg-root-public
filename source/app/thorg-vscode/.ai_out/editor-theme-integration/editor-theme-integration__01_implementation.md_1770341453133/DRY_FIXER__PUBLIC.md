# DRY_FIXER__PUBLIC: Editor Theme Integration (Phase 01)

## Status: COMPLETE -- 1 knowledge duplication found and fixed

## Analysis Summary

Analyzed 6 files for knowledge duplication across the Editor Theme Integration implementation.

### Duplication Found: Theme-Independent Layout Defaults

**The knowledge:** "What are the editor's structural/layout constants?" (spacing, borders, transitions, table sizing, font sizes, padding, weights).

**Where it was duplicated (3 TS locations + 1 CSS):**
1. `mockLightTheme.editor` in `mockThemes.ts`
2. `mockDarkTheme.editor` in `mockThemes.ts`
3. `createVSCodeTheme().editor` in `vscodeTheme.ts`
4. `editor-variables.css` (CSS fallback defaults -- intentionally separate, not touched)

These 19 layout values were identical across all 3 TypeScript sources. They are theme-independent (same for light, dark, and any future theme). If any value changes (e.g., table border-radius from `8px` to `6px`), all 3 sources must be updated together -- clear knowledge duplication.

**Affected properties (19 values):**
- `spacing`: xs, sm, md, contentPadding
- `borders`: radius, width
- `transitions`: duration
- `typography.fontSizeSmall`
- `table` (layout only): controlSize, controlBtnSize, controlBorderRadius, marginRight, borderRadius, outerBorderWidth, headerWeight, cellPaddingVertical, cellPaddingHorizontal, fontSize

### What Was NOT Flagged (and why)

1. **CSS variable names** in `editor-variables.css` vs `useEditorThemeVariables.ts`: Acknowledged in the plan as intentional (static defaults vs runtime overrides). Different purposes.

2. **Dark color values** duplicated in `mockDarkTheme`, `vscodeTheme` (#todo values), and `editor-variables.css`: The `#todo` values in `createVSCodeTheme()` are explicitly temporary -- they will be replaced with `var(--vscode-*)` references when theme derivation is implemented. Extracting them would create infrastructure destined for removal. Not worth the churn.

3. **`typography.fontFamily`** set to `'inherit'` in both mock themes but `'var(--vscode-font-family)'` in vscodeTheme: Different values for different contexts. Not shared.

## Fix Applied

Created `EditorThemeDefaults.ts` in `@thorg/core-data-only` with 5 exported constants:
- `EDITOR_SPACING_DEFAULTS` (typed as `EditorSpacingTheme`)
- `EDITOR_BORDERS_DEFAULTS` (typed as `EditorBordersTheme`)
- `EDITOR_TRANSITIONS_DEFAULTS` (typed as `EditorTransitionsTheme`)
- `EDITOR_FONT_SIZE_SMALL_DEFAULT` (string constant)
- `EDITOR_TABLE_LAYOUT_DEFAULTS` (10 theme-independent table properties, `as const`)

Consumers now spread/reference these constants instead of duplicating values.

## Verification Results

- `npm run compile:core`: PASS
- `./compile.sh`: PASS
- Hook tests (vitest, thorg-wysiwyg-editor-ts): PASS (11 tests)
- `npm run test`: PASS (846 tests, 33 test files, 0 failures)

## Commit

- `32d3000ce` - Extract editor layout defaults to eliminate knowledge duplication

## Files Changed

| File | Change |
|------|--------|
| `libs/core-shared/thorg-core-data-only-ts/src/theme/EditorThemeDefaults.ts` | NEW: Shared layout default constants |
| `libs/core-shared/thorg-core-data-only-ts/src/theme/index.ts` | MODIFIED: Added barrel export |
| `libs/ui/thorg-ui-test-tools/src/theme/mockThemes.ts` | MODIFIED: Use shared defaults via spread/import |
| `thorg-presentation/src/styling/vscodeTheme.ts` | MODIFIED: Use shared defaults via spread/import |
| `libs/ui/thorg-wysiwyg-editor-ts/package-lock.json` | MODIFIED: Lock file update from prior implementation step |
