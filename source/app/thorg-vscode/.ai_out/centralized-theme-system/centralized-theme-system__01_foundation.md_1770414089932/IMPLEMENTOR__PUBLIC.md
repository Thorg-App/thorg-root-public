# Phase 01: Foundation -- Implementation Report

## Summary

Phase 01 is fully implemented. The centralized `useApplyThemeVariables` hook and `PreSetThemes.Craft` constant are created in `thorg-react-primitives`, establishing the CSS variable contract for the entire theme system.

## Files Created / Modified

| File | Action | Description |
|------|--------|-------------|
| `libs/ui/thorg-react-primitives/package.json` | MODIFIED | Added `@thorg/core-data-only` dependency |
| `libs/ui/thorg-react-primitives/src/theme/useApplyThemeVariables.ts` | CREATED | Centralized hook (126 required + 2 optional state + 10 optional design extension CSS vars) |
| `libs/ui/thorg-react-primitives/src/theme/PreSetThemes.ts` | CREATED | Static class with `Craft` theme constant |
| `libs/ui/thorg-react-primitives/src/theme/index.ts` | CREATED | Barrel for theme module |
| `libs/ui/thorg-react-primitives/src/index.ts` | MODIFIED | Added theme exports |
| `libs/ui/thorg-react-primitives/src/theme/useApplyThemeVariables.test.ts` | CREATED | 34 tests for the hook |
| `libs/ui/thorg-react-primitives/src/theme/PreSetThemes.test.ts` | CREATED | 9 tests for PreSetThemes |

## Key Design Decisions

### 1. Inlined setProperty calls (no separate cssVariableMap.ts)
Per reviewer feedback, the `setProperty` calls are inlined directly in the hook, matching the existing `useEditorThemeVariables` pattern. No separate mapping file was created. The plan's detailed tables serve as the specification document.

### 2. Extracted pure helper functions for testability
Three pure (non-React) helper functions were extracted and exported:
- `applyRequiredCssVariables(root, theme)` -- 126 required CSS variables
- `applyOptionalStateCssVariables(root, state)` -- success* optional fields
- `applyOptionalDesignExtensionCssVariables(root, extensions)` -- 10 design extension variables

These can be tested directly without `renderHook`, and are composed by the `useApplyThemeVariables` hook.

### 3. Test data strategy: PreSetThemes.Craft as primary fixture
Used `PreSetThemes.Craft` as the primary test fixture (guaranteed complete). Created minimal local fixtures via spreading for the "no designExtensions" and "partial designExtensions" test cases.

### 4. Dependency format: `file:` protocol
Used `"@thorg/core-data-only": "file:../../core-shared/thorg-core-data-only-ts"` matching the pattern used by sibling UI libraries (`thorg-wysiwyg-editor-ts`, `thorg-react-flow`, `thorg-ui-test-tools`).

## Test Results

**85 tests pass** (5 test files) including:
- 34 new hook tests covering all CSS variable categories
- 9 new PreSetThemes tests validating Craft theme structure and values
- 42 existing tests remain green

## Compilation Status

- `tsc --build` for `thorg-react-primitives`: **PASSES** (exit code 0)
- All compile steps up to `compile:test-tools`: **PASS**
- `compile:test-tools`: **FAILS** (pre-existing issue -- `mockThemes.ts` missing fields added to `ThemeProperties` in a prior change). This is NOT caused by Phase 01.

## Known Pre-Existing Issue

`./compile.sh` fails at `compile:test-tools` because `thorg-ui-test-tools/src/theme/mockThemes.ts` is missing required fields from the current `ThemeProperties` interface:
- `core.backgrounds`, `core.borders`
- `typography.fontFamilies`, `typography.headingFontSize`, `typography.lineHeights`
- `editor.state.warningColor`, `editor.state.warningBackground`

This was identified in the plan and is deferred (out of scope for Phase 01). Phase 01 tests create their own complete fixtures and do not depend on these mock themes.

## CSS Variable Count

- Required: 126 (14 core + 19 typography + 5 state + 6 input + 4 spacing + 2 error + 2 transitions + 2 borders + 4 minimap + 6 edge + 47 editor-existing + 15 editor-new)
- Optional state: 2 (successColor, successBackground)
- Optional design extensions: 10 (4 accent + 3 reference + 3 letterSpacing)
- Grand total: 138

## Acceptance Criteria Status

- [x] `@thorg/core-data-only` listed as dependency in `thorg-react-primitives/package.json`
- [x] `import { useApplyThemeVariables, PreSetThemes } from 'thorg_thorg-react-primitives'` resolves
- [x] Rendering `useApplyThemeVariables(PreSetThemes.Craft)` sets `--thorg-core-bg` to `#1a1b1e` on `:root`
- [x] All 47 existing `--thorg-editor-*` / `--thorg-table-*` variable names set when hook is called
- [x] `--thorg-ext-accent-primary` set to `#6b8cce` when Craft theme is applied
- [x] `--thorg-ext-accent-primary` NOT set when theme without designExtensions is applied
- [x] `PreSetThemes.Craft.core.backgroundColor` equals `'#1a1b1e'`
- [x] `PreSetThemes.Craft.designExtensions?.accent?.primary` equals `'#6b8cce'`
- [x] TypeScript compilation succeeds for `thorg-react-primitives`
- [x] All unit tests pass (85/85)
