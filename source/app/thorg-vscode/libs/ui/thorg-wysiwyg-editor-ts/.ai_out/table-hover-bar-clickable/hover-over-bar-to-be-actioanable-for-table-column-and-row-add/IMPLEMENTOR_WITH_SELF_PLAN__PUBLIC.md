# Completed: Make Table Hover Bars Fully Clickable

## What was done

Made the entire table hover bar clickable for adding rows/columns, not just the + icon button.

**Changes:**
- Moved click event listeners from button elements to bar container elements
- Added `cursor: pointer` CSS to bar containers to indicate clickability
- The + button remains as a visual indicator but the entire bar is now the click target

## Files modified

### `/src/plugins/table-controls/tableControlsPlugin.ts`
- Lines 364-365: Changed click listeners from `overlay.rowButton`/`overlay.colButton` to `overlay.rowControl`/`overlay.colControl`
- Lines 385-386: Updated cleanup to remove listeners from the correct elements

### `/src/plugins/table-controls/tableControls.css`
- Added `cursor: pointer` to `.thorg-table-add-row, .thorg-table-add-col` selector

## Tests

- All 271 existing tests pass
- Visual verification with Playwright confirmed:
  - Clicking on the row bar (away from the + button) adds a new row
  - Clicking on the column bar (away from the + button) adds a new column
  - The cursor changes to pointer when hovering over the bar

## Notes

- No architectural changes - this was a simple refactoring of where click handlers are attached
- The existing handler logic (`handleAddRowClick`, `handleAddColClick`) works unchanged
- The bars already had `pointer-events: auto` so they were receiving mouse events, just not handling clicks
