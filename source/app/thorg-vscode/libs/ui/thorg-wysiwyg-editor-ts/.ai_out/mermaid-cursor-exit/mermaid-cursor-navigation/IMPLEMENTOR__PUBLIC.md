# Implementation: Keyboard Navigation to EXIT the Mermaid Diagram Edit Area

## Summary

Implemented keyboard shortcuts to exit the mermaid code textarea and return the ProseMirror cursor to a predictable position in the document.

## Changes Made

### `src/internal/plugins/mermaid/MermaidDiagramView.tsx`

1. **Added `Selection` import** from `@milkdown/prose/state` for ProseMirror cursor positioning.

2. **Added exported pure functions** for testability (per review S-3):
   - `isOnFirstLine(value: string, selectionStart: number)` -- checks if cursor is on the first line
   - `isOnLastLine(value: string, selectionStart: number)` -- checks if cursor is on the last line
   - `shouldExitOnArrowKey(key, modifiers, value, selectionStart)` -- determines exit direction based on arrow key + boundary + modifiers

3. **Destructured `view` and `getPos`** from `useNodeViewContext()` for ProseMirror access.

4. **Added `isExitingRef`** (per review MC-2) -- prevents double-save when `view.focus()` triggers `handleBlur` during exit navigation.

5. **Added `moveProseMirrorCursor(direction)`** (per review MC-1) -- standalone function that ONLY handles cursor positioning + focus. Uses `Selection.near()` with bias for safe cursor placement.

6. **Added `saveAndExitToDirection(direction)`** -- sets `isExitingRef`, calls `saveCode()` (reusing existing save logic per MC-1), then calls `moveProseMirrorCursor()`.

7. **Updated `handleKeyDown`** with three new exit paths:
   - `ArrowUp` on first line (no modifiers) -> exit above
   - `ArrowDown` on last line (no modifiers) -> exit below
   - `Enter` (no modifiers) -> exit below (behavior change: now positions cursor)

8. **Updated `handleBlur`** to check `isExitingRef` and skip save when true.

### `src/internal/plugins/mermaid/MermaidDiagramView.test.tsx`

Added 34 new tests in 4 new test sections:
- `isOnFirstLine` -- boundary detection for first line (8 tests)
- `isOnLastLine` -- boundary detection for last line (9 tests, including trailing newline edge case)
- `shouldExitOnArrowKey` -- exit direction decision logic with modifier filtering (13 tests)
- `Blur Handler with Exit Flag` -- isExiting flag behavior (5 tests)

### `src/internal/plugins/mermaid/CLAUDE.md`

Updated User Interaction table with new keyboard shortcuts and clarified Escape vs Enter behavior.

## Key Decisions

1. **Reused `saveCode()` per MC-1**: No duplication of save logic. `saveAndExitToDirection` composes `saveCode()` + `moveProseMirrorCursor()`.

2. **`isExitingRef` flag per MC-2**: Prevents the blur handler race condition where `view.focus()` causes textarea blur, triggering a second `saveCode()` call.

3. **Pure functions with primitive params per S-3**: `isOnFirstLine` and `isOnLastLine` take `(value, selectionStart)` instead of `HTMLTextAreaElement`, making them trivially testable without DOM mocking.

4. **Extracted `shouldExitOnArrowKey`**: Combined boundary detection + modifier filtering into one testable function, reducing handleKeyDown complexity.

## No Deviations

All review feedback (MC-1, MC-2, S-3) was incorporated. No deviations from the approved plan.

## Test Results

- **All 691 tests pass** across 41 test files
- **TypeScript compilation clean** (no errors)
