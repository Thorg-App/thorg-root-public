# Mermaid Edit Bug - Root Cause Analysis

## Summary

The bug where typing in the mermaid code editor textarea causes the entire diagram to disappear has been definitively identified and reproduced.

## True Root Cause

**The `stopEvent` option was documented as the fix but was NEVER actually applied to the codebase.**

### Evidence

1. **Current implementation** (`src/plugins/mermaid/mermaidDiagramView.ts` lines 34-39):
```typescript
return $view(nodeSchema as $Node, () =>
  nodeViewFactory({
    component: MermaidDiagramView,
    as: 'div',
  })
);
```

2. **Missing option**: The `stopEvent` callback is NOT present in the nodeViewFactory options.

3. **API supports it**: The `@prosemirror-adapter/core` package defines `stopEvent` in `CoreNodeViewUserOptions`:
```typescript
// node_modules/@prosemirror-adapter/core/dist/index.d.ts, line 55
stopEvent?: (event: Event) => boolean;
```

4. **Previous documentation error**: The file `.ai_out/mermaid-edit-bug/bug-fix-attempts.md` claims "Attempt 3: NodeView `stopEvent` option" WORKS, but the fix was never committed.

## Why React Event Handlers Don't Work

The `handleKeyDown` function in `MermaidDiagramView.tsx` only handles Escape and Enter:
```typescript
const handleKeyDown = (e: KeyboardEvent<HTMLTextAreaElement>) => {
  if (e.key === 'Escape') { ... }
  if (e.key === 'Enter' && !e.shiftKey) { ... }
};
```

React synthetic events run during the bubbling phase, but ProseMirror intercepts keyboard events at the capture phase before React sees them. This is why `e.stopPropagation()` in React handlers does not prevent ProseMirror from processing the event.

## Event Flow Explanation

```
1. User types 't' in textarea
2. Browser dispatches keydown event
3. ProseMirror captures the event (BEFORE bubbling)
4. ProseMirror asks NodeView: "Should I stop this event?"
5. NodeView.stopEvent() returns undefined (not defined!)
6. ProseMirror processes the event as an editor command
7. The mermaid atom node gets replaced with text 't'
8. React handler runs (too late - damage already done)
```

## Proposed Fix

**File**: `src/plugins/mermaid/mermaidDiagramView.ts`

**Change**: Add `stopEvent` callback to the nodeViewFactory options:

```typescript
export function createMermaidDiagramView(
  nodeViewFactory: ReturnType<typeof useNodeViewFactory>,
  nodeSchema: MermaidDiagramNodeSchema = mermaidDiagramNode
) {
  return $view(nodeSchema as $Node, () =>
    nodeViewFactory({
      component: MermaidDiagramView,
      as: 'div',
      stopEvent: (event: Event) => event instanceof KeyboardEvent,
    })
  );
}
```

## Why This Is the Correct Fix

1. **Intercepts at the right level**: `stopEvent` is called by ProseMirror BEFORE it processes the event, allowing the NodeView to claim the event.

2. **Keyboard-specific**: Only keyboard events are stopped; mouse events and other interactions continue to work normally.

3. **Standard ProseMirror pattern**: This is the documented way to handle editable content within NodeViews. See [ProseMirror NodeView documentation](https://prosemirror.net/docs/ref/#view.NodeView.stopEvent).

4. **Used by other editors**: Similar atom nodes with internal editing (like code block editors) use this pattern.

## Reproduction Steps (Verified with Playwright)

1. Navigate to http://localhost:5173
2. Wait for diagrams to render
3. Click "Edit code" button on any mermaid diagram
4. Type any character using real keyboard input (not programmatic fill)
5. **Result**: Diagram disappears, typed character appears as plain text

## Additional Considerations

### Should All Events Be Stopped?

The current fix stops ALL keyboard events. This may need refinement:
- Arrow keys might still be useful for cursor navigation in ProseMirror
- Tab might be needed for focus management

A more refined version could be:
```typescript
stopEvent: (event: Event) => {
  if (event instanceof KeyboardEvent) {
    // Allow Tab for focus navigation
    if (event.key === 'Tab') return false;
    return true;
  }
  return false;
}
```

However, the simple version (`event instanceof KeyboardEvent`) is sufficient for fixing the immediate bug.
