# Plan Review: Phase 03 - VSCode Integration

## Executive Summary

The plan is well-structured and largely follows codebase patterns. However, there are **two critical issues**: (1) the task spec recommends a separate client but the plan extends `MarkdownEditorThorgServerClient` without strong justification, and (2) the proposed file location deviates from the task spec's guidance. Both decisions need alignment. The testing strategy lacks integration test coverage which is important for a client-server feature.

---

## Critical Issues (BLOCKERS)

### 1. Client Architecture Deviation from Task Spec

**Issue:** The task spec suggests creating a **separate** `WikiLinkAutoCompletionClient.ts` at `thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/WikiLinkAutoCompletionClient.ts`. The plan instead extends `MarkdownEditorThorgServerClient`.

**Impact:**
- The task spec provides implementation guidance that should be followed unless there's a compelling reason not to
- The existing `MarkdownEditorThorgServerClient` is focused on **editor synchronization** (native/webview change broadcasts), not feature operations like auto-completion
- Adding auto-completion to this client violates SRP - mixing sync operations with feature operations

**Recommendation:**
Follow the task spec approach - create a separate `WikiLinkAutoCompletionClient` interface and implementation. This keeps concerns separated and follows the existing pattern where different clients handle different domains (e.g., `VaultThorgServerClient`, `DevThorgServerClient`, `ThorgSSEClient`).

### 2. File Location Deviation

**Issue:** The plan places `WikiLinkCompletionProvider.ts` at `thorg-vscode/src/vscode/editor/wikiLink/`. The task spec places it at `thorg-vscode/src/features/wikiLink/`.

**Impact:**
- The `editor/` directory currently contains only editor state/actions utilities (`EditorActionsVSC.ts`, `EditorStateVSC.ts`, `FileOpenerVSC.ts`)
- A completion provider is a **feature**, not an editor utility
- `features/` would be a more appropriate grouping for this type of functionality

**Recommendation:**
Follow the task spec and place under `src/features/wikiLink/` or under `src/vscode/wikiLink/` to match VSCode layer patterns. Alternatively, create `src/vscode/completion/` if multiple completion providers are anticipated.

---

## Major Concerns

### 3. Missing Integration Test Strategy

**Concern:** The testing strategy only covers unit tests and manual E2E testing. No integration tests for the TypeScript client.

**Why:** TypeScript client tests should verify end-to-end integration works, including error cases. The codebase clearly states: "Heavy logic testing belongs in Kotlin integration tests. TypeScript client tests should verify end-to-end integration works."

**Suggestion:** Add integration test using `IntegFactory.integServerProvider.getServerClient()` pattern as mentioned in the CLAUDE.md. Location should be `thorg-core-ts/src/core/thorgClient/` where integration tests live.

### 4. Incorrect Endpoint Path in Task Spec

**Concern:** The task spec shows endpoint path as `wiki-link-completions` but the actual server endpoint is `/auto-complete`.

**Why:** Server code confirms: `ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.Suffix.AUTO_COMPLETE = "/auto-complete"`. Full path is `/vsc/api/per-view/active-markdown-editor/auto-complete`.

**Suggestion:** The PLAN correctly uses `/auto-complete`. Document this discrepancy with the spec for clarity.

### 5. sortText Handling

**Concern:** The task spec code sample uses `item.noteName` for sortText, which would sort alphabetically. The PLAN correctly identifies using zero-padded index to preserve server ordering.

**Why:** Server returns results in relevance order. Using noteName would destroy this ordering.

**Suggestion:** The PLAN's approach is correct. Keep the zero-padded index approach.

---

## Simplification Opportunities (PARETO)

### 6. ThorgClientProvider vs Direct Client Injection

**Current:** Provider uses `thorgClientProvider.isClientReady()` then `thorgClientProvider.getClientOrThrow()`.

**Simpler Alternative:** Since the completion provider needs to handle "no client" gracefully anyway (return empty array), the two-step check is reasonable. No change needed.

### 7. Trigger Character

**Current:** Plan proposes `[` as trigger character.

**Observation:** This is correct and minimal. CTRL+space always works as fallback.

---

## Minor Suggestions

### 8. Naming Consistency

The Kotlin API uses `WikiLinkAutoCompleteApiRequest` while the task spec uses `WikiLinkAutoCompletionRequest` (note the difference in `Completion` vs `AutoComplete`). The plan should use the Kotlin naming for consistency.

### 9. Error Handling - Consider Logging Level

The plan uses `out.warn()` for all errors. Consider using `out.debug()` for expected scenarios (like network timeouts during rapid typing) to avoid log noise.

### 10. maxResults Parameter

The plan mentions `maxResults: 20` as default but the Kotlin API already defaults to 20. Consider whether to pass it explicitly or let the server default handle it. Explicit is clearer.

---

## Strengths

1. **Correct Architecture Diagram**: The layered architecture visualization clearly shows the data flow
2. **Comprehensive Query Extraction Logic**: The regex `/\[\[([^\]]*?)$/` with test cases is well-documented
3. **Error Handling Strategy**: Properly catches all errors and returns empty array (never throws)
4. **Server Availability Handling**: Correctly checks `isClientReady()` before calling
5. **CompletionItem Mapping**: Correct use of `CompletionItemKind.Reference`, vault in detail, title in documentation
6. **Acceptance Criteria Checklist**: Comprehensive and matches task spec
7. **Risk Mitigation Table**: Identifies real risks with sensible mitigations

---

## Verdict

- [ ] APPROVED
- [ ] APPROVED WITH MINOR REVISIONS
- [x] NEEDS REVISION
- [ ] REJECTED

**Required Changes Before Approval:**
1. Align client architecture with task spec (separate client) or provide compelling justification for deviation
2. Align file location with task spec guidance
3. Add integration test strategy

**Optional Improvements:**
- Naming consistency with Kotlin types
- Log level considerations
