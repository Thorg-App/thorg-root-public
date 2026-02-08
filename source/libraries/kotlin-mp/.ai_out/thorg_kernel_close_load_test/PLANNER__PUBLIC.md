# Implementation Plan: ThorgKernelCloseLoadTest

## Overview

This plan details the implementation of `ThorgKernelCloseLoadTest`, a load test that validates ThorgKernel's ability to handle repeated open/close cycles with pending indexing work. The test will stress-test the kernel close mechanism by closing the kernel while it has unprocessed file changes, ensuring proper cleanup and state management.

## FEEDBACK RESPONSE

The PLAN_REVIEWER provided 4 recommendations, all of which I have **ACCEPTED**:

### 1. ADD Thread Count Verification (IMPORTANT) - ACCEPTED
**Reviewer's concern**: Missing thread count verification is a significant gap for a 100-iteration close/open test. Thread leaks are a PRIMARY concern.

**My evaluation**: The reviewer is absolutely correct. My original KISS reasoning was flawed - KISS doesn't mean "skip important validations." Thread verification is:
- ~15 lines of code (already written in ThorgKernelCloseIntegTest - just copy it)
- Catches thread pool leaks, executor leaks, worker thread leaks
- Clear PARETO win: high value, minimal effort

**Change**: Added thread count verification before/after loop, copying pattern from ThorgKernelCloseIntegTest.

### 2. CHANGE Log Level from WARN to DATA_ERROR (IMPORTANT) - ACCEPTED
**Reviewer's concern**: Should use `LogLevel.DATA_ERROR` instead of `LogLevel.WARN` to match NoteBatchCreateSearchLoadTest pattern.

**My evaluation**: Correct. NoteBatchCreateSearchLoadTest (the most similar load test) uses DATA_ERROR. DATA_ERROR is specifically for data processing issues, highly relevant when processing 200 notes per iteration.

**Change**: Changed all `verifyNoOutLinesAtOrAbove(LogLevel.WARN)` to `verifyNoOutLinesAtOrAbove(LogLevel.DATA_ERROR)`.

### 3. ADD Performance Tracking (MINOR) - ACCEPTED
**Reviewer's concern**: No basis for "< 10 minutes" estimate, no performance regression detection.

**My evaluation**: Stopwatch tracking is ~3 lines, provides useful data, helps detect regressions. Clear PARETO win.

**Change**: Added Stopwatch to track total test duration.

### 4. ADD Summary Logging (MINOR) - ACCEPTED
**Reviewer's concern**: Test output could be more informative.

**My evaluation**: One line of code, improves observability, no downside.

**Change**: Added summary logging at test completion.

### Questions Resolution
My three original questions to the human were all answered by the reviewer's feedback:
1. **Thread count verification?** YES - see recommendation #1
2. **Configurable counts?** Hardcoded is fine (reviewer agreed)
3. **Check DATA_ERROR?** YES - see recommendation #2

## Requirements Summary

The test must:
1. Run a configurable number of iterations (start with 100)
2. Each iteration operates on a workspace with configurable notes (start with 200)
3. Per iteration:
   - Modify 1 note with UUID, await settling, verify search
   - Modify ALL notes with UUIDs (without settling)
   - Close kernel (blocking call should handle pending work)
   - Check logs for errors/warnings
   - Restart on SAME workspace
4. Post-test: Final log verification + thread count verification + performance summary

## High-Level Approach

### Key Design Decisions

**1. Use AsgardDescribeSpec (NOT ThorgKernelDescribeSpec)**
- ThorgKernelDescribeSpec auto-manages kernel lifecycle in beforeSpec/afterSpec
- We need manual control to create/close kernel 100 times in the test loop
- Pattern matches ThorgKernelCloseIntegTest which has the same requirement

**2. Create Workspace Once, Reuse Across Iterations**
- Create workspace with 200 notes ONCE before the loop
- Each iteration: start kernel on same workspace, modify notes, close, repeat
- This tests the critical scenario: reopening on workspace with previous modifications

**3. Simple Configuration (KISS Principle)**
- Start with hardcoded values: 100 iterations, 200 notes
- Can extract to SLA config object later if needed (following ThorgSLA pattern)
- Avoids premature configuration complexity

**4. Thread Count Verification (Resource Leak Detection)**
- Track thread count before/after test
- Pattern from ThorgKernelCloseIntegTest
- Essential for validating close() properly releases resources

**5. Performance Tracking**
- Use Stopwatch to track total test duration
- Log summary at completion
- Provides data for performance regression detection

## Test Structure

### File Location
```
thorgCore/src/jvmTest/kotlin/com/thorg/core/orchestration/ThorgKernelCloseLoadTest.kt
```

