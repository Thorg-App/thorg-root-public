# Implementation Review - Private Notes

## Verification Steps Performed

1. Read the plan, research, and implementor output documents.
2. Read the full production file (`ThorgMarkdownEditor.tsx`) and test file (`ThorgMarkdownEditor.test.tsx`).
3. Reviewed the git diff (`master...fix-flicker`) to see exactly what changed.
4. Verified the `replaceAll` source from `@milkdown/utils` -- confirmed the implementation's dispatch logic is an exact match of the non-flush path.
5. Ran the specific test file -- 5/5 pass.
6. Ran the full test suite -- 656/656 pass, 41 test files.
7. Ran TypeScript compilation (`tsc --noEmit`) -- passes cleanly.
8. Confirmed `replaceAll` and `getMarkdown` have no remaining usages via grep.
9. Verified the commit history -- single clean commit.

## Detailed Analysis

### What I checked carefully

**Flag timing correctness**: The `isProgrammaticUpdate` flag is set synchronously before `view.dispatch()` and cleared via `queueMicrotask`. The `markdownUpdated` listener fires synchronously during `view.dispatch()` (ProseMirror dispatches are synchronous). So the listener WILL see `isProgrammaticUpdate.current === true` and correctly skip emitting `onUserEdit`. The `queueMicrotask` reset fires after the synchronous dispatch chain completes. This is correct.

**Race condition potential**: Could `inMarkdown` change between the useEffect firing and the `editor.action()` executing? No -- `editor.action()` is synchronous (it calls the callback immediately with the context). The `inMarkdown` value is captured in the closure at useEffect execution time.

**`doc.eq()` reliability for custom nodes**: The research document explains that `doc.eq()` uses `compareDeep` for attributes (handles primitive string attrs used by wiki-link, transclusion, mermaid) and `Mark.sameSet` for marks. Since both documents are parsed using the same schema instance, `NodeType` reference equality holds. I am satisfied this is correct.

### What I did NOT deeply verify

- Whether `parser(inMarkdown)` can return a document with a different top-level structure than `view.state.doc` in edge cases (e.g., empty string input). The null guard handles `!newDoc`, but there could be cases where `newDoc` exists but has a different top-level node type. However, this would be a genuine content difference, so `doc.eq()` would correctly return `false` and the dispatch would proceed. No risk here.

- Whether the `Slice(newDoc.content, 0, 0)` construction behaves identically to how ProseMirror/Milkdown would construct it internally. Verified by reading the `replaceAll` source -- it uses the exact same `new Slice(doc.content, 0, 0)` pattern.

### Test quality assessment

The two new tests are good but have a minor limitation: they test the **behavioral outcome** (onUserEdit not called, content updated) rather than directly verifying `doc.eq()` was the mechanism. This is actually the correct testing approach per project guidelines ("Test behavior and outcomes, not internal state"). If someone changes the implementation to use a different deduplication mechanism that achieves the same behavior, the tests would still pass.

The `waitFor` with `{ timeout: 1000 }` in the whitespace-equivalent test is a reasonable approach to let async effects settle. It is not a "blind delay" (prohibited by project standards) -- it's a `waitFor` that polls for a condition and has a timeout as a safety net.

### Items I considered flagging but decided not to

1. **No `@milkdown/utils` import line remaining**: The entire import line was removed since both `replaceAll` and `getMarkdown` were the only imports. This is cleaner than leaving an empty import. Correct decision.

2. **Comment density**: The implementor kept a single two-line comment explaining the "why" of the `doc.eq()` guard. This is appropriate -- not too verbose, not too sparse.

3. **Missing third test from plan**: The plan suggested testing the echo-skip path (`lastEmittedMarkdown`). The implementor omitted it. This is acceptable because the echo-skip code path is completely unchanged -- no lines were added, modified, or removed in that section. Adding a regression test would be nice but is not required for this change.
