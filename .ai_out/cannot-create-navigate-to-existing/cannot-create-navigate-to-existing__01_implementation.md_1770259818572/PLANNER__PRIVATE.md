# PLANNER Private Context

## Session Summary
Created detailed implementation plan for Phase 01 of "Cannot Create - Navigate to Existing Note" feature.

## Key Discoveries

### Server Architecture
- `NoteCreationEligibilityResult` is a sealed class with 4 variants: `Eligible`, `NoteAlreadyExists`, `NoteAlreadyExistsInVault`, `InvalidFileName`
- `IsNoteEligibleForCreationLogic` already queries `noteNameIndex.notesForName()` to get existing notes but discards the list after checking if it's empty
- `NewNoteInSearchEligibilityChecker` wraps the logic and converts to API reply

### Client Architecture
- `ThorgQuickPickCannotCreateItem` currently only stores `reason: string` (human-readable)
- `QuickSearchProvider.onDidAccept()` currently returns early for cannot-create items (no action)
- `CreateNewNoteHandler.showVaultPicker()` provides a reusable pattern for vault selection using `AsgardQuickPick`

### Type Synchronization
- TypeScript types are **manually maintained** mirrors - no auto-generation
- `NoteCreationEligibility` in TS must be manually updated to match Kotlin changes

## Design Decisions Made

1. **Enum values**: Collapsed `NoteAlreadyExists` and `NoteAlreadyExistsInVault` into single `NOTE_ALREADY_EXISTS` - the distinction is internal only
2. **Data location**: Recommended adding `existingNotes: List<Note>` to `NoteCreationEligibilityResult.NoteAlreadyExists` to keep data with result (SRP)
3. **Vault picker**: Reuse `AsgardQuickPick<NotePreview>` pattern from `CreateNewNoteHandler`
4. **Backward compat**: Keep `reasonWhyNotEligible` string field for human-readable display

## Implementation Complexity Assessment
- Server changes: Medium (extend existing types, pass through existing data)
- Client changes: Medium (new UI behavior, vault picker integration)
- Risk: Low (follows existing patterns, backward compatible)

## Files Researched
- NoteCreationEligibilityApiReply.kt (main server type)
- NoteCreationEligibilityResult.kt (internal result type)
- IsNoteEligibleForCreationLogic.kt (eligibility logic)
- NewNoteInSearchEligibilityChecker.kt (search integration)
- NoteNameIndex.kt (index interface)
- SearchResponse.ts (TS type mirror)
- ThorgQuickPick.ts (quick pick item types)
- QuickPickFormatter.ts (item creation)
- QuickSearchProvider.ts (search UI handler)
- CreateNewNoteHandler.ts (vault picker pattern)

## Review Iteration 1 - Feedback Response

### Review Item 1: NotePreviewApiReply Conversion Strategy

Reviewer recommended Option C (lighter type).

**Decision: REJECTED Option C, ACCEPTED Option B (Minimal Factory)**

Rationale:
- Creating a new `ExistingNoteForNavigation` type adds type proliferation
- `NotePreviewApiReply` already has `id`, `vault`, `name` - client only needs these for navigation
- Adding `fromMinimal(note: Note)` non-suspend factory is simpler than:
  - Threading `PreviewConversionRequest` (Option A)
  - Creating new type (Option C)
- The `truncatedMarkdown` field will be empty but that's fine - client ignores it for navigation

### Review Item 2: EditorActions Method for NotePreview

Reviewer asked for clarification.

**Decision: ACCEPTED - Add new method**

- Add `getFilePathFromNotePreview(notePreview: NotePreview)` to `NoteUtil`
- Add `openNotePreview(notePreview: NotePreview)` to `EditorActions` interface
- Implement in `EditorActionsVSC`
- Follows existing patterns (`getFilePath`, `getFilePathFromNote`)

### Additional Clarifications Added
- Handling of `NoteAlreadyExistsInVault` (maps to same enum, empty existingNotes since caller knows vault)
- Updated Files to Modify Summary with new files
- Updated Implementation Order with new Step 6

## Status
**Plan is READY FOR IMPLEMENTATION**
