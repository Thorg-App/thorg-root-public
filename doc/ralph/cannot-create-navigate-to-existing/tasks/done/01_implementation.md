# Phase 01: Implementation

## Objective
Implement server-side structured response for note creation eligibility and client-side navigation to existing notes when creation is blocked due to name collision.

## Prerequisites
- None (first and only phase)

## Scope
### In Scope
- **Server (Kotlin)**:
  - Create `NoteCreationEligibilityReason` enum with all existing reasons (discover during implementation)
  - Extend `NoteCreationEligibilityApiReply` with `reason: NoteCreationEligibilityReason?` and `existingNotes: List<NotePreview>`
  - Populate `existingNotes` when reason is `NOTE_ALREADY_EXISTS`
  - Ensure TypeScript types are generated/updated

- **Client (TypeScript/VSCode)**:
  - Update `ThorgQuickPickCannotCreateItem` to include `existingNotes` and navigability flag
  - Update `QuickPickFormatter.cannotCreateNoteItem()` to use new response structure
  - Update label to "Cannot create. Go to existing 'X' instead?" when notes exist
  - Update `QuickSearchProvider.onDidAccept()` to handle navigation:
    - Single note: Navigate directly, close quick pick
    - Multiple notes: Show vault selection quick pick (use existing Asgard quick pick patterns)
  - Add vault selection quick pick for multi-vault scenario

### Out of Scope
- Making other reasons (besides `NOTE_ALREADY_EXISTS`) actionable
- Changing search result display or ranking

## Implementation Guidance

**Server-side key files:**
- `NoteCreationEligibilityApiReply.kt` - extend with enum reason and existingNotes
- Look for where `NoteCreationEligibilityResult` is converted to API reply - that's where to populate existingNotes
- Reuse existing `NotePreview` type (KISS principle)

**Client-side key files:**
- `QuickPickFormatter.ts` - update `cannotCreateNoteItem()` method
- `ThorgQuickPick.ts` - extend `ThorgQuickPickCannotCreateItem` interface
- `QuickSearchProvider.ts` - update `onDidAccept()` to handle navigation
- Look at existing Asgard quick pick patterns for vault selection implementation

**Enum discovery:**
- Search codebase for all `NoteCreationEligibilityResult` variants to enumerate all reasons
- At minimum: `NOTE_ALREADY_EXISTS`, `INVALID_FILE_NAME`

**Multi-vault vault selection:**
- Create a helper/function to show vault selection quick pick
- Use clear prompt like "Select vault for 'noteName'" or similar
- Leverage existing Asgard quick pick patterns

## Acceptance Criteria
- [ ] `NoteCreationEligibilityReason` enum exists with all discovered reasons
- [ ] `NoteCreationEligibilityApiReply` includes `reason` enum field
- [ ] `NoteCreationEligibilityApiReply` includes `existingNotes: List<NotePreview>` field
- [ ] Server populates `existingNotes` when note already exists
- [ ] TypeScript types updated/generated for new fields
- [ ] Quick pick item shows "Cannot create. Go to existing 'X' instead?" when note exists
- [ ] Selecting item with single existing note navigates to that note
- [ ] Selecting item with multiple existing notes shows vault selection
- [ ] Vault selection navigates to chosen note
- [ ] Invalid filename case still shows non-actionable "Cannot create" message
- [ ] No string parsing used on client for actionability determination
- [ ] Existing tests pass
- [ ] New tests added for:
  - Server returning existingNotes when note exists
  - Client navigation for single existing note
  - Client vault selection for multi-vault case

## Notes
- The `reasonWhyNotEligible: String?` field can remain for backward compatibility / human-readable display, but client logic should use the new enum `reason` field
- Use KISS: reuse existing `NotePreview` type, don't create new types unnecessarily
- For vault selection, check how similar patterns are implemented in Asgard quick picks
