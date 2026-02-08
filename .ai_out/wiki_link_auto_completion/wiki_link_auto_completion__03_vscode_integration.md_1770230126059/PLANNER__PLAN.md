# Phase 03: VSCode Integration - Implementation Plan (Revised)

## Problem Understanding

### Goal
Connect VSCode to the wiki-link auto-completion server endpoint (Phase 02), enabling users to trigger completions with CTRL+space when typing `[[` in markdown files.

### Constraints
- Must follow existing codebase patterns (client interface + implementation, provider registration)
- Types must match Kotlin definitions via `@thorg/kotlin-core-shared`
- Server may not be ready during provider invocation - must handle gracefully
- Must work across all registered vaults

### Assumptions
- Phase 02 is complete: server endpoint exists at `vsc/api/per-view/active-markdown-editor/auto-complete`
- Kotlin JS types are already exported via `@OmniExport` annotation
- Extension context is available for provider registration

---

## High-Level Architecture

```
+--------------------------------------------------+
| VSCode Extension Layer (src/)                     |
|   WikiLinkCompletionProvider                      |
|     - Implements vscode.CompletionItemProvider    |
|     - Extracts query from [[query context         |
|     - Converts server items to VSCode items       |
+--------------------------------------------------+
                        |
                        | uses
                        v
+--------------------------------------------------+
| Core Shared Layer (thorg-core-shared-ts)          |
|   MarkdownEditorThorgServerClient (extended)      |
|     - getWikiLinkAutoCompletions() method         |
|                                                   |
|   MarkdownEditorThorgServerClientImpl             |
|     - HTTP POST to /auto-complete endpoint        |
+--------------------------------------------------+
                        |
                        | HTTP POST
                        v
+--------------------------------------------------+
| Thorg Server (Kotlin)                             |
|   MarkdownEditorAutoCompleteController            |
|     - POST /vsc/api/per-view/active-markdown-     |
|       editor/auto-complete                        |
+--------------------------------------------------+
```

---

## Key Decision: Client Architecture

### Decision: Extend `MarkdownEditorThorgServerClient`

**Reviewer Concern:** Task spec suggests a separate `WikiLinkAutoCompletionClient`. The reviewer argues this violates SRP - mixing sync operations with feature operations.

**My Analysis and Response:**

I **maintain** the decision to extend `MarkdownEditorThorgServerClient` for these reasons:

1. **Endpoint Namespace Alignment:** The endpoint is `/vsc/api/per-view/active-markdown-editor/auto-complete`. The `active-markdown-editor` namespace indicates this IS part of markdown editor functionality. The existing client owns this namespace.

2. **Cohesion over SRP Dogma:** SRP says "one reason to change" - not "one method per class." The `MarkdownEditorThorgServerClient` has the reason-to-change of "active markdown editor API evolves." Auto-completion for the active markdown editor is part of that reason.

3. **Existing Pattern Precedent:** Looking at `VaultThorgServerClient`, it has 4 methods covering register, deregister, list-for-registration, list-for-deregistration. These could be split into separate clients by SRP purism, but they're grouped by domain cohesion (vault management).

4. **PARETO/KISS:** Creating a separate client adds:
   - New interface file
   - New implementation file
   - New property on `ThorgServerClient`
   - More wiring in `ThorgServerClientImpl`
   - All for a single method

5. **Task Spec is Guidance, Not Law:** The task spec says "Implementation Guidance" - not "Implementation Requirements." The plan should follow codebase patterns, and the existing pattern groups endpoints by namespace/domain.

**Counter-Argument Addressed:** The reviewer says "MarkdownEditorThorgServerClient is focused on editor synchronization." Looking at the interface docs: "Client interface for markdown editor **synchronization** operations." However, adding auto-completion doesn't break this - it's still in service of the markdown editor experience. The class docs can be updated to: "Client interface for **active markdown editor** operations."

---

## Key Decision: File Location

### Decision: `src/vscode/search/wikiLinkCompletion/`

**Reviewer Concern:** Task spec says `src/features/wikiLink/`. No `features/` directory exists.

**My Analysis:**

Looking at existing codebase structure:
- `src/vscode/search/` - Contains `quickSearch/`, `tabCompletion/`, `createNote/`
- `src/vscode/editor/` - Contains only utilities (`EditorActionsVSC.ts`, `EditorStateVSC.ts`, `FileOpenerVSC.ts`)

Wiki-link completion is semantically a **search feature** - the user is searching for notes to link to. It follows the same conceptual pattern as:
- `quickSearch/` - Search for notes to navigate
- `tabCompletion/` - Tab completion in search dialogs
- `createNote/` - Note creation from search

**Decision:** Place in `src/vscode/search/wikiLinkCompletion/`

