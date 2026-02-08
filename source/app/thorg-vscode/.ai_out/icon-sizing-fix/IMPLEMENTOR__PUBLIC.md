# Icon Sizing Fix: Typography-Inspired Approach

## Summary

Implemented typography-inspired icon sizing for `WikiLinkHasMultipleTargetNotesIcon` to fix the issue where the icon appeared too small at `size=14` because the badge was included in scaling.

## Changes Made

### 1. WikiLinkHasMultipleTargetNotesIcon.tsx
- Added `SIZE_SCALE_FACTOR = 24 / 16` (1.5) constant with JSDoc explaining the typography analogy
- Modified component to calculate `effectiveSize = size * SIZE_SCALE_FACTOR` when size is provided
- Added CSS import for the new stylesheet

### 2. WikiLinkHasMultipleTargetNotesIcon.css (new file)
- Created minimal CSS file with documentation comment explaining the sizing pattern

### 3. PapersOverlaidOnEachOtherHasNumber.css
- Added `overflow: visible` to allow badge to extend beyond SVG bounds when scaled

### 4. external/icon/CLAUDE.md
- Documented the typography-inspired sizing pattern for future reference:
  - Main graphic = x-height (sized to requested `size` prop)
  - Extended elements = descenders (extend below main graphic)
  - Implementation formula: `effectiveSize = size * (viewBoxSize / mainGraphicHeight)`

### 5. WikiLinkHasMultipleTargetNotesIcon.test.tsx
- Updated size-related tests to reflect the new scaling behavior
- Added test case specifically for `size=14` scenario
- Added JSDoc comment explaining the scale factor

## Behavior

When `size=14`:
- SVG renders at 21px (14 * 1.5)
- Papers render at 14px (16/24 of 21px)
- Badge extends approximately 4px below (5/24 of 21px)

When `size` is undefined:
- No scaling applied, internal icon uses its default size of 24px

## Files Modified

| File | Action |
|------|--------|
| `.../WikiLinkHasMultipleTargetNotesIcon/WikiLinkHasMultipleTargetNotesIcon.tsx` | Modified |
| `.../WikiLinkHasMultipleTargetNotesIcon/WikiLinkHasMultipleTargetNotesIcon.css` | Created |
| `.../WikiLinkHasMultipleTargetNotesIcon/WikiLinkHasMultipleTargetNotesIcon.test.tsx` | Modified |
| `.../PapersOverlaidOnEachOtherHasNumber/PapersOverlaidOnEachOtherHasNumber.css` | Modified |
| `.../external/icon/CLAUDE.md` | Modified |

## Verification

- Compilation: PASSED (`./compile.sh` completed successfully)
- Tests: Unable to run in isolation (pre-existing dependency issues in test environment unrelated to these changes)
