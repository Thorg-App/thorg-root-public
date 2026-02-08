# Plan Review: Integration Tests for `listTrackedFiles()`

## Executive Summary

The plan is **well-structured and comprehensive**, covering all 6 required test scenarios with appropriate JGit patterns for programmatic repo creation. The phased approach is sensible. However, there is one **MAJOR concern** regarding the test class structure deviation from existing patterns, and several **MINOR suggestions** for improvement.

**Recommendation**: APPROVED WITH MINOR REVISIONS

---

## Critical Issues (BLOCKERS)

None.

---

## Major Concerns

### 1. Inconsistent Base Class Usage
- **Concern**: The existing `LocalRepoSingleSubmoduleJVMIntegTest.kt` and `LocalRepoMultiSubmodulesJVMTest.kt` extend `DescribeSpec` directly, not `AsgardDescribeSpec`. The plan proposes using `AsgardDescribeSpec`.
- **Why**: Inconsistency within the same package (`internal/localrepo/submodule/` vs `internal/localrepo/`) could confuse future maintainers.
- **Suggestion**: Either:
  1. Use `AsgardDescribeSpec` as planned (justified by better error reporting and structured logging) and document the choice, OR
  2. Use plain `DescribeSpec` to match existing submodule tests.

  Given `AsgardDescribeSpec` provides superior test infrastructure, **recommending option 1** but explicitly note this is a deliberate upgrade over existing patterns.

### 2. Recursive Submodule Initialization Gap
- **Concern**: The plan acknowledges JGit lacks built-in recursive submodule update (Phase 3.4) but the `initializeSubmodules()` helper code shows a comment "May need to iterate through submodules manually" without a concrete solution.
- **Why**: Scenario 5 (nested submodules) will fail without proper recursive initialization.
- **Suggestion**: The helper must iterate through submodule directories and call init/update recursively. Provide concrete implementation:
  ```kotlin
  private fun initializeSubmodulesRecursively(repoDir: Directory) {
    Git.open(repoDir.toFile().toJavaFile()).use { git ->
      git.submoduleInit().call()
      val submodulePaths = git.submoduleUpdate().call()

      // Recurse into each initialized submodule
      submodulePaths.forEach { submodulePath ->
        val submoduleDir = repoDir.resolveDirectory(submodulePath)
        initializeSubmodulesRecursively(submoduleDir)
      }
    }
  }
  ```

---

## Simplification Opportunities (PARETO)

### 1. Combine Scenarios 3 and 4 Setup
- **Current approach**: Phases 3.3 describes creating the same repos twice (once for flag=true, once for flag=false).
- **Simpler alternative**: Create repos once in a shared `describe` block, then have two `it` blocks for the different flag values.
- **Value**: Reduces test setup duplication, faster test execution, clearer structure.

The plan's "Test Class Code Structure" section (Section 7) actually shows this pattern correctly:
```kotlin
describe("GIVEN parent repo with single initialized submodule") { ... }
```
This is good - just ensure the implementation follows this, not the separate phase descriptions.

### 2. Helper Functions Could Be More DRY
- **Current approach**: Two separate helpers `createRepoWithTrackedFiles()` and `addSubmoduleToRepo()`.
- **Consider**: A single builder-style helper could reduce test code:
  ```kotlin
  TestRepoBuilder("parent")
    .withFile("parent.txt")
    .withSubmodule("submodule-b", childDir)
    .build() // returns Directory
  ```
- **Verdict**: This is a nice-to-have, not required. The current approach is acceptable for 6 test scenarios.

---

## Minor Suggestions

### 1. Test File Location
- **Plan proposes**: `asgardGit/src/jvmTest/kotlin/com/asgard/git/internal/localrepo/ListTrackedFilesJVMIntegTest.kt`
- **Suggestion**: Consider placing in `internal/localrepo/submodule/` directory to group with related submodule integration tests, OR create a new subdirectory `internal/localrepo/trackedfiles/` for clear organization.
- **Impact**: Low - current location is acceptable.

### 2. Missing Windows Path Consideration
- **Plan mentions**: "Assert paths are absolute (start with `/` on Unix or drive letter on Windows)"
- **Suggestion**: Use `FilePath.isAbsolute` property if available, rather than string prefix checking. The code snippet shows:
  ```kotlin
  paths.all { it.isAbsolute } shouldBe true
  ```
  This is correct - ensure implementation uses this approach.

### 3. Error Message Assertion
- **Plan (Scenario 6)**: "Assert exception message contains relevant context"
- **Suggestion**: Be specific about what to assert. Based on implementation research, the message should contain something like "Expected submodule paths did not match actual". Include this expected substring in the plan.

### 4. Add @OptIn Annotation Reminder
- **Plan shows**: `@OptIn(ExperimentalKotest::class)` in code structure
- **Suggestion**: Good - ensure this is not forgotten in implementation.

---

## Strengths

1. **Comprehensive Coverage**: All 6 test scenarios from the task spec are addressed with clear GIVEN/WHEN/THEN structure.

2. **Correct JGit Patterns**: The `submoduleAdd().setPath().setURI()` pattern is correct for programmatic submodule creation with `file://` URIs.

3. **Proper Test Isolation**: Each scenario creates fresh repos via `testPathMaker().getBrandNewFolderInTmpDir()`.

4. **Good Phase Decomposition**: Breaking implementation into 5 phases allows incremental verification.

5. **Research Depth**: The private notes show thorough investigation of existing patterns and the implementation under test (`LocalRepoJGitSync.listTrackedFiles()`).

6. **Correct Guard Pattern**: Using `isIntegTestEnabled()` to guard integration tests matches codebase conventions.

7. **Acceptance Criteria**: Clear checklist for completion.

---

## Questions for PLANNER

1. **Q**: For Scenario 6 (uninitialized submodule), the plan says to NOT call `submoduleInit()` or `submoduleUpdate()`. However, `submoduleAdd()` typically clones and initializes the submodule in one step. How will you create an "added but not initialized" state?

   **Possible answer**: After `submoduleAdd()`, delete the submodule working directory contents but leave `.gitmodules` intact, then re-open the repo. This simulates a freshly cloned parent where submodules were not initialized.

2. **Q**: Will the tests clean up temporary directories after completion, or rely on OS temp cleanup?

   **Note**: The private notes say "auto-cleaned by OS" but verify `testPathMaker()` behavior.

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions Before Implementation

1. **MAJOR**: Provide concrete recursive submodule initialization implementation for Phase 3.4.
2. **MINOR**: Clarify the setup for Scenario 6 (uninitialized submodule state creation).
3. **MINOR**: Document the deliberate choice to use `AsgardDescribeSpec` over plain `DescribeSpec`.

These are minor enough that the implementer can address them during implementation without requiring a plan revision cycle.
