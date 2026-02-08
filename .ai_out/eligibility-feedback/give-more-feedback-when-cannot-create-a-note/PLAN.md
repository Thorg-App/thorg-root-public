# Implementation Plan: Give More Feedback When Cannot Create a Note

## 1. Problem Understanding

### Goal
When a user cannot create a note from the search dialog, provide a clear explanation of WHY they cannot create it, rather than simply hiding the "Create new note" option.

### Current State
1. **Server**: `IsNoteEligibleForCreationLogic` already returns detailed `NoteCreationEligibilityResult` (sealed class with `Eligible`, `NoteAlreadyExists`, `NoteAlreadyExistsInVault`, `InvalidFileName`)
2. **API**: `NotesPreviewApiReply` only exposes `isEligibleForNewNote: Boolean` - losing the detailed reason
3. **Client**: Shows/hides "Create new note" option based on boolean, with no explanation when hidden

### Key Constraints
- Server/client releases are bundled together (no backward compatibility needed for API changes)
- Follow DRY - leverage existing `NoteCreationEligibilityResult`
- Follow SRP - keep concerns separated
- Tests required for all changes

### Assumptions
- User feedback should be human-readable, not machine-parseable

### Design Decision: `noteNameForCreation` Field

**Included by explicit user request.** While this field initially equals the search query, it is designed for future prefix search functionality (e.g., `^some-string` -> `some-string`). The user explicitly requested this field to future-proof the API for post-processing scenarios. Although this could be considered YAGNI, the decision was made to:
- Enable API stability when prefix search is implemented
- Avoid breaking client code when the transformation logic is added
- Minimal overhead (simple string field)

**Action**: Include clear KDoc/TSDoc explaining this design decision.

---

## 2. High-Level Architecture

### Data Flow (Current)
```
SearchQueryExecutorImpl
  -> NewNoteInSearchEligibilityChecker.isEligible() -> Boolean
  -> SearchReply(isEligibleForNewNote: Boolean)
  -> Controller -> NotesPreviewApiReply(isEligibleForNewNote: Boolean)
  -> Client -> show/hide "Create new note"
```

### Data Flow (Proposed)
```
SearchQueryExecutorImpl
  -> NewNoteInSearchEligibilityChecker.checkEligibility() -> NoteCreationEligibilityApiResult
  -> SearchReply(noteCreationEligibility: NoteCreationEligibilityApiResult)
  -> Controller -> NotesPreviewApiReply(noteCreationEligibility: NoteCreationEligibilityApiReply)
  -> Client -> show "Create new note" OR show reason why not
```

### Key Design Decisions

1. **New API structure** (`NoteCreationEligibilityApiReply`):
   - `isEligibleForNewNote: Boolean` - quick check, also aids transition
   - `noteNameForCreation: String` - the name that would be used (may differ from query in future)
   - `reasonWhyNotEligible: String?` - human-readable explanation (null when eligible)

2. **Server-side conversion**: Add a method to convert `NoteCreationEligibilityResult` -> `NoteCreationEligibilityApiReply`
   - This keeps the internal sealed class separate from the API representation
   - Human-readable messages are defined in one place

3. **Client-side UI**: Show feedback as a disabled quick pick item when not eligible
   - VSCode QuickPick supports disabled items with explanatory text

---

## 3. Implementation Phases

### Phase 1: Server-Side API Enhancement

**Goal**: Extend the API to return eligibility details instead of just a boolean.

**Components Affected**:
- `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityChecker.kt`
- `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/thorg/serverInterface/data/reply/NotesPreviewApiReply.kt`
- `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/response/SearchReply.kt`
- New file: `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/thorg/serverInterface/data/reply/NoteCreationEligibilityApiReply.kt`

**Key Steps**:

