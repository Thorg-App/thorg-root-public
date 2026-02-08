# PLANNER Private Notes - Mermaid Scroll Positioning

## Session State
- Second iteration - incorporated reviewer feedback
- Plan APPROVED WITH MINOR REVISIONS by reviewer

## Revision Summary (This Session)

### Feedback Incorporated

| Feedback | Decision | Changes Made |
|----------|----------|--------------|
| Add dead-zone tolerance (35%-65%) | ACCEPTED | Added `DEAD_ZONE_MIN/MAX` constants and check in algorithm |
| Document blur behavior explicitly | ACCEPTED | Added Section 8 "Important Behaviors" with exit method table |
| Robust scroll container detection | ACCEPTED | Added `findScrollableAncestor()` that walks DOM tree |
| PARETO simplification | ACCEPTED | Removed tall-diagram logic; simple "center cursor" only |
| Skip unit tests | ACCEPTED | Removed unit test phase; E2E tests only |

### Reviewer Questions Addressed

1. **Smooth scroll delay**: Changed from `smooth` to `instant` to avoid race conditions with typing
2. **Exit via Enter**: Removed incorrect mention of Enter newline insertion (Enter exits without newline)
3. **Multiple diagrams**: Not addressed in plan (not a concern - scroll is cursor-relative)

### What Changed in PUBLIC.md

1. **Section 2 (Architecture)**: Updated flow diagram to show dead-zone check branch
2. **Section 3 (Phases)**: Simplified from 4 phases to 4 phases (removed unit test emphasis)
3. **Section 4 (Algorithm)**: Completely rewritten with simpler algorithm + dead zone
4. **Section 5 (Technical)**: Added `findScrollableAncestor()` code; changed to instant scroll
5. **Section 6 (Testing)**: Explicitly states SKIP unit tests; updated E2E table
6. **Section 8 (NEW)**: Added explicit documentation of blur behavior
7. **Section 9 (Decisions)**: Added decisions table with rationale
8. **Section 10 (Rationale)**: Added explanations for dead zone and instant scroll

## Key Code Locations (Unchanged)

### MermaidDiagramView.tsx (src/internal/plugins/mermaid/)
- Lines 288-301: `moveProseMirrorCursor()` - the function to modify
- Lines 362-366: `saveAndExitToDirection()` - calls moveProseMirrorCursor
- Lines 381-411: `handleKeyDown()` - handles ArrowDown/ArrowUp exit triggers
- Line 143: `containerRef` - reference to diagram DOM element
- Line 128: `view` - ProseMirror EditorView

### Exit Flow (Unchanged)
```
handleKeyDown (ArrowDown on last line)
  -> saveAndExitToDirection('below')
    -> isExitingRef.current = true
    -> saveCode()
    -> moveProseMirrorCursor('below')
      -> Calculate targetPos (pos + node.nodeSize)
      -> Selection.near($target, bias=1)
      -> view.dispatch(tr.setSelection(selection).scrollIntoView())
      -> view.focus()
      -> [NEW] requestAnimationFrame -> smartScrollAfterExit(view)
```

## Design Decisions (Updated)

1. **Simple "center cursor" algorithm** (PARETO)
   - Rationale: 80% of value with 20% of complexity
   - Tall-diagram logic deferred until user feedback indicates need

2. **Dead zone (35%-65%)**
   - Rationale: Prevents jarring micro-adjustments when cursor is already reasonable

3. **Instant scroll (not smooth)**
   - Rationale: Avoids race condition with typing during animation

4. **Auto-detect scroll container**
   - Rationale: More robust across embedding contexts (VSCode, dev bootstrap, etc.)

5. **Skip unit tests**
   - Rationale: Algorithm is trivial; E2E tests verify actual behavior

## Implementation Order (Updated)

1. Phase 1: Create `mermaidScrollUtils.ts` with utility functions
2. Phase 2: Implement `smartScrollAfterExit()`
3. Phase 3: Integrate into `moveProseMirrorCursor()`
4. Phase 4: Add E2E tests

## Notes for Implementor

- The `containerRef` in MermaidDiagramView is a React ref to the outer div
- The exit direction is determined by `shouldExitOnArrowKey()` helper (lines 96-115)
- Blur handling is separate (lines 418-430) - does NOT trigger smart scroll
- `isExitingRef.current` flag prevents double-saving on blur after keyboard exit

## Test Data for E2E Verification

Small diagram (cursor will likely be in dead zone):
```
graph TD
  A --> B
```

Tall diagram (for testing cursor below dead zone):
```
graph TD
  A --> B
  B --> C
  C --> D
  D --> E
  E --> F
  F --> G
  G --> H
  H --> I
  I --> J
  J --> K
  K --> L
  L --> M
  M --> N
  N --> O
  O --> P
```

## Outstanding Considerations

None - plan is ready for implementation.

## Review History

| Date | Reviewer Status | Key Changes |
|------|-----------------|-------------|
| Initial | N/A | First draft with tall-diagram logic |
| Iteration 2 | APPROVED WITH MINOR REVISIONS | Simplified algorithm, added dead zone, instant scroll, skip unit tests |
