# PRIVATE Implementation Notes

## Task Understanding
Send SSE events to WYSIWYG webview when `handleChangeFromNative` encounters frontmatter issues:
- `FrontmatterNotPresent`
- `FrontmatterMissingId`
- `Malformed`

## Plan

**Goal**: Notify WYSIWYG editor via SSE when native editor changes have frontmatter issues, so the webview can block edits and display a call-to-action.

**Steps**:
1. [x] Research - Understand existing event/SSE infrastructure
2. [x] Create `NativeEditorFrontmatterIssueType` enum in thorgCoreShared (for issue type discrimination)
3. [x] Create `NativeEditorFrontmatterIssueSseEvent` in thorgCoreShared (SSE event to webview)
4. [x] Add `NATIVE_EDITOR_FRONTMATTER_ISSUE` to `SseEventTypes`
5. [x] Create `NativeEditorFrontmatterIssueEvent` in thorgCore (internal event)
6. [x] Add `NativeEditorFrontmatterIssue` to `EventType` enum
7. [x] Modify `handleChangeFromNative` to emit events on failure cases
8. [x] Create `NativeEditorFrontmatterIssueSseTranslator` in thorgServer
9. [x] Add tests for the translator
10. [x] Update existing tests to verify events are emitted on failure cases
11. [x] Build and verify

## Implementation Details

### Architecture Flow
```
Native Editor Change (with frontmatter issue)
    |
    v
ThorgMarkdownEditorModelImpl.handleChangeFromNative()
    |
    v (emits)
NativeEditorFrontmatterIssueEvent (internal)
    |
    v (translated by)
NativeEditorFrontmatterIssueSseTranslator
    |
    v (broadcasts)
NativeEditorFrontmatterIssueSseEvent (to SseStreamId.ThorgMainWebview)
    |
    v
WYSIWYG Webview receives event and can:
  - Block future edits
  - Display call-to-action
```

### Test Fix
Initial test implementation used `coVerify(exactly = 0) { ... }` followed by `coVerify(exactly = 1) { capture() }` which caused verification conflicts with MockK. Fixed by:
- Using `slot<Event>()` instead of `slot<NativeEditorFrontmatterIssueEvent>()`
- Single `coVerify(exactly = 1)` that captures the event
- Type assertion using `shouldBeInstanceOf<NativeEditorFrontmatterIssueEvent>()`

## Status: COMPLETE

All steps completed. Full build passing.
