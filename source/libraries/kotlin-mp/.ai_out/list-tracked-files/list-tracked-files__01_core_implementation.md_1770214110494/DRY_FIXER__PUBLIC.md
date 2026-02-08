# DRY Assessment: listTrackedFiles Implementation

## VERDICT: PASS

## Analysis

The implementation adds `listTrackedFiles` to four files following the established decorator pattern. No knowledge duplication was found.

### Files Reviewed

| File | Assessment |
|------|------------|
| `LocalRepo.kt` | Single interface definition - no duplication |
| `LocalRepoJGitSync.kt` | Core implementation with JGit-specific logic - unique |
| `LocalRepoCoRoutineDecorator.kt` | Standard IO dispatcher wrapper - consistent with pattern |
| `LocalRepoWrapExceptionDecorator.kt` | Exception wrapping with AsgardGitException passthrough - consistent with pattern |

### Why This Is Not Knowledge Duplication

1. **Decorator Pattern Methods**: The similar-looking code in the decorators (`withContext(...)` wrapping and `try-catch` blocks) represents the **same knowledge applied consistently**, not duplicated knowledge. The "knowledge" is:
   - CoRoutineDecorator: "All IO operations run on the IO dispatcher"
   - WrapExceptionDecorator: "Wrap unknown exceptions with context-aware AsgardGitException"

2. **Exception Passthrough Pattern**: The `if (exc is AsgardGitException) throw exc` pattern in `listTrackedFiles` is appropriate because:
   - The `submodules()` call within `listTrackedFiles` can throw `AsgardGitException` for uninitialized submodules
   - This mirrors how `getDiffBetweenRevisions` passes through `AsgardGitDiffException`
   - This is consistent application of the decorator's responsibility

3. **Change Analysis**: If requirements changed:
   - A change to how tracked files are listed would only affect `LocalRepoJGitSync.kt`
   - A change to dispatcher strategy would affect all CoRoutineDecorator methods together (single knowledge)
   - A change to exception wrapping strategy would affect all WrapExceptionDecorator methods together (single knowledge)

### Conclusion

The implementation correctly follows the established patterns in the codebase. The decorator pattern inherently requires method forwarding code that looks similar, but this is **structural repetition** (necessary boilerplate), not **knowledge duplication** (same business logic in multiple places).
