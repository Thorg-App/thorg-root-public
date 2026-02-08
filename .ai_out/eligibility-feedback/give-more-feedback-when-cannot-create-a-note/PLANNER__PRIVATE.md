# Planner Private State

## Analysis Status
- [x] Read existing `IsNoteEligibleForCreationLogic.kt` - understands eligibility checking
- [x] Read existing `NoteCreationEligibilityResult.kt` - sealed class with all failure reasons
- [x] Read `NotesPreviewApiReply.kt` - current API structure with boolean only
- [x] Read `SearchReply.kt` - internal data class passing eligibility
- [x] Read `SearchQueryExecutorImpl.kt` - where SearchReply is constructed
- [x] Read `NewNoteInSearchEligibilityChecker.kt` - delegates to IsNoteEligibleForCreationLogic
- [x] Read `ControllerGetNotePreviews.kt` - HTTP controller
- [x] Read `SearchResponse.ts` - client interface
- [x] Read `QuickPickFormatter.ts` - formats items for VSCode QuickPick
- [x] Read `ThorgQuickPick.ts` - QuickPick item types
- [x] Read `QuickSearchProvider.ts` - consumes search response
- [x] Read existing tests for patterns

## Key Findings

### Data Flow Traced
```
SimpleSearchRequest
  -> SearchQueryExecutorImpl.searchInternal()
  -> NewNoteInSearchEligibilityChecker.checkEligibility() [returns NoteCreationEligibilityApiReply]
  -> SearchReply [has noteCreationEligibility: NoteCreationEligibilityApiReply]
  -> ControllerGetNotePreviews.bySearch()
  -> NotesPreviewApiReply [has noteCreationEligibility: NoteCreationEligibilityApiReply]
  -> Client SearchResponse [has noteCreationEligibility: NoteCreationEligibility]
  -> QuickSearchProvider -> QuickPickFormatter.formatResultsForQuickSearchWithCreateOption()
```

### Existing Logic Already Handles All Cases
`IsNoteEligibleForCreationLogic.checkEligibility()` returns:
- `Eligible` - can create
- `NoteAlreadyExists(noteName)` - exact match exists (any vault)
- `NoteAlreadyExistsInVault(noteName, vaultName)` - used for vault-specific check
- `InvalidFileName(noteName, reason)` - file system issues

## Decisions Made

1. **API Structure**: New `NoteCreationEligibilityApiReply` nested within `NotesPreviewApiReply`
2. **Field names**: `isEligibleForNewNote`, `noteNameForCreation`, `reasonWhyNotEligible`
3. **Message format**: Human-readable strings with note name embedded
4. **UI treatment**: Show as disabled QuickPick item with reason as detail
5. **Conversion location**: `NoteCreationEligibilityApiReply.Companion.from()` (keeps mapping with API type)
6. **Message constants**: In companion object for maintainability
7. **Method approach**: Replace `isEligible()` with `checkEligibility()` directly (no proliferation)
8. **TypeScript interface**: In `SearchResponse.ts` (simpler, keeps related types together)
9. **Test patterns**: GIVEN/WHEN/THEN with `AsgardDescribeSpec`

## Review Feedback Resolution

### Accepted (5 items)
1. Replace `isEligible()` with `checkEligibility()` directly - incorporated
2. Conversion function in companion object - incorporated
3. TypeScript interface in `SearchResponse.ts` - incorporated
4. Test naming with GIVEN/WHEN/THEN - incorporated
5. Human-readable messages in companion object constants - incorporated

### Rejected (1 item)
**Remove `noteNameForCreation` field** - REJECTED
- User explicitly requested this field in original task
- Designed for future prefix search functionality
- Minimal overhead (simple string field)
- Action: Keep field with clear KDoc/TSDoc explaining purpose

## Risks Identified

1. **Serialization**: Need to ensure new class has proper `@Serializable` and `@Serdeable` annotations
2. **Null handling**: `reasonWhyNotEligible` is null when eligible; TypeScript needs to handle this

## Implementation Notes for Implementor

### Server-Side Key Points
- `NoteCreationEligibilityApiReply` goes in `thorgServer` (not `thorgCore`) because it's API-specific
- Use `NoteCreationEligibilityApiReply.Companion.from()` for conversion
- Human-readable message constants in companion object
- Replace `isEligible()` with `checkEligibility()` - no backward compatibility needed

### Client-Side Key Points
- New item type `ThorgQuickPickCannotCreateItem` should NOT be selectable
- Use VSCode QuickPickItem's support for disabled items if available, or just ignore selection
- `NoteCreationEligibility` interface in `SearchResponse.ts`

## Plan Status
- [x] Plan created (v1)
- [x] Public summary written (v1)
- [x] Private state documented (v1)
- [x] Review feedback received
- [x] Plan revised based on feedback (v2)
- [x] Public summary updated (v2)
- [x] Private state updated (v2)
- [x] Ready for convergence
