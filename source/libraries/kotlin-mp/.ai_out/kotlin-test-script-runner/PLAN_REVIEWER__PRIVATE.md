# Plan Review - Private Notes

## Review Context
Reviewing plan to extract kotlin script runner utilities from test files into reusable library.

## Initial Analysis

### Current State
- Two test files have nearly identical helper functions for running kotlin scripts
- Functions are duplicated: `requireKotlinAvailable()`, `runKotlinScript()`, `createLockScript()`, `waitForLockAcquired()`
- Clear DRY violation but previously considered acceptable for test code

### Plan Overview
Plan proposes:
1. Extract to `asgardTestTools/src/jvmMain/kotlin/com/asgard/testTools/kotlinScript/`
2. Create `KotlinTestScriptRunner` class with lazy initialization
3. Create result and exception classes
4. Keep `createLockScript()` and `waitForLockAcquired()` in test files (file-specific)

## Deep Analysis

### PARETO Evaluation (80/20)
**CONCERN**: The plan introduces significant complexity for a simple use case.

Current usage:
- Only 2 test files use this
- Each only runs 2-3 kotlin script processes total
- Usage is straightforward: check availability, run script

Proposed solution adds:
- Lazy initialization with sealed class state tracking
- Test reset mechanism
- Multiple exception types
- Result wrapper class

**Question**: Does this deliver value proportional to complexity?
- **Value**: Eliminates duplication (good), reusable (maybe good if usage expands)
- **Cost**: 4 new files, lazy init pattern, state management
- **ROI**: Questionable - this is a lot of machinery for 2 test files

**SIMPLER ALTERNATIVE**:
Could achieve 80% of value with:
- Single file with top-level functions
- Direct availability check at call time
- Return Process directly (already exists)
- Standard exceptions

### API Design Issues

#### 1. `runKotlinScript()` vs `startKotlinScript()`
Plan has:
- `startKotlinScript(script: String): Process` - starts without waiting
- `runKotlinScript(script: String, timeout: Duration): KotlinScriptResult` - waits

**PROBLEM**: Current tests DON'T need `runKotlinScript()` with wait!
- Tests call `runKotlinScript()` which returns `Process` immediately
- Tests then call `waitForLockAcquired()` separately
- Tests need to interact with process during execution

**Question**: What's the use case for `runKotlinScript()` that waits?
- None in current tests
- YAGNI violation - adding unused functionality
- Over-engineering

#### 2. `KotlinScriptResult`
Plan proposes:
```kotlin
data class KotlinScriptResult(
  val stdout: String,
  val stderr: String,
  val exitCode: Int,
)
```

**PROBLEM**: Tests DON'T need this!
- Tests start process and keep it running
- Tests interact with process during execution (read output)
- Tests don't wait for completion

This is speculative code for future use cases that don't exist.

#### 3. Lazy Initialization Complexity
Plan proposes:
- Companion object with `get(): KotlinTestScriptRunner`
- Sealed class `InitState` (Available/NotAvailable)
- `checkKotlinAvailability()` with version check + test script
- `resetForTesting()` hook

**PROBLEMS**:
1. **Why lazy?** Availability check is fast (~10ms for kotlin -version)
2. **Why cache?** Each test file only checks once in practice
3. **Why sealed state?** Could just throw exception on `get()` if not available
4. **Test reset**: Adds complexity - why not just check each time?

**Simpler**: Just check availability when needed, throw if missing. No state tracking.

#### 4. Double Availability Check
Plan says: "runs kotlin -version AND test script"

**CONCERN**: Why both?
- `kotlin -version` verifies kotlin is on PATH
- Test script verifies... what exactly?
- Seems redundant
- Added complexity without clear value

### Missing Test-Specific Code

Plan correctly identifies:
- `createLockScript()` stays in test files (file-specific)
- `waitForLockAcquired()` stays in test files (file-specific)

**GOOD**: This is correct - these are truly test-specific.

### Exception Design

Plan proposes:
- `KotlinScriptTimeoutException` - extends AsgardBaseException
- `KotlinNotAvailableException` - extends AsgardBaseException

