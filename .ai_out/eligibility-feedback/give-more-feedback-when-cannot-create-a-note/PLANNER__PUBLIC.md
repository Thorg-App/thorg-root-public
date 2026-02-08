# Plan Summary: Give More Feedback When Cannot Create a Note

## Problem
Users cannot create notes from search but have no idea WHY. The server already knows the reason (note exists, invalid filename) but only sends a boolean to the client.

## Solution Overview
Extend the API to return eligibility details, then show a helpful message in the UI.

## Implementation Phases

### Phase 1: Server-Side API Enhancement
- Create `NoteCreationEligibilityApiReply` with: `isEligibleForNewNote`, `noteNameForCreation`, `reasonWhyNotEligible`
- Conversion function in `NoteCreationEligibilityApiReply.Companion.from()` - keeps mapping with API type
- Human-readable messages defined as constants in companion object (maintainability)
- **Replace** `isEligible()` with `checkEligibility()` directly (no method proliferation)
- Update data flow: `NewNoteInSearchEligibilityChecker` -> `SearchReply` -> `NotesPreviewApiReply`

### Phase 2: Client-Side Interface Update
- Add `NoteCreationEligibility` interface in `SearchResponse.ts` (simpler - keeps related types together)
- Matches server API structure

### Phase 3: Client-Side UI Enhancement
- Add `ThorgQuickPickCannotCreateItem` type for displaying "cannot create" feedback
- Update `QuickPickFormatter` to show reason when not eligible
- Users will see "Cannot create note: A note named 'X' already exists"

## Key Design Decisions

1. **DRY**: Reuse existing `NoteCreationEligibilityResult` sealed class, just add conversion to API format
2. **Human-readable messages**: Defined server-side in companion object constants, sent to client as-is
3. **No method proliferation**: Replace `isEligible()` with `checkEligibility()` directly
4. **`noteNameForCreation` field**: Included by explicit user request for future prefix search functionality (with clear KDoc/TSDoc)

## Files Changed
- **Server (Kotlin)**: `NoteCreationEligibilityApiReply.kt` (new), `NewNoteInSearchEligibilityChecker.kt`, `SearchReply.kt`, `NotesPreviewApiReply.kt`, `SearchQueryExecutorImpl.kt`
- **Client (TypeScript)**: `SearchResponse.ts`, `ThorgQuickPick.ts`, `QuickPickFormatter.ts`, `QuickSearchProvider.ts`

## Testing Strategy
- Server unit tests for conversion logic (GIVEN/WHEN/THEN pattern, `AsgardDescribeSpec`)
- Server integration tests for API response
- Client unit tests for formatter
- Visual verification for UI

## Estimated Complexity
- **Server changes**: Medium (straightforward data structure changes)
- **Client changes**: Low-Medium (UI display logic)
- **Risk**: Low (additive changes, no breaking changes to internal logic)

## Review Status
- Plan reviewed and revised based on feedback
- 5 suggestions accepted and incorporated
- 1 suggestion rejected with documented rationale (user explicit request for `noteNameForCreation`)

See `PLAN.md` for full implementation details.
