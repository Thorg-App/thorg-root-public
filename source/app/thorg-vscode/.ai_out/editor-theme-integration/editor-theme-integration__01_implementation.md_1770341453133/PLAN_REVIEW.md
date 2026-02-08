# Plan Review: Editor Theme Integration (Phase 01)

## Executive Summary

The plan is well-structured, follows existing codebase patterns faithfully, and correctly maps all CSS variables to a clean interface hierarchy. The implementation is appropriately KISS -- no over-engineering, no unnecessary abstractions. There are two minor issues (CSS variable count mismatch in documentation, and a DRY opportunity in the hook) and one item worth flagging (the `EditorTransclusionAccentTheme` is a separate interface where inline nesting would also work), but nothing blocking. **Recommendation: APPROVED WITH MINOR REVISIONS** -- the implementor can address inline.

---

## Critical Issues (BLOCKERS)

None.

---

## Major Concerns

### Concern 1: CSS Variable Count -- "45" is Actually 47

- **Description**: The plan repeatedly states "all 45 CSS variables" (lines 5, 12, 535, 541, 543, 633, 709, 712, 737, 755). The actual CSS file (`editor-variables.css`) contains **47** distinct CSS variable definitions, not 45. This error originates from the high-level plan and original task.
- **Why**: If the implementor trusts the count and stops at 45, they might miss 2 variables. However, the plan's actual code (interface definitions and hook) correctly covers all 47 variables. The count in the text is the only issue.
- **Verification**: I counted each `--thorg-*:` definition in `editor-variables.css` -- there are exactly 47 unique CSS variable assignments.
- **Suggestion**: The implementor should replace all instances of "45" with "47" in documentation/comments. The plan's code itself is already correct and covers all 47. The interface has 47 leaf properties and the hook has 47 `setProperty` calls. This is a documentation-only fix.

---

## Simplification Opportunities (PARETO)

### Opportunity 1: Consider a Mapping-Driven Hook Instead of 47 Individual setProperty Calls

- **Current approach**: 47 individual `root.style.setProperty(...)` calls in the hook (Step 4, lines 564-629).
- **Simpler alternative**: Define a `Record<string, string>` mapping from CSS variable name to EditorTheme property path, then iterate. For example:

```typescript
const EDITOR_CSS_VAR_MAPPING: ReadonlyArray<readonly [cssVar: string, value: (e: EditorTheme) => string]> = [
  ['--thorg-editor-text-color', e => e.text.color],
  ['--thorg-editor-text-secondary', e => e.text.secondary],
  // ... all 47
] as const;
```

Then the hook becomes:

```typescript
useEffect(() => {
  const root = document.documentElement;
  for (const [cssVar, getValue] of EDITOR_CSS_VAR_MAPPING) {
    root.style.setProperty(cssVar, getValue(editor));
  }
}, [editor]);
```

- **Value**: The mapping could be shared between the hook and a future test that verifies completeness (assert `EDITOR_CSS_VAR_MAPPING.length === 47`). It also makes adding/removing variables a single-line change instead of touching both the mapping AND the hook body.
- **Counter-argument**: The plan's DRY Consideration (line 633) already acknowledges this trade-off and defers it. For 47 variables, the explicit approach is still readable and there is no functional duplication (just structural repetition). This is a **nice-to-have**, not a blocker.
- **Recommendation**: Leave to implementor's judgment. Both approaches are acceptable for Phase 01.

### Opportunity 2: `EditorTransclusionAccentTheme` Could Be Inlined

- **Current approach**: A separate `EditorTransclusionAccentTheme` interface with 3 properties (`primary`, `secondary`, `tertiary`), nested under `EditorTransclusionTheme.accent`.
- **Simpler alternative**: Inline the 3 accent properties directly on `EditorTransclusionTheme` as `accentPrimary`, `accentSecondary`, `accentTertiary`.
- **Value**: Eliminates one interface (from 11 sub-interfaces to 10). The nesting depth `editor.transclusion.accent.primary` becomes `editor.transclusion.accentPrimary`.
- **Counter-argument**: The separate interface provides better semantic grouping and follows the pattern of the CSS file which groups these under a "Transclusion Accent Tiers" comment block. The 3-property sub-interface is not over-engineering.
- **Recommendation**: Keep as-is. The grouping is semantically correct and follows the CSS structure.

---

## Minor Suggestions

### 1. Test Environment Note

The plan's testing strategy (Step 6 / lines 698-712) mentions `@testing-library/react`'s `renderHook`. This is correct -- the library has `@testing-library/react` as a devDependency. However, the plan should note that the test environment is `happy-dom` (not jsdom), per `vite.config.ts`. This matters because `document.documentElement.style` needs to be supported by the test environment. `happy-dom` supports this, so there is no functional issue -- just a documentation gap.

### 2. Hook Test -- `thorg-ui-test-tools` Not Available

