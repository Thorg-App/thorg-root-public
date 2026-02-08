# Phase 1A + 1B + 2 + 3 Implementation Summary

## Completed Items

### Test 1: MarkdownUtilTest
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/markdown/shallowParse/impl/MarkdownUtilTest.kt`

14 test cases covering:
- Valid markdown split into frontmatter + content (frontmatter includes trailing newline from YAML block)
- Missing frontmatter throws `MissingFrontmatterException`
- Only one `---` separator throws `MissingFrontmatterException`
- `\r\n` after separator cleaned properly
- `\n` after separator cleaned properly
- Empty frontmatter section (two consecutive `---`)
- Content with no leading newline returned as-is
- Rejoin produces valid markdown string
- Round-trip: split then rejoin (frontmatter/content gain trailing `\n` from `appendLine`)

### Test 2: GraphWalkerTest (includes VisitationTracker behavior)
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/graph/traverserL1/impl/GraphWalkerTest.kt`

22 test cases covering:
- `createForOrigin` produces walker with correct currentNoteId, originNoteId, MAX_VALUE depth, empty journey
- `walkTowards` produces new walker with decremented depth, correct noteId, preserved origin
- `walkTowards` accumulates journey steps correctly (fromNoteId, toNoteId, linkType)
- `isAllowedToExplore` returns false when depth is 0
- `isAllowedToExplore` returns false when hitting another origin node
- `isAllowedToExplore` returns true at starting origin
- `isAllowedToExplore` returns true when higher depth than previous visit
- `isAllowedToExplore` returns false when lower/equal depth than previous visit
- `hasDepthBudgetFor` returns correct results based on JourneyDepths
- **VisitationTracker behavior** (tested through walker):
  - Empty tracker returns null for `getPreviousMaxJourneyDepth`
  - After recording visit returns recorded depth
  - Recording higher depth updates max
  - Recording lower depth keeps existing max

### Test 3: ResultAccumulatorTest
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/graph/traverserL1/impl/ResultAccumulatorTest.kt`

8 test cases covering:
- Single arrival produces result with one node
- Origin note arrival has `isOriginNote = true`
- Non-origin note has `isOriginNote = false`
- Duplicate final steps of different path lengths keeps shortest path
- Single path preserves without deduplication
- Different final step identities preserved (no incorrect deduplication)
- Metadata has correct traversalTimeMs and totalNodesDiscovered

### BUG-3 Fix
**File:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/graph/traverserL1/impl/ResultAccumulator.kt`

Changed `firstOrNull` to `first` in `filterDuplicatesBasedOnLastStep`, and `mapNotNull` to `map`. This is safe because `minLength` is derived from the same list, so a match always exists. The code now fails fast rather than silently dropping paths.

### Test 4: NoteFrontMatterMergerTest
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/git/conflict/NoteFrontMatterMergerTest.kt`

8 test cases covering:
- Identical ours and theirs returns same map
- Key only in ours uses ours value
- Key only in theirs uses theirs value
- Conflicting non-updated key throws `AsgardGitCouldNotResolveConflictsException`
- Conflicting `updated` key with ours > theirs uses ours (larger timestamp)
- Conflicting `updated` key with theirs > ours uses theirs (larger timestamp)
- Conflicting `updated` key with non-numeric values throws exception
- Conflicting `updated` key with equal numeric values uses either (both equivalent)

### Test 5: TruncationBudgetUtilTest
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/noteName/truncation/impl/util/TruncationBudgetUtilTest.kt`

8 assertions across 4 scenarios covering:
- Budget 100 and 50% split: left=50, right=50
- Budget 100 and 70% split: left=70, right=30
- Budget 101 and 50% split: left=50, right=51 (verifies `.toInt()` truncation; remainder goes to right)
- Budget 0: left=0, right=0

### Test 6: FullyQualifiedNameUtilTest
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/markdown/shallowParse/impl/FullyQualifiedNameUtilTest.kt`

3 test cases covering:
- Lowercase vault and note names returns "vault/notename"
- Uppercase vault name in non-release build throws `AsgardVerifyException`
- Uppercase note name in non-release build throws `AsgardVerifyException`

### Test 7: ProcessingDeciderTest
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/fileChangeProcessor/ProcessingDeciderTest.kt`

10 test cases covering:
- File in valid vault appears in `toProcess.toIndex`
- File NOT in vault appears in `toIgnoreDueToBeingOutOfVault.toIndex`
- Directory path in vault (`.thorg` directory case) appears in `toIgnoreDueToBeingOutOfVault.toIndex`
- Deleted file path in vault (non-existent on disk) appears in `toProcess.toIndex`
- Deindex events always go to `toProcess.toDeindex` regardless of vault status

