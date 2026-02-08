# Plan: Keyboard Navigation to EXIT the Mermaid Diagram Edit Area

## 1. Problem Understanding

### Goal
When a user is editing mermaid code in the textarea (code mode), they need keyboard shortcuts to exit the edit area and return focus to the ProseMirror document at a predictable cursor position.

### Current Behavior (Broken)
- **UP on top line of textarea**: Does nothing (cursor trapped)
- **DOWN on bottom line of textarea**: Does nothing (cursor trapped)
- **ENTER (no modifiers)**: Closes edit area, but cursor position in ProseMirror is undefined

### Desired Behavior
| Trigger | Condition | Action |
|---------|-----------|--------|
| **ArrowUp** | Cursor on first line of textarea | Save + close edit area + ProseMirror cursor ABOVE mermaid node |
| **ArrowDown** | Cursor on last line of textarea | Save + close edit area + ProseMirror cursor BELOW mermaid node |
| **Enter** (no modifiers) | Any position | Save + close edit area + ProseMirror cursor BELOW mermaid node |
| **Escape** | Any position | Save + close edit area + ProseMirror cursor stays as-is (current behavior, no change) |

### Constraints
- All changes go in `MermaidDiagramView.tsx` (events originate inside textarea, blocked by `stopEvent`)
- Must use `view` and `getPos` from `useNodeViewContext()` to position ProseMirror cursor
- Must not break existing functionality (Escape, Shift+Enter, Ctrl+Enter)

### Assumptions
- **Escape** should NOT move the ProseMirror cursor (it is a "cancel-like" exit; current behavior is acceptable -- cursor stays wherever ProseMirror last had it)
- "Top line" means no newline character exists before `selectionStart`
- "Bottom line" means no newline character exists after `selectionStart`
- We only check `selectionStart` (not `selectionEnd`), consistent with single-cursor navigation semantics

## 2. High-Level Architecture

### No New Components
This is a focused change within one file. The architecture remains the same -- we are adding exit-navigation logic to the existing `handleKeyDown` handler.

### Data Flow for Exit Navigation
```
User presses ArrowUp/ArrowDown/Enter in textarea
  -> handleKeyDown in MermaidDiagramView.tsx
  -> Detect boundary condition (first/last line, or Enter)
  -> saveCode() to persist editable code to ProseMirror node
  -> setViewMode('diagram') to close edit area
  -> Calculate ProseMirror cursor position using getPos() + node.nodeSize
  -> Dispatch ProseMirror transaction to move cursor
  -> Focus ProseMirror editor view
```

### Key Design Decision: Extract Cursor Positioning to Utility Functions

Rather than inlining ProseMirror cursor logic in the handler, extract two pure-ish helper functions:

1. **`isOnFirstLine(textarea)`** - Returns true if cursor is on the first line
2. **`isOnLastLine(textarea)`** - Returns true if cursor is on the last line
3. **`saveAndExitToProseMirror(direction)`** - Saves code, closes edit, moves PM cursor

This follows SRP: boundary detection is separate from cursor movement, which is separate from save logic.

## 3. Implementation Phases

### Phase 1: Extract Textarea Boundary Detection Functions

**Goal**: Create pure utility functions for detecting whether the textarea cursor is on the first or last line.

**File**: `MermaidDiagramView.tsx`

**Key Steps**:
1. Create `isOnFirstLine(textarea: HTMLTextAreaElement): boolean`
   - Returns `true` if `textarea.value.lastIndexOf('\n', selectionStart - 1) === -1`
   - i.e., no newline character exists before the cursor position
2. Create `isOnLastLine(textarea: HTMLTextAreaElement): boolean`
   - Returns `true` if `textarea.value.indexOf('\n', selectionStart) === -1`
   - i.e., no newline character exists at or after the cursor position

**Dependencies**: None

**Verification**: Unit tests (see Phase 3)

---

### Phase 2: Implement Exit Navigation in handleKeyDown

**Goal**: Add ArrowUp/ArrowDown/Enter exit behavior and ProseMirror cursor positioning.

**File**: `MermaidDiagramView.tsx`

**Key Steps**:

1. **Destructure additional context**: Change line 45 from:
   ```typescript
   const { node, setAttrs } = useNodeViewContext();
   ```
   to:
   ```typescript
   const { node, setAttrs, view, getPos } = useNodeViewContext();
   ```

2. **Create a `saveAndExitToProseMirror` function** that:
   - Takes a `direction` parameter: `'above' | 'below'`
   - Calls `setAttrs({ code: editableCode })` to save
   - Calls `setViewMode('diagram')` to close
   - Calls `performRender(editableCode)` for the re-render
   - Computes ProseMirror cursor position:
     - `'above'`: `Selection.near(view.state.doc.resolve(getPos()), -1)`
     - `'below'`: `Selection.near(view.state.doc.resolve(getPos() + node.nodeSize), 1)`
   - Dispatches ProseMirror transaction: `view.dispatch(view.state.tr.setSelection(selection))`
   - Calls `view.focus()`
   - Import `Selection` from `'@milkdown/prose/state'`

