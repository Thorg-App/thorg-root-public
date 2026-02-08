# SSE Event Delivery Load Test - Implementation Plan

## 1. Problem Understanding

### Goal
Create a load test that validates SSE event delivery performance under realistic conditions with large payloads (50K characters) across 100 iterations, asserting P90 latency remains under 100ms.

### Key Constraints
- Must use existing `BenchMarker.benchmarkAsync()` infrastructure
- Must reuse patterns from existing integration test
- `BenchmarkResult.getPercentileValue(90)` returns nanoseconds as `bigint | null`
- 100ms = 100,000,000 nanoseconds

### Assumptions
- Server is running and accessible via `IntegFactory`
- SSE connection overhead (initial setup) is excluded from per-iteration timing
- Each iteration measures: trigger request sent -> SSE event received roundtrip

---

## 2. High-Level Architecture

```
Test Setup Phase (once per test)
    |
    v
[Connect to SSE stream] --> [Wait for connection ready]
    |
    v
Benchmark Phase (100 iterations via BenchMarker)
    |
    +---> Per Iteration:
    |       1. Generate unique payload with timestamp + 50K chars
    |       2. Call client.devClient.triggerTestEvent(...)
    |       3. Wait for SSE event with matching payload
    |       (BenchMarker measures this roundtrip time)
    |
    v
Assertion Phase
    |
    +---> Assert P90 < 100ms (100_000_000 nanoseconds)
    +---> Print benchmark results for visibility
```

---

## 3. Implementation Phases

### Phase 1: File Setup and Imports

**Goal:** Create the test file with proper structure and imports.

**File Location:**
```
thorg-core-ts/src/core/thorgClient/ThorgSSEClient.eventDelivery.loadtest.ts
```

**Key Steps:**
1. Create new file following naming convention `*.loadtest.ts`
2. Import SSE polyfill as FIRST import (critical for Node.js)
3. Import test utilities: `describe`, `it`, `expect`, `beforeAll` from vitest
4. Import `IntegFactory` from test utilities
5. Import SSE types from `thorg-core-shared-ts`
6. Import `BenchMarker` and `BenchmarkResult` from Benchmarker module

**Dependencies:** None

**Verification:** File compiles without errors

---

### Phase 2: Test Structure and Setup

**Goal:** Establish test scaffolding with proper SSE client setup.

**Components Affected:** Test file only

**Key Steps:**
1. Create `describe('ThorgSSEClient.eventDelivery.loadtest', ...)` block
2. Add `let client: ThorgServerClient` at describe scope
3. Add `beforeAll` hook with:
   - Get server client via `IntegFactory.integServerProvider.getServerClient()`
   - Set appropriate timeout (30_000ms for setup)
4. Add nested `describe('GIVEN SSE connection...')` for BDD structure

**Dependencies:** Phase 1

**Verification:** Test file runs but skips (no `it` blocks yet)

---

### Phase 3: Large Payload Generator

**Goal:** Create utility to generate 50K character payloads.

**Key Steps:**
1. Create helper function: `generateLargePayload(timestamp: number): string`
2. Implementation approach:
   - Prefix: `${timestamp}-`
   - Padding: Repeat a character pattern to reach ~50K total characters
   - Use simple `'x'.repeat(targetLength)` for KISS
3. Target: 50,000 characters total (including timestamp prefix)

**Design Decision:** Keep payload generation simple. Using `repeat()` is O(1) allocation in modern JS engines.

**Dependencies:** Phase 1

**Verification:** Unit test or inline assertion that `generateLargePayload(Date.now()).length === 50000`

---

### Phase 4: Core Load Test Implementation

**Goal:** Implement the benchmark loop measuring SSE roundtrip time.

**Components Affected:** Test file

**Key Steps:**

1. Create the main `it('WHEN triggering 100 events THEN P90 roundtrip < 100ms', ...)` block

2. **Setup phase** (outside benchmark):
   ```
   - Connect to SSE stream via client.sseClient.connectToMainWebviewStream()
   - Set up event handler that captures received events
   - Wait for connection ready (using waitForCondition)
   ```

3. **Benchmark iteration** (what BenchMarker measures):
   ```
   - Generate unique payload with current timestamp + 50K chars
   - Store expected payload for verification
   - Call client.devClient.triggerTestEvent({ streamId: 'ThorgMainWebview', payload })
   - Wait for SSE event with matching payload
   ```

4. **Assertion phase** (after benchmark completes):
   ```
   - Get P90 value: result.getPercentileValue(90)
   - Assert P90 !== null (sanity check)
   - Assert P90 < 100_000_000n (100ms in nanoseconds)
   - Print benchmark results for visibility
   ```

5. **Cleanup** (in finally block):
   ```
   - Close SSE connection
   ```

**Critical Implementation Details:**

- The benchmark runnable must be async and handle its own event matching
- Use a **per-iteration unique payload** to avoid false positives from stale events
- Event handler should push to an array; iteration waits for matching payload
- Timeout for `waitForCondition` should be generous (e.g., 5000ms per iteration) but test will fail if P90 is > 100ms anyway

**Dependencies:** Phases 1, 2, 3

**Verification:**
- Test runs 100 iterations
- Benchmark results are printed
- P90 assertion passes

---

