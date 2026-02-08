# Implementation Plan: Add PID to Server Log Output

## Overview

Add Process ID (PID) to server log output to distinguish between multiple Thorg server instances that might be running simultaneously for the same workspace. This will help identify log intertwining issues during debugging.

**Field name in logs**: `pid` (type: `Long`)

## Changes Required

### 1. Create PIDGetter Singleton Infrastructure

Following the ThreadInfo pattern, create expect/actual functions for accessing PIDGetter as an eager singleton.

#### 1.1 Create Common Interface File

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/platform/pidGetter.kt`

**Action**: Create new file

**Content**:
```kotlin
package com.asgard.core.platform

/**
 * Returns the singleton instance of [PIDGetter].
 *
 * This is an eager singleton created at module initialization time,
 * making it available before any dependency injection frameworks start.
 *
 * Similar to [com.asgard.core.out.threadInfoProvider].
 */
expect fun pidGetter(): PIDGetter
```

#### 1.2 Create JVM Implementation File

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/jvmMain/kotlin/com/asgard/core/platform/pidGetter.jvm.kt`

**Action**: Create new file

**Content**:
```kotlin
package com.asgard.core.platform

/**
 * Eager singleton instance of PIDGetter for JVM platform.
 *
 * Created at module initialization time to ensure PID is available
 * before dependency injection frameworks (like Micronaut) start.
 */
private val pidGetterInstance: PIDGetter = PIDGetterJVM()

/**
 * Returns the singleton PIDGetter instance.
 *
 * The PID is cached after the first call to [PIDGetter.getPID],
 * making subsequent calls very cheap.
 */
actual fun pidGetter(): PIDGetter = pidGetterInstance
```

### 2. Update Data Models