The plan's test (lines 698-712) suggests using a "mock EditorTheme object." The plan's Flag 3 (line 749) correctly notes that `thorg-ui-test-tools` is NOT a devDependency of `thorg-wysiwyg-editor-ts`. The test will need to either:
- (a) Add `thorg_thorg-ui-test-tools` as a devDependency to use `mockDarkTheme.editor`, or
- (b) Construct a test `EditorTheme` object inline in the test file.

Option (a) is cleaner and follows existing patterns (other libraries use `thorg-ui-test-tools` as a devDep). The implementor should add this devDependency.

### 3. Import Path in Original Task

The original task (`01_implementation.md` line 140) shows `import type { EditorTheme } from 'thorg-core-data-only-ts'` but the actual package name is `@thorg/core-data-only` (as confirmed by `package.json` and existing imports in the editor library). The **detailed plan** correctly uses `@thorg/core-data-only` (line 548). No action needed -- the detailed plan is correct.

### 4. Re-exporting `EditorTheme` from the Editor Library

Step 5 (line 651) proposes `export type { EditorTheme } from '@thorg/core-data-only'` in the editor library's barrel. This is consistent with the existing pattern in `external/index.ts` which already re-exports types from `@thorg/core-data-only` (lines 13-21 of the current file). Good.

### 5. The `vscodeTheme.ts` Has an AnchorPoint

The plan's Step 3 modifies `createVSCodeTheme()` in `vscodeTheme.ts`. This function has `@AnchorPoint("anchor_point.a0F7mmdgr9f99D0AcAycp6ux")`. The implementor MUST preserve this anchor point. The plan does not explicitly mention this. Per CLAUDE.md: "Keep exact same ID when moving/modifying code."

### 6. `EditorTheme` Property Naming Consistency

The plan uses `fontSizeSmall` in `EditorTypographyTheme` and `fontSize` in `EditorTableTheme`. This is fine -- they represent different things (a generic small font size vs. the table's font size). No issue, just noting it was checked.

---

## Verification of Plan Assumptions Against Codebase

| Assumption | Verified? | Notes |
|---|---|---|
| `ThemeProperties.ts` follows section-divider pattern | YES | File uses `// ====` dividers, TSDoc on every interface/property |
| Barrel at `src/theme/index.ts` does `export *` | YES | Single line: `export * from './ThemeProperties'` |
| `mockThemes.ts` implements `ThemeProperties` directly | YES | Both `mockLightTheme` and `mockDarkTheme` typed as `ThemeProperties` |
| `createVSCodeTheme()` returns `ThemeProperties` | YES | `export const createVSCodeTheme = (): ThemeProperties => ({...})` |
| Editor library barrel: `index.ts` -> `external/index.ts` | YES | `export * from './external'` |
| No `src/hooks/` directory in editor library | YES | Directory does not exist, needs creation |
| Package name is `@thorg/core-data-only` | YES | Confirmed via `package.json` and existing imports |
| Package name is `thorg_thorg-wysiwyg-editor-ts` | YES | Per `package.json` |
| `@testing-library/react` available as devDep | YES | In `package.json` devDependencies |
| `thorg-ui-test-tools` NOT a devDep of editor library | YES | Not in `package.json` |
| Test environment is `happy-dom` | YES | Per `vite.config.ts` |
| CSS variables count | **INCORRECT** | Plan says 45, actual count is **47** |

---

## Strengths

1. **Faithful to existing patterns**: The plan precisely mirrors the `ThemeProperties.ts` code style (section dividers, TSDoc, nested interfaces). The implementor will have no ambiguity about code style.

2. **Complete interface-to-CSS mapping**: Every CSS variable in `editor-variables.css` has a corresponding interface property. The mapping table in the original task (lines 36-95) is thorough and accurate.

3. **Proper layer boundaries**: The plan correctly keeps `thorg-wysiwyg-editor-ts` VSCode-agnostic. The hook consumes `EditorTheme` (from `@thorg/core-data-only`), not `--vscode-*` variables. The VSCode mapping lives in `thorg-presentation`.

4. **Pragmatic handling of unmapped properties**: Using hardcoded defaults with `// #todo` comments for properties without VSCode equivalents is the right 80/20 approach. Full derivation is deferred to future work.

5. **Correct identification of the "no stories" situation**: The plan correctly identifies that there are no editor stories and scopes "Storybook wiring" to mean "export readiness" rather than creating new stories. This prevents scope creep.

6. **Well-defined implementation order**: Steps 1-6 follow the natural dependency chain. The commit strategy is sensible.

7. **Concrete values provided**: Both mock theme objects and the VSCode mapping have fully specified values. The implementor does not need to make guesses.

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Minor Revisions for Implementor (inline, no plan iteration needed)**:

1. Replace "45" with "47" in all documentation/comments (the code itself is already correct).
2. Preserve `@AnchorPoint("anchor_point.a0F7mmdgr9f99D0AcAycp6ux")` on `createVSCodeTheme()`.
3. Add `thorg_thorg-ui-test-tools` as a devDependency to `thorg-wysiwyg-editor-ts/package.json` for the hook test.
4. Note that the test environment is `happy-dom` (not jsdom) when writing the hook test.
