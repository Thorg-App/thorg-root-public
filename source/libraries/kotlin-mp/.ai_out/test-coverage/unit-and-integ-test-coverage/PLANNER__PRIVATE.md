# PLANNER Private State

## Status: COMPLETE (Iteration 1 Revision Done)

## Iteration 1: Review Feedback Decisions

### IMPORTANT Items

| ID | Item | Decision | Rationale |
|----|------|----------|-----------|
| I-1 | TruncationBudgetUtil incorrect test case | ACCEPT | Replaced "no rounding loss" (tautological) with specific `.toInt()` truncation test: budget 101, 50% split -> left=50, right=51 |
| I-2 | Phase 3 shared NameIndexTestFixture | ACCEPT | Added explicit `NameIndexTestFixture` extraction plan, following `NoteNameIndexDirectTest` pattern per TOP_LEVEL_AGENT guidance. Documents all dependencies including `NoteNameIndexUnexpectedSignaller`. |
| I-3 | VisitationTracker merge into GraphWalkerTest | ACCEPT | Coupling is tight: `recordVisit` takes `GraphWalker` (private constructor). Merged tracker tests into GraphWalkerTest as a `describe("VisitationTracker behavior")` subsection. Reduces test classes from 12 to 11. |
| I-4 | MutableSynchronizedSet test placement | NO_ACTION | Reviewer confirmed `jvmTest` placement is correct per project conventions. No change needed. |

### MINOR Items

| ID | Item | Decision | Rationale |
|----|------|----------|-----------|
| M-1 | MarkdownUtil empty frontmatter edge case | ACCEPT | Added: "GIVEN markdown with empty frontmatter section (two consecutive `---`) WHEN `split` THEN returns empty frontmatter string and correct content" |
| M-2 | NoteFrontMatterMerger equal timestamps | ACCEPT | Added: "GIVEN conflicting `updated` key with equal numeric values WHEN `combine` THEN uses either (both are equivalent)". Low cost to add, catches a logical edge case. |
| M-3 | GraphWalker journey accumulation test | ACCEPT | Added: "GIVEN walker at origin WHEN `walkTowards` target THEN journey has exactly one step with correct fromNoteId, toNoteId, and linkType" |
| M-4 | ProcessingDecider private shouldProcess | ACCEPT | Reframed all acceptance criteria through the public `splitByWhetherWeWillProcessOrNot` API. Criteria now reference `StagedResult.SplitResult` membership. |
| M-5 | ResultAccumulator noteResolver lambda | ACCEPT | Added implementation note about providing `FakeNote`-based or map-based `noteResolver` lambda. |

### TOP_LEVEL_AGENT Guidance on Open Questions

1. **Phase 3 note creation**: Follow `NoteNameIndexDirectTest` pattern. DONE - documented `NameIndexTestFixture` using `NewNoteFactoryImpl.createNewNoteWithoutSavingToFile`.
2. **BUG-3 fix**: Include in same PR, separate commit. DONE - documented in BUG-3 recommendation and Test 3 implementation notes.
3. **VisitationTracker**: Merge into GraphWalkerTest since coupling is tight. DONE - merged, reduced total test classes to 11.

## Changes Summary (Original -> Revised)

- **12 test classes -> 11 test classes** (VisitationTracker merged into GraphWalkerTest)
- **Phase 1: 7 tests -> 6 tests** (VisitationTrackerTest absorbed)
- **Section 7: "Open Questions" -> "Resolved Questions"** (all 3 resolved)
- **BUG-3 recommendation:** Changed from "consider the fix" to "fix in same PR, separate commit"
- **Test numbering:** Renumbered tests 8-12 to 7-11 due to VisitationTracker merge
- **New: NameIndexTestFixture** documented in Phase 3 infrastructure section
- **New edge cases:** MarkdownUtil empty frontmatter, NoteFrontMatterMerger equal timestamps, GraphWalker journey accumulation
- **ProcessingDeciderTest:** Reframed through public API
- **TruncationBudgetUtilTest:** Replaced tautological test with concrete truncation behavior test
- **ResultAccumulatorTest:** Added noteResolver implementation note

## Analysis Summary

