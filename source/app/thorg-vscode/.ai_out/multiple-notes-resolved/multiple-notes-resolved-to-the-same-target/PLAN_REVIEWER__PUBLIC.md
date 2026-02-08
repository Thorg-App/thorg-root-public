# Plan Review: Multiple Notes Resolved to the Same Wiki Link Target

## Round 2 -- Re-Review After Planner Revisions

## Executive Summary

The updated plan properly addresses all 2 blocking issues and all 4 should-fix items from Round 1. The `TabNote` discriminated union replaces fragile parallel arrays, `getTransclusionContent` eliminates the metadata/content alignment problem, `DEV_NOTES` is a single `Record<string, readonly DevNote[]>`, and `buildTabNotes` provides a testable pure function with explicit test cases. The plan is now clean, well-structured, and ready for implementation. One minor inconsistency noted (unused `loopDetected` in `TransclusionState`), which is trivially fixable during implementation.

## Round 1 Feedback Verification

### MUST_FIX 1: Fragile Parallel Arrays -- RESOLVED

The plan introduces `ResolvedTabNote`, `LoopDetectedTabNote`, and `TabNote` discriminated union (Section 2, lines 149-162). Phase 4 Step 1 extracts `buildTabNotes(transclusionNotes, ancestorPath): readonly TabNote[]` as a pure function. Phase 4 Step 2 replaces the four separate `useState` calls (`metadata`, `content`, `loopPath`, `loopStatusPerNote`) with a single `tabNotes: readonly TabNote[]` and `activeTabIndex: number`. This is correct and eliminates the index-alignment fragility.

### MUST_FIX 2: Metadata/Content Index Alignment -- RESOLVED

The plan adds `getTransclusionContent(wikiLinkTarget: WikiLinkTarget): Promise<readonly TransclusionNote[]>` to `WikiLinkResolver`, where `TransclusionNote` bundles `metadata` and `content` together. The old `getContent` method is removed (it had no other consumers). This eliminates the two-call alignment problem entirely and is also more performant (one async call instead of two). The reasoning for keeping `getMetadataForWikiLink` (used by `WikiLinkView` which does not need content) is sound.

### SHOULD_FIX 1: Single DEV_NOTES Record -- RESOLVED

Phase 2 Step 2 specifies `Record<string, readonly DevNote[]>` with single-vault notes as length-1 arrays. All existing notes get `vaultName: 'default-vault'`. One data structure, one lookup path.

### SHOULD_FIX 2: Test Plan for StandardTransclusionView -- RESOLVED

Section 5 specifies `buildTabNotes.test.ts` with 6 explicit test cases: single resolved, single loop, multi all-resolved, multi all-loop, multi mixed, and empty input. Pure function extraction makes this straightforward Vitest testing without React rendering concerns.

### SHOULD_FIX 3: handleHeaderClick for Multi-Note -- RESOLVED

Phase 4 Step 6 explicitly states: multi-note passes `selectedNoteId: tabNotes[activeTabIndex].metadata.id`, single-note passes `selectedNoteId: tabNotes[0].metadata.id`. Both call `onWikiLinkClick({ target, alias, selectedNoteId })`.

### SHOULD_FIX 4: Playwright vs Vitest Scope -- RESOLVED

Section 5 clarifies: Playwright screenshots for manual visual validation during development. Unit tests (Vitest) for state logic via `buildTabNotes`. Formal Playwright test files are a follow-up.

### NICE_TO_HAVE Items -- Appropriately Handled

- **NICE_TO_HAVE 1** (selectedNoteId naming): Rejected with sound reasoning. Acceptable.
- **NICE_TO_HAVE 2** (activeTabIndex reset): Noted, will add code comment. Phase 4 Step 3 shows `activeTabIndex = 0` set inside the effect.
- **NICE_TO_HAVE 3** (aria-label on badge): Incorporated in Phase 3 Step 2.
- **NICE_TO_HAVE 4** (all-notes-loop elimination): Falls out naturally from `TabNote` union; Section 5 explicitly confirms "no special case needed."

## New Issues Introduced by Revisions

### MINOR: Stale `loopDetected` in TransclusionState Type

The plan states the state machine remains `'loading' | 'resolved' | 'loopDetected' | 'notFound' | 'error'` (Phase 4 Step 2). However, with the `TabNote` approach, the top-level `loopDetected` state is no longer set anywhere -- loop detection is per-tab within `TabNote.kind`, not a component-level state. The `loopDetected` variant should be removed from `TransclusionState` during implementation, leaving `'loading' | 'resolved' | 'notFound' | 'error'`.

**Impact:** Trivial. The implementer will notice this naturally since the `loopDetected` state will have no setter and no rendering path.

**Recommendation:** Remove `loopDetected` from `TransclusionState` during Phase 4 implementation.

### OBSERVATION: `NoteContent.vaultName` Redundancy

Both `WikiLinkMetadata.vaultName` and `NoteContent.vaultName` exist, and within `TransclusionNote` both are present. This is slightly redundant but not harmful -- each type is independently meaningful. `NoteContent` may have standalone uses in the future. No action needed.

## Strengths (Unchanged from Round 1 + New)

1. **Phase ordering is correct.** Types first, then mock data, then consumers. Compile-time errors guide the work.
2. **Lazy tab rendering** with `key={metadata.id}` for forced remount is correct React.
3. **Dropdown over modal** for wiki-link selection is the right UX decision.
4. **`buildTabNotes` pure function extraction** enables reliable unit testing without React rendering.
5. **`getTransclusionContent` is simpler than the original two-call approach** -- fewer async calls, no alignment problem, one less method on the interface.
6. **Single `DEV_NOTES` record** eliminates the two-map lookup complexity.
7. **Review disposition section** in the plan is thorough and transparent about what was accepted, rejected, and why.
8. **Scope remains well-bounded** -- all changes within `thorg-wysiwyg-editor-ts`.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Minor Revision Required

1. **During implementation** (not blocking): Remove `loopDetected` from `TransclusionState` type since loop detection is now per-tab via `TabNote.kind`, not a component-level state.

This is not a plan revision -- it is a trivial cleanup the implementer should apply during Phase 4. The plan is ready for implementation.
