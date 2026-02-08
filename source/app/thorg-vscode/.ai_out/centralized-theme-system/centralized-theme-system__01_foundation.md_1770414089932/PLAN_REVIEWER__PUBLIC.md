# Plan Review: Phase 01 Foundation -- Hook & PreSetThemes.Craft

## Executive Summary

This is a well-structured, thorough plan that correctly maps ALL `ThemeProperties` fields to CSS variables, preserves all 47 existing editor/table variable names exactly, and accurately transcribes Craft theme values from the showcase HTML. The plan is appropriately scoped (additive only, no migration), follows KISS, and has good test coverage. **One minor text inconsistency needs fixing** (variable count typo). No blocking issues found. PLAN_ITERATION can be skipped.

## Critical Issues (BLOCKERS)

None.

## Major Concerns

None. The plan is solid.

## Minor Issues (Inline Fixes Applied)

### 1. Variable Count Typo (Line 299)

- **Issue**: The plan says "Required: ~109 (14 core + 19 typo + 5 state + ...)" but the parenthetical adds up to 126, not 109. The "~109" is wrong.
- **Impact**: Misleading to the implementor, though the detailed tables are correct.
- **Inline Fix**: The correct required count is **126** (14 + 19 + 5 + 6 + 4 + 2 + 2 + 2 + 4 + 6 + 47 + 15). The grand total of ~138 is correct (126 required + 2 optional state + 10 optional designExtensions). The implementor should use the detailed tables as the source of truth, not this summary line.

### 2. Dependency Format Inconsistency Between Plan and Task Spec

- **Issue**: The task spec (`01_foundation.md`) suggests `"@thorg/core-data-only": "workspace:*"` but the plan correctly uses `"file:../../core-shared/thorg-core-data-only-ts"`.
- **Impact**: Low -- the plan is correct. The `file:` protocol matches the pattern used by sibling UI libraries (`thorg-wysiwyg-editor-ts`, `thorg-react-flow`, `thorg-ui-test-tools`). The implementor should follow the plan, not the task spec, on this detail.
- **No action needed** -- the plan already has it right.

### 3. cssVariableMap.ts -- Existence vs Inlining

- **Issue**: The plan lists `cssVariableMap.ts` as a file to create (architecture diagram, directory structure) but then in "Design Decision" (line 670-676) recommends potentially inlining the mapping directly into `useApplyThemeVariables.ts`. This is contradictory.
- **Impact**: Implementor confusion about whether to create the file or not.
- **Recommendation**: Resolve this ambiguity. The simplest KISS approach: inline the `setProperty` calls directly in the hook (matching the existing `useEditorThemeVariables` pattern), and do NOT create a separate `cssVariableMap.ts` file. If the implementor wants testability of the pure logic, extract helper functions within the same file. The separate mapping file is only justified if the mapping is consumed from multiple places, which it is not in Phase 01. **Remove `cssVariableMap.ts` from the file summary table and architecture diagram if inlining is chosen, to avoid confusion.**

## Simplification Opportunities (PARETO)

### 1. Drop cssVariableMap.ts File (recommended above)

- **Current**: Plan proposes both a separate mapping file AND inline setProperty calls.
- **Simpler alternative**: Inline the `setProperty` calls directly in `useApplyThemeVariables.ts`, with extracted helper functions (e.g., `applyCoreCssVars`, `applyEditorCssVars`). This matches the existing `useEditorThemeVariables` pattern.
- **Value**: One fewer file to create. Simpler mental model. The CSS var names are defined once in the `setProperty` calls; the plan's detailed tables serve as the specification document.

### 2. Test Data Strategy

- **Current**: Plan suggests either using `PreSetThemes.Craft` OR creating local test fixtures.
- **Recommendation**: Use `PreSetThemes.Craft` as the primary fixture (it is guaranteed complete). For the "no designExtensions" test case, create a single minimal local fixture via spreading Craft and overriding `designExtensions: undefined`. This avoids maintaining two complete theme objects.

## Minor Suggestions

1. **Barrel export comment**: The plan's barrel export (Step 5, line 496) shows `// Theme` as a comment. This is fine but consider `// Theme system` for slightly more descriptive context.

2. **Hook guard**: The plan mentions `if (!document?.documentElement) return;` as an SSR guard. Since this is strictly a VSCode webview environment, this guard is reasonable as a defensive one-liner but should NOT become more elaborate. The plan correctly notes this.

3. **Test file location**: The plan places tests in `src/theme/useApplyThemeVariables.test.ts` and `src/theme/PreSetThemes.test.ts`, which follows the collocated testing convention documented in the project's testing strategy. Correct.

## Verification Results

### ThemeProperties Field Coverage: COMPLETE

