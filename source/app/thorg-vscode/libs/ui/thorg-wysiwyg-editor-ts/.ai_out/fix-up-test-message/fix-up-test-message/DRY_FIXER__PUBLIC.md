# DRY Analysis: flushSync Fix

## Summary

**No DRY violations found.** The codebase is clean.

## Analysis

### Change Under Review

The fix wraps `editor.action()` in `queueMicrotask()` inside a `useEffect` to avoid React 19's "flushSync during lifecycle" warning.

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/external/ThorgMarkdownEditor.tsx` (lines 188-212)

```typescript
// Defer to microtask to avoid React 19 "flushSync during lifecycle" warning.
queueMicrotask(() => {
  editor.action((ctx) => {
    // ... parsing and dispatch logic ...
  });
});
```

### Search for Similar Patterns

Searched the codebase for:
- `queueMicrotask` - only 1 occurrence (the fix)
- `editor.action` - only 1 occurrence (the fix)
- `view.dispatch` - 5 occurrences across 4 files
- `isProgrammaticUpdate` - only in ThorgMarkdownEditor.tsx

### Other view.dispatch Locations

| File | Line | Context | Needs Fix? |
|------|------|---------|------------|
| `ThorgMarkdownEditor.tsx` | 205 | Inside `useEffect` via `editor.action()` | **FIXED** |
| `MermaidDiagramView.tsx` | 304 | Inside `useCallback`, called from keyboard/mouse handlers | No |
| `tableControlsPlugin.ts` | 233 | Inside vanilla JS function, called from button click | No |
| `tableNavigationPlugin.ts` | 94, 130, 153 | Inside keyboard event handlers | No |

### Why No DRY Violation

1. **Single occurrence**: Only ONE place needs the `queueMicrotask` wrapper - the `useEffect` in `ThorgMarkdownEditor.tsx` that syncs incoming props to the editor.

2. **Different knowledge**: The other `view.dispatch` calls represent **different knowledge**:
   - `ThorgMarkdownEditor.tsx`: Programmatic sync from external prop changes (React lifecycle)
   - Other files: User-initiated mutations (event handlers)

3. **Different change triggers**: If requirements change:
   - Prop-sync behavior might change independently of user interaction behavior
   - User interaction behavior might change independently of prop-sync behavior
   - They would NOT necessarily change together

Per DRY principles: "Same code can represent different knowledge and different code can represent the same knowledge." These `view.dispatch` calls look similar but represent different knowledge (lifecycle sync vs user interaction), so no deduplication is needed.

## Conclusion

The fix is isolated, targeted, and introduces no knowledge duplication. The codebase remains DRY.
