# Attempt 1: CSS `resize: horizontal` Directly on Textarea

## Commit Reference
`ff129a52a` - "Feat: Add horizontal resize for mermaid edit area textarea"

## Approach
Applied CSS `resize: horizontal` directly to `.mermaidDiagramTextarea`:

```css
.mermaidDiagramTextarea {
  flex: none;
  width: 50%;
  min-width: 200px;
  max-width: 80%;
  resize: horizontal;
  overflow: auto; /* Required for CSS resize to work */
  field-sizing: content;
}
```

## Why It Failed
CSS `resize` property requires `overflow` to be set to something other than `visible`. However, setting `overflow: auto` on the textarea breaks `field-sizing: content` (vertical auto-expand).

The browser cannot auto-size the textarea to fit its content when overflow is explicitly constrained.

## Symptoms
- Horizontal resize worked
- Vertical auto-expand stopped working
- Textarea showed scrollbars instead of expanding to fit content

## Files Changed
- `src/internal/plugins/mermaid/mermaidDiagram.css`
- `e2e/mermaid-interactions.spec.ts`
- `e2e/helpers/editor-helpers.ts`

## Lesson Learned
`overflow: auto` and `field-sizing: content` are mutually exclusive on the same element.