This location:
1. Follows existing directory structure (no new top-level directories)
2. Groups semantically related features together
3. Is discoverable - a developer looking for "completion" would check `search/`

---

## Key Decision: Integration Testing

### Decision: Add integration test in `thorg-core-ts/src/core/thorgClient/`

**Reviewer Concern:** Testing strategy lacks TypeScript client integration tests.

**Response:** Valid concern. I will add integration testing to the plan.

Per CLAUDE.md: "Heavy logic testing belongs in Kotlin integration tests. TypeScript client tests should verify end-to-end integration works (including error cases)."

The integration test should:
1. Call `getWikiLinkAutoCompletions()` with empty query
2. Call `getWikiLinkAutoCompletions()` with a query string
3. Verify response structure matches expected types
4. Verify graceful handling when no results

**Location:** `thorg-core-ts/src/core/thorgClient/ThorgServerClient.wikiLinkAutoComplete.integtest.ts`

---

## Implementation Phases

### Phase 1: Add Types and Client Method

**Goal:** Extend the TypeScript client to support wiki-link auto-completion API calls.

**Components Affected:**
- `MarkdownEditorThorgServerClient.ts` (interface)
- `MarkdownEditorThorgServerClientImpl.ts` (implementation)
- `index.ts` (exports)

**Key Steps:**

1. **Add type aliases in `MarkdownEditorThorgServerClient.ts`**
   - Import Kotlin types via `@thorg/kotlin-core-shared`
   - Define type aliases for `WikiLinkAutoCompleteApiRequest`, `WikiLinkAutoCompleteApiResponse`, `WikiLinkCompletionItem`
   - Note: Use Kotlin naming (`AutoComplete` not `AutoCompletion`) for consistency

2. **Update interface JSDoc**
   - Change from "synchronization operations" to "active markdown editor operations"

3. **Add method to interface**
   - Add `getWikiLinkAutoCompletions(request: WikiLinkAutoCompleteApiRequest): Promise<WikiLinkAutoCompleteApiResponse>`
   - Include JSDoc describing the method's purpose

4. **Implement method in `MarkdownEditorThorgServerClientImpl.ts`**
   - POST to `vsc/api/per-view/active-markdown-editor/auto-complete`
   - Use existing `l0Client.postCallWithRequest<T>()` pattern

5. **Update exports in `index.ts`**
   - Re-export the new types for consumers

**Dependencies:** None (independent of VSCode layer)

**Verification:**
- TypeScript compiles without errors
- Types align with Kotlin definitions

---

### Phase 2: Create WikiLinkCompletionProvider

**Goal:** Implement VSCode completion provider that uses the client to provide wiki-link suggestions.

**Components Affected:**
- New file: `WikiLinkCompletionProvider.ts`
- New file: `WikiLinkCompletionProvider.test.ts`
- New file: `index.ts`

**Location:** `thorg-vscode/src/vscode/search/wikiLinkCompletion/`

**Key Steps:**

1. **Create provider class implementing `vscode.CompletionItemProvider`**
   - Constructor takes `ThorgClientProvider` and `OutFactory`
   - Implement `provideCompletionItems()` method

2. **Implement wiki-link context detection**
   ```
   const linePrefix = document.lineAt(position).text.substring(0, position.character);
   const wikiLinkMatch = linePrefix.match(/\[\[([^\]]*?)$/);
   ```
   - Return `undefined` if not in wiki-link context (allows other providers to handle)

3. **Handle server availability**
   - Check `thorgClientProvider.isClientReady()` before calling
   - Return empty array if server not ready (graceful degradation)

4. **Extract query and call server**
   - Query is text after `[[` (can be empty string)
   - Pass `maxResults: 20` explicitly (clear intent, even though server defaults to 20)

5. **Convert server items to VSCode CompletionItems**
   - `noteName` as label
   - `vaultName` as detail (helps disambiguate)
   - `noteTitle` as documentation (if different from name)
   - `CompletionItemKind.Reference`
   - Use index-based sortText to preserve server ordering

6. **Error handling**
   - Catch all errors
   - Log via `Out` with `out.debug()` for expected failures (network timeout during rapid typing)
   - Log via `out.warn()` for unexpected failures
   - Return empty array (never throw from completion provider)

**Dependencies:** Phase 1 complete

**Verification:**
- Unit tests pass for query extraction logic
- Unit tests pass for item conversion logic

---

### Phase 3: Register Provider in Initializer

**Goal:** Wire the completion provider into the extension lifecycle.

**Components Affected:**
- `Initializer.ts` (or `ServerDependentCommandFactory.ts`)

**Key Steps:**

1. **Determine registration location**
   - Register in `registerServerDependentCommands()` method since provider needs `thorgClientProvider`
   - This ensures provider is registered after server infrastructure is set up

