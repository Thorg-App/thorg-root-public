# Fix flushSync Warning - Implementation Complete

## Summary

Fixed the React 19 `flushSync` warning that appeared during tests:

```
flushSync was called from inside a lifecycle method. React cannot flush when React is already rendering.
Consider moving this call to a scheduler task or micro task.
```

## Root Cause

The `@prosemirror-adapter/react` library uses `flushSync` internally when NodeViews render. React 19 disallows calling `flushSync` during lifecycle methods (like `useEffect`). When the `inMarkdown` prop changed, the `useEffect` would synchronously trigger `editor.action()` which would cause NodeView re-renders, leading to `flushSync` being called during the effect.

## Solution

Wrapped the `editor.action()` call inside a `queueMicrotask()` to defer execution until after React's render cycle completes.

## Files Modified

- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/external/ThorgMarkdownEditor.tsx`

## Key Code Changes

**Before:**
```typescript
editor.action((ctx) => {
  // ... parsing logic ...
  isProgrammaticUpdate.current = true;
  view.dispatch(...);
  queueMicrotask(() => {
    isProgrammaticUpdate.current = false;
  });
});
```

**After:**
```typescript
queueMicrotask(() => {
  editor.action((ctx) => {
    // ... parsing logic ...
    isProgrammaticUpdate.current = true;
    try {
      view.dispatch(...);
    } finally {
      isProgrammaticUpdate.current = false;
    }
  });
});
```

## Changes from Original Plan

1. **Simplified flag reset**: Changed from nested `queueMicrotask` for flag reset to `try/finally` pattern as suggested by the reviewer. This is cleaner and guarantees reset even on error.

2. **Kept flag inside queueMicrotask**: The `isProgrammaticUpdate` flag is now set/reset inside the microtask, which is correct because the listener fires synchronously during `view.dispatch()`.

## Verification

- **Unit tests**: All 701 tests pass with no `flushSync` warnings in output
- **E2E tests**: All 46 Playwright tests pass
- **Behavior preserved**: The fix is transparent to consumers - the editor continues to work identically

## Why This Works

1. `queueMicrotask()` schedules the work to run after React's current render cycle
2. By the time the microtask executes, React is no longer in a lifecycle method
3. `flushSync` (called by prosemirror-adapter) can now execute without warning
4. The `try/finally` ensures the flag is always reset, even if dispatch throws