### Class Structure
```kotlin
@OptIn(ExperimentalKotest::class)
class ThorgKernelCloseLoadTest : AsgardDescribeSpec({
  val out = outFactory.getOutForClass(ThorgKernelCloseLoadTest::class)
  
  describe("ThorgKernelCloseLoadTest").config(enabledIf = { isLoadTestEnabled() }) {
    it("should handle repeated kernel close/open cycles with pending work") {
      // Test implementation
    }
  }
}, AsgardDescribeSpecConfig.FOR_LOAD_TEST) {
  companion object {
    // Thread verification methods copied from ThorgKernelCloseIntegTest
    private fun getActiveNonDaemonThreadCount(): Int { /* ... */ }
    private fun getSuspiciousThreads(): List<String> { /* ... */ }
  }
}
```

### Why AsgardDescribeSpec?
- Manual kernel lifecycle management needed
- Access to `verifyNoOutLinesAtOrAbove(LogLevel.DATA_ERROR)` for log checking
- Pattern from ThorgKernelCloseIntegTest

## Implementation Details

### Phase 0: Thread Count Baseline (Before Loop)

```kotlin
// STEP 0: Record initial thread count for leak detection
val initialThreadCount = getActiveNonDaemonThreadCount()
out.info(
  "thread_count_baseline",
  Val(initialThreadCount, ValType.COUNT)
)
```

### Phase 1: Workspace Setup (Before Loop)

```kotlin
// STEP 1: Create workspace with 200 notes ONCE
val workspaceResponse = TestWorkspaceCreator.instance()
  .createNewWorkspaceWith1VaultPopulated(
    "ThorgKernelCloseLoadTest",
    howManyNotes = 200
  )
val directoryWorkspace = workspaceResponse.workspace
val vault = workspaceResponse.workspace.vaults.first()
```

### Phase 2: Performance Tracking Setup (Before Loop)

```kotlin
// STEP 2: Start performance tracking
val stopwatch = Stopwatch().start()
```

### Phase 3: Iteration Loop

```kotlin
val howManyIterations = 100

repeat(howManyIterations) { iteration ->
  out.info(
    "iteration_start", 
    Val(iteration + 1, ValType.COUNT),
    Val(howManyIterations, ValType.COUNT)
  )
  
  // STEP 3: Start kernel on the workspace
  val kernel = ThorgKernelTestSetup.startKernelWaitFor(
    directoryWorkspace,
    listOf(WorkspaceStateMarker.SearchIsReady)
  )
  
  try {
    // STEP 4: Modify 1 note, await settling, search verify
    // STEP 5: Modify all 200 notes (no settling)
    // STEP 6: Close kernel (blocking, handles pending work internally)
  } finally {
    if (kernel is Closeable) kernel.close()
  }
  
  // STEP 7: Check logs after close
  verifyNoOutLinesAtOrAbove(LogLevel.DATA_ERROR)
}
```

### Phase 4: Single Note Modification with Verification

```kotlin
// STEP 4: Modify 1 note with UUID, await settling, search verify
val testUuid = uuidFactory().randomUUID().toString()
val firstNote = vault.listFiles().first { 
  it.extension == ".md" && it.name != "root.md" 
}

// Append UUID to note content
firstNote.appendText("\n\n$testUuid")

// Emit file change event manually
kernel.fileChangesEventEmitter.emitFileModified(firstNote)

// Wait for kernel to settle
kernel.awaitZeroOutstandingEventsWithoutDelay()

// Verify search finds the UUID
val searchResults = kernel.search(testUuid)
searchResults.size shouldBe 1
```

### Phase 5: Bulk Note Modification (No Settling)

```kotlin
// STEP 5: Modify all 200 notes with UUIDs (no settling)
val notesToModify = vault.listFiles().filter { 
  it.extension == ".md" && it.name != "root.md" 
}

notesToModify.forEach { noteFile ->
  val bulkUuid = uuidFactory().randomUUID().toString()
  noteFile.appendText("\n\n$bulkUuid")
  kernel.fileChangesEventEmitter.emitFileModified(noteFile)
}

// DO NOT await settling - this is the key test
// Close should handle pending indexing work
```

### Phase 6: Kernel Close

```kotlin
// STEP 6: Close kernel (blocking call should await completion)
kernel.close()

// close() is blocking and should:
// - Process all pending file change events
// - Complete all indexing operations
// - Clean up resources properly
// - Return only when fully closed
```

### Phase 7: Post-Loop Verification

```kotlin
// STEP 8: Stop performance tracking
val elapsed = stopwatch.elapsed()

// STEP 9: Verify thread count hasn't increased (no leaks)
val finalThreadCount = getActiveNonDaemonThreadCount()
val threadIncrease = finalThreadCount - initialThreadCount
if (threadIncrease > 0) {
  val suspiciousThreads = getSuspiciousThreads()
  throw AssertionError(
    "Thread leak detected: increased by $threadIncrease. " +
    "Initial: $initialThreadCount, Final: $finalThreadCount. " +
    "Suspicious threads: $suspiciousThreads"
  )
}

// STEP 10: Final log verification
verifyNoOutLinesAtOrAbove(LogLevel.DATA_ERROR)

// STEP 11: Summary logging
out.infoHighlight(
  "test_completed",
  Val(howManyIterations, ValType.COUNT),
  Val(HOW_MANY_NOTES, ValType.COUNT),
  Val(elapsed.toString(), ValType.DURATION)
)
```

