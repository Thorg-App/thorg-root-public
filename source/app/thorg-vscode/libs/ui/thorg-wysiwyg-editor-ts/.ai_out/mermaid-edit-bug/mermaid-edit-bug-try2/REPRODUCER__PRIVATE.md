# Reproducer Private State

## Session Info
- Date: 2026-01-24
- Branch: mermaid-edit-bug-try2
- Status: BUG SUCCESSFULLY REPRODUCED

## Reproduction Steps Attempted

### Attempt 1: Using fill() method
- Navigated to http://localhost:5173
- Clicked "Edit code" button on first mermaid diagram
- Used Playwright fill() method to type "X"
- Result: Content was replaced but diagram stayed visible (fill() replaces all content at once)
- This did NOT reproduce the bug because fill() doesn't simulate keystroke-by-keystroke typing

### Attempt 2: Using pressSequentially() (slowly typing)
- Reloaded page
- Clicked "Edit code" button on first mermaid diagram
- Used `slowly: true` option to type "test" character by character
- Result: **BUG REPRODUCED** - The mermaid diagram disappeared and was replaced with plain text "t"

## Key Observations

1. The bug occurs when typing character-by-character (real user input)
2. The keystroke events are being captured by ProseMirror editor instead of staying contained in the textarea
3. This causes:
   - The mermaid node to be deleted from ProseMirror document
   - The typed characters to appear as plain text in the editor
   - The markdown content to become corrupted

## Root Cause Hypothesis

The mermaid diagram's textarea is inside a ProseMirror NodeView, but keyboard events are not being properly stopped from propagating to ProseMirror. When a user types:
1. The keydown/keypress events bubble up to ProseMirror
2. ProseMirror interprets these as editor commands (delete selection, insert text)
3. Since the mermaid node was selected, it gets deleted
4. The typed text is inserted as plain content

## Files to Investigate
- `src/plugins/mermaid/MermaidDiagramView.tsx` - React component with textarea
- `src/plugins/mermaid/mermaidDiagramView.ts` - Milkdown $view registration
- Need to check if `stopPropagation()` or `stopImmediatePropagation()` is needed on keyboard events

## Screenshots
- `01-initial-state.png` - Initial page load with rendered diagrams
- `02-code-edit-mode-active.png` - Code editing mode active with textarea visible
- `03-bug-reproduced-diagram-disappeared.png` - After typing, diagram is gone
