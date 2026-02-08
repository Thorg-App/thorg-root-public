# Cannot Create - Navigate to Existing Note

## Problem Statement
When doing quick search with time filters, if a note exists but is filtered out of results, the user sees "Cannot create note" but cannot navigate to that existing note. The server only returns a human-readable message string, forcing clients to parse text to extract note information.

## Goals
- Server returns structured data (enum reason + `NotePreview[]`) instead of just a message string
- For "note already exists" case, allow user to navigate to the existing note
- Handle multi-vault scenario with vault selection quick pick

## Non-Goals (Out of Scope)
- Making other "cannot create" reasons (besides `NOTE_ALREADY_EXISTS`) actionable
- Changing behavior when note IS in search results (user can already click on it)

## Solution Overview
Extend `NoteCreationEligibilityApiReply` to include a structured enum reason and a list of existing clashing notes (`NotePreview[]`). Update the VSCode client to display an actionable item "Cannot create. Go to existing 'X' instead?" that navigates to the note when selected. For multi-vault scenarios, show a vault selection quick pick.

## User-Facing Behavior

- **Behavior: Single existing note navigation**
  - GIVEN user is in quick search (with or without time filter)
  - AND note "hi2" exists in exactly one vault
  - WHEN user types "hi2"
  - AND note "hi2" is not in search results (filtered out)
  - THEN quick pick shows item: "Cannot create. Go to existing 'hi2' instead?"
  - WHEN user selects that item
  - THEN navigate to the existing note AND close quick pick

- **Behavior: Multi-vault note selection**
  - GIVEN user is in quick search
  - AND note "hi2" exists in multiple vaults
  - WHEN user types "hi2"
  - THEN quick pick shows item: "Cannot create. Go to existing 'hi2' instead?"
  - WHEN user selects that item
  - THEN show vault selection quick pick with clear messaging (e.g., "Select vault for 'hi2'")
  - WHEN user selects a vault
  - THEN navigate to that note AND close quick pick

- **Behavior: Invalid filename (no change)**
  - GIVEN user is in quick search
  - WHEN user types invalid filename
  - THEN quick pick shows "Cannot create note" with reason (no navigation action, as before)

## Key Decisions
| Decision | Choice | Rationale |
|----------|--------|-----------|
| Response structure | Enum reason + `NotePreview[]` | Structured data avoids string parsing; reuses existing `NotePreview` type (KISS) |
| UI label when navigable | "Cannot create. Go to existing 'X' instead?" | Clear call-to-action while explaining why creation isn't possible |
| Multi-vault UX | Vault selection quick pick | Consistent with existing Asgard quick pick patterns |
| Enum discovery | Implementation-time | Let planner enumerate all existing reasons during implementation |

## Key Types & Interfaces
| Type/Interface | Purpose | Location | Key Fields/Methods |
|----------------|---------|----------|-------------------|
| `NoteCreationEligibilityReason` (new enum) | Structured reason for ineligibility | Kotlin shared | `NOTE_ALREADY_EXISTS`, `INVALID_FILE_NAME`, etc. |
| `NoteCreationEligibilityApiReply` (extended) | Server response for note creation eligibility | Kotlin server | Add: `reason: NoteCreationEligibilityReason?`, `existingNotes: List<NotePreview>` |
| `ThorgQuickPickCannotCreateItem` (extended) | Quick pick item for cannot-create scenarios | VSCode extension | Add: `existingNotes: NotePreview[]`, `isNavigable: boolean` |

## Components / Architecture
1. **Server (Kotlin)**: Extend `NoteCreationEligibilityApiReply` to include enum reason and `existingNotes: List<NotePreview>`
2. **Shared Types**: Add `NoteCreationEligibilityReason` enum, update TypeScript types via generation
3. **VSCode Client**: Update `QuickPickFormatter` to create actionable items, update `QuickSearchProvider` to handle navigation, add vault selection for multi-vault

## Success Criteria
- [x] Server returns structured enum reason in `NoteCreationEligibilityApiReply`
- [x] Server returns `existingNotes: List<ExistingNoteForNavigation>` when note already exists
- [x] Client displays "Cannot create. Go to existing 'X' instead?" for existing notes
- [x] Selecting the item navigates to the note (single vault case)
- [x] Selecting the item shows vault picker then navigates (multi-vault case)
- [x] No string parsing on client side for determining actionability
- [x] Existing tests pass, new tests added for new behavior

## Phases Overview
| Phase | Name | Summary |
|-------|------|---------|
| 01 | implementation | Server enum + existingNotes, client navigation + vault selection |

See individual task file(s) in `./tasks/done/` for details.

Note: Single phase is appropriate as this is a well-scoped feature with tightly coupled server and client changes sharing the same mental model.

## Open Questions (if any)
- None - requirements are clear
