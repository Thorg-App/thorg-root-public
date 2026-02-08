# Private Context: refactor-test-out-manager (Implementation Planner)

## Analysis Notes

### Current State Analysis

**TestOutManagerStatic** (companion object):
- `CACHED_LAST_DUMPED_OUT_FILE` - static file path constant
- `DEFAULT_LOG_LEVEL_PROVIDER` - LogLevelProvider.DEBUG
- `outLinesAccumulator` - OutLinesAccumulator instance
- `testOutFactory` - AlmostDevNullOutFactory with the accumulator

Methods in companion:
- `accumulatedLines()` - delegates to accumulator
- `clearAccumulatedLines()` - delegates to accumulator
- `verifyNoLinesAtOrAbove(logLevel)` - checks and throws AsgardVerifyException
- `dumpAccumulatedLinesToTmpFile()` - creates temp file and calls dumpAccumulatedLinesToFile
- `dumpAccumulatedLinesToFile(dstFile)` - writes lines to file, copies to cached last
- `overwriteLastDumped(dumpedFile)` - private helper
- `getInstance()` - returns TestOutManager.standard()
- `anyLinesAtOrAbove(logLevel)` - public wrapper
- `anyLinesAtOrAboveImpl(logLevel)` - private impl
- `overrideLogLevelProvider(logLevelProvider)` - sets on factory
- `resetLogLevelProvider()` - resets to default

**TestOutManagerStaticWrapImpl**:
- Implements `TestOutManager`
- Delegates all calls to `TestOutManagerStatic`
- Has one extra method impl: `createMessageForOffendingLinesBreachDumpsLogs` which is NOT in Static

### Key Insight: createMessageForOffendingLinesBreachDumpsLogs

This method is defined in `TestOutManager` interface but implemented only in `TestOutManagerStaticWrapImpl`, not in `TestOutManagerStatic`. When moving to `TestOutManagerImpl`, this method must be implemented there.

### Thread Safety Consideration

- `OutLinesAccumulator` is marked `@ThreadSafe` and uses `MutableSynchronizedList`
- The static instance pattern is thread-safe for reads after initialization
- No concerns with current approach

### Test Pattern for Auto-Fail

Looking at `AsgardDescribeSpec`:
```kotlin
private suspend fun verifyLogErrorsIfConfiguredForIt(spec: Spec) {
  if (config.afterTestLogLevelVerifyConfig is AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove) {
    val logLevel = config.afterTestLogLevelVerifyConfig.autoVerifyNoOutLinesAtOrAbove!!
    if (testOutManager.anyLinesAtOrAbove(logLevel)) {
      throw AssertionError(
        testOutManager.createMessageForOffendingLinesBreachDumpsLogs(logLevel),
      )
    }
  }
}
```

The auto-fail happens via `verifyLogErrorsIfConfiguredForIt` which is called from `AsgardPostAfterSpecAction`.

For testing, we can:
1. Create a simple test that logs an error
2. Verify `anyLinesAtOrAbove(LogLevel.ERROR)` returns true
3. Verify `verifyNoLinesAtOrAbove(LogLevel.ERROR)` throws

### Implementation Details for TestOutManagerImpl

```kotlin
class TestOutManagerImpl : TestOutManager {
  companion object {
    val CACHED_LAST_DUMPED_OUT_FILE = ...
    private val DEFAULT_LOG_LEVEL_PROVIDER = LogLevelProvider.DEBUG
  }

  private val outLinesAccumulator = OutLinesAccumulator()

  override val testOutFactory = AlmostDevNullOutFactory(
    logLevelProvider = DEFAULT_LOG_LEVEL_PROVIDER,
    outConsumers = listOf(outLinesAccumulator),
  )

  // ... implement all interface methods
}
```

### TestOutManagerStatic After Refactor

```kotlin
class TestOutManagerStatic {
  companion object {
    // Keep for backward compat - references impl companion
    val CACHED_LAST_DUMPED_OUT_FILE = TestOutManagerImpl.CACHED_LAST_DUMPED_OUT_FILE

    private val instance = TestOutManagerImpl()

    val testOutFactory get() = instance.outFactory

    suspend fun accumulatedLines() = instance.accumulatedLines()
    // ... delegate all methods to instance
  }
}
```

## Session State

- [x] Read all relevant source files
- [x] Understood current architecture
- [x] Identified key insight about createMessageForOffendingLinesBreachDumpsLogs
- [x] Created implementation plan
- [x] Created public context
- [x] Created private context
