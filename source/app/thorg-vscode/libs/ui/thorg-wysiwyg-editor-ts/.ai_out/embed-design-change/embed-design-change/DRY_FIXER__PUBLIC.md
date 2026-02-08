# DRY Fixer Report

## Files Analyzed

1. `src/internal/styling/editor-variables.css`
2. `src/internal/plugins/standard-transclusion/standardTransclusion.css`
3. `src/internal/plugins/standard-transclusion/StandardTransclusionView.tsx`
4. `src/internal/plugins/standard-transclusion/getNestingLevelClass.ts`
5. `src/internal/plugins/standard-transclusion/getNestingLevelClass.test.ts`
6. `src/internal/plugins/standard-transclusion/standardTransclusionNode.ts` (immediate context)

## DRY Violation Found and Fixed

### Knowledge Duplication: Status Message Layout

**Problem:** Five CSS classes all duplicated the same knowledge -- "how a transclusion status message is laid out" (`text-align: center; padding: var(--thorg-editor-spacing-md);`):

| Class | Duplicated Properties |
|-------|----------------------|
| `.standardTransclusionLoading` | `text-align: center; padding: var(--thorg-editor-spacing-md)` |
| `.standardTransclusionLoopMessage` | `text-align: center; padding: var(--thorg-editor-spacing-md)` |
| `.standardTransclusionNotFound` | `text-align: center; padding: var(--thorg-editor-spacing-md)` |
| `.standardTransclusionError` | `text-align: center; padding: var(--thorg-editor-spacing-md)` |
| `.standardTransclusionPlaceholder` | `text-align: center; padding: var(--thorg-editor-spacing-md)` |

**Why this is knowledge duplication (not just code duplication):** All five represent "transclusion status message layout." If we change how status messages are positioned (e.g., left-align, or change padding), ALL of them should change together. That is the hallmark of knowledge duplication.

**Fix:** Extracted a single `.standardTransclusionStatusMessage` base class containing the shared layout knowledge. Each specific class now only defines its unique visual identity (color, background, etc.).

### Files Modified

1. **`standardTransclusion.css`**: Added `.standardTransclusionStatusMessage` base class. Removed duplicated `text-align`/`padding` from individual classes. Removed the now-empty `.standardTransclusionLoading` rule.
2. **`StandardTransclusionView.tsx`**: Added `standardTransclusionStatusMessage` base class to all status message `<div>` elements (loading, notFound, error, loopMessage, error-boundary fallback).
3. **`standardTransclusionNode.ts`**: Added `standardTransclusionStatusMessage` base class to the vanilla DOM placeholder element.

## Items Evaluated But Not DRY Violations

| Pattern | Why NOT a violation |
|---------|-------------------|
| `color: var(--thorg-editor-error-color)` repeated in 3 classes | Applying a CSS variable is not knowledge duplication -- the variable IS the single source of truth. Applying it to different selectors is intentional. |
| `filter(Boolean).join(' ')` in 2 JSX locations | Standard React idiom. Two usages build different class lists for different DOM elements. They would NOT change together -- different knowledge. |
| Test setup in `getNestingLevelClass.test.ts` | Each test case has distinct input. No duplicated GIVEN/WHEN setup. Clean BDD pattern. |

## Test Results

All 69 tests pass (5 test files):
- `getNestingLevelClass.test.ts` - 4 tests
- `loopDetection.test.ts` - 14 tests
- `buildTabNotes.test.ts` - 12 tests
- `standardTransclusionNode.test.ts` - 21 tests
- `remarkStandardTransclusion.test.ts` - 18 tests