2. **Create and register provider**
   ```typescript
   const wikiLinkProvider = new WikiLinkCompletionProvider(
     this.thorgClientProvider,
     this.outFactory
   );

   this.context.subscriptions.push(
     vscode.languages.registerCompletionItemProvider(
       { language: 'markdown', scheme: 'file' },
       wikiLinkProvider,
       '[' // Trigger character
     )
   );
   ```

3. **Trigger character**
   - `[` as trigger character enables auto-popup after typing `[[`
   - CTRL+space always works regardless of trigger character

**Dependencies:** Phase 2 complete

**Verification:**
- Extension compiles and loads without errors
- Provider registration appears in debug logs

---

### Phase 4: Integration Testing

**Goal:** Verify TypeScript client works correctly with the server.

**Components Affected:**
- New file: `ThorgServerClient.wikiLinkAutoComplete.integtest.ts`

**Location:** `thorg-core-ts/src/core/thorgClient/`

**Key Steps:**

1. **Create integration test file following existing pattern**
   - Use `IntegFactory.integServerProvider.getServerClient()` to get client
   - Use `describe`/`it` with GIVEN/WHEN/THEN naming

2. **Test scenarios:**
   - Empty query returns results (recently visited)
   - Query with text returns filtered results
   - Response has expected structure (items array)
   - Each item has required fields (noteName, vaultName, noteTitle)

3. **Error case testing (optional, based on server behavior):**
   - Very long query string
   - Special characters in query

**Dependencies:** Phase 1 complete

**Verification:**
- Integration tests pass (`npm run test:integ` or similar)

---

### Phase 5: Manual End-to-End Testing

**Goal:** Verify complete flow works in VSCode.

**Key Steps:**

1. Build and run the extension (`./run.sh`)
2. Open a markdown file in a Thorg workspace
3. Execute test scenarios from acceptance criteria

**Test Scenarios:**

| Scenario | Input | Expected Result |
|----------|-------|-----------------|
| Empty query | Type `[[` + CTRL+space | Shows recently visited notes |
| Query with text | Type `[[aut` + CTRL+space | Shows notes matching "aut" |
| Selection | Select completion item | Inserts note name |
| Multi-vault | Multiple vaults registered | Results include all vaults with vault name shown |
| No results | Query matching nothing | Empty dropdown (no error) |
| Server not ready | Trigger before server ready | Empty dropdown (no error) |

**Verification:**
- All test scenarios pass
- No errors in VSCode developer console
- Response time acceptable (< 500ms for typical queries)

---

## Technical Considerations

### Query Extraction Algorithm

The regex `/\[\[([^\]]*?)$/` extracts the query from wiki-link context:
- `\[\[` - Literal opening brackets
- `([^\]]*?)` - Capture group: any characters except `]`, non-greedy
- `$` - End of line prefix (up to cursor position)

Examples:
- `[[` matches, query = ``
- `[[aut` matches, query = `aut`
- `[[some text` matches, query = `some text`
- `[[already.closed]]` does NOT match (closing brackets present before cursor)
- `text without brackets` does NOT match

### Error Handling Strategy

```
+------------------------+     +------------------------+
| Provider Layer         |     | Errors                 |
|                        |     |                        |
| try {                  | --> | Network errors         |
|   await getCompletion()|     | Server 500             |
| } catch {              |     | Timeout                |
|   out.debug/warn(...)  |     | Invalid response       |
|   return []            |     |                        |
| }                      |     |                        |
+------------------------+     +------------------------+
```

- All exceptions caught at provider level
- Logged via structured `Out` interface (not console.log)
- Use `out.debug()` for expected errors (network timeouts during rapid typing)
- Use `out.warn()` for unexpected errors
- Empty array returned (not undefined, not throw)
- User sees empty completion list, not error message

### Server Availability Handling

```typescript
async provideCompletionItems(...) {
  // Early exit if server not ready
  if (!this.thorgClientProvider.isClientReady()) {
    return [];
  }

  const client = this.thorgClientProvider.getClientOrThrow();
  // ... rest of implementation
}
```

### CompletionItem Construction

```typescript
private toCompletionItem(item: WikiLinkCompletionItem, index: number): vscode.CompletionItem {
  const completion = new vscode.CompletionItem(
    item.noteName,
    vscode.CompletionItemKind.Reference
  );

  // Vault for disambiguation
  completion.detail = item.vaultName;

  // Title as documentation (if different from name)
  if (item.noteTitle !== item.noteName) {
    completion.documentation = new vscode.MarkdownString(item.noteTitle);
  }

  // Insert just the note name (user types closing ]])
  completion.insertText = item.noteName;

  // Preserve server ordering using zero-padded index
  completion.sortText = String(index).padStart(5, '0');

  return completion;
}
```

