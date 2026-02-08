# Plan Review - Private Notes (Second Review)

## Verification of Previous Issues

### 1. Keymap Priority (VERIFIED - RESOLVED)

**Claim:** PLANNER proposes using `props.handleKeyDown` which runs BEFORE all keymaps.

**Verification:**
- Read `prosemirror-view/src/input.ts` line 131: `view.someProp("handleKeyDown", f => f(view, event)) || captureKeyDown(view, event)`
- This confirms `handleKeyDown` runs first, then `captureKeyDown` (which includes keymaps)
- The approach is sound and follows standard ProseMirror patterns

**Status:** RESOLVED

### 2. Arrow Key Boundary Detection (VERIFIED - RESOLVED)

**Claim:** User confirmed Option A. PLANNER uses `$from.parentOffset` comparison.

**Verification:**
- `$from.parentOffset` gives position within parent node (cell paragraph)
- `$from.parent.content.size` gives total content size
- This is the correct ProseMirror idiom for boundary detection
- Edge case: Multi-paragraph cells created by Ctrl+Enter - the `parentOffset` approach checks within the CURRENT paragraph, not the entire cell

**Concern:** The boundary detection works for single-paragraph cells but may behave unexpectedly with multi-line cells (created by Ctrl+Enter/hardbreak):
- If cell has "Hello\nWorld" and cursor is at end of "Hello", `parentOffset === content.size` would be TRUE
- User could arrow-down expecting to go to "World" but instead goes to next cell

**Resolution needed:** This is acceptable behavior if documented. The plan states "At end of cell content" but doesn't clarify multi-line edge case. Minor documentation suggestion only.

**Status:** RESOLVED (with minor documentation note)

### 3. hard_break Validation (CRITICAL ISSUE DISCOVERED)

**Claim:** PLANNER states "hardbreak IS valid in table cells" based on group: inline.

**Verification:**
Read `/node_modules/@milkdown/preset-commonmark/src/plugin/hardbreak-filter-plugin.ts`:
```typescript
export const hardbreakFilterNodes = $ctx(
  ['table', 'code_block'],  // <-- TABLE IS IN THE FILTER LIST
  'hardbreakFilterNodes'
)
```

The `hardbreakFilterPlugin` BLOCKS hardbreak insertion inside tables:
```typescript
filterTransaction: (tr, state) => {
  const isInsertHr = tr.getMeta('hardbreak')
  if (isInsertHr && step) {
    // ... traverses up the node tree
    while (curDepth > 0) {
      if (notIn.includes($from.node(curDepth).type.name)) canApply = false
      // ...
    }
    return canApply  // returns FALSE if inside table!
  }
}
```

**Impact:** The plan's Phase 2 (Ctrl+Enter to insert hardbreak in cells) will NOT work with default Milkdown configuration. The `hardbreakFilterPlugin` will reject the transaction.

**Solution options:**
1. Override `hardbreakFilterNodes` context to remove 'table' from the list
2. Manually insert the hardbreak node without setting the 'hardbreak' meta (bypassing the filter)
3. Create a custom "cell line break" node

Option 2 is simplest:
```typescript
function insertHardbreak(view: EditorView): boolean {
  const state = view.state;
  const hardbreakType = state.schema.nodes.hardbreak;
  if (!hardbreakType) return false;
  // Don't set 'hardbreak' meta - bypass the filter
  const tr = state.tr.replaceSelectionWith(hardbreakType.create());
  view.dispatch(tr.scrollIntoView());
  return true;
}
```

**Status:** BLOCKER - needs fix in plan

### 4. Simplification (VERIFIED - ACCEPTABLE)

**Claim:** PLANNER reduced abstraction, using `nextCell` directly.

**Verification:**
- Removed separate `cellNavigation.ts` module - good
- Combined handlers - good
- 3 files instead of 4 - acceptable
- Direct use of prosemirror-tables utilities - follows KISS

**Testability concern:** Without pure functions, tests require full ProseMirror editor state setup. However:
- The plan explicitly states "Test with real ProseMirror editor state (not mocks)"
- This is appropriate for integration-style tests of UI behavior
- The functions are small enough that integration tests provide adequate coverage

**Status:** RESOLVED

## New Issues Discovered

### 5. Shift-Enter Conflict with hardbreakKeymap

**Discovery:** Read `/node_modules/@milkdown/preset-commonmark/src/node/hardbreak.ts`:
```typescript
export const hardbreakKeymap = $useKeymap('hardbreakKeymap', {
  InsertHardbreak: {
    shortcuts: 'Shift-Enter',  // <-- CONFLICT!
    command: (ctx) => { ... }
  },
})
```

The plan binds `Shift-Enter` to "move up to cell above", but commonmark's `hardbreakKeymap` already binds `Shift-Enter` to insert hardbreak.

**Analysis:**
- If `handleKeyDown` intercepts first (it does), the plan's Shift-Enter handler will fire BEFORE the hardbreak keymap
- This is actually CORRECT behavior - we WANT Shift-Enter to navigate, not insert hardbreak in tables
- But it means Shift-Enter WON'T insert hardbreak in tables (which is intentional per requirements)

**Status:** NOT A BLOCKER - intended behavior

### 6. Selection State Not Fully Addressed

The plan mentions "Selection is collapsed, then navigation happens" but doesn't show the code for this.

**Verification:** ProseMirror's default behavior when setting a new `TextSelection` is to collapse any existing selection. The plan's approach of `TextSelection.create(state.doc, pos)` implicitly handles this.

**Status:** RESOLVED (implicit handling is correct)

## Summary

| Issue | Status | Action Required |
|-------|--------|-----------------|
| Keymap Priority | RESOLVED | None |
| Arrow Key Boundary | RESOLVED | Minor doc note |
| hard_break Validation | BLOCKER | Fix Ctrl+Enter implementation |
| Simplification | RESOLVED | None |
| Shift-Enter Conflict | NOT BLOCKER | Intended behavior |
| Selection State | RESOLVED | None |

## Recommendation

**NEEDS MINOR REVISION** - One blocker must be fixed:

The Ctrl+Enter implementation needs to bypass the `hardbreakFilterPlugin`. The fix is simple:
```typescript
// Instead of using insertHardbreakCommand (which sets 'hardbreak' meta)
function insertHardbreak(view: EditorView): boolean {
  const state = view.state;
  const hardbreakType = state.schema.nodes.hardbreak;
  if (!hardbreakType) return false;
  // Direct insertion without 'hardbreak' meta - bypasses filter
  const tr = state.tr.replaceSelectionWith(hardbreakType.create()).scrollIntoView();
  view.dispatch(tr);
  return true;
}
```

This is a one-line conceptual change (omit the `.setMeta('hardbreak', true)` call).
