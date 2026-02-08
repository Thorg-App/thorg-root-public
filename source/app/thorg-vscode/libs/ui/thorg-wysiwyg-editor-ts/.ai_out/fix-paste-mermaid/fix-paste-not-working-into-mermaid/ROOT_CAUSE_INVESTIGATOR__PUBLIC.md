# Root Cause Analysis: Paste Not Working Into Mermaid Edit Area

## Summary

**Root Cause Confirmed**: The `stopEvent` callback in `mermaidDiagramView.ts` only blocks `KeyboardEvent` and `MouseEvent`, but does NOT block `ClipboardEvent`, `DragEvent`, or `CompositionEvent`. When a user pastes (Ctrl+V / Cmd+V) into the mermaid textarea, ProseMirror intercepts the `ClipboardEvent` and handles the paste at the document level instead of letting the textarea receive it.

## Confirmed Root Cause

### Current Implementation

File: `src/internal/plugins/mermaid/mermaidDiagramView.ts` (line 42-43)

```typescript
stopEvent: (event: Event) =>
  event instanceof KeyboardEvent || event instanceof MouseEvent,
```

This blocks:
- `KeyboardEvent` - typing, arrow keys, Enter, Escape, etc.
- `MouseEvent` - clicks, double-clicks, etc.

This does NOT block:
- **`ClipboardEvent`** - paste, copy, cut
- **`DragEvent`** - drag and drop into textarea
- **`CompositionEvent`** - IME input (CJK languages, accent composition, etc.)

### Why Paste Fails

1. User focuses the mermaid textarea (in code edit mode)
2. User presses Ctrl+V (or Cmd+V)
3. The browser fires TWO separate events:
   - A `KeyboardEvent` for the keypress (Ctrl+V) -- **this IS blocked** by `stopEvent`
   - A `ClipboardEvent` for the paste operation -- **this is NOT blocked** by `stopEvent`
4. ProseMirror intercepts the unblocked `ClipboardEvent`
5. ProseMirror handles the paste at document level, inserting content at the end of the document
6. The textarea never receives the pasted content

### Verification: No Existing Clipboard Handling

A search of the entire `src/internal/plugins/mermaid/` directory confirms:
- **Zero** `onPaste`, `onCopy`, `onCut` handlers in `MermaidDiagramView.tsx`
- **Zero** `onDrop` or `onComposition` handlers anywhere in the mermaid plugin
- **Zero** references to `ClipboardEvent`, `DragEvent`, or `CompositionEvent`

The textarea relies entirely on native browser behavior for clipboard operations. This is correct -- but `stopEvent` must allow the native behavior to proceed by preventing ProseMirror from intercepting these events.

## Events That Need to Be Added to `stopEvent`

### Required (directly causes the reported bug)

| Event Type | Reason |
|------------|--------|
| `ClipboardEvent` | Paste, copy, and cut operations. This is the direct cause of the reported bug. |

### Required (same class of issue, would cause similar bugs)

| Event Type | Reason |
|------------|--------|
| `DragEvent` | Drag-and-drop text into the textarea. Without blocking this, ProseMirror would intercept drops and insert content at document level instead of into the textarea. |
| `CompositionEvent` | IME input for CJK languages and accent composition. Without blocking this, ProseMirror could interfere with composition sessions, breaking input for non-Latin scripts. |

## Scope of Fix

### Change Required

**Single file**: `src/internal/plugins/mermaid/mermaidDiagramView.ts`

Update the `stopEvent` callback from:

```typescript
stopEvent: (event: Event) =>
  event instanceof KeyboardEvent || event instanceof MouseEvent,
```

To:

```typescript
stopEvent: (event: Event) =>
  event instanceof KeyboardEvent ||
  event instanceof MouseEvent ||
  event instanceof ClipboardEvent ||
  event instanceof DragEvent ||
  event instanceof CompositionEvent,
```

### Risk Assessment

**Low risk**. The `stopEvent` callback only tells ProseMirror "do not process this event yourself." It does NOT prevent the browser or React from handling the event normally within the textarea. This is the standard ProseMirror pattern for NodeViews that contain interactive content.

### What Does NOT Need to Change

- `MermaidDiagramView.tsx` -- no changes needed. The textarea already handles these events via native browser behavior. No explicit `onPaste`/`onCopy`/`onCut` handlers are necessary because the standard `<textarea>` element handles clipboard operations natively once ProseMirror stops intercepting them.
- `mermaidNavigationPlugin.ts` -- no changes needed. Navigation is keyboard-only.
- Test files -- unit tests for this change should verify `stopEvent` returns `true` for all five event types.

### Documentation Updates

The mermaid `CLAUDE.md` section "4. Event Handling in NodeView" should be updated to document the additional event types being blocked and why.
