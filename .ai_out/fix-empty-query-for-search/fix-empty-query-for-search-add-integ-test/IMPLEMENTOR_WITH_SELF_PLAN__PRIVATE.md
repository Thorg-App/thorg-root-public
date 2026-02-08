## Plan - COMPLETED

**Goal**: Fix empty/whitespace query crash in QuickPickFormatter and add integration test to reproduce.

**Root Cause**:
- `QuickPickFormatter.ts:92` accesses `eligibility.noteNameForCreation.length` without null safety
- The Kotlin server's `NotesPreviewApiReply` has `noteCreationEligibility: NoteCreationEligibilityApiReply? = null`
- When query is empty/whitespace, `noteNameForCreation` can be `undefined` on the TS side (Micronaut Serde omits empty string fields from JSON)

**Steps**:
1. [x] Orient - read all relevant files
2. [x] Add integration test in `ThorgServerClient.integtest.ts` for empty/whitespace queries
   - Two test groups: search completes without error + noteNameForCreation type safety
   - Uses BDD GIVEN/WHEN/THEN style with data-driven `it.each`
3. [x] Fix `QuickPickFormatter.ts:92` - use `(eligibility.noteNameForCreation?.length ?? 0) > 0`
4. [x] Run compile.sh - passed
5. [x] Run integration tests - 670/670 passed (6 new tests)
6. [x] Write PUBLIC.md

**Files touched**:
- `source/app/thorg-vscode/thorg-core-ts/src/core/thorgClient/ThorgServerClient.integtest.ts` (add test)
- `source/app/thorg-vscode/src/vscode/userIO/inputFromUser/quickPick/QuickPickFormatter.ts` (fix bug)

**Decision**: Initially wrote integration tests asserting `noteNameForCreation` should always be a string,
but running the test confirmed the server actually returns `undefined` for empty queries. Adjusted tests
to document this actual server behavior and assert that client can safely handle it.
