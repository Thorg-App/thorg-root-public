# DRY Analysis: Phase 02 Theme Flexibility Extension

## Summary

Analyzed all 12+ files changed in the last 3 commits for knowledge duplication. Found **2 DRY violations** that were fixed, and identified **5 patterns** that were investigated but correctly left as-is.

## Violations Found and Fixed

### Fix 1: `BORDER_EDGE_NONE` constant (knowledge: "invisible border edge")

**Problem:** The literal `{ width: '0', color: 'transparent' }` was repeated 11 times across `PreSetThemes.ts` (5 occurrences) and `mockThemes.ts` (6 occurrences). All represent the same knowledge: "no border on this side". If the representation of "no border" ever changes (e.g., adding a `style` field to `BorderEdge`), all 11 sites would need updating together.

**Fix:** Extracted `BORDER_EDGE_NONE` constant in `EditorThemeDefaults.ts` and replaced all 11 occurrences.

**Files changed:**
- `libs/core-shared/thorg-core-data-only-ts/src/theme/EditorThemeDefaults.ts` -- added `BORDER_EDGE_NONE`
- `libs/ui/thorg-react-primitives/src/theme/PreSetThemes.ts` -- 5 replacements
- `libs/ui/thorg-ui-test-tools/src/theme/mockThemes.ts` -- 6 replacements

### Fix 2: `applyBorderEdge` helper (knowledge: "BorderEdge maps to width+color CSS variables")

**Problem:** In `useApplyThemeVariables.ts`, mapping a `BorderEdge` to CSS variables was done manually 8 times via paired `setProperty` calls:
```ts
root.style.setProperty('--prefix-width', edge.width);
root.style.setProperty('--prefix-color', edge.color);
```
This duplicates the knowledge "a `BorderEdge` produces two CSS variables with `-width` and `-color` suffixes". If `BorderEdge` gains a third field (e.g., `style`), all 8 pairs would need updating.

**Fix:** Extracted `applyBorderEdge(root, cssVarPrefix, edge)` helper and replaced 8 pairs (16 lines) with 8 single-line calls.

**Files changed:**
- `libs/ui/thorg-react-primitives/src/theme/useApplyThemeVariables.ts` -- added helper, replaced 8 usages

## Patterns Investigated and Left As-Is

### 1. CSS fallback values in `editor-variables.css` matching `mockDarkTheme` values

Both use Nord-derived color values like `#d8dee9`, `#2e3440`. However, these serve **different purposes**: CSS fallbacks prevent FOUC before the JS hook fires; mock themes exist for testing. They could diverge independently without issue. **Different knowledge.**

### 2. `setProperty` calls for `TransclusionSourcePillTheme` (12 properties)

While repetitive, each line maps a distinct CSS property to a distinct CSS variable. They represent different styling concepts and would change independently. A helper would add indirection without meaningful knowledge deduplication. **Different knowledge.**

### 3. Craft theme not using `EditorThemeDefaults` layout constants

Craft intentionally specifies its own design values rather than spreading defaults. The Craft design system is independent knowledge from the "default" design system. They would change separately. **Different knowledge.**

### 4. E2E test `getComputedStyle` extraction pattern

Both `craft-table-design.spec.ts` and `craft-transclusion-design.spec.ts` use `await locator.evaluate((el) => getComputedStyle(el).X)`. This is idiomatic Playwright code. Each test extracts a different property, and a helper would save ~1 line per test at the cost of indirection. **Acceptable test idiom, not knowledge duplication.**

### 5. Blockquote borderWidth `'3px'` in Craft vs `EDITOR_BLOCKQUOTE_BORDER_WIDTH_DEFAULT`

Craft theme uses the literal `'3px'` while mock themes use the `EDITOR_BLOCKQUOTE_BORDER_WIDTH_DEFAULT` constant (also `'3px'`). The Craft value is a deliberate design choice; the default is a structural constant. They represent different knowledge that coincidentally has the same value, and they could diverge independently.

## Verification

- `npm run compile:core` -- PASS
- `npm run compile:presentation` -- PASS
- `npm run test` -- PASS (641 tests, 39 test files)
