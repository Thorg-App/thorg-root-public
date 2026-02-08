# Planner Private Notes: Fix Flicker

## Verified Import Paths

- `editorViewCtx` -- exported from `@milkdown/core` via `internal-plugin/atoms.d.ts` -> `internal-plugin/index.d.ts` -> `index.d.ts`. Confirmed: `SliceType<EditorView, "editorView">`.
- `parserCtx` -- exported from `@milkdown/core` via `internal-plugin/parser.d.ts`. Confirmed: `SliceType<Parser, "parser">`.
- `Slice` -- from `@milkdown/prose/model` which re-exports `prosemirror-model`. Confirmed: `declare class Slice` exists in `prosemirror-model/dist/index.d.ts` line 391. Already used in the project: `mermaidNavigationPlugin.ts` imports `ResolvedPos` from `@milkdown/prose/model`.

## `getMarkdown` Usage Analysis

Searched the file: `getMarkdown` appears ONLY on line 171 in the `useEffect` block being replaced. After the change, it should be removed from the import on line 6. The import line should become either empty (if `replaceAll` is also removed) or just be removed entirely.

Actually, let me re-check: line 6 is `import { replaceAll, getMarkdown } from '@milkdown/utils';`. After the change:
- `replaceAll` -- no longer needed (we inline the dispatch logic)
- `getMarkdown` -- no longer needed (we use `doc.eq()` instead of string comparison)

**Action**: Remove the entire `import { replaceAll, getMarkdown } from '@milkdown/utils';` line.

Wait -- let me verify `@milkdown/utils` isn't imported elsewhere in the file for other utilities. Checking line 6 is the only import from `@milkdown/utils`. Confirmed.

## `replaceAll` Internal Match

Verified that our replacement code exactly mirrors `replaceAll`'s internals from `node_modules/@milkdown/utils/lib/index.js` lines 517-531:
```javascript
function replaceAll(markdown, flush = false) {
  return (ctx) => {
    const view = ctx.get(editorViewCtx);
    const parser = ctx.get(parserCtx);
    const doc = parser(markdown);
    if (!doc) return;
    if (!flush) {
      const { state: state2 } = view;
      return view.dispatch(
        state2.tr.replace(0, state2.doc.content.size, new Slice(doc.content, 0, 0))
      );
    }
    // flush mode... (we don't use flush)
  };
}
```

Our code does exactly the same thing but adds the `doc.eq()` guard before the dispatch. The `flush` parameter defaults to `false` and we never used it, so we only need the non-flush path.

## Test Setup Considerations

- Vitest uses `happy-dom` environment (not jsdom)
- `globals: true` -- `describe`, `it`, `expect` are global (but existing tests still import them from vitest)
- Setup file: `src/test/setup.ts` handles cleanup with a delay for Milkdown's debounced listeners
- Existing tests wait up to 3000ms for editor initialization (`{ timeout: 3000 }`)
- Tests use `@testing-library/react` with `render`, `screen`, `waitFor`

For the rerender test, we'll need to use the `rerender` function returned by RTL's `render()`:
```typescript
const { rerender } = render(<ThorgMarkdownEditor ... />);
// ... wait for editor
rerender(<ThorgMarkdownEditor inMarkdown={newMarkdown} ... />);
```

## Playwright Status

No Playwright configuration exists in this project. The `package.json` has no playwright scripts or dependencies. Only `node_modules/cytoscape/playwright.config.js` exists (from a transitive dependency). The CLAUDE.md says "You MUST use playwright when making UI related changes" but this is a behavior change (preventing unnecessary DOM updates), not a visual change per se. The implementor should flag this to the user.

## Risk: Testing `doc.eq()` in happy-dom

The vitest tests run in happy-dom, not a real browser. ProseMirror creates a DOM structure via happy-dom. The `doc.eq()` comparison happens at the ProseMirror model level (pure JS data structures), not at the DOM level, so it should work correctly in happy-dom. The real question is whether the Milkdown parser produces correct ProseMirror documents in happy-dom -- and the existing tests prove this works (they render content and query for specific text).

## Timing of isProgrammaticUpdate Reset

The `queueMicrotask` approach for resetting `isProgrammaticUpdate` is preserved from the original code. This ensures the listener (which fires synchronously from the transaction dispatch) sees `isProgrammaticUpdate.current === true` and ignores the programmatic update. The microtask runs after the synchronous listener callbacks complete.

In the new code, this flag is set inside the `editor.action()` callback, which is also synchronous. The sequence is:
1. `isProgrammaticUpdate.current = true` (synchronous)
2. `view.dispatch(...)` (synchronous, triggers listener synchronously)
3. Listener checks `isProgrammaticUpdate.current` -> true -> ignores
4. `queueMicrotask(...)` scheduled
5. `editor.action()` returns
6. Microtask runs: `isProgrammaticUpdate.current = false`

This is correct and matches the previous behavior.
