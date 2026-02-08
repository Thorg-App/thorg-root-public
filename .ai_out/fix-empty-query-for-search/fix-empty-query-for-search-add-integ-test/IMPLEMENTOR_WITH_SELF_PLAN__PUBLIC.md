## Completed: Fix empty/whitespace query crash in QuickPickFormatter

### What was done

**Bug fix**: `QuickPickFormatter.ts` line 92 crashed with `"Cannot read properties of undefined (reading 'length')"` when `noteNameForCreation` was `undefined`. Fixed by adding optional chaining with nullish coalescing.

**Integration test**: Added 6 new tests in `ThorgServerClient.integtest.ts` that exercise the server with empty/whitespace queries (`''`, `' '`, `'  '`). Tests document the known Micronaut Serde behavior where empty-string fields are omitted from JSON responses.

### Files modified

- `source/app/thorg-vscode/src/vscode/userIO/inputFromUser/quickPick/QuickPickFormatter.ts` - Line 92: `eligibility.noteNameForCreation.length` changed to `(eligibility.noteNameForCreation?.length ?? 0)`
- `source/app/thorg-vscode/thorg-core-ts/src/core/thorgClient/ThorgServerClient.integtest.ts` - Added `GIVEN empty or whitespace-only search queries` describe block with 6 data-driven tests

### Tests

- Compile: passed
- Integration tests: 670/670 passed (6 new + 664 existing)

### Decisions

- The integration test documents the actual server behavior (returning `undefined` for `noteNameForCreation` on empty queries) rather than asserting an ideal behavior. This is intentional: the client must handle this defensively since the Micronaut Serde serialization omits empty-string fields from JSON.
- A potential future improvement would be to fix the serialization on the server side (e.g., using `@JsonInclude(Include.ALWAYS)` on `NoteCreationEligibilityApiReply`), but the client-side fix is the correct defensive approach regardless.
