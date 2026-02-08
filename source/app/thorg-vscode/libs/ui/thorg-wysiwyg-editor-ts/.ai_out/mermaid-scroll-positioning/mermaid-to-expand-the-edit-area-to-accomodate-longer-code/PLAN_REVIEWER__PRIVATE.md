# Plan Reviewer Private Notes

## Session Info
- Date: 2026-01-28
- Branch: mermaid-to-expand-the-edit-area-to-accomodate-longer-code
- Task: Review smart scroll positioning plan for mermaid exit

## Files Examined

### Plan Document
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/.ai_out/mermaid-scroll-positioning/mermaid-to-expand-the-edit-area-to-accomodate-longer-code/PLANNER__PUBLIC.md`

### Source Files
- `src/internal/plugins/mermaid/MermaidDiagramView.tsx` - Main component, contains exit logic
- `src/internal/plugins/mermaid/` directory - Full mermaid plugin structure

### Test Files
- `e2e/mermaid-interactions.spec.ts` - Existing E2E tests for mermaid
- `e2e/helpers/editor-helpers.ts` - Test utilities (referenced)

### Documentation
- `src/internal/plugins/mermaid/CLAUDE.md` - Detailed mermaid implementation notes

## Key Observations

### Current Exit Flow (from MermaidDiagramView.tsx)

```
saveAndExitToDirection(direction)
  -> isExitingRef.current = true  // prevent double-save
  -> saveCode()                   // setAttrs, setViewMode, performRender
  -> moveProseMirrorCursor(direction)
       -> Selection.near()
       -> view.dispatch(tr.setSelection().scrollIntoView())
       -> view.focus()
```

The `scrollIntoView()` is called BEFORE `view.focus()`. The plan's suggestion to call smart scroll after focus is correct.

### Exit Methods Covered

| Exit Method | Code Path | Should Trigger Smart Scroll? |
|-------------|-----------|------------------------------|
| Enter (no mod) | `handleKeyDown` -> `saveAndExitToDirection('below')` | YES |
| ArrowDown on last line | `handleKeyDown` -> `saveAndExitToDirection('below')` | YES |
| ArrowUp on first line | `handleKeyDown` -> `saveAndExitToDirection('above')` | YES |
| Escape | `handleKeyDown` -> `saveCode()` (no cursor move) | NO (stays in place) |
| Toggle button | `handleToggle` -> `saveCode()` | NO |
| Blur (click outside) | `handleBlur` -> `saveCode()` | NO (user chose focus elsewhere) |

This confirms the plan's recommendation: only `saveAndExitToDirection` should trigger smart scroll.

### E2E Test Pattern

Existing tests use:
- `waitForMermaidDiagram(page)` - Gets first mermaid diagram
- `enterMermaidEditMode(mermaidDiagram, 'toggle')` - Returns textarea
- `waitForMermaidInDiagramMode/CodeMode(mermaidDiagram)` - State assertions
- `expectEditorFocused(page)` - Verifies ProseMirror has focus

For scroll tests, will need to add helpers like:
- `getMermaidDiagramPosition(mermaidDiagram)` - Returns bounding rect
- `getViewportScrollPosition(page)` - Returns scrollY
- Possibly `getEditorCursorPosition(page)` - Returns cursor coords

### Algorithm Complexity Assessment

The tall-diagram logic in the plan adds complexity:
1. Calculate diagram visibility ratio
2. If > 50%, use different target cursor position
3. Check if diagram top would be above viewport
4. Compromise to show diagram top

For initial implementation, this is over-engineered. Simple centering (cursor at 50% viewport) handles 80% of cases. Users with tall diagrams can scroll manually.

### Potential Race Condition

With `behavior: 'smooth'`, scroll animation is ~300-500ms. If user types during animation:
1. ProseMirror receives keystroke
2. Document changes
3. Layout reflows
4. Scroll animation target may become invalid

Consider instant scroll initially, add smooth later if UX testing shows benefit.

## Recommendation Summary

**APPROVED WITH MINOR REVISIONS** because:
1. Core approach is sound (post-scroll adjustment)
2. Implementation location is correct (`saveAndExitToDirection`)
3. Testing strategy is appropriate

**Required changes:**
1. Dead-zone tolerance (avoid micro-adjustments)
2. Robust scroll container detection
3. Explicit blur handling documentation

**Suggested simplifications:**
1. Start simple (center cursor only)
2. Skip unit tests for trivial calculation
3. Consider instant scroll initially
