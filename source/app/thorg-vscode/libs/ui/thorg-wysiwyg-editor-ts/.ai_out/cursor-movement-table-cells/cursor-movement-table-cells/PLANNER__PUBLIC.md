# Implementation Plan: Custom Table Cell Keyboard Navigation (v2)

## Status: READY FOR IMPLEMENTATION

All critical issues from review have been addressed. See "Reviewer Feedback Addressed" section below.

---

## Problem Understanding

### Goal
Implement custom keyboard navigation for table cells in the Milkdown/ProseMirror editor, matching LibreOffice Calc conventions.

### Keyboard Behavior Requirements (LibreOffice Calc Style)

| Key | Behavior |
|-----|----------|
| **Enter** | Move down to cell below; exit table below if in bottom row |
| **Shift+Enter** | Move up to cell above; exit table above if in top row |
| **Ctrl+Enter** | Stay in same cell, add new line within that cell |
| **Up Arrow** | At start of cell content: move to cell above; At end of top row: exit table above |
| **Down Arrow** | At end of cell content: move to cell below; At end of bottom row: exit table below |

**Arrow Key Boundary Behavior (Option A - Confirmed):**
- Arrow keys move between cells ONLY when cursor is at cell boundary
- "At start" = cursor at position 0 in cell content
- "At end" = cursor at last position of cell content
- When cursor is in middle of text, arrow keys navigate within text normally

**Note:** Tab/Shift-Tab (horizontal navigation) already handled by GFM preset - no changes needed.

### Key Constraints
- Built on Milkdown 7 (ProseMirror underneath)
- Uses `@milkdown/preset-gfm` for table support
- Must follow project standards: DRY, SRP, KISS, no hacks
- Existing `tableKeymap` from GFM handles Tab/Shift-Tab and Enter (Enter currently exits table immediately)

---

## Reviewer Feedback Addressed

### 1. Keymap Priority (Critical Issue - RESOLVED)

**Problem:** Original plan assumed `.use()` ordering guarantees keymap priority. This is incorrect.

**Research Finding:** Milkdown's `KeymapManager` sorts keymaps by `priority` (default 50, higher runs first). GFM's `ExitTable` has no explicit priority.

**Solution:** Use `props.handleKeyDown` in a ProseMirror plugin. This runs BEFORE all keymaps, giving us guaranteed interception.

```typescript
// handleKeyDown runs before keymaps
new Plugin({
  props: {
    handleKeyDown(view, event) {
      if (event.key === 'Enter' && isInTable(view.state)) {
        return handleTableEnter(view);
      }
      return false;  // Let other handlers process
    }
  }
});
```

**Why not use $shortcut with higher priority?**
- `handleKeyDown` is simpler and more explicit
- Runs before ALL keymaps, not just lower priority ones
- No need to understand Milkdown's `$shortcut` API internals
- Consistent with standard ProseMirror patterns

### 2. Arrow Key Boundary Detection (Critical Issue - RESOLVED)

**Problem:** Original plan assumed arrow keys always jump cells. User clarified: Option A (boundary-only).

**Solution:** Check cursor position within cell content before navigating:

```typescript
function isAtCellBoundary(state: EditorState, direction: 'start' | 'end'): boolean {
  const $from = state.selection.$from;
  const parentOffset = $from.parentOffset;
  const contentSize = $from.parent.content.size;

  return direction === 'start'
    ? parentOffset === 0
    : parentOffset === contentSize;
}
```

**Arrow key behavior:**
- Up Arrow: Navigate to cell above ONLY if `isAtCellBoundary(state, 'start')`
- Down Arrow: Navigate to cell below ONLY if `isAtCellBoundary(state, 'end')`
- Otherwise: Return `false` to allow normal text navigation

### 3. hard_break in Table Cells (Verified)

**Research confirmed:** `hardbreak` (the Milkdown node name) IS valid in table cells.
- GFM table cells have `content: "paragraph"`
- `hardbreak` is `group: "inline"` in commonmark
- Paragraphs contain inline content
- Valid chain: table_cell > paragraph > hardbreak

**Note:** The node name is `hardbreak` (not `hard_break`).

### 4. Simplification Applied (Per Reviewer)

**Changes:**
1. Removed separate `cellNavigation.ts` module - using `nextCell` directly
2. Combined Enter/Down and Shift-Enter/Up handlers into shared functions
3. Reduced file count from 4 to 3

---

## High-Level Architecture

### Approach: ProseMirror Plugin with `handleKeyDown`

**Rationale:**
- `props.handleKeyDown` runs BEFORE all keymaps (guaranteed interception)
- `@milkdown/prose/tables` provides utilities: `nextCell`, `isInTable`, `findTable`, `selectionCell`
- Consistent with `$prose` pattern used by `tableControlsPlugin`

