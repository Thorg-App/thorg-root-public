# Private Context: Plan Reviewer for refactor-test-out-manager

## Review Date
2026-01-13

## Analysis Summary

### Code Review Performed
Analyzed the following source files:
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/for_tests/testout/TestOutManager.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/for_tests/testout/impl/TestOutManagerStaticWrapImpl.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/for_tests/testout/TestOutManagerStatic.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/for_tests/testout/OutLinesAccumulator.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/sink/core/console/AlmostDevNullOut.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardTestTools/src/jvmTest/kotlin/com/asgard/testTools/AsgardDescribeSpecInActionIntegTest.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/AsgardDescribeSpec.kt`

### Key Observations

1. **Current Circular Pattern**: `TestOutManagerStatic.getInstance()` returns `TestOutManager.standard()` which creates `TestOutManagerStaticWrapImpl` which delegates to `TestOutManagerStatic`. This is a smell that needs cleaning.

2. **TestOutManagerStaticWrapImpl has custom logic**: The `createMessageForOffendingLinesBreachDumpsLogs` method is implemented in `TestOutManagerStaticWrapImpl` but NOT in `TestOutManagerStatic`. This is interface method that any implementation must provide.

3. **Thread Safety**: `OutLinesAccumulator` already uses `MutableSynchronizedList` - thread safe. `AlmostDevNullOutFactory.logLevelProvider` is mutable but only accessed via synchronized methods.

4. **Test Coverage**: `AsgardDescribeSpec` uses `testOutManager.createMessageForOffendingLinesBreachDumpsLogs` in `verifyLogErrorsIfConfiguredForIt` - this is already tested indirectly.

### My Recommendations (Detailed)

#### Clean Architecture After Refactor:
```kotlin
// TestOutManager.kt
interface TestOutManager {
  companion object {
    fun standard(): TestOutManager = TestOutManagerStatic.instance
  }
  // ... interface methods
}

// TestOutManagerStatic.kt
class TestOutManagerStatic {
  companion object {
    val instance: TestOutManagerImpl by lazy {
      TestOutManagerImpl(
        outLinesAccumulator = OutLinesAccumulator(),
        defaultLogLevelProvider = LogLevelProvider.DEBUG
      )
    }

    // Backward compat static methods delegate to instance
    val testOutFactory: OutFactory get() = instance.outFactory
    suspend fun accumulatedLines() = instance.accumulatedLines()
    // ... etc
  }
}

// TestOutManagerImpl.kt
class TestOutManagerImpl(
  private val outLinesAccumulator: OutLinesAccumulator,
  private val defaultLogLevelProvider: LogLevelProvider,
) : TestOutManager {
  // All logic here
}

// TestOutManagerStaticWrapImpl.kt - DELETE
```

### If Planner Pushes Back

If they insist on keeping `TestOutManagerStaticWrapImpl`:
- Ask: What is the VALUE of having this wrapper?
- It literally just delegates to the static - no additional logic except `createMessageForOffendingLinesBreachDumpsLogs` which is an interface method anyway.
- PARETO: Does keeping it provide 80% of some benefit? No - it provides 0% benefit.

### Notes for Future Reviews

- Check if `linesAtOrAbove` implementation in `TestOutManagerStaticWrapImpl` (line 31) should delegate to static or is correct to filter locally.
- The `AsgardDescribeSpecConfig` already has `testOutManager` parameter defaulting to `TestOutManager.standard()` - this is good for DI.
