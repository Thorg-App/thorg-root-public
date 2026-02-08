# DRY Fix: Generalize renderEditorAndWaitForReady Helper

## Verdict: Knowledge Duplication Found and Fixed

### What Was Duplicated

The **editor readiness protocol** -- the knowledge of "how to render `ThorgMarkdownEditor` and wait until the editor is interactive" -- was repeated in 4 places across the test file:

1. Lines 15-30: render with `TEST_CONTENT`, waitFor textbox (timeout 3000ms)
2. Lines 37-56: render with `customContent`, waitFor textbox (timeout 3000ms)
3. Lines 63-80: render with `TEST_CONTENT` + `outFactory`, waitFor textbox (timeout 3000ms)
4. Lines 92-108: `renderEditorAndWaitForReady` helper (hardcoded `INITIAL_CONTENT`)

### Why This Is Knowledge Duplication (Not Coincidental)

The question: **Would these change together or separately?**

If the editor's initialization behavior changes (e.g., the readiness signal changes from `textbox` role to something else, the timeout needs adjusting, or a new setup step is required), ALL 4 locations must change together. This is a single piece of knowledge -- the editor readiness protocol -- duplicated 4 times. Classic knowledge duplication.

### What Changed

**File**: `src/external/ThorgMarkdownEditor.test.tsx`

The existing `renderEditorAndWaitForReady` helper (which was scoped to the `GIVEN editor rendered with initial content` describe block and hardcoded `INITIAL_CONTENT`) was:

1. **Moved** to file-level scope (available to all test blocks)
2. **Generalized** to accept `inMarkdown` as a required parameter
3. **Extended** to accept optional extra props via `OptionalProps` type (supporting `outFactory` and any other `ThorgEditorProps`)
4. **Returns** a `ReadyEditorResult` containing both the `onUserEdit` mock and the `renderResult`

All 5 tests now use this single helper, eliminating the duplicated render + waitFor + timeout boilerplate.

### Lines of Duplication Removed

Approximately 30 lines of duplicated boilerplate were replaced with single-line calls to the generalized helper.

### Verification

- `npm run test:run`: All 656 tests pass (41 test files)
- `tsc --noEmit -p tsconfig.app.json`: Clean compilation (0 errors)
