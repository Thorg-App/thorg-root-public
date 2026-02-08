# Plan Review

## Executive Summary
The plan successfully identifies DRY violations and proposes extracting duplicate code to a shared library. However, the solution is significantly over-engineered for the actual use case. The plan introduces lazy initialization, state management, result wrappers, and dual APIs when current tests only need simple functions to check availability and start processes. **Recommendation: NEEDS REVISION** - simplify to deliver 80% of value with 20% of complexity.

## Critical Issues (BLOCKERS)

### 1. Unused API: `runKotlinScript()` with waiting
- **Issue**: Plan includes `runKotlinScript(script: String, timeout: Duration): KotlinScriptResult` that waits for completion
- **Impact**: Current tests start processes and interact with them during execution (via `waitForLockAcquired()`). They never wait for script completion. This API will be unused dead code.
- **Recommendation**: Remove `runKotlinScript()` and `KotlinScriptResult` entirely. Tests only need `startKotlinScript(): Process`.

### 2. YAGNI Violation: Speculative `KotlinScriptResult`
- **Issue**: Result wrapper class with stdout/stderr/exitCode is not used by any current test
- **Impact**: Adds complexity and file count without delivering value. Tests work with Process directly.
- **Recommendation**: Delete `KotlinScriptResult`. If needed later, add it then (YAGNI principle).

## Major Concerns (STRONG recommendations)

### 3. PARETO Violation: Over-engineered for 2 test files
- **Current scope**: Only 2 test files use kotlin script execution, each running 2-3 processes total
- **Proposed complexity**: 4 new files, lazy init with state tracking, dual APIs, custom exceptions, test reset mechanism
- **Why**: ROI doesn't justify complexity - a lot of machinery for very simple use case
- **Suggestion**: Use top-level functions in single file:
  ```kotlin
  // KotlinScriptRunner.kt
  fun requireKotlinAvailable() { ... }
  fun startKotlinScript(script: String): Process { ... }
  ```
  This achieves 80% of value (DRY elimination) with 20% of effort.

### 4. Lazy Initialization Complexity
- **Current approach**: Companion object with `get()`, sealed class `InitState`, caching, `resetForTesting()`
- **Why complex**: `kotlin -version` check is fast (~10ms), each test file only checks once, caching provides minimal benefit
- **Cost**: State management, thread safety concerns, test pollution risks, reset mechanism maintenance
- **Suggestion**: Either:
  - **Option A**: Just check availability when needed (simple `requireKotlinAvailable()` function)
  - **Option B**: If class needed, check in constructor without lazy caching

### 5. Double Availability Check Unclear
- **Issue**: Plan says "runs kotlin -version AND test script"
- **Why**: What does test script verify that kotlin -version doesn't?
- **Suggestion**: Clarify necessity or remove redundant check. `kotlin -version` should be sufficient.

### 6. Exception Design Overcomplicated
- **Issue**: Two custom exception types (`KotlinScriptTimeoutException`, `KotlinNotAvailableException`)
- **Why concerning**:
  - Timeout exception only needed for unused `runKotlinScript()` API
  - Pattern in codebase: `TestVerifyException` just extends `RuntimeException`, not `AsgardBaseException`
  - This is test utility code, not production code
- **Suggestion**: Use `IllegalStateException` with clear message for availability check. No custom exceptions needed.

## Simplification Opportunities (PARETO)

### Opportunity 1: Single file with top-level functions
- **Current approach**: 4 files (runner, result, 2 exceptions) with class-based API
- **Simpler alternative**:
  ```kotlin
  // Single file: asgardTestTools/src/jvmMain/kotlin/com/asgard/testTools/kotlinScript/KotlinScriptRunner.kt

  /**
   * Verifies kotlin command is available on PATH.
   * @throws IllegalStateException if kotlin not available
   */
  fun requireKotlinAvailable() {
    try {
      val process = ProcessBuilder("kotlin", "-version")
        .redirectErrorStream(true)
        .start()
      val exited = process.waitFor(10, TimeUnit.SECONDS)
      if (!exited || process.exitValue() != 0) {
        error("[kotlin] not available. On Linux/Mac: sdkman_wrapper install kotlin")
      }
    } catch (e: IllegalStateException) {
      throw e
    } catch (e: Exception) {
      error("[kotlin] not available: ${e.message}")
    }
  }

  /**
   * Starts kotlin script as subprocess.
   * @param script The kotlin code to execute
   * @return Running process
   */
  fun startKotlinScript(script: String): Process =
    ProcessBuilder("kotlin", "-e", script)
      .redirectErrorStream(true)
      .start()
  ```
