# Phase 01: Core Implementation

## Objective
Add `listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath>` method to `LocalRepo` interface and implement it using JGit's DirCache for O(n) tracked file retrieval.

## Prerequisites
- None (this is the first phase)

## Scope
### In Scope
- Add method signature to `LocalRepo` interface (commonMain)
- Implement in `LocalRepoJGitSync` using JGit DirCache iteration
- Update `LocalRepoCoRoutineDecorator` to wrap with IO dispatcher
- Update `LocalRepoWrapExceptionDecorator` to wrap exceptions
- Handle submodule files recursively when flag is true
- Prefix submodule file paths with submodule path

### Out of Scope
- Integration tests (Phase 02)
- Untracked file handling
- File metadata beyond path

## Implementation Guidance

### JGit DirCache Usage
```kotlin
// Efficient O(n) iteration over tracked files
val dirCache = git.repository.readDirCache()
val paths = mutableListOf<FilePath>()
for (i in 0 until dirCache.entryCount) {
    val entry = dirCache.getEntry(i)
    paths.add(FilePath(entry.pathString))
}
```

### Submodule Path Prefixing
When `withSubmoduleFiles=true`:
1. Get tracked files from current repo
2. For each initialized submodule (via existing `submodules()` method):
   - Recursively call `listTrackedFiles(true)` on submodule
   - Prefix each returned path with submodule's relative path
   - Add to result list

### Files to Modify
- `asgardGit/src/commonMain/kotlin/com/asgard/git/LocalRepo.kt` - Add interface method
- `asgardGit/src/jvmMain/kotlin/com/asgard/git/internal/LocalRepoJGitSync.kt` - Core implementation
- `asgardGit/src/jvmMain/kotlin/com/asgard/git/internal/LocalRepoCoRoutineDecorator.kt` - IO dispatcher wrapper
- `asgardGit/src/jvmMain/kotlin/com/asgard/git/internal/LocalRepoWrapExceptionDecorator.kt` - Exception wrapper

### Error Handling
- If `withSubmoduleFiles=true` but submodules aren't initialized, throw `AsgardGitException`
- Check `submodules()` list - if a submodule path exists in index but not in submodules list, it's uninitialized

### Pattern Reference
Follow existing method patterns in LocalRepoJGitSync, e.g., `getDiffBetweenRevisions()` for structure.

## Acceptance Criteria
- [ ] `LocalRepo` interface has new `suspend fun listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath>` method
- [ ] `LocalRepoJGitSync` implements the method using DirCache
- [ ] Both decorators properly wrap the new method
- [ ] Submodule files are correctly prefixed with submodule path
- [ ] Nested submodules work recursively
- [ ] Uninitialized submodule throws `AsgardGitException` with clear message
- [ ] Code compiles: `./gradlew asgardGit:compileKotlinJvm`

## Notes
- DirCache entries are already sorted alphabetically by path
- Submodule entries in DirCache have mode 160000 (gitlink) - these are NOT files, skip them
- Use existing `submodules()` method which returns `List<LocalRepo>` for initialized submodules
- FilePath is already used throughout the codebase for path representation