1. **Create `NoteCreationEligibilityApiReply` data class** in `thorgServer`:
   ```kotlin
   // Location: .../serverInterface/data/reply/NoteCreationEligibilityApiReply.kt
   @Serializable
   @Serdeable
   data class NoteCreationEligibilityApiReply(
     val isEligibleForNewNote: Boolean,
     /**
      * The name that would be used for note creation.
      *
      * Currently equals the search query, but designed for future prefix search
      * functionality (e.g., "^some-string" -> "some-string"). Included to
      * future-proof the API for post-processing scenarios.
      */
     val noteNameForCreation: String,
     val reasonWhyNotEligible: String? = null,
   ) {
     companion object {
       /** Human-readable message for NoteAlreadyExists */
       const val MSG_NOTE_ALREADY_EXISTS = "A note named \"%s\" already exists"
       /** Human-readable message for NoteAlreadyExistsInVault */
       const val MSG_NOTE_ALREADY_EXISTS_IN_VAULT = "A note named \"%s\" already exists in vault \"%s\""
       /** Human-readable message for InvalidFileName */
       const val MSG_INVALID_FILE_NAME = "\"%s\" is not a valid file name: %s"

       /**
        * Converts internal [NoteCreationEligibilityResult] to API representation.
        */
       fun from(result: NoteCreationEligibilityResult, noteName: String): NoteCreationEligibilityApiReply
     }
   }
   ```

2. **Implement `from()` conversion function** in companion object:
   - Define human-readable messages as constants in companion object (maintainability, potential future i18n)
   - Use exhaustive `when` on sealed class:
     - `Eligible` -> `NoteCreationEligibilityApiReply(true, noteName, null)`
     - `NoteAlreadyExists` -> `NoteCreationEligibilityApiReply(false, noteName, MSG_NOTE_ALREADY_EXISTS.format(noteName))`
     - `NoteAlreadyExistsInVault` -> `NoteCreationEligibilityApiReply(false, noteName, MSG_NOTE_ALREADY_EXISTS_IN_VAULT.format(noteName, vaultName))`
     - `InvalidFileName` -> `NoteCreationEligibilityApiReply(false, noteName, MSG_INVALID_FILE_NAME.format(noteName, reason))`

3. **Update `NewNoteInSearchEligibilityChecker`**:
   - **Replace** `isEligible()` with `checkEligibility()` directly (no method proliferation)
   - New signature: `checkEligibility(simpleSearchRequest: SimpleSearchRequest): NoteCreationEligibilityApiReply`
   - Delegates to `IsNoteEligibleForCreationLogic.checkEligibility()` and converts result via `NoteCreationEligibilityApiReply.Companion.from()`
   - Callers that need boolean can use `result.isEligibleForNewNote` (cleaner than maintaining two methods)

4. **Update `SearchReply`**:
   - Replace `isEligibleForNewNote: Boolean` with `noteCreationEligibility: NoteCreationEligibilityApiReply`
   - Or add new field alongside (to ease transition), then remove old field

5. **Update `NotesPreviewApiReply`**:
   - Replace `isEligibleForNewNote: Boolean` with `noteCreationEligibility: NoteCreationEligibilityApiReply`
   - Update `fromNoteBundle()` to accept `NoteCreationEligibilityApiReply` instead of boolean

6. **Update `SearchQueryExecutorImpl`**:
   - Change call from `newNoteInSearchEligibilityChecker.isEligible()` to `newNoteInSearchEligibilityChecker.checkEligibility()`

7. **Update `ControllerGetNotePreviews`**:
   - Pass the full eligibility result instead of just boolean

**Dependencies**: None (this is the foundation)

**Verification**:
- Unit tests for `NoteCreationEligibilityApiReply` conversion logic
- Update existing `NewNoteInSearchEligibilityCheckerTest` to test new method
- Update `CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest` to verify API response includes reason

---

### Phase 2: Client-Side Interface Update

**Goal**: Update TypeScript interfaces to match the new API structure.

**Components Affected**:
- `/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/data/SearchResponse.ts`

**Key Steps**:

1. **Add `NoteCreationEligibility` interface in `SearchResponse.ts`** (simpler - keeps related types together):
   ```typescript
   // Location: .../thorgClient/data/SearchResponse.ts
   /**
    * Eligibility information for creating a new note from search.
    */
   export interface NoteCreationEligibility {
     readonly isEligibleForNewNote: boolean;
     /**
      * The name that would be used for note creation.
      *
      * Currently equals the search query, but designed for future prefix search
      * functionality (e.g., "^some-string" -> "some-string"). Included to
      * future-proof the API for post-processing scenarios.
      */
     readonly noteNameForCreation: string;
     readonly reasonWhyNotEligible: string | null;
   }
   ```

