# Plan Review: Remove `THORG_ROOT_TEST_RUN_MARKERS` Environment Variable

**Reviewer**: PLAN_REVIEWER Agent
**Date**: 2025-12-09
**Plan Version**: Initial Implementation Plan

---

## Executive Summary

The plan demonstrates a solid understanding of the refactoring goal and proposes a reasonable approach to internalize the `THORG_ROOT_TEST_RUN_MARKERS` environment variable within Gradle. However, there are several critical issues that need to be addressed before implementation.

**Verdict**: **REQUEST_REVISIONS**

---

## 1. Strengths

### 1.1 Comprehensive Analysis
- **Complete file identification**: The plan correctly identifies all 5 locations where `THORG_ROOT_TEST_RUN_MARKERS` is currently used
- **Clear current state**: Good documentation of existing usage patterns across shell scripts, Gradle, and Kotlin code

### 1.2 Sound Overall Strategy
- **Centralized definition**: Using `CommonBuildConfig.kt` as a single source of truth adheres to DRY principles
- **Logical approach**: Having Gradle set the environment variable for test JVM processes is the right architectural choice
- **Maintains existing behavior**: The approach preserves the runtime behavior of `TestRanMarkerAdder.kt` without requiring changes to Kotlin test code

### 1.3 Good Documentation
- **Clear implementation order**: Steps are sequenced logically to maintain working tests throughout
- **Testing strategy**: Includes verification steps at each stage
- **Anticipated challenges**: Identifies potential issues with build-logic visibility and IntelliJ runner

---

## 2. Issues and Concerns

### 2.1 CRITICAL: Missing THORG_ROOT Access in Build-Logic (HIGH)

**Issue**: The plan assumes `THORG_ROOT` is available in `buildlogic.kotlin-multiplatform.gradle.kts` (Step 2, line 91-92), but the current codebase shows no evidence of `THORG_ROOT` being read in build-logic files.

**Evidence**:
- Grep search for `THORG_ROOT.*=` in build-logic directory returned no results
- `CommonBuildConfig.kt` does not currently access any environment variables
- Convention plugins (build-logic) execute in a different context than project build files

**Impact**:
- Step 2 code will fail at runtime with "THORG_ROOT is not set" error
- The entire implementation approach may need restructuring

**Recommendation**:
Add environment variable reading in the convention plugin:

```kotlin
// In buildlogic.kotlin-multiplatform.gradle.kts, add near the top:
val THORG_ROOT = System.getenv("THORG_ROOT")
  ?: throw GradleException("Environment variable THORG_ROOT is not set")
```

This needs to be explicitly documented in Step 2.

### 2.2 CRITICAL: Inconsistent Implementation Pattern (HIGH)

**Issue**: The plan has different patterns for reading `THORG_ROOT` across files:

- **Step 2** (buildlogic.kotlin-multiplatform.gradle.kts): Uses `System.getenv()` → throws `RuntimeException`
- **Step 3** (SingleJvmTestTask.kt): Uses `System.getenv()` → throws `RuntimeException`
- **Existing** (thorgKotlinMP.build.gradle.kts): Uses `getenv()` → throws `RuntimeException`

But the error types differ:
- Step 2 & 3 suggest `RuntimeException`
- Existing code in thorgKotlinMP uses `RuntimeException` for THORG_ROOT but `GradleException` for THORG_ROOT_TEST_RUN_MARKERS

**Recommendation**:
Standardize on `GradleException` for Gradle-related errors (not `RuntimeException`). Update Step 2 and Step 3 to use:

```kotlin
val THORG_ROOT = System.getenv("THORG_ROOT")
  ?: throw GradleException("Environment variable THORG_ROOT is not set. [THORG_ROOT](thorg://notes/ozvo577dzm79cwjem1t329r)")
```

This matches the existing pattern in `thorgKotlinMP.build.gradle.kts` (line 14).

### 2.3 HIGH: Missing Test Environment Configuration (HIGH)

