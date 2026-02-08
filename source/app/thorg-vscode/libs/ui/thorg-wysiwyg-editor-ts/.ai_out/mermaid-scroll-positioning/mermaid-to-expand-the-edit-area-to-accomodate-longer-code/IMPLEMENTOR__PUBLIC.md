# Implementation Report: Smart Scroll Positioning When Exiting Mermaid Edit Mode

## Summary

Successfully implemented smart scroll positioning that centers the cursor in the viewport after exiting mermaid edit mode via keyboard navigation.

## Files Changed

### New Files

| File | Purpose |
|------|---------|
| `src/internal/plugins/mermaid/mermaidScrollUtils.ts` | Scroll utility functions: `findScrollableAncestor`, `calculateScrollAdjustment`, `smartScrollAfterExit` |
| `e2e/mermaid-scroll-positioning.spec.ts` | 5 E2E test cases for scroll positioning behavior |

### Modified Files

| File | Change |
|------|--------|
| `src/internal/plugins/mermaid/MermaidDiagramView.tsx` | Added import for `smartScrollAfterExit` and call in `moveProseMirrorCursor()` |
| `src/internal/plugins/mermaid/CLAUDE.md` | Added documentation for scroll positioning feature (Quick Reference, Key Decision #7, Test Files) |

## Implementation Details

### Algorithm

The scroll adjustment uses a "dead zone" approach:
- Dead zone: 35%-65% of viewport height
- If cursor is within dead zone: no scroll adjustment
- If cursor is outside dead zone: scroll to center cursor at 50% of viewport

```typescript
// Constants
const DEAD_ZONE_MIN = 0.35;
const DEAD_ZONE_MAX = 0.65;
const TARGET_RATIO = 0.50;

// Calculation
if (cursorRatio >= DEAD_ZONE_MIN && cursorRatio <= DEAD_ZONE_MAX) {
  return 0; // No adjustment needed
}
return cursorY - (viewportHeight * TARGET_RATIO);
```

### Integration Point

The scroll adjustment is triggered in `moveProseMirrorCursor()` after focusing the editor:

```typescript
view.focus();
requestAnimationFrame(() => {
  smartScrollAfterExit(view);
});
```

This ensures:
- Only keyboard navigation exits trigger scroll (ArrowUp/Down on boundaries, Enter)
- Blur/toggle button/Escape exits do NOT trigger scroll
- DOM has finished updating before measuring positions

## Test Results

All tests pass:
- 23 mermaid E2E tests pass (+ 2 pre-existing skipped)
- 701 unit tests pass
- TypeScript type checking passes

### Scroll Positioning Tests

| Test | Status |
|------|--------|
| M-SP1: Cursor below dead zone (>65%) + ArrowDown exit -> scrolls to center | PASS |
| M-SP2: Cursor above dead zone (<35%) + ArrowUp exit -> scrolls to center | PASS |
| M-SP3: Cursor in dead zone (35%-65%) + Enter exit -> no scroll | PASS |
| M-SP4: Non-keyboard exit (toggle button) -> no scroll | PASS |
| M-SP5: Cursor below dead zone + Enter exit -> scrolls to center | PASS |

## Deviations from Plan

### Test M-SP4: Changed from blur to toggle button

**Original plan**: Test blur (click outside) does not trigger scroll.

**Issue**: Clicking elsewhere in the editor causes ProseMirror to scroll to the click position (its default focus behavior), making it difficult to test scroll preservation.

**Resolution**: Changed to test toggle button exit instead. This still verifies the core requirement: non-keyboard exits do not trigger smart scroll positioning.

## Key Design Decisions Preserved from Plan

1. **Instant scroll** (`behavior: 'instant'`) - Avoids race conditions with typing during smooth scroll animation
2. **Dead zone (35%-65%)** - Prevents jarring micro-adjustments when cursor is already reasonably positioned
3. **requestAnimationFrame timing** - Ensures DOM has finished updating after `focus()` before measuring positions
4. **Auto-detect scroll container** - Walks up DOM tree to find first scrollable ancestor, more robust across embedding contexts
