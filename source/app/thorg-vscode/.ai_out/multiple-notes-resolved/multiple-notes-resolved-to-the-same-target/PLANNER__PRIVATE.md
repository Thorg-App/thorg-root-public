# Planner Private Context

## Status
- Round 1 revision complete. All MUST_FIX and SHOULD_FIX items incorporated. Plan updated.
- Ready for re-review.

## Key Decisions Made in Round 1

### 1. getContent replaced by getTransclusionContent (MUST_FIX 2)
- Chose to REMOVE `getContent` entirely and add `getTransclusionContent` that bundles metadata + content.
- Rationale: `getContent` was ONLY consumed by `StandardTransclusionView`. No other consumers exist. Replacing it eliminates the alignment problem cleanly. `getMetadataForWikiLink` stays because `WikiLinkView` needs metadata only.
- Risk: This changes the WikiLinkResolver interface more aggressively than the reviewer's Option A suggested. But since there are NO external consumers of WikiLinkResolver yet (verified in Round 0), this is safe and cleaner.

### 2. TabNote discriminated union (MUST_FIX 1)
- Adopted exactly as reviewer suggested: `ResolvedTabNote | LoopDetectedTabNote`.
- Placed types in `wiki-link.ts` for testability (buildTabNotes needs to return them).
- This naturally eliminates the "all notes loop" special case (NICE_TO_HAVE 4).

### 3. Single DEV_NOTES structure (SHOULD_FIX 1)
- `Record<string, readonly DevNote[]>` -- all entries are arrays, single-vault = length-1 array.
- No two-map lookup. Clean, DRY.

### 4. buildTabNotes pure function (SHOULD_FIX 2)
- Extracted the resolution + loop detection logic into a testable pure function.
- New files: `buildTabNotes.ts`, `buildTabNotes.test.ts`.
- This addresses the missing test coverage for StandardTransclusionView's state logic.

### 5. handleHeaderClick with selectedNoteId (SHOULD_FIX 3)
- Both single and multi-note cases now pass `selectedNoteId`.
- This is consistent -- every click from the editor includes the specific note ID.

## Files Read and Analyzed (cumulative)

### Round 0 (unchanged)
- All files from Round 0 remain valid and were re-verified.

### Round 1 (additional)
- Re-read `wiki-link.ts` to confirm `getContent` has no other purpose beyond StandardTransclusionView.
- Re-read `StandardTransclusionView.tsx` to confirm the two-call pattern (getMetadata then getContent).
- Re-read `DevWikiResolver.ts` to confirm the data structure and verify the single Record approach is feasible.
- Confirmed no `StandardTransclusionView.test.tsx` exists (Glob search returned empty).

## Remaining Concerns
- None. All questions resolved. Plan is clean and addresses all reviewer feedback.
- The plan is ready for re-review or implementation.
