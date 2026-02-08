# Plan: Remove `updatedMillis()` Fallback from `lastVisitedMillis()`

## Problem Understanding

**Goal**: When a note has no visit history, `lastVisitedMillis()` should return `0L` instead of falling back to `updatedMillis()`. This makes the semantic contract honest: "last visited" means "last visited", not "last visited or last modified". Notes without visit history will naturally sort to the bottom (epoch 0 = oldest possible timestamp).

**Key Constraint**: The Lucene index stores `lastVisitedMillis` in both `LongPoint` (for range queries) and `NumericDocValuesField` (for sorting). Empty-query results and recently-used-notes both sort descending by `VISITED_MILLIS`. With `0L`, unvisited notes will sort last in both paths -- this is the desired behavior.

## Implementation Phases

### Phase 1: Core Behavioral Change (1 file)

**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/AbstractNote.kt` (line 55)

Change the else branch of `lastVisitedMillis()` from `this.updatedMillis()` to `0L`.

**Verification**: Compiles. Conceptually correct: `0L` means "never visited" = epoch start = sorts last in descending order.

### Phase 2: Update Interface KDoc (1 file)

**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/Note.kt` (lines 77-81)

Update the KDoc on `lastVisitedMillis()` to state that `0L` is returned when no visit history exists (remove the "updated as fall back" language).

### Phase 3: Update Tests (1 file)

**File**: `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/focusedTests/EmptySpaceInQueryPrioritizesVisitedDataIntegTest.kt`

The `describe("mod date testing")` block (lines 99-133) contains two tests that assert the OLD fallback behavior:

1. **Lines 102-113**: "THEN search results without visit date should be ordered by their modification date" -- This asserted that unvisited notes fell back to modification date ordering. With `0L` return, ALL unvisited notes will have `lastVisitedMillis() == 0L`, meaning they will be indexed with `VISITED_MILLIS = 0` and sorted by Lucene's VISITED_MILLIS sort. Since all unvisited notes have the same VISITED_MILLIS value of 0, their relative order within the unvisited group becomes non-deterministic (Lucene uses internal doc ID as tiebreaker).

   **Action**: This test should be updated. The assertion that unvisited notes are ordered by modification date is no longer valid. Instead, verify that all notes in this "tail" group have `lastVisitedMillis() == 0L`. The exact ordering of unvisited notes among themselves is now undefined (depends on Lucene internals), so we should NOT assert a specific ordering among them.

2. **Lines 115-132**: "THEN the search results with highest modification dates should be present" -- This asserted that the *set* of unvisited notes returned matched the ones with highest modification dates (because mod date was the fallback sort key). With `0L`, all unvisited notes have the same VISITED_MILLIS in Lucene, so which ones appear in the top-N is determined by Lucene's internal tiebreaking (doc insertion order), not by modification date.

   **Action**: This test should be updated. Instead of asserting the specific *set* of unvisited notes matches the top-N by modification date, verify that the returned notes are a subset of the full set of unvisited notes (i.e., they are all notes that lack visit history). We should NOT assert which specific unvisited notes appear, since their relative ranking is now arbitrary.

**Note on `RecentlyUsedNotesIntegTest.kt`**: This test only asserts that results are sorted by `lastVisitedMillis()` descending. With `0L` for unvisited notes, unvisited notes will have `lastVisitedMillis == 0` and will naturally sort last. The `sortedDescending()` assertion still holds. No change needed.

### Phase 4: Update Documentation (1 file)

**File**: `dendron_notes/thorg-vault/t.int.kotlin.libs.our.mp.thorg.Core.search.tc.sort-by-visit-history-date.md`

- Line 3-4 (title): Update title to remove "Updated Date is fallback" -- change to something like "Search Test case: sort similarly matched results by visited date"
- Line 13: Remove the sentence "Because if visited date is missing we fallback to update date."

### Phase 5: Verify Consumers Are Safe

These consumers do NOT require code changes but the implementor should confirm the reasoning:

| Consumer | Location | Why Safe |
|----------|----------|----------|
| `VisitDateMatchThresholdAwareSorter` | `queryExecutor/VisitDateMatchThresholdAwareSorter.kt` | Sorts by `lastVisitedMillis` descending. Unvisited notes get `0L` and sort to bottom of their score group. Correct behavior. |
| `IndexDocumentFactory` | `searchIndex/impl/IndexDocumentFactory.kt` | Indexes `lastVisitedMillis` value into Lucene. With `0L`, Lucene `VISITED_MILLIS` sort puts unvisited notes last. Correct behavior. |
| `NoteCreationAPIImpl` | `kernel/impl/internalApi/NoteCreationAPIImpl.kt` | `orderVaultsByNoteRecency` sorts `ancestorNotes` by `lastVisitedMillis` descending. With `0L`, unvisited ancestor notes sort last. This is semantically better: vaults with never-visited ancestors rank lower. Correct behavior. |
| `QueryFactory` (empty query) | `queryExecutor/QueryFactory.kt` line 152 | Creates Lucene sort by `VISITED_MILLIS` descending for empty queries. The indexed value comes from `IndexDocumentFactory` which uses `lastVisitedMillis()`. With `0L`, unvisited notes sort last. Correct behavior. |

## Testing Strategy

### Key Scenarios to Verify
1. **Notes with visit history**: `lastVisitedMillis()` returns the unfocus timestamp (unchanged behavior)
2. **Notes without visit history**: `lastVisitedMillis()` returns `0L`
3. **Empty query (space)**: Visited notes appear first, sorted by visit date descending; unvisited notes appear after
4. **Search with threshold-aware sorting**: Unvisited notes within a score group sort to the bottom of that group
5. **Recently used notes**: Sorted by visit date descending, works correctly

### Run Tests
```bash
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.focusedTests.EmptySpaceInQueryPrioritizesVisitedDataIntegTest"
```

```bash
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.RecentlyUsedNotesIntegTest"
```

## Summary of Changes

| # | File | Change |
|---|------|--------|
| 1 | `AbstractNote.kt` | `this.updatedMillis()` -> `0L` in else branch |
| 2 | `Note.kt` | Update KDoc to document `0L` return for no visit history |
| 3 | `EmptySpaceInQueryPrioritizesVisitedDataIntegTest.kt` | Update 2 tests in "mod date testing" block |
| 4 | Dendron note `t.int.kotlin.libs.our.mp.thorg.Core.search.tc.sort-by-visit-history-date.md` | Remove fallback language from title and body |

Total: 4 files touched. One-line code change + alignment of docs/tests.
