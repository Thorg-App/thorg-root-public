# Implementation Plan: Fix WYSIWYG Editor Flicker on External Markdown Sync

## 1. Problem Understanding

**Goal**: Eliminate visible flicker in the WYSIWYG editor when `inMarkdown` prop updates arrive with semantically-equivalent content (e.g., whitespace-only changes in the raw markdown editor).

**Root Cause**: The current code calls `replaceAll(inMarkdown)` which destroys and recreates the entire ProseMirror document, causing DOM reconciliation that destroys NodeViews (mermaid diagrams, wiki links). The existing string comparison (`getMarkdown() === inMarkdown`) fails because the serializer normalizes whitespace, so raw markdown with trailing spaces differs from the serialized form even though the parsed documents are identical.

**Approach**: Replace the `replaceAll` call with an inline `editor.action()` that parses `inMarkdown`, compares the parsed doc with the current doc using ProseMirror's structural `doc.eq()`, and only dispatches the replacement transaction if the documents actually differ. This is the Pareto-optimal solution: ~10 lines changed, zero new dependencies, eliminates flicker for all semantically-equivalent content updates.

**Constraints**:
- No new npm dependencies
- Must preserve existing behavior for genuine content changes
- Must preserve the `isProgrammaticUpdate` flag pattern
- Must preserve the `lastEmittedMarkdown` echo-skip pattern

---

## 2. Code Changes

### 2.1 File: `src/external/ThorgMarkdownEditor.tsx`

This is the **only production file** that needs modification.

#### 2.1.1 Import Changes (line 2)

**Before** (line 2):
```typescript
import { Editor, rootCtx, defaultValueCtx, remarkStringifyOptionsCtx } from '@milkdown/core';
```

**After**:
```typescript
import { Editor, rootCtx, defaultValueCtx, remarkStringifyOptionsCtx, editorViewCtx, parserCtx } from '@milkdown/core';
```

**Add new import** (after line 6):
```typescript
import { Slice } from '@milkdown/prose/model';
```

**Remove from line 6** -- `replaceAll` and `getMarkdown` are no longer needed:

**Before** (line 6):
```typescript
import { replaceAll, getMarkdown } from '@milkdown/utils';
```

**After**:
```typescript
import { getMarkdown } from '@milkdown/utils';
```

**Note**: `getMarkdown` may still be needed elsewhere or for future use. If it is only used in the removed `useEffect` block, remove it entirely. Check: `getMarkdown` is ONLY used on line 171 in the `useEffect` being modified. The implementor should verify this and remove the import if confirmed.

> **Decision**: Remove `replaceAll` from the import. Keep `getMarkdown` ONLY if it is used elsewhere. If not, remove it too. The implementor should do a quick search.

#### 2.1.2 useEffect Replacement (lines 160-180)

**Before**:
```typescript
  useEffect(() => {
    if (loading) return;

    const editor = getEditor();
    if (!editor) return;

    // Skip if this is an echo of our own edit
    if (inMarkdown === lastEmittedMarkdown.current) {
      return;
    }

    const currentMarkdown = editor.action(getMarkdown());
    if (currentMarkdown === inMarkdown) return;

    isProgrammaticUpdate.current = true;
    editor.action(replaceAll(inMarkdown));
    // Reset flag after microtask queue flushes to ensure listener has fired
    queueMicrotask(() => {
      isProgrammaticUpdate.current = false;
    });
  }, [inMarkdown, loading, getEditor]);
```

**After**:
```typescript
  useEffect(() => {
    if (loading) return;

    const editor = getEditor();
    if (!editor) return;

    // Skip if this is an echo of our own edit
    if (inMarkdown === lastEmittedMarkdown.current) {
      return;
    }

    // Parse incoming markdown and compare at the ProseMirror document level.
    // This eliminates flicker from whitespace-only changes that produce
    // structurally identical documents (e.g., trailing spaces, extra newlines).
    editor.action((ctx) => {
      const view = ctx.get(editorViewCtx);
      const parser = ctx.get(parserCtx);
      const newDoc = parser(inMarkdown);
      if (!newDoc) return;

      // Skip if documents are structurally identical.
      // doc.eq() performs deep recursive comparison of node types, attributes,
      // marks, and text content -- normalizing away whitespace differences.
      if (view.state.doc.eq(newDoc)) return;

      // Documents differ: apply the update (mirrors replaceAll internals)
      isProgrammaticUpdate.current = true;
      const { state } = view;
      view.dispatch(
        state.tr.replace(0, state.doc.content.size, new Slice(newDoc.content, 0, 0))
      );
      queueMicrotask(() => {
        isProgrammaticUpdate.current = false;
      });
    });
  }, [inMarkdown, loading, getEditor]);
```

