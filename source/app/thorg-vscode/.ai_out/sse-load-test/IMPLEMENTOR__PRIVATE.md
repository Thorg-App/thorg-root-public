# SSE Event Delivery Load Test - Implementation Notes (Private)

## Implementation Complete

Date: 2026-01-21

---

## Key Implementation Decisions

### 1. waitForCondition Shared Utility Location
Placed in `thorg-core-ts/src/testUtil/async/` rather than directly in `testUtil/` to:
- Keep related async utilities grouped together
- Follow existing pattern of subdirectories in testUtil (path, testSetup, thorgDevCli)
- Allow future async test utilities to be added to the same module

### 2. Vitest toBeLessThan Limitation
Discovered during compilation that Vitest's `toBeLessThan` only accepts one argument (unlike Jest which accepts a custom message).

Workaround: Added explicit error throw before the expect for descriptive CI debugging:
```typescript
if (p90! >= P90_THRESHOLD_NS) {
  throw new Error(`P90 latency ${p90} ns exceeded threshold ${P90_THRESHOLD_NS} ns (100ms)`);
}
expect(p90!).toBeLessThan(P90_THRESHOLD_NS);
```

### 3. Benchmark Configuration
Used default warmup iterations (1) as recommended by reviewer. The SSE connection is established before the benchmark loop starts, so minimal JIT warmup is needed.

---

## Files Created/Modified

```
thorg-core-ts/
  src/
    testUtil/
      async/
        waitForCondition.ts  [NEW]
        index.ts             [NEW]
      index.ts               [MODIFIED - added async export]
    core/
      thorgClient/
        ThorgSSEClient.eventDelivery.loadtest.ts   [NEW]
        ThorgSSEClient.eventDelivery.integtest.ts  [MODIFIED - use shared utility]
```

---

## Test Execution Times

- Integration test: ~2.2s (1 test)
- Load test: ~2.8s (1 test with 100 iterations + 1 warmup)

---

## Performance Observations

Typical P90 latency observed: ~8-9ms for 50K payload roundtrip
- Well under 100ms threshold
- Includes: HTTP request to trigger endpoint + server processing + SSE event serialization/transmission + client-side parsing

---

## Potential Future Improvements

1. Consider adding more load test scenarios:
   - Different payload sizes
   - Concurrent connections
   - Sustained load over time

2. Consider extracting `generateLargePayload` to shared utility if similar tests are needed elsewhere

---

## No Outstanding Issues

Implementation is complete and all tests pass.