### Phase 5: Test Timeout Configuration

**Goal:** Ensure test has sufficient timeout for 100 iterations.

**Key Steps:**
1. Calculate minimum timeout:
   - Setup: ~10s (conservative)
   - Warmup iterations: `BenchMarker.DEFAULT_NUMBER_OF_WARMUP_ITERATIONS` (1) * ~5s = 5s
   - 100 iterations * ~5s worst case = 500s (but P90 should be <100ms)
   - Realistic: 100 iterations * 200ms = 20s
2. Set test timeout to 120_000ms (2 minutes) - provides headroom
3. Set `beforeAll` timeout to 30_000ms

**Dependencies:** Phase 4

**Verification:** Test completes without timeout

---

## 4. Technical Considerations

### Payload Size Verification
- 50K characters = 50,000 bytes for ASCII (which is what we're generating)
- Ensure the payload is exactly 50,000 characters using: `'x'.repeat(50000 - timestampPrefix.length)`

### Benchmark Configuration
```typescript
BenchMarker.benchmarkAsync(runnable, 'SSE 50K payload roundtrip', {
  iterations: 100,
  warmupIterations: 5,  // Warm up JIT, connection pools, etc.
  logProgress: true,    // Visibility during test run
})
```

### P90 Assertion
```typescript
const P90_THRESHOLD_NS = 100_000_000n;  // 100ms in nanoseconds
const p90 = result.getPercentileValue(90);

expect(p90).not.toBeNull();
expect(p90!).toBeLessThan(P90_THRESHOLD_NS);
```

### Event Matching Strategy
Each iteration generates a unique payload. The event handler maintains an array. We search for matching payload rather than expecting exact ordering (SSE delivery is not strictly ordered).

### Error Handling
- If any iteration fails to receive its event within timeout, the benchmark throws
- This is desirable - we want hard failures, not silent degradation

---

## 5. Testing Strategy

### Key Scenarios to Test
1. **Happy path:** All 100 iterations complete, P90 < 100ms
2. **Connection establishment:** SSE connects successfully before benchmark starts
3. **Large payload handling:** 50K payloads are transmitted without truncation

### Edge Cases to Consider
1. **Slow first iteration:** Warmup iterations handle this
2. **Event reordering:** Payload matching handles this
3. **Connection drops:** Test will fail explicitly (good)

### Manual Verification Steps
1. Run `./single_vitest.sh ThorgSSEClient.eventDelivery.loadtest.ts`
2. Verify benchmark table is printed with P90 value
3. Verify P90 is under 100ms threshold

---

## 6. Acceptance Criteria

| Criterion | Measurement |
|-----------|-------------|
| Test file exists at correct location | `thorg-core-ts/src/core/thorgClient/ThorgSSEClient.eventDelivery.loadtest.ts` |
| Test runs 100 iterations | Benchmark output shows `Iterations: 100` |
| Payload size is 50K characters | `expect(payload.length).toBe(50000)` |
| P90 assertion works | Test passes when P90 < 100ms, fails otherwise |
| Benchmark results printed | Table visible in test output |
| Test timeout appropriate | Test completes without timeout under normal conditions |

---

## 7. File Structure Preview

```typescript
// MUST be first import - polyfills EventSource for Node.js
import '../../testUtil/testSetup/ssePolyfill';

import { describe, it, expect, beforeAll } from 'vitest';
import { IntegFactory } from '../../testUtil/testSetup/IntegFactory';
import { /* SSE types */ } from 'thorg-core-shared-ts';
import { BenchMarker } from '../util/dev/Benchmarker/Benchmarker';
import { BenchmarkResult } from '../util/dev/Benchmarker/BenchmarkResult';

const PAYLOAD_SIZE_CHARS = 50_000;
const P90_THRESHOLD_NS = 100_000_000n; // 100ms
const BENCHMARK_ITERATIONS = 100;

function generateLargePayload(timestamp: number): string { /* ... */ }

describe('ThorgSSEClient.eventDelivery.loadtest', () => {
  let client: ThorgServerClient;

  beforeAll(async () => { /* get client */ }, 30_000);

  describe('GIVEN SSE connection with large payload', () => {
    it('WHEN triggering 100 events THEN P90 roundtrip < 100ms', async () => {
      // Setup SSE connection
      // Run benchmark
      // Assert P90 < threshold
      // Cleanup
    }, 120_000);
  });
});

async function waitForCondition(...) { /* reuse from integtest */ }
```

---

## 8. Open Questions / Decisions Needed

None at this time. The requirements are clear and the implementation path is straightforward.

---

## 9. Risk Assessment

| Risk | Likelihood | Mitigation |
|------|------------|------------|
| Test flakiness due to system load | Low | P90 threshold (100ms) provides significant margin |
| False positives from stale events | Low | Per-iteration unique payloads prevent this |
| Timeout on slow CI machines | Low | 2-minute timeout provides ample headroom |

---

## Summary

This is a straightforward implementation that:
1. **Reuses** existing patterns from `ThorgSSEClient.eventDelivery.integtest.ts`
2. **Adds** BenchMarker infrastructure for performance measurement
3. **Validates** P90 latency with large payloads

The plan follows KISS and Pareto principles - no over-engineering, just the necessary components to validate SSE performance.
