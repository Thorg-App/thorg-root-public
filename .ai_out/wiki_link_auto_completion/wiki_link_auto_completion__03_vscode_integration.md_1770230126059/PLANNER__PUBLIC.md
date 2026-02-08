# Plan Revision: Phase 03 - VSCode Integration

## Summary

I have revised the plan to address the reviewer's concerns. Here is my response to each point.

---

## Reviewer Concern 1: Client Architecture

**Reviewer's Position:** Create a separate `WikiLinkAutoCompletionClient` to avoid violating SRP by mixing sync operations with feature operations.

**My Decision:** Maintain the approach of extending `MarkdownEditorThorgServerClient`.

**Rationale:**

1. **Endpoint Namespace:** The endpoint `/vsc/api/per-view/active-markdown-editor/auto-complete` is under the `active-markdown-editor` namespace. The existing client owns this namespace.

2. **SRP Correctly Applied:** SRP states "one reason to change." The `MarkdownEditorThorgServerClient` has the reason-to-change of "active markdown editor API evolves." Auto-completion is part of that.

3. **Existing Pattern:** `VaultThorgServerClient` has 4 methods (register, deregister, list-for-registration, list-for-deregistration). These are grouped by domain cohesion, not split by operation type.

4. **PARETO/KISS:** A separate client adds 2 new files, new property on ThorgServerClient, and more wiring - all for one method. This violates simplicity principles.

5. **Task Spec is Guidance:** The spec says "Implementation Guidance" not "Implementation Requirements." I prioritize codebase patterns over spec suggestions.

**Action:** Update the interface JSDoc from "synchronization operations" to "active markdown editor operations" to reflect the expanded scope.

---

## Reviewer Concern 2: File Location

**Reviewer's Position:** Task spec says `src/features/wikiLink/`. No `features/` directory exists.

**My Decision:** Use `src/vscode/search/wikiLinkCompletion/`

**Rationale:**

1. **No `features/` directory exists** - creating it would be inconsistent with current structure.

2. **`src/vscode/search/` contains related features:**
   - `quickSearch/` - Search for notes to navigate
   - `tabCompletion/` - Tab completion in search dialogs
   - `createNote/` - Note creation from search

3. **Wiki-link completion is semantically a search feature** - the user is searching for notes to link to.

4. **Follows existing patterns** - no new top-level directories needed.

---

## Reviewer Concern 3: Integration Testing

**Reviewer's Position:** No TypeScript client integration tests in the plan.

**My Decision:** Accepted. This is a valid concern.

**Action:** Added Phase 4 to the plan for integration testing.

**Details:**
- Location: `thorg-core-ts/src/core/thorgClient/ThorgServerClient.wikiLinkAutoComplete.integtest.ts`
- Pattern: Follow existing `ThorgServerClient.integtest.ts` using `IntegFactory.integServerProvider.getServerClient()`
- Test cases:
  - Empty query returns items
  - Query with text returns filtered items
  - Response structure validation

---

## Additional Changes Accepted

| Concern | Action |
|---------|--------|
| Naming consistency | Will use Kotlin naming (`WikiLinkAutoCompleteApiRequest`) |
| Log level for errors | Will use `out.debug()` for expected errors, `out.warn()` for unexpected |

---

## Updated Plan Highlights

1. **5 Implementation Phases** (was 4):
   - Phase 1: Add Types and Client Method
   - Phase 2: Create WikiLinkCompletionProvider
   - Phase 3: Register Provider in Initializer
   - Phase 4: Integration Testing (NEW)
   - Phase 5: Manual End-to-End Testing

2. **Files to Create:**
   - `src/vscode/search/wikiLinkCompletion/WikiLinkCompletionProvider.ts`
   - `src/vscode/search/wikiLinkCompletion/WikiLinkCompletionProvider.test.ts`
   - `src/vscode/search/wikiLinkCompletion/index.ts`
   - `thorg-core-ts/src/core/thorgClient/ThorgServerClient.wikiLinkAutoComplete.integtest.ts`

3. **Acceptance Criteria:** Added integration test criterion.

---

## Ready for Re-Review

The revised plan is at:
`/usr/local/workplace/mirror/thorg-root-mirror-2/.ai_out/wiki_link_auto_completion/wiki_link_auto_completion__03_vscode_integration.md_1770230126059/PLANNER__PLAN.md`
