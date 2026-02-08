# Phase 01: Implementation Plan - Navigate to Existing Note

## 1. Problem Understanding

**Goal**: When a user searches for a note name that already exists but is filtered out of search results, enable navigation to that existing note instead of just showing an informational "Cannot create note" message.

**Current State**:
- Server returns `NoteCreationEligibilityApiReply` with `isEligibleForNewNote: Boolean`, `noteNameForCreation: String`, and `reasonWhyNotEligible: String?`
- Client shows informational `ThorgQuickPickCannotCreateItem` when not eligible (no action on accept)
- Client parses the string message but cannot programmatically determine the reason

**Desired State**:
- Server returns structured enum `reason` indicating why creation is blocked
- Server returns `existingNotes: List<NotePreviewApiReply>` when `NOTE_ALREADY_EXISTS`
- Client shows actionable item that navigates to existing note(s)
- Multi-vault: shows vault selection picker before navigation

**Constraints**:
- Backward compatibility: keep `reasonWhyNotEligible` for human-readable display
- Reuse existing `NotePreviewApiReply` type (KISS principle)
- Follow existing Asgard quick pick patterns for vault selection

## 2. Discovery Findings

### Server-Side Types (Kotlin)

| File | Type | Purpose |
|------|------|---------|
| `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/noteCreation/NoteCreationEligibilityResult.kt` | `sealed class NoteCreationEligibilityResult` | Internal business logic result |
| `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/noteCreation/NoteCreationEligibilityApiReply.kt` | `data class NoteCreationEligibilityApiReply` | API response (needs extension) |
| `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/noteCreation/IsNoteEligibleForCreationLogic.kt` | `class IsNoteEligibleForCreationLogic` | Eligibility check logic |
| `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityChecker.kt` | `class NewNoteInSearchEligibilityChecker` | Search-specific eligibility (uses IsNoteEligibleForCreationLogic) |
| `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/thorg/serverInterface/data/reply/NotePreviewApiReply.kt` | `data class NotePreviewApiReply` | Note preview for API responses |
| `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/NoteNameIndex.kt` | `interface NoteNameIndex` | Index for looking up notes by name |

**Key Finding**: The `NoteCreationEligibilityResult` sealed class has 4 variants:
1. `Eligible` - note can be created
2. `NoteAlreadyExists(noteName: String)` - note exists in ANY vault
3. `NoteAlreadyExistsInVault(noteName: String, vaultName: String)` - note exists in specific vault (for vault-specific creation)
4. `InvalidFileName(noteName: String, reason: String)` - invalid filename

**Key Finding**: `IsNoteEligibleForCreationLogic` uses `noteNameIndex.notesForName(noteName.lowercase())` to get the list of existing notes - this returns `List<Note>`.

### Client-Side Types (TypeScript)

| File | Type | Purpose |
|------|------|---------|
| `/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/data/SearchResponse.ts` | `interface NoteCreationEligibility` | TS mirror of API response |
| `/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/data/Note.ts` | `interface NotePreview` | TS note preview type |
| `/source/app/thorg-vscode/src/vscode/userIO/inputFromUser/quickPick/ThorgQuickPick.ts` | `interface ThorgQuickPickCannotCreateItem` | Quick pick item for cannot-create |
| `/source/app/thorg-vscode/src/vscode/userIO/inputFromUser/quickPick/QuickPickFormatter.ts` | `class QuickPickFormatter` | Formats quick pick items |
| `/source/app/thorg-vscode/src/vscode/search/quickSearch/QuickSearchProvider.ts` | `class QuickSearchProvider` | Handles quick search UI |
| `/source/app/thorg-vscode/src/vscode/search/createNote/CreateNewNoteHandler.ts` | `class CreateNewNoteHandler` | Handles new note creation with vault picker |

**Existing Pattern for Vault Selection**: `CreateNewNoteHandler.showVaultPicker()` uses `AsgardQuickPick<VaultApiReply>` - we can reuse this pattern for navigating to existing notes.

## 3. Enum Values for `NoteCreationEligibilityReason`

Based on discovery of `NoteCreationEligibilityResult` variants:

