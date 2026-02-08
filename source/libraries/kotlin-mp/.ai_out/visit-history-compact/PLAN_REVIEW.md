# Plan Review: Visit History Compact Format Implementation

## Executive Summary

The plan is well-structured and technically sound. It correctly identifies the core simplification opportunity: writing complete `VisitPair` records instead of separate FOCUS/UNFOCUS events. The phased approach with proper dependencies is sensible. However, there are a few concerns around API compatibility impact and the scope of changes to public interfaces that need clarification.

## Critical Issues (BLOCKERS)

### 1. API Breaking Change Scope Underestimated

**Issue:** The plan mentions changing `VisitEventsBundle` from `Map<NoteId, List<VisitHistoryEvent>>` to `Map<NoteId, List<VisitPair>>`, but does not fully address the impact.

**Impact:** Multiple test files and at least one production file (`VisitHistoryService.getAllVisitEventsForUser`) reference this interface. The plan mentions "check all callers" but does not commit to a strategy.

**Affected locations (from codebase search):**
- `VisitHistoryService.getAllVisitEventsForUser()` (public interface)
- 14+ test files calling `getAllVisitEventsForUser()`
- `ThorgCoreGetVisitDurationDataForHistogram.kt` (sandbox)

**Recommendation:** The plan should explicitly state:
1. Whether `getAllVisitEventsForUser()` will return `VisitPairsBundle` (new type) or keep backward compatibility
2. If changing return type, list all callers that need updating
3. Consider whether a new method `getAllVisitPairsForUser()` would be cleaner to avoid breaking existing code

### 2. NoteId Missing in Write Path

**Issue:** Step 4.1 proposes changing the channel to carry `VisitPair` and notes "We need `noteId` to determine which file to write to." However, the plan then introduces `VisitPairWriteRequest` in Step 4.2, which solves this.

**Impact:** Minor - the plan is internally consistent, but Step 4.1's "Option A: Modify existing channel" comment is misleading since Option A alone does not work without `noteId`.

**Recommendation:** Clarify that Option A is actually "change channel type to `VisitPairWriteRequest`" not just `VisitPair`. The current text suggests two options where only one is viable.

## Major Concerns

### 1. Cache Type Change Incomplete

**Concern:** The plan mentions `LastVisitEventsCache` (Step 4.7) needs updating from `VisitHistoryEvent` to `VisitPair`, but the rationale and implications are vague.

**Why:** `LastVisitEventsCache` is used to track the last recorded event per note for validation purposes (preventing duplicate events). With `VisitPair`, the semantics change - we now track the last recorded *pair*, and validation needs to check `newPair.focusTimestampMillis >= lastPair.unfocusTimestampMillis`.

**Suggestion:** Add explicit details:
- New cache type: `MutableMap<NoteId, VisitPair>`
- New cache method: `put(noteId: NoteId, visitPair: VisitPair)`
- Validation logic: Use `lastPair.unfocusTimestampMillis` for overlap checking

### 2. Open Questions Should Be Resolved

**Concern:** The plan lists two "Open Questions" that should be decided before implementation:
1. Cache format (answered in plan but marked as question)
2. API compatibility (critical - not fully resolved)

**Suggestion:** Resolve these in the plan. Don't leave them for implementers.

## Simplification Opportunities (PARETO)

### 1. Consider Keeping toVisitPairs() for Read Path

**Current approach:** Plan suggests removing `toVisitPairs()` utility.

**Simpler alternative:** Keep `toVisitPairs()` as a read-time transformation. This allows:
- Backward compatibility: Old files (in `v` directory) can still be read if needed
- Simpler migration path: No data loss concerns
- Fewer breaking changes: `getAllVisitEventsForUser()` could internally read events and convert to pairs

**Value:** Reduces scope of changes, maintains backward compatibility if ever needed.

### 2. Directory Change Could Be Simpler

**Current approach:** Change from `v` to `vh` in code.

**Alternative:** Make directory name configurable via a constant. If we ever need versioning again, we have a single point of change.

**Value:** Minor, but fits KISS principle.

## Minor Suggestions

1. **Step 1.2 validation:** Add test case for Long.MAX_VALUE edge case (overflow when computing unfocusTimestampMillis).

2. **Step 1.3 test file location:** Consider placing in same package as `VisitPair.kt` following existing patterns (`VisitPairUtilTest.kt` is at `thorgCore/src/jvmTest/kotlin/com/thorg/core/visitHistory/data/`).

3. **Phase 7 documentation:** The plan states "Self-healing is no longer needed" but should explain WHY more clearly - because atomic pair writes mean there can be no dangling FOCUS (FOCUS is only written together with UNFOCUS).

4. **Step 3.1 validation:** The plan says "new pair's focus timestamp must be >= last pair's unfocus timestamp." This is correct but should explicitly handle the empty file case (first write).

5. **Naming consistency:** `compactSerialized()` / `uncompactDeserialize()` - consider `toCompactString()` / `fromCompactString()` for Kotlin idiom alignment with `toString()` / `fromString()`.

## Strengths

1. **Clear problem statement:** The plan correctly identifies that `ClosedFocusWindow` already contains paired data, making the current two-event write redundant.

2. **Phased approach:** Dependencies between phases are correctly identified. Phases 4 and 5 can be parallelized.

3. **Risk identification:** Partial write and race condition risks are acknowledged with mitigations.

4. **Self-healing removal:** Correctly identifies that atomic pair writes eliminate the need for self-healing logic.

5. **File format simplicity:** `<focusTimestampMillis>:<durationOfVisitMillis>` is straightforward and human-readable.

6. **Test strategy:** Covers unit tests, integration tests, and identifies tests to remove.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions Before Implementation

1. **Resolve API compatibility question:** Explicitly state whether `getAllVisitEventsForUser()` signature changes or a new method is added. List all callers that need updating.

2. **Clarify Step 4.1:** The channel type must be `VisitPairWriteRequest`, not just `VisitPair`. Remove the confusing "Option A/Option B" framing since only one option is viable.

3. **Detail cache changes:** Provide explicit details for `LastVisitEventsCache` transformation including the new validation logic.

---

**Reviewed:** 2026-01-17
**Reviewer:** Plan Reviewer (Claude)
