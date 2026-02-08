# Implementation Plan: Memory Leak Log Clearing

## Problem Understanding

### Goal
Add log verification and clearing functionality to the `verifyHealth` function in `enduranceUtils.kt` to prevent memory accumulation from log lines during endurance tests.

### Requirements
1. Verify log levels according to `afterTestLogLevelVerifyConfig` from `AsgardDescribeSpecConfig`
2. Clear out lines after verification
3. Lower memory thresholds from 1150MB to ~1100MB with buffer

### Constraints
- `config` is **private** in both `AsgardDescribeSpec` and `ThorgKernelDescribeSpec`
- Extension functions on `ThorgKernelDescribeSpec` cannot access the config directly
- Must respect the existing `afterTestLogLevelVerifyConfig` pattern

### Assumptions
- The memory reduction (1150MB to ~1100MB) is based on clearing logs reducing memory pressure
- The verification should fail the test if issue-level logs are present (matching existing behavior)

---

## High-Level Architecture

### Current Flow
```
verifyHealth() -> healthVerifier.verify() -> [logs accumulate, verified at test end]
```

### Proposed Flow
```
verifyHealth() -> healthVerifier.verify() -> verifyLogsAccordingToConfig() -> clearOutLines()
```

### Design Decision: Expose Log Level Config

**Option A: Expose `afterTestLogLevelVerifyConfig` via a public method in `AsgardDescribeSpec`**

```kotlin
// In AsgardDescribeSpec
fun getAfterTestLogLevelVerifyConfig(): AfterTestLogLevelVerifyConfig = 
    config.afterTestLogLevelVerifyConfig
```

Pros:
- Direct access to config, most flexible
- Matches the existing pattern of exposing `testOutManager`

Cons:
- Exposes internal configuration detail

**Option B: Create a dedicated `verifyAndClearLogs()` method in `AsgardDescribeSpec`**

```kotlin
// In AsgardDescribeSpec
suspend fun verifyAndClearLogs() {
    if (config.afterTestLogLevelVerifyConfig is AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove) {
        val logLevel = config.afterTestLogLevelVerifyConfig.autoVerifyNoOutLinesAtOrAbove!!
        verifyNoOutLinesAtOrAbove(logLevel)
    }
    clearOutLines()
}
```

Pros:
- Encapsulates behavior
- Single responsibility - verify then clear

Cons:
- Less flexible if caller wants different behavior

**Recommended: Option B** - Encapsulating the verify-then-clear behavior is cleaner and follows SRP. The caller (endurance tests) just needs "verify according to config, then clear" which is exactly what this method provides.

---

## Implementation Phases

### Phase 1: Add `verifyAndClearLogs()` Method to AsgardDescribeSpec

**Goal**: Expose a way to verify logs according to config and clear them.

**Components Affected**: `AsgardDescribeSpec.kt`

**Key Steps**:
1. Add new public suspend method `verifyAndClearLogs()` to `AsgardDescribeSpec`
2. Method should:
   - Check if `afterTestLogLevelVerifyConfig` is `VerifyNoLinesAtOrAbove`
   - If yes, call `verifyNoOutLinesAtOrAbove(logLevel)`
   - Always call `clearOutLines()` at the end (regardless of config type)

**Implementation**:
```kotlin
/**
 * Verifies log levels according to [AsgardDescribeSpecConfig.afterTestLogLevelVerifyConfig],
 * then clears the accumulated out lines.
 *
 * Use case: Endurance tests that want to periodically verify and clear logs
 * to prevent memory accumulation while respecting the configured log level checks.
 *
 * Note: Uses try/finally to ensure logs are ALWAYS cleared, even if verification fails.
 * This is critical for memory leak prevention - the primary goal of this method.
 */
suspend fun verifyAndClearLogs() {
    try {
        if (config.afterTestLogLevelVerifyConfig is AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove) {
            val logLevel = config.afterTestLogLevelVerifyConfig.autoVerifyNoOutLinesAtOrAbove!!
            verifyNoOutLinesAtOrAbove(logLevel)
        }
    } finally {
        clearOutLines()
    }
}
```

**Dependencies**: None

**Verification**: 
- Unit test verifying method calls `verifyNoOutLinesAtOrAbove` when config is `VerifyNoLinesAtOrAbove`
- Unit test verifying method skips verification when config is `DontAutoVerify`
- Unit test verifying method always clears lines

---

### Phase 2: Update `verifyHealth()` in enduranceUtils.kt

**Goal**: Call `verifyAndClearLogs()` as part of health verification.

**Components Affected**: `enduranceUtils.kt`

**Key Steps**:
1. Remove the comment about log verification being handled at test end
2. Add call to `verifyAndClearLogs()` after `healthVerifier.verify()`

