# DRY Analysis Report

## Files Analyzed
1. `libs/core-shared/asgard-core-shared-ts/src/logging/impl/OutGeneral.test.ts`
2. `libs/core-shared/asgard-core-shared-ts/src/logging/AggregateSink.test.ts`
3. `libs/core-shared/asgard-core-shared-ts/src/logging/data/LogEntryFactory.test.ts`
4. `thorg-presentation/src/components/ReactFlow/container/edge/impl/BaseEdgeStyleProviderL0.test.ts`
5. `thorg-presentation/src/components/ReactFlow/container/edge/impl/ComposedStyleProviderL1.test.ts`
6. `thorg-core-ts/src/core/util/platform/PlatformDetector.test.ts`
7. `thorg-core-ts/src/core/util/platform/JavaExecutableName.test.ts`

## Analysis Summary

### 1. Logging Tests (asgard-core-shared-ts)

**OutGeneral.test.ts**
- Well-structured with clear GIVEN/WHEN/THEN patterns
- Uses constants for shared values (`TEST_CLASS_NAME`, `TEST_MESSAGE`)
- Mock setup is appropriately contained in `beforeEach`
- No significant DRY violations - the convenience method tests are intentionally repetitive to test each method individually

**AggregateSink.test.ts**
- Good use of factory functions (`createMockLogEntry`, `createMockSink`)
- Properly extracts console error spy setup to `beforeEach` in relevant describe blocks
- No significant DRY violations

**LogEntryFactory.test.ts**
- Uses `TEST_ORIGIN` constant
- Factory creation is repeated across tests, but this is appropriate as each test needs a fresh factory instance
- No significant DRY violations

### 2. Edge Style Provider Tests (thorg-presentation)

**BaseEdgeStyleProviderL0.test.ts**
- Good structure: single provider/theme created at describe block level
- Style is computed per describe block (`const style = provider.getRelationshipStyle(...)`)
- No significant DRY violations - each test block tests different GraphLinkType values

**ComposedStyleProviderL1.test.ts**
- Uses `beforeEach` for common setup
- Uses `result()` function pattern to lazily compute results within describe blocks
- No significant DRY violations

### 3. Platform Tests (thorg-core-ts)

**PlatformDetector.test.ts and JavaExecutableName.test.ts**

**Potential DRY Issue Identified:**

Both files contain nearly identical setup/teardown patterns:

```typescript
// In PlatformDetector.test.ts (lines 6-16)
let originalPlatform: string;

beforeEach(() => {
  originalPlatform = process.platform;
  PlatformDetector._resetCacheForTesting();
});

afterEach(() => {
  Object.defineProperty(process, 'platform', { value: originalPlatform });
  PlatformDetector._resetCacheForTesting();
});

// In JavaExecutableName.test.ts (lines 6-16)
let originalPlatform: string;

beforeEach(() => {
  originalPlatform = process.platform;
  PlatformDetector._resetCacheForTesting();
});

afterEach(() => {
  Object.defineProperty(process, 'platform', { value: originalPlatform });
  PlatformDetector._resetCacheForTesting();
});
```

Additionally, the platform mocking pattern is repeated:
```typescript
Object.defineProperty(process, 'platform', { value: 'win32' });
Object.defineProperty(process, 'platform', { value: 'linux' });
Object.defineProperty(process, 'platform', { value: 'darwin' });
```

**Assessment: NOT a significant DRY violation**

This is intentionally NOT fixed because:

1. **Different Knowledge Domains**: `PlatformDetector.test.ts` tests the detector itself, while `JavaExecutableName.test.ts` tests a consumer of the detector. They represent different knowledge about different units.

2. **Change Independence**: If the platform mocking approach needs to change, it would likely need to change in both files identically (they depend on the same `PlatformDetector` implementation). However, the tests themselves test different behaviors and could evolve independently.

3. **Test Isolation Principle**: Test files should be self-contained and readable. Extracting this setup to a shared test utility would:
   - Add indirection that harms readability
   - Create coupling between test files
   - Only save ~10 lines of code per file

4. **Pragmatic 80/20**: The "cost" of this duplication is minimal (10 lines), and extracting it would add complexity without proportional benefit.

## Issues Found

| File(s) | Issue | Severity | Decision |
|---------|-------|----------|----------|
| PlatformDetector.test.ts / JavaExecutableName.test.ts | Similar platform mocking setup | Low | No change - different knowledge domains, test isolation more valuable |

## Fixes Applied

None.

## Verdict: NO_CHANGES_NEEDED

The test files are well-structured with appropriate use of:
- Factory functions for test data
- Constants for repeated values
- `beforeEach` blocks for common setup
- GIVEN/WHEN/THEN patterns

The one instance of similar code (platform mocking in two test files) represents **different knowledge** (testing different units) and follows the principle that test code should be self-contained and readable rather than DRY at all costs.
