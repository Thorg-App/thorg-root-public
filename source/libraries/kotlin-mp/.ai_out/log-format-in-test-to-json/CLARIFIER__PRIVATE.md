# CLARIFIER Private State: Log Format in Test to JSON

## Investigation Summary

### Key Files Examined

1. **Test Infrastructure**
   - `/asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/AsgardDescribeSpec.kt`
   - `/asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/for_tests/testout/TestOutManager.kt`
   - `/asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/for_tests/testout/TestOutManagerStatic.kt`
   - `/asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/for_tests/testout/impl/TestOutManagerImpl.kt`

2. **Output Formatting**
   - `/asgardCore/src/commonMain/kotlin/com/asgard/core/out/sink/core/console/AlmostDevNullOut.kt`
   - `/asgardCore/src/commonMain/kotlin/com/asgard/core/out/sink/core/console/util/ConsoleOutUtils.kt`
   - `/asgardCore/src/commonMain/kotlin/com/asgard/core/out/data/OutDataLine.kt`
   - `/asgardCore/src/commonMain/kotlin/com/asgard/core/out/data/LogLine.kt`

3. **Production Sinks**
   - `/asgardCore/src/commonMain/kotlin/com/asgard/core/out/sink/core/file/SimpleFileJsonSink.kt`
   - `/asgardCore/src/commonMain/kotlin/com/asgard/core/out/sink/core/console/LogSinkSTDOUT.kt`

### Architecture Understanding

```
AsgardDescribeSpec
  └─> testOutManager (TestOutManagerStatic.getInstance())
      └─> outFactory (AlmostDevNullOutFactory)
          ├─> logLevelProvider
          ├─> outConsumers: [OutLinesAccumulator] ← accumulates OutDataLine objects
          └─> sink: AlmostDevNullOut ← console output during tests
              └─> uses ConsoleOutUtils.formatMessage() ← PLAIN STRING FORMAT
```

When tests fail:
```
TestOutManagerStatic.dumpAccumulatedLinesToFile()
  └─> lines.map { it.toJson() } ← ALREADY JSON FORMAT
      └─> OutDataLine.toJson()
          └─> LogLine.fromOutDataLine(this).toJson() ← Uses kotlinx.serialization
```

### Format Comparison

**Current Console (Plain String):**
- Format: `[elapsed=123ms][thread][class][level][timestamp] message {values}`
- Colored via ANSI codes
- Human-readable
- Used by: `AlmostDevNullOut` via `ConsoleOutUtils.formatMessage()`

**Production File (JSON):**
- Format: Single-line JSON with all structured fields
- No colors (file output)
- Machine-parsable
- Used by: `SimpleFileJsonSink` via `OutDataLine.toJson()`

**Test Dump Files (JSON):**
- Format: JSONL (JSON Lines)
- Same as production file format
- Already implemented via `OutDataLine.toJson()`

### Potential Implementation Approach

If we need to change console output to JSON:

**Option 1: Replace formatter in AlmostDevNullOut**
```kotlin
// In AlmostDevNullOut.logImpl()
// Currently: printlnToErrorOut(ConsoleOutUtils.formatMessage(outDataLine))
// Change to: printlnToErrorOut(outDataLine.toJson())
```

**Option 2: Make it configurable**
```kotlin
class AlmostDevNullOut(
  private val formatter: (OutDataLine) -> String = ConsoleOutUtils::formatMessage
) : LogSink {
  override suspend fun logImpl(outDataLine: OutDataLine) {
    if (actuallyLogToConsoleLogLevelProvider.shouldWeLog(...)) {
      printlnToErrorOut(formatter(outDataLine))
    }
  }
}
```

**Option 3: Create new sink type**
```kotlin
class JsonConsoleLogSink : LogSink {
  override suspend fun logImpl(outDataLine: OutDataLine) {
    println(outDataLine.toJson())
  }
}
```

### Ambiguities to Resolve

1. **Target of change**: Console output, file dumps, or both?
2. **JSON format**: Single-line or pretty-printed for console?
3. **Coloring**: Keep ANSI colors or pure JSON?
4. **Scope**: Only test output or also production console output?

### Notes

- The JSON serialization infrastructure already exists and works well
- The change is likely small (swapping formatter function)
- Main decision is WHAT to change and HOW to format it
- Need to consider developer experience (readability vs parsability)