**Key differences from the old code**:
1. Removed the string-level `getMarkdown() === inMarkdown` comparison (unreliable due to serializer normalization)
2. Replaced `replaceAll(inMarkdown)` with an inline action that replicates `replaceAll`'s internals but adds a `doc.eq()` guard before dispatching
3. The `isProgrammaticUpdate` flag is now set INSIDE the action callback, only when a dispatch actually happens (more correct -- previously it was set even if the string comparison would have prevented the dispatch)
4. Single parse operation (no double-parse: we parse once, compare, then use the same parsed doc for the dispatch)

---

## 3. Implementation Phases

### Phase 1: Modify ThorgMarkdownEditor.tsx

**Goal**: Add the `doc.eq()` guard to prevent unnecessary `replaceAll` calls.

**Steps**:
1. Add `editorViewCtx` and `parserCtx` to the `@milkdown/core` import
2. Add `import { Slice } from '@milkdown/prose/model';`
3. Remove `replaceAll` from the `@milkdown/utils` import
4. Search for any other uses of `getMarkdown` in the file -- if none remain after the `useEffect` change, remove it from the import too
5. Replace the `useEffect` block (lines 160-180) with the new implementation

**Verification**: `npm run build` passes (type-check + bundle).

### Phase 2: Add Unit Tests

**Goal**: Verify the `doc.eq()` guard behavior via integration tests.

**File**: `src/external/ThorgMarkdownEditor.test.tsx` (extend existing file)

**Test Cases** (add to existing test file):

1. **GIVEN editor with initial content WHEN inMarkdown changes to semantically-equivalent content (e.g., trailing whitespace added) THEN onUserEdit is NOT called**
   - Render editor with `"# Hello\n\nWorld.\n"`
   - Wait for editor to be ready
   - Rerender with `"# Hello\n\nWorld. \n"` (trailing space added)
   - Wait sufficient time for any potential update cycle
   - Assert `onUserEdit` was NOT called (no spurious edit emission)

2. **GIVEN editor with initial content WHEN inMarkdown changes to genuinely different content THEN the editor updates**
   - Render editor with `"# Hello\n\nWorld.\n"`
   - Wait for editor to be ready
   - Rerender with `"# Hello\n\nChanged content.\n"`
   - Wait for the new content to appear
   - Assert `screen.getByText('Changed content.')` is in the document

3. **GIVEN editor with initial content WHEN inMarkdown is identical string THEN no dispatch occurs**
   - This tests the `lastEmittedMarkdown` echo-skip path (existing behavior, but good to have a regression test)

**Testing approach**: Use `rerender` from React Testing Library. Since the `useEffect` runs on `inMarkdown` change, rerendering with new props will trigger the logic path.

**Important**: These tests run in `happy-dom` which provides a DOM implementation. Milkdown should create a functional ProseMirror instance. The existing tests prove this works (they render content and query the DOM).

### Phase 3: Playwright Visual Test

**Goal**: Visually confirm no flicker occurs when the raw markdown changes with whitespace-only differences.

**Context**: The project does not currently have a Playwright configuration. The CLAUDE.md requires Playwright for visual changes. The implementor should:

1. **Setup**: Use the dev bootstrap (`npm run dev`) which provides a side-by-side VSCode emulator and WYSIWYG editor
2. **Manual verification approach** (if no Playwright config exists):
   - Start the dev server
   - In the left (VSCode emulator) panel, add trailing spaces to lines
   - Observe the right (WYSIWYG) panel for flicker
   - Take a screenshot before/after to confirm stability
3. **Automated Playwright test** (if Playwright is set up or can be added):
   - Navigate to `localhost:5173` (dev server)
   - Wait for editor to render
   - Take screenshot of WYSIWYG panel (baseline)
   - Click into the VSCode emulator textarea
   - Add trailing spaces to a line (semantically equivalent change)
   - Take screenshot of WYSIWYG panel (should be identical -- no flicker/rerender)
   - Compare screenshots for visual regression

**Note**: Given no existing Playwright config, the implementor should discuss with the user whether to add Playwright infrastructure or whether manual visual verification with screenshots is sufficient for this change.

### Phase 4: Run Full Test Suite & Build

**Goal**: Confirm nothing is broken.

