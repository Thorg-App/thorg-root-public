# Implementation: Remove `updatedMillis()` Fallback from `lastVisitedMillis()`

## Summary

Removed the `updatedMillis()` fallback from `lastVisitedMillis()` so that notes without visit history return `0L` (epoch start) instead of their modification date. This makes the semantic contract honest: "last visited" means "last visited", not "last visited or last modified".

## Changes Made

### 1. `AbstractNote.kt` (core behavioral change)
**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/AbstractNote.kt`
- Changed else branch of `lastVisitedMillis()` from `this.updatedMillis()` to `0L`
- Updated comment to: "No visit history exists: return 0L (never visited)"

### 2. `Note.kt` (interface KDoc update)
**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/Note.kt`
- Updated KDoc on `lastVisitedMillis()` to document that `0L` is returned when no visit history exists
- Removed old "updated as fall back" language

### 3. `EmptySpaceInQueryPrioritizesVisitedDataIntegTest.kt` (test updates)
**File**: `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/focusedTests/EmptySpaceInQueryPrioritizesVisitedDataIntegTest.kt`
- Renamed `describe("mod date testing")` to `describe("unvisited notes testing")`
- Replaced 2 old tests that asserted mod-date ordering of unvisited notes with 2 new tests:
  - "THEN unvisited notes should have expected count" -- verifies count equals `maxResultCount - notesWithSetVisitDate.size`
  - "THEN all unvisited notes should have lastVisitedMillis of 0" -- verifies all unvisited notes return `0L`
- Removed mod-date setup code (setting file modification times and re-indexing) since it's no longer needed
- Removed unused imports: `emitFileModified`, `Files`, `Paths`, `FileTime`, `fail`

### 4. Dendron documentation note
**File**: `dendron_notes/thorg-vault/t.int.kotlin.libs.our.mp.thorg.Core.search.tc.sort-by-visit-history-date.md`
- Removed "(Updated Date is fallback)" from title
- Replaced fallback language in body with: "Notes without visit history have `lastVisitedMillis() == 0L` (never visited) and sort to the bottom."
- Updated "most recently updated date" references to "most recently visited date"

## Decisions

1. **No secondary sort on `UPDATED_MILLIS`**: Per task instructions, this is explicitly out of scope. Unvisited notes have non-deterministic ordering among themselves (determined by Lucene's internal doc ID tiebreaker).

2. **Removed mod-date setup code from tests**: The setup code that set distinct file modification times on unvisited notes was only needed to make the old mod-date ordering assertions deterministic. Since we no longer assert on mod-date ordering, this setup code is dead code and was removed per KISS.

3. **No changes to other consumers**: As analyzed in the plan, `VisitDateMatchThresholdAwareSorter`, `IndexDocumentFactory`, `NoteCreationAPIImpl`, and `QueryFactory` all work correctly with `0L` for unvisited notes.

## Test Results

- `EmptySpaceInQueryPrioritizesVisitedDataIntegTest`: 10 tests, 0 failures, 0 errors
- `RecentlyUsedNotesIntegTest`: 3 tests, 0 failures, 0 errors

## Deviations from Plan

None. All plan items implemented as specified.
