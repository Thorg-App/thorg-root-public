# Mermaid Diagram Keyboard Navigation

## Summary

Implemented keyboard navigation into mermaid diagram edit areas. When the cursor is at the
boundary of a block adjacent to a mermaid diagram and the user presses ArrowDown/ArrowUp,
the mermaid edit area opens and the cursor is placed in the textarea.

## What Was Done

- **ArrowDown at end of block above mermaid**: Opens edit area with cursor at END of textarea
- **ArrowUp at start of block below mermaid**: Opens edit area with cursor at START of textarea
- Only triggers for plain arrow keys (no modifiers like Shift, Ctrl, etc.)
- Only triggers at the visual boundary of the text block (last line for down, first line for up)
- Does not break existing keyboard handling (table navigation, textarea internal navigation)

## Architecture

Communication between ProseMirror plugin and React NodeView uses a **custom DOM event**
(`mermaid-enter-edit`). This provides clean, decoupled bridging:

```
ProseMirror Plugin (keyboard handler)
    |
    | checks endOfTextblock boundary + adjacent mermaid node
    | dispatches CustomEvent on mermaid DOM element
    v
React NodeView (MermaidDiagramView)
    |
    | listens for event, enters code mode
    v
Textarea (focused, cursor positioned)
```

## Files Modified

| File | Change |
|------|--------|
| `src/internal/plugins/mermaid/mermaidNavigationPlugin.ts` | ProseMirror plugin for arrow key navigation |
| `src/internal/plugins/mermaid/MermaidDiagramView.tsx` | Added custom event listener and cursor placement logic |
| `src/internal/plugins/mermaid/index.ts` | Export new plugin, updated JSDoc |
| `src/external/ThorgMarkdownEditor.tsx` | Wire plugin into editor chain |
| `src/internal/plugins/mermaid/mermaidNavigationPlugin.test.ts` | 7 unit tests |
| `src/test/usecase/mermaid-navigation.test.tsx` | 4 integration tests |
| `src/internal/plugins/mermaid/CLAUDE.md` | Updated with navigation docs |

## Tests

- **653 tests pass** (41 test files), including 11 new tests
- TypeScript type check passes cleanly

## Review Iteration

All MUST FIX and SHOULD FIX issues from code review were addressed:

1. **Boundary check**: Added `view.endOfTextblock()` so navigation only triggers from last/first visual line
2. **DRY refactor**: Unified duplicated block-finding logic into `findBlockContext()` + `findAdjacentMermaidNode()`
3. **preventDefault ordering**: Now only called after confirming dispatch succeeded
4. **Unrelated changes**: Verified false positive - no OutFactory changes in diff
5. **Test DRY**: Extracted shared setup into `beforeEach` + helper functions
6. **Constant import**: Replaced hardcoded event string with `MERMAID_ENTER_EDIT_EVENT`
7. **CLAUDE.md**: Updated Quick Reference, User Interaction, Test Files tables + added Key Decision
8. **index.ts JSDoc**: Added mermaidNavigationPlugin to components list

## Design Decisions

1. **Custom DOM events** over node attributes or shared context - cleaner separation of concerns
2. **Cursor at END for ArrowDown, START for ArrowUp** - matches natural navigation direction
3. **endOfTextblock boundary check** - only intercepts at visual boundary, matches natural editor behavior
4. **Plugin pattern follows tableNavigationPlugin** - consistent with existing codebase patterns
5. **cursorPlacementRef resets to 'end' after use** - so toggle button/double-click still default to end