**Issue**: The plan adds `environment()` configuration to `testRuns["test"].executionTask.configure` (Step 2) but does NOT add it to `configureSingleJvmTestTask()` in SingleJvmTestTask.kt (Step 3).

Looking at Step 3's code (lines 115-128), the `environment()` call is shown but the current implementation of `SingleJvmTestTask.kt` shows it doesn't configure ANY environment variables.

**Impact**:
- When running tests via `singleJvmTest` task, `THORG_ROOT_TEST_RUN_MARKERS` will not be set
- `TestRanMarkerAdder` will fail when tests are run individually
- This is a common development workflow that would break

**Recommendation**:
Step 3 implementation is actually correct in the plan, but needs emphasis that this is NEW functionality being added. Also ensure both places use the same implementation pattern.

### 2.4 MEDIUM: Path Definition Function Design (MEDIUM)

**Issue**: The `testRunMarkersPath()` function in Step 1 (line 79) takes `thorgRoot: String` as a parameter, but this creates a subtle coupling issue.

**Concerns**:
1. The function doesn't validate that the path exists or is valid
2. No documentation about whether the path should have a trailing slash
3. The hardcoded `.out/test_run_markers` path structure is not documented

**Recommendation**:
Enhance the function with validation and documentation:

```kotlin
/**
 * Computes the absolute path for the test run markers directory.
 * Used to verify that all required tests have actually run during releases.
 *
 * Directory structure: `${THORG_ROOT}/.out/test_run_markers/${projectName}/${markerType}`
 * Example: `/path/to/thorg/.out/test_run_markers/asgardCore/jvm-integ`
 *
 * @param thorgRoot The THORG_ROOT directory path (absolute path required)
 * @return The absolute path to the test run markers directory
 */
fun testRunMarkersPath(thorgRoot: String): String {
  require(thorgRoot.isNotBlank()) { "thorgRoot must not be blank" }
  return "$thorgRoot/.out/test_run_markers"
}
```

### 2.5 MEDIUM: Import Statement Missing (MEDIUM)

**Issue**: Step 3 shows calling `CommonBuildConfig.testRunMarkersPath()` but doesn't show the import statement needed in `SingleJvmTestTask.kt`.

**Recommendation**:
Add to Step 3 instructions:

```kotlin
// Add import at top of SingleJvmTestTask.kt
import CommonBuildConfig
```

Or clarify that it's automatically available in the same package.

### 2.6 LOW: Shell Script Error Handling (LOW)

**Issue**: The updated shell scripts (Step 5) remove the check for `THORG_ROOT_TEST_RUN_MARKERS` but don't add any comment explaining why the change was made or where the path is now defined.

**Recommendation**:
Add explanatory comments in the shell scripts:

```sh
# _clean_verifier_data.sh
main() {
  # Path is now derived directly from THORG_ROOT
  # (was previously set as separate THORG_ROOT_TEST_RUN_MARKERS env var)
  eai rm -rf "${THORG_ROOT:?}/.out/test_run_markers"
}
```

### 2.7 LOW: Testing Strategy Incomplete (LOW)

**Issue**: The testing strategy (Section "Testing Strategy") doesn't include testing the `singleJvmTest` task, which is affected by Step 3.

**Recommendation**:
Add to testing strategy:

```bash
# Test singleJvmTest task (after Step 3)
./gradlew singleJvmTest -PtestClass="com.asgard.core.testTools.TestRanMarkerAdderTest"
# Verify marker file was created
ls -la .out/test_run_markers/
```

---

## 3. Additional Concerns

### 3.1 Build-Logic Visibility (from Plan's "Potential Challenges")

The plan mentions: "The `CommonBuildConfig` class from `build-logic` needs to be accessible from the root `thorgKotlinMP.build.gradle.kts`."

**Analysis**: This is actually **correct**. The `build-logic` directory is a convention plugin composite build, and classes defined there ARE accessible to projects that apply those plugins. However, for the root build file usage in Step 4, we need to verify this works.