### Component Design (Simplified)

```
src/plugins/table-navigation/
  ├── index.ts                          # Public exports
  ├── tableNavigationPlugin.ts          # Plugin with handleKeyDown + all logic
  └── tableNavigationPlugin.test.ts     # Integration tests with real editor state
```

### Data Flow

```
KeyDown Event
    ↓
props.handleKeyDown (runs BEFORE keymaps)
    ↓
Check: isInTable(state)?
    ↓ (if yes)
Route by key:
  - Enter → moveVertically(+1)
  - Shift+Enter → moveVertically(-1)
  - Ctrl+Enter → insertHardbreak()
  - ArrowDown + atEnd → moveVertically(+1)
  - ArrowUp + atStart → moveVertically(-1)
    ↓
Navigation decision:
  - nextCell exists → move to it
  - nextCell null → exit table (above/below)
    ↓
dispatch(tr) with new selection
```

---

## Implementation Phases

### Phase 1: Create Plugin with Core Navigation

**Goal:** Implement Enter/Shift-Enter navigation (no boundary check needed).

**File:** `src/plugins/table-navigation/tableNavigationPlugin.ts`

**Key Steps:**
1. Create `moveVertically(view, dir)` function using `nextCell` directly
2. Create `exitTable(view, dir)` function using `Selection.near()`
3. Create `handleKeyDown` that routes Enter/Shift-Enter to `moveVertically`
4. Return `true` to intercept, `false` to pass through
5. Export plugin using `$prose` pattern

**Core logic (pseudocode):**
```typescript
function moveVertically(view: EditorView, dir: 1 | -1): boolean {
  const state = view.state;
  const $cell = selectionCell(state);
  const next = nextCell($cell, 'vert', dir);

  if (next) {
    // Move to start of next cell's content
    const tr = state.tr.setSelection(TextSelection.create(state.doc, next.pos + 1));
    view.dispatch(tr);
    return true;
  }

  // At boundary - exit table
  return exitTable(view, dir);
}

function exitTable(view: EditorView, dir: 1 | -1): boolean {
  const state = view.state;
  const table = findTable(state.selection.$from);
  if (!table) return false;

  const targetPos = dir === 1
    ? table.pos + table.node.nodeSize  // After table
    : table.pos;                        // Before table

  const $target = state.doc.resolve(targetPos);
  const sel = Selection.near($target, dir);
  const tr = state.tr.setSelection(sel);
  view.dispatch(tr);
  return true;
}
```

**Verification:**
- Enter in middle row moves down
- Enter in bottom row exits below
- Shift+Enter in middle row moves up
- Shift+Enter in top row exits above

### Phase 2: Add Ctrl+Enter (Insert Hardbreak)

**Goal:** Implement multi-line content in cells.

**Key Steps:**
1. Add `insertHardbreak(view)` function
2. Route Ctrl+Enter (Mod-Enter) to this handler
3. Handle both Ctrl key on Windows/Linux and Cmd key on Mac

**Core logic:**
```typescript
function insertHardbreak(view: EditorView): boolean {
  const state = view.state;
  const hardbreakType = state.schema.nodes.hardbreak;
  if (!hardbreakType) return false;

  const tr = state.tr.replaceSelectionWith(hardbreakType.create());
  view.dispatch(tr.scrollIntoView());
  return true;
}
```

**Verification:**
- Ctrl+Enter in cell inserts newline
- Cursor stays in same cell after insertion
- Multiple Ctrl+Enter creates multiple lines

### Phase 3: Add Arrow Key Boundary Navigation

**Goal:** Implement boundary-aware arrow key navigation.

**Key Steps:**
1. Add `isAtCellBoundary(state, direction)` helper
2. Route ArrowUp (when at start) and ArrowDown (when at end) to `moveVertically`
3. Return `false` for mid-text cursor to allow normal navigation

**Core logic:**
```typescript
function isAtCellBoundary(state: EditorState, direction: 'start' | 'end'): boolean {
  const $from = state.selection.$from;
  return direction === 'start'
    ? $from.parentOffset === 0
    : $from.parentOffset === $from.parent.content.size;
}

// In handleKeyDown:
if (event.key === 'ArrowUp' && isAtCellBoundary(state, 'start')) {
  return moveVertically(view, -1);
}
if (event.key === 'ArrowDown' && isAtCellBoundary(state, 'end')) {
  return moveVertically(view, 1);
}
```

**Verification:**
- ArrowUp at start of cell moves up
- ArrowUp in middle of text navigates within text (no interception)
- ArrowDown at end of cell moves down
- ArrowDown in middle of text navigates within text (no interception)

### Phase 4: Integrate and Test

**Goal:** Add plugin to editor, create integration tests.

