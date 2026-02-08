# ROOT_CAUSE_REVIEWER Private State

## Review Session
- Date: 2026-01-24
- Reviewing: Root cause analysis for mermaid edit bug

## Files Examined
1. `.ai_out/mermaid-edit-bug/mermaid-edit-bug-try2/ROOT_CAUSE_INVESTIGATOR__PUBLIC.md` - Root cause analysis
2. `.ai_out/mermaid-edit-bug/mermaid-edit-bug-try2/REPRODUCER__PUBLIC.md` - Bug reproduction report
3. `src/plugins/mermaid/mermaidDiagramView.ts` - NodeView registration (current implementation)
4. `src/plugins/mermaid/MermaidDiagramView.tsx` - React component
5. `node_modules/@prosemirror-adapter/core/dist/index.d.ts` - API confirmation
6. `node_modules/prosemirror-view/dist/index.d.ts` - ProseMirror NodeView interface
7. `.ai_out/mermaid-edit-bug/bug-fix-attempts.md` - Historical fix attempts

## Verification Steps Completed
1. Confirmed `stopEvent` is NOT present in current `mermaidDiagramView.ts` (lines 34-40)
2. Confirmed `@prosemirror-adapter/core` supports `stopEvent` option (line 55 of index.d.ts)
3. Confirmed ProseMirror's NodeView interface includes `stopEvent` (line 333 of prosemirror-view)
4. Confirmed ProseMirror uses `stopEvent` before processing events (line 3132: `node.pmViewDesc.stopEvent(event)`)
5. Confirmed `bug-fix-attempts.md` documents that `stopEvent` was tested and worked

## Technical Analysis

### Event Flow Verification
The analysis correctly describes the event flow:
1. Browser dispatches keyboard event
2. ProseMirror captures it (via DOM event handlers at editor root)
3. ProseMirror checks `stopEvent` on NodeView before processing
4. If `stopEvent` returns false/undefined, ProseMirror processes it as editor command
5. React handlers run after (bubbling phase) - too late

### Code Review: Current Implementation
```typescript
// mermaidDiagramView.ts lines 34-40
return $view(nodeSchema as $Node, () =>
  nodeViewFactory({
    component: MermaidDiagramView,
    as: 'div',
  })
);
```
- Missing: `stopEvent` callback
- This confirms the root cause

### Code Review: Proposed Fix
```typescript
stopEvent: (event: Event) => event instanceof KeyboardEvent
```
- Correct: Uses standard ProseMirror/prosemirror-adapter API
- Correct: Only stops KeyboardEvent, not mouse/focus events
- Correct: Returns boolean as expected by interface

## Edge Case Considerations
The analysis raises valid concerns about blocking ALL keyboard events:
- Tab key for focus navigation
- Potentially arrow keys (though inside textarea they work normally)

However, for an atom node with internal textarea:
- Tab within textarea: Works normally (browser handles it)
- Arrow keys within textarea: Work normally
- The `stopEvent` only prevents ProseMirror from ALSO processing these events

## Decision
APPROVED - The analysis is technically sound and the fix is correct.
