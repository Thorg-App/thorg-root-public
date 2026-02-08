# Test Coverage Gap Analysis & Implementation Plan

## 1. Problem Understanding

The Kotlin Multiplatform codebase (thorgCore: 443 src / 269 test, asgardCore: 285 src / 126 test) has significant areas of critical logic that lack direct unit tests. This plan identifies the highest-value gaps following the 80/20 principle: the ~11 test classes that would provide the most coverage value.

### Methodology
- Compared source class names against test file references to find untested classes
- Prioritized by: complexity of logic, bug risk, and centrality to the system
- Excluded: data classes, interfaces without logic, exceptions, dev_only code, annotations, config objects
- Examined source code of all high-priority candidates

---

## 2. Bugs / Code Quality Issues Found

### BUG-1: Typo in Package Name -- `itnernalApi` (LOW SEVERITY)

**Location:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/`

The directory is named `itnernalApi` instead of `internalApi`. There is also a correctly-named `kernel/impl/internalApi/` directory. The misspelled package contains 5 interface files (`KernelInternalAPI.kt`, `NoteCreationAPI.kt`, `NoteInternalAPI.kt`, `SyncInternalAPI.kt`, `VaultInternalAPI.kt`).

**Impact:** Low -- naming inconsistency, no runtime bug. However, this is a Principle of Least Surprise (POLS) violation.

**Recommendation:** Rename via IDE refactor in a separate commit/PR. Not part of testing scope.

### BUG-2: `FrontMatterUpdatedFieldLogic` -- Deprecated but Retained (NON-BUG, NOTED)

**Location:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/FrontMatterUpdatedFieldLogic.kt`

The class is `@Deprecated` and feature-flagged off (`IS_FEATURE_DISABLED = true`). The `doesNeedUpdate` logic has a subtle behavior: it returns `true` when `updatedFieldIsSame() && markdownContentOrFrontMatterExcludingUpdatedIsDifferent()`. This logic is correct (it means "the updated field hasn't changed YET but the content has changed, so we need to update it"), but since the feature is disabled, no action needed.

**Recommendation:** No test needed since it's disabled and pending removal.

### BUG-3: `ResultAccumulator.filterDuplicatesBasedOnLastStep` -- Potential Data Loss (LOW SEVERITY)

