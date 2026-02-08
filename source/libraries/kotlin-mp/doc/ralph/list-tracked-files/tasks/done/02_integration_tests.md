# Phase 02: Integration Tests

## Objective
Create comprehensive integration tests for `listTrackedFiles()` that programmatically create git repositories with various configurations to verify all behaviors.

## Prerequisites
- Phase 01 complete (core implementation exists)

## Scope
### In Scope
- Integration test class for `listTrackedFiles()`
- Programmatic test repo creation using JGit directly (not asgardGit decorators in setup)
- Test scenarios: basic, submodules, nested submodules, empty repo, uninitialized submodule
- Proper test isolation (each test gets fresh repos)

### Out of Scope
- Unit tests for internal helpers (if any)
- Performance benchmarks

## Implementation Guidance

### Test Class Structure
Create: `asgardGit/src/jvmTest/kotlin/com/asgard/git/internal/localrepo/ListTrackedFilesJVMIntegTest.kt`

Follow existing patterns from:
- `LocalRepoSingleSubmoduleJVMIntegTest.kt`
- `LocalRepoMultiSubmodulesJVMTest.kt`

### Test Repo Creation Pattern
Use JGit directly for test setup (simpler, avoids testing the test):
```kotlin
// Create repo
val repoDir = TestPathMaker.getBrandNewFolderInTmpDir("test-repo")
Git.init().setDirectory(repoDir.toFile()).call().use { git ->
    // Create and track a file
    File(repoDir.toFile(), "test.txt").writeText("content")
    git.add().addFilepattern("test.txt").call()
    git.commit().setMessage("Initial commit").call()
}
```

### Submodule Setup Pattern
```kotlin
// Add submodule to parent repo
parentGit.submoduleAdd()
    .setPath("submodule-path")
    .setURI(childRepoDir.toUri().toString())
    .call()
parentGit.commit().setMessage("Add submodule").call()
```

### Test Scenarios

1. **Basic: Single repo, no submodules**
   - GIVEN repo with files `a.txt`, `dir/b.txt`
   - WHEN `listTrackedFiles(false)`
   - THEN returns both paths

2. **Basic: Empty repo**
   - GIVEN repo with no commits
   - WHEN `listTrackedFiles(false)`
   - THEN returns empty list

3. **Submodule: Direct submodule**
   - GIVEN repoA with `a.txt` and submodule repoB with `b.txt`
   - WHEN `listTrackedFiles(true)`
   - THEN returns `[a.txt, subB/b.txt]`

4. **Submodule: Flag false ignores submodule files**
   - GIVEN same setup as above
   - WHEN `listTrackedFiles(false)`
   - THEN returns only `[a.txt]`

5. **Submodule: Nested submodules**
   - GIVEN repoA → submodule repoB → submodule repoC
   - WHEN `listTrackedFiles(true)` on repoA
   - THEN includes files from all three with correct prefixes

6. **Error: Uninitialized submodule**
   - GIVEN repo with submodule added but not initialized
   - WHEN `listTrackedFiles(true)`
   - THEN throws `AsgardGitException`

### Test Structure
Use Kotest DescribeSpec with GIVEN/WHEN/THEN pattern:
```kotlin
@OptIn(ExperimentalKotest::class)
class ListTrackedFilesJVMIntegTest : AsgardDescribeSpec({
    describe("listTrackedFiles").config(enabledIf = { isIntegTestEnabled() }) {
        describe("GIVEN repo with tracked files") {
            it("WHEN listTrackedFiles(false) THEN returns all tracked file paths") {
                // test
            }
        }
    }
})
```

### Cleanup
- Use `afterEach` or `afterSpec` to clean up test directories
- Or use temp directories that auto-cleanup

## Acceptance Criteria
- [x] All 6 test scenarios implemented and passing
- [x] Tests create repos programmatically (no external test repo dependencies)
- [x] Tests are guarded with `isIntegTestEnabled()`
- [x] Each test is isolated (fresh repos per test)
- [x] Tests pass: `./gradlew singleJvmTestAuto -PtestClass="com.asgard.git.internal.localrepo.ListTrackedFilesJVMIntegTest"`
- [x] Full test suite passes: `./gradlew asgardGit:jvmTest`

## Notes
- Can use JGit directly in test setup - no need to go through asgardGit factory for creating test fixtures
- The actual `listTrackedFiles()` call should use the asgardGit `LocalRepo` interface (via factory) to test the full decorator stack
- Look at `TestPathMaker` for temporary directory creation patterns
- Test class name should end with `IntegTest` to follow existing conventions
