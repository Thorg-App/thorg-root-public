# Mermaid Edit Bug - Reproduction Report

## REPRODUCTION SUCCESSFUL

The bug has been successfully reproduced using Playwright automation.

## Bug Summary

When a user clicks to edit a mermaid diagram's code and types in the textarea, the entire mermaid diagram disappears and is replaced with plain text characters.

## Exact Steps to Reproduce

1. Start the dev server: `npm run dev`
2. Navigate to http://localhost:5173
3. Observe the rendered mermaid diagrams in the WYSIWYG editor (right panel)
4. Click the pencil icon (Edit code button) on any mermaid diagram
5. The code editing mode activates showing a textarea with the mermaid code
6. **Type any character in the textarea** (e.g., type "t")
7. **BUG**: The entire mermaid diagram disappears and is replaced with the typed character as plain text

## Expected Behavior

- Typing in the mermaid code textarea should modify the code content
- The diagram preview should update (or show an error if syntax is invalid)
- The mermaid diagram node should remain intact in the document

## Actual Behavior

- The mermaid diagram node is deleted from the ProseMirror document
- The typed characters appear as plain text in the editor body
- The markdown content becomes corrupted (the mermaid code fence is destroyed)

## Screenshot Evidence

### 1. Initial State (01-initial-state.png)
Shows the page loaded with rendered mermaid diagrams visible.

### 2. Code Edit Mode Active (02-code-edit-mode-active.png)
Shows the code editing mode with textarea visible and diagram preview.

### 3. Bug Reproduced (03-bug-reproduced-diagram-disappeared.png)
Shows the diagram completely gone, replaced with just the letter "t".

## Technical Details

### Browser Console
No JavaScript errors were logged during reproduction.

### Observed DOM Changes
- Before typing: The mermaid component container exists with textarea and preview
- After typing: The mermaid component is removed; only a paragraph with typed text remains

### Markdown Corruption Example
Before:
```markdown
### Flowchart (Top-Down)

\`\`\`mermaid
graph TD
    A[Start] --> B{Is it working?}
...
\`\`\`
```

After:
```markdown
### Flowchart (Top-Down)t### Flowchart (Left-Right)
```

## Root Cause Hypothesis

Keyboard events from the textarea are propagating up to the ProseMirror editor, which interprets them as editing commands. This causes:
1. The selected node (mermaid diagram) to be deleted
2. The typed text to be inserted as plain content

## Affected Files

- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/plugins/mermaid/MermaidDiagramView.tsx`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/plugins/mermaid/mermaidDiagramView.ts`

## Suggested Fix Direction

The textarea's keyboard event handlers need to call `event.stopPropagation()` to prevent events from bubbling up to ProseMirror. The current `handleKeyDown` function only handles Escape and Enter keys but doesn't stop propagation for regular character input.
