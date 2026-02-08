# Mermaid Diagram Support

Mermaid diagrams render as SVG in the WYSIWYG editor with toggle to edit source. Markdown round-trip fidelity is preserved.

## Quick Reference

| File | Purpose |
|------|---------|
| `remarkMermaid.ts` | Remark plugin: MDAST `code[lang=mermaid]` -> `mermaidDiagram` node |
| `mermaidDiagramNode.ts` | ProseMirror node schema (block-level, atomic) |
| `mermaidRenderer.ts` | Mermaid.js wrapper with offscreen rendering |
| `MermaidDiagramView.tsx` | React NodeView with diagram/code toggle |
| `mermaidDiagramView.ts` | `$view` registration + `shouldStopEvent` |
| `mermaidNavigationPlugin.ts` | ArrowDown/Up keyboard navigation into edit area |
| `mermaidScrollUtils.ts` | Smart scroll positioning after exit |
| `index.ts` | Plugin factory: `createMermaidPlugin()` |

## Data Flow

```
Markdown ```mermaid...```
  -> remarkMermaid        (code[lang=mermaid] -> mermaidDiagram MDAST)
  -> mermaidDiagramNode   (MDAST -> ProseMirror node {code: "..."})
  -> MermaidDiagramView   (renders SVG via mermaidRenderer)
  -> toMarkdown           (serializes as MDAST code node with lang='mermaid')
```

## Key Interfaces

```typescript
// MDAST node
interface MermaidDiagramMdastNode { type: 'mermaidDiagram'; value: string; }

// ProseMirror attrs
interface MermaidDiagramNodeAttrs { code: string; }

// Component state
type MermaidViewMode = 'diagram' | 'code';
type MermaidRenderState = 'loading' | 'rendered' | 'error';
```

## Usage

```typescript
import { createMermaidPlugin, createMermaidDiagramView } from '../internal/plugins/mermaid';
import { useNodeViewFactory } from '@prosemirror-adapter/react';

const nodeViewFactory = useNodeViewFactory();
const mermaidPlugin = useMemo(() => createMermaidPlugin(), []);

Editor.make()
  .use(mermaidPlugin.plugins)
  .use(createMermaidDiagramView(nodeViewFactory, mermaidPlugin.nodeSchema))
```

**Important**: `nodeSchema` passed to `createMermaidDiagramView` MUST be the same instance from `mermaidPlugin.plugins` - Milkdown's `$view` matches by object identity.

## Key Decisions (Non-Obvious)

### 1. Offscreen Rendering
Mermaid.js creates temp DOM elements during `getBBox()`, causing scrollbar flicker. Solution: render in container with `visibility: hidden; position: absolute` (not `display: none` - getBBox needs rendered elements).

### 2. shouldStopEvent Blocks All Input Events
ProseMirror intercepts events from inside NodeViews. Without `shouldStopEvent`, typing/paste/click in textarea are handled by PM, not the textarea. We block `KeyboardEvent`, `MouseEvent`, `ClipboardEvent`, `DragEvent`, `CompositionEvent`. This is safe - we only tell PM "do not process", native browser behavior still works.

### 3. Custom DOM Events for Plugin-to-NodeView Communication
ProseMirror plugin dispatches `CustomEvent` on mermaid DOM element; React component listens via `addEventListener`. Cleaner than attributes (re-renders) or context (coupling).

### 4. Smart Scroll After Keyboard Exit
After exiting via ArrowUp/Down/Enter, ProseMirror's `scrollIntoView()` leaves cursor at viewport edge. We center it if outside "dead zone" (35%-65% of viewport). Uses `behavior: 'instant'` to avoid race conditions.

### 5. No Loading State During Re-render
Setting `renderState='loading'` briefly shows text, causing flash. Keep old SVG visible until new one ready.

## User Interaction

| Mode | Action | Result |
|------|--------|--------|
| Diagram | Click toggle (✎) | Enter code mode |
| Diagram | ArrowDown at end of block above | Enter code mode |
| Code | Click toggle (◉) / Blur / Escape | Save, return to diagram |
| Code | Enter | Save, exit, cursor below |
| Code | ArrowUp on line 1 / ArrowDown on last line | Save, exit, cursor repositioned |
| Code | Shift+Enter / Ctrl+Enter | Insert newline |

## References

- [Mermaid.js](https://mermaid.js.org/) | [Milkdown Plugins](https://milkdown.dev/docs/plugin/using-plugins) | [ProseMirror NodeView](https://prosemirror.net/docs/guide/#view.node_views)