- **Value**: Eliminates DRY violation, clear API, minimal code
- **Cost saved**: 3 files, lazy init, state management, unused APIs, custom exceptions

### Opportunity 2: If class preferred, minimal wrapper
- **Current approach**: Lazy singleton with state tracking
- **Simpler alternative**:
  ```kotlin
  class KotlinTestScriptRunner private constructor() {
    fun start(script: String): Process =
      ProcessBuilder("kotlin", "-e", script)
        .redirectErrorStream(true)
        .start()

    companion object {
      fun create(): KotlinTestScriptRunner {
        requireKotlinAvailable()
        return KotlinTestScriptRunner()
      }

      private fun requireKotlinAvailable() { /* check logic */ }
    }
  }
  ```
- **Value**: Still object-oriented, simple, no unused code
- **Cost saved**: Lazy caching, state tracking, reset mechanism, result wrapper, dual APIs

## Minor Suggestions (Optional improvements)

### 1. Test file updates well-scoped
- **Good**: Plan correctly keeps `createLockScript()` and `waitForLockAcquired()` in test files
- **Why good**: These are truly test-specific (lock script format, waiting for specific output)
- **Suggestion**: Document why these stay local vs what gets extracted (clarity for future maintainers)

### 2. Consider function naming
- If using top-level functions, prefix for clarity: `kotlinScriptRequireAvailable()`, `kotlinScriptStart()`
- Helps with discoverability and avoids namespace pollution
- Or use object wrapper: `KotlinScript.requireAvailable()`, `KotlinScript.start()`

## Strengths

### 1. Correctly identifies DRY violation
- Plan accurately recognizes duplicate code across two test files
- Moving to shared library is correct direction
- Scope properly limited to what's truly reusable

### 2. Keeps test-specific logic local
- `createLockScript()` and `waitForLockAcquired()` correctly stay in test files
- Shows good judgment about what's generic vs specific
- Avoids over-abstraction

### 3. Proper module placement
- `asgardTestTools` is correct location for test utilities
- `jvmMain` appropriate for JVM-specific process spawning
- Package structure `kotlinScript` is logical

### 4. Integration test guards preserved
- Plan maintains integration test enablement checks
- Recognizes kotlin availability is environmental requirement
- Proper separation of concerns

## Verdict

- [ ] APPROVED - Ready for implementation
- [ ] APPROVED WITH MINOR REVISIONS - Proceed after addressing critical issues
- [X] NEEDS REVISION - Significant rework required
- [ ] REJECTED - Fundamental issues, needs complete rethink

### Reasoning

The plan has the right goal (eliminate DRY violation) but wrong execution (significant over-engineering). The core issue: solution complexity far exceeds problem complexity.

**What works**:
- Identifying duplication
- Choosing right module/location
- Keeping test-specific code local

**What needs fixing**:
- Remove unused APIs (`runKotlinScript()` with wait, `KotlinScriptResult`)
- Eliminate unnecessary complexity (lazy init, state tracking, dual APIs)
- Apply PARETO principle - simple solution delivers 80% value
- Follow KISS - straightforward is better than clever
- Honor YAGNI - don't build for imagined future needs

**Recommended path forward**:
1. Start with Simplification Opportunity #1 (single file, top-level functions)
2. Deliver working solution that eliminates duplication
3. Add complexity only if real needs emerge (not speculation)

This aligns with project principles: "Simple is GOOD, complex is BAD" and "Apply Pareto's Principle (80/20)".

### Files to Create (Revised)
1. `asgardTestTools/src/jvmMain/kotlin/com/asgard/testTools/kotlinScript/KotlinScriptRunner.kt` - Top-level functions only

### Test File Updates (Same)
- Replace `requireKotlinAvailable()` calls with `com.asgard.testTools.kotlinScript.requireKotlinAvailable()`
- Replace `runKotlinScript()` calls with `com.asgard.testTools.kotlinScript.startKotlinScript()`
- Keep `createLockScript()` and `waitForLockAcquired()` in test files