```kotlin
enum class NoteCreationEligibilityReason {
    NOTE_ALREADY_EXISTS,       // Maps to NoteAlreadyExists and NoteAlreadyExistsInVault
    INVALID_FILE_NAME,         // Maps to InvalidFileName
}
```

**Design Decision**: Collapse `NoteAlreadyExists` and `NoteAlreadyExistsInVault` into single enum value `NOTE_ALREADY_EXISTS`. The distinction is internal (which check path was taken), but from the client perspective both mean "note exists". The `existingNotes` field provides all the information needed.

**CLARIFICATION - NoteAlreadyExistsInVault Handling**:
- `NoteAlreadyExistsInVault` is used by `checkEligibilityForVault()` (vault-specific creation flow), not by the search flow
- The search flow uses `checkEligibility()` which returns `NoteAlreadyExists`
- If `NoteAlreadyExistsInVault` were to be used in future, it should map to `reason = NOTE_ALREADY_EXISTS` with `existingNotes` containing the single note in that vault
- For this implementation, focus on `NoteAlreadyExists` in the `from()` conversion; handle `NoteAlreadyExistsInVault` with empty `existingNotes` (caller knows the vault)

## 4. High-Level Architecture

```
[Search Request]
    |
    v
[IsNoteEligibleForCreationLogic] -- uses --> [NoteNameIndex.notesForName()]
    |                                               |
    v                                               v
[NoteCreationEligibilityResult]              [List<Note>] (existing notes)
    |                                               |
    v                                               |
[NewNoteInSearchEligibilityChecker] <---------------+
    |
    v
[NoteCreationEligibilityApiReply] -- now includes:
    - reason: NoteCreationEligibilityReason?
    - existingNotes: List<NotePreviewApiReply>
    |
    v
[TypeScript Client]
    |
    v
[QuickSearchProvider.onDidAccept()]
    |
    +-- single note --> navigate directly
    +-- multiple notes --> AsgardQuickPick for vault selection --> navigate
```

## 5. Server Changes

### 5.1 Create Enum (New File)

**File**: `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/noteCreation/NoteCreationEligibilityReason.kt`

```kotlin
package com.thorg.core.kernel.logic.noteCreation

import kotlinx.serialization.Serializable

/**
 * Structured reason for why a note cannot be created.
 * Used in API responses to enable client-side logic without string parsing.
 */
@Serializable
enum class NoteCreationEligibilityReason {
    /** Note with the same name already exists (in one or more vaults). */
    NOTE_ALREADY_EXISTS,

    /** The note name contains invalid characters for file systems. */
    INVALID_FILE_NAME,
}
```

### 5.2 Extend `NoteCreationEligibilityApiReply`

**File**: `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/noteCreation/NoteCreationEligibilityApiReply.kt`

**Changes**:
1. Add `reason: NoteCreationEligibilityReason?` field (null when eligible)
2. Add `existingNotes: List<NotePreviewApiReply>` field (empty when not `NOTE_ALREADY_EXISTS`)
3. Modify `from()` companion function to accept `existingNotes: List<Note>` parameter
4. Convert `List<Note>` to `List<NotePreviewApiReply>` in the conversion

**CLARIFICATION - NotePreviewApiReply Conversion Strategy (Review Item 1)**:

The existing `NotePreviewApiReply.from()` is a suspend function requiring `PreviewConversionRequest` for markdown truncation. Options considered:
- Option A: Pass `PreviewConversionRequest` through call chain - adds coupling
- Option B: Create `fromMinimal()` factory with defaults - simpler
- Option C: Create lighter type for navigation - new type overhead

**DECISION: Option B (Minimal Factory)**

Rationale:
1. **Client only needs `id`, `vault`, `name` for navigation** - `NoteUtil` constructs file path from these
2. **No new type needed** - reuse existing `NotePreviewApiReply` (KISS)
3. **Minimal implementation**: Add non-suspend `fromMinimal(note: Note)` companion function that:
   - Sets `truncatedMarkdown = ""` (not needed for navigation)
   - Sets `wasMarkdownTruncated = false`
   - Sets `nameTruncated = null` (not needed for navigation)
   - Copies `id`, `name`, `vault`, `parentIds`, `isStub`, `title`, `description` directly from `Note`

