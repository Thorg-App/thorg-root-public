# PLANNER Public Context

## Status
**PLAN READY FOR IMPLEMENTATION**

## Summary
Phase 01 implementation plan for "Cannot Create - Navigate to Existing Note" feature is complete and addresses all review feedback.

## Review Feedback Disposition

### Item 1: NotePreviewApiReply Conversion Strategy

| Feedback | Decision | Rationale |
|----------|----------|-----------|
| Reviewer recommended Option C (lighter type `ExistingNoteForNavigation`) | **REJECTED** - Using Option B (Minimal Factory) | Type proliferation avoided; client only uses `id`, `vault`, `name` from `NotePreviewApiReply` anyway |

**Chosen Approach**: Add non-suspend `fromMinimal(note: Note)` companion function to `NotePreviewApiReply`:
- Sets `truncatedMarkdown = ""` (not needed for navigation)
- Sets `wasMarkdownTruncated = false`
- Sets `nameTruncated = null` (not needed for navigation)
- Copies `id`, `name`, `vault`, `parentIds`, `isStub`, `title`, `description` directly from `Note`

### Item 2: EditorActions Method for NotePreview

| Feedback | Decision | Rationale |
|----------|----------|-----------|
| Need to specify how navigation will work | **ACCEPTED** - Add new method | Follows existing pattern with `getFilePath`, `getFilePathFromNote` |

**Chosen Approach**:
1. Add `getFilePathFromNotePreview(notePreview: NotePreview)` to `NoteUtil`
2. Add `openNotePreview(notePreview: NotePreview)` to `EditorActions` interface
3. Implement in `EditorActionsVSC`

## Key Clarifications Added to Plan

1. **NotePreviewApiReply Conversion**: Section 5.2 now specifies `fromMinimal()` factory approach with exact fields
2. **EditorActions Navigation**: Section 6.4 now specifies new `openNotePreview()` method and supporting `NoteUtil` function
3. **NoteAlreadyExistsInVault Handling**: Section 3 clarifies this variant maps to same enum with empty existingNotes
4. **Files to Modify**: Updated to include `NoteUtil.ts`, `EditorActionsVSC.ts`, `EditorActions` interface
5. **Implementation Order**: Updated with new Step 6 for NotePreview navigation support

## Implementation Order Summary

1. **Step 1-4**: Server changes (Kotlin)
2. **Step 5**: Client type updates (TypeScript)
3. **Step 6**: Add NotePreview navigation support (new)
4. **Step 7-8**: Client UI updates
5. **Step 9-11**: Build, test, integrate

## Files to Modify

### Kotlin (Server)
- `NoteCreationEligibilityReason.kt` - **CREATE**
- `NoteCreationEligibilityResult.kt` - **MODIFY**
- `IsNoteEligibleForCreationLogic.kt` - **MODIFY**
- `NoteCreationEligibilityApiReply.kt` - **MODIFY** (add `fromMinimal()`)
- `NotePreviewApiReply.kt` - **MODIFY** (add `fromMinimal()`)
- `NoteCreationEligibilityApiReplyTest.kt` - **MODIFY**

### TypeScript (Client)
- `SearchResponse.ts` - **MODIFY**
- `ThorgQuickPick.ts` - **MODIFY**
- `QuickPickFormatter.ts` - **MODIFY**
- `QuickSearchProvider.ts` - **MODIFY**
- `NoteUtil.ts` - **MODIFY** (add `getFilePathFromNotePreview()`)
- `EditorActionsVSC.ts` - **MODIFY** (add `openNotePreview()`)
- `EditorActions` interface - **MODIFY**

## Ready for Implementation

The plan is complete with all reviewer feedback addressed. Implementation can proceed.
