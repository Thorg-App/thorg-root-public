# Implementation Plan: listTrackedFiles Phase 01 - Core Implementation

## Problem Understanding

**Goal**: Add a method to retrieve all tracked files from a Git repository's index (DirCache), with optional recursive submodule file inclusion.

**Key Requirements**:
1. Add `listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath>` to `LocalRepo` interface
2. Implement using JGit's DirCache for O(n) efficiency
3. Skip gitlink entries (mode 160000) - these represent submodule references, not files
4. When `withSubmoduleFiles=true`, recursively collect files from initialized submodules
5. Return absolute `FilePath` objects (consistent with existing API like `pathToRepoRoot()`)
6. Throw `AsgardGitException` if submodules are expected but not initialized (via existing `submodules()` behavior)

**Constraints**:
- Interface in commonMain (platform-independent)
- Implementation in jvmMain (JGit is JVM-only)
- Follow existing decorator pattern for coroutines and exception handling

---

## High-Level Architecture

```
LocalRepo (interface, commonMain)
    |
    v
LocalRepoWrapExceptionDecorator (jvmMain) -- wraps exceptions into AsgardGitException
    |
    v
LocalRepoCoRoutineDecorator (commonMain) -- wraps with IO dispatcher
    |
    v
LocalRepoJGitSync (jvmMain) -- actual JGit implementation
```

Data flow for `listTrackedFiles(withSubmoduleFiles=true)`:
1. Read current repo's DirCache
2. Iterate entries, collecting file paths (skip gitlinks)
3. If `withSubmoduleFiles=true`: call `submodules()` and recursively add their files
4. Return combined list of absolute `FilePath` objects

---

## Implementation Phases

### Phase 1: Add Interface Method

**Goal**: Define the contract in `LocalRepo` interface.

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardGit/src/commonMain/kotlin/com/asgard/git/LocalRepo.kt`

**Steps**:
1. Add method signature after the `getDiffBetweenRevisions` method
2. Include KDoc explaining the method's purpose and behavior

**Method Signature**:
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

**Dependencies**: None

**Verification**: Code compiles with `./gradlew asgardGit:compileKotlinJvm` (will fail until decorators are updated)

---

### Phase 2: Implement LocalRepoJGitSync

**Goal**: Core implementation using JGit DirCache.

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardGit/src/jvmMain/kotlin/com/asgard/git/internal/LocalRepoJGitSync.kt`

**Steps**:

1. **Add import for FileMode** (if not present):
   ```kotlin
   import org.eclipse.jgit.lib.FileMode
   ```

2. **Implement the method** (place after `getDiffBetweenRevisions`):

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

**Key Design Decisions**:

| Decision | Rationale |
|----------|-----------|
| Iterate DirCache directly | O(n) performance, entries already sorted |
| Use `FileMode.GITLINK` constant | Explicit, readable, compile-time checked |
| Use existing `submodules()` method | Already validates initialization state and throws on mismatch |
| Simply `addAll(submoduleFiles)` | Recursive call returns absolute paths - no re-composition needed |
| No `findSubmoduleByRelativePath` helper | Unnecessary complexity - `submodules()` handles everything |

**Dependencies**: Phase 1

**Verification**: Compiles successfully

---

### Phase 3: Update LocalRepoCoRoutineDecorator

**Goal**: Wrap the new method with IO dispatcher for non-blocking execution.

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardGit/src/commonMain/kotlin/com/asgard/git/internal/LocalRepoCoRoutineDecorator.kt`

**Steps**:
1. Add the method following the existing pattern (place after `getDiffBetweenRevisions`):

```kotlin
override suspend fun listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath> =
    withContext(dispatcherProvider.io()) {
        localRepo.listTrackedFiles(withSubmoduleFiles)
    }
```

**Pattern Reference**: See `getDiffBetweenRevisions` implementation at the end of the file.

**Dependencies**: Phase 1

**Verification**: Compiles successfully

---

### Phase 4: Update LocalRepoWrapExceptionDecorator

**Goal**: Wrap exceptions into `AsgardGitException` with context.

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardGit/src/jvmMain/kotlin/com/asgard/git/internal/LocalRepoWrapExceptionDecorator.kt`

**Steps**:
1. Add the method following the existing pattern (place after `getDiffBetweenRevisions`):

```kotlin
override suspend fun listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath> {
    try {
        return localRepo.listTrackedFiles(withSubmoduleFiles)
    } catch (e: CancellationException) {
        throw e
    } catch (exc: Exception) {
        if (exc is AsgardGitException) throw exc

        throw buildContextAwareException(
            "Failed to list tracked files",
            exc,
            Val(withSubmoduleFiles, ValType.BOOLEAN, "with_submodule_files"),
        )
    }
}
```