#### 2.1 Add PID to OutDataLine

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/data/OutDataLine.kt`

**Action**: Modify data class

**Change**:
Add `pid` field to the data class constructor (after `threadInfo`, before `requestId`):

```kotlin
data class OutDataLine(
  val sequenceMetadata: SequenceMetadata,
  val clazz: String,
  val logLevel: LogLevel,
  val message: String,
  val values: List<Val>,
  val threadInfo: ThreadInfo? = null,
  val pid: Long,  // ADD THIS LINE
  val requestId: RequestId? = null,
) : AsgardSerializable,
  Comparable<OutDataLine> {
```

**Rationale**: PID is process-level metadata, positioned near threadInfo which is thread-level metadata.

#### 2.2 Add PID to LogLine

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/data/LogLine.kt`

**Actions**:
1. Add field to data class
2. Update `fromOutDataLine()` method

**Changes**:

Add field after `threadInfo` (around line 53):
```kotlin
@Serializable
data class LogLine(
  val level: String,
  @SerialName("log_level")
  val logLevel: String,
  val clazz: String?,
  val message: String,
  val values: List<SerializableVal>,
  val sequenceNum: Long?,
  @Contextual val timestamp: Instant,
  @EncodeDefault
  val origin: String = "server",
  val reqId: RequestId? = null,
  @SerialName("thread")
  val threadInfo: ThreadInfo? = null,
  val pid: Long,  // ADD THIS LINE
) : AsgardSerializable {
```

Update `fromOutDataLine()` method (around line 73):
```kotlin
fun fromOutDataLine(outDataLine: OutDataLine) =
  LogLine(
    level = outDataLine.logLevel.simplifiedLogLevel.name.lowercase(),
    logLevel = outDataLine.logLevel.name.lowercase(),
    clazz = outDataLine.clazz,
    message = outDataLine.message,
    values = outDataLine.values.map { it.toSerializableVal() },
    sequenceNum = outDataLine.sequenceMetadata.sequenceNumBackend,
    timestamp = outDataLine.sequenceMetadata.timestamp,
    reqId = outDataLine.requestId,
    threadInfo = outDataLine.threadInfo,
    pid = outDataLine.pid,  // ADD THIS LINE
  )
```

### 3. Capture PID in OutDataLineBuilder

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/OutDataLineBuilder.kt`

**Actions**:
1. Add import
2. Get PID early in `buildOutDataLine()`
3. Pass PID to OutDataLine constructor

**Changes**:

Add import at top (after existing imports):
```kotlin
import com.asgard.core.platform.pidGetter
```

Modify `buildOutDataLine()` method (around line 33):
```kotlin
override suspend fun buildOutDataLine(outInput: OutInput): OutDataLine {
  // Get the log sequence number & timestamp as early as possible in the function.
  //
  // Get PID early too - it's cached after first call so this is cheap
  val pid = pidGetter().getPID()

  // While we know we will re-assign this, when I benchmarked clock.now()
  // it showed to be about 100nanoseconds, so deeming worth it to avoid !! operator.
  var logTimestamp = clock.now()
  val sequenceNumBackend =
    sequenceNumBackendCounter.getAndUpdate { prev: Long ->
      // We re-assign timestamp here so that the timestamps order always aligns
      // with the log sequence number order, even when logging is under heavy load
      // from multiple threads. Without this, there are rare cases where the
      // timestamps and sequence numbers appear out of sync under heavy load.
      // And when inspecting such logs, (example induced by race condition testing)
      // it takes on additional cognitive load to process out of sync sequence
      // numbers and timestamps.
      logTimestamp = clock.now()

      prev + 1
    }
  val sequenceMetadata =
    OutDataLine.SequenceMetadata(
      logTimestamp,
      sequenceNumBackend,
    )

  // Read request ID from coroutine context (null if not set)
  val requestId = getCurrentRequestId()

  val outDataLine =
    OutDataLine(
      sequenceMetadata,
      outInput.clazz ?: classHoldingOut.simpleName ?: "",
      outInput.logLevel,
      outInput.message,
      outInput.values,
      outInput.threadInfo ?: threadInfoProvider.getThreadInfo(),
      pid,  // ADD THIS PARAMETER
      requestId,  // Auto-populated from coroutine context
    )
  return outDataLine
}
```

### 4. Remove Micronaut PIDGetterFactory

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/micronaut/ServerThorgAppFactory.kt`

**Action**: Delete lines 125-129

**Remove**:
```kotlin
@Factory
class PIDGetterFactory {
  @Singleton
  fun pidGetter(): PIDGetter = PIDGetterJVM()
}
```

**Rationale**: PIDGetter is now an eager singleton accessed via `pidGetter()` function, not via Micronaut dependency injection.

## Implementation Order

1. **Step 1**: Create pidGetter infrastructure (files 1.1 and 1.2)
   - Creates the singleton accessor pattern
   - No breaking changes, purely additive

2. **Step 2**: Update OutDataLine (file 2.1)
   - Add `pid` field to data class
   - Breaking change for any code creating OutDataLine directly

3. **Step 3**: Update LogLine (file 2.2)
   - Add `pid` field
   - Update `fromOutDataLine()` to pass pid
   - Breaking change for serialization (but handled gracefully by kotlinx.serialization)

4. **Step 4**: Update OutDataLineBuilder (file 3)
   - Capture PID and pass to OutDataLine constructor
   - Completes the data flow

5. **Step 5**: Remove PIDGetterFactory (file 4)
   - Clean up old Micronaut factory
   - Must be done after OutDataLineBuilder uses new pidGetter()

**Why this order**: Build up from foundation (singleton) → data models → usage → cleanup

## Testing Strategy

### Unit Tests

1. **Test PIDGetter Singleton**:
   - File: Create new test in `asgardCore/src/jvmTest/kotlin/com/asgard/core/platform/PIDGetterTest.kt`
   - Verify: `pidGetter()` returns same instance on multiple calls
   - Verify: `getPID()` returns valid PID (> 0)
   - Verify: `getPID()` is cached (same value on repeated calls)

2. **Test OutDataLine with PID**:
   - File: Update existing tests in `asgardCore` if they create OutDataLine
   - Verify: OutDataLine can be created with pid field
   - Verify: pid field is accessible

3. **Test LogLine Serialization**:
   - File: Update/create tests in `asgardCore/src/commonTest` or `jvmTest`
   - Verify: LogLine serializes with `pid` field
   - Verify: LogLine.fromOutDataLine() correctly copies pid
   - Verify: Deserializing old LogLine JSON without `pid` doesn't break (kotlinx.serialization handles this)

### Integration Tests

1. **Test OutDataLineBuilder**:
   - Use existing test infrastructure (`TestOutManager` or similar)
   - Create log message
   - Verify: Resulting OutDataLine contains valid PID
   - Verify: PID matches current process PID

2. **Test Full Logging Flow**:
   - Create OutFactory
   - Get Out instance
   - Log a message
   - Verify: Serialized LogLine JSON contains `"pid":` field with valid number

### Manual Verification

1. **Run Thorg Server**:
   ```bash
   # From kotlin-mp directory
   # Start server with logging enabled
   ```

2. **Check Log Output**:
   ```bash
   # View logs (adjust path as needed)
   tail -f <workspace>/.thorg/tmp/logs/server_logs*.jsonl | jq -c
   ```

3. **Verify**:
   - Each log line contains `"pid":<number>`
   - PID value is consistent across all log lines
   - PID matches actual server process ID (can verify with `ps` command)

### Edge Cases to Test

1. **Multiple Processes**:
   - Start two server instances (different workspaces)
   - Verify: Each has different PID in logs

2. **First Call Performance**:
   - Verify: First call to `getPID()` is reasonably fast
   - Verify: Subsequent calls are very fast (cached)

3. **Thread Safety**:
   - Log from multiple threads simultaneously
   - Verify: All get same PID
   - Verify: No crashes or exceptions

## Rollout Considerations

### Breaking Changes

**OutDataLine Constructor**:
- Adding non-optional `pid` parameter breaks existing code creating OutDataLine directly
- **Impact**: Low - OutDataLine is typically created only by OutDataLineBuilder
- **Mitigation**: Fix any compilation errors by providing PID value

**LogLine Serialization**:
- Adding `pid` field changes JSON structure
- **Impact**: Minimal - kotlinx.serialization handles missing fields gracefully when deserializing old logs
- **Mitigation**: None needed - backward compatible for reading, forward compatible for writing

### Backward Compatibility

**Reading Old Logs**:
- Old log files without `pid` field can still be read
- kotlinx.serialization will use default value or null (depending on field definition)
- If needed, can make field nullable with default: `val pid: Long? = null`

**Decision**: Start with non-nullable `Long` since this is a server-only feature and logs are typically not shared across versions. Can make nullable later if needed.

## Success Criteria

1. ✅ Server logs contain `pid` field in every LogLine
2. ✅ PID value is correct (matches actual process ID)
3. ✅ PID value is consistent across all logs from same process
4. ✅ No performance regression in logging
5. ✅ All existing tests pass
6. ✅ New tests verify PID functionality
7. ✅ Can distinguish logs from multiple server instances

## Rollback Plan

If issues arise:
1. Revert commits in reverse order
2. Restore PIDGetterFactory to Micronaut factory file
3. Remove `pid` field from LogLine and OutDataLine
4. Remove pidGetter singleton files

Changes are isolated and straightforward to revert.

## Future Enhancements

1. **Platform Support**: Add iOS and JS implementations of pidGetter()
2. **Process Name**: Consider adding process name alongside PID
3. **Parent PID**: Consider adding parent process ID for debugging spawned processes
4. **Log Filtering**: Add log analysis tools that filter/group by PID

## References

- **Similar Pattern**: ThreadInfo implementation in `asgardCore/src/commonMain/kotlin/com/asgard/core/out/threadInfoProvider.kt`
- **PIDGetter Interface**: `asgardCore/src/commonMain/kotlin/com/asgard/core/platform/PIDGetter.kt`
- **PIDGetter Implementation**: `asgardCore/src/jvmMain/kotlin/com/asgard/core/platform/PIDGetterJVM.kt`
- **Log Serialization**: `asgardCore/src/commonMain/kotlin/com/asgard/core/out/data/LogLine.kt`