This avoids:
- Threading `PreviewConversionRequest` through the call chain (Option A complexity)
- Creating a new lightweight type (Option C type proliferation)

The full `NotePreviewApiReply` type is used, but with minimal population. The client ignores unused fields.

### 5.3 Modify `NewNoteInSearchEligibilityChecker`

**File**: `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityChecker.kt`

**Changes**:
1. Inject `NoteNameIndex` (or get from `IsNoteEligibleForCreationLogic`)
2. When result is `NoteAlreadyExists`, fetch existing notes via `noteNameIndex.notesForName()`
3. Pass existing notes to `NoteCreationEligibilityApiReply.from()`

**Alternative**: Modify `IsNoteEligibleForCreationLogic` to return existing notes as part of the result. This is cleaner as the logic already queries the index. Let me check the flow more carefully...

**Better Approach**: Change `NoteCreationEligibilityResult.NoteAlreadyExists` to include the existing notes:
```kotlin
data class NoteAlreadyExists(val noteName: String, val existingNotes: List<Note>) : NoteCreationEligibilityResult()
```
This keeps the data together with the result (SRP - the result contains all relevant data).

## 6. Client Changes

### 6.1 Extend `NoteCreationEligibility` Interface

**File**: `/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/data/SearchResponse.ts`

```typescript
/**
 * Reason why note creation is not eligible.
 * Mirrors Kotlin NoteCreationEligibilityReason enum.
 */
export type NoteCreationEligibilityReason =
    | 'NOTE_ALREADY_EXISTS'
    | 'INVALID_FILE_NAME';

export interface NoteCreationEligibility {
    readonly isEligibleForNewNote: boolean;
    readonly noteNameForCreation: string;
    readonly reasonWhyNotEligible: string | null;
    /** Structured reason for ineligibility (null when eligible). */
    readonly reason: NoteCreationEligibilityReason | null;
    /** Existing notes when reason is NOTE_ALREADY_EXISTS (empty otherwise). */
    readonly existingNotes: NotePreview[];
}
```

### 6.2 Extend `ThorgQuickPickCannotCreateItem`

**File**: `/source/app/thorg-vscode/src/vscode/userIO/inputFromUser/quickPick/ThorgQuickPick.ts`

```typescript
export interface ThorgQuickPickCannotCreateItem extends vscode.QuickPickItem {
    readonly itemType: 'cannot-create';
    readonly reason: string;
    /** Structured reason for ineligibility. */
    readonly eligibilityReason: NoteCreationEligibilityReason | null;
    /** Existing notes when reason is NOTE_ALREADY_EXISTS. */
    readonly existingNotes: NotePreview[];
    label: string;
}
```

### 6.3 Update `QuickPickFormatter.cannotCreateNoteItem()`

**File**: `/source/app/thorg-vscode/src/vscode/userIO/inputFromUser/quickPick/QuickPickFormatter.ts`

**Changes**:
1. Accept full `NoteCreationEligibility` instead of just `noteNameForCreation` and `reason` string
2. Change label based on reason:
   - `NOTE_ALREADY_EXISTS`: `"$(warning) Cannot create. Go to existing '{name}' instead?"`
   - `INVALID_FILE_NAME`: `"$(error) Cannot create note"` (current behavior)
3. Include `existingNotes` and `eligibilityReason` in returned item

### 6.4 Update `QuickSearchProvider.onDidAccept()`

**File**: `/source/app/thorg-vscode/src/vscode/search/quickSearch/QuickSearchProvider.ts`

**CLARIFICATION - EditorActions Method for NotePreview (Review Item 2)**:

Current `EditorActions` methods:
- `openNoteInEditor(notePreview: MatchedNotePreview)` - takes `MatchedNotePreview`
- `openNote(note: Note)` - takes `Note`

Neither accepts `NotePreview`.

**DECISION: Add new method `openNotePreview(notePreview: NotePreview)`**

