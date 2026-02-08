# Unit Testing Coverage Analysis and Implementation Plan

## REVISION 2 - Addressing Reviewer Feedback

---

## Change Summary

| Feedback Point | Decision | Impact |
|---------------|----------|--------|
| Phase 1 items already tested (`Val`, `LogLevelUtil`, `ConfigBasedLogLevelProvider`) | **ACCEPTED** | Removed 3 items from Phase 1; scope reduced 50% |
| Coverage metrics inaccurate | **ACCEPTED** | Removed percentages; focus on specific gaps |
| `ComposedStyleProviderL1` should be elevated | **ACCEPTED** | Moved from P3 to P1 |
| Trivial items in Phase 2 (`jsonStringifySafe`, `runWithDelayOrRightAway`, `deepClone`) | **ACCEPTED** | Demoted to P3/OPTIONAL |
| Effort estimate (5-8 days) too high | **ACCEPTED** | Revised to 2-4 days |

---

## Executive Summary

This document identifies genuine unit testing gaps in the TypeScript codebase and provides a focused, PARETO-driven implementation plan.

### Corrected Priority Assessment

| Priority | Target | Scope | Justification |
|----------|--------|-------|---------------|
| **P0 - CRITICAL** | `asgard-core-shared-ts` (genuinely untested) | 2-3 files | Core logging orchestration has no tests |
| **P1 - HIGH** | `thorg-presentation` logic components | 2 files | `ComposedStyleProviderL1` has significant testable logic |
| **P2 - MEDIUM** | `thorg-core-ts` platform utilities | 2-3 files | Platform detection for cross-OS support |
| **P3 - OPTIONAL** | Trivial utility functions | 0-3 files | Low ROI, skip unless time permits |
| **SKIP** | `thorg-core-data-only-ts`, `webview/` | N/A | No logic to test |

---

## Phase 1: asgard-core-shared-ts Genuine Gaps (P0 - CRITICAL)

**Estimated Scope**: 2-3 test files
**Estimated Effort**: 0.5-1 day

### What Changed
**REMOVED** (already tested via re-exports in `thorg-core-shared-ts`):
- ~~`Val.ts`~~ - Tests exist at `thorg-core-shared-ts/src/core/logging/data/Val.test.ts`
- ~~`LogLevelUtil.ts`~~ - Tests exist at `thorg-core-shared-ts/src/core/logging/data/LogLevelUtil.test.ts`
- ~~`ConfigBasedLogLevelProvider.ts`~~ - Tests exist at `thorg-core-shared-ts/src/core/logging/impl/ConfigBasedLogLevelProvider.test.ts`

### Components to Test

#### 1.1 `OutGeneral` (HIGH VALUE)
**File**: `libs/core-shared/asgard-core-shared-ts/src/logging/impl/OutGeneral.ts`

Logic to test:
- Log filtering via `LogLevelProvider.shouldWeLog()`
- Correct delegation to `LogSink.logImpl()`
- Error handling when sink fails (fallback to console)
- All log level methods route correctly

**Mocking Strategy**:
```typescript
// Mock dependencies
const mockLogSink: LogSink = { logImpl: vi.fn() };
const mockLogLevelProvider: LogLevelProvider = {
  shouldWeLog: vi.fn().mockReturnValue(true),
  getConfiguredLevel: vi.fn()
};
const mockLogEntryFactory = new LogEntryFactory('test-origin');
```

```
Test file: OutGeneral.test.ts
Estimated tests: 8-10
```

#### 1.2 `AggregateSink` (MEDIUM VALUE)
**File**: `libs/core-shared/asgard-core-shared-ts/src/logging/AggregateSink.ts`

Logic to test:
- Dispatches to multiple sinks in order
- Continues processing if one sink fails
- Handles empty sink array
- Error isolation (one sink failure does not affect others)

```
Test file: AggregateSink.test.ts
Estimated tests: 5-7
```

#### 1.3 `LogEntryFactory` (LOW VALUE - OPTIONAL)
**File**: `libs/core-shared/asgard-core-shared-ts/src/logging/data/LogEntryFactory.ts`

Logic to test:
- Sequence number increments correctly
- Timestamp is populated
- All fields from params are mapped

This is 29 lines of straightforward code. Test if time permits.

```
Test file: LogEntryFactory.test.ts
Estimated tests: 3-4
```

### Acceptance Criteria for Phase 1
- [ ] `OutGeneral.test.ts` covers filtering, delegation, and error handling
- [ ] `AggregateSink.test.ts` covers multi-sink dispatch and failure isolation
- [ ] Tests follow BDD GIVEN/WHEN/THEN pattern
- [ ] `npm run test` passes

---

## Phase 2: thorg-presentation Logic Components (P1 - HIGH)

**Estimated Scope**: 2 test files
**Estimated Effort**: 1-1.5 days

### What Changed
**ELEVATED** from P3 (Phase 4):
- `ComposedStyleProviderL1.ts` - Contains significant logic

### Components to Test

#### 2.1 `ComposedStyleProviderL1` (HIGH VALUE)
**File**: `thorg-presentation/src/components/ReactFlow/container/edge/impl/ComposedStyleProviderL1.ts`

This file has 172 lines of non-trivial logic:
- Priority-based relationship sorting using `reduce`
- Conditional modifier application with filtering
- Style merging with deep object composition
- Multiple helper functions (`hierarchyModifierForEmbed`, `mergeEdgeConfigs`, `getFallbackStyle`)

