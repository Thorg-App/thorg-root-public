# Double-Click to Edit Mermaid Diagrams

## Summary

Added the ability to enter edit mode by double-clicking on a rendered mermaid diagram. This provides a more intuitive interaction pattern alongside the existing toggle button.

## Changes Made

### `src/plugins/mermaid/MermaidDiagramView.tsx`

1. **Added `MouseEvent` import** - Required for typing the double-click event handler
2. **Extracted `enterEditMode` function** - Refactored the toggle handler to share logic with double-click:
   - Sets `editableCode` from the current node's code
   - Sets `viewMode` to `'code'`
3. **Added `handleDiagramDoubleClick` handler** - Calls `enterEditMode()` on double-click
4. **Added `onDoubleClick` prop** to `mermaidDiagramContent` div - Triggers edit mode when user double-clicks the diagram

### `src/plugins/mermaid/MermaidDiagramView.test.tsx`

Added new test section "Double-Click Handler" with tests for:
- Double-click in diagram mode enters code mode
- Double-click behavior matches toggle button behavior
- `enterEditMode` function correctly initializes editable code
- `enterEditMode` function correctly sets view mode to code

### `plan/mermaid/mermaid-high-level.md`

Updated the User Interaction table to document the new double-click behavior.

## User Interaction (Updated)

| Mode | Action | Result |
|------|--------|--------|
| Diagram | Click toggle button | Enter code mode |
| Diagram | **Double-click on diagram** | Enter code mode |
| Code | Click toggle button | Save and return to diagram |
| Code | Blur (click outside) | Save and return to diagram |
| Code | Escape | Save and return to diagram |
| Code | Enter (without Shift) | Save and return to diagram |
| Code | Shift+Enter | Insert newline |

## Test Results

All 46 tests pass, including 4 new tests for double-click functionality.
