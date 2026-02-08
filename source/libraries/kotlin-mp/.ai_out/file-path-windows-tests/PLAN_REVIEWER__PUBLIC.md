# Plan Review

## Executive Summary
The plan correctly identifies implementation issues and proposes sound test additions for Unix. However, it violates PARETO's principle by proposing ~350 lines of Windows tests before the implementation is fixed. The Unix test additions are valuable and approved. The Windows test scope needs significant reduction to focus on core scenarios (~10-15 tests, ~100 lines) that deliver 80% of the value.

**Recommendation:** APPROVED WITH MAJOR REVISIONS - Reduce Windows test scope, fix test count discrepancy.

---

## Critical Issues (BLOCKERS)

### 1. Test Count Mismatch
**Issue:** Plan states "Total new Unix tests: 7" but implementation section only shows 6 test cases.

**Impact:** Discrepancy between stated scope and actual deliverables creates confusion.

**Recommendation:**
- Count again: parent() [1] + name() [2] + stripOutermostExtension() [2] + resolveStrictlyPrefixed() [1] = 6 tests
- Either find the missing 7th test or correct the count to 6

---

## Major Concerns (STRONG recommendations)

### 1. PARETO Violation - Windows Test Scope Too Large
**Issue:** Proposing ~350 lines of Windows tests when the underlying implementation has known bugs is poor ROI.

**Why:**
- Writing tests for broken functionality wastes effort
- Tests will document broken behavior, not verify correctness
- 80/20 rule: Get 80% confidence with 20% effort (10-15 core tests, not 60+ tests)
- Implementation fixes should come FIRST or be part of THIS task

**Recommendation:**
Reduce Windows test file to core scenarios (~10-15 tests, ~100 lines):
```kotlin
// Proposed minimal Windows test structure:
describe("Windows path tests") {
  // 1. Root path tests (C:\, D:\)
  it("WHEN path is C:\ THEN name returns C:\")
  it("WHEN path is C:\Users THEN parent returns C:\")

  // 2. Basic path operations
  it("WHEN path is C:\temp\foo.txt THEN name returns foo.txt")
  it("WHEN resolving C:\temp with foo\bar THEN returns C:\temp\foo\bar")
  it("WHEN path is C:\temp\foo.txt relativeTo C:\temp THEN returns foo.txt")

  // 3. Path normalization
  it("WHEN path uses forward slashes THEN normalizes to backslashes")

  // 4. Hidden files (document current dot-prefix behavior)
  it("WHEN file starts with dot THEN isHidden is true (Unix-style, not Windows native)")

  // 5. Edge cases
  it("WHEN path is C:\temp\ with trailing backslash THEN parent returns C:\")
  it("WHEN path has spaces THEN handled correctly")

  // 6. UNC paths (basic smoke test)
  it("WHEN path is \\server\share\file THEN name returns file")
}
```

**Value:** This gives 80% confidence in Windows compatibility with 20% of the effort. Comprehensive tests can come AFTER implementation is proven.

### 2. Implementation Fixes Out of Scope
**Issue:** Plan identifies critical implementation bugs but doesn't include fixes in the task scope.

**Why:** Tests without working implementation creates confusion about what's "passing" vs "documenting broken behavior".

**Recommendation:**
Choose ONE approach:
- **Option A (Preferred):** Add implementation fixes to THIS task
  - Fix `AbstractFilePath.name` to handle both "/" and "\"
  - Fix `removeLeadingSlash` to handle both slash types
  - Keep `isHidden` as-is with clear TODO (acceptable technical debt)

- **Option B:** Clearly document which tests WILL FAIL and why
  - Add comments in test file: `// EXPECTED FAILURE: Implementation uses Unix separator`
  - Create follow-up task for implementation fixes

### 3. Missing Test Failure Documentation
**Issue:** Plan doesn't clearly state which Windows tests will pass vs fail.

**Why:** Without this, implementer won't know if failures are expected or new bugs.

**Recommendation:**
In plan_03_testing.md, add section:
```markdown
## Expected Test Results

### Unix Tests
- All 6 new tests: EXPECTED TO PASS

### Windows Tests (until implementation fixed)
- name() tests: MAY FAIL if path not normalized to backslash
- relativeTo() tests: MAY FAIL due to removeLeadingSlash only checking "/"
- Root path tests: WILL FAIL for Windows-style roots (C:\)
- isHidden tests: PASS (documents current dot-prefix behavior)
- resolveStrictlyPrefixed() tests: LIKELY PASS (Java Paths.get() handles this)
```