**Location:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/graph/traverserL1/impl/ResultAccumulator.kt` (lines 82-95)

When deduplicating paths with the same final step identity, `firstOrNull { it.steps.size == minLength }` could potentially return `null` (via `mapNotNull`) if, hypothetically, no path matched the `minLength` criterion, leading to silent data loss. In practice this is currently impossible since `minLength` is derived from the same list, but the code structure is fragile. Using `first()` instead of `firstOrNull()` would be safer and would surface bugs rather than silently dropping paths.

**Recommendation:** Fix `firstOrNull` to `first` in same PR as `ResultAccumulatorTest`, as a separate commit. The test will verify correct deduplication behavior, and the fix makes the code fail-fast rather than silently dropping data.

---

## 3. Coverage Gap Analysis (Grouped by Priority)

### PRIORITY 1 -- Critical (Complex core logic, no direct tests)

| # | Class | Module | Why Critical |
|---|-------|--------|-------------|
| 1 | `MarkdownUtil` | thorgCore | Parses frontmatter from markdown. Split/rejoin logic is fundamental to note handling. Edge cases with newlines, missing separators, etc. |
| 2 | `GraphWalker` + `VisitationTracker` | thorgCore | Graph traversal walker with depth budgeting, visitation tracking, and exploration decisions. Complex branching logic. `VisitationTracker` is tested as collaborator within GraphWalker tests since it only receives `GraphWalker` instances (private constructor coupling). |
| 3 | `ResultAccumulator` | thorgCore | Builds graph traversal results with deduplication logic. Has subtle `filterDuplicatesBasedOnLastStep`. |
| 4 | `NoteFrontMatterMerger` | thorgCore | Merge conflict resolution for frontmatter YAML. Complex branching for ours/theirs values. |
| 5 | `TruncationBudgetUtil` | thorgCore | Budget calculation for note name truncation. Simple math but needs verification of truncation behavior. |
| 6 | `FullyQualifiedNameUtil` | thorgCore | Combines vault + note name. Simple but enforces lowercase invariant. |

### PRIORITY 2 -- High (Index management logic, tested only via integration tests)

| # | Class | Module | Why Critical |
|---|-------|--------|-------------|
| 7 | `DeletionLogic` (nameIndex) | thorgCore | ~300 lines of complex recursive deletion with stub management. Critical for hierarchy integrity. Currently only tested indirectly through kernel integ tests. |
| 8 | `AdditionLogic` (nameIndex) | thorgCore | Note addition with recursive stub creation. Essential for hierarchy correctness. |
| 9 | `UpdateLogic` (nameIndex) | thorgCore | Note update logic including stub replacement. |
| 10 | `MutableSynchronizedSet` | asgardCore | Thread-safe collection with 13 methods. Zero tests despite being used in concurrent scenarios. |
| 11 | `ProcessingDecider` | thorgCore | Decides whether file change events should be processed. Vault membership + file-vs-directory checks. |

### PRIORITY 3 -- Medium (Would be nice, lower ROI)

| Class | Module | Notes |
|-------|--------|-------|
| `VaultAwareNoteNameIndexImpl` | thorgCore | Vault-aware name lookup. Simple but worth a unit test. |
| `SimpleTruncationUtil` | thorgCore | Trivial truncation. Quick to test. |
| `SearchQueryBuilder` (inside `QueryFactory.kt`) | thorgCore | Query construction logic. Private class, tested indirectly via search integ tests. |
| `IndexDocumentFactory` | thorgCore | Lucene document creation. Tested indirectly via search. |
| `NoteMutatorImpl` | thorgCore | File mutation orchestration. Tested via `NoteMutatorIntegTest`. |

---

## 4. Implementation Plan

### Phase 1: Pure Unit Tests (No Kernel, No IO) -- HIGHEST VALUE

These are fast, deterministic tests that require no integration infrastructure.

#### Test 1: `MarkdownUtilTest`
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/markdown/shallowParse/impl/MarkdownUtilTest.kt`
**Target:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/shallowParse/impl/MarkdownUtil.kt`
**Acceptance Criteria:**
- GIVEN valid markdown with frontmatter WHEN `split` THEN returns correct frontmatter and content parts
- GIVEN markdown without frontmatter WHEN `split` THEN throws `MissingFrontmatterException`
- GIVEN markdown with only one `---` WHEN `split` THEN throws exception
- GIVEN markdown with `\r\n` after separator WHEN `split` THEN newline is cleaned
- GIVEN markdown with `\n` after separator WHEN `split` THEN newline is cleaned
- GIVEN frontmatter and content WHEN `rejoin` THEN produces valid markdown string
- GIVEN `rejoin` output WHEN passed to `split` THEN round-trips correctly
- GIVEN content with no leading newline WHEN `split` THEN content returned as-is
- GIVEN markdown with empty frontmatter section (two consecutive `---`) WHEN `split` THEN returns empty frontmatter string and correct content

#### Test 2: `GraphWalkerTest` (includes `VisitationTracker` coverage)
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/graph/traverserL1/impl/GraphWalkerTest.kt`
**Target:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/graph/traverserL1/impl/GraphWalker.kt` (and `VisitationTracker.kt` tested as collaborator)
**Implementation Note:** `VisitationTracker` is tested through `GraphWalker.isAllowedToExplore` rather than in isolation, because `VisitationTracker.recordVisit` takes `GraphWalker` instances, and `GraphWalker` has a private constructor. Testing together avoids awkward construction ceremony and reflects the actual usage pattern.
**Acceptance Criteria:**
- GIVEN a new walker created for origin WHEN checking properties THEN currentNoteId matches originNoteId
- GIVEN origin walker WHEN `remainingDepthForExploration` THEN returns `Int.MAX_VALUE`
- GIVEN walker at origin WHEN `walkTowards` target THEN new walker has correct currentNoteId, decremented depth
- GIVEN walker at origin WHEN `walkTowards` target THEN journey has exactly one step with correct fromNoteId, toNoteId, and linkType
- GIVEN walker with remaining depth 0 WHEN `isAllowedToExplore` THEN returns false
- GIVEN walker hitting another origin node WHEN `isAllowedToExplore` THEN returns false
- GIVEN walker with higher depth than previous visit WHEN `isAllowedToExplore` THEN returns true
- GIVEN walker with lower depth than previous visit WHEN `isAllowedToExplore` THEN returns false
- GIVEN walker with budget for link type WHEN `hasDepthBudgetFor` THEN returns true
- GIVEN walker without budget for link type WHEN `hasDepthBudgetFor` THEN returns false
- (VisitationTracker) GIVEN empty tracker WHEN `getPreviousMaxJourneyDepth` THEN returns null
- (VisitationTracker) GIVEN tracker with visit at depth 5 WHEN recording visit at depth 9 via walker THEN updates to 9
- (VisitationTracker) GIVEN tracker with visit at depth 9 WHEN recording visit at depth 5 via walker THEN stays at 9

#### Test 3: `ResultAccumulatorTest`
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/graph/traverserL1/impl/ResultAccumulatorTest.kt`
**Target:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/graph/traverserL1/impl/ResultAccumulator.kt`
**Implementation Note:** `buildResult` takes a `suspend (NoteId) -> Note` lambda. Provide a simple `noteResolver` lambda using `FakeNote` or a map-based lookup for test purposes.
**Code Fix:** As a separate commit, change `firstOrNull` to `first` in `filterDuplicatesBasedOnLastStep` (BUG-3 fix).
**Acceptance Criteria:**
- GIVEN accumulator with single arrival WHEN `buildResult` THEN result has one node
- GIVEN accumulator with origin note arrival WHEN `buildResult` THEN node has `isOriginNote = true`
- GIVEN accumulator with duplicate final steps of different path lengths WHEN `buildResult` THEN keeps shortest path
- GIVEN accumulator with single path WHEN `buildResult` THEN no deduplication occurs

#### Test 4: `NoteFrontMatterMergerTest`
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/git/conflict/NoteFrontMatterMergerTest.kt`
**Target:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/git/conflict/NoteFrontMatterMerger.kt`
**Acceptance Criteria:**
- GIVEN identical ours and theirs WHEN `combine` THEN returns same map
- GIVEN key only in ours WHEN `combine` THEN uses ours value
- GIVEN key only in theirs WHEN `combine` THEN uses theirs value
- GIVEN conflicting non-updated key WHEN `combine` THEN throws `AsgardGitCouldNotResolveConflictsException`
- GIVEN conflicting `updated` key with ours > theirs WHEN `combine` THEN uses ours (larger timestamp)
- GIVEN conflicting `updated` key with theirs > ours WHEN `combine` THEN uses theirs (larger timestamp)
- GIVEN conflicting `updated` key with non-numeric values WHEN `combine` THEN throws exception
- GIVEN conflicting `updated` key with equal numeric values WHEN `combine` THEN uses either (both are equivalent)

#### Test 5: `TruncationBudgetUtilTest`
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/noteName/truncation/impl/util/TruncationBudgetUtilTest.kt`
**Target:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/noteName/truncation/impl/util/TruncationBudgetUtil.kt`
**Acceptance Criteria:**
- GIVEN budget 100 and 50% split WHEN `calculateBudgets` THEN left=50, right=50
- GIVEN budget 100 and 70% split WHEN `calculateBudgets` THEN left=70, right=30
- GIVEN budget 101 and 50% split WHEN `calculateBudgets` THEN left=50, right=51 (verifies `.toInt()` truncation on left, remainder goes to right)
- GIVEN budget 0 WHEN `calculateBudgets` THEN left=0, right=0

#### Test 6: `FullyQualifiedNameUtilTest`
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/markdown/shallowParse/impl/FullyQualifiedNameUtilTest.kt`
**Target:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/shallowParse/impl/FullyQualifiedNameUtil.kt`
**Acceptance Criteria:**
- GIVEN lowercase vault and note names WHEN `combine` THEN returns "vault/notename"
- GIVEN uppercase input (non-release build) WHEN `combine` THEN verification fails (verifyInNonReleaseIsLowercase)

### Phase 2: Unit Tests with Mocked Dependencies

#### Test 7: `ProcessingDeciderTest`
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/fileChangeProcessor/ProcessingDeciderTest.kt`
**Target:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/ProcessingDecider.kt`
**Implementation Note:** `shouldProcess` is private. All tests must go through the public `splitByWhetherWeWillProcessOrNot` method. Criteria are expressed in terms of `StagedResult.SplitResult` membership.
**Acceptance Criteria:**
- GIVEN `StagedResult` with file in valid vault WHEN `splitByWhetherWeWillProcessOrNot` THEN file appears in `toProcess.toIndex`
- GIVEN `StagedResult` with file NOT in vault WHEN `splitByWhetherWeWillProcessOrNot` THEN file appears in `toIgnoreDueToBeingOutOfVault.toIndex`
- GIVEN `StagedResult` with directory path in vault WHEN `splitByWhetherWeWillProcessOrNot` THEN directory appears in `toIgnoreDueToBeingOutOfVault.toIndex` (the .thorg directory case)
- GIVEN `StagedResult` with deleted file path in vault WHEN `splitByWhetherWeWillProcessOrNot` THEN file appears in `toProcess.toIndex` (deleted files pass `ifExistsMustBeAFile`)
- GIVEN `StagedResult` with deindex events WHEN `splitByWhetherWeWillProcessOrNot` THEN deindex events always appear in `toProcess.toDeindex`

#### Test 8: `MutableSynchronizedSetTest`
**File:** `asgardCore/src/jvmTest/kotlin/com/asgard/core/threading/collections/MutableSynchronizedSetTest.kt`
**Target:** `asgardCore/src/commonMain/kotlin/com/asgard/core/threading/collections/MutableSynchronizedSet.kt`
**Acceptance Criteria:**
- GIVEN empty set WHEN `add` THEN returns true and size is 1
- GIVEN set with element WHEN `add` same element THEN returns false
- GIVEN set with elements WHEN `remove` THEN returns true and size decreases
- GIVEN set WHEN `removeAll` THEN removes specified elements
- GIVEN set WHEN `retainAll` THEN keeps only specified elements
- GIVEN set WHEN `contains` THEN returns correct result
- GIVEN set with starting values WHEN constructed THEN `toSet` returns those values
- GIVEN set WHEN `clear` THEN `isEmpty` returns true

### Phase 3: Unit Tests for Name Index Logic (Complex, HIGH VALUE)

These tests require constructing the same infrastructure as `NoteNameIndexDirectTest`. Follow the pattern already established in that test class.

**Shared Infrastructure (DRY):** Extract a shared `NameIndexTestFixture` class (or equivalent helper) that provides:
- `VaultImpl` (test vault)
- `NoteIdIndexImpl`, `LinkIndexBundle`, `LinkIndex`, `ContextResolver`, `NoteSupportProviders`
- `NewNoteFactoryImpl` for creating real notes via `createNewNoteWithoutSavingToFile`
- `NoteNameIndex.standard(...)` pre-wired
- `outFactory` (from `AsgardDescribeSpec`)

This fixture is shared by all three Phase 3 test classes AND the existing `NoteNameIndexDirectTest` (refactor to use the shared fixture). The pattern follows `NoteNameIndexDirectTest.makeNoteInMemory` which uses `NewNoteFactoryImpl.createNewNoteWithoutSavingToFile` -- this creates real `Note` objects without file IO.

**Note on `DeletionLogic` dependencies:** `DeletionLogic` also requires `NoteNameIndexUnexpectedSignaller` and `OutFactory`. The signaller needs `OutFactory` as well. `AsgardDescribeSpec` provides `outFactory`, and `NoteNameIndexUnexpectedSignaller` can be constructed directly from it.

#### Test 9: `AdditionLogicTest`
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/nameIndex/impl/AdditionLogicTest.kt`
**Target:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/impl/AdditionLogic.kt`
**Dependencies:** Uses `NameIndexTestFixture` shared infrastructure.
**Acceptance Criteria:**
- GIVEN a single top-level note WHEN `addNewNotes` THEN added to direct index, no stubs created
- GIVEN note `a.b.c` with `a` existing WHEN `addNewNotes` THEN stubs created for `a.b`
- GIVEN note `a.b.c` with `a.b` existing as real note WHEN `addNewNotes` THEN no stubs created
- GIVEN note `a.b.c.d` with only `a` existing WHEN `addNewNotes` THEN stubs created for `a.b` AND `a.b.c`
- GIVEN added notes WHEN checking children index THEN children are registered under parent names

#### Test 10: `DeletionLogicTest`
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/nameIndex/impl/DeletionLogicTest.kt`
**Target:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/impl/DeletionLogic.kt`
**Dependencies:** Uses `NameIndexTestFixture` shared infrastructure. Also needs `NoteNameIndexUnexpectedSignaller(outFactory)`.
**Acceptance Criteria:**
- GIVEN note with no children at top level WHEN `depopulateNoteNameIndex` THEN note removed from all indexes
- GIVEN note with no children whose parent is a stub with no other children WHEN deleting THEN parent stub also deleted recursively
- GIVEN note with no children whose parent is real WHEN deleting THEN parent left alone
- GIVEN note with children WHEN deleting THEN stub created in place of deleted note
- GIVEN note with children and name alternates WHEN deleting THEN no stub created
- GIVEN duplicate deletion event WHEN processing THEN handled gracefully (returns empty result)

#### Test 11: `UpdateLogicTest`
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/nameIndex/impl/UpdateLogicTest.kt`
**Target:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/impl/UpdateLogic.kt`
**Dependencies:** Uses `NameIndexTestFixture` shared infrastructure.
**Acceptance Criteria:**
- GIVEN existing note in index WHEN `updateNotes` THEN note replaced in direct index
- GIVEN note that replaces a stub WHEN `updateNotes` THEN returns the stub as `DeletedStub`
- GIVEN non-top-level note WHEN `updateNotes` THEN children index also updated

---

## 5. Testing Strategy

### Approach
- **Phase 1** tests (1-6) are pure unit tests with no external dependencies. They test objects/utilities directly. These provide maximum ROI as they are fast and deterministic.
- **Phase 2** tests (7-8) require minimal dependency setup (mock or fake `IsVaultChecker`, use real `MutableSynchronizedSet`).
- **Phase 3** tests (9-11) require constructing the `RawLogic` infrastructure via a shared `NameIndexTestFixture`. Follow the established `NoteNameIndexDirectTest` pattern using `NewNoteFactoryImpl.createNewNoteWithoutSavingToFile` for realistic note creation without file IO.

### Test Standards (from CLAUDE.md)
- Extend `AsgardDescribeSpec` for unit tests
- Use GIVEN/WHEN/THEN with Kotest `describe`/`it` blocks
- One assertion per test block
- BDD style with DRY shared setup
- No blind delays, no mocking where avoidable

### Edge Cases to Prioritize
- Empty inputs and null values
- Boundary conditions (depth = 0, budget = 0, single element collections)
- Round-trip consistency (split then rejoin)
- Concurrent access patterns (for MutableSynchronizedSet)
- Recursive scenarios (stub creation chains, deletion chains)

---

## 6. Scope & Estimates

| Phase | Tests | Est. Effort | Priority |
|-------|-------|-------------|----------|
| Phase 1 | 6 test classes (VisitationTracker merged into GraphWalkerTest) | Low | HIGHEST |
| Phase 2 | 2 test classes | Low | HIGH |
| Phase 3 | 3 test classes + shared NameIndexTestFixture | Medium | HIGH |
| **Total** | **11 test classes + 1 shared fixture** | -- | -- |

### What is NOT in scope
- Integration tests (enough exist, the gap is in unit tests)
- Tests for deprecated/disabled code (`FrontMatterUpdatedFieldLogic`)
- Tests for simple data classes, interfaces, annotations, config objects
- Tests for test infrastructure modules (asgardTestTools, thorgCoreTestTools, asgardMock)
- The `itnernalApi` package rename (separate task)

### In scope but as separate commit
- BUG-3 fix: Replace `firstOrNull` with `first` in `ResultAccumulator.filterDuplicatesBasedOnLastStep` (done alongside `ResultAccumulatorTest`)

---

## 7. Resolved Questions

1. **Phase 3 test infrastructure:** RESOLVED. Follow the existing `NoteNameIndexDirectTest` pattern which uses `NewNoteFactoryImpl.createNewNoteWithoutSavingToFile`. Extract shared setup into a `NameIndexTestFixture` to DRY across the three Phase 3 test classes. This creates real `Note` objects without file IO.

2. **`ResultAccumulator` `firstOrNull` vs `first`:** RESOLVED. Fix it in same PR as `ResultAccumulatorTest`, as a separate commit. The test verifies correct deduplication behavior, and the fix makes the code fail-fast.

3. **`VisitationTracker` standalone vs merged:** RESOLVED. Merge into `GraphWalkerTest`. The coupling is tight: `VisitationTracker.recordVisit` takes `GraphWalker` (private constructor), so testing standalone requires constructing walkers anyway. Testing through `isAllowedToExplore` is the natural usage pattern and avoids unnecessary ceremony.
