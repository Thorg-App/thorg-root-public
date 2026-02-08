# Plan Review: SSE Event Delivery Load Test

## Executive Summary

The plan is **well-structured and technically sound**. It correctly leverages the existing `BenchMarker` infrastructure and follows established patterns from the integration test. The P90 assertion logic is correct (nanoseconds comparison with `bigint`). The solution is appropriately simple and follows KISS/Pareto principles. The `*.loadtest.ts` naming convention is already configured in vitest.

**Recommendation: APPROVED WITH MINOR REVISIONS**

---

## Critical Issues (BLOCKERS)

None identified.

---

## Major Concerns

### 1. DRY Violation: `waitForCondition` Duplication

**Concern:** The plan proposes copying `waitForCondition` from the integration test:
```typescript
async function waitForCondition(...) { /* reuse from integtest */ }
```

**Why:** This violates DRY. The exact same function exists in `ThorgSSEClient.eventDelivery.integtest.ts` (lines 87-98).

**Suggestion:** Extract `waitForCondition` to a shared test utility (e.g., `testUtil/waitForCondition.ts`) and import it in both tests. This is a common async testing pattern worth promoting to shared utilities.

**Severity:** Major (DRY violation, but not a blocker for initial implementation - can be addressed as follow-up)

---

## Simplification Opportunities (PARETO)

### 1. Warmup Iterations

**Current approach:** Plan suggests `warmupIterations: 5`

**Simpler alternative:** Use the default (`DEFAULT_NUMBER_OF_WARMUP_ITERATIONS = 1`) unless there's evidence that more warmup is needed. The SSE connection is already established before the benchmark starts, so JIT warmup should be minimal.

**Value:** Faster test execution, simpler configuration.

---

### 2. Per-Iteration Unique Payload Generation

**Current approach:** Generate `${timestamp}-${'x'.repeat(...)}`

**Comment:** This is already simple and correct. The timestamp ensures uniqueness for event matching. Good design.

---

## Minor Suggestions

### 1. Test File Naming Convention - VERIFIED OK

The plan uses `*.loadtest.ts`. I verified this pattern **is already configured** in:
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-ts/vitest.loadtest.config.mts`
- `package.json` has `"loadtest:core": "vitest run -c thorg-core-ts/vitest.loadtest.config.mts"`

No changes needed here.

### 2. Assertion Message Clarity

For the P90 assertion, consider adding a descriptive message:
```typescript
expect(p90!).toBeLessThan(P90_THRESHOLD_NS,
  `P90 latency ${p90} ns exceeded threshold ${P90_THRESHOLD_NS} ns (100ms)`);
```

This helps debugging if the assertion fails in CI.

### 3. Constants Location

The plan defines constants inline:
```typescript
const PAYLOAD_SIZE_CHARS = 50_000;
const P90_THRESHOLD_NS = 100_000_000n; // 100ms
const BENCHMARK_ITERATIONS = 100;
```

This is fine for a single test file. If load tests proliferate, consider a shared `loadTestConstants.ts`.

---

## Strengths

1. **Correct BenchMarker Usage:** The plan correctly identifies that `BenchMarker.benchmarkAsync()` takes a runnable and returns `BenchmarkResult` with `getPercentileValue(p)` returning `bigint | null`.

2. **Correct P90 Assertion:** The comparison `p90! < 100_000_000n` correctly uses bigint literal for nanoseconds.

3. **Proper SSE Setup/Teardown:** Connection established before benchmark, closed in finally block - follows existing patterns exactly.

4. **Per-Iteration Payload Uniqueness:** Using timestamp in payload prevents false positives from stale events - good defensive design.

5. **Appropriate Timeout Configuration:** 2-minute test timeout with 30s setup timeout provides adequate headroom without being excessive.

6. **No Blind Delays:** The plan correctly uses `waitForCondition` with polling instead of arbitrary delays.

7. **Clear Phase Separation:** The plan clearly separates setup, benchmark, assertion, and cleanup phases.

8. **Good Acceptance Criteria:** The criteria are specific, measurable, and testable.

9. **Correct File Location and Naming:** `*.loadtest.ts` is already a configured pattern in vitest configuration.

---

## Technical Verification Checklist

| Item | Status | Notes |
|------|--------|-------|
| BenchMarker API correct | PASS | Verified against `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-ts/src/core/util/dev/Benchmarker/Benchmarker.ts` |
| P90 nanoseconds comparison | PASS | `100_000_000n` is correct for 100ms |
| `getPercentileValue` return type | PASS | Returns `bigint \| null`, plan handles null case |
| SSE polyfill first import | PASS | Matches existing pattern |
| Event matching strategy | PASS | Payload-based matching handles reordering |
| `*.loadtest.ts` vitest config | PASS | Already configured in `vitest.loadtest.config.mts` |

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions (before implementation):

None - the plan is ready for implementation.

### Recommended Revisions (can be done as follow-up):

1. Extract `waitForCondition` to shared test utility to satisfy DRY (can be done in same PR or follow-up).

### Optional Improvements:

2. Add descriptive message to P90 assertion for CI debugging.
3. Consider using default warmup iterations (1 instead of 5).

---

## Summary

This is a solid, well-thought-out plan that correctly uses the existing infrastructure. The implementation should be straightforward. The main feedback is about DRY (extracting shared utilities). No blocking issues. The plan can proceed to implementation.

---

## Files Referenced

| File | Purpose |
|------|---------|
| `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-ts/src/core/thorgClient/ThorgSSEClient.eventDelivery.integtest.ts` | Existing integration test pattern |
| `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-ts/src/core/util/dev/Benchmarker/Benchmarker.ts` | BenchMarker API |
| `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-ts/src/core/util/dev/Benchmarker/BenchmarkResult.ts` | BenchmarkResult API with `getPercentileValue()` |
| `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-ts/vitest.loadtest.config.mts` | Vitest config for `*.loadtest.ts` files |
