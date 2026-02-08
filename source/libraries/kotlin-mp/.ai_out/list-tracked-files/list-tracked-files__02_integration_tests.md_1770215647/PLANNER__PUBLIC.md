# Implementation Plan: Integration Tests for `listTrackedFiles()`

## 1. Problem Understanding

### Goal
Create comprehensive integration tests for `listTrackedFiles()` that verify the method correctly returns tracked files from git repositories with various configurations including submodules.

### Key Requirements
- Tests MUST create git repos programmatically using JGit (not external repos)
- Tests MUST be guarded with `isIntegTestEnabled()`
- Follow GIVEN/WHEN/THEN pattern with Kotest DescribeSpec
- Test class should extend `AsgardDescribeSpec`
- Cover 6 test scenarios: basic files, empty repo, submodules (with/without flag), nested submodules, uninitialized submodule error

### Assumptions
- JGit APIs are available for programmatic repo creation in tests
- The `localRepoTestFactory()` can be used to get `LocalRepo` instances from initialized directories
- Tests will run with `ASGARD_RUN_INTEG_TESTS=true` environment variable

---

## 2. High-Level Architecture

### Test Class Structure

```
ListTrackedFilesJVMIntegTest : AsgardDescribeSpec
    |
    +-- describe("listTrackedFiles") [guarded with isIntegTestEnabled()]
    |       |
    |       +-- describe("GIVEN repo with tracked files and no submodules")
    |       |       +-- it tests basic file listing
    |       |
    |       +-- describe("GIVEN empty repo with no commits")
    |       |       +-- it tests empty result
    |       |
    |       +-- describe("GIVEN parent repo with single submodule")
    |       |       +-- it tests withSubmoduleFiles=true
    |       |       +-- it tests withSubmoduleFiles=false
    |       |
    |       +-- describe("GIVEN parent repo with nested submodules")
    |       |       +-- it tests recursive file listing
    |       |
    |       +-- describe("GIVEN repo with uninitialized submodule")
    |               +-- it tests exception thrown
    |
    +-- Helper functions for test repo setup
```

### Key Interfaces

- **Input**: `LocalRepo.listTrackedFiles(withSubmoduleFiles: Boolean)`
- **Output**: `List<FilePath>` containing absolute paths to all tracked files
- **Error case**: Throws `AsgardGitException` when submodule is not initialized

---

## 3. Implementation Phases

### Phase 3.1: Create Test File with Helper Functions

**Goal**: Set up the test class structure with reusable helper functions for creating test repositories.

**File to Create**: `asgardGit/src/jvmTest/kotlin/com/asgard/git/internal/localrepo/ListTrackedFilesJVMIntegTest.kt`

**Key Steps**:

1. Create file with package declaration and imports
2. Create helper function `createRepoWithFiles()` that:
   - Creates a new directory via `testPathMaker().getBrandNewFolderInTmpDir()`
   - Uses JGit `Git.init()` to initialize the repo
   - Creates specified files and commits them
   - Returns the Directory for later use with `localRepoTestFactory().openLocalRepo()`

3. Create helper function `addSubmoduleToRepo()` that:
   - Uses JGit `git.submoduleAdd().setPath().setURI().call()` to add submodule
   - Commits the submodule addition
   - Note: Uses `file://` URI for local submodule repos

4. Create the test class extending `AsgardDescribeSpec`

**Dependencies**: None (first phase)

**Verification**: File compiles without errors

---

### Phase 3.2: Implement Basic Test Cases (Scenarios 1-2)

**Goal**: Implement tests for basic file listing and empty repo scenarios.

**Components Affected**: `ListTrackedFilesJVMIntegTest.kt`

**Key Steps**:

1. **Scenario 1: Basic file listing**
   - GIVEN: Create repo with `a.txt` and `dir/b.txt`, commit them
   - Open repo using `localRepoTestFactory().openLocalRepo()`
   - WHEN: Call `localRepo.listTrackedFiles(withSubmoduleFiles = false)`
   - THEN: Assert result contains exactly 2 paths
   - THEN: Assert paths end with `a.txt` and `dir/b.txt`
   - THEN: Assert paths are absolute (start with `/` on Unix or drive letter on Windows)

2. **Scenario 2: Empty repo**
   - GIVEN: Initialize repo but make NO commits
   - WHEN: Call `listTrackedFiles(false)`
   - THEN: Assert result is empty list

**Dependencies**: Phase 3.1 complete

**Verification**: 
```bash
./gradlew singleJvmTestAuto -PtestClass="com.asgard.git.internal.localrepo.ListTrackedFilesJVMIntegTest"
```

---

