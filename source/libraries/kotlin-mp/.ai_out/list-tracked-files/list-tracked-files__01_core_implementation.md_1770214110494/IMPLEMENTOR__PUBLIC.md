# Implementation Summary: listTrackedFiles Phase 01 - Core Implementation

## Status: COMPLETE

## Files Modified

| File | Location | Change |
|------|----------|--------|
| `LocalRepo.kt` | `asgardGit/src/commonMain/kotlin/com/asgard/git/` | Added interface method with KDoc |
| `LocalRepoJGitSync.kt` | `asgardGit/src/jvmMain/kotlin/com/asgard/git/internal/` | Core JGit implementation using DirCache |
| `LocalRepoCoRoutineDecorator.kt` | `asgardGit/src/commonMain/kotlin/com/asgard/git/internal/` | IO dispatcher wrapper |
| `LocalRepoWrapExceptionDecorator.kt` | `asgardGit/src/jvmMain/kotlin/com/asgard/git/internal/` | Exception wrapper with re-throw for AsgardGitException |

## Implementation Details

### Interface Method (LocalRepo.kt)

Added `listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath>` method with KDoc describing:
- Returns absolute FilePath objects
- Recursive submodule file inclusion when `withSubmoduleFiles=true`
- Exception behavior for uninitialized submodules

### Core Implementation (LocalRepoJGitSync.kt)

Key implementation decisions:
1. **DirCache iteration**: O(n) efficient iteration through git index
2. **FileMode.GITLINK skipping**: Submodule references (mode 160000) are skipped in the index iteration
3. **Submodule handling**: Uses existing `submodules()` method which validates initialization state
4. **Path construction**: Uses `FilePathFactory.addToPath(repoPath, entry.pathString)` for absolute paths
5. **Recursive call**: Simply `addAll(submoduleFiles)` since recursive call returns absolute paths

Added import for `org.eclipse.jgit.lib.FileMode`.

### Coroutine Decorator (LocalRepoCoRoutineDecorator.kt)

Standard pattern: wraps call with `withContext(dispatcherProvider.io())`.

### Exception Decorator (LocalRepoWrapExceptionDecorator.kt)

Pattern:
- Re-throws `CancellationException` unchanged
- Re-throws `AsgardGitException` unchanged (preserves submodule initialization errors from `submodules()`)
- Wraps other exceptions with context-aware `AsgardGitException`

## Compilation Status

```
./gradlew asgardGit:compileKotlinJvm asgardGit:compileTestKotlinJvm
Exit code: 0
```

## Test Results

- 84 tests completed, 1 failed, 2 skipped
- The 1 failed test (`NonMobileDefaultSSHKeyKeyPathProviderUnixyIntegTest.should return the private key file`) is **pre-existing** and **unrelated** to this implementation
- The test requires SSH private key file to exist on the system (environment-dependent integration test)

## Code Snippets

### Interface Method
```kotlin
/**
 * Returns a list of all tracked files in this repository's index.
 *
 * Returns absolute [FilePath] objects. When [withSubmoduleFiles] is true, recursively
 * includes files from all initialized submodules. Throws [AsgardGitException] if any
 * submodule in the index is not initialized.
 *
 * @param withSubmoduleFiles If true, recursively includes files from all initialized submodules.
 * @return List of absolute file paths for all tracked files
 */
suspend fun listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath>
```

### Core Implementation
```kotlin
override suspend fun listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath> {
    out.info(
        "Listing tracked files",
        Val(pathToRepoRoot().absoluteNormalizedPathStr, ValType.FILE_PATH_STRING, "repo_path"),
        Val(withSubmoduleFiles, ValType.BOOLEAN, "with_submodule_files"),
    )

    val repoPath = pathToRepoRoot()
    val result = mutableListOf<FilePath>()

    // Collect tracked files from this repo's index
    val dirCache = git.repository.readDirCache()

    for (i in 0 until dirCache.entryCount) {
        val entry = dirCache.getEntry(i)

        if (entry.fileMode != FileMode.GITLINK) {
            // Regular file - add absolute path to result
            result.add(FilePathFactory.addToPath(repoPath, entry.pathString))
        }
        // Skip gitlink entries (submodule references) - handled below if withSubmoduleFiles=true
    }

    // Handle submodule files if requested
    if (withSubmoduleFiles) {
        // submodules() validates that all expected submodules are initialized
        // and throws AsgardGitException if not
        val initializedSubmodules = submodules()

        for (submoduleRepo in initializedSubmodules) {
            // Recursive call returns absolute paths within the submodule
            val submoduleFiles = submoduleRepo.listTrackedFiles(withSubmoduleFiles = true)
            result.addAll(submoduleFiles)
        }
    }

    return result
}
```

## Deviations from Plan

None. Implementation follows the plan exactly.

## Next Steps (Phase 02)

Integration tests should be added to cover:
1. Repository with no tracked files
2. Repository with tracked files, no submodules
3. Repository with submodule, `withSubmoduleFiles=false`
4. Repository with initialized submodule, `withSubmoduleFiles=true`
5. Repository with uninitialized submodule, `withSubmoduleFiles=true` (expect exception)
6. Nested submodules (sub-sub-module)
