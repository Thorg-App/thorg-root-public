# PLAN_REVIEWER Private State

## Review Round: 1
## Date: 2026-01-27
## Verdict: APPROVE_WITH_CHANGES

## Key Findings Summary

### Source Code Verification Completed
- Verified all 12 target classes exist at stated locations
- Verified `GraphWalker` has private constructor (factory `createForOrigin` required)
- Verified `VisitationTracker.recordVisit` takes `GraphWalker` (coupling concern)
- Verified `DeletionLogic` constructor needs `RawLogic`, `NoteNameIndexUnexpectedSignaller`, `OutFactory`
- Verified `RawLogic` needs `NameToNoteListMap`, `Logger`, `NoteSupportProviders`
- Verified `NoteSupportProviders` needs `NoteNameIndex`, `ContextResolver`, `LinkIndex`, `VisitHistoryCacheReader` (has `.mock(true)` companion helper)
- Verified `ProcessingDecider.shouldProcess` is private (public API is `splitByWhetherWeWillProcessOrNot`)
- Verified `MutableSynchronizedSet` is in `commonMain`, correctly placed in `jvmTest` per convention
- Verified `TruncationBudgetUtil.calculateBudgets` uses `totalBudget - leftBudget` for right (rounding always sums correctly by construction)
- Verified `TruncationConfig` has `require(beginningPercentage + endPercentage == 100)` constraint
- Verified `FakeNote` exists in `jvmMain` (not test code) and is available for tests
- Verified `NoteNameIndexDirectTest` uses `makeNoteInMemory` with `NewNoteFactoryImpl`
- Verified `NoteTestUtil` uses `FakeNote` + `Mocker` for vault mocking
- Verified existing `MutableSynchronizedMapLoadTest` and `MutableSynchronizedMapToListTest` exist (but no Set tests)
- Verified `ResultAccumulator.buildResult` is `suspend` and takes `noteResolver: suspend (NoteId) -> Note`

### Issues Raised
- I-1: TruncationBudgetUtil odd budget test is always-true (right = total - left)
- I-2: Phase 3 dependency chain is deeper than plan acknowledges
- I-3: VisitationTracker test requires GraphWalker instances (private constructor)
- I-4: MutableSynchronizedSet placement confirmed correct (informational)
- M-1: Missing empty frontmatter edge case
- M-2: Equal updated timestamps edge case
- M-3: GraphWalker journey accumulation test missing
- M-4: ProcessingDecider uses private shouldProcess - tests must use public API
- M-5: ResultAccumulator.buildResult needs noteResolver lambda

### Open Decision Points for PLANNER
1. Phase 3 note creation strategy: FakeNote vs NewNoteFactoryImpl
2. BUG-3 fix scope: same PR separate commit vs separate PR
3. VisitationTracker: standalone test vs merged into GraphWalkerTest

## Files Examined
- thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/shallowParse/impl/MarkdownUtil.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/graph/traverserL1/impl/GraphWalker.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/graph/traverserL1/impl/ResultAccumulator.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/graph/traverserL1/impl/VisitationTracker.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/git/conflict/NoteFrontMatterMerger.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/noteName/truncation/impl/util/TruncationBudgetUtil.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/noteName/truncation/NoteNameTruncator.kt (TruncationConfig)
- thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/shallowParse/impl/FullyQualifiedNameUtil.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/ProcessingDecider.kt
- asgardCore/src/commonMain/kotlin/com/asgard/core/threading/collections/MutableSynchronizedSet.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/impl/DeletionLogic.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/impl/AdditionLogic.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/impl/UpdateLogic.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/impl/RawLogic.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/impl/NameToNoteListMapImpl.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/NoteSupportProviders.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/impl/StubNoteImpl.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/FakeNote.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/IsVaultChecker.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/impl/NoteNameIndexUnexpectedSignaller.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/impl/Logger.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/graph/traverserL1/data/GraphNeighborhoodRequest.kt (JourneyDepths)
- thorgCore/src/jvmMain/kotlin/com/thorg/core/graph/traverserL1/data/GraphTraversalResult.kt (ArrivalPath)
- thorgCore/src/jvmTest/kotlin/com/thorg/core/index/NoteTestUtil.kt
- thorgCore/src/jvmTest/kotlin/com/thorg/core/index/nameIndex/NoteNameIndexDirectTest.kt
- thorgCore/src/jvmTest/kotlin/com/thorg/core/index/nameIndex/NoteNameIndexImplTest.kt
- asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/AsgardDescribeSpec.kt