Logic to test:
- Empty relationship array returns fallback style
- Single relationship uses that relationship's base style
- Multiple relationships select highest priority as base
- Modifiers are sorted by priority before application
- Modifier conditions are evaluated correctly
- Static and dynamic configs are applied in order
- `appliedModifiers` array tracks what was applied

```
Test file: ComposedStyleProviderL1.test.ts
Estimated tests: 10-15
```

#### 2.2 `BaseEdgeStyleProviderL0` (MEDIUM VALUE)
**File**: `thorg-presentation/src/components/ReactFlow/container/edge/impl/BaseEdgeStyleProviderL0.ts`

Test the mapping between `GraphLinkType` and visual styles.

```
Test file: BaseEdgeStyleProviderL0.test.ts
Estimated tests: 6-8
```

### Acceptance Criteria for Phase 2
- [ ] `ComposedStyleProviderL1.test.ts` covers priority sorting and modifier composition
- [ ] Tests verify style merging produces correct output
- [ ] Edge cases (empty array, single relationship) covered

---

## Phase 3: thorg-core-ts Platform Utilities (P2 - MEDIUM)

**Estimated Scope**: 2-3 test files
**Estimated Effort**: 0.5 day

### Components to Test

#### 3.1 `PlatformDetector` (MEDIUM VALUE)
**File**: `thorg-core-ts/src/core/util/platform/PlatformDetector.ts`

Test platform detection logic for cross-OS behavior.

```
Test file: PlatformDetector.test.ts
Estimated tests: 3-4
```

#### 3.2 `JavaExecutableName` (LOW VALUE)
**File**: `thorg-core-ts/src/core/util/platform/JavaExecutableName.ts`

Test correct executable name per platform.

```
Test file: JavaExecutableName.test.ts
Estimated tests: 2-3
```

### Acceptance Criteria for Phase 3
- [ ] Platform-specific tests use mocking or conditional execution
- [ ] Core startup utilities have basic coverage

---

## Phase 4: Trivial Utilities (P3 - OPTIONAL)

**Estimated Scope**: 0-3 test files
**Estimated Effort**: 0-0.5 day

### What Changed
**DEMOTED** from P1 (Phase 2) due to trivial complexity:

| File | Lines | Complexity | Recommendation |
|------|-------|-----------|----------------|
| `jsonStringifySafe.ts` | 11 | Single try-catch | 1-2 tests if any |
| `runWithDelayOrRightAway.ts` | 7 | Trivial setTimeout | SKIP |
| `deepClone.ts` | 23 | Simple recursion | SKIP or minimal |

These provide minimal ROI. Only implement if all higher-priority items are complete.

---

## Areas to SKIP (Unchanged)

### thorg-core-data-only-ts
**Reason**: Contains only `NoteFrontmatter` interface with no logic.

### webview/
**Reason**: Bootstrap code for React in VSCode webview. Glue code with no business logic.

### Simple Data Transfer Objects
Throughout the codebase, avoid testing:
- Pure interfaces
- Data classes with only properties
- Index/barrel files (`index.ts`)

---

## Test Patterns to Follow

Based on existing tests (`ensure.test.ts`, `RetryExecutor.test.ts`, `Val.test.ts`):

### Structure
```typescript
import { describe, it, expect, vi, beforeEach } from 'vitest';

describe('ComponentName', () => {
  describe('GIVEN some context', () => {
    it('THEN describes expected behavior', () => {
      // GIVEN
      const input = 'test';

      // WHEN
      const result = someFunction(input);

      // THEN
      expect(result).toBe('expected');
    });
  });
});
```

### Mocking Pattern (from RetryExecutor.test.ts)
```typescript
let mockDependency: DependencyType;

beforeEach(() => {
  mockDependency = {
    method: vi.fn(),
  } as DependencyType;
});
```

---

## Implementation Order Summary

| Order | Phase | Package | Test Files | Time |
|-------|-------|---------|------------|------|
| 1 | P0 | asgard-core-shared-ts | 2-3 | 0.5-1 day |
| 2 | P1 | thorg-presentation | 2 | 1-1.5 days |
| 3 | P2 | thorg-core-ts | 2-3 | 0.5 day |
| 4 | P3 | trivial utilities | 0-3 | 0-0.5 day |

**Total Revised Effort**: 2-4 days

---

## Metrics for Success

After implementation:
- `OutGeneral` and `AggregateSink` have test coverage
- `ComposedStyleProviderL1` logic is unit tested
- All new tests follow BDD pattern
- No flaky tests introduced
- CI/CD pipeline continues to pass

---

## Files Referenced

### Already Tested (via re-exports)
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/logging/data/Val.test.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/logging/data/LogLevelUtil.test.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/logging/impl/ConfigBasedLogLevelProvider.test.ts`

### Genuinely Untested (Target for Phase 1)
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/core-shared/asgard-core-shared-ts/src/logging/impl/OutGeneral.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/core-shared/asgard-core-shared-ts/src/logging/AggregateSink.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/core-shared/asgard-core-shared-ts/src/logging/data/LogEntryFactory.ts`

### Elevated Priority (Target for Phase 2)
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-presentation/src/components/ReactFlow/container/edge/impl/ComposedStyleProviderL1.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-presentation/src/components/ReactFlow/container/edge/impl/BaseEdgeStyleProviderL0.ts`

### Demoted to Optional (Trivial)
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/asgard/core/lang/json/jsonStringifySafe.ts` (11 lines)
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/asgard/core/lang/delay/runWithDelayOrRightAway.ts` (7 lines)
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/util/datautil/deepClone.ts` (23 lines)
