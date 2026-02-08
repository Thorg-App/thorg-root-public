# PLANNER Private State

## Research Completed (2026-01-23 Update)

### Critical Issue #1: Keymap Priority (RESOLVED)

**Finding:** Milkdown's `KeymapManager` supports `priority` on keymaps.

From `@milkdown/core/lib/index.js`:
```javascript
// Line 309: Keymaps are sorted by priority (higher first)
const sortedItems = items.sort(
  (a, b) => (b.priority ?? 50) - (a.priority ?? 50)
);
// Handlers are chained - first to return true wins
const chained = chainCommands(...commands2);
```

**GFM's tableKeymap** (line 685-692):
- `ExitTable` has NO explicit priority (defaults to 50)
- Shortcuts: `["Mod-Enter", "Enter"]`

**Solution:** Use `$shortcut` with explicit `priority: 100` to ensure our handlers run first.

### Critical Issue #2: Arrow Key Boundary Detection (RESOLVED)

**User confirmed Option A**: Arrow keys move between cells ONLY when cursor is at cell boundary.

**Implementation approach:**
- Get `$cell` from `selectionCell(state)`
- Get cursor position within cell: `selection.$from.parentOffset`
- Get cell content length: `selection.$from.parent.content.size`
- "At start" = `parentOffset === 0`
- "At end" = `parentOffset === contentSize`

For text cursor navigation:
- Up Arrow: Move to cell above IF cursor is at start of cell content
- Down Arrow: Move to cell below IF cursor is at end of cell content

### Critical Issue #3: hard_break in Table Cells (RESOLVED)

**Confirmed valid.** From research:
- GFM uses `cellContent: "paragraph"` for table cells
- `hardbreak` is `group: "inline"` in commonmark
- Paragraphs contain inline content
- Therefore, hardbreak IS allowed in table cells

Note: The node name is `hardbreak` (not `hard_break`).

### Simplification Applied

Per reviewer feedback, using `nextCell` directly instead of wrapper functions:

```typescript
function handleVerticalMove(state: EditorState, dispatch: Dispatch, dir: 1 | -1): boolean {
  if (!isInTable(state)) return false;

  const $cell = selectionCell(state);
  const next = nextCell($cell, 'vert', dir);

  if (next) {
    // Move to next cell
    dispatch?.(state.tr.setSelection(TextSelection.create(state.doc, next.pos + 1)));
    return true;
  }
  // Exit table
  return exitTable(state, dispatch, dir);
}
```

### Combined Handlers

Per reviewer feedback, Enter/Down and Shift-Enter/Up share the same navigation logic:
- `moveDown = handleVerticalMove(state, dispatch, 1)` - shared by Enter and Down Arrow (at boundary)
- `moveUp = handleVerticalMove(state, dispatch, -1)` - shared by Shift+Enter and Up Arrow (at boundary)

## Key Technical Details

### Milkdown API for High-Priority Keymaps

Option 1: Use `$shortcut` with priority
```typescript
const shortcut = $shortcut((ctx) => {
  return {
    'Enter': {
      key: 'Enter',
      priority: 100,  // Higher than GFM's default 50
      onRun: () => handleEnter
    }
  };
});
```

Option 2: Use `$prose` to create a plugin with `props.handleKeyDown`
```typescript
const plugin = $prose(() => new Plugin({
  props: {
    handleKeyDown(view, event) {
      // Runs before keymaps
      if (event.key === 'Enter' && isInTable(view.state)) {
        return handleTableEnter(view);
      }
      return false;
    }
  }
}));
```

**Decision:** Use Option 2 (`props.handleKeyDown`) because:
1. Runs BEFORE all keymaps (not just higher priority)
2. More explicit control flow
3. Simpler - no need to understand Milkdown's `$shortcut` API details
4. Consistent with how other editors handle overrides

### Position Model Clarification

For boundary detection:
```typescript
const sel = state.selection;
const $from = sel.$from;

// For text selection in a paragraph inside a cell:
// $from.depth = 3 (doc > table > row > cell > paragraph)
// $from.parent = paragraph node
// $from.parentOffset = cursor position within paragraph

const isAtStart = $from.parentOffset === 0;
const isAtEnd = $from.parentOffset === $from.parent.content.size;
```

### Exit Table Positions

**Above table:**
```typescript
const table = findTable(state.selection.$from);
const tableStart = table.pos;
const $before = state.doc.resolve(tableStart);
const sel = Selection.near($before, -1);  // -1 = search backward
```

**Below table:**
```typescript
const table = findTable(state.selection.$from);
const tableEnd = table.pos + table.node.nodeSize;
const $after = state.doc.resolve(tableEnd);
const sel = Selection.near($after, 1);  // 1 = search forward
```

## Files to Create

```
src/plugins/table-navigation/
  index.ts                    # Export plugin
  tableNavigationPlugin.ts    # Plugin with handleKeyDown
  tableNavigationPlugin.test.ts  # Integration tests
```

## Files to Modify

```
src/components/ThorgMarkdownEditor.tsx
  - Add import
  - Add .use(tableNavigationPlugin) (position doesn't matter with handleKeyDown approach)
```

## Session Continuity

If continuing in a new session:
1. Read this PRIVATE.md first
2. Reference PUBLIC.md for implementation phases
3. Key insight: Use `props.handleKeyDown` approach, NOT keymap priority
4. Arrow keys check boundary; Enter/Shift-Enter always navigate
5. `hardbreak` is the node name (not `hard_break`)