**Implementation**:
```kotlin
suspend fun ThorgKernelDescribeSpec.verifyHealth(
    out: Out,
    healthVerifier: HealthVerifier,
) {
    out.infoHighlight("Starting: Health checks.")
    healthVerifier.verify()
    verifyAndClearLogs()
}
```

**Dependencies**: Phase 1 must be complete

**Verification**: 
- Existing endurance tests should pass
- Memory consumption should be lower due to log clearing

---

### Phase 3: Lower Memory Thresholds in ThorgSLA.kt

**Goal**: Reduce memory thresholds now that logs are being cleared.

**Components Affected**: `ThorgSLA.kt`

**Key Steps**:
1. Update `WHEN_CHECKING_POST_INDEX_SETTLED` memoryInMB from 1150 to 1100
2. Update `WHEN_CHECKING_WITHOUT_DELAY` memoryInMB from 1150 to 1100
3. Update `WHEN_CHECKING_IN_PARALLEL_TO_RUNNING` memoryInMB from 1150 to 1100

**Buffer Rationale**: 
- Current: 1150MB
- Proposed: 1100MB (50MB reduction, leaving buffer for variance)
- Alternative: 1080MB (more aggressive, but may cause flaky tests)

**Implementation**:
```kotlin
object HealthThresholdsDefault {
    val WHEN_CHECKING_POST_INDEX_SETTLED =
        HealthVerifierThresholdsFactory.buildWithLocalMultiplierAccounted(
            memoryInMB = 1100,  // Reduced from 1150 - logs now cleared in verifyHealth
            cpuLoadThreshold = 0.30,
        )
    val WHEN_CHECKING_WITHOUT_DELAY =
        HealthVerifierThresholdsFactory.buildWithLocalMultiplierAccounted(
            memoryInMB = 1100,  // Reduced from 1150 - logs now cleared in verifyHealth
            cpuLoadThreshold = 0.85,
        )
    val WHEN_CHECKING_IN_PARALLEL_TO_RUNNING =
        HealthVerifierThresholdsFactory.buildWithLocalMultiplierAccounted(
            memoryInMB = 1100,  // Reduced from 1150 - logs now cleared in verifyHealth
            cpuLoadThreshold = 0.85,
        )
}
```

**Dependencies**: Phases 1 and 2 must be complete (log clearing must be working before reducing thresholds)

**Verification**: 
- Run full endurance test suite
- Verify memory stays within new thresholds
- If tests fail due to memory threshold, may need to adjust buffer

---

## Technical Considerations

### Error Handling
- `verifyNoOutLinesAtOrAbove` throws `AssertionError` if issue logs are found
- This is the desired behavior - fail the test immediately rather than waiting until test end
- The error will contain the log dump file path for debugging

### Thread Safety
- `TestOutManager` operations are already thread-safe (uses synchronized collections)
- No additional synchronization needed

### Performance
- `clearOutLines()` is O(1) - just clears the accumulator
- `verifyNoOutLinesAtOrAbove` is O(n) where n = number of accumulated lines
- Both are negligible compared to health verification time

---

## Testing Strategy

### Unit Tests for Phase 1
1. **Test `verifyAndClearLogs` with VerifyNoLinesAtOrAbove config and issue logs**
   - Log an ERROR line
   - Call `verifyAndClearLogs()`
   - Verify AssertionError is thrown
   - Verify lines ARE cleared (try/finally ensures cleanup even on error)

2. **Test `verifyAndClearLogs` with DontAutoVerify config**
   - Log an ERROR line
   - Call `verifyAndClearLogs()`
   - Verify no error thrown
   - Verify lines ARE cleared

3. **Test `verifyAndClearLogs` with clean logs**
   - Log only INFO lines
   - Call `verifyAndClearLogs()`
   - Verify no error thrown
   - Verify lines ARE cleared

### Integration Tests
- Run existing endurance tests
- Monitor memory consumption to validate reduction

### Edge Cases
- Empty accumulated lines - should succeed silently
- Concurrent log writing during verification - handled by TestOutManager synchronization

---

## Open Questions / Decisions Needed

None - the requirements are clear and the approach follows established patterns.

---

## Files to Modify Summary

| File | Change |
|------|--------|
| `asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/AsgardDescribeSpec.kt` | Add `verifyAndClearLogs()` method |
| `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/noteUpdatesTest/endurance/util/enduranceUtils.kt` | Call `verifyAndClearLogs()` in `verifyHealth()` |
| `thorgCoreTestTools/src/commonMain/kotlin/com/thorg/sla/impl/ThorgSLA.kt` | Lower memory thresholds from 1150 to 1100 |
| `asgardTestTools/src/jvmTest/kotlin/com/asgard/testTools/...` | Add unit tests for `verifyAndClearLogs()` |
