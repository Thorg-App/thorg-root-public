# Task 04: React NodeView Component - Implementation Complete

## Summary

Successfully implemented the React NodeView component for Mermaid diagrams with toggle capability for code editing.

## Files Created

1. **`src/plugins/mermaid/MermaidDiagramView.tsx`** - React component
   - Diagram mode: Renders SVG via mermaidRenderer
   - Code mode: Editable textarea with live preview
   - Toggle button switches between modes
   - Debounced rendering during code edits (300ms)
   - Error state displays user-friendly message
   - Saves on blur/Enter/Escape

2. **`src/plugins/mermaid/mermaidDiagramView.ts`** - $view registration
   - Creates Milkdown $view plugin using nodeViewFactory
   - Follows pattern from standardTransclusionView.ts

3. **`src/plugins/mermaid/mermaidDiagram.css`** - Styling
   - Uses CSS variables from `--thorg-editor-*`
   - State-based styling (loading, rendered, error)
   - Toggle button in top-right corner
   - Code mode with side-by-side textarea and preview

4. **`src/plugins/mermaid/__mocks__/mermaidRenderer.ts`** - Test mock
   - Provides vi.fn() mocks for renderDiagram and isRenderError
   - Helper functions for test configuration

5. **`src/plugins/mermaid/MermaidDiagramView.test.tsx`** - Unit tests
   - 42 tests covering all component logic
   - Tests for state management, keyboard handling, debounce, etc.

6. **Updated `src/plugins/mermaid/index.ts`** - Added exports
   - Exports MermaidDiagramView and createMermaidDiagramView

## Acceptance Criteria Status

- [x] `MermaidDiagramView.tsx` created
- [x] `mermaidDiagramView.ts` created for $view registration
- [x] `mermaidDiagram.css` created with styling
- [x] Diagram mode: Renders SVG correctly
- [x] Toggle button switches between diagram and code modes
- [x] Code mode: Shows textarea with current code
- [x] Code changes update the ProseMirror node (via `setAttrs`)
- [x] Exit code mode on blur/Enter/Escape - always saves
- [x] Error state displays helpful message
- [x] Debounced rendering during code edits
- [x] Unit tests pass with mocked `mermaidRenderer`

## Test Results

- All 42 new tests pass
- All 90 mermaid plugin tests pass
- All 361 project tests pass
- Lint and type check pass

## Usage

```typescript
import {
  remarkMermaid,
  mermaidDiagramNode,
  createMermaidDiagramView
} from '../plugins/mermaid';
import { useNodeViewFactory } from '@prosemirror-adapter/react';

// In MilkdownEditorCore:
const nodeViewFactory = useNodeViewFactory();

Editor.make()
  .use(remarkMermaid)
  .use(mermaidDiagramNode)
  .use(createMermaidDiagramView(nodeViewFactory))
```
