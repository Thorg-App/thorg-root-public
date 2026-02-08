# Private Implementation Notes: ListTrackedFiles Integration Tests

## Research Summary

### Key Files Examined

1. **Existing submodule tests**:
   - `LocalRepoSingleSubmoduleJVMIntegTest.kt` - Uses external repos via cloning
   - `LocalRepoMultiSubmodulesJVMTest.kt` - More complex, also uses external repos
   - These are NOT the pattern to follow since we need programmatic setup

2. **Better pattern to follow**:
   - `LocalRepoStatusJVMTest.kt` - Creates repos programmatically with `initializeRepo()`
   - Simple and clean structure

3. **Implementation under test**:
   - `LocalRepoJGitSync.listTrackedFiles()` (lines 808-845)
   - Reads from `git.repository.readDirCache()`
   - Skips `FileMode.GITLINK` entries (submodule references)
   - Calls `submodules()` recursively when `withSubmoduleFiles=true`

4. **Error case validation**:
   - `verifyActualSubmodulesMatchExpectedPaths()` throws when submodules don't match
   - This is what causes `AsgardGitException` for uninitialized submodules

### JGit API Notes

**Creating submodules programmatically**:
```kotlin
git.submoduleAdd()
  .setURI(childRepoDir.toUri().toString())  // file:// URI for local
  .setPath("submodule-path")  // relative path in parent
  .call()
```

**Initializing submodules**:
```kotlin
git.submoduleInit().call()
git.submoduleUpdate().call()
```

**Note on recursive initialization**: JGit doesn't have built-in recursive submodule update. For nested submodules, we need to:
1. Initialize parent's submodules
2. Open each submodule as a Git repo
3. Initialize that submodule's submodules
4. Repeat recursively

### Imports to Use

```kotlin
import com.asgard.core.file.Directory
import com.asgard.core.file.toJavaFile
import com.asgard.git.LocalRepo
import com.asgard.git.exception.AsgardGitException
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.asgard.testTools.testPathMaker
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.eclipse.jgit.api.Git
import java.io.File
```

### Potential Pitfalls

1. **File path normalization**: The implementation uses `absoluteNormalizedPathStr`. Tests should verify paths are absolute without assuming exact format.

2. **Platform differences**: Use `toJavaFile()` conversion for JGit, which expects `java.io.File`.

3. **Submodule URI format**: Use `.toURI().toString()` for cross-platform file URIs.

4. **Test isolation**: Each `describe` block should create its own repos. Don't share mutable state between `it` blocks.

5. **Cleanup**: Temp directories from `testPathMaker()` are under system temp and get auto-cleaned. No explicit cleanup needed.

### Code Pattern Details

**Why use `DescribeSpec` not `AsgardDescribeSpec` for simpler tests?**
Looking at `LocalRepoStatusJVMTest`, it uses plain `DescribeSpec`. However, the task spec says to use `AsgardDescribeSpec` which provides:
- `outFactory` for structured logging
- Test lifecycle management
- Better error reporting

Decision: Use `AsgardDescribeSpec` as specified, even though simpler tests might not need all features.

**Test structure decision**:
- Each scenario in its own `describe` block for isolation
- Setup repos within the `describe` block
- Use `it` blocks for individual assertions
- This matches the GIVEN/WHEN/THEN pattern well

### Helper Function Design

**Option A**: Suspend functions (consistent with LocalRepo API)
```kotlin
private suspend fun createRepoWithTrackedFiles(...): Directory
```

**Option B**: Regular functions (JGit is synchronous)
```kotlin
private fun createRepoWithTrackedFiles(...): Directory
```

Decision: Use regular functions for JGit setup code (it's synchronous), but tests will be in `suspend` context due to `LocalRepo` methods being suspending.

### Scenario Details

**Scenario 6 (uninitialized submodule) - tricky part**:
- The implementation calls `submodules()` which calls `verifyActualSubmodulesMatchExpectedPaths()`
- This compares `git.repository.getSubmodulePaths()` (from .gitmodules) with actual initialized submodules
- When NOT initialized: expected paths exist but actual submodule list is empty
- This throws with "Expected submodule paths did not match actual submodule paths"

To set up this scenario:
1. Create child repo
2. Create parent repo  
3. `git.submoduleAdd()` - this creates .gitmodules entry
4. Commit the submodule addition
5. Do NOT call `git.submoduleInit()` or `git.submoduleUpdate()`
6. Open via `localRepoTestFactory().openLocalRepo()` and call `listTrackedFiles(true)`
7. Should throw `AsgardGitException`

### Verification Commands

```bash
# Run just this test class
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.asgard.git.internal.localrepo.ListTrackedFilesJVMIntegTest"

# Run all asgardGit tests
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew asgardGit:jvmTest

# Compile only (faster iteration)
./gradlew "asgardGit:compileKotlinJvm" "asgardGit:compileTestKotlinJvm"
```

### Questions Resolved During Research

1. **Q**: Does `localRepoTestFactory().openLocalRepo()` handle submodules correctly for freshly created repos?
   **A**: Yes, it creates a decorated `LocalRepo` which handles submodules via the standard JGit path.

2. **Q**: What's the expected behavior when DirCache is empty (no commits)?
   **A**: `readDirCache()` returns empty, so `listTrackedFiles` returns empty list.

3. **Q**: Are gitlink entries in DirCache for uninitialized submodules?
   **A**: Yes, `.gitmodules` defines the submodule and gitlink entry exists, but the working directory is empty. The implementation skips gitlinks in the index scan but then fails on `submodules()` validation.

### Estimated Implementation Time

- Phase 3.1 (setup + helpers): ~30 min
- Phase 3.2 (basic tests): ~20 min  
- Phase 3.3 (submodule tests): ~30 min
- Phase 3.4 (nested tests): ~30 min
- Phase 3.5 (error test): ~15 min
- Debugging/iteration: ~30 min

Total: ~2.5 hours for careful implementation