**Recommendation**:
- In Step 4, verify that `CommonBuildConfig` is directly accessible or if it needs a qualified import
- If not accessible, consider adding the function to a shared location that both build-logic and root build can access

### 3.2 Duplication of Path Logic

The plan correctly centralizes the path computation in `CommonBuildConfig.testRunMarkersPath()`. However, the shell scripts now hardcode `${THORG_ROOT}/.out/test_run_markers` directly.

**Analysis**: This is acceptable because:
1. Shell scripts can't easily import Gradle/Kotlin code
2. The path is simple and unlikely to change
3. Having a grep-able string literal in shell scripts is actually beneficial for searching

**Recommendation**: None required, but consider adding a comment in `CommonBuildConfig.kt` noting that shell scripts also use this path structure.

---

## 4. Implementation Order Review

The proposed order (Steps 1-6) is **mostly correct** but needs one adjustment:

**Issue**: Steps 2 and 3 can be done in parallel, but Step 4 depends on Step 1 being complete.

**Recommendation**:
Keep the current order but clarify that Steps 2-3 are independent and could be done in parallel:

```
1. Step 1: Add testRunMarkersPath() to CommonBuildConfig.kt
2. Steps 2-3: Update test configurations (can be done in parallel)
   - Step 2: buildlogic.kotlin-multiplatform.gradle.kts
   - Step 3: SingleJvmTestTask.kt
3. Step 4: Update thorgKotlinMP.build.gradle.kts
4. Step 5: Update shell scripts
5. Step 6: Remove env var definition
```

---

## 5. Recommendations Summary

### Must Fix Before Implementation (HIGH Priority)

1. **Add explicit THORG_ROOT reading in build-logic files** (Section 2.1)
   - Add `val THORG_ROOT = System.getenv("THORG_ROOT")` in both Step 2 and Step 3 files

2. **Standardize error exception types** (Section 2.2)
   - Use `GradleException` consistently, not `RuntimeException`

3. **Verify environment() configuration in both test paths** (Section 2.3)
   - Ensure both `testRuns["test"]` and `singleJvmTest` set the environment variable

### Should Fix (MEDIUM Priority)

4. **Enhance testRunMarkersPath() function** (Section 2.4)
   - Add input validation and better documentation

5. **Clarify imports in SingleJvmTestTask.kt** (Section 2.5)
   - Document how `CommonBuildConfig` is accessed

### Nice to Have (LOW Priority)

6. **Add explanatory comments to shell scripts** (Section 2.6)
7. **Expand testing strategy** (Section 2.7)

---

## 6. Revised Implementation Checklist

Before implementation, ensure:

- [ ] Step 2 explicitly declares `val THORG_ROOT` in buildlogic.kotlin-multiplatform.gradle.kts
- [ ] Step 3 explicitly declares `val thorgRoot` in configureSingleJvmTestTask()
- [ ] Both Step 2 and Step 3 use `GradleException` for error handling
- [ ] `environment()` configuration is present in BOTH test execution paths
- [ ] `testRunMarkersPath()` function includes input validation
- [ ] Test plan includes `singleJvmTest` verification
- [ ] Verify `CommonBuildConfig` is accessible from root build file in Step 4

---

## 7. Final Verdict

**VERDICT: REQUEST_REVISIONS**

The plan demonstrates good architectural understanding and a sound overall approach. However, the critical issues around THORG_ROOT access in build-logic files and the missing environment configuration details must be addressed before implementation can proceed safely.

**Recommendation**: Update the plan to address the HIGH priority issues (2.1, 2.2, 2.3), then proceed with implementation.

---

## 8. Positive Notes

- The plan shows excellent understanding of the codebase structure
- The DRY principle is well-applied with centralized path definition
- Testing strategy is thoughtful and includes incremental verification
- Implementation order ensures tests keep working throughout the refactoring
- Documentation is clear and includes helpful code examples
- The approach of having Gradle set environment variables for test JVMs is architecturally sound

With the recommended revisions, this refactoring should be successful and improve code maintainability.