**CONCERNS**:
1. Timeout exception only needed if we have `runKotlinScript()` that waits - which tests DON'T use
2. Not available exception: Could just use `IllegalStateException` with clear message
3. Creating custom exceptions for everything adds file count and complexity

**Checked pattern**: `TestVerifyException` in codebase just extends `RuntimeException` directly, not `AsgardBaseException`. This is test code, not production code.

### Actual Test Needs

Looking at actual usage:
```kotlin
requireKotlinAvailable()
val process = runKotlinScript(createLockScript(lockFilePath, holdLock = true))
waitForLockAcquired(process)
// ... test logic ...
process.destroyForcibly()
```

Tests need:
1. Check kotlin available (throws if not)
2. Start kotlin script process
3. Return Process to interact with

Tests DON'T need:
1. Result wrappers
2. Waiting for completion
3. Timeout handling (process has built-in timeout)
4. Lazy initialization
5. State tracking

## Principle Violations

### PARETO (80/20)
**VIOLATED**: Plan is over-engineered for the use case.
- 80% solution: Simple top-level functions
- 100% solution: Full class with state management, multiple APIs, result wrappers
- Current plan: Aiming for 100%

### KISS (Keep It Simple)
**VIOLATED**: Unnecessary complexity in lazy init, state tracking, unused APIs.

### YAGNI (You Aren't Gonna Need It)
**VIOLATED**:
- `runKotlinScript()` with wait - not used
- `KotlinScriptResult` - not needed
- Lazy initialization - not beneficial
- State caching - not necessary

### DRY
**SATISFIED**: Plan does eliminate duplication.

### SRP
**MIXED**:
- Good: Single responsibility (run kotlin scripts)
- Concerning: Multiple ways to do same thing (start vs run)

## Risk Assessment

### What Could Go Wrong?
1. **Maintenance burden**: More files, more complexity to maintain
2. **Confusion**: Two ways to run scripts (start vs run) when only one is needed
3. **Test brittleness**: Lazy init state could cause test pollution if reset not called
4. **Over-abstraction**: Making simple things complex

### What's Missing?
1. **Justification**: Why is lazy init needed?
2. **Use cases**: When would `runKotlinScript()` with wait be used?
3. **Performance data**: Is kotlin -version slow enough to cache?

## Recommendations

### Option 1: SIMPLEST (Recommended)
Create single file with top-level functions:
```kotlin
// KotlinScriptRunner.kt
fun requireKotlinAvailable() { ... }
fun startKotlinScript(script: String): Process { ... }
```

**Benefits**:
- Eliminates duplication (DRY satisfied)
- Minimal complexity (KISS satisfied)
- Only what's needed (YAGNI satisfied)
- Easy to maintain
- Clear and obvious

**Costs**:
- Less "object-oriented"
- No lazy caching (not needed)

### Option 2: MINIMAL CLASS
If class is preferred:
```kotlin
class KotlinTestScriptRunner private constructor() {
  fun start(script: String): Process { ... }

  companion object {
    fun create(): KotlinTestScriptRunner {
      requireKotlinAvailable()
      return KotlinTestScriptRunner()
    }

    private fun requireKotlinAvailable() { ... }
  }
}
```

**Benefits**:
- Still simple
- Availability check at creation
- No state tracking
- No unused APIs

**Costs**:
- Slightly more ceremony than top-level functions

### Option 3: CURRENT PLAN (Not Recommended)
Keep plan as-is.

**Benefits**:
- Comprehensive API
- Handles all scenarios

**Costs**:
- Over-engineered for current needs
- Maintenance burden
- Complexity without clear benefit

## Verdict Leaning

**NEEDS REVISION**:
- Fundamental issue: Solution is more complex than problem
- Not a hack, but definitely over-engineered
- Violates PARETO and KISS principles
- Should be simplified significantly

## Questions for Planner

1. What's the use case for `runKotlinScript()` that waits for completion?
2. Why is lazy initialization needed when check is fast?
3. Why both kotlin -version AND test script for availability?
4. Is there anticipated growth in kotlin script usage that justifies this complexity?
