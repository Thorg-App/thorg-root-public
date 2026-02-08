# PLANNER PRIVATE NOTES - PID in Logging

## Research Summary

### Current Architecture Understanding

1. **Logging Flow**:
   - `Out.log()` → `OutGeneral.log()` → `OutDataLineBuilder.buildOutDataLine()` → creates `OutDataLine` → `LogLine.fromOutDataLine()` → serialized to JSON

2. **OutFactory Creation** (PreMicronautFactory.getStartupData()):
   - Creates `LogBackupFile`
   - Creates `LoggingScope`
   - Creates `OutFactory` via `ServerOutFactory.getOutFactory()`
   - `ServerOutFactory` creates `OutGeneralFactory` which creates `OutGeneral` instances

3. **OutGeneral Construction**:
   - Takes: `Clock`, `classHoldingOut: KClass<*>`, `outConsumers`, `logLevelProvider`, `logSink`, `logBackup`
   - Creates `OutDataLineBuilder` (currently `OutDataLineBuilderImpl`)

4. **OutDataLineBuilder**:
   - Takes: `clock: Clock`, `classHoldingOut: KClass<*>`
   - Builds `OutDataLine` with sequence metadata, timestamp, thread info, request ID

5. **PIDGetter Current Location**:
   - Currently created in Micronaut Factory (`PIDGetterFactory`) - too late for OutFactory creation
   - Interface: `PIDGetter` with `getPID(): Long`
   - JVM implementation: `PIDGetterJVM` - caches PID after first call

6. **Similar Pattern - ThreadInfo**:
   - `ThreadInfoProvider` interface with `getThreadInfo(): ThreadInfo?`
   - Created as eager singleton in `threadInfoProvider.jvm.kt`: `private val threadInfoProvider: ThreadInfoProvider = ThreadInfoProviderImpl(system())`
   - Used in `OutDataLineBuilderImpl` via top-level function `threadInfoProvider()`
   - ThreadInfo added to `OutDataLine` and flows through to `LogLine`

### Key Design Decisions

1. **Follow ThreadInfo Pattern**:
   - Similar to how ThreadInfo is handled, PID should be available early and globally
   - Use eager singleton pattern (created once at module load time)
   - Access via expect/actual functions

2. **PID Goes in OutDataLineBuilder**:
   - PID is process-level metadata (like thread info)
   - Should be captured when building the OutDataLine
   - No need to pass through OutFactory or Out

3. **Minimal Changes**:
   - Remove Micronaut PIDGetterFactory
   - Create PIDGetter singleton similar to ThreadInfoProvider
   - Add PID field to OutDataLine
   - Add PID field to LogLine
   - Thread PID through the conversion

### Files to Modify

1. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/jvmMain/kotlin/com/asgard/core/platform/PIDGetterJVM.kt`
   - Already exists, no changes needed

2. NEW: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/platform/pidGetter.kt`
   - Add `expect fun pidGetter(): PIDGetter`

3. NEW: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/jvmMain/kotlin/com/asgard/core/platform/pidGetter.jvm.kt`
   - Implement eager singleton: `private val pidGetter: PIDGetter = PIDGetterJVM()`
   - Implement `actual fun pidGetter(): PIDGetter = pidGetter`

4. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/data/OutDataLine.kt`
   - Add `val pid: Long` field

5. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/data/LogLine.kt`
   - Add `val pid: Long` field
   - Update `fromOutDataLine()` to pass `pid`

6. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/OutDataLineBuilder.kt`
   - Import `pidGetter`
   - Call `pidGetter().getPID()` in `buildOutDataLine()`
   - Add `pid` to `OutDataLine` constructor

7. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/micronaut/ServerThorgAppFactory.kt`
   - Remove `PIDGetterFactory` class (lines 125-129)

### Order of Implementation

1. Create new pidGetter files (commonMain and jvmMain)
2. Update OutDataLine to add pid field
3. Update LogLine to add pid field
4. Update OutDataLineBuilder to populate pid
5. Remove PIDGetterFactory from ServerThorgAppFactory
6. Build and test

### Testing Approach

1. **Unit Test**: Verify PID is populated in OutDataLine
2. **Integration Test**: Verify PID appears in serialized LogLine JSON
3. **Server Test**: Verify PID appears in actual log files
4. **Manual Verification**: Run server and check log output contains "pid" field

### Risks & Considerations

1. **Breaking Change**: Adding non-nullable field to LogLine could break clients reading old logs
   - Mitigation: LogLine uses kotlinx.serialization which handles missing fields gracefully when deserializing

2. **Thread Safety**: PIDGetter caches value without locking
   - Analysis: This is acceptable per existing comment in PIDGetterJVM - race during first call is OK

3. **Platform Support**: Only implementing for JVM initially
   - Other platforms (iOS, JS) will need their own implementations
   - Should document this limitation

## Questions Resolved

Q: Should PID be passed to OutFactory constructor?
A: No. PID is process-level metadata like ThreadInfo. Should be accessed globally via singleton pattern.

Q: Should PID be cached?
A: Yes, already done in PIDGetterJVM. PID never changes for a process.

Q: What if PIDGetter is needed elsewhere before OutFactory is created?
A: Eager singleton pattern ensures it's available immediately at module load time.

Q: Should we support iOS/JS platforms?
A: Not in initial implementation. Can add expect/actual implementations later if needed.
