# Task 04: React NodeView Component - Implementation Notes

## Implementation Decisions

### 1. useEffect Pattern for Async Rendering

The linting rules are strict about calling setState inside useEffect. The solution follows the pattern from `StandardTransclusionView.tsx`:

```typescript
useEffect(() => {
  let cancelled = false;

  async function doRender() {
    // ... async work
    if (cancelled) return;
    // setState calls happen after await
  }

  doRender();
  return () => { cancelled = true; };
}, [code]);
```

This pattern:
- Defines the async function inside the effect
- Uses a cancellation flag
- Calls setState only after async operations complete

### 2. Separate performRender for Debounced Updates

Kept a separate `performRender` callback for debounced code edits (called from setTimeout, not from useEffect). This is needed because code edits during code mode don't trigger the prop-based useEffect.

### 3. Editable Code State

The `editableCode` state is only used in code mode. It's initialized from props when entering code mode (via handleToggle) and saved back via `setAttrs` when exiting.

### 4. Code Mode Layout

Implemented a side-by-side layout with:
- Left: Editable textarea
- Right: Live preview (shows rendering result as you type)

This provides immediate feedback while editing.

### 5. Test Pattern

Following WikiLinkView.test.tsx pattern:
- Uses `@vitest-environment node` to avoid jsdom ESM issues
- Tests logic and state management without full DOM rendering
- Simulates component behavior through helper functions

## Files Summary

| File | Lines | Purpose |
|------|-------|---------|
| MermaidDiagramView.tsx | ~250 | Main React component |
| mermaidDiagramView.ts | ~42 | $view registration factory |
| mermaidDiagram.css | ~160 | Component styling |
| __mocks__/mermaidRenderer.ts | ~55 | Test mock |
| MermaidDiagramView.test.tsx | ~360 | Unit tests (42 tests) |
| index.ts (updated) | +3 lines | New exports |

## Next Steps for Integration

Task 05 will integrate this component into the main editor. The integration will need to:

1. Import CSS file (`import './plugins/mermaid/mermaidDiagram.css'`)
2. Get nodeViewFactory via `useNodeViewFactory()`
3. Create the view plugin and add to editor

## State for Next Iteration

All acceptance criteria met. Ready for Task 05 integration.
