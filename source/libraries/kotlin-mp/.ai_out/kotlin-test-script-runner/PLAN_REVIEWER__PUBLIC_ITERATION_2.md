# Plan Review - ITERATION 2

## Executive Summary
Given the user's explicit requirements, the revised plan (consolidating to 2 files, using `IllegalStateException`, single availability check) addresses my critical concerns. While I still believe this is more complex than strictly necessary, the user has made informed decisions about desired features. **Recommendation: APPROVED WITH MINOR REVISIONS** - ready to proceed with clarifications below.

## Critical Issues (BLOCKERS)
None - user requirements clarified.

## Major Concerns (STRONG recommendations)

### 1. Test Script Availability Check - Clarification Needed
- **Current**: Plan mentions "running a test script" for availability check
- **Question**: What does the test script verify beyond `kotlin -version`?
- **Recommendation**: If the test script just verifies kotlin works, that's redundant - `kotlin -version` with proper exit code checking is sufficient
- **Suggested approach**: Single robust check:
  ```kotlin
  private fun checkKotlinAvailable() {
    val process = ProcessBuilder("kotlin", "-version")
      .redirectErrorStream(true)
      .start()
    val exited = process.waitFor(10, TimeUnit.SECONDS)
    require(exited && process.exitValue() == 0) {
      "[kotlin] command not available. Install via: sdkman_wrapper install kotlin"
    }
  }
  ```

### 2. Thread Safety for Lazy Init
- **Current**: Companion object lazy init with state tracking
- **Concern**: Ensure thread-safe initialization (use `@Volatile` + `synchronized` or Kotlin's `lazy` delegate)
- **Recommendation**:
  ```kotlin
  companion object {
    private var instance: KotlinTestScriptRunner? = null

    fun get(): KotlinTestScriptRunner = synchronized(this) {
      instance ?: run {
        checkKotlinAvailable()
        KotlinTestScriptRunner().also { instance = it }
      }
    }

    @VisibleForTesting
    internal fun resetForTesting() = synchronized(this) {
      instance = null
    }
  }
  ```

### 3. Nested Class Placement
- **Good**: Consolidating `KotlinScriptResult` as nested class reduces files from 4 to 2
- **Verify**: Ensure proper visibility (should be public if returned from public API)
- **Recommendation**: Document the timeout parameter clearly - tests must provide reasonable values

## Minor Suggestions (Optional improvements)

### 1. API Documentation
- Document that `runKotlinScript()` blocks until completion
- Document that `start()` returns immediately
- Clarify when to use each method
- Example:
  ```kotlin
  /**
   * Starts kotlin script and waits for completion.
   *
   * @param script Kotlin code to execute
   * @param timeout Maximum wait time
   * @return Result containing stdout, stderr, exit code
   * @throws IllegalStateException if timeout exceeded
   */
  fun runKotlinScript(script: String, timeout: Duration): KotlinScriptResult

  /**
   * Starts kotlin script without waiting.
   * Use when you need to interact with the running process.
   *
   * @param script Kotlin code to execute
   * @return Running process
   */
  fun start(script: String): Process
  ```

### 2. Error Message Quality
- When kotlin not available, provide actionable message:
  - Linux/Mac: "Install via: sdkman_wrapper install kotlin"
  - Generic: Include link to kotlin installation docs
- When timeout occurs, include script snippet in error (first 100 chars)

### 3. Test Reset Guard
- Consider adding assertion in `resetForTesting()` to ensure it's only called from test code:
  ```kotlin
  @VisibleForTesting
  internal fun resetForTesting() {
    require(Thread.currentThread().stackTrace.any { it.className.contains("Test") }) {
      "resetForTesting() should only be called from test code"
    }
    synchronized(this) { instance = null }
  }
  ```

## Strengths

### 1. User Requirements Respected
- Plan honors user's explicit feature requests
- Class-based API as requested
- Both wait and non-wait APIs as requested
- Lazy init pattern as requested

### 2. File Consolidation
- Reducing from 4 files to 2 is meaningful improvement
- Nested `KotlinScriptResult` keeps related code together
- Better than original over-fragmentation

### 3. Exception Strategy Simplified
- Using `IllegalStateException` instead of custom `KotlinNotAvailableException` is good
- Follows Kotlin conventions for pre-condition failures
- Reduces unnecessary exception types

### 4. Proper Module Placement
- `asgardTestTools/jvmMain` is correct location
- Package `kotlinScript` is appropriately namespaced
- Test-specific logic correctly stays in test files

## Verdict

- [X] APPROVED WITH MINOR REVISIONS - Proceed after addressing concerns
- [ ] NEEDS REVISION - Significant rework required
- [ ] REJECTED - Fundamental issues, needs complete rethink

### Reasoning

The user has made explicit, informed decisions about features they want. My original objections were based on PARETO/YAGNI principles, but those must be balanced against user requirements. The planner has addressed the most egregious issues:

**What improved from original**:
- 4 files → 2 files (meaningful reduction)
- Custom exceptions → Standard `IllegalStateException` (simpler)
- Multiple checks → Single robust availability check (clearer)

**What remains by user choice**:
- Class vs functions (user preference)
- Lazy init (user requested)
- Dual APIs (user requested - both have valid use cases)
- Result wrapper (user requested - provides type safety)

**Remaining concerns** (addressed in Major Concerns):
1. Clarify test script necessity
2. Ensure thread-safe lazy init
3. Document API clearly

### Final Implementation Checklist

Before implementation:
- [ ] Clarify availability check approach (single `kotlin -version` check recommended)
- [ ] Implement thread-safe lazy initialization
- [ ] Add comprehensive KDoc for both APIs
- [ ] Include actionable error messages
- [ ] Add integration test guard: `enabledIf = { isIntegTestEnabled() }`

Ready to proceed with these clarifications.

## Files to Create

1. **`asgardTestTools/src/jvmMain/kotlin/com/asgard/testTools/kotlinScript/KotlinTestScriptRunner.kt`**
   - Main class with lazy init
   - Nested `KotlinScriptResult` data class
   - Both `runKotlinScript()` and `start()` methods
   - Availability check in companion object

2. **Test file updates** (no new files)
   - Import and use `KotlinTestScriptRunner.get()`
   - Replace duplicate code with shared runner
   - Keep `createLockScript()` and `waitForLockAcquired()` local

Total: 2 files (consolidated from original 4-file plan)