3. **Update `handleKeyDown`** to handle the three new cases:
   - **ArrowUp on first line**: `e.preventDefault()` + `saveAndExitToProseMirror('above')`
   - **ArrowDown on last line**: `e.preventDefault()` + `saveAndExitToProseMirror('below')`
   - **Enter (existing)**: Change existing `saveCode()` call to `saveAndExitToProseMirror('below')`

4. **Preserve existing behavior**:
   - Escape still calls `saveCode()` (no cursor movement, current behavior)
   - Shift+Enter still inserts newline (browser default)
   - Ctrl+Enter / Cmd+Enter still inserts newline manually
   - ArrowUp NOT on first line: do nothing (let textarea handle normally)
   - ArrowDown NOT on last line: do nothing (let textarea handle normally)

**Dependencies**: Phase 1

**Verification**: Unit tests (Phase 3) + Playwright (Phase 4)

**Important implementation detail**: The `getPos()` function from `useNodeViewContext()` returns a function. When called (`getPos()`), it returns the position of the node. However, note that `getPos` may return `undefined` in edge cases (node deleted). Add a guard:
```typescript
const pos = getPos();
if (pos === undefined) return;  // Node was removed from document
```

---

### Phase 3: Add Unit Tests

**Goal**: Test the boundary detection functions and the key handler decision logic.

**File**: `MermaidDiagramView.test.tsx`

**Key Steps**:

1. **Test `isOnFirstLine`**:
   - GIVEN single-line content WHEN cursor at any position THEN returns true
   - GIVEN multi-line content WHEN cursor on first line THEN returns true
   - GIVEN multi-line content WHEN cursor on second line THEN returns false
   - GIVEN empty textarea WHEN cursor at 0 THEN returns true

2. **Test `isOnLastLine`**:
   - GIVEN single-line content WHEN cursor at any position THEN returns true
   - GIVEN multi-line content WHEN cursor on last line THEN returns true
   - GIVEN multi-line content WHEN cursor on first line THEN returns false
   - GIVEN empty textarea WHEN cursor at 0 THEN returns true

3. **Test exit navigation key handler decision logic** (extend existing `shouldSaveOnKeyDown` pattern):
   - GIVEN ArrowUp on first line THEN should exit above
   - GIVEN ArrowUp NOT on first line THEN should not exit
   - GIVEN ArrowDown on last line THEN should exit below
   - GIVEN ArrowDown NOT on last line THEN should not exit
   - GIVEN Enter (no modifiers) THEN should exit below
   - GIVEN ArrowUp with shift modifier THEN should not exit (text selection)
   - GIVEN ArrowDown with shift modifier THEN should not exit (text selection)

**Dependencies**: Phase 1

**Verification**: `npx vitest run src/internal/plugins/mermaid/MermaidDiagramView.test.tsx`

---

### Phase 4: Playwright Visual Validation

**Goal**: Validate end-to-end behavior in a real browser.

**Key Steps**:
1. Use the dev bootstrap (`npm run dev`) to load the editor
2. Create/load a document with a mermaid diagram
3. Navigate into the edit area
4. Test UP on first line exits above
5. Test DOWN on last line exits below
6. Test Enter exits below
7. Verify cursor is visible and in the expected position

**Dependencies**: Phases 1-3

**Verification**: Visual inspection + Playwright screenshots

---

### Phase 5: Update Documentation

**Goal**: Update CLAUDE.md user interaction table and keyboard shortcut documentation.

**File**: `src/internal/plugins/mermaid/CLAUDE.md`

**Key Steps**:
1. Add new rows to the "User Interaction" table:
   - Code mode + ArrowUp on first line -> Save and exit, cursor above
   - Code mode + ArrowDown on last line -> Save and exit, cursor below
2. Update the Enter row to note cursor is positioned below

**Dependencies**: Phase 2

## 4. Technical Considerations

### Textarea Boundary Detection Logic

```
isOnFirstLine:  textarea.value.lastIndexOf('\n', selectionStart - 1) === -1
isOnLastLine:   textarea.value.indexOf('\n', selectionStart) === -1
```

Edge case: empty textarea (`value === ""`). Both `lastIndexOf('\n', -1)` returns `-1` and `indexOf('\n', 0)` returns `-1`, so both return `true`. This is correct -- pressing Up or Down in an empty textarea should exit.

Edge case: cursor at end of a line that ends with `\n`. For `isOnLastLine`, `indexOf('\n', selectionStart)` where `selectionStart` points to the `\n` character returns that index (not -1). So if the cursor is at the end of a non-last line (right before a `\n`), it correctly returns `false`. The cursor must be past all newline characters.

### ProseMirror Cursor Safety

