# SRP Assessment: listTrackedFiles Implementation

## VERDICT: PASS

The implementation correctly follows the Single Responsibility Principle. No SRP violations were found.

## Analysis by File

### 1. LocalRepo.kt (Interface)
**Path:** `asgardGit/src/commonMain/kotlin/com/asgard/git/LocalRepo.kt`

**Responsibility:** Defines the contract for local git repository operations.

**Assessment:** The `listTrackedFiles` method addition is appropriate here. The interface defines WHAT a local repository can do. Adding a new capability to list tracked files is a natural extension of this contract.

No violation - the interface has one reason to change: when the LocalRepo contract needs to evolve.

### 2. LocalRepoJGitSync.kt (Core Implementation)
**Path:** `asgardGit/src/jvmMain/kotlin/com/asgard/git/internal/LocalRepoJGitSync.kt`

**Responsibility:** JGit-specific implementation of the LocalRepo interface.

**Assessment:** The `listTrackedFiles` implementation (lines 809-846) is well-structured:

```kotlin
override suspend fun listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath> {
    // 1. Logging (cross-cutting concern handled at this layer)
    out.info(...)

    // 2. Read index entries (core responsibility)
    val dirCache = git.repository.readDirCache()
    for (i in 0 until dirCache.entryCount) {
        val entry = dirCache.getEntry(i)
        if (entry.fileMode != FileMode.GITLINK) {
            result.add(FilePathFactory.addToPath(repoPath, entry.pathString))
        }
    }

    // 3. Handle submodules via existing method (reuse, not duplication)
    if (withSubmoduleFiles) {
        val initializedSubmodules = submodules()
        for (submoduleRepo in initializedSubmodules) {
            result.addAll(submoduleRepo.listTrackedFiles(withSubmoduleFiles = true))
        }
    }

    return result
}
```

**Key observations:**
- The method does ONE thing: lists tracked files from the git index
- It properly reuses the existing `submodules()` method rather than duplicating logic
- It follows the same patterns as other methods in the class
- No mixed responsibilities - all logic relates to "listing tracked files"

No violation - this class has one reason to change: when JGit implementation details need to evolve.

### 3. LocalRepoCoRoutineDecorator.kt (Coroutine Decorator)
**Path:** `asgardGit/src/commonMain/kotlin/com/asgard/git/internal/LocalRepoCoRoutineDecorator.kt`

**Responsibility:** Wraps LocalRepo methods with IO dispatcher context.

**Assessment:** The `listTrackedFiles` wrapper follows the exact pattern of all other methods:

```kotlin
override suspend fun listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath> =
    withContext(dispatcherProvider.io()) {
        localRepo.listTrackedFiles(withSubmoduleFiles)
    }
```

No violation - this decorator has one reason to change: when dispatcher/coroutine context handling needs to evolve.

### 4. LocalRepoWrapExceptionDecorator.kt (Exception Decorator)
**Path:** `asgardGit/src/jvmMain/kotlin/com/asgard/git/internal/LocalRepoWrapExceptionDecorator.kt`

**Responsibility:** Translates exceptions from underlying LocalRepo into AsgardGitException.

**Assessment:** The `listTrackedFiles` wrapper follows the established exception handling pattern:

```kotlin
override suspend fun listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath> {
    try {
        return localRepo.listTrackedFiles(withSubmoduleFiles)
    } catch (e: CancellationException) {
        throw e
    } catch (exc: Exception) {
        if (exc is AsgardGitException) throw exc  // Preserve submodule errors

        throw buildContextAwareException(
            "Failed to list tracked files",
            exc,
            Val(withSubmoduleFiles, ValType.BOOLEAN, "with_submodule_files"),
        )
    }
}
```

The special handling for `AsgardGitException` (re-throwing unchanged) is correct because:
- The `submodules()` call may throw `AsgardGitException` for uninitialized submodules
- This error should propagate with its original context, not be double-wrapped

No violation - this decorator has one reason to change: when exception translation strategy needs to evolve.

## Decorator Pattern Assessment

The implementation correctly uses the Decorator Pattern with clear separation of concerns:

| Layer | Responsibility | Axis of Change |
|-------|---------------|----------------|
| LocalRepo | Contract definition | What operations exist |
| LocalRepoJGitSync | JGit implementation | How operations work with JGit |
| LocalRepoCoRoutineDecorator | Dispatcher management | Threading/coroutine concerns |
| LocalRepoWrapExceptionDecorator | Exception translation | Error handling strategy |

Each decorator handles exactly ONE cross-cutting concern, and the new `listTrackedFiles` method follows the same patterns established by existing methods.

## Conclusion

The implementation demonstrates good SRP adherence:
- Each class has a single, well-defined responsibility
- Each class has one axis of change
- The new method follows established patterns in each layer
- Related logic is consolidated (not scattered)
- Different concerns are separated (not mixed)

**No fixes required.**