**Files Modified:** `src/components/ThorgMarkdownEditor.tsx`

**Key Steps:**
1. Import `tableNavigationPlugin`
2. Add `.use(tableNavigationPlugin)` (order doesn't matter with handleKeyDown)
3. Create Playwright tests for visual verification

**Test file:** `src/plugins/table-navigation/tableNavigationPlugin.test.ts`

---

## Technical Considerations

### Key APIs from `@milkdown/prose/tables`

```typescript
import {
  isInTable,        // Check if cursor is in table
  selectionCell,    // Get ResolvedPos of current cell
  nextCell,         // Get position of adjacent cell (or null at boundary)
  findTable,        // Get table node and position
} from '@milkdown/prose/tables';
```

### `nextCell` Usage

```typescript
// nextCell($pos, axis, dir) returns ResolvedPos or null
const $cell = selectionCell(state);
const nextPos = nextCell($cell, 'vert', 1);  // 1 = down, -1 = up

if (nextPos) {
  // Move to next cell - add 1 to get inside cell content
  TextSelection.create(state.doc, nextPos.pos + 1);
} else {
  // At table boundary - exit table
}
```

### Selection State Handling

When text is selected within a cell:
- Enter/Shift-Enter: Selection is collapsed, then navigation happens (standard editor behavior)
- Arrow keys: If selection exists, boundary check uses `$from` (start of selection)

This matches standard text editor behavior - no special handling needed.

---

## Testing Strategy

### Unit/Integration Tests (`tableNavigationPlugin.test.ts`)

Test with real ProseMirror editor state (not mocks). Categories:

```typescript
describe('tableNavigationPlugin', () => {
  describe('GIVEN Enter key', () => {
    it('WHEN cursor in middle row THEN moves to cell below', () => { ... });
    it('WHEN cursor in bottom row THEN exits table below', () => { ... });
  });

  describe('GIVEN Shift+Enter', () => {
    it('WHEN cursor in middle row THEN moves to cell above', () => { ... });
    it('WHEN cursor in top row THEN exits table above', () => { ... });
  });

  describe('GIVEN Ctrl+Enter', () => {
    it('WHEN cursor in cell THEN inserts hardbreak', () => { ... });
    it('WHEN hardbreak inserted THEN cursor stays in cell', () => { ... });
  });

  describe('GIVEN ArrowUp', () => {
    it('WHEN cursor at start of cell THEN moves to cell above', () => { ... });
    it('WHEN cursor in middle of text THEN does NOT intercept', () => { ... });
  });

  describe('GIVEN ArrowDown', () => {
    it('WHEN cursor at end of cell THEN moves to cell below', () => { ... });
    it('WHEN cursor in middle of text THEN does NOT intercept', () => { ... });
  });
});
```

### Playwright Tests (Visual Verification)

Create test with 3x3 table. Verify cursor positions via DOM selection state.

---

## File Summary

| File | Action | Description |
|------|--------|-------------|
| `src/plugins/table-navigation/index.ts` | Create | Public exports |
| `src/plugins/table-navigation/tableNavigationPlugin.ts` | Create | Plugin with handleKeyDown and all navigation logic |
| `src/plugins/table-navigation/tableNavigationPlugin.test.ts` | Create | Integration tests |
| `src/components/ThorgMarkdownEditor.tsx` | Modify | Add plugin import and `.use()` |

---

## Risk Assessment

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| handleKeyDown conflicts with other plugins | Low | Medium | Only intercept when in table; return false otherwise |
| Arrow navigation breaks text editing | Low | High | Boundary check ensures mid-text navigation works |
| Ctrl+Enter conflicts with OS shortcuts | Low | Low | Use `event.metaKey || event.ctrlKey` for cross-platform |
| Exit table creates empty paragraph | Low | Low | `Selection.near()` finds existing content first |

---

## Summary

This revised plan addresses all critical reviewer concerns:

1. **Keymap priority** - Using `handleKeyDown` which runs BEFORE all keymaps
2. **Arrow key boundary** - Only navigate at cell boundaries; normal text nav otherwise
3. **hard_break validation** - Confirmed valid; node name is `hardbreak`
4. **Simplification** - Using `nextCell` directly; combined handlers; fewer files

**Key behavioral summary:**
- Enter/Down Arrow (at boundary): Move to cell below or exit table
- Shift+Enter/Up Arrow (at boundary): Move to cell above or exit table
- Ctrl+Enter: Insert newline (hardbreak) within cell
- Arrow keys in middle of text: Normal text navigation (no interception)
- Tab/Shift-Tab: Unchanged (GFM handles horizontal navigation)

**Estimated complexity:** Medium - Leverages existing ProseMirror/Milkdown utilities with clear data flow.
