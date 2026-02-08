# Plan Review - Private Notes

## Verification Steps Performed

1. Read `AbstractNote.kt` lines 46-57: Confirmed the fallback is `this.updatedMillis()` on line 55, exactly as the plan states.
2. Read `Note.kt` lines 77-81: Confirmed KDoc says "We will use updated as fall back value if visit history does not have value for this note." -- needs updating as plan states.
3. Read `EmptySpaceInQueryPrioritizesVisitedDataIntegTest.kt` in full: Confirmed the two tests in "mod date testing" block (lines 99-133) assert fallback-to-mod-date behavior.
4. Read `QueryFactory.kt` lines 140-159: Confirmed empty-query path uses single `SortField(VISITED_MILLIS)` with no secondary sort. This is the key finding that led to the major concern.
5. Read `VisitDateMatchThresholdAwareSorter.kt` in full: Sorts by `lastVisitedMillis()` descending within score groups. Unvisited notes (0L) will sort to bottom. Safe.
6. Checked `RecentlyUsedNotesIntegTest.kt`: Only asserts `sortedDescending()` -- safe with 0L.
7. Read dendron note: Confirmed fallback language on line 13 and related content on lines 17-19.

## Key Decision Point for Human

The secondary sort question is the most important feedback. The options are:

**Option A: No secondary sort (plan as-is)**
- Unvisited notes in empty-query results appear in arbitrary order
- Semantically pure: `VISITED_MILLIS` sort means visited millis only
- Tests need to be weakened (no ordering assertion for unvisited notes)

**Option B: Add secondary sort on UPDATED_MILLIS**
- Unvisited notes in empty-query results appear in mod-date order
- Better UX: users see recently modified notes higher
- Tests need minimal adjustment
- Slight semantic impurity: sort key is "visited then modified" but the code is explicit about it

I suspect Option B is better from a UX perspective, but the human should decide. The code change to `AbstractNote.kt` is the same either way -- the secondary sort is orthogonal to removing the fallback from `lastVisitedMillis()`.

## Risk Assessment

- **Low risk overall**: The change is well-scoped and the consumer analysis is thorough.
- **Test flakiness risk**: If no secondary sort and tests assert arbitrary ordering properties, tests could become flaky. The plan mitigates this by weakening assertions.
- **No breaking API changes**: `lastVisitedMillis()` return type unchanged, just different value for the no-visit-history case.