## Testing Verification Approach

### 1. Functional Correctness
- Single note modification + search verifies indexing works
- Repeated cycles verify no state corruption

### 2. Resource Management
- **Thread count verification**: Catches thread pool/executor leaks
- **Log checks**: Verify no errors during close (LogLevel.DATA_ERROR and above)
- close() must handle cleanup internally

### 3. Race Condition Testing
- Closing with pending work is the core race condition test
- close() must properly await all pending operations
- Log verification confirms no issues

### 4. Performance Tracking
- Stopwatch measures total test duration
- Summary logging provides performance baseline
- Helps detect regressions over time

### 5. No Blind Delays (Per CLAUDE.md)
- Use `awaitZeroOutstandingEventsWithoutDelay()` for settling
- close() is blocking by design
- No `delay()` calls for synchronization

## Error Handling

### Expected Behavior
- close() should complete successfully even with pending work
- No DATA_ERROR/ERROR/FATAL logs should appear
- Each iteration should start clean on the same workspace
- Thread count should not increase across iterations

### Failure Scenarios
1. **Log errors found**: Test fails immediately with clear message
2. **Search doesn't find UUID**: Indicates indexing broken
3. **close() throws exception**: Indicates cleanup issue
4. **Timeout on awaiting**: Indicates settling mechanism broken
5. **Thread count increased**: Indicates resource leak (thread pool, executor, worker threads)

## Configuration

### Load Test Enablement
```kotlin
describe("ThorgKernelCloseLoadTest").config(enabledIf = { isLoadTestEnabled() })
```

Requires environment variable:
```bash
export ASGARD_RUN_LOAD_INTEG_TESTS=true
```

### Configurable Parameters (Hardcoded Initially)
```kotlin
private const val HOW_MANY_ITERATIONS = 100
private const val HOW_MANY_NOTES = 200
```

Can be extracted to SLA config later if needed.

## Dependencies and Imports

### Key Imports
```kotlin
import com.asgard.core.util.uuidFactory
import com.asgard.core.util.Stopwatch
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.asgard.testTools.isLoadTestEnabled
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.TestWorkspaceCreator
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import java.io.Closeable
```

## Testing the Test

### Manual Verification Steps
1. Run with small numbers first (5 iterations, 20 notes) for quick feedback
2. Verify logs are checked correctly by introducing intentional error
3. Verify thread count check works by introducing intentional thread leak
4. Run full test (100 iterations, 200 notes) to validate performance
5. Monitor memory/threads during execution

### Success Criteria
- All 100 iterations complete without errors
- No DATA_ERROR/ERROR/FATAL logs
- Search verification passes in each iteration
- Thread count unchanged (no resource leaks)
- Test completes in reasonable time
- Performance summary logged at completion

## References

### Existing Tests to Follow
1. **ThorgKernelCloseIntegTest** - Close/restart pattern + thread count verification
2. **NoteBatchCreateSearchLoadTest** - Load test structure + DATA_ERROR log checking
3. **NotesAddModifyDeleteWithSettlingAfterEachStepEnduranceTest** - Iteration pattern + Stopwatch usage

### Key Utilities
1. **ThorgKernelTestSetup** - Kernel creation
2. **TestWorkspaceCreator** - Workspace creation
3. **ThorgKernelForTests** - Test kernel interface
4. **AsgardDescribeSpec** - Test base class with log verification
5. **Stopwatch** - Performance tracking

---

## Implementation Checklist

- [ ] Create ThorgKernelCloseLoadTest.kt in thorgCore/src/jvmTest/kotlin/com/thorg/core/orchestration/
- [ ] Extend AsgardDescribeSpec with FOR_LOAD_TEST config
- [ ] Add isLoadTestEnabled() config to describe block
- [ ] Add companion object with thread verification methods from ThorgKernelCloseIntegTest
- [ ] Record initial thread count before loop
- [ ] Create workspace with 200 notes (outside loop)
- [ ] Start Stopwatch for performance tracking
- [ ] Implement iteration loop (100 times)
- [ ] Add single note modification + search verification
- [ ] Add bulk note modification (all 200 notes)
- [ ] Call kernel.close() without awaiting settling
- [ ] Add log verification (DATA_ERROR level) after each iteration
- [ ] Add thread count verification after loop
- [ ] Add final log verification after all iterations
- [ ] Add summary logging with iteration count, note count, and elapsed time
- [ ] Test with small numbers first (5 iterations, 20 notes)
- [ ] Run full test and verify completion

## PLANNER SIGNALS: READY

All reviewer feedback has been evaluated and incorporated. The plan is now complete and ready for implementation.
