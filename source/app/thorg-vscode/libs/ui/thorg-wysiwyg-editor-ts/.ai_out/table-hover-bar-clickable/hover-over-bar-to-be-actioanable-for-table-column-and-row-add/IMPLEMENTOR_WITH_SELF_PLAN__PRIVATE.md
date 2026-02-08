# Implementation State: Table Hover Bars Fully Clickable

## Status: COMPLETE

## Implementation Summary

The task was straightforward:
1. The bar containers (`rowControl`, `colControl`) already existed and had `pointer-events: auto`
2. Only needed to move click handlers from buttons to containers
3. Added `cursor: pointer` for better UX

## Code Changes Made

### tableControlsPlugin.ts

**Before (lines 364-365):**
```typescript
overlay.rowButton.addEventListener('click', boundAddRowClick);
overlay.colButton.addEventListener('click', boundAddColClick);
```

**After:**
```typescript
// Attach click handlers to the bar containers (not just buttons) for larger click target
overlay.rowControl.addEventListener('click', boundAddRowClick);
overlay.colControl.addEventListener('click', boundAddColClick);
```

**Before (lines 385-386):**
```typescript
overlay.rowButton.removeEventListener('click', boundAddRowClick);
overlay.colButton.removeEventListener('click', boundAddColClick);
```

**After:**
```typescript
overlay.rowControl.removeEventListener('click', boundAddRowClick);
overlay.colControl.removeEventListener('click', boundAddColClick);
```

### tableControls.css

Added `cursor: pointer` to bar containers:
```css
.thorg-table-add-row,
.thorg-table-add-col {
  /* ... existing styles ... */
  cursor: pointer;
}
```

## Verification

- All 271 tests pass
- Playwright visual testing confirmed:
  - Row bar click (left side, away from button) -> row added (3 -> 4 rows)
  - Column bar click (top side, away from button) -> column added (2 -> 3 columns)

## Next Steps

None - task is complete and ready for review/merge.