Implementation:
1. Add `static getFilePathFromNotePreview(notePreview: NotePreview): string` to `NoteUtil`
   - Pattern: `path.join(notePreview.vault, `${notePreview.name}.md`)`
   - Follows existing `getFilePath(MatchedNotePreview)` and `getFilePathFromNote(Note)` pattern
2. Add `openNotePreview(notePreview: NotePreview): void` to `EditorActions` interface
3. Implement in `EditorActionsVSC`: calls `NoteUtil.getFilePathFromNotePreview()` and opens file

**Changes to QuickSearchProvider**:
1. For `cannot-create` items with `eligibilityReason === 'NOTE_ALREADY_EXISTS'`:
   - Single note: Navigate directly using `editorActions.openNotePreview()`
   - Multiple notes: Show vault selection picker, then navigate
2. Close quick pick after navigation

**Implementation Pattern** (reuse from `CreateNewNoteHandler`):
```typescript
if (isCannotCreateItem(selected) && selected.eligibilityReason === 'NOTE_ALREADY_EXISTS') {
    const existingNotes = selected.existingNotes;
    if (existingNotes.length === 1) {
        // Navigate directly
        this.editorActions.openNotePreview(existingNotes[0]);
    } else if (existingNotes.length > 1) {
        // Show vault picker
        const chosenNote = await this.showExistingNoteVaultPicker(existingNotes);
        if (chosenNote) {
            this.editorActions.openNotePreview(chosenNote);
        }
    }
    quickPick.hide();
    return;
}
```

### 6.5 Add Vault Selection Helper

Either add a method to `QuickSearchProvider` or extract to shared helper.

**Recommendation**: Add method `showExistingNoteVaultPicker(notes: NotePreview[]): Promise<NotePreview | null>` to `QuickSearchProvider`.

Uses `AsgardQuickPick<NotePreview>` with:
- Title: `"Select vault for '{noteName}'"`
- Choices: map notes to `{ label: vaultName, description: vaultPath, data: note }`

## 7. Type Generation

The TypeScript types in `thorg-core-shared-ts` are **manually maintained** mirrors of the Kotlin API types. There is no automatic generation.

**Action**: Manually update the TypeScript interface to match the Kotlin changes.

## 8. Test Plan

### Server Tests (Kotlin)

**File**: `/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/logic/noteCreation/NoteCreationEligibilityApiReplyTest.kt`

**New Test Cases**:
1. `GIVEN NoteAlreadyExists result WHEN from() called THEN reason is NOTE_ALREADY_EXISTS`
2. `GIVEN NoteAlreadyExists result with 2 notes WHEN from() called THEN existingNotes has 2 entries`
3. `GIVEN InvalidFileName result WHEN from() called THEN reason is INVALID_FILE_NAME`
4. `GIVEN InvalidFileName result WHEN from() called THEN existingNotes is empty`
5. `GIVEN Eligible result WHEN from() called THEN reason is null AND existingNotes is empty`

### Client Tests (TypeScript)

**File**: `/source/app/thorg-vscode/src/vscode/userIO/inputFromUser/quickPick/QuickPickFormatter.test.ts` (create if not exists)

**Test Cases**:
1. `cannotCreateNoteItem with NOTE_ALREADY_EXISTS shows correct label`
2. `cannotCreateNoteItem with INVALID_FILE_NAME shows error label`
3. `cannotCreateNoteItem includes existingNotes from eligibility`

**File**: `/source/app/thorg-vscode/src/vscode/search/quickSearch/QuickSearchProvider.test.ts` (or integration test)

**Test Cases**:
1. `onDidAccept with cannot-create NOTE_ALREADY_EXISTS single note navigates to note`
2. `onDidAccept with cannot-create NOTE_ALREADY_EXISTS multiple notes shows vault picker`
3. `onDidAccept with cannot-create INVALID_FILE_NAME does nothing` (current behavior)

## 9. Implementation Order

### Step 1: Server - Extend Result Type (Kotlin)
1. Modify `NoteCreationEligibilityResult.NoteAlreadyExists` to include `existingNotes: List<Note>`
2. Update `IsNoteEligibleForCreationLogic.checkEligibility()` to populate existing notes

