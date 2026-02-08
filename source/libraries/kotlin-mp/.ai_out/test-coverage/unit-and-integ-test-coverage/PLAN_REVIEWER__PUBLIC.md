# Plan Review: Test Coverage Gap Analysis & Implementation Plan

## Overall Assessment: APPROVE_WITH_CHANGES

The plan is well-structured, demonstrates thorough codebase analysis, and correctly applies the 80/20 principle. The priority ordering is sensible and the phased approach is practical. However, there are a few technical feasibility concerns with Phase 3, one incorrect acceptance criterion in Test 6, and some missing edge cases worth adding. The bugs are properly identified and categorized.

---

## Strengths

1. **Excellent prioritization.** The plan correctly identifies that pure unit tests (Phase 1) provide the highest ROI and should come first. The progression from pure logic -> mocked deps -> complex infrastructure is sound.

2. **Thorough methodology.** The PLANNER excluded the right things (data classes, interfaces, exceptions, dev_only code) and focused on logic-bearing classes with complex branching.

3. **Bug identification is accurate.** BUG-1 (typo) and BUG-3 (`firstOrNull` fragility) are correctly identified and properly scoped out of the testing task. BUG-2 (deprecated code) is correctly dismissed.

4. **Scope is appropriate.** 12 test classes is a reasonable number. The PLANNER did not try to boil the ocean.

5. **Test file locations are correct.** All proposed paths follow the `jvmTest` convention from the CLAUDE.md standards for non-Shared, non-NodeJS modules.

6. **Standards compliance.** The plan correctly specifies `AsgardDescribeSpec`, GIVEN/WHEN/THEN, and one-assert-per-test-block -- all matching the project's testing standards.

---

## Issues Found

### BLOCKING

None.

### IMPORTANT

#### I-1: Test 6 (`TruncationBudgetUtilTest`) -- Acceptance criteria contain an incorrect test case

The plan states:

> GIVEN budget 100 and 70% split WHEN `calculateBudgets` THEN left=70, right=30

However, examining `TruncationConfig`, the constructor enforces `beginningPercentage + endPercentage == 100`. The `TruncationBudgetUtil.calculateBudgets` uses `config.beginningPercentage` for the left portion. So with `beginningPercentage=70, endPercentage=30`, left would be `(100 * 70 / 100.0).toInt() = 70` and right would be `100 - 70 = 30`. This specific case IS correct.

BUT the plan also states:

> GIVEN odd budget WHEN `calculateBudgets` THEN left + right equals totalBudget (no rounding loss)

This is **always true by construction** because `rightBudget = totalBudget - leftBudget`. The test would never fail. A more valuable test would verify the **distribution** is correct for odd budgets, e.g., GIVEN budget 101 and 50% split WHEN `calculateBudgets` THEN left=50, right=51 (verifying `toInt()` truncation behavior).

**Recommendation:** Replace the "no rounding loss" test with a test that verifies the specific truncation behavior of `.toInt()` for non-integer divisions, which is where the real edge case lies.

#### I-2: Phase 3 feasibility -- `DeletionLogic` requires `NoteNameIndexUnexpectedSignaller` which needs `OutFactory`

The PLANNER's dependency list for Phase 3 mentions "Requires constructing `RawLogic` with `NameToNoteListMapImpl`, a `Logger`, and `NoteSupportProviders`." This is incomplete for `DeletionLogic`. The constructor is:

```kotlin
class DeletionLogic(
  private val rawLogic: RawLogic,
  private val unexpectedSignaller: NoteNameIndexUnexpectedSignaller,
  private val outFactory: OutFactory,
)
```

And `NoteNameIndexUnexpectedSignaller` itself needs an `OutFactory`. Meanwhile, `RawLogic` needs a `Logger` (which needs `OutFactory`) and `NoteSupportProviders` (which needs `NoteNameIndex`, `ContextResolver`, `LinkIndex`, `VisitHistoryCacheReader`).

