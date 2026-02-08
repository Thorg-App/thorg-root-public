# Planner Private Notes

## Key Findings

### AbstractNote.kt (line 46-57)
- `lastVisitedMillis()` currently falls back to `this.updatedMillis()` when `visitHistoryCacheReader.getVisitPairFromCache(this.id)` returns null
- Change: return `0L` instead

### Note.kt (line 77-82)
- KDoc says "We will use updated as fall back value" -- needs update

### EmptySpaceInQueryPrioritizesVisitedDataIntegTest.kt
- Lines 60-77: Test setup sets distinct modification times on unvisited notes (1 second apart, progressively earlier) and emits file modified events to trigger re-indexing
- Lines 102-113: "mod date ordering" test -- with 0L all unvisited notes have same VISITED_MILLIS in Lucene, so their order within the tail group is now non-deterministic
- Lines 115-132: "highest modification dates" test -- same issue, the SET of unvisited notes that appear is now based on Lucene doc ID tiebreaking, not mod date

### Lucene Sort Path
- Empty query: QueryFactory.kt line 152 creates Sort by VISITED_MILLIS descending
- IndexDocumentFactory.kt indexes `note.lastVisitedMillis()` into both LongPoint and NumericDocValuesField
- With 0L, Lucene sorts unvisited notes last (0 is smallest in descending sort)
- Tiebreaking among 0-valued docs is by Lucene internal doc ID

### RecentlyUsedNotesIntegTest.kt
- Uses Lucene sort by VISITED_MILLIS (SearchQueryExecutorImpl line 351)
- Test only asserts descending order of `lastVisitedMillis()` -- still holds with 0L
- No change needed

### Dendron Note
- File: `t.int.kotlin.libs.our.mp.thorg.Core.search.tc.sort-by-visit-history-date.md`
- Title says "(Updated Date is fallback)" -- remove
- Line 13 says "Because if visited date is missing we fallback to update date." -- remove

### NoteCreationAPIImpl.kt (lines 105-112)
- `orderVaultsByNoteRecency` sorts ancestor notes by `lastVisitedMillis()` descending
- With 0L, unvisited ancestor notes sort last -- semantically better
- No code change needed