2. **Update `SearchResponse` interface**:
   ```typescript
   export interface SearchResponse {
     readonly previews: MatchedNotePreview[];
     readonly noteCreationEligibility: NoteCreationEligibility;
   }
   ```

3. **Export new type** from barrel file if needed

**Dependencies**: Phase 1 must be complete (API must be deployed)

**Verification**:
- Compile check passes
- TypeScript integration tests verify the new structure

---

### Phase 3: Client-Side UI Enhancement

**Goal**: Display feedback to users when they cannot create a note.

**Components Affected**:
- `/source/app/thorg-vscode/src/vscode/userIO/inputFromUser/quickPick/QuickPickFormatter.ts`
- `/source/app/thorg-vscode/src/vscode/userIO/inputFromUser/quickPick/ThorgQuickPick.ts`
- `/source/app/thorg-vscode/src/vscode/search/quickSearch/QuickSearchProvider.ts`

**Key Steps**:

1. **Add new QuickPick item type** for "cannot create" feedback:
   ```typescript
   // In ThorgQuickPick.ts
   export interface ThorgQuickPickCannotCreateItem extends vscode.QuickPickItem {
     readonly itemType: 'cannot-create';
     readonly reason: string;
     label: string;
   }

   export type ThorgQuickPickItem =
     | ThorgQuickPickNoteItem
     | ThorgQuickPickCreateNewItem
     | ThorgQuickPickCannotCreateItem;
   ```

2. **Add type guard**:
   ```typescript
   export function isCannotCreateItem(item: ThorgQuickPickItem): item is ThorgQuickPickCannotCreateItem {
     return item.itemType === 'cannot-create';
   }
   ```

3. **Update `QuickPickFormatter.formatResultsForQuickSearchWithCreateOption()`**:
   - Change signature to accept `NoteCreationEligibility` instead of just boolean and string
   - When eligible: add "Create new note" item (existing behavior)
   - When NOT eligible AND there's a search query: add "Cannot create note" item with reason
   - When NOT eligible AND no search query: don't add any item (existing behavior)

4. **Create `cannotCreateNoteItem()` method** in `QuickPickFormatter`:
   ```typescript
   public cannotCreateNoteItem(noteNameForCreation: string, reason: string): ThorgQuickPickCannotCreateItem {
     return {
       itemType: 'cannot-create',
       label: '$(error) Cannot create note',
       description: `"${noteNameForCreation}"`,
       detail: reason,
       reason: reason,
       alwaysShow: true,
       // Mark as not pickable - this is informational only
     };
   }
   ```

5. **Update `QuickSearchProvider`**:
   - Pass `response.noteCreationEligibility` to formatter instead of separate fields
   - Handle `isCannotCreateItem()` in `onDidAccept` (do nothing or show message)

**Dependencies**: Phase 2 must be complete

**Verification**:
- Visual verification: search for existing note name, see "Cannot create" with reason
- Visual verification: search for invalid file name, see "Cannot create" with reason
- Visual verification: search for valid new name, see "Create new note" option

---

## 4. Technical Considerations

### Human-Readable Messages

Define messages in one place (server-side conversion function):

| Result Type | Message Template |
|-------------|------------------|
| `NoteAlreadyExists` | `A note named "{noteName}" already exists` |
| `NoteAlreadyExistsInVault` | `A note named "{noteName}" already exists in vault "{vaultName}"` |
| `InvalidFileName` | `"{noteName}" is not a valid file name: {reason}` |

### Error Handling
- If API response is malformed, fall back to hiding the create option (defensive)
- Log warnings for unexpected response shapes

### Performance
- No performance impact expected - already computing eligibility, just returning more data
- `reasonWhyNotEligible` is computed lazily (only when not eligible)

---

## 5. Testing Strategy

### Server-Side Tests

1. **Unit Test: Conversion function** (new test file `NoteCreationEligibilityApiReplyTest.kt`)
   - Extend `AsgardDescribeSpec` and use GIVEN/WHEN/THEN structure (follow existing test patterns)
   - Test each `NoteCreationEligibilityResult` variant converts to correct API reply
   - Verify human-readable messages are correct
   - Separate `it` blocks for each assertion

2. **Unit Test: `NewNoteInSearchEligibilityChecker.checkEligibility()`** (update existing)
   - Follow GIVEN/WHEN/THEN pattern
   - Test returns full eligibility details, not just boolean
   - Test note name for creation is populated correctly

