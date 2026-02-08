# Mermaid Paste Bug - Reproduction Report

## Status: CANNOT REPRODUCE - Bug Already Fixed

The reported bug has **already been fixed** in commit `286ffddbb` (merged to master and present on the current branch `thorg-react-primitives`).

## Bug Description (As Reported)

- **Symptom**: When pasting text into the Mermaid code edit area (textarea), the pasted content would appear at the end of the document instead of at the cursor position within the textarea.
- **Expected behavior**: Paste should work within the textarea, replacing selected text if any.

## Root Cause (Already Fixed)

The bug was caused by insufficient event blocking in the `shouldStopEvent` function in `mermaidDiagramView.ts`. The function only blocked `KeyboardEvent` and `MouseEvent`, allowing `ClipboardEvent` to pass through to ProseMirror, which then handled the paste at the document level.

## Fix Applied (Commit 286ffddbb)

The fix added `ClipboardEvent`, `DragEvent`, and `CompositionEvent` to the `shouldStopEvent` function:

```typescript
// File: src/internal/plugins/mermaid/mermaidDiagramView.ts

export function shouldStopEvent(event: Event): boolean {
  return (
    event instanceof KeyboardEvent ||
    event instanceof MouseEvent ||
    event instanceof ClipboardEvent ||  // NEW - fixes paste
    event instanceof DragEvent ||        // NEW - prevents drag issues
    event instanceof CompositionEvent    // NEW - fixes IME input
  );
}
```

## Verification Tests

I created Playwright E2E tests that verify the paste functionality works correctly:

1. **Paste at cursor start** - PASSES
2. **Paste to replace selection** - PASSES
3. **Paste in middle of text** - PASSES

All tests are located in `/e2e/mermaid-paste.spec.ts`.

## Mermaid Component Locations

| File | Purpose |
|------|---------|
| `src/internal/plugins/mermaid/MermaidDiagramView.tsx` | Main React component with textarea edit area |
| `src/internal/plugins/mermaid/mermaidDiagramView.ts` | NodeView factory with `shouldStopEvent` function |
| `src/internal/plugins/mermaid/mermaidDiagramView.test.ts` | Unit tests for `shouldStopEvent` |
| `src/internal/plugins/mermaid/index.ts` | Plugin exports |

## Implementation Details

The Mermaid edit area uses a standard HTML `<textarea>` element with class `mermaidDiagramTextarea`. The textarea is inside a ProseMirror NodeView, which requires explicit event blocking via the `stopEvent` callback to prevent ProseMirror from intercepting events.

## Conclusion

**No further action required** - the bug has been fixed and verified working. The Playwright tests can be used for regression testing.
