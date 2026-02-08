# Implementation Review: Remove `updatedMillis()` Fallback from `lastVisitedMillis()`

## Verdict: APPROVED

IMPLEMENTATION_ITERATION can be skipped.

## Summary

The change removes the `updatedMillis()` fallback from `lastVisitedMillis()` in `AbstractNote.kt`, replacing it with `0L`. This makes the semantic contract honest: "last visited" means "last visited", not "last modified". Four files were changed: the core implementation, the interface KDoc, one test file, and one dendron documentation note. All changes are consistent with the approved plan.

## Verification

### Compilation
- `thorgCore:compileKotlinJvm` and `thorgCore:compileTestKotlinJvm` pass.

### Tests
- `EmptySpaceInQueryPrioritizesVisitedDataIntegTest`: all tests pass.
- `RecentlyUsedNotesIntegTest`: all tests pass.

### No Tests Removed
- No test files were deleted.
- `VisitHistory_MinVisitedThreshold_RecentlyCreated_IntegTest.kt` still exists.
- Two tests in `EmptySpaceInQueryPrioritizesVisitedDataIntegTest.kt` were **replaced** (not removed) with tests that capture the new behavior. The old tests asserted mod-date fallback ordering; the new tests assert `lastVisitedMillis() == 0L` for unvisited notes. This is the correct replacement given the behavioral change.

## File-by-File Review

### 1. `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/AbstractNote.kt` (line 46-57)

Change: `else` branch returns `0L` instead of `this.updatedMillis()`.

**Assessment**: Correct. Clean, minimal change. Comment is clear: "No visit history exists: return 0L (never visited)". The old code had a two-level fallback (`updatedMillis` -> `createdMillis`); the new code returns a single sentinel value.

No issues.

### 2. `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/Note.kt` (line 77-81)

Change: KDoc updated from describing the fallback to documenting that `0L` is returned when no visit history exists.

**Assessment**: Correct. KDoc is succinct and accurate per project standards.

No issues.

### 3. `thorgCore/src/jvmTest/.../EmptySpaceInQueryPrioritizesVisitedDataIntegTest.kt`

Changes:
- `describe("mod date testing")` renamed to `describe("unvisited notes testing")` -- reflects new semantics.
- Old test "THEN search results without visit date should be ordered by their modification date" replaced with "THEN unvisited notes should have expected count".
- Old test "THEN the search results with highest modification dates should be present" replaced with "THEN all unvisited notes should have lastVisitedMillis of 0".
- Removed mod-date setup code (setting file modification times and re-indexing) that was only needed for the old fallback behavior.
- Removed unused imports (`emitFileModified`, `Files`, `Paths`, `FileTime`, `fail`).

**Assessment**: Correct. The new tests capture the new behavioral contract:
1. Count of unvisited notes is deterministic (`maxResultCount - notesWithSetVisitDate.size`).
2. All unvisited notes return `lastVisitedMillis() == 0L`.

The old tests asserted ordering among unvisited notes based on modification date -- that ordering no longer exists (all unvisited notes have the same `VISITED_MILLIS = 0` in the index). The replacement tests correctly avoid asserting on ordering within the unvisited group, which is now non-deterministic.

No issues.

### 4. Dendron note `t.int.kotlin.libs.our.mp.thorg.Core.search.tc.sort-by-visit-history-date.md`

Changes:
- Title: removed "(Updated Date is fallback)".
- Body: replaced fallback language with "Notes without visit history have `lastVisitedMillis() == 0L` (never visited) and sort to the bottom."
- Updated "most recently updated date" to "most recently visited date".

**Assessment**: Correct. Documentation accurately reflects the new behavior.

No issues.

### 5. Consumer Analysis (no code changes, verified safe)

| Consumer | File | Verified |
|----------|------|----------|
| `IndexDocumentFactory` | `searchIndex/impl/IndexDocumentFactory.kt:69` | Indexes `lastVisitedMillis` into Lucene. With `0L`, unvisited notes sort last in descending sort. Correct. |
| `VisitDateMatchThresholdAwareSorter` | `queryExecutor/VisitDateMatchThresholdAwareSorter.kt:79` | `sortedByDescending { it.lastVisitedMillis }`. Unvisited notes (`0L`) sort to bottom of score group. Correct. |
| `NoteCreationAPIImpl` | `kernel/impl/internalApi/NoteCreationAPIImpl.kt:110` | Sorts ancestor notes by `lastVisitedMillis` descending. Unvisited ancestors sort last. Semantically improved behavior. |
| `FakeNote` | `data/core/FakeNote.kt:48` | `TODO("Not yet implemented")` -- unchanged, not affected. |
| `RecentlyUsedNotesIntegTest` | `searchIndex/impl/RecentlyUsedNotesIntegTest.kt` | Asserts results sorted descending by `lastVisitedMillis()`. With `0L` for unvisited, still holds. Test passes. |

## No Issues Found

- No CRITICAL issues.
- No IMPORTANT issues.
- No suggestions.

The change is minimal, focused, and correctly aligned with the plan. All tests pass. No anchor points were removed. No behavior-capturing tests were lost -- they were appropriately replaced with tests for the new behavior.