3. **Integration Test: End-to-end API response** (update existing)
   - Verify `NotesPreviewApiReply` contains full eligibility info
   - Test for each failure case (note exists, invalid name)

### Client-Side Tests

1. **Unit Test: `QuickPickFormatter`** (new or update)
   - Test `formatResultsForQuickSearchWithCreateOption()` with eligible response
   - Test with not eligible + reason
   - Test with empty search query

2. **Integration Test: API parsing** (update existing)
   - Verify client correctly parses new response structure

### Acceptance Criteria

| Scenario | Expected Behavior |
|----------|-------------------|
| Search for existing note "my-note" | QuickPick shows "Cannot create note" with reason "A note named 'my-note' already exists" |
| Search for "note:with:colons" | QuickPick shows "Cannot create note" with reason about invalid characters |
| Search for "valid-new-note" | QuickPick shows "Create new note" option |
| Empty search query | No create/cannot-create item shown |

---

## 6. Open Questions / Decisions Needed

None at this time. The requirements are clear and the implementation path is straightforward.

---

## 9. Review Feedback Resolution

### Accepted Suggestions (Incorporated)

1. **Replace `isEligible()` with `checkEligibility()` directly** - Phase 1, Step 3 updated. No method proliferation; callers use `result.isEligibleForNewNote` for boolean check.

2. **Conversion function in companion object** - Phase 1, Steps 1-2 updated. `NoteCreationEligibilityApiReply.Companion.from()` keeps mapping logic with the API type.

3. **TypeScript interface in `SearchResponse.ts`** - Phase 2, Step 1 updated. Simpler approach; keeps related types together.

4. **Test naming with GIVEN/WHEN/THEN** - Phase 5 testing section updated. Follow existing patterns with `AsgardDescribeSpec`.

5. **Human-readable messages in companion object constants** - Phase 1, Step 1 updated. Constants defined in companion object for maintainability (potential future i18n).

### Rejected Suggestion (With Rationale)

**Remove `noteNameForCreation` field** - REJECTED

- **Rationale**: The user explicitly requested this field in the original task specification.
- **User quote**: "noteNameForCreation: String - this could end up being different then exactly what user entered as for example, in the future when they enter '^some-search-string' we will likely post process this..."
- **Trade-off analysis**: While technically YAGNI, this was an explicit design decision by the user to future-proof the API. The overhead is minimal (simple string field).
- **Action taken**: Field retained with clear KDoc/TSDoc explaining its purpose and design rationale.

---

## 7. File Summary

### Files to Create
| File | Description |
|------|-------------|
| `.../serverInterface/data/reply/NoteCreationEligibilityApiReply.kt` | New API data class with eligibility details |

### Files to Modify
| File | Change |
|------|--------|
| `NewNoteInSearchEligibilityChecker.kt` | Add `checkEligibility()` method returning full result |
| `SearchReply.kt` | Replace boolean with `NoteCreationEligibilityApiReply` |
| `NotesPreviewApiReply.kt` | Replace boolean with `NoteCreationEligibilityApiReply` |
| `SearchQueryExecutorImpl.kt` | Use new `checkEligibility()` method |
| `ControllerGetNotePreviews.kt` | Pass full eligibility result |
| `SearchResponse.ts` | Add `NoteCreationEligibility` interface |
| `ThorgQuickPick.ts` | Add `ThorgQuickPickCannotCreateItem` type |
| `QuickPickFormatter.ts` | Handle new eligibility structure, add cannot-create item |
| `QuickSearchProvider.ts` | Pass new structure to formatter |

### Test Files to Create/Modify
| File | Change |
|------|--------|
| `NoteCreationEligibilityApiReplyTest.kt` | New: test conversion function |
| `NewNoteInSearchEligibilityCheckerTest.kt` | Update: test new method |
| `CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest.kt` | Update: verify API response |
| `QuickPickFormatter.test.ts` | New or update: test new formatting logic |

---

## 8. Implementation Order Recommendation

1. **Phase 1**: Server-side changes (can be tested independently)
2. **Phase 2**: Client interface update (requires Phase 1 deployed)
3. **Phase 3**: Client UI enhancement (requires Phase 2)

Each phase can be committed separately, enabling incremental review and verification.
