# PLANNER Private State - listTrackedFiles Phase 01

## Status
- Plan created: 2026-02-04
- Iteration: 2
- Ready for implementation: YES

## Key Findings from Code Analysis

### LocalRepo Interface Pattern
- Methods are `suspend fun`
- Returns domain types like `FilePath`, `List<FilePath>`
- Includes KDoc documentation

### LocalRepoJGitSync Patterns
- Uses `git.repository` for JGit Repository access
- Uses `out.info()` for logging with `Val` and `ValType`
- Has companion object for recursive operations
- Uses `submodules()` which returns `List<LocalRepo>` of initialized submodules
- Uses `verifyActualSubmodulesMatchExpectedPaths()` which shows how to detect mismatch

### Decorator Patterns
- CoRoutineDecorator: `withContext(dispatcherProvider.io()) { localRepo.xxx() }`
- WrapExceptionDecorator: try-catch with CancellationException rethrow, uses `buildContextAwareException`

### Path Handling
- `FilePathFactory.addToPath(basePath, relativePath)` for path composition
- `FilePath.relativeTo(other)` for extracting relative portion
- Repository path via `pathToRepoRoot()`

### Submodule Handling
- `submodules()` returns initialized submodules only
- **CRITICAL INSIGHT (Iteration 2)**: `submodules()` ALREADY calls `verifyActualSubmodulesMatchExpectedPaths()`
- This means calling `submodules()` will throw if any expected submodule is not initialized
- No need for custom submodule matching logic

### JGit DirCache Notes
- `git.repository.readDirCache()` - reads current index
- `dirCache.entryCount` - number of entries
- `dirCache.getEntry(i)` - get entry by index
- `entry.pathString` - relative path string
- `entry.fileMode` - FileMode object
- `FileMode.GITLINK` - submodule entry (160000)

## Implementation Notes for Implementor

### FileMode Import
Needs: `import org.eclipse.jgit.lib.FileMode`

### Return Value Semantics
- Returns absolute `FilePath` objects (consistent with `pathToRepoRoot()` and other `LocalRepo` methods)
- NOT relative paths despite task spec examples using relative-looking paths for illustration

### Simplified Submodule Handling (Iteration 2 Revision)
The original plan had unnecessary complexity with `findSubmoduleByRelativePath`.
Simplified approach:
1. Call `submodules()` - this validates initialization and throws if mismatch
2. For each submodule, call `listTrackedFiles(true)` recursively
3. Simply `addAll()` the results - they're already absolute paths

### ValType for Boolean
Confirmed `ValType.BOOLEAN` exists - used in structured logging.

## Risks Identified

1. **RESOLVED**: `findSubmoduleByRelativePath` complexity - eliminated in Iteration 2
2. **RESOLVED**: Path construction for submodules - simplified to just `addAll()`
3. **Thread safety** - DirCache read should be fine, `submodules()` list is synchronized

## Files Read
- `asgardGit/src/commonMain/kotlin/com/asgard/git/LocalRepo.kt` - interface
- `asgardGit/src/jvmMain/kotlin/com/asgard/git/internal/LocalRepoJGitSync.kt` - implementation
- `asgardGit/src/commonMain/kotlin/com/asgard/git/internal/LocalRepoCoRoutineDecorator.kt` - coroutine decorator
- `asgardGit/src/jvmMain/kotlin/com/asgard/git/internal/LocalRepoWrapExceptionDecorator.kt` - exception decorator
- `asgardGit/src/jvmMain/kotlin/com/asgard/git/internal/RepositoryExtensions.kt` - getSubmodulePaths impl
- `doc/ralph/list-tracked-files/tasks/todo/01_core_implementation.md` - task spec

## Iteration 2 - Reviewer Feedback Resolution

### Accepted Feedback
1. **Critical: Path construction for submodules** - Removed convoluted `relativeTo()` dance, simplified to `addAll(submoduleFiles)`
2. **Critical: Absolute vs relative paths** - Clarified return type is absolute `FilePath` objects
3. **Major: Eliminate findSubmoduleByRelativePath** - Removed entirely, `submodules()` handles everything
4. **Minor: Add repo_path to logging** - Added for debugging nested submodule issues

### Rejected Feedback
None - all feedback was valid and improved simplicity (KISS/PARETO aligned)

### Key Code Change
Before (Iteration 1):
```kotlin
for (submoduleFile in submoduleFiles) {
    val relativePath = submoduleFile.relativeTo(submoduleRepo.pathToRepoRoot())
    val prefixedPath = FilePathFactory.addToPath(
        FilePathFactory.addToPath(repoPath, submoduleRelativePath),
        relativePath.pathString
    )
    result.add(prefixedPath)
}
```

After (Iteration 2):
```kotlin
result.addAll(submoduleFiles)
```

This is a significant simplification. The recursive call already returns absolute paths for the submodule, so we just add them.

## Next Steps
Plan is ready for implementation. No further iteration needed.
