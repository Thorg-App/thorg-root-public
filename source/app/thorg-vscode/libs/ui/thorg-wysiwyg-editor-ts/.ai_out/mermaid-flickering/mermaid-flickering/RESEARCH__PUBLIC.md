# Mermaid Diagram Flickering Research

## Summary

- **Current implementation** uses `@prosemirror-adapter/react` with a React NodeView component (`MermaidDiagramView.tsx`)
- **Root cause hypothesis**: The flickering is likely caused by either (1) React component remounting on ProseMirror updates, (2) Mermaid's full re-render approach on each code change, or (3) missing `ignoreMutation` callback causing excessive NodeView reconstruction
- **Mermaid.js limitation**: Mermaid has no native incremental/diff-based rendering - each render produces a completely new SVG
- **Key fix opportunity**: The `nodeViewFactory` supports `ignoreMutation` and `update` callbacks that can prevent unnecessary component recreation

## Research Questions

1. What causes the full page flicker when editing Mermaid diagrams?
2. How can React NodeViews in ProseMirror be optimized to prevent unnecessary re-renders?
3. Does Mermaid.js support incremental updates or diffing?
4. What are best practices for NodeView optimization in ProseMirror/Milkdown?

## Findings

### Current Implementation Analysis

The Mermaid implementation consists of:

1. **`MermaidDiagramView.tsx`** - React component handling:
   - Two view modes: `diagram` (rendered SVG) and `code` (editable textarea)
   - Three render states: `loading`, `rendered`, `error`
   - Debounced rendering (300ms) during code edits
   - Uses `useNodeViewContext` from `@prosemirror-adapter/react`

2. **`mermaidDiagramView.ts`** - NodeView registration:
   - Uses `$view` from `@milkdown/utils`
   - Configures `stopEvent` to prevent ProseMirror from intercepting keyboard/mouse events
   - Does NOT currently implement `ignoreMutation` or `update` callbacks

3. **`mermaidRenderer.ts`** - Mermaid rendering service:
   - Lazy-loads mermaid.js
   - Generates new ephemeral ID for each render call
   - Returns `RenderSuccess` or `RenderError`

4. **`mermaidDiagramNode.ts`** - ProseMirror node schema:
   - Block-level atomic node
   - Stores `code` attribute
   - Round-trips correctly with markdown

### Potential Flicker Sources

#### 1. Missing `ignoreMutation` Callback

The current `mermaidDiagramView.ts` does not implement `ignoreMutation`:

```typescript
// Current implementation
export function createMermaidDiagramView(nodeViewFactory, nodeSchema) {
  return $view(nodeSchema, () =>
    nodeViewFactory({
      component: MermaidDiagramView,
      as: 'div',
      stopEvent: (event) => event instanceof KeyboardEvent || event instanceof MouseEvent,
      // NO ignoreMutation defined!
    })
  );
}
```

Without `ignoreMutation`, ProseMirror assumes any DOM mutation requires re-reading/re-parsing the node, potentially triggering NodeView reconstruction.

#### 2. Mermaid's Full SVG Replacement

Mermaid.js does not support incremental updates. Every `mermaid.render()` call:
- Generates a completely new SVG
- Uses `dangerouslySetInnerHTML` to inject the SVG
- Causes React to replace the entire DOM subtree

#### 3. React Component State Reset

If the NodeView is recreated (not just updated), the React component:
- Loses local state (`viewMode`, `renderState`, `svgContent`, `editableCode`)
- Re-initializes from scratch
- Re-renders the diagram from the beginning

#### 4. useEffect Dependency Chain

The component has multiple `useEffect` hooks that may trigger cascading re-renders:

```typescript
// Re-renders when `code` prop changes (from ProseMirror)
useEffect(() => { doRender(); }, [code]);

// Focus textarea when entering code mode
useEffect(() => { textareaRef.current?.focus(); }, [viewMode]);
```

### ProseMirror NodeView Lifecycle

According to ProseMirror documentation and community discussions:

1. **Creation**: NodeView is created when the node first appears in the document
2. **Update**: `update()` method is called when the node's content/attributes change
3. **Destruction**: NodeView is destroyed when the node is removed or cannot be updated

The `update()` method returning `false` causes NodeView destruction and recreation.

### @prosemirror-adapter/react Options

The `CoreNodeViewUserOptions` interface provides these optimization hooks:

