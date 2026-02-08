# Implementation Notes (Private)

## Session State

- **Phase 02 Complete**: Integration tests implemented and passing
- **Branch**: `list-tracked-files__02_integration_tests.md_1770215471222`
- **Test File**: `asgardGit/src/jvmTest/kotlin/com/asgard/git/internal/localrepo/ListTrackedFilesJVMIntegTest.kt`

## Technical Details Discovered During Implementation

### 1. JGit submoduleAdd() Behavior

`git.submoduleAdd()` performs clone AND initialization in one step. To simulate an "uninitialized" submodule state:
- Option A: Delete submodule working directory contents after add (complex)
- Option B (used): Simply open the repo without calling `initAndUpdateSubmodulesRecursively()` - the LocalRepo's internal submodules list remains empty

### 2. Transport Config Callback Issue

`LocalRepoJGitSync.initAndUpdateSubmodulesRecursively()` uses `SshTransportConfigCallback` which expects SSH URIs. When submodules point to local `file://` URIs, it throws:
```
ClassCastException at SshTransportConfigCallback.kt:35
```

This means nested submodules with local repos cannot be tested without modifying the transport callback logic.

### 3. Exception Wrapping Chain

Exception flow for verify failures:
1. `verify()` throws `AsgardVerifyException`
2. `LocalRepoJGitSync.listTrackedFiles()` propagates it
3. `LocalRepoWrapExceptionDecorator` wraps it with "Failed to list tracked files"
4. Test must check full exception chain for expected message

### 4. .gitmodules Tracking

JGit's `submoduleAdd()`:
1. Creates the `.gitmodules` file
2. Adds it to the index
3. Clones the submodule content
4. Commits requires explicit call after

This means any repo with submodules will have `.gitmodules` in tracked files.

## Test Patterns Established

### Helper Functions

```kotlin
// Create repo with files
private fun createRepoWithTrackedFiles(prefix: String, files: List<String>): Directory

// Create empty repo
private fun createEmptyRepo(prefix: String): Directory

// Add submodule to existing repo
private fun addSubmoduleToRepo(parentDir: Directory, childDir: Directory, submodulePath: String)
```

### Test Structure

```kotlin
describe("GIVEN ...") {
  // Setup code at describe level (runs once)
  val localRepo = localRepoFactory.openLocalRepo(repoDir)

  describe("WHEN ...") {
    // Action at describe level (runs once)
    val result = localRepo.listTrackedFiles(...)

    it("THEN ...") {
      // Single assertion per it block
    }
  }
}
```

## Known Limitations

1. Nested submodules (3+ levels) cannot be tested with local file:// repos due to transport callback issue
2. Tests rely on tmp directory cleanup by OS (no explicit cleanup)
3. SSH-based submodule tests require actual SSH keys (tested elsewhere in LocalRepoJVMTest)

## Files Referenced

- Implementation: `asgardGit/src/jvmMain/kotlin/com/asgard/git/internal/LocalRepoJGitSync.kt`
- Test factory: `asgardGit/src/jvmTest/kotlin/com/asgard/git/internal/localrepo/LocalRepoTestFactory.kt`
- Path maker: `asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/TestPathMakerV2.kt`
- Base spec: `asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/AsgardDescribeSpec.kt`
- Existing patterns: `asgardGit/src/jvmTest/kotlin/com/asgard/git/internal/localrepo/submodule/LocalRepoSingleSubmoduleJVMIntegTest.kt`