Every field from `ThemeProperties` interface (file: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/theme/ThemeProperties.ts`) is mapped to a CSS variable in the plan:

| Category | Fields | Mapped | Status |
|----------|--------|--------|--------|
| CoreTheme | 14 | 14 | PASS |
| TypographyTheme | 19 | 19 | PASS |
| StateColorsTheme (required) | 5 | 5 | PASS |
| StateColorsTheme (optional) | 2 | 2 | PASS |
| InputTheme | 6 | 6 | PASS |
| SpacingTheme | 4 | 4 | PASS |
| ErrorTheme | 2 | 2 | PASS |
| TransitionsTheme | 2 | 2 | PASS |
| BordersTheme | 2 | 2 | PASS |
| MinimapTheme | 4 | 4 | PASS |
| EdgeTheme | 6 | 6 | PASS |
| EditorTheme (existing 47) | 47 | 47 | PASS |
| EditorTheme (new fields) | 15 | 15 | PASS |
| DesignExtensionsTheme | 10 | 10 | PASS |

### 47 Existing Editor CSS Variable Names: EXACT MATCH

All 47 CSS variable names in the plan (lines 215-261) were verified against the source `useEditorThemeVariables.ts` (file: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.ts`). Every name matches character-for-character.

### Craft Theme Values: EXACT MATCH

All values in the plan's `PreSetThemes.Craft` object (lines 363-464) were verified against the `craftTheme` object in `1_craft-design-showcase.html` (file: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/.ai_out/ux-design-cohesive-themes/design-approaches/1_craft-design-showcase.html`, lines 24-291). Every value matches exactly.

### Dependency Setup: CORRECT

The `"file:../../core-shared/thorg-core-data-only-ts"` path format matches the pattern used by sibling UI libraries (`thorg-wysiwyg-editor-ts` line 24, `thorg-react-flow` line 25, `thorg-ui-test-tools` line 13). Adding `@thorg/core-data-only` (Green layer) as a dependency of `thorg-react-primitives` (Purple layer) is architecturally valid per the layer constraints.

### CSS Variable Naming Convention: CONSISTENT

The naming convention `--thorg-{category}-{property}` is consistent and sensible:
- Preserves existing `--thorg-editor-*` and `--thorg-table-*` names
- New categories (`core`, `typo`, `input`, `state`, `spacing`, `error`, `transition`, `border`, `minimap`, `edge`, `ext`) are short and descriptive
- Abbreviations are used consistently (`typo` for typography, `ff` for font-family, `lh` for line-height, `bg` for background, `ls` for letter-spacing, `ext` for extension)

### Test Coverage: SUFFICIENT

The proposed test scenarios cover:
- All variable categories for the hook (core, typography, state, input, spacing, error, transitions, borders, minimap, edge, editor, design extensions)
- Optional designExtensions conditional behavior (present, absent, partial)
- Optional state.success* conditional behavior
- Theme re-application on change
- PreSetThemes.Craft structural validation and key value spot-checks
- Follows GIVEN/WHEN/THEN pattern per project convention

## Strengths

1. **Exhaustive CSS variable mapping tables**: The plan provides a complete, easy-to-audit mapping from every ThemeProperties field to its CSS variable name. This is the key artifact and it is done well.

2. **Exact preservation of existing 47 variable names**: The plan explicitly calls this out and gets it right.

3. **Clear separation of required vs optional**: The plan correctly distinguishes required fields (always set) from optional fields (conditionally set) per the `approach-for-theme-setting.md` design.

4. **`satisfies ThemeProperties` for compile-time safety**: Using `satisfies` instead of `as` is the correct TypeScript pattern per project conventions.

5. **Pragmatic test data strategy**: Using `PreSetThemes.Craft` as the primary test fixture avoids the problem of incomplete mock themes in `thorg-ui-test-tools`.

6. **Correct scoping**: Phase 01 is purely additive. No existing code is removed or migrated.

7. **Sensible step ordering**: Dependency setup -> mapping -> hook -> PreSetThemes -> exports -> tests. Each step has clear prerequisites.

8. **The plan correctly identifies and defers the mock theme completeness issue** rather than scope-creeping Phase 01.

## Verdict

- [x] APPROVED WITH MINOR REVISIONS
- [ ] APPROVED
- [ ] NEEDS REVISION
- [ ] REJECTED

**Minor revisions needed (can be done inline by implementor):**
1. Fix the variable count typo (line 299: "~109" should be "~126")
2. Resolve the cssVariableMap.ts ambiguity: either commit to creating it or remove it from the file list. Recommendation: inline (KISS).

**PLAN_ITERATION can be SKIPPED.** The plan is ready for implementation with these minor inline adjustments.
