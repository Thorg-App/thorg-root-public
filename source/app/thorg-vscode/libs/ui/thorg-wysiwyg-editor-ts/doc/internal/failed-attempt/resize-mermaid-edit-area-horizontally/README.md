# Failed Attempts: Resize Mermaid Edit Area Horizontally

## Goal
Enable users to resize the mermaid code editor textarea horizontally (and vertically) while preserving `field-sizing: content` vertical auto-expand behavior.

## Requirements
1. Horizontal resize: User can adjust width of textarea
2. Vertical resize: User can adjust height of textarea
3. Preserve vertical auto-expand: `field-sizing: content` must work
4. Width/height reset to defaults on mode change (no persistence)
5. Initial width split: 50/50 between code and diagram

## Core Challenge
CSS `resize` property requires `overflow` to be set (not `visible`). However, `overflow: auto/hidden/scroll` breaks `field-sizing: content` on textareas.

## Attempts Summary

| # | Approach | Commit | Outcome |
|---|----------|--------|---------|
| 1 | CSS `resize: horizontal` on textarea | `ff129a52a` | Failed: broke vertical auto-expand |
| 2 | Custom JavaScript drag handlers | `8214fc3ec` | Rejected: overly complex (~200 lines) |
| 3 | Wrapper div with `resize: both` | `787d8e293` | Failed: did not work in practice |

## Detailed Documentation
- [01-css-resize-horizontal-on-textarea.md](01-css-resize-horizontal-on-textarea.md)
- [02-custom-javascript-drag-handlers.md](02-custom-javascript-drag-handlers.md)
- [03-wrapper-div-with-resize-both.md](03-wrapper-div-with-resize-both.md)

## Git History
All attempts are preserved in git history on branch `allow-expand-mermaid-edit-area-horizontally`. To view any attempt:

```bash
git show ff129a52a  # Attempt 1: CSS resize on textarea
git show 8214fc3ec  # Attempt 2: JS drag handlers
git show 787d8e293  # Attempt 3: Wrapper div
```

## Future Considerations
Potential alternative approaches not yet tried:
1. Use a split-pane library (e.g., react-split-pane)
2. Use CSS Grid with resizable columns
3. Accept that resize and auto-expand may be mutually exclusive features
4. Use JavaScript to dynamically toggle between resize mode and auto-expand mode