This is NOT infeasible -- the existing `NoteTestUtil` already constructs `FakeNote` objects with mocked `Vault`, and `AsgardDescribeSpec` provides `outFactory`. But the plan should acknowledge the setup complexity more honestly and recommend extracting a shared test helper (e.g., `NameIndexTestFixture`) for all three Phase 3 tests rather than repeating setup code.

**Recommendation:** Add an explicit implementation note: "Create a `NameIndexTestFixture` class that constructs `RawLogic`, `Logger`, `NoteNameIndexUnexpectedSignaller`, and the three logic classes from a shared `outFactory`. Use `NoteSupportProviders.mock(true)` for `noteSupportProviders` and `FakeNote` for test note creation. This fixture is shared across all three Phase 3 test classes."

#### I-3: `VisitationTracker` test -- the `recordVisit` method takes `GraphWalker`, but `GraphWalker` has a private constructor

The acceptance criteria say:

> GIVEN tracker with recorded visit WHEN `getPreviousMaxJourneyDepth` THEN returns recorded depth

But `VisitationTracker.recordVisit(currentWalker: GraphWalker)` requires a `GraphWalker` instance, and `GraphWalker` has a `private constructor` -- it can only be created via `createForOrigin()`. This is feasible (create via factory method), but the plan's acceptance criteria imply direct depth control which requires setting up proper `JourneyDepths` and calling `walkTowards` to get a walker at the right depth.

**Recommendation:** The plan should note that `VisitationTracker` tests will use `GraphWalker.createForOrigin()` and `walkTowards()` to obtain walkers at specific depths. Alternatively, if the tests become too coupled to `GraphWalker`, consider testing `VisitationTracker` through `GraphWalker.isAllowedToExplore` (which uses the tracker) rather than testing it in isolation. This may actually be a better testing strategy since `VisitationTracker` is essentially an implementation detail of graph traversal.

#### I-4: `MutableSynchronizedSet` is in `commonMain` -- test placement question

The PLANNER places the test at `asgardCore/src/jvmTest/`. Given that `MutableSynchronizedSet` is in `commonMain` and uses `kotlinx.coroutines.sync.Mutex` (a KMP construct), the test could potentially go in `commonTest`. However, per the CLAUDE.md testing standards for non-Shared, non-NodeJS modules: "New tests should be placed within `jvmTest`." Since `asgardCore` is not a `*Shared` or `*NodeJS` module, `jvmTest` is correct.

**Recommendation:** No change needed. This is just a note confirming the placement is correct per project conventions.

### MINOR

#### M-1: Missing edge case in `MarkdownUtilTest` -- empty frontmatter

The acceptance criteria do not cover the case of valid but empty frontmatter:

```markdown
---
---
content here
```

This would result in `parts[1]` being empty string. The `cleanFromExtraNewLineAtStart` would return empty string. Worth testing.

**Recommendation:** Add: "GIVEN markdown with empty frontmatter section WHEN `split` THEN returns empty frontmatter string and correct content."

#### M-2: Missing edge case in `NoteFrontMatterMergerTest` -- equal `updated` timestamps

The acceptance criteria cover ours > theirs and theirs > ours, but not the case where both `updated` values are equal numeric strings but have different string representations (which would not hit the `oursValue == theirsValue` equality check since they are `InternalYamlLiteral` objects). However, looking at the code more carefully, `InternalYamlLiteral` is likely a data class so value equality would work. This is a minor edge case.

**Recommendation:** Optionally add: "GIVEN conflicting `updated` key with equal numeric values WHEN `combine` THEN uses either (both are equivalent)."

#### M-3: `GraphWalkerTest` acceptance criteria -- missing test for `walkTowards` journey accumulation

The plan tests that `walkTowards` returns correct `currentNoteId` and decremented depth, but does not test that the journey steps accumulate correctly (i.e., that `journey.steps` grows by one on each walk).

**Recommendation:** Add: "GIVEN walker at origin WHEN `walkTowards` target THEN journey has exactly one step with correct fromNoteId, toNoteId, and linkType."

