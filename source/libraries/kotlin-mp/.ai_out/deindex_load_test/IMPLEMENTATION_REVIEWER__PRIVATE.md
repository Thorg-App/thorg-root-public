# Implementation Review: De-index Load Test (Private Notes)

## Review Checklist

### Correctness
- [x] Replicates original test scenario correctly
- [x] Uses same assertions: `assertOneAndOnlyOneNoteName`, `assertNotIndexed`
- [x] Proper event emission with `IndexChangeRequestEvent` and `IndexIntent.TO_DEINDEX`
- [x] Awaits events before assertions

### Code Quality (CLAUDE.md Compliance)
- [x] Uses structured logging with `out.info()` not println
- [x] No blind delays - uses `awaitZeroOutstandingEventsWithoutDelay()`
- [x] Descriptive class name following test naming convention
- [x] GIVEN/WHEN/THEN comments for clarity
- [x] KDoc with `@see` reference

### Load Test Pattern
- [x] Uses `ThorgKernelDescribeSpecConfig.forLoadTest()`
- [x] Guards with `isLoadTestEnabled()`
- [x] Environment variable documented in KDoc

### Documentation
- [x] KDoc explains purpose (reproduce intermittent failures)
- [x] Original test updated with `@see` reference
- [x] Enablement instructions in KDoc

### Not Over-engineered
- [x] Simple for loop, no complex abstractions
- [x] Single test method with clear purpose
- [x] No unnecessary dependencies

## Verified Items

1. `ThorgKernelDescribeSpecConfig.forLoadTest()` correctly sets `AsgardDescribeSpecConfig.FOR_LOAD_TEST`
2. `isLoadTestEnabled()` checks `ASGARD_RUN_LOAD_INTEG_TESTS` env variable
3. Original test at line 116 matches the replicated scenario
4. `clearAccumulatedLines()` called per iteration to reset log verification

## Notes

- The iteration count (100) is reasonable for catching intermittent issues
- Progress logging every 10 iterations provides good visibility without spam
- Unique note names prevent any cross-iteration interference
