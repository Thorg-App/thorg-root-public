# Implementation Review: Content + Updated Field Tests

## Summary

The implementation adds two new test cases to verify that when content AND the `updated` field are modified simultaneously, the explicit `updated` timestamp should be preserved (not revised to current time). The tests cover both future and past timestamp scenarios.

**Overall Assessment: PASS with MINOR issues**

The implementation correctly captures the desired behavior and follows existing patterns in the file. There are a few minor improvements that could enhance DRY compliance and test structure clarity.

---

## PASS Items (Things Done Well)

1. **Correctness**: Both test cases accurately test the described scenarios:
   - Future timestamp (currentMillis + 10,000ms)
   - Past timestamp (currentMillis - 10,000ms)

2. **Test Logic**: The tests correctly:
   - Update BOTH content AND `updated` field simultaneously via `updateContentAndUpdatedField()`
   - Assert that the explicit timestamp is preserved using `shouldBeEqual`
   - Use `awaitKernelSettled()` for proper synchronization (no race conditions)

3. **Helper Function**: The new `updateContentAndUpdatedField()` function (lines 175-202) properly:
   - Updates both frontmatter and content atomically
   - Uses the same `FrontMatterProcessor` pattern as existing helpers
   - Emits file modification event to trigger kernel processing

4. **BDD Style Compliance**: The test structure follows existing patterns:
   - Nested `describe` blocks with `WHEN`/`AND` prefixes
   - `it` blocks with `THEN` descriptions

5. **No Blind Delays**: The tests use `awaitKernelSettled()` for synchronization, not blind delays.

6. **Expected Failure Documented**: The IMPLEMENTOR correctly noted that tests fail as expected, documenting desired but not-yet-implemented behavior.

---

## ISSUE Items

### [MINOR] DRY Violation: Duplicated FrontMatterProcessor Instantiation

**Location**: Lines 175-202 (`updateContentAndUpdatedField`) vs Lines 132-157 (`updateFrontMatterField`)

Both helper functions create their own `FrontMatterProcessor` instance with identical code:
```kotlin
val frontMatterProcessor =
  com.thorg.core.markdown.shallowParse.impl.FrontMatterProcessor(
    com.thorg.testsetup.UnitTestFactory.yamlMapper(),
  )
```

**Suggestion**: Consider extracting `FrontMatterProcessor` creation to a shared constant or function, or refactor `updateContentAndUpdatedField` to use `updateFrontMatterField` internally if feasible.

However, this is a MINOR issue because:
- The duplication is localized within test helpers
- The functions have different responsibilities (one updates field only, one updates content+field)

---

### [MINOR] Test Structure Could Use Data-Driven Approach

**Location**: Lines 84-122

The two test cases (FUTURE and PAST) have nearly identical structure:
```kotlin
describe("AND 'updated' field is set to a FUTURE value") {
  it("THEN updated field should be preserved as-is (NOT revised to current time)") {
    val currentUpdatedMillis = kernel.getByIdOrThrow(note1.id).updatedMillis
    val futureUpdatedMillis = currentUpdatedMillis + 10_000
    updateContentAndUpdatedField(note1, "Content updated with future timestamp", futureUpdatedMillis, ...)
    awaitKernelSettled()
    val actualUpdatedMillis = kernel.getByIdOrThrow(note1.id).updatedMillis
    actualUpdatedMillis shouldBeEqual futureUpdatedMillis
  }
}
// Nearly identical for PAST case with -10_000
```

Per `in_tests__be_DRY_by_using_data_driven_tests.md`, this could be a data-driven test:
```kotlin
data class TimestampTestCase(val name: String, val offsetMs: Long, val contentSuffix: String)
val testCases = listOf(
  TimestampTestCase("FUTURE", 10_000, "future"),
  TimestampTestCase("PAST", -10_000, "past")
)
for (case in testCases) {
  describe("AND 'updated' field is set to a ${case.name} value") {
    it("THEN updated field should be preserved as-is (NOT revised to current time)") {
      // ... parameterized test body
    }
  }
}
```

**Verdict**: MINOR because:
- Only 2 cases (marginal benefit from data-driven approach)
- Current structure is clear and self-documenting
- Existing tests in the file don't use data-driven patterns

---

### [MINOR] Unused Import

**Location**: Line 29
```kotlin
val out = outFactory.getOutForClass(NoteUpdated_FrontMatterUpdatedFieldModifiedAccordingly_IntegTest::class)
```

The `out` variable is declared but never used. While this is pre-existing code (not added by this change), it's worth noting.

---

## Documentation Updates Needed

None required. The existing thorg note reference at line 21-22 remains accurate:
```kotlin
* [Keep Updated Field up to Date](thorg://notes/tj93rkqfpjffge3dajginyz)
```

---

## Final Verdict

**APPROVED** - The implementation correctly addresses the requirements:
1. Both forward (future) and backward (past) timestamp cases are covered
2. Tests update BOTH content AND `updated` field simultaneously
3. Tests assert the explicit timestamp is preserved (not revised)
4. Tests follow existing patterns and use proper synchronization
5. Tests fail as expected, documenting desired behavior

The MINOR issues identified are improvements, not blockers.