#### M-4: `ProcessingDeciderTest` -- `shouldProcess` is private

The plan's acceptance criteria reference `shouldProcess` directly, but looking at the `ProcessingDecider` class, `shouldProcess` is a `private` method. Tests should go through the public `splitByWhetherWeWillProcessOrNot` method.

**Recommendation:** Reframe acceptance criteria in terms of `splitByWhetherWeWillProcessOrNot`. For example: "GIVEN a `StagedResult` with file in valid vault WHEN `splitByWhetherWeWillProcessOrNot` THEN the file appears in `toProcess.toIndex`."

#### M-5: `ResultAccumulatorTest` -- `buildResult` is a `suspend` function requiring `noteResolver`

The plan does not mention that `buildResult` takes a `suspend (NoteId) -> Note` lambda. Tests will need to provide a fake note resolver. This is straightforward but should be noted.

**Recommendation:** Add implementation note: "Provide a simple `noteResolver` lambda using `FakeNote` for test purposes."

---

## Specific Recommendations by Phase

### Phase 1 (Tests 1-7)

These are well-scoped and highly feasible. Proceed as planned with the corrections noted in I-1 (TruncationBudgetUtil edge case), M-1 (MarkdownUtil empty frontmatter), and M-3 (GraphWalker journey accumulation).

### Phase 2 (Tests 8-9)

For Test 8 (`ProcessingDeciderTest`), reframe the acceptance criteria per M-4 to use the public API. For Test 9 (`MutableSynchronizedSetTest`), the plan is clean and straightforward.

### Phase 3 (Tests 10-12)

This is the highest-risk phase. The dependency setup for `RawLogic` is non-trivial. Per I-2, extract a shared `NameIndexTestFixture`. The existing `FakeNote` class and `NoteTestUtil.convertNoteNamesToMockNotes` provide good starting points, but note that `FakeNote` is in `jvmMain` (not test code), so it is available.

Key observation: `NoteNameIndexDirectTest` already exists with `makeNoteInMemory` using `NewNoteFactoryImpl`. The Phase 3 tests could follow this pattern rather than using `FakeNote` -- which avoids mocking. The plan should investigate and settle on one approach to avoid DRY violations across the three test classes.

---

## Questions for PLANNER

1. **Phase 3 test note creation strategy:** The plan mentions both `NoteTestUtil` (uses `FakeNote` + mocked `Vault`) and `StubNoteImpl.create` as options. The existing `NoteNameIndexDirectTest` uses `NewNoteFactoryImpl.createNewNoteWithoutSavingToFile`. Which approach should be standardized for Phase 3? Using `FakeNote` is simpler but `createNewNoteWithoutSavingToFile` provides more realistic notes. A decision here avoids inconsistency across the three test classes.

2. **BUG-3 `firstOrNull` vs `first` fix:** The plan says "consider the `first()` fix." Should the IMPLEMENTER be explicitly tasked with making this fix as part of Test 4 (`ResultAccumulatorTest`), or should it be a separate commit? My recommendation: fix it in the same PR but as a separate commit, since the test will verify the correct behavior regardless.

3. **`VisitationTracker` isolation vs integration with `GraphWalker`:** Given the private constructor constraint on `GraphWalker`, would the PLANNER consider merging the `VisitationTrackerTest` acceptance criteria into `GraphWalkerTest`? The tracker is a simple collaborator that is always used with the walker. Testing them together would be more natural and avoid the ceremony of constructing walkers just to test the tracker.

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Summary:** The plan is solid and well-prioritized. The five IMPORTANT items should be addressed before implementation begins: (I-1) fix the TruncationBudgetUtil test case, (I-2) plan for shared Phase 3 test infrastructure, (I-3) clarify VisitationTracker test strategy given the private constructor constraint, and (I-4) confirm MutableSynchronizedSet test placement (already correct, just confirmed). The MINOR items (M-1 through M-5) are nice improvements that the IMPLEMENTER can incorporate. No blocking issues found.