`Selection.near($pos, bias)` finds the nearest valid cursor position. This handles edge cases like:
- Mermaid is the first node (no paragraph above): `Selection.near` with bias -1 will find the closest valid position
- Mermaid is the last node (no paragraph below): `Selection.near` with bias 1 will find the closest valid position

### getPos() Safety

`getPos()` from `useNodeViewContext` can return `undefined` if the node has been removed from the document. Always guard:
```typescript
const pos = getPos();
if (pos === undefined) return;
```

### No Interference with Existing Key Handlers

The updated `handleKeyDown` must process keys in this order:
1. **Escape** -> save (no cursor move) -- unchanged
2. **Ctrl+Enter / Cmd+Enter** -> insert newline -- unchanged
3. **Enter (no shift)** -> save + exit below -- CHANGED (adds cursor positioning)
4. **ArrowUp on first line (no modifiers)** -> save + exit above -- NEW
5. **ArrowDown on last line (no modifiers)** -> save + exit below -- NEW

Keys NOT matched fall through to default textarea behavior.

### Modifier Key Filtering for Arrow Keys

ArrowUp/ArrowDown with Shift should NOT trigger exit -- Shift+Arrow is for text selection within the textarea. Check `!e.shiftKey && !e.ctrlKey && !e.metaKey && !e.altKey` before processing arrow exit.

## 5. Testing Strategy

### Unit Tests (Phase 3)
- **Boundary detection** (`isOnFirstLine`, `isOnLastLine`): Pure functions, easy to test with string inputs
- **Key handler decision logic**: Extract the "should exit" decision as a testable function pattern (consistent with existing test style)

### Integration / Playwright Tests (Phase 4)
- **Full keyboard flow**: Navigate into edit area, press keys, verify cursor lands correctly
- **Regression**: Ensure Escape, Shift+Enter, Ctrl+Enter still work as before

### Edge Cases to Test
- Empty textarea (no content)
- Single-line textarea (ArrowUp and ArrowDown both exit)
- Mermaid as first block (no paragraph above) -- ArrowUp should still work (Selection.near handles it)
- Mermaid as last block (no paragraph below) -- ArrowDown/Enter should still work

## 6. Acceptance Criteria for Automated Tests

### AC-1: ArrowUp on first line exits above
**GIVEN** the textarea is in code mode with multi-line content
**AND** the cursor is on the first line
**WHEN** ArrowUp is pressed (no modifiers)
**THEN** the edit area closes, code is saved, and ProseMirror cursor is above the mermaid node

### AC-2: ArrowUp NOT on first line does nothing
**GIVEN** the textarea is in code mode with multi-line content
**AND** the cursor is NOT on the first line
**WHEN** ArrowUp is pressed (no modifiers)
**THEN** the textarea handles the arrow key normally (moves cursor up within textarea)

### AC-3: ArrowDown on last line exits below
**GIVEN** the textarea is in code mode with multi-line content
**AND** the cursor is on the last line
**WHEN** ArrowDown is pressed (no modifiers)
**THEN** the edit area closes, code is saved, and ProseMirror cursor is below the mermaid node

### AC-4: ArrowDown NOT on last line does nothing
**GIVEN** the textarea is in code mode with multi-line content
**AND** the cursor is NOT on the last line
**WHEN** ArrowDown is pressed (no modifiers)
**THEN** the textarea handles the arrow key normally (moves cursor down within textarea)

### AC-5: Enter exits below
**GIVEN** the textarea is in code mode
**WHEN** Enter is pressed (no modifiers, no shift)
**THEN** the edit area closes, code is saved, and ProseMirror cursor is below the mermaid node

### AC-6: Arrow keys with modifiers do NOT exit
**GIVEN** the textarea is in code mode
**WHEN** ArrowUp or ArrowDown is pressed WITH Shift (or Ctrl, Meta, Alt)
**THEN** the key event is handled by the textarea normally (text selection or other default behavior)

### AC-7: Existing shortcuts are preserved
- Escape saves and closes (no cursor repositioning)
- Shift+Enter inserts newline (browser default)
- Ctrl+Enter / Cmd+Enter inserts newline (manual)

### AC-8: Empty textarea edge case
**GIVEN** the textarea is in code mode with empty content
**WHEN** ArrowUp is pressed
**THEN** exits above (both isOnFirstLine and isOnLastLine are true for empty content)

### AC-9: Single-line content
**GIVEN** the textarea has single-line content (no newlines)
**WHEN** ArrowUp is pressed THEN exits above
**WHEN** ArrowDown is pressed THEN exits below

## 7. Open Questions / Decisions Needed

None -- the task description is clear and all necessary context is available. The implementation is straightforward.

## Files to Modify

| File | Change |
|------|--------|
| `src/internal/plugins/mermaid/MermaidDiagramView.tsx` | Add boundary detection, exit navigation, cursor positioning |
| `src/internal/plugins/mermaid/MermaidDiagramView.test.tsx` | Add unit tests for boundary detection and exit key handler logic |
| `src/internal/plugins/mermaid/CLAUDE.md` | Update user interaction table |
