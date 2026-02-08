# Plan Review: Remove `updatedMillis()` Fallback from `lastVisitedMillis()`

## Executive Summary

The plan is well-scoped, accurate, and proportional to the change. It correctly identifies all affected files, correctly analyzes the Lucene indexing/sorting implications, and proposes sound test updates. One major concern: the plan should explicitly address whether a secondary Lucene sort on `UPDATED_MILLIS` is desired for the empty-query path, since losing deterministic ordering of unvisited notes is a UX regression that may or may not be intentional.

## Critical Issues (BLOCKERS)

None.

## Major Concerns

- **Concern: Unvisited notes lose deterministic ordering in empty-query results.**
  - **Why:** Currently, unvisited notes sort by modification date (via the `updatedMillis()` fallback). After the change, all unvisited notes get `VISITED_MILLIS = 0` and their relative order is determined by Lucene's internal doc ID tiebreaker, which is essentially non-deterministic from the user's perspective. In `QueryFactory.kt` line 152, the empty-query sort is `Sort(SortField(VISITED_MILLIS.fieldName, SortField.Type.LONG, true))` with NO secondary sort field. This means when a user opens search with an empty query, the unvisited notes section will appear in arbitrary order rather than by recency.
  - **Suggestion:** Explicitly decide whether this is acceptable UX. If not, add a secondary `SortField` on `UPDATED_MILLIS` to the Lucene sort:
    ```kotlin
    sort = Sort(
      SortField(VISITED_MILLIS.fieldName, SortField.Type.LONG, true),
      SortField(UPDATED_MILLIS.fieldName, SortField.Type.LONG, true),
    )
    ```
    This would give visited notes priority (sorted by visit date), and unvisited notes would fall back to modification date ordering. The existing "mod date testing" tests would continue to pass with minimal adjustment. **#QUESTION_FOR_HUMAN: Is losing deterministic ordering of unvisited notes in empty-query results intentional, or should we add a secondary sort on `UPDATED_MILLIS`?**

## Simplification Opportunities (PARETO)

- **If secondary sort is added**: The two "mod date testing" tests (lines 102-132) may need only minor adjustment (removing direct `lastVisitedMillis` assertions about fallback) rather than a full rewrite. The ordering assertions could remain largely intact since unvisited notes would still sort by modification date via Lucene's secondary sort.

- **Test update for test 2 (lines 115-132)**: The plan says to verify returned notes are "a subset of the full set of unvisited notes." This is a very weak assertion -- it would pass even if results were random. If we keep non-deterministic ordering, at minimum assert that all returned notes have `lastVisitedMillis() == 0L` rather than just "are unvisited."

## Minor Suggestions

1. **Plan Phase 3, Test 1 assertion**: The plan says to "verify that all notes in this tail group have `lastVisitedMillis() == 0L`." This is a good assertion but consider also verifying `notesThatComeAfterVisitedNotes.size == maxResultCount - notesWithSetVisitDate.size` to confirm the expected count.

2. **`delay` usage on line 141 of the test file**: The test file already uses `delay(2)` on line 141 in the "empty query works with timestamp cut offs" block. This violates the project's testing standards (no blind delays). Not in scope for this change, but worth noting as a pre-existing issue.

3. **QueryFactory.kt line 151 comment**: The comment says "most recently updated notes are returned first" but should say "most recently visited notes." This is a pre-existing inaccuracy that could be fixed as a drive-by.

4. **Phase 4 (dendron note)**: The plan says to remove the sentence about fallback on line 13. Also consider updating lines 17-19 which describe sorting by "most recently updated date" -- with the change, this should reference "most recently visited date" or be updated to reflect the new semantics.

## Strengths

- **Thorough consumer analysis**: Phase 5's table of consumers with safety reasoning is excellent. Each consumer was verified and the reasoning is sound -- I confirmed `VisitDateMatchThresholdAwareSorter`, `IndexDocumentFactory`, `NoteCreationAPIImpl`, and `QueryFactory` are all safe.
- **Correct Lucene analysis**: The plan correctly identifies that `VISITED_MILLIS` is stored in both `LongPoint` (range queries) and `NumericDocValuesField` (sorting), and correctly reasons about the impact of `0L`.
- **RecentlyUsedNotesIntegTest correctly excluded**: Verified the test at line 50-51 only checks `sortedDescending()` on notes that have visit history, so `0L` unvisited notes sorting last is fine.
- **Clean scope**: 4 files, one-line behavioral change with aligned docs/tests. Proportional complexity.

## Verdict

- [x] APPROVED WITH MINOR REVISIONS

**The plan is sound and can proceed.** The one open question (#QUESTION_FOR_HUMAN above) about secondary sort on `UPDATED_MILLIS` should be answered before implementation, as it affects the test update strategy. If secondary sort is desired, the test changes become simpler. If not desired, the test changes proposed in the plan are appropriate (but strengthen the assertions as noted).

**PLAN_ITERATION: Can be skipped** if the human answers the secondary sort question inline. The plan does not need a full replanning cycle -- the implementor can adapt based on the answer.
