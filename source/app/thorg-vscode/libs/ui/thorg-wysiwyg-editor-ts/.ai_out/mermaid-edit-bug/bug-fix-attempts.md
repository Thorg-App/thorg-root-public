# Mermaid Edit Bug - Fix Attempts Summary

## Bug Description
When clicking inside the mermaid code editor textarea to type, the entire mermaid diagram node gets replaced/deleted.

## Root Cause
ProseMirror intercepts events from the NodeView:
1. **Keyboard events**: PM processes them as editor commands, replacing the atom node with typed character
2. **Mouse events**: PM processes them causing focus/blur cycles that exit code mode

---

## Attempt 1: React `onMouseDown` stopPropagation

**File:** `MermaidDiagramView.tsx`

**Approach:** Add `onMouseDown={(e) => e.stopPropagation()}` to the code editor container div.

**Result:** Partially fixed clicking/focus issue, but typing still broke because keyboard events still propagated to ProseMirror.

---

## Attempt 2: React `onKeyDown` stopPropagation

**File:** `MermaidDiagramView.tsx`

**Approach:** Add `onKeyDown={(e) => e.stopPropagation()}` to the code editor container div.

**Result:** Did NOT work. React event handlers run during bubbling phase, but ProseMirror likely captures events earlier.

---

## Attempt 3: NodeView `stopEvent` option (Keyboard only)

**File:** `mermaidDiagramView.ts`

**Approach:** Add `stopEvent` callback to the `nodeViewFactory` options:
```typescript
stopEvent: (event: Event) => event instanceof KeyboardEvent
```

**Result:** Partially worked - keyboard events stopped, but clicking inside textarea caused it to exit code mode due to mouse events also being processed by PM.

---

## Attempt 4: NodeView `stopEvent` option (Keyboard AND Mouse) ✅ FINAL FIX

**File:** `mermaidDiagramView.ts`

**Approach:** Add `stopEvent` callback that stops BOTH keyboard and mouse events:
```typescript
stopEvent: (event: Event) =>
  event instanceof KeyboardEvent || event instanceof MouseEvent,
```

**Result:** WORKS. This tells ProseMirror at the NodeView level to ignore both keyboard AND mouse events before they're processed.

**Verified with Playwright:**
- Click edit button -> textarea stays open
- Click inside textarea -> textarea stays open
- Type characters -> characters captured, diagram node persists, live preview updates

---

## Key Insight
The `@prosemirror-adapter/react` `nodeViewFactory` accepts a `stopEvent` option that hooks into ProseMirror's event handling at the correct level. React event handlers are too late in the event flow.

Both keyboard AND mouse events need to be stopped to allow the React component to fully control its interactive elements.

## Relevant Files
- `src/plugins/mermaid/mermaidDiagramView.ts` - NodeView registration with stopEvent
- `src/plugins/mermaid/MermaidDiagramView.tsx` - React component

## Branch
Fix is on branch: `mermaid-edit-bug-try2-fix1`
