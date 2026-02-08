# Attempt 3: Wrapper Div with CSS `resize: both`

## Commit Reference
`787d8e293` - "Simplify: Use wrapper div for resize instead of complex JS handlers"

## Approach
Wrapped the textarea in a container div that handles resize:

```css
/* Wrapper handles resize */
.mermaidTextareaWrapper {
  flex: none;
  width: 50%;
  min-width: 200px;
  max-width: 80%;
  min-height: 180px;
  resize: both;
  overflow: auto;
}

/* Textarea fills wrapper, keeps auto-expand */
.mermaidDiagramTextarea {
  width: 100%;
  min-height: 100%;
  box-sizing: border-box;
  resize: none;
  field-sizing: content;
}
```

JSX change:
```tsx
<div className="mermaidTextareaWrapper">
  <textarea className="mermaidDiagramTextarea" ... />
</div>
```

## Hypothesis
The theory was that by separating concerns:
- Wrapper has `overflow: auto` (needed for CSS resize)
- Textarea has `field-sizing: content` (no overflow set)

The two properties would not conflict since they're on different elements.

## Why It Failed
The approach did not work as expected. While the E2E tests passed (18/18), the actual user experience did not meet requirements.

Specific failure mode: [User reported "this approach did not work" - exact symptoms not specified]

## Files Changed
- `src/internal/plugins/mermaid/mermaidDiagram.css`
- `src/internal/plugins/mermaid/MermaidDiagramView.tsx`
- `e2e/mermaid-interactions.spec.ts`
- `src/internal/plugins/mermaid/CLAUDE.md`

## Test Results
All 18 E2E tests passed, including:
- M-AE1, M-AE2, M-AE3 (vertical auto-expand)
- M-HR1, M-HR2, M-HR3 (horizontal resize)

This suggests the tests may not be capturing the actual user experience issue.

## Lesson Learned
Passing tests don't guarantee the feature works correctly in practice. The tests may need to be more comprehensive, or the issue may be in UX aspects not covered by automated tests.