**Implementation notes:**
- `IsVaultChecker` is stubbed via anonymous object (simple interface with single method)
- `StagedEntry` constructed via `FromExplicitRequest` + `IndexChangeRequestEvent` for minimal ceremony
- Temp files/directories created for `ifExistsMustBeAFile` filesystem checks, cleaned up in `afterSpec`

### Test 8: MutableSynchronizedSetTest
**File:** `asgardCore/src/jvmTest/kotlin/com/asgard/core/threading/collections/MutableSynchronizedSetTest.kt`

18 test cases covering:
- Empty set: `add` returns true, size becomes 1
- Set with element: `add` same element returns false, size unchanged
- Set with elements: `remove` returns true, size decreases, element gone
- `removeAll`: removes specified elements, correct remaining set
- `retainAll`: keeps only specified elements
- `contains`: returns true for present, false for absent
- Constructor with starting values: `toSet` returns those values
- `clear`: `isEmpty` returns true, size is 0

### Test 9: AdditionLogicTest
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/nameIndex/impl/AdditionLogicTest.kt`

16 test cases covering:
- Single top-level note: added to direct index, no stubs created, no children entries
- Note `a.b.c` with only `a` existing: stub created for `a.b`, exactly 1 stub, stub is marked as stub
- Note `a.b.c` with `a.b` existing as real note: no stubs created, `a.b` remains real
- Note `a.b.c.d` with only `a` existing: stubs created for `a.b` and `a.b.c`, exactly 2 stubs
- Children index: `a.child` registered under `a`; stub `a.b` registered under `a`, `a.b.c` registered under `a.b`

### Test 10: DeletionLogicTest
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/nameIndex/impl/DeletionLogicTest.kt`

22 test cases covering:
- Top-level note with no children: removed from direct index, no stubs added or deleted
- Leaf note whose parent is a stub with no other children: leaf removed, stub parent recursively deleted, real ancestor remains
- Child note whose parent is real: child removed, parent left alone
- Parent note with children: stub created in place, reported in addedStubs, child still exists
- Note with name alternates (same lowercase, different casing): no stub created, remaining alternate stays
- Duplicate deletion event: handled gracefully, empty result, index remains empty
- Deep hierarchy (a.b.c.d.e): all intermediate stubs recursively deleted, real ancestor remains, exactly 3 stubs deleted

### Test 11: UpdateLogicTest
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/nameIndex/impl/UpdateLogicTest.kt`

7 test cases covering:
- Existing note updated: replaced in direct index with new instance, no stubs deleted
- Note replacing a stub: stub returned as DeletedStub, entry becomes real note
- Non-top-level note updated: both children index and direct index updated with new instance

### Shared Infrastructure: NameIndexTestFixture
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/nameIndex/impl/NameIndexTestFixture.kt`

Shared `internal` fixture class providing:
- `RawLogic` with `NameToNoteListMapImpl` for direct and children indexes
- `Logger`, `NoteNameIndexUnexpectedSignaller`
- `AdditionLogic`, `DeletionLogic`, `UpdateLogic` -- the three classes under test
- `NewNoteFactoryImpl` for creating real `Note` objects via `createNewNoteWithoutSavingToFile`
- `makeNote(name)` convenience method
- `directIndexFor(name)` and `childrenIndexFor(name)` convenience accessors

## Deviations

### Test 6: Extra test for uppercase note name
The plan specified only "uppercase input (non-release build) verification fails" as a single test. I added a separate test for uppercase vault name and uppercase note name to verify both `verifyInNonReleaseIsLowercase` calls independently. This is more thorough and follows the one-assert-per-test principle.

### Test 7: No deviation
All 5 planned scenarios implemented. Each has 2 `it` blocks (positive and negative assertion) for 10 total tests.

### Test 8: No deviation
All 8 planned scenarios implemented with 18 total assertions (some scenarios have multiple `it` blocks following one-assert-per-test).

### Phase 3: No deviation from plan
All planned acceptance criteria implemented. The `NameIndexTestFixture` was placed in the same `impl` package as the classes under test (required because `AdditionLogic`, `DeletionLogic`, `UpdateLogic`, `RawLogic`, and `Logger` are `internal`). The fixture class itself is `internal` to avoid Kotlin visibility errors (public class exposing internal types). The plan's suggestion to possibly refactor `NoteNameIndexDirectTest` to use the fixture was not pursued since that test operates at a different abstraction level (public API via `NoteNameIndex.updateIndexWithNotes`).

## All Tests Green
All 11 test classes + 1 shared fixture compile and pass successfully (128+ total test cases across Phase 1A, 1B, 2, and 3).
