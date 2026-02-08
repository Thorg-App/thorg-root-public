# Implementation Plan: Table Rounded Corners

## Goal
Add rounded corners to tables to make boundaries clearer, similar to Bear app design.

## Steps
1. [x] Read current CSS files to understand existing styling
2. [ ] Add CSS variable for table border-radius in `editor-variables.css`
3. [ ] Apply border-radius to table with overflow:hidden in `editorContent.css`
4. [ ] Handle corner cells individually (top-left/right header, bottom-left/right body cells)
5. [ ] Run E2E tests to verify visual appearance
6. [ ] Update IMPLEMENTOR__PUBLIC.md with results

## Technical Approach
- Add `--thorg-table-border-radius: 8px` variable
- Apply `border-radius` and `overflow: hidden` to table
- Style corner cells:
  - `th:first-child` -> border-top-left-radius
  - `th:last-child` -> border-top-right-radius
  - `tr:last-child td:first-child` -> border-bottom-left-radius
  - `tr:last-child td:last-child` -> border-bottom-right-radius

## Files to Modify
- `src/internal/styling/editor-variables.css` - Add variable
- `src/internal/styling/editorContent.css` - Apply rounded corners