### Investigation Steps Taken
1. Listed all source directories in thorgCore (jvmMain) and asgardCore (commonMain + jvmMain)
2. Listed all test directories in both modules
3. Used Python script to cross-reference source class names against test file references
4. Read source bodies of all high-priority untested classes
5. Checked asgardGit module for completeness
6. (Iteration 1) Read NoteNameIndexDirectTest to validate Phase 3 pattern
7. (Iteration 1) Read GraphWalker and VisitationTracker source to validate merge decision
8. (Iteration 1) Read ProcessingDecider source to confirm shouldProcess is private

### Key Findings

#### thorgCore Untested Classes (with logic worth testing)
Identified ~80 untested source files. After filtering out data classes, interfaces, exceptions, dev_only, and simple config files, identified 11 highest-value targets (originally 12, reduced by VisitationTracker merge) across 3 priority tiers.

#### asgardCore Untested Classes
Identified ~60 untested source files. Most are infrastructure (logging sinks, platform-specific implementations, serializers). The one high-value gap is `MutableSynchronizedSet` (13 methods, zero tests, used in concurrent code).

#### Bugs Found
1. `itnernalApi` typo in package name (5 files)
2. `ResultAccumulator.filterDuplicatesBasedOnLastStep` uses fragile `firstOrNull` inside `mapNotNull` -- to be fixed alongside tests
3. `FrontMatterUpdatedFieldLogic` is deprecated and disabled -- noted but not actionable

### Key Decision Points (RESOLVED)
- Phase 3 tests follow `NoteNameIndexDirectTest` pattern with `NewNoteFactoryImpl.createNewNoteWithoutSavingToFile`
- Shared `NameIndexTestFixture` extracts common setup for DRY
- VisitationTracker tested via GraphWalkerTest (tight coupling, private constructor)
- BUG-3 fix in same PR, separate commit
- ProcessingDecider tested through public `splitByWhetherWeWillProcessOrNot` API

### Files Examined in Detail
- `thorgCore/.../MarkdownUtil.kt` -- split/rejoin logic, cleanFromExtraNewLineAtStart
- `thorgCore/.../GraphWalker.kt` -- createForOrigin, isAllowedToExplore, walkTowards, hasDepthBudgetFor
- `thorgCore/.../VisitationTracker.kt` -- recordVisit, getPreviousMaxJourneyDepth
- `thorgCore/.../ResultAccumulator.kt` -- addArrival, buildResult, filterDuplicatesBasedOnLastStep
- `thorgCore/.../NoteFrontMatterMerger.kt` -- combine with updated field special handling
- `thorgCore/.../TruncationBudgetUtil.kt` -- calculateBudgets
- `thorgCore/.../FullyQualifiedNameUtil.kt` -- combine with lowercase verification
- `thorgCore/.../ProcessingDecider.kt` -- splitByWhetherWeWillProcessOrNot, shouldProcess, ifExistsMustBeAFile
- `thorgCore/.../AdditionLogic.kt` -- addNewNotes, addAsStubIfAbsent (recursive)
- `thorgCore/.../DeletionLogic.kt` -- depopulateNoteNameIndex, deletionNoChildren, deletionHasChildren (recursive)
- `thorgCore/.../UpdateLogic.kt` -- updateNotes, updateChildrenIndexIfNotTopLevel, updateDirectIndex
- `thorgCore/.../RawLogic.kt` -- core index operations (read to understand AdditionLogic/DeletionLogic/UpdateLogic dependencies)
- `thorgCore/.../NoteMutatorImpl.kt` -- atomicallyWriteToFileIfPreviousUnchanged (already has integ test)
- `thorgCore/.../FrontMatterUpdatedFieldLogic.kt` -- deprecated, disabled, skipped
- `asgardCore/.../MutableSynchronizedSet.kt` -- 13 methods, all suspend, mutex-based
- `thorgCore/.../VaultAwareNoteNameIndexImpl.kt` -- simple filtering logic
- `thorgCore/.../UnresolvedLinksIndexImpl.kt` -- mutex-wrapped delegation
- `thorgCore/.../IndexDocumentFactory.kt` -- Lucene document building
- `thorgCore/.../SearchQueryBuilder.kt` -- query construction with strategies
- `thorgCore/.../NoteNameIndexDirectTest.kt` -- existing test pattern for Phase 3 reference
