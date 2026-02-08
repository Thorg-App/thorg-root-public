# DRY Analysis: Integration Tests for `listTrackedFiles()`

## Summary

One DRY violation was found and fixed.

---

## 1. DRY Violations Found

### Violation 1: Duplicate Factory Creation (Line 244)

**File:** `asgardGit/src/jvmTest/kotlin/com/asgard/git/internal/localrepo/ListTrackedFilesJVMIntegTest.kt`

**Description:** The test file creates a `LocalRepoFactory` at line 32 for use across all test scenarios:

```kotlin
val localRepoFactory = localRepoTestFactory()  // Line 32
```

However, Scenario 6 (uninitialized submodule error test) created a second factory instance instead of reusing the existing one:

```kotlin
// Line 244 (BEFORE fix)
val localRepo = localRepoTestFactory().openLocalRepo(parentRepoDir)
```

**Why this is knowledge duplication:**
- The knowledge of "how to create a LocalRepoFactory for tests" exists in two places
- If the factory creation ever changes (e.g., new parameters needed), both locations would need independent updates
- This is the kind of inconsistency that leads to maintenance burden over time

---

## 2. Fixes Applied

### Fix 1: Reuse Existing Factory

Changed line 244 from:
```kotlin
val localRepo = localRepoTestFactory().openLocalRepo(parentRepoDir)
```

To:
```kotlin
val localRepo = localRepoFactory.openLocalRepo(parentRepoDir)
```

This ensures all test scenarios use the same factory instance declared at the top of the `describe` block.

---

## 3. Verification Results

### Compilation
```
./gradlew asgardGit:compileKotlinJvm asgardGit:compileTestKotlinJvm
Exit code: 0 (SUCCESS)
```

### Tests
```
./gradlew singleJvmTestAuto -PtestClass="com.asgard.git.internal.localrepo.ListTrackedFilesJVMIntegTest"
Exit code: 0 (SUCCESS)
BUILD SUCCESSFUL in 2s
```

All 18 test cases continue to pass after the fix.

---

## Additional Analysis

No other DRY violations were found in the test file. The helper functions (`createRepoWithTrackedFiles`, `createEmptyRepo`, `addSubmoduleToRepo`) are well-designed and properly reused across scenarios.