### Phase 3.3: Implement Submodule Test Cases (Scenarios 3-4)

**Goal**: Test submodule handling with the `withSubmoduleFiles` flag.

**Components Affected**: `ListTrackedFilesJVMIntegTest.kt`

**Key Steps**:

1. **Setup for scenarios 3-4**:
   - Create child repo (repoB) with `child.txt`, commit
   - Create parent repo (repoA) with `parent.txt`, commit
   - Add repoB as submodule at path `submodule-b` using `file://` URI
   - Run `git.submoduleInit().call()` and `git.submoduleUpdate().call()` in parent

2. **Scenario 3: withSubmoduleFiles=true**
   - WHEN: Call `listTrackedFiles(withSubmoduleFiles = true)` on parent
   - THEN: Assert result contains paths for both `parent.txt` AND `submodule-b/child.txt`

3. **Scenario 4: withSubmoduleFiles=false**
   - WHEN: Call `listTrackedFiles(withSubmoduleFiles = false)` on parent
   - THEN: Assert result contains ONLY `parent.txt`
   - THEN: Assert result does NOT contain any path with `submodule-b`

**Dependencies**: Phase 3.2 complete

**Verification**: Run test class, scenarios 3-4 pass

---

### Phase 3.4: Implement Nested Submodule Test (Scenario 5)

**Goal**: Test recursive submodule file listing.

**Components Affected**: `ListTrackedFilesJVMIntegTest.kt`

**Key Steps**:

1. **Setup**:
   - Create repoC (grandchild) with `grandchild.txt`, commit
   - Create repoB (child) with `child.txt`, commit
   - Add repoC as submodule to repoB at path `nested-c`
   - Initialize and update submodules in repoB
   - Create repoA (parent) with `parent.txt`, commit
   - Add repoB as submodule to repoA at path `submodule-b`
   - Initialize and update submodules recursively in repoA

2. **Scenario 5: Nested submodules**
   - WHEN: Call `listTrackedFiles(withSubmoduleFiles = true)` on repoA
   - THEN: Assert result contains:
     - Path ending with `parent.txt`
     - Path ending with `submodule-b/child.txt`
     - Path ending with `submodule-b/nested-c/grandchild.txt`

**Dependencies**: Phase 3.3 complete

**Verification**: Run test class, scenario 5 passes

---

### Phase 3.5: Implement Error Case Test (Scenario 6)

**Goal**: Test that uninitialized submodules throw appropriate exception.

**Components Affected**: `ListTrackedFilesJVMIntegTest.kt`

**Key Steps**:

1. **Scenario 6: Uninitialized submodule**
   - GIVEN: Create child repo with files
   - GIVEN: Create parent repo with files
   - GIVEN: Add child as submodule BUT do NOT initialize/update it
   - WHEN: Call `listTrackedFiles(withSubmoduleFiles = true)`
   - THEN: Assert `AsgardGitException` is thrown
   - THEN: Assert exception message contains relevant context (e.g., submodule path mismatch)

**Dependencies**: Phase 3.4 complete

**Verification**: Run test class, all 6 scenarios pass

---

## 4. Technical Considerations

### Test Setup Pattern (JGit Direct)

```kotlin
// Create and commit files to a new repo
private fun createRepoWithTrackedFiles(
  prefix: String,
  files: List<String>
): Directory {
  val repoDir = testPathMaker().getBrandNewFolderInTmpDir(prefix, mkdirs = true)
  
  Git.init().setDirectory(repoDir.toFile().toJavaFile()).call().use { git ->
    files.forEach { relativePath ->
      val file = File(repoDir.toFile().toJavaFile(), relativePath)
      file.parentFile?.mkdirs()
      file.writeText("content of $relativePath")
      git.add().addFilepattern(relativePath).call()
    }
    git.commit().setMessage("Add files").call()
  }
  
  return repoDir
}
```

### Submodule Addition Pattern (JGit)

```kotlin
// Add a submodule to an existing repo
private fun addSubmoduleToRepo(
  parentDir: Directory,
  childDir: Directory,
  submodulePath: String
) {
  Git.open(parentDir.toFile().toJavaFile()).use { git ->
    git.submoduleAdd()
      .setPath(submodulePath)
      .setURI(childDir.toFile().toJavaFile().toURI().toString())
      .call()
    git.commit().setMessage("Add submodule at $submodulePath").call()
  }
}
```

### Submodule Initialization Pattern (JGit)

