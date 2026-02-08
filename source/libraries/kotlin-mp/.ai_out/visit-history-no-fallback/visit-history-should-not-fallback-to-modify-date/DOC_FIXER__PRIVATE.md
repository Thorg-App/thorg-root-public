# Doc Fix: Private Notes

## Search Strategy

1. Searched dendron_notes/thorg-vault for "fallback to update", "fallback to modified", "updatedMillis" in context of visit history -- no matches outside the already-updated note.
2. Searched all source code for "Updated Date is fallback" -- found 2 stale references in `getSimpleSearchTestCases.kt`.
3. Searched for "best-effort fallback" -- found 1 stale comment in `AbstractNote.kt`.
4. Searched ai_input/ for any references to lastVisitedMillis or visit history fallback -- no matches.
5. Searched CLAUDE.md auto_load files -- no references.
6. Checked the dendron note body for remaining stale "update date" references -- found "The update dates that are expected are" on line 20.

## Decision Notes

- The test data note names (`test-data.search-sorting-by-update-date-51a07098`) are file/note identifiers, not documentation. Renaming them would require renaming actual test data files and updating many references. Not worth changing -- the identifier is just a historical artifact.
- The `.ai_out/` files from prior task branches (e.g., `remove-created-field`) contain stale references to the old fallback chain but these are historical records, not living documentation. Not updated.