| Option | Type | Purpose |
|--------|------|---------|
| `update` | `(node, decorations, innerDecorations) => boolean \| void` | Control when component should update vs recreate |
| `ignoreMutation` | `(mutation: ViewMutationRecord) => boolean \| void` | Prevent ProseMirror from re-parsing on DOM mutations |
| `onUpdate` | `() => void` | Callback when NodeView is updated |
| `stopEvent` | `(event: Event) => boolean` | Already implemented - prevents event propagation |

## Approaches Comparison Table

| Approach | Description | Pros | Cons | Complexity | Best For |
|----------|-------------|------|------|------------|----------|
| **A: Add `ignoreMutation`** | Return `true` for all mutations to prevent ProseMirror re-parsing | Prevents NodeView reconstruction; Simple implementation | May miss legitimate mutations that require re-parsing | Low | Quick fix if remounting is the issue |
| **B: Implement `update` callback** | Custom logic to control when React component recreates | Fine-grained control over update vs recreate; Can preserve React state | Requires understanding what mutations need handling | Medium | When you need selective updates |
| **C: SVG diffing layer** | Compare old/new SVG and only update changed elements | Smooth visual transitions; No full DOM replacement | Mermaid SVGs are complex; Implementation effort high; May not work well with all diagram types | High | When visual continuity is critical |
| **D: Offscreen rendering** | Render new SVG offscreen, swap when ready | No flicker during render; Always shows valid diagram | Doubles memory usage; Adds latency before new content shows | Medium | When debounce alone is insufficient |
| **E: Optimize React state** | Minimize state updates, use refs for mutable values | Better React performance; Fewer re-renders | Doesn't fix NodeView recreation; Limited impact | Low | Complementary optimization |
| **F: Use `key` prop stability** | Ensure React component has stable key | Prevents unnecessary React remounts | prosemirror-adapter handles keys internally | Low | If React key is changing |

## Sources

- [NodeView reconstruction - ProseMirror GitHub Issue #851](https://github.com/ProseMirror/prosemirror/issues/851) - Discussion on `ignoreMutation` and NodeView recreation
- [@prosemirror-adapter/react - npm](https://www.npmjs.com/package/@prosemirror-adapter/react) - NodeViewFactoryOptions documentation
- [prosemirror-adapter GitHub](https://github.com/prosekit/prosemirror-adapter) - Source for adapter implementation
- [Why I rebuilt ProseMirror's renderer in React](https://smoores.dev/post/why_i_rebuilt_prosemirror_view/) - Background on React/ProseMirror challenges
- [Re-render graph - Mermaid Issue #709](https://github.com/mermaid-js/mermaid/issues/709) - Mermaid re-rendering discussion
- [Mermaid Usage Documentation](https://mermaid.js.org/config/usage.html) - Official mermaid.render() API
- [ignoreMutation discussion - ProseMirror Forum](https://discuss.prosemirror.net/t/ignoremutation-for-node-views-prevent-update-of-child-nodes/1944) - Best practices for ignoreMutation
- [NYTimes react-prosemirror](https://github.com/nytimes/react-prosemirror) - Alternative React integration approach

## Open Questions

1. **Exact trigger**: What specific user action causes the "full page flicker"? Is it:
   - Every keystroke in code mode?
   - Switching between diagram and code mode?
   - External markdown updates from VSCode?

2. **React DevTools profiling**: Would profiling show which component is remounting?

3. **Is it visual or functional?**: Does the flicker:
   - Just look bad (visual glitch)?
   - Reset state (functional bug)?
   - Cause focus loss (UX bug)?

4. **Browser-specific?**: Does the flicker occur in all browsers equally?

## Recommendation

**Start with Approach A (Add `ignoreMutation`)** as the first step:

1. It's the lowest complexity fix
2. It directly addresses the most likely root cause (NodeView reconstruction)
3. It can be combined with other approaches if needed

**Implementation sketch:**

```typescript
export function createMermaidDiagramView(nodeViewFactory, nodeSchema) {
  return $view(nodeSchema, () =>
    nodeViewFactory({
      component: MermaidDiagramView,
      as: 'div',
      stopEvent: (event) => event instanceof KeyboardEvent || event instanceof MouseEvent,
      // ADD THIS: Prevent ProseMirror from reconstructing NodeView on DOM mutations
      ignoreMutation: () => true,
    })
  );
}
```

**If Approach A is insufficient**, proceed to Approach B (implement `update` callback) to gain fine-grained control over when the React component should update vs recreate.

**Approach D (offscreen rendering)** is worth considering if the visual transition during debounced re-renders is jarring, but it adds complexity and should be a secondary optimization.

---

*Research conducted: 2026-01-24*
*Branch: mermaid-flickering*