---

## Testing Strategy

### Unit Tests

**Query Extraction Tests:**
```
GIVEN various line prefixes
WHEN extracting wiki-link query
THEN correct query extracted or undefined returned
```

Test cases:
- `"[[" -> ""`
- `"[[query" -> "query"`
- `"[[multi word query" -> "multi word query"`
- `"text [[nested" -> "nested"`
- `"[[closed]]more" -> undefined`
- `"no brackets" -> undefined`

**Item Conversion Tests:**
```
GIVEN WikiLinkCompletionItem from server
WHEN converting to vscode.CompletionItem
THEN fields mapped correctly
```

Test cases:
- Label equals noteName
- Detail equals vaultName
- Documentation set only when title differs from name
- SortText preserves order

### Integration Tests (NEW)

**Location:** `thorg-core-ts/src/core/thorgClient/ThorgServerClient.wikiLinkAutoComplete.integtest.ts`

**Test cases:**
```
GIVEN ThorgServerClient connected to server
WHEN getWikiLinkAutoCompletions called with empty query
THEN response contains items array

GIVEN ThorgServerClient connected to server
WHEN getWikiLinkAutoCompletions called with query text
THEN response contains filtered items

GIVEN WikiLinkCompletionItem in response
WHEN inspecting item fields
THEN noteName, vaultName, noteTitle are present
```

### Manual E2E Testing

See Phase 5 test scenarios above.

---

## Files to Create/Modify

### New Files

| File | Purpose |
|------|---------|
| `thorg-vscode/src/vscode/search/wikiLinkCompletion/WikiLinkCompletionProvider.ts` | VSCode completion provider |
| `thorg-vscode/src/vscode/search/wikiLinkCompletion/WikiLinkCompletionProvider.test.ts` | Unit tests |
| `thorg-vscode/src/vscode/search/wikiLinkCompletion/index.ts` | Barrel export |
| `thorg-core-ts/src/core/thorgClient/ThorgServerClient.wikiLinkAutoComplete.integtest.ts` | Integration tests |

### Modified Files

| File | Change |
|------|--------|
| `thorg-core-shared-ts/.../MarkdownEditorThorgServerClient.ts` | Add types and method, update JSDoc |
| `thorg-core-shared-ts/.../impl/MarkdownEditorThorgServerClientImpl.ts` | Add implementation |
| `thorg-core-shared-ts/.../index.ts` | Re-export new types |
| `thorg-vscode/src/vscode/search/index.ts` | Export wikiLinkCompletion module |
| `thorg-vscode/src/vscode/startup/Initializer.ts` | Register provider |

---

## Acceptance Criteria Checklist

- [ ] TypeScript client compiles and types match Kotlin definitions
- [ ] Completion provider triggers on CTRL+space after `[[`
- [ ] Results display note name, vault info, and title
- [ ] Selecting a completion inserts the note name correctly
- [ ] Empty query shows recently visited notes
- [ ] No errors in VSCode developer console during use
- [ ] Build succeeds for thorg-vscode extension
- [ ] Unit tests pass for query extraction and item conversion
- [ ] Integration tests pass for client-server communication

---

## Open Questions / Decisions Needed

None - all key decisions resolved in plan.

---

## Risk Mitigation

| Risk | Mitigation |
|------|------------|
| Kotlin JS types not available | Verify `@OmniExport` on all API types in Kotlin |
| Provider registration fails silently | Add debug logging at registration point |
| Performance issues with large vaults | Server already limits to 20 results; monitor in testing |
| Trigger character `[` too aggressive | Can remove trigger char if needed (CTRL+space still works) |

---

## Future Enhancements (Out of Scope)

- Debouncing for rapid typing
- Custom icons for completion items
- Fuzzy match highlighting in completion list
- Caching of recent results
- Inline completion (as-you-type without CTRL+space)

---

## Reviewer Feedback Summary

| Concern | Decision | Rationale |
|---------|----------|-----------|
| Separate client vs extend MarkdownEditorThorgServerClient | **Extend** | Endpoint is under `active-markdown-editor` namespace; PARETO/KISS favors minimal files; existing pattern groups by domain |
| File location `features/` vs existing structure | **`src/vscode/search/wikiLinkCompletion/`** | No `features/` dir exists; `search/` contains similar features; follows existing patterns |
| Add integration tests | **Accepted** | Valid concern; added Phase 4 and test file to plan |
| Naming consistency (AutoComplete vs AutoCompletion) | **Accepted** | Will use Kotlin naming (`WikiLinkAutoCompleteApiRequest`) |
| Log level for errors | **Accepted** | Will use `out.debug()` for expected errors, `out.warn()` for unexpected |
