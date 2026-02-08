# PRIVATE Implementation Notes: Mermaid Navigation Plugin

## Design Decision: Custom DOM Events for Plugin-to-NodeView Communication

The key challenge was bridging ProseMirror's document-level plugin system with the React NodeView's
component-level state management. Three approaches were considered:

1. **Node attributes/metadata**: Would cause unnecessary re-renders and complicate the schema.
2. **Shared state via context**: Would create tight coupling between plugin and component.
3. **Custom DOM events** (chosen): Clean, decoupled bridge. Plugin dispatches event on DOM element,
   React component listens on its container ref.

## DOM Element Targeting

`view.nodeDOM(pos)` returns the prosemirror-adapter wrapper div, NOT the React component's root div.
The React component's `containerRef` is on its own inner `.mermaidDiagram` div.

Solution: The plugin uses `querySelector('.mermaidDiagram')` on the wrapper to find the component's
root element before dispatching the event.

## Position Calculation

Initial implementation used `$pos.before(blockDepth - 1)` which is invalid when `blockDepth = 1`
(results in `$pos.before(0)` = "position before doc node", which throws RangeError).

Fix: Use `$pos.start(parentDepth)` instead, which returns the start of the parent's content
(position 0 for doc, which is valid).

## Block Detection Strategy

The plugin finds mermaid nodes by:
1. Walking up from cursor position to find the containing block at depth 1
2. Looking at the next/previous sibling in the parent (doc) node
3. Checking if that sibling's type name is 'mermaidDiagram'

This works for the standard case (doc > block > inline) but may need adjustment for deeply
nested structures (e.g., list items containing mermaid diagrams, which is unlikely in practice).

## Cursor Placement

- ArrowDown -> cursor at END of textarea (user was above, so end feels natural)
- ArrowUp -> cursor at START of textarea (user was below, so start feels natural)

The `cursorPlacementRef` is reset to 'end' after each use so that other entry methods
(toggle button, double-click) default to cursor at end.

## Review Iteration (January 2026)

### Fixes Applied from Review Feedback

**Issue 1 (MUST FIX): Boundary check with endOfTextblock**
- Added `view.endOfTextblock('down')` / `view.endOfTextblock('up')` checks before intercepting
  ArrowDown/ArrowUp. This ensures navigation only triggers from the last/first visual line of a
  block, not from anywhere within it. Matches the tableNavigationPlugin pattern.

**Issue 2 (MUST FIX): DRY - Extracted findBlockContext helper**
- Extracted shared block-context-finding logic into `findBlockContext()` function
- Unified `findMermaidNodeAfterCurrentBlock` and `findMermaidNodeBeforeCurrentBlock` into
  `findAdjacentMermaidNode($pos, direction)` with a `SiblingDirection` type alias

**Issue 3 (MUST FIX): preventDefault after dispatch check**
- Reordered: `dispatchEnterEditEvent()` is now called FIRST, and only if it returns `true`
  do we call `event.preventDefault()` and return `true`. No more dead keys.

**Issue 4 (REJECTED): False positive**
- Reviewer claimed OutFactory changes were bundled. Git diff shows only mermaidNavigationPlugin
  import and `.use()` additions in ThorgMarkdownEditor.tsx. No unrelated changes present.

**Issue 5 (SHOULD FIX): DRY integration test setup**
- Extracted `waitForEditorAndMermaidDiagram()` helper and `dispatchEnterEditEvent()` helper
- Used `beforeEach` with shared `mermaidElement` variable

**Issue 6 (SHOULD FIX): Constant import in integration tests**
- Replaced hardcoded `'mermaid-enter-edit'` string with imported `MERMAID_ENTER_EDIT_EVENT`

**Issue 7 (SHOULD FIX): Updated mermaid CLAUDE.md**
- Added `mermaidNavigationPlugin.ts` to Quick Reference table
- Added ArrowDown/ArrowUp rows to User Interaction table
- Added test file to Test Files table
- Added Key Decision #5 about custom DOM events communication

**Issue 8 (SHOULD FIX): Updated index.ts JSDoc**
- Added `mermaidNavigationPlugin` to Components list in module JSDoc

## Files Modified

- `src/internal/plugins/mermaid/mermaidNavigationPlugin.ts` - ProseMirror plugin (refactored)
- `src/internal/plugins/mermaid/MermaidDiagramView.tsx` - Added event listener, cursor placement
- `src/internal/plugins/mermaid/index.ts` - Export new plugin, updated JSDoc
- `src/external/ThorgMarkdownEditor.tsx` - Wire up plugin in editor chain
- `src/internal/plugins/mermaid/mermaidNavigationPlugin.test.ts` - Unit tests
- `src/test/usecase/mermaid-navigation.test.tsx` - Integration tests (refactored for DRY)
- `src/internal/plugins/mermaid/CLAUDE.md` - Updated documentation
