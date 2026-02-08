# Plan Review: Visit Pair Refactoring

## Executive Summary

The plan is fundamentally sound and follows good design principles (additive API, lazy computation, proper separation). However, there is **one critical issue** regarding the `outFactory` dependency that adds unnecessary complexity, and **one bug in the existing code** that the plan inadvertently exposes but does not acknowledge. With minor revisions, this plan is ready for implementation.

## Critical Issues (BLOCKERS)

### Issue 1: OutFactory dependency is over-engineering for warning logging

- **Description**: The plan proposes adding `outFactory: OutFactory` to `VisitEventsBundle` constructor solely to log warnings about orphaned UNFOCUS events.
- **Impact**: This transforms a simple data class into one with runtime dependencies, complicates construction at all call sites, breaks the clean "data-only" nature of the bundle, and adds cognitive load.
- **Recommendation**: **Do not add outFactory to VisitEventsBundle**. Instead:
  - Option A (PREFERRED - 80/20): Simply skip orphaned UNFOCUS events silently. This is data recovery, not an actionable warning. No one will act on these logs.
  - Option B: Return a sealed result with both pairs and any anomalies: `data class PairingResult(val pairs: List<VisitPair>, val anomalies: List<PairingAnomaly>)`. Let callers decide if they want to log.

## Major Concerns

### Concern 1: Existing histogram code has a cross-note pairing bug

- **Description**: `ThorgCoreGetVisitDurationDataForHistogram.kt` uses `events.allFlat().windowed(2,1)` which incorrectly pairs events ACROSS different notes. If Note A has FOCUS and Note B has UNFOCUS, they would be incorrectly paired.
- **Why this matters**: The plan cites this as the "before" code to simplify, but the "after" code with `allPairsFlat()` would produce DIFFERENT results (correct results). This is actually fixing a bug, not just simplifying.
- **Suggestion**: Acknowledge this as a bug fix, not just a refactoring. Update Phase 4 description to note that `allPairsFlat()` produces semantically correct results whereas the original code was buggy.

### Concern 2: API naming inconsistency

- **Description**: The plan has both `val pairsForNote: Map<NoteId, List<VisitPair>>` (property) and `fun pairsForNote(noteId: NoteId): List<VisitPair>` (method) with the same name.
- **Why**: Kotlin allows this but it's confusing. `bundle.pairsForNote` vs `bundle.pairsForNote(noteId)`.
- **Suggestion**: Rename the method to `fun getPairsForNote(noteId: NoteId)` or keep only the map property and let callers use `pairsForNote[noteId] ?: emptyList()`.

## Simplification Opportunities (PARETO)

### 1. Remove outFactory dependency entirely

**Current approach**: Add `outFactory` to constructor, log warnings for orphaned UNFOCUS.

**Simpler alternative**: Skip orphaned UNFOCUS silently in the pairing algorithm. Return only valid pairs.

**Value**:
- No constructor signature change
- No call-site modifications needed (beyond tests)
- `VisitEventsBundle` remains a pure data class
- Orphaned UNFOCUS is likely stale data from migration/corruption - logging it provides no actionable insight

### 2. Consider top-level extension function instead of adding methods to data class

**Current approach**: Add lazy property and methods directly to `VisitEventsBundle`.

**Simpler alternative**: Keep `VisitEventsBundle` unchanged, add:
```kotlin
fun List<VisitHistoryEvent>.toVisitPairs(): List<VisitPair>
fun VisitEventsBundle.getAllPairsFlat(): List<VisitPair>
fun VisitEventsBundle.getPairsForNote(noteId: NoteId): List<VisitPair>
```

**Value**:
- Zero modification to existing data class
- Extension functions are discoverable
- No lazy caching overhead (likely unnecessary for read-once data)

**Tradeoff**: Loses lazy caching. But is caching needed? If bundles are created per-request and used once, caching is overhead.

## Minor Suggestions

1. **File location**: Plan puts files in `jvmMain`. Confirm this is intentional and visit history is JVM-only (appears correct based on existing code).

2. **Test file naming**: Consider `VisitPairTest.kt` and `VisitEventsBundlePairingTest.kt` rather than `VisitPairUtilTest.kt` if you go with extension functions.

3. **Q3 - Should VisitPair include NoteId?**: Agree with plan's recommendation to not include it. If needed for `allPairsFlat()`, create a separate `NoteVisitPair` wrapper type later.

## Strengths

1. **Additive API design**: Preserves all existing functionality, new features are opt-in.

2. **Lazy computation**: Good performance consideration for callers that don't need pairs.

3. **Comprehensive edge case analysis**: Table in section 4 covers all realistic scenarios.

4. **Clear phased approach**: Each phase has a clear deliverable and can be verified independently.

5. **Correct handling of consecutive FOCUS**: Treating as auto-unfocus aligns with system semantics.

6. **Good test strategy**: Covers the right scenarios.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions Before Implementation:

1. **Remove `outFactory` from `VisitEventsBundle` constructor**. Either:
   - (PREFERRED) Skip orphaned UNFOCUS silently, OR
   - Return anomalies in a separate result structure

2. **Rename the method** `pairsForNote(noteId)` to avoid collision with property name. Suggest `getPairsForNote(noteId)` or removing it entirely (map access is sufficient).

3. **Acknowledge the bug fix** in Phase 4 - the existing histogram code has a cross-note pairing bug that the new API corrects.

### Optional Improvements:

- Consider extension functions instead of modifying `VisitEventsBundle` class body (keeps data class pure, no constructor changes needed).
