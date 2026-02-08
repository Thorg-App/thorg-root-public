# Table Navigation Plugin - Implementation Notes (Private)

## Session State

Implementation completed in a single session.

## Key Implementation Details

### Cell Position Fix

The initial implementation used `next.pos + 1` to position the cursor in the next cell. This caused a warning:
```
TextSelection endpoint not pointing into a node with inline content (table_cell)
```

The fix was to use `next.pos + 2` because the GFM table structure is:
```
table > table_row > table_cell > paragraph > text
```

The `nextCell()` function returns a ResolvedPos pointing to the table_cell, so:
- `next.pos` = position before the cell
- `next.pos + 1` = inside the cell (but at cell level, not paragraph)
- `next.pos + 2` = inside the paragraph within the cell

### APIs Used from prosemirror-tables

```typescript
import { isInTable, selectionCell, nextCell } from '@milkdown/prose/tables';
```

- `isInTable(state)` - Check if cursor is in a table
- `selectionCell(state)` - Get ResolvedPos of current cell (throws if not in cell)
- `nextCell($pos, 'vert', dir)` - Get adjacent cell position (null at boundary)

### Custom `findTable` Implementation

The plan mentioned `findTable` but it's not exported from prosemirror-tables. Implemented manually by walking up the node depth chain looking for `node.type.name === 'table'`.

## Testing Approach

Due to ProseMirror's event handling, keyboard interactions are difficult to test with React Testing Library's `fireEvent`. The plugin was tested:

1. **Unit tests**: Verify module exports correctly
2. **Playwright visual tests**: Manually verified all keyboard behaviors work correctly

## Future Considerations

1. Arrow key behavior in multi-line cells (with hardbreaks): Currently checks if cursor is at start/end of the immediate parent paragraph, not the entire cell content. This matches LibreOffice Calc behavior but could be adjusted if needed.

2. The plugin does not handle cell selection (CellSelection) - only text cursor. This is intentional as cell selection has different semantics.
