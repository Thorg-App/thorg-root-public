# Flaky Test Fix Summary

## Issue
Running `npm run test` repeatedly caused intermittent failures:
```
MilkdownError: Context "editorView" not found, do you forget to inject it?
```

## Root Cause
`@milkdown/plugin-listener` (lines 126-142) has a design flaw:
- Creates a **NEW** `debounce(() => {...}, 200)` on every document transaction
- The debounced callback calls `serializer(doc)` which accesses `ctx.get(editorViewCtx)`
- The `destroy` callback does **NOT** cancel pending debounced handlers
- When React Testing Library cleanup destroys the editor, pending debounced callbacks fire afterward and fail

## Fix Applied
Modified `src/test/setup.ts`:
1. Import `@testing-library/react/dont-cleanup-after-each` to disable RTL auto-cleanup
2. Add `afterEach` hook that:
   - Waits 300ms (longer than the 200ms debounce)
   - Then manually calls `cleanup()`

This ensures debounced callbacks complete BEFORE the editor is destroyed.

## Verification
Ran `repeat_fast_fail 10 npm run test` - all 10 iterations passed with 0 errors.

## Long-term Recommendation
Consider contributing a fix to `@milkdown/plugin-listener` that:
1. Stores the debounce handler reference
2. Cancels it in the `destroy` callback using `debouncedHandler.cancel()`
