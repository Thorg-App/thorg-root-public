# Attempt 2: Custom JavaScript Drag Handlers

## Commit Reference
`8214fc3ec` - "Refactor: Replace CSS resize with custom drag handles for mermaid editor"

(Reverted in `1eb669725`)

## Approach
Replaced CSS resize with custom React drag handlers:

1. Added a vertical divider element between textarea and preview for horizontal (width) resize
2. Added a horizontal handle at the bottom for vertical (height) resize
3. Used React state (`textareaWidthPx`, `textareaHeightPx`) to track dimensions
4. Implemented document-level mouse event listeners for drag operations
5. Added capture-phase mousedown listener to prevent textarea blur during resize

```typescript
const [textareaWidthPx, setTextareaWidthPx] = useState<number | null>(null);
const [textareaHeightPx, setTextareaHeightPx] = useState<number | null>(null);
const [isDraggingHorizontal, setIsDraggingHorizontal] = useState(false);
const [isDraggingVertical, setIsDraggingVertical] = useState(false);
// ... plus ~200 lines of drag handling logic
```

## Why It Was Rejected
The implementation was overly complex for the feature:
- Added 214 lines of JavaScript to MermaidDiagramView.tsx
- Required document-level event listeners with careful cleanup
- Needed capture-phase listeners to prevent blur issues
- Complex state management for drag operations

The user deemed this "overly complex" for what should be a simple resize feature.

## Files Changed
- `src/internal/plugins/mermaid/MermaidDiagramView.tsx` (+214 lines)
- `src/internal/plugins/mermaid/mermaidDiagram.css`
- `e2e/mermaid-interactions.spec.ts`

## Technical Notes
The implementation did work correctly:
- All 21 E2E tests passed
- Vertical auto-expand was preserved
- Both horizontal and vertical resize worked
- Width/height reset on mode change

But the complexity was not justified for the feature value.

## Lesson Learned
Before implementing complex JavaScript solutions, exhaust simpler CSS-only alternatives.