---

## Simplification Opportunities (PARETO)

### 1. Windows Test File Scope
**Current approach:** 11 test categories, ~350 lines, comprehensive coverage

**Simpler alternative:** 3-4 test categories, ~100 lines, core coverage

**Value:** Achieves primary goal (verify Windows compatibility) with less maintenance burden

**Cost saved:**
- 250 lines of test code maintenance
- Hours of writing tests for broken functionality
- Mental overhead of tracking which failures are expected

### 2. Test-First vs Implementation-First
**Current approach:** Write all tests, document failures, fix later

**Simpler alternative:** Fix the 3 core implementation issues FIRST (name, removeLeadingSlash, root detection), THEN write tests

**Value:** Tests verify correctness, not broken behavior

**Cost saved:**
- No need to rewrite tests after implementation changes
- Clear pass/fail signal
- Less cognitive load

---

## Minor Suggestions (Optional improvements)

### 1. Test Names Could Be More Descriptive
The proposed test:
```kotlin
it("WHEN path has double dots before extension THEN strips only outermost extension")
```

Could be:
```kotlin
it("WHEN path is /tmp/file..txt THEN stripOutermostExtension returns /tmp/file.")
```

**Reason:** Concrete example in test name aids readability.

### 2. Consider Test Data Classes
For Windows tests with many similar scenarios (different drive letters, UNC paths), consider:
```kotlin
data class WindowsPathTestCase(
  val input: String,
  val expectedName: String,
  val expectedParent: String?
)

val testCases = listOf(
  WindowsPathTestCase("C:\\temp\\foo.txt", "foo.txt", "C:\\temp"),
  WindowsPathTestCase("D:\\data\\bar.log", "bar.log", "D:\\data"),
  // ...
)

testCases.forEach { case ->
  it("WHEN path is ${case.input} THEN name is ${case.expectedName}") {
    filePath(case.input).name shouldBe case.expectedName
  }
}
```

**Value:** DRY principle, easier to add/modify test cases.

---

## Strengths

### 1. Correct Problem Identification
The plan accurately identifies the Unix-specific assumptions in AbstractFilePath:
- `name` property using "/" as separator
- `isHidden` using dot-prefix
- Root path detection using "/" literal

This shows solid understanding of the codebase.

### 2. Good Unix Test Selection
The 6 proposed Unix tests are high-value additions:
- parent() with trailing slash - Common real-world scenario
- name() tests - Fill important gaps
- resolveStrictlyPrefixed() with spaces - Real-world edge case

These are PARETO-compliant (high value, low effort).

### 3. Proper Test Infrastructure Usage
- Correct use of `SimplifiedOS.Unixy` and `SimplifiedOS.Windowsy`
- Proper integration with `isIntegTestEnabled()`
- Follows existing test patterns (DescribeSpec, afterSpec cleanup)
- Good understanding of Kotest framework

### 4. Clear Analysis Documentation
The three plan files are well-structured:
- plan_01_analysis.md - Good test coverage audit
- plan_02_implementation.md - Clear identification of issues
- plan_03_testing.md - Proper test execution documentation

### 5. Acknowledges Technical Debt
Plan correctly notes that `isHidden` has a TODO for Windows support and accepts current behavior as acceptable. This is pragmatic.

---

## Verdict

**Status:** ✅ APPROVED WITH MAJOR REVISIONS

**Required Changes:**
1. **MUST FIX:** Resolve test count discrepancy (6 vs 7)
2. **MUST REDUCE:** Windows test scope to 10-15 core tests (~100 lines)
3. **MUST CLARIFY:** Either add implementation fixes to scope OR document expected failures

**Recommended Changes:**
4. **SHOULD ADD:** Expected test results section in testing plan
5. **SHOULD CONSIDER:** Implementation-first approach instead of test-first for Windows

**Why Approve:**
- Core approach is sound (add Unix tests, create Windows test file)
- Unix test additions are valuable and ready to implement
- Issues are scope-related, not design flaws
- Can proceed with revisions

**Why Not Reject:**
- No fundamental architectural problems
- No hacks or technical debt violations
- Good understanding of the codebase
- Just needs scope reduction to align with PARETO

**Next Steps:**
1. Revise plan_02_implementation.md to reduce Windows test scope to core scenarios
2. Fix test count in plan_02_implementation.md
3. Add expected test results section to plan_03_testing.md
4. Consider whether implementation fixes should be added to this task
5. Re-submit for review or proceed to implementation if above changes are minor
