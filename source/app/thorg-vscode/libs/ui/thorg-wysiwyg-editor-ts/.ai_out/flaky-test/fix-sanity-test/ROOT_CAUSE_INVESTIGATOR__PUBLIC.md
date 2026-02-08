# Root Cause Analysis: Flaky Test "Context editorView not found"

## Summary

The flaky test error occurs because **Milkdown's listener plugin uses a 200ms debounced callback** for the `markdownUpdated` event. When tests complete and React unmounts the editor component, the debounced callback can still fire after the editor context has been destroyed, causing the "Context editorView not found" error.

## Root Cause Explanation

### The Execution Timeline

1. **Test runs**: Component renders, user interactions occur
2. **Document change**: A transaction modifies the editor's document
3. **Debounce scheduled**: `@milkdown/plugin-listener` schedules serialization with a **200ms debounce** (see line 126 of `node_modules/@milkdown/plugin-listener/lib/index.js`)
4. **Test completes**: React Testing Library unmounts the component
5. **Cleanup runs**: Milkdown's `editor.destroy()` is called (see `node_modules/@milkdown/react/src/use-get-editor.ts` line 41-43)
6. **Context cleared**: `editorViewCtx` is removed from the context container
7. **Debounced callback fires**: 200ms (or less) after step 3, the debounced handler executes
8. **Serialization fails**: The `serializer(doc)` call internally requires `editorViewCtx` (specifically at `node_modules/@milkdown/preset-commonmark/lib/index.js:465` in the paragraph `toMarkdown` runner)
9. **Error thrown**: "Context 'editorView' not found"

### Code Evidence

**1. The debounced listener in `@milkdown/plugin-listener/lib/index.js` (lines 126-142):**
```javascript
const handler = debounce(() => {
  const { doc } = tr;
  if (listeners.updated.length > 0 && prevDoc && !prevDoc.eq(doc)) {
    listeners.updated.forEach((fn) => {
      fn(ctx, doc, prevDoc);
    });
  }
  if (listeners.markdownUpdated.length > 0 && prevDoc && !prevDoc.eq(doc)) {
    const markdown = serializer(doc);  // <-- This accesses ctx.get(editorViewCtx)
    listeners.markdownUpdated.forEach((fn) => {
      fn(ctx, markdown, prevMarkdown);
    });
    prevMarkdown = markdown;
  }
  prevDoc = doc;
}, 200);  // <-- 200ms debounce!
return handler();
```

**2. The paragraph serializer in `@milkdown/preset-commonmark/lib/index.js` (lines 462-475):**
```javascript
toMarkdown: {
  match: (node) => node.type.name === "paragraph",
  runner: (state, node) => {
    const view = ctx.get(editorViewCtx);  // <-- LINE 465: This throws if context is gone
    const lastNode = view.state?.doc.lastChild;
    // ...
  }
}
```

**3. The cleanup in `@milkdown/react/src/use-get-editor.ts` (lines 41-43):**
```javascript
return () => {
  editor.destroy().catch(console.error)  // <-- This clears context synchronously
}
```

### Why It's Flaky

The test is flaky because:
- The 200ms debounce means the callback timing varies based on when document changes occurred relative to test completion
- If the test completes quickly after a document change, the debounced callback will fire after cleanup
- If the test takes longer, the debounced callback might fire before cleanup (test passes)
- Race condition between React cleanup and the lodash debounce timer

### Relationship to flushSync Warnings

The `flushSync` warnings are a separate but related issue. They occur because Milkdown's internal state updates trigger React re-renders during the component's lifecycle. While not the direct cause of the context error, they indicate that the component's lifecycle is complex and involves asynchronous operations that don't align perfectly with React's rendering model.

## Recommended Fix Approaches

### Option 1: Cancel debounced listeners on destroy (Preferred - Fix in library or fork)

Modify the listener plugin to cancel pending debounced callbacks when the editor is destroyed. This would require either:
- Forking `@milkdown/plugin-listener`
- Contributing a fix upstream to Milkdown

```javascript
// Conceptual fix in plugin-listener
const debouncedHandler = debounce(() => { /* ... */ }, 200);
// ...
view: () => ({
  destroy: () => {
    debouncedHandler.cancel();  // <-- Cancel pending debounce
    listeners.destroy.forEach((fn) => fn(ctx));
  }
})
```

### Option 2: Make serializers resilient to missing context

The paragraph serializer could catch the missing context error and handle it gracefully, but this feels like a workaround rather than a proper fix.

### Option 3: Test cleanup with delay (Workaround for tests only)

Add a small delay after each test to allow debounced callbacks to complete:

```javascript
afterEach(async () => {
  await new Promise(resolve => setTimeout(resolve, 250)); // Wait for 200ms debounce
});
```

This is a workaround, not a fix, but may be pragmatic for the test suite.

### Option 4: Custom listener plugin without debounce

Create a project-specific listener plugin that doesn't use debouncing, or uses a shorter debounce with proper cleanup. However, this adds maintenance burden.

## Conclusion

The root cause is a **debounce timing issue** in `@milkdown/plugin-listener`. The 200ms debounced callback for `markdownUpdated` can fire after the editor is destroyed during test cleanup. The proper fix is to cancel the debounced callback when the editor is destroyed, but this requires modifying the Milkdown library.

For immediate pragmatic mitigation in the test suite, adding an `afterEach` delay or using React Testing Library's `waitFor` with appropriate timeouts before cleanup could help.
