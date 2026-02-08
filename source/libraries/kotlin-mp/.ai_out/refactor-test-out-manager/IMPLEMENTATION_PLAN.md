# Implementation Plan: Refactor TestOutManager

## Summary

Refactor `TestOutManager` architecture to move logic from the static companion object into a proper instance-based implementation. This follows the project's principle of "Manual Dependency Injection" - favoring single instances over singletons with static access. The static access pattern will be preserved for backward compatibility by delegating to a single held instance.

Additionally, create a test that validates the auto-fail-on-error behavior in `AsgardDescribeSpec`.

## Approach

**Selected Approach**: Extract logic from `TestOutManagerStatic` companion object into a new `TestOutManagerImpl` class, then have the static companion object hold and delegate to a single instance.

**Rationale**:
- Maintains backward compatibility - existing code using `TestOutManagerStatic` continues to work
- Enables proper dependency injection in the future
- Aligns with project principles (composition, DI, avoiding singletons)
- Simple, focused change with clear boundaries

**Alternative Considered**: Creating a completely new non-static architecture and deprecating static access. Rejected because it would require more changes across the codebase and is out of scope for this task.

## Current Architecture

```
TestOutManager (interface)
    ^
    |
TestOutManagerStaticWrapImpl (delegates ALL calls to TestOutManagerStatic)
    |
    v
TestOutManagerStatic (companion object with static logic)
    |
    +-- outLinesAccumulator: OutLinesAccumulator
    +-- testOutFactory: AlmostDevNullOutFactory
    +-- DEFAULT_LOG_LEVEL_PROVIDER
```

## Target Architecture

```
TestOutManager (interface) <-- unchanged
    ^
    |
TestOutManagerStaticWrapImpl (delegates to TestOutManagerStatic) <-- unchanged (will be removed later)
    |
    v
TestOutManagerStatic (companion object, holds single instance)
    |
    +-- instance: TestOutManagerImpl <-- NEW: holds the single instance
    |
    v (delegates to instance)
TestOutManagerImpl (NEW - actual logic lives here)
    |
    +-- outLinesAccumulator: OutLinesAccumulator
    +-- testOutFactory: AlmostDevNullOutFactory
    +-- defaultLogLevelProvider
```

## Implementation Steps

### Step 1: Create TestOutManagerImpl class

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/for_tests/testout/impl/TestOutManagerImpl.kt`

Create new class that:
1. Implements `TestOutManager` interface
2. Contains all the logic currently in `TestOutManagerStatic` companion object:
   - `outLinesAccumulator` field
   - `testOutFactory` field (of type `AlmostDevNullOutFactory`)
   - `DEFAULT_LOG_LEVEL_PROVIDER` (as private property)
   - All method implementations currently in the companion object
3. Make `CACHED_LAST_DUMPED_OUT_FILE` a companion object constant (stays static as it's a well-known file path)

### Step 2: Refactor TestOutManagerStatic

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/for_tests/testout/TestOutManagerStatic.kt`

Modify to:
1. Add a private `instance` property holding `TestOutManagerImpl`
2. Keep `CACHED_LAST_DUMPED_OUT_FILE` as-is (or move to `TestOutManagerImpl` companion)
3. Change all method implementations to delegate to `instance`
4. Keep the same public API for backward compatibility

### Step 3: Update createMessageForOffendingLinesBreachDumpsLogs location

The method `createMessageForOffendingLinesBreachDumpsLogs` is currently only in `TestOutManagerStaticWrapImpl`.
- This logic should move to `TestOutManagerImpl`
- `TestOutManagerStaticWrapImpl` should delegate to `TestOutManagerStatic` which delegates to `TestOutManagerImpl`

### Step 4: Create test for auto-fail-on-error behavior

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardTestTools/src/jvmTest/kotlin/com/asgard/testTools/AsgardDescribeSpec__AutoFailOnError__Test.kt`

Create a test that verifies:
- When a test logs an error via `out.error(...)`, the test framework detects it
- The spec fails with appropriate error message about the logged error

Pattern from `AsgardDescribeSpecInActionIntegTest`:
- Use `AsgardDescribeSpecConfig` with `afterTestLogLevelVerifyConfig = VerifyNoLinesAtOrAbove(LogLevel.ERROR)`
- Log an error and verify the spec fails

**Test Design**: Since we cannot easily test that a spec fails from within itself, we should:
- Create a helper spec class that logs an error
- Run it programmatically and verify it throws/fails
- OR: Use Kotest's test isolation to verify the behavior

Looking at `AsgardDescribeSpecInActionIntegTest`, the existing pattern shows comments like:
```kotlin
// Uncomment one of the lines to let the test fail to see how AsgardDescribeSpec
// outputs out messages to a temporary file:
// 1 shouldBe 2
// throw Throwable("hi")
```

For our test, we should use a different approach - test the underlying mechanism directly:
1. Use `testOutManager` to log an error
2. Call `verifyNoLinesAtOrAbove(LogLevel.ERROR)`
3. Verify it throws

### Step 5: Verify and test

Run existing tests to ensure backward compatibility:
```bash
./gradlew singleJvmTestAuto -PtestClass="com.asgard.testTools.AsgardDescribeSpecInActionIntegTest"
```

Run new test.

## Dependencies & Sequencing

```
Step 1 (Create TestOutManagerImpl)
    |
    v
Step 2 (Refactor TestOutManagerStatic to delegate)
    |
    v
Step 3 (Move createMessageForOffendingLinesBreachDumpsLogs)
    |
    v
Step 4 (Create auto-fail test) - can be done in parallel with steps 1-3
    |
    v
Step 5 (Verify all tests pass)
```

Steps 1-3 must be done sequentially.
Step 4 can be done in parallel.
Step 5 depends on all previous steps.

## Testing Strategy

1. **Existing Tests**: Run `AsgardDescribeSpecInActionIntegTest` to verify backward compatibility
2. **New Test**: `AsgardDescribeSpec__AutoFailOnError__Test` to verify auto-fail behavior
3. **Build Verification**: Full build to ensure no compilation errors

Test command:
```bash
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.asgard.testTools.AsgardDescribeSpecInActionIntegTest"
```

## Documentation Updates

- No CLAUDE.md updates needed (this is internal refactoring)
- Code comments should explain the delegation pattern in `TestOutManagerStatic`

## Open Questions

1. **Q**: Should `CACHED_LAST_DUMPED_OUT_FILE` stay in `TestOutManagerStatic` or move to `TestOutManagerImpl`?
   **A**: Keep in `TestOutManagerStatic` as it's a well-known static path. Can also be referenced from `TestOutManagerImpl` companion object.

2. **Q**: The test for auto-fail-on-error - should it be a unit test or integration test?
   **A**: Unit test is preferable - we can directly test the `verifyNoLinesAtOrAbove` mechanism without needing full spec execution.

## Risks & Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Breaking existing tests that rely on static access | Low | High | Keep same public API on `TestOutManagerStatic`, only change internal implementation |
| Thread-safety issues with instance creation | Low | Medium | Use lazy initialization or eager initialization at class load time (current pattern) |
| `createMessageForOffendingLinesBreachDumpsLogs` has different behavior | Low | Low | Move logic as-is to maintain same behavior |

## Files Changed Summary

| File | Change Type |
|------|-------------|
| `asgardCore/.../testout/impl/TestOutManagerImpl.kt` | NEW |
| `asgardCore/.../testout/TestOutManagerStatic.kt` | MODIFY (delegate to instance) |
| `asgardTestTools/.../AsgardDescribeSpec__AutoFailOnError__Test.kt` | NEW |