### Step 2: Server - Create Enum and Extend API Reply (Kotlin)
1. Create `NoteCreationEligibilityReason` enum
2. Extend `NoteCreationEligibilityApiReply` with `reason` and `existingNotes` fields
3. Update `from()` companion function to populate new fields

### Step 3: Server - Update Tests (Kotlin)
1. Add tests for new fields in `NoteCreationEligibilityApiReplyTest`

### Step 4: Server - Build and Verify
1. Run `./gradlew buildLibs` to ensure compilation
2. Run server tests

### Step 5: Client - Update Types (TypeScript)
1. Add `NoteCreationEligibilityReason` type to `SearchResponse.ts`
2. Add `NotePreview` import to `SearchResponse.ts`
3. Extend `NoteCreationEligibility` interface
4. Extend `ThorgQuickPickCannotCreateItem` interface

### Step 6: Client - Add NotePreview Navigation Support (TypeScript)
1. Add `getFilePathFromNotePreview(notePreview: NotePreview)` to `NoteUtil`
2. Add `openNotePreview(notePreview: NotePreview)` to `EditorActions` interface
3. Implement `openNotePreview()` in `EditorActionsVSC`

### Step 7: Client - Update QuickPickFormatter (TypeScript)
1. Modify `cannotCreateNoteItem()` to accept `NoteCreationEligibility`
2. Update label logic based on reason
3. Include new fields in returned item

### Step 8: Client - Update QuickSearchProvider (TypeScript)
1. Add vault selection helper method
2. Update `onDidAccept()` to handle navigation using `openNotePreview()`

### Step 9: Client - Build and Test (TypeScript)
1. Run `./compile.sh`
2. Run `npm run test`

### Step 10: Copy Server to VSCode
1. Run `./copy_thorg_server_to_vsc.sh`

### Step 11: Integration Test
1. Manual testing of single-vault and multi-vault scenarios

## 10. Open Questions / Decisions Needed

None - the requirements are clear and the implementation approach follows existing patterns.

## 11. Risks and Mitigations

| Risk | Mitigation |
|------|------------|
| TS type mismatch with Kotlin | Careful manual update of TS types; test serialization |
| Breaking existing behavior | Keep `reasonWhyNotEligible` for backward compat; `existingNotes` defaults to empty |
| Performance impact of fetching notes | Notes are already queried in eligibility check; just return them instead of discarding |

## 12. Files to Modify Summary

### Kotlin (Server)
| File | Action |
|------|--------|
| `.../noteCreation/NoteCreationEligibilityReason.kt` | **CREATE** - New enum |
| `.../noteCreation/NoteCreationEligibilityResult.kt` | **MODIFY** - Add existingNotes to NoteAlreadyExists |
| `.../noteCreation/IsNoteEligibleForCreationLogic.kt` | **MODIFY** - Populate existingNotes |
| `.../noteCreation/NoteCreationEligibilityApiReply.kt` | **MODIFY** - Add reason and existingNotes fields |
| `.../noteCreation/NoteCreationEligibilityApiReplyTest.kt` | **MODIFY** - Add tests for new fields |

### TypeScript (Client)
| File | Action |
|------|--------|
| `.../thorgClient/data/SearchResponse.ts` | **MODIFY** - Add reason, existingNotes; add NotePreview import |
| `.../quickPick/ThorgQuickPick.ts` | **MODIFY** - Extend ThorgQuickPickCannotCreateItem |
| `.../quickPick/QuickPickFormatter.ts` | **MODIFY** - Update cannotCreateNoteItem |
| `.../quickSearch/QuickSearchProvider.ts` | **MODIFY** - Add navigation logic and vault picker |
| `.../thorgClient/util/NoteUtil.ts` | **MODIFY** - Add getFilePathFromNotePreview() |
| `.../editor/EditorActionsVSC.ts` | **MODIFY** - Add openNotePreview() method |
| `.../editor/index.ts` (EditorActions interface) | **MODIFY** - Add openNotePreview() to interface |
