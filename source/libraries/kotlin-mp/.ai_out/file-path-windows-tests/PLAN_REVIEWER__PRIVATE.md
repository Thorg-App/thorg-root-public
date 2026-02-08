# Plan Review - Internal State

## Review Timestamp
2025-12-08

## Context Analysis

### Existing Implementation Review
- Reviewed `FilePathImplUnixyIntegTest.kt` - ~660 lines, comprehensive coverage
- Reviewed `AbstractFilePath.kt` - Has clear Unix assumptions (name uses "/", isHidden uses dot-prefix)
- Reviewed `FilePath.kt` interface and `FilePathImplJVM.kt` - Uses Java's `Paths.get()` which handles both Unix and Windows
- Reviewed `SimplifiedOS` enum - Has `Unixy` and `Windowsy` options, can filter tests by OS
- Reviewed `isIntegTestEnabled()` - Properly supports OS-specific test filtering

### Key Observations

#### Implementation Quality
- Uses Java's `Paths.get()` which normalizes paths correctly for the platform
- AbstractFilePath has Unix-specific assumptions that WILL fail on Windows:
  1. `name` property uses `substringAfterLast("/")` - will break on Windows backslashes
  2. `isHidden` uses dot-prefix (has TODO for Windows support)
  3. Root path checks use "/" literal
- The `removeLeadingSlash` private function in FilePath.kt only checks for "/"

#### Test Structure Quality
- Existing Unix tests are well-structured using Kotest DescribeSpec
- Good use of GIVEN/WHEN/THEN patterns
- Proper cleanup with `afterSpec`
- OS filtering properly implemented

### Plan Assessment

#### Part 1: Missing Unix Test Cases (7 tests)
**APPROVED** - These are good additions:
1. parent() with trailing slash - HIGH VALUE (common scenario)
2. name() relative path without directory - HIGH VALUE
3. name() with multiple consecutive dots - MEDIUM VALUE (edge case)
4. stripOutermostExtension() double dots before extension - MEDIUM VALUE
5. stripOutermostExtension() directory has dot - MEDIUM VALUE
6. resolveStrictlyPrefixed() with spaces - HIGH VALUE (common scenario)

**Issue identified**: The plan says 7 tests but only lists 6 in the implementation section.

#### Part 2: Windows Test File
**CONCERNS**:
1. **BLOCKING**: Test file will fail until implementation is fixed - this is acknowledged but not clearly managed
2. **SCOPE CREEP**: Plan proposes ~350 lines of Windows tests but only 7 Unix tests. This is imbalanced.
3. **ROI Question**: Writing comprehensive Windows tests before fixing the implementation violates TDD and wastes effort
4. **Missing**: No clear documentation of EXPECTED failures vs bugs

#### Part 3: Implementation Fixes
**APPROVED** - Correctly identifies the issues, but:
- **CONCERN**: This is documented but NOT part of the task scope
- **RISK**: Tests will be written that document broken behavior

### Principle Violations

#### PARETO (80/20) - VIOLATED
- Writing 350 lines of Windows tests when implementation is broken is NOT 80/20
- Better approach: Fix implementation first, THEN add comprehensive tests
- Alternative: Write minimal Windows smoke tests (~50 lines) to verify basic functionality

#### KISS - VIOLATED
- Over-engineering the Windows test file before implementation works
- Simpler: Start with 10-15 core Windows tests, not 350 lines

#### NO HACKS - CLEAN
- Plan doesn't propose hacks, which is good

### What Should Change

1. **Reduce Windows test scope** to core scenarios (~10-15 tests, ~100 lines max):
   - Basic path resolution
   - Root path handling (C:\)
   - name() extraction
   - parent() on Windows paths
   - One UNC path test

2. **Add implementation fixes to THIS task** or clearly state they're out of scope

3. **Document test expectations**: Which tests WILL fail and why

4. **Fix the count**: Plan says 7 Unix tests but implementation shows 6

### Decision Points

**Approve with revisions?** YES
- Core approach is sound (add Unix tests, create Windows file)
- Issues are fixable with scope reduction
- Not a fundamental design flaw

**Key message**: Simplify Windows tests to match PARETO principle - get 80% value with 20% effort