**Note**: Re-throw `AsgardGitException` unchanged (e.g., from uninitialized submodule check via `submodules()`) to preserve specific error messages.

**Pattern Reference**: See `getDiffBetweenRevisions` which also re-throws specific exceptions.

**Dependencies**: Phase 1

**Verification**: Compiles successfully

---

## Technical Considerations

### JGit DirCache Behavior

- `DirCacheEntry.pathString` returns the path relative to repository root
- Entries are already sorted alphabetically
- `FileMode.GITLINK` (octal 160000) indicates a submodule reference
- DirCache is read-only snapshot, thread-safe for reading

### Return Value: Absolute FilePath Objects

The method returns absolute `FilePath` objects, consistent with:
- `pathToRepoRoot()` returns absolute path
- `status().uncommittedFiles` returns absolute paths
- Other existing `LocalRepo` methods

Example return values for repo at `/projects/main`:
- Direct file: `/projects/main/src/main.kt`
- Submodule file: `/projects/main/libs/shared/src/util.kt`

### Submodule Handling Strategy

The simplified approach leverages existing infrastructure:
1. Call `submodules()` which already validates all expected submodules are initialized
2. Recursively call `listTrackedFiles(true)` on each submodule
3. Each submodule returns its own absolute paths - simply add them to the result

This approach:
- Reuses proven `submodules()` implementation
- Eliminates custom path matching logic
- Maintains fail-fast behavior for uninitialized submodules
- Handles nested submodules correctly via recursion

### Error Cases

| Scenario | Behavior |
|----------|----------|
| Empty repository | Returns empty list |
| No submodules, `withSubmoduleFiles=true` | Returns tracked files only (submodules() returns empty list) |
| Uninitialized submodule | `submodules()` throws `AsgardGitException` |
| Nested submodules | Handled recursively via `listTrackedFiles(true)` on submodule |

---

## Testing Strategy (For Reference - Phase 02)

**Key scenarios to test**:
1. Repository with no tracked files
2. Repository with tracked files, no submodules
3. Repository with submodule, `withSubmoduleFiles=false`
4. Repository with initialized submodule, `withSubmoduleFiles=true`
5. Repository with uninitialized submodule, `withSubmoduleFiles=true` (expect exception)
6. Nested submodules (sub-sub-module)

**Integration points requiring tests**:
- DirCache entry iteration
- Gitlink detection and skipping
- Submodule file collection via recursive call
- Exception propagation through decorators

---

## Open Questions / Decisions Needed

None - the spec is sufficiently detailed.

---

## Verification Checklist

After implementation, verify:

1. **Compilation**:
   ```bash
   ./gradlew asgardGit:compileKotlinJvm asgardGit:compileTestKotlinJvm
   ```

2. **Existing tests pass**:
   ```bash
   ./gradlew asgardGit:jvmTest
   ```

3. **Interface completeness**: All four files modified as specified

---

## File Summary

| File | Location | Change |
|------|----------|--------|
| `LocalRepo.kt` | `asgardGit/src/commonMain/kotlin/com/asgard/git/` | Add interface method |
| `LocalRepoJGitSync.kt` | `asgardGit/src/jvmMain/kotlin/com/asgard/git/internal/` | Core JGit implementation |
| `LocalRepoCoRoutineDecorator.kt` | `asgardGit/src/commonMain/kotlin/com/asgard/git/internal/` | IO dispatcher wrapper |
| `LocalRepoWrapExceptionDecorator.kt` | `asgardGit/src/jvmMain/kotlin/com/asgard/git/internal/` | Exception wrapper |

---

## Iteration Status
- Iteration: 2
- Ready for implementation: YES
- Open issues: NONE

### Feedback Resolution Summary

| Feedback | Decision | Rationale |
|----------|----------|-----------|
| Critical: Incorrect path construction for submodule files | **ACCEPTED** | Simplified to just `addAll(submoduleFiles)` since recursive call returns absolute paths |
| Critical: Absolute vs relative path mismatch | **ACCEPTED** | Clarified that `FilePath` returns absolute paths, consistent with existing API |
| Major: Eliminate `findSubmoduleByRelativePath` | **ACCEPTED** | Verified `submodules()` already validates initialization; no custom helper needed |
| Minor: Add repo_path to logging | **ACCEPTED** | Helpful for debugging nested submodule issues |
