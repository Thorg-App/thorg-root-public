# Private Review Notes: ListTrackedFiles Integration Tests Plan

## Review Process Notes

### Files Examined
1. `PLANNER__PUBLIC.md` - Main plan document
2. `PLANNER__PRIVATE.md` - Implementation research notes
3. `02_integration_tests.md` - Original task specification
4. `LocalRepoSingleSubmoduleJVMIntegTest.kt` - Existing submodule test pattern (uses external repos)
5. `LocalRepoMultiSubmodulesJVMTest.kt` - Complex submodule test (uses external repos)
6. `LocalRepoJGitSync.listTrackedFiles()` - Implementation under test

### Key Observations

#### The Existing Tests Use External Repos
Both existing submodule tests (`LocalRepoSingleSubmoduleJVMIntegTest`, `LocalRepoMultiSubmodulesJVMTest`) clone from `github.com:thorg-dev-test-access/test-data-submodules-*.git`. This is NOT the pattern to follow per the task spec which explicitly requires programmatic repo creation.

The plan correctly identifies JGit patterns for programmatic creation, which is good.

#### Implementation Analysis
The `listTrackedFiles()` implementation in `LocalRepoJGitSync.kt`:
```kotlin
override suspend fun listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath> {
    // ... logging ...
    val dirCache = git.repository.readDirCache()
    for (i in 0 until dirCache.entryCount) {
      val entry = dirCache.getEntry(i)
      if (entry.fileMode != FileMode.GITLINK) {
        result.add(FilePathFactory.addToPath(repoPath, entry.pathString))
      }
    }
    if (withSubmoduleFiles) {
      val initializedSubmodules = submodules()  // <-- throws if not initialized
      for (submoduleRepo in initializedSubmodules) {
        val submoduleFiles = submoduleRepo.listTrackedFiles(withSubmoduleFiles = true)
        result.addAll(submoduleFiles)
      }
    }
    return result
}
```

Key insight: The error case (Scenario 6) is triggered by `submodules()` which calls `verifyActualSubmodulesMatchExpectedPaths()`. This throws `AsgardGitException` when the expected submodule paths (from `.gitmodules`) don't match the actual initialized submodules.

#### JGit submoduleAdd Behavior
I need to verify how `git.submoduleAdd()` works. Looking at JGit docs:
- `SubmoduleAddCommand` adds a submodule AND clones it
- The resulting working tree IS initialized

This means to test "uninitialized submodule", we need a different approach:
1. Clone a repo that has submodules defined but not initialized, OR
2. Manually create `.gitmodules` entry without calling submoduleAdd(), OR
3. Delete the submodule working directory after submoduleAdd()

The plan's Scenario 6 says "Add child as submodule BUT do NOT initialize/update it" - this won't work with `submoduleAdd()` alone since it auto-initializes.

**This is a gap in the plan** - needs clarification on how to create uninitialized state.

#### Base Class Choice
The plan uses `AsgardDescribeSpec`. Looking at the existing tests:
- `LocalRepoSingleSubmoduleJVMIntegTest` extends `DescribeSpec`
- `LocalRepoMultiSubmodulesJVMTest` extends `DescribeSpec`

But `AsgardDescribeSpec` provides:
- `outFactory` property for structured logging
- Better test lifecycle management
- Integration with project's test infrastructure

The task spec (`02_integration_tests.md`) explicitly says:
> Test class should extend `AsgardDescribeSpec`

So the plan is following the spec, but deviating from existing test patterns. This is acceptable but should be noted.

### PARETO Analysis

Is the plan over-engineered?
- 5 phases for 6 test scenarios is reasonable
- Helper functions are appropriate abstraction level
- No unnecessary complexity detected

Could we do 80% with less?
- Could skip Scenario 5 (nested submodules) and Scenario 6 (error case) for MVP
- But the spec explicitly requires all 6 scenarios
- Plan is appropriately scoped

### Risk Assessment

1. **JGit recursive submodule initialization** - MEDIUM risk. JGit doesn't have native recursive support. The plan acknowledges this but doesn't provide concrete solution.

2. **Uninitialized submodule state creation** - MEDIUM risk. The plan assumes submoduleAdd() followed by no init will work, but submoduleAdd() auto-initializes.

3. **Cross-platform file URIs** - LOW risk. Using `.toURI().toString()` is correct.

4. **Test isolation** - LOW risk. Using `testPathMaker().getBrandNewFolderInTmpDir()` ensures unique directories.

### Decision Log

| Decision | Rationale |
|----------|-----------|
| Approve with revisions | Core approach is sound, two gaps need addressing |
| Don't block | Gaps can be resolved during implementation |
| Recommend recursive init code | Prevents implementer from getting stuck on Phase 3.4 |

### Time Estimate Validation

Planner estimates ~2.5 hours. This seems reasonable for someone familiar with JGit. Could be 3-4 hours if hitting JGit quirks with submodules.

### Follow-up Items for Implementation Phase

1. Verify `submoduleAdd()` behavior - does it auto-initialize?
2. Test recursive init approach before implementing all nested submodule tests
3. Consider adding a `@Disabled` test if uninitialized state proves hard to create programmatically
