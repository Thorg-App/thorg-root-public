# Root Cause Analysis Review

## Verdict: AGREE with Root Cause

The ROOT_CAUSE_INVESTIGATOR's analysis is **correct**. The 200ms debounce in `@milkdown/plugin-listener` is indeed the root cause of the flaky test.

## Validation Evidence

### 1. Debounce Confirmed (VERIFIED)

**File**: `node_modules/@milkdown/plugin-listener/lib/index.js` (lines 126-142)

```javascript
const handler = debounce(() => {
  const { doc } = tr;
  if (listeners.updated.length > 0 && prevDoc && !prevDoc.eq(doc)) {
    listeners.updated.forEach((fn) => {
      fn(ctx, doc, prevDoc);
    });
  }
  if (listeners.markdownUpdated.length > 0 && prevDoc && !prevDoc.eq(doc)) {
    const markdown = serializer(doc);  // <-- LINE 134: calls ctx.get(editorViewCtx) indirectly
    listeners.markdownUpdated.forEach((fn) => {
      fn(ctx, markdown, prevMarkdown);
    });
    prevMarkdown = markdown;
  }
  prevDoc = doc;
}, 200);  // <-- 200ms debounce confirmed
return handler();
```

The analysis is accurate. The debounce is **200ms** and the debounced function is created fresh on each `apply` call but never cancelled.

### 2. Paragraph Serializer Context Access (VERIFIED)

**File**: `node_modules/@milkdown/preset-commonmark/lib/index.js` (lines 462-475)

```javascript
toMarkdown: {
  match: (node) => node.type.name === "paragraph",
  runner: (state, node) => {
    const view = ctx.get(editorViewCtx);  // <-- LINE 465: This throws if context is removed
    const lastNode = view.state?.doc.lastChild;
    // ...
  }
}
```

Confirmed: The paragraph serializer accesses `editorViewCtx` at serialization time (inside the debounced callback).

### 3. Cleanup Removes Context (VERIFIED)

**File**: `node_modules/@milkdown/core/src/internal-plugin/editor-view.ts` (lines 150-160)

```typescript
return () => {
  view?.destroy()
  ctx
    .remove(rootCtx)
    .remove(editorViewCtx)      // <-- Context removed synchronously
    .remove(editorViewOptionsCtx)
    // ...
}
```

**File**: `node_modules/@milkdown/react/src/use-get-editor.ts` (lines 41-43)

```typescript
return () => {
  editor.destroy().catch(console.error)  // <-- Triggers cleanup synchronously
}
```

The cleanup chain is synchronous: React useEffect cleanup -> editor.destroy() -> ctx.remove(editorViewCtx). The debounced callback fires 200ms later and the context is gone.

### 4. No Debounce Cancel in Destroy (VERIFIED - Critical Gap)

**File**: `node_modules/@milkdown/plugin-listener/lib/index.js` (lines 92-97)

```javascript
view: () => {
  return {
    destroy: () => {
      listeners.destroy.forEach((fn) => fn(ctx));  // <-- Only calls destroy listeners
      // NO debouncedHandler.cancel() call!
    }
  };
}
```

The `destroy` callback does NOT cancel the pending debounced handler. This is the critical bug.

### 5. Test Setup Has No Cleanup (VERIFIED)

**File**: `src/test/setup.ts`

```typescript
import '@testing-library/jest-dom'
```

The test setup has NO afterEach cleanup that waits for debounced callbacks.

## Concerns / Alternative Theories Considered

### Alternative 1: Multiple Debounce Instances?

I considered whether multiple debounce handlers could cause issues. Looking at the code:

```javascript
apply: (tr) => {
  // ...
  const handler = debounce(() => { /* ... */ }, 200);  // New debounce created each time!
  return handler();
}
```

Actually, a new `debounce` function is created on EVERY `apply` call. This means:
- Each document change creates a NEW debounce timer
- Multiple rapid edits create multiple independent timers
- ALL of these fire 200ms after their creation, regardless of unmount

This makes the race condition even MORE likely during tests with multiple changes.

### Alternative 2: Is it really just debounce, not something else async?

The analysis correctly identifies the debounce. I verified there are no other obvious async operations in the listener plugin that could cause this.

### Alternative 3: Could React Strict Mode double-mounting cause issues?

Not relevant here - the issue is unmount timing, not mount timing. And the test config uses happy-dom without StrictMode doubled effects.

## Fix Recommendation

**Recommended: Option 3 (Test Cleanup with Delay)** for immediate pragmatic fix.

**Rationale:**
- Option 1 (Fork/upstream fix) - Correct solution but too much effort for immediate fix
- Option 2 (Resilient serializers) - Hack that masks the real issue
- **Option 3 (Test delay)** - Pragmatic, minimal code change, addresses the symptom for tests
- Option 4 (Custom listener) - Over-engineered

### Proposed Implementation for Option 3

```typescript
// src/test/setup.ts
import '@testing-library/jest-dom'
import { afterEach } from 'vitest'

// Wait for Milkdown's 200ms debounced listener callbacks to complete
// before React Testing Library cleanup destroys the editor context.
// See: @milkdown/plugin-listener's 200ms debounce in apply() handler.
afterEach(async () => {
  await new Promise(resolve => setTimeout(resolve, 250))
})
```

### Long-term Recommendation

Consider opening an issue/PR on Milkdown to:
1. Store the debounce handler instance
2. Cancel it in the `destroy` callback

```javascript
// Ideal fix in @milkdown/plugin-listener
let debouncedHandler: ReturnType<typeof debounce> | null = null;

// In apply():
if (debouncedHandler) debouncedHandler.cancel();
debouncedHandler = debounce(() => { /* ... */ }, 200);
return debouncedHandler();

// In destroy():
if (debouncedHandler) debouncedHandler.cancel();
listeners.destroy.forEach((fn) => fn(ctx));
```

## Summary

The root cause analysis is **accurate and well-documented**. The 200ms debounce in `@milkdown/plugin-listener` combined with no cancellation on destroy creates a race condition where the debounced serialization callback fires after context removal. The simplest fix is adding an afterEach delay in test setup.