```kotlin
// Initialize and update submodules
private fun initializeSubmodules(repoDir: Directory, recursive: Boolean = false) {
  Git.open(repoDir.toFile().toJavaFile()).use { git ->
    git.submoduleInit().call()
    git.submoduleUpdate().call()
    
    if (recursive) {
      // For nested submodules, need to initialize recursively
      // JGit SubmoduleUpdateCommand has setFetch() but not recursive
      // May need to iterate through submodules manually
    }
  }
}
```

### Assertion Pattern for File Paths

```kotlin
// Verify returned paths
val paths = localRepo.listTrackedFiles(withSubmoduleFiles)

// Check count
paths.size shouldBe expectedCount

// Check specific files exist (using path suffix matching)
paths.any { it.absoluteNormalizedPathStr.endsWith("a.txt") } shouldBe true

// Verify paths are absolute
paths.all { it.isAbsolute } shouldBe true
```

### Error Handling Verification

```kotlin
shouldThrow<AsgardGitException> {
  localRepo.listTrackedFiles(withSubmoduleFiles = true)
}
```

---

## 5. Testing Strategy

### Key Scenarios to Test

| Scenario | Input | Expected Output |
|----------|-------|-----------------|
| 1. Basic files | Repo with `a.txt`, `dir/b.txt` | 2 absolute paths |
| 2. Empty repo | Initialized but no commits | Empty list |
| 3. Submodule (flag=true) | Parent + child submodule | Files from both |
| 4. Submodule (flag=false) | Same setup | Only parent files |
| 5. Nested submodules | 3-level hierarchy | Files from all 3 |
| 6. Uninitialized submodule | Submodule not updated | AsgardGitException |

### Edge Cases

- File in subdirectory (verified in scenario 1)
- Recursive submodule traversal (verified in scenario 5)
- Mixed: some files in parent, some in submodules (implicit in scenarios 3-5)

### Test Isolation

Each test scenario should:
- Create fresh repositories in unique temp directories
- Use `testPathMaker().getBrandNewFolderInTmpDir()` with descriptive prefix
- Not depend on state from other tests

---

## 6. Open Questions / Decisions Needed

### Resolved via Research

1. **Q: How to create submodules programmatically?**
   - A: Use JGit's `git.submoduleAdd().setPath().setURI().call()` with `file://` URI for local repos

2. **Q: How to initialize submodules?**
   - A: Use `git.submoduleInit().call()` followed by `git.submoduleUpdate().call()`

3. **Q: What exception type for uninitialized submodule?**
   - A: `AsgardGitException` - the `submodules()` method validates and throws when expected paths don't match actual

### Potential Issues to Watch

1. **Recursive submodule initialization**: JGit's `SubmoduleUpdateCommand` may not have built-in recursive support. May need to manually iterate through submodule directories and initialize each one.

2. **File URI format**: On different platforms, `file://` URIs may need different handling. Use `toURI().toString()` for cross-platform compatibility.

3. **Directory cleanup**: Temp directories from `testPathMaker()` should be auto-cleaned by OS, but consider explicit cleanup if tests create many directories.

---

## 7. Test Class Code Structure (Reference)

```kotlin
package com.asgard.git.internal.localrepo

import com.asgard.git.exception.AsgardGitException
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.asgard.testTools.testPathMaker
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.eclipse.jgit.api.Git
// ... other imports

@OptIn(ExperimentalKotest::class)
class ListTrackedFilesJVMIntegTest : AsgardDescribeSpec({

  describe("listTrackedFiles").config(enabledIf = { isIntegTestEnabled() }) {
    
    // --- Scenario 1 & 2: Basic cases ---
    describe("GIVEN repo with tracked files and no submodules") { ... }
    describe("GIVEN empty repo with no commits") { ... }
    
    // --- Scenario 3 & 4: Submodule with flag variations ---
    describe("GIVEN parent repo with single initialized submodule") { ... }
    
    // --- Scenario 5: Nested submodules ---
    describe("GIVEN parent repo with nested submodules (3 levels)") { ... }
    
    // --- Scenario 6: Error case ---
    describe("GIVEN repo with uninitialized submodule") { ... }
  }
})

// Helper functions at file level or in companion object
private fun createRepoWithTrackedFiles(...): Directory { ... }
private fun addSubmoduleToRepo(...) { ... }
private fun initializeSubmodules(...) { ... }
```

---

## 8. Acceptance Criteria Checklist

- [ ] Test file created at correct location
- [ ] All 6 test scenarios implemented
- [ ] Tests create repos programmatically (no external repo dependencies)
- [ ] Tests guarded with `isIntegTestEnabled()`
- [ ] Each test isolated (fresh repos per test)
- [ ] Tests pass locally with `ASGARD_RUN_INTEG_TESTS=true`
- [ ] Full asgardGit test suite passes
