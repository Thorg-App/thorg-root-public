# Plan Review (Second Review)

## Executive Summary

The revised plan addresses most critical issues from the first review. The `handleKeyDown` approach for keymap priority is sound and verified against ProseMirror source. However, I discovered that Milkdown's `hardbreakFilterPlugin` **blocks hardbreak insertion inside tables by default**. The Phase 2 Ctrl+Enter implementation will silently fail without a minor fix. With this one correction, the plan is ready for implementation.

## Critical Issues (BLOCKERS)

### 1. hardbreak Filter Blocks Table Cell Line Breaks

**Issue:** The plan's `insertHardbreak` function will not work because Milkdown's `hardbreakFilterPlugin` explicitly blocks hardbreak nodes inside tables.

**Evidence from `/node_modules/@milkdown/preset-commonmark/src/plugin/hardbreak-filter-plugin.ts`:**
```typescript
export const hardbreakFilterNodes = $ctx(
  ['table', 'code_block'],  // Table is in the block list!
  'hardbreakFilterNodes'
)

// The plugin checks for 'hardbreak' meta and rejects if inside table
filterTransaction: (tr, state) => {
  const isInsertHr = tr.getMeta('hardbreak')
  // ... rejects if ancestor is 'table'
}
```

**Impact:** Ctrl+Enter will do nothing in table cells - the transaction will be filtered out.

**Recommendation:** Bypass the filter by NOT setting the `'hardbreak'` meta:

```typescript
function insertHardbreak(view: EditorView): boolean {
  const state = view.state;
  const hardbreakType = state.schema.nodes.hardbreak;
  if (!hardbreakType) return false;

  // Direct insertion WITHOUT 'hardbreak' meta - bypasses filter
  const tr = state.tr.replaceSelectionWith(hardbreakType.create()).scrollIntoView();
  view.dispatch(tr);
  return true;
}
```

This is a simple fix - omit the `.setMeta('hardbreak', true)` that the standard command uses.

## Major Concerns

None remaining after the blocker fix.

## Minor Suggestions

### 1. Arrow Key Boundary Edge Case Documentation

The boundary detection uses `$from.parentOffset === $from.parent.content.size`. In cells with hardbreaks (multi-line content created by Ctrl+Enter), this checks position within the CURRENT paragraph, not the entire cell.

**Behavior:** If cursor is at end of "Hello" in a cell containing "Hello\n(hardbreak)World", ArrowDown will navigate to cell below, not to "World".

**Suggestion:** Document this as intentional LibreOffice-style behavior, or adjust detection to check if cursor is at end of LAST paragraph in cell.

### 2. Add Comment Explaining Meta Bypass

When implementing `insertHardbreak`, add a comment explaining why `'hardbreak'` meta is omitted:
```typescript
// Note: Do NOT set tr.setMeta('hardbreak', true) - this would trigger
// hardbreakFilterPlugin which blocks hardbreaks inside tables.
// Direct insertion bypasses the filter intentionally.
```

## Simplification Opportunities (PARETO)

None identified - the plan already applies KISS effectively.

## Strengths

1. **Correct ProseMirror pattern**: `handleKeyDown` is the idiomatic way to intercept keys before keymaps
2. **Verified API usage**: `nextCell`, `selectionCell`, `findTable` are public prosemirror-tables APIs
3. **Clear phase breakdown**: Incremental implementation with verification at each step
4. **Appropriate test strategy**: Integration tests with real editor state, not brittle mocks
5. **Follows project conventions**: Uses `$prose` pattern, collocated test files

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Required change before implementation:**
- Update Phase 2 `insertHardbreak` to NOT set `'hardbreak'` meta (bypasses filter)

**Optional improvements:**
- Add comment explaining the meta bypass
- Document multi-line cell arrow key behavior

---

## Verification Summary

| Previous Issue | Status | Notes |
|---------------|--------|-------|
| Keymap Priority | RESOLVED | `handleKeyDown` runs before keymaps - verified in prosemirror-view source |
| Arrow Key Boundary | RESOLVED | `parentOffset` approach is correct ProseMirror idiom |
| hard_break Validation | BLOCKER FOUND | Plan claims it works but `hardbreakFilterPlugin` blocks it |
| Simplification | RESOLVED | Using `nextCell` directly is appropriate |

| New Discovery | Status |
|--------------|--------|
| Shift-Enter conflicts with hardbreakKeymap | NOT A BLOCKER - `handleKeyDown` intercepts first, which is intended |
