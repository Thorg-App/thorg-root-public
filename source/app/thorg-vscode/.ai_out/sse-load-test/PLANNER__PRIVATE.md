# SSE Load Test - Private Planner Notes

## Analysis Summary

### Source Files Reviewed

1. **ThorgSSEClient.eventDelivery.integtest.ts**
   - Location: `thorg-core-ts/src/core/thorgClient/`
   - Key patterns:
     - SSE polyfill must be first import
     - Uses `IntegFactory.integServerProvider.getServerClient()`
     - `client.sseClient.connectToMainWebviewStream()` for SSE connection
     - `client.devClient.triggerTestEvent()` for triggering events
     - `SseEventTypeValues.SSE_INTEG_TEST_EVENT` for event type filtering
     - `waitForCondition()` helper for polling without blind delays
   - Cleanup: `connection.close()` in finally block

2. **Benchmarker.ts**
   - Location: `thorg-core-ts/src/core/util/dev/Benchmarker/`
   - Key API: `BenchMarker.benchmarkAsync(runnable, description?, options?)`
   - Default iterations: 1000 (we need to override to 100)
   - Default warmup: 1 iteration
   - Returns `BenchmarkResult`
   - Uses `process.hrtime.bigint()` for nanosecond precision

3. **BenchmarkResult.ts**
   - `getPercentileValue(p: number): bigint | null`
   - Returns nanoseconds (bigint)
   - `formatTable()` / `printFormattedTable()` for nice output
   - P90 calculation uses sorted array with ceiling-based index

### Import Path Considerations

For imports from Benchmarker:
```typescript
import { BenchMarker } from '../util/dev/Benchmarker/Benchmarker';
import { BenchmarkResult } from '../util/dev/Benchmarker/BenchmarkResult';
```

Note: The index.ts only exports from Benchmarker.ts, not BenchmarkResult. May need to import BenchmarkResult directly or suggest updating the barrel file.

### Conversion Constants
- 100ms = 100,000,000 nanoseconds = 100_000_000n
- bigint comparison: `p90 < 100_000_000n`

### waitForCondition Reuse
The integtest has a local `waitForCondition` function. Options:
1. Copy it to the load test (DRY violation but isolated)
2. Extract to shared test utility (cleaner but more work)

**Decision:** Copy it for now. It's 12 lines and test-specific. Can be DRY'd up later if more tests need it.

### Payload Generation Approach
Simple approach: `${timestamp}-${'x'.repeat(50000 - timestamp.toString().length - 1)}`

This ensures exactly 50,000 characters regardless of timestamp value.

### Benchmark Configuration
```typescript
{
  iterations: 100,
  warmupIterations: 5,    // More warmup for network/JIT
  logProgress: true,       // Good for CI visibility
  shouldPrintDescription: true
}
```

### Test Timeout Math
- Setup: 10s
- Warmup: 5 iterations * 1s each = 5s
- Benchmark: 100 iterations * 0.5s each = 50s (worst case)
- Buffer: 55s

Total needed: ~70s, setting to 120s (2 min) for safety.

### Potential Issues

1. **Stale events from previous tests:** Each payload has unique timestamp, so stale events won't match.

2. **Event array growth:** 100 events * 50KB = 5MB in memory. Acceptable.

3. **P90 null case:** Only happens with empty results. Our benchmark will have 100 results, so safe to assert non-null then unwrap.

### Code Quality Notes

- Keep constants at top of file for easy tuning
- Use descriptive constant names: `P90_THRESHOLD_NS`, `PAYLOAD_SIZE_CHARS`
- Print benchmark results even on success for CI logs
- Add timeout to `it()` block, not just assertions

### Future Considerations

If this test becomes a gate for PRs:
- Consider reducing iterations to 50 for faster CI
- Or make iterations configurable via env var
- Add P99 threshold as well (e.g., < 200ms)

Not implementing these now per KISS principle.
