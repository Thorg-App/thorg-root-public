# Implementation Review: Fix WYSIWYG Editor Flicker on External Markdown Sync

## Overall Assessment

The implementation is clean, focused, and correctly follows the approved plan. The single production file change is minimal (~15 net lines changed), eliminates the root cause of flicker by adding a `doc.eq()` structural comparison guard before dispatching document replacements, and introduces no new dependencies. The two new tests verify the key behavioral contract. All 656 tests pass, and TypeScript compiles cleanly.

**Verdict: APPROVE**

---

## Summary of Changes

**Production** (`src/external/ThorgMarkdownEditor.tsx`):
- Replaced the `replaceAll` + `getMarkdown` approach with an inline `editor.action()` that parses incoming markdown, compares the parsed ProseMirror document against the current document using `doc.eq()`, and only dispatches the replacement transaction when the documents structurally differ.
- Removed `replaceAll` and `getMarkdown` imports from `@milkdown/utils` (confirmed no other usages).
- Added `editorViewCtx`, `parserCtx` from `@milkdown/core` and `Slice` from `@milkdown/prose/model`.

**Tests** (`src/external/ThorgMarkdownEditor.test.tsx`):
- Added `renderEditorAndWaitForReady` helper for DRY test setup.
- Added test: semantically-equivalent content (trailing whitespace) does NOT trigger `onUserEdit`.
- Added test: genuinely different content updates the editor and does NOT trigger `onUserEdit` (programmatic update guard).

---

## Code Review

### Production Code

**Correctness**: The inline action correctly mirrors the non-flush path of `replaceAll` from `@milkdown/utils`. I verified the source of `replaceAll` -- the dispatch logic (`state.tr.replace(0, state.doc.content.size, new Slice(newDoc.content, 0, 0))`) is an exact match. The `doc.eq()` guard is placed before the dispatch, and the `isProgrammaticUpdate` flag is correctly scoped to only activate when a dispatch actually happens.

**`isProgrammaticUpdate` flag timing**: Correct. The flag is set to `true` synchronously before `view.dispatch()`, and reset via `queueMicrotask` after -- this ensures the `markdownUpdated` listener (which fires synchronously during dispatch) sees the flag as `true`. The microtask reset ensures it is cleared after the listener chain completes. This matches the existing pattern.

**Echo-skip preservation**: The `lastEmittedMarkdown` check at lines 167-169 remains untouched and still short-circuits before the `editor.action()` call. Correct.

**Null guard**: `if (!newDoc) return;` at line 177 handles the case where the parser fails. This mirrors `replaceAll`'s behavior.

**Import cleanup**: Both `replaceAll` and `getMarkdown` were removed, and the entire `@milkdown/utils` import line was removed. Confirmed via grep that neither symbol is used elsewhere in the file.

### Test Code

**BDD structure**: Tests follow the GIVEN/WHEN/THEN pattern consistent with the project's testing standards and existing tests in the file.

**DRY**: The `renderEditorAndWaitForReady` helper eliminates the repeated render + waitFor boilerplate. Good.

**Type safety**: The helper uses `Mock<(edit: UserEdit) => void>` for the `onUserEdit` parameter type. This is type-safe and explicit.

**Test coverage**: The two new tests verify the two key behavioral paths:
1. Semantically-equivalent content (whitespace-only) -> no dispatch, no `onUserEdit`.
2. Genuinely different content -> editor updates, no `onUserEdit` (programmatic update).

---

## CRITICAL Issues

None.

---

## IMPORTANT Issues

None.

---

## Suggestions (Non-Blocking)

### 1. Consider extracting the DRY helper to cover pre-existing tests

The three pre-existing tests all repeat the same render-and-wait-for-textbox pattern. The new `renderEditorAndWaitForReady` helper could be generalized (accepting `inMarkdown` as a parameter) and used by all tests, eliminating ~30 lines of duplication across the file. This is non-blocking since the duplication is pre-existing and not introduced by this change.

### 2. Plan noted a third test case that was not implemented

The plan mentioned a third test: "GIVEN editor with initial content WHEN inMarkdown is identical string THEN no dispatch occurs" (testing the `lastEmittedMarkdown` echo-skip path). The implementor did not add this test. While the echo-skip path is preserved and the existing behavior is well-understood, a regression test for this path would add confidence. Non-blocking since the code path is unchanged.

### 3. Playwright visual verification

Per CLAUDE.md, Playwright should be used for UI-related changes. The implementor noted that no Playwright infrastructure exists in this project and deferred visual verification. This is reasonable given the change is behavioral (preventing unnecessary DOM operations) rather than visual (no new UI elements). The unit tests prove the `doc.eq()` guard works. However, a manual verification via `npm run dev` with the dev bootstrap app would be valuable to confirm the flicker is eliminated in practice.

---

## Documentation Updates Needed

None. The change is self-contained within the implementation file and tests. The component interface contract (`inMarkdown` / `onUserEdit` / `UserEdit`) is unchanged.