**Steps**:
1. `npm run test:run` -- all vitest tests pass
2. `npm run build` -- type-check and bundle succeed
3. `npm run lint` -- no lint errors introduced

---

## 4. Technical Considerations

### Why `doc.eq()` is Reliable

- Both the current document and the freshly parsed document use the same ProseMirror schema (obtained from the same Milkdown editor context)
- `Node.eq()` compares: node type (reference equality on `NodeType` from same schema), attributes (deep value equality via `compareDeep`), marks (`Mark.sameSet`), text content (string equality), and child structure (recursive `Fragment.eq`)
- Custom nodes (wiki-link, transclusion, mermaid) all use primitive attribute values (`string`), which `compareDeep` handles correctly
- The parser pipeline is deterministic: same markdown + same remark plugins + same schema = same parsed document

### Performance

- **Added cost per inMarkdown change**: One `parser()` call (~1-5ms) + one `doc.eq()` traversal (~sub-ms for typical notes)
- **Saved cost when content is equivalent**: Avoids the ~50-200ms flicker from full DOM reconciliation
- **Net effect**: Significant improvement for the common case (sync echo, whitespace changes), negligible overhead for genuine changes

### `isProgrammaticUpdate` Flag Placement

The flag is now set inside the `editor.action()` callback, right before `view.dispatch()`. This is more correct than before: previously, if the string comparison `getMarkdown() === inMarkdown` returned `true`, the flag would still be set to `true` (it was set on line 174 before the `replaceAll` on line 175, and the early return was on line 172). Actually, re-reading the old code: the early return on line 172 happens before line 174, so this was already correct. However, the new approach is still better because the flag is only set when a dispatch actually happens.

### Edge Cases

1. **Parser returns `null`**: Guarded with `if (!newDoc) return;` -- matches `replaceAll` behavior
2. **Empty document**: `Fragment.eq` handles this correctly (checks `content.length` first)
3. **Custom node attrs**: All custom nodes use primitive string attrs; `compareDeep` handles these
4. **Mark ordering**: ProseMirror normalizes mark order by spec priority; `Mark.sameSet` handles this

---

## 5. Testing Strategy Summary

| Test Type | What It Verifies | File |
|-----------|-----------------|------|
| Unit (vitest) | Semantically-equivalent inMarkdown does NOT trigger update | `ThorgMarkdownEditor.test.tsx` |
| Unit (vitest) | Genuinely different inMarkdown DOES update editor content | `ThorgMarkdownEditor.test.tsx` |
| Unit (vitest) | Echo of own edit is still skipped (regression) | `ThorgMarkdownEditor.test.tsx` |
| Visual (Playwright/manual) | No visible flicker when whitespace changes in raw editor | Dev bootstrap app |
| Build verification | Type-check passes, bundle succeeds | `npm run build` |
| Full suite | No regressions in existing tests | `npm run test:run` |

---

## 6. Risk Mitigation

| Risk | Likelihood | Mitigation |
|------|-----------|------------|
| `doc.eq()` returns false for semantically-identical content | Very Low | Parser is deterministic with same schema. Custom nodes use primitive attrs. If discovered, fall back to adding `getMarkdown()` normalization as secondary check. |
| `doc.eq()` returns true for semantically-different content | Impossible | `eq()` is a structural deep comparison. If attributes or text differ, it returns false. |
| Performance regression for large documents | Low | `doc.eq()` is O(n) but with very low constant factor. For typical PKM notes (<1000 nodes), sub-millisecond. Only becomes relevant for 10K+ node documents, which are rare in PKM. |
| Breaking change in Milkdown's `parserCtx`/`editorViewCtx` API | Very Low | These are core stable APIs exported since Milkdown v7. The project already depends on these packages. |

---

## 7. Open Questions / Decisions for Implementor

1. **`getMarkdown` import**: After removing its usage from the `useEffect`, check if it's used anywhere else in the file. If not, remove the import entirely to keep the import section clean. (Quick grep confirms it's only used on line 171.)

2. **Playwright setup**: The project doesn't have Playwright configured. Discuss with the user whether to:
   - (a) Add Playwright config and an automated visual test (more infrastructure, but follows CLAUDE.md guidance)
   - (b) Perform manual visual verification using the dev bootstrap app and document with screenshots
   - (c) Defer Playwright to a separate task and just verify manually for now

3. **Comment verbosity**: The new `useEffect` includes explanatory comments about why `doc.eq()` works. The implementor should calibrate comment density to match the project's style (the existing code has moderate commenting).
