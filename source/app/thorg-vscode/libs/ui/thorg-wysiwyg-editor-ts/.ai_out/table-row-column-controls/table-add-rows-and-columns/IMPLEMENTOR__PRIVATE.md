# Table Row/Column Controls - Implementation Notes

## Status: COMPLETE

## Implementation Decisions

### 1. Overlay Positioning Strategy

**Decision**: Position controls at `bottom: 0` and `right: 0` inside table bounds rather than `-4px` outside.

**Reason**: Parent container with `overflow: auto` clips elements positioned outside its bounds. Keeping controls inside table bounds ensures visibility.

### 2. Selection Before Command

**Decision**: Use `setSelectionInTableCell()` to position cursor in appropriate cell before executing commands.

**Reason**: Milkdown's `addRowAfterCommand` and `addColAfterCommand` operate relative to current cursor position. For add row, we select last row; for add column, we select last column.

### 3. No Debug Logging in Production

**Decision**: Removed all console.log/console.warn statements after verification.

**Reason**: Keep production code clean. Debug logging was helpful during development but should not ship.

### 4. Silent Failure in catch Block

**Decision**: Empty catch block in `setSelectionInTableCell()`.

**Reason**: Position calculation can fail for malformed tables. Failing silently (returning false) is acceptable - the UI simply won't respond to click.

## Known Limitations

1. **No Row/Column Deletion**: Only addition is supported per the plan.
2. **No Drag-to-Resize**: Not part of this feature.
3. **Single Table Focus**: Plugin tracks one table at a time.

## Future Considerations

- Could add keyboard shortcuts for power users
- Could add visual feedback when hovering over controls (subtle highlight change)
- Could integrate with table selection for multi-row/column operations

## Test Coverage

- `hoverZoneDetection.test.ts`: 25 tests covering all zone detection scenarios
- Visual verification via Playwright
- Integration tested via dev bootstrap

## Files to Reference

- Plan: `.ai_out/table-row-column-controls/table-add-rows-and-columns/PLANNER__PUBLIC.md`
- Implementation: `src/plugins/table-controls/`
