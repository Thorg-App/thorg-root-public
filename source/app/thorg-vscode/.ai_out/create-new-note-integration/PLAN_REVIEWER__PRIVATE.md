# Plan Reviewer Private Context

## Review Session Notes

### Files Examined

1. `/usr/local/workplace/thorg-root/source/app/thorg-vscode/thorg-core-shared-ts/src/core/editor/EditorActions.ts`
   - Current: Single method `openNoteInEditor(notePreview: MatchedNotePreview): void`

2. `/usr/local/workplace/thorg-root/source/app/thorg-vscode/src/vscode/editor/EditorActionsVSC.ts`
   - Uses `NoteUtil.getFilePath(notePreview)` for path construction
   - Private method `openFilePathInVSCode` is async but public method doesn't await

3. `/usr/local/workplace/thorg-root/source/app/thorg-vscode/thorg-core-ts/src/core/thorgClient/util/NoteUtil.ts`
   - `getFilePath` constructs: `${result.preview.vault}/${result.preview.name}.md`
   - Note structure is `MatchedNotePreview` which has nested `preview` object

4. `/usr/local/workplace/thorg-root/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/data/Note.ts`
   - `Note` interface has `vault` and `name` directly (not nested)
   - This is why plan proposes different method - structure difference

5. `/usr/local/workplace/thorg-root/source/app/thorg-vscode/thorg-core-shared-ts/src/core/logging/data/ValType.ts`
   - `NOTE_NAME` exists (line 60)
   - `VAULT_NAME` does NOT exist

### Key Observations

1. **Type Structure Difference**:
   - `MatchedNotePreview.preview.vault` / `MatchedNotePreview.preview.name`
   - `Note.vault` / `Note.name`

   This justifies having two methods, but the path construction logic is the same.

2. **NoteUtil Location**: In `thorg-core-ts` (NodeJS layer), which is appropriate.

3. **AsgardQuickPick Pattern**: Factory creates instances, `show()` returns selection, `dispose()` required.

4. **Server APIs Confirmed**:
   - `getVaultChoicesForNoteCreation(request: GetVaultChoicesForNewNoteApiRequest): Promise<VaultChoicesApiReply>`
   - `createNewNote(request: CreateNoteApiRequest): Promise<CreateNoteApiReply>`

### Potential Issues I Considered But Ruled Out

1. **Should CreateNewNoteHandler be in thorg-core-ts?**
   - No, because `AsgardQuickPickFactory` interface is in `thorg-core-shared-ts` but the implementation (`AsgardQuickPickFactoryVSC`) is VSCode-specific
   - The handler needs the concrete factory, not just the interface

2. **Should there be a common interface for Note/MatchedNotePreview?**
   - Considered but rejected as over-engineering
   - The structures serve different purposes

3. **Error propagation pattern**
   - Plan correctly wraps in try-catch at the call site in QuickSearchProvider
   - Uses `ErrorProcessor.processDecoratedError` which is the established pattern

### Review Confidence Level

High confidence in the review. The plan is straightforward, follows existing patterns, and the suggested revisions are minor enhancements to maintain DRY principles.
