# List Tracked Files

## Problem Statement
Need a fast way to retrieve all git-tracked files from a repository, including files from submodules. This is the Kotlin equivalent of `git ls-files` with submodule support.

## Goals
- Add `listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath>` to `LocalRepo` interface
- Efficiently retrieve tracked files using JGit's DirCache (O(n) index iteration)
- Support recursive submodule file listing

## Non-Goals (Out of Scope)
- Parallel file retrieval (O(n) index iteration is already fast - KISS)
- `.gitignore` parsing for untracked files (we only return tracked files)
- File metadata beyond path (size, mode, etc.)
- Multiplatform support (JVM only)

## Solution Overview
Extend the existing `LocalRepo` interface with a new method that iterates JGit's DirCache (index) to collect tracked file paths. For submodule support, recursively call the same method on initialized submodules and prefix their paths.

## User-Facing Behavior

- **Behavior: List tracked files (no submodules)**
  - GIVEN a repository with tracked files `a.txt`, `dir/b.txt`
  - WHEN `listTrackedFiles(withSubmoduleFiles=false)` is called
  - THEN returns `[a.txt, dir/b.txt]` as FilePath list relative to repo root

- **Behavior: List tracked files (with submodules)**
  - GIVEN repoA has tracked file `tracked-A.txt`
  - AND repoB is a submodule at path `subB/` with tracked file `tracked-B.txt`
  - AND repoC is a nested submodule of repoB at path `subC/` with tracked file `tracked-C.txt`
  - WHEN `listTrackedFiles(withSubmoduleFiles=true)` is called on repoA
  - THEN returns `[tracked-A.txt, subB/tracked-B.txt, subB/subC/tracked-C.txt]`

- **Behavior: Empty repository**
  - GIVEN an empty repository with no tracked files
  - WHEN `listTrackedFiles(withSubmoduleFiles=false)` is called
  - THEN returns empty list

- **Error: Uninitialized submodule**
  - GIVEN a repository with a submodule that hasn't been initialized
  - WHEN `listTrackedFiles(withSubmoduleFiles=true)` is called
  - THEN throws `AsgardGitException` with descriptive message

## Key Decisions
| Decision | Choice | Rationale |
|----------|--------|-----------|
| API location | Extend `LocalRepo` interface | Consistent with existing git operations; reuse decorator infrastructure |
| Return type | `List<FilePath>` | Simple, matches existing patterns; FilePath already used in codebase |
| Index vs TreeWalk | Use DirCache directly | O(n) iteration over index is fastest for tracked files |
| Submodule handling | Recursive via existing `submodules()` | Reuse existing submodule infrastructure |
| Error handling | Fail fast | Consistent with existing LocalRepo methods |

## Components / Architecture
- **LocalRepo.kt** (commonMain): Add interface method declaration
- **LocalRepoJGitSync.kt** (jvmMain): Core implementation using JGit DirCache
- **LocalRepoCoRoutineDecorator.kt**: Wrap in IO dispatcher context
- **LocalRepoWrapExceptionDecorator.kt**: Wrap exceptions as AsgardGitException

## Success Criteria
- [x] `listTrackedFiles(false)` returns all tracked files in a repo
- [x] `listTrackedFiles(true)` includes files from submodules with correct path prefixes
- [x] Nested submodules (submodules of submodules) are handled recursively
- [x] Uninitialized submodule throws clear exception
- [x] Integration tests create real git repos to verify behavior
- [x] All existing tests still pass

## Phases Overview
| Phase | Name | Summary |
|-------|------|---------|
| 01 | core_implementation | Add interface method and JGit implementation with decorator updates |
| 02 | integration_tests | Create integration tests with programmatically-created test repos |

See individual task files in `./tasks/todo/` for details.
