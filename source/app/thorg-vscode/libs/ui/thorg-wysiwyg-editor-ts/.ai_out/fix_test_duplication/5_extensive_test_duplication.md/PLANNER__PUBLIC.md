# Implementation Plan: Fix Test Duplication in MermaidDiagramView.test.tsx

## Problem Understanding

The test file `src/internal/plugins/mermaid/MermaidDiagramView.test.tsx` (~877 lines) reimplements production logic locally rather than testing actual component behavior or exported functions. This creates:

1. **False confidence**: Tests pass even if production code diverges from test reimplementation
2. **Maintenance burden**: Changes require updating both production AND test reimplementations
3. **Test vs Implementation drift**: Simulations may not match actual React component behavior

### What Should Stay (Tests Actual Exports)

The file correctly tests three **exported** pure functions from `MermaidDiagramView.tsx`:
- `isOnFirstLine()` - Lines 657-699
- `isOnLastLine()` - Lines 701-754
- `shouldExitOnArrowKey()` - Lines 760-839

These are legitimate unit tests that call the actual production code.

### What Should Be Deleted (Tests Local Reimplementations)

These sections define local functions that **mimic** production logic and then test those local functions:

| Lines | Test Section | Why Delete |
|-------|--------------|------------|
| 45-78 | `generateEphemeralId` | Tests local reimplementation, not production code |
| 84-107 | View mode state | Tests literal variable assignments |
| 113-134 | Render state | Tests local type/state logic |
| 140-164 | Type guards | Tests local reimplementation of `isRenderError`/`isRenderSuccess` |
| 170-214 | renderDiagram mock | Tests mock contract, not component behavior |
| 220-248 | Code editing state | Tests basic variable assignment simulation |
| 254-297 | `shouldSaveOnKeyDown` | Tests local reimplementation |
| 303-390 | `insertNewlineAtCursor` | Tests local reimplementation |
| 396-450 | Debounce logic | Tests local debounce simulation |
| 456-484 | `generateClassName` | Tests local reimplementation |
| 489-553 | `handleDoubleClickResult` | Tests local simulation of double-click behavior |
| 559-593 | Toggle button state | Tests local `getToggleIcon`/`getToggleLabel` reimplementations |
| 599-620 | Error display | Trivial - just tests type guard on literal object |
| 626-651 | Node attrs interface | Tests TypeScript interface shape (trivial) |
| 845-877 | `shouldSaveOnBlur` | Tests local reimplementation |

### E2E Coverage Exists

The Playwright E2E tests in `e2e/mermaid-interactions.spec.ts` already test actual component behavior:
- M-E1/M-E2: Entry via toggle button and double-click
- M-E3/M-E4: Entry via ArrowDown/ArrowUp from adjacent content
- M-X1 to M-X7: Exit via toggle, Escape, Enter, ArrowUp/Down, blur
- M-N1 to M-N3: Newline insertion via Ctrl+Enter, Meta+Enter, Shift+Enter

---

## High-Level Architecture

The refactored test file will:

1. **Keep**: Tests for exported pure functions (`isOnFirstLine`, `isOnLastLine`, `shouldExitOnArrowKey`)
2. **Delete**: All tests that define and test local reimplementations
3. **Delete**: Mock setup utilities no longer needed

### File Structure After Refactor

```
MermaidDiagramView.test.tsx (~180 lines)
├── Test Utilities (if any needed)
├── describe('isOnFirstLine')           ~42 lines (keep)
├── describe('isOnLastLine')            ~54 lines (keep)
└── describe('shouldExitOnArrowKey')    ~80 lines (keep)
```

---

## Implementation Phases

### Phase 1: Verify E2E Coverage

**Goal**: Confirm Playwright tests cover behaviors being removed from unit tests.

**Key Steps**:
1. Review `e2e/mermaid-interactions.spec.ts` against unit tests being deleted
2. Verify these behaviors are tested:
   - Toggle button entry/exit
   - Double-click entry
   - Keyboard exit (Escape, Enter, ArrowUp on first line, ArrowDown on last line)
   - Newline insertion (Shift+Enter, Ctrl+Enter, Meta+Enter)
   - Blur behavior

**Verification**: Run `npm run test:e2e` to confirm E2E tests pass.

**Dependencies**: None

---

### Phase 2: Delete Reimplementation Tests

**Goal**: Remove all test sections that test local reimplementations.

**Components Affected**: `MermaidDiagramView.test.tsx`

**Key Steps**:
1. Delete lines 45-78 (Ephemeral ID Generation Tests)
2. Delete lines 84-107 (View Mode State Tests)
3. Delete lines 113-134 (Render State Tests)
4. Delete lines 140-164 (Render Result Type Guard Tests)
5. Delete lines 170-214 (renderDiagram Behavior Tests)
6. Delete lines 220-248 (Code Editing State Tests)
7. Delete lines 254-297 (Keyboard Event Handlers Tests - `shouldSaveOnKeyDown`)
8. Delete lines 303-390 (Newline Insertion Logic Tests)
9. Delete lines 396-450 (Debounce Logic Tests)
10. Delete lines 456-484 (CSS Class Generation Tests)
11. Delete lines 489-553 (Double-Click Handler Tests)
12. Delete lines 559-593 (Toggle Button State Tests)
13. Delete lines 599-620 (Error Display Tests)
14. Delete lines 626-651 (Node Attrs Interface Tests)
15. Delete lines 845-877 (Blur Handler with Exit Flag Tests)

**Dependencies**: Phase 1 complete

**Verification**: File compiles and remaining tests are syntactically valid.

---

### Phase 3: Clean Up Unused Utilities

**Goal**: Remove test utilities that are no longer needed.

**Components Affected**: `MermaidDiagramView.test.tsx`

**Key Steps**:
1. Delete `createMockRenderDiagram()` function (lines 21-25) - no longer used
2. Delete local `isRenderError()` type guard (lines 30-32) - no longer used
3. Delete local `isRenderSuccess()` type guard (lines 37-39) - no longer used
4. Delete `beforeEach` blocks that set up mocks (if any remain)
5. Remove unused imports (e.g., `vi`, `beforeEach` if no longer used, `RenderResult`, `RenderError`, `RenderSuccess`)

**Dependencies**: Phase 2 complete

**Verification**: No TypeScript compilation errors, no unused variable warnings.

---

### Phase 4: Update File Header Comment

**Goal**: Update the file comment to reflect its actual purpose.

**Components Affected**: `MermaidDiagramView.test.tsx`

**Key Steps**:
1. Update the file header comment (lines 1-8) to reflect the new scope:

```typescript
/**
 * @vitest-environment node
 *
 * Unit tests for exported pure functions from MermaidDiagramView.
 *
 * Tests focus on boundary detection utilities used for keyboard navigation:
 * - isOnFirstLine: Detects if cursor is on the first line of text
 * - isOnLastLine: Detects if cursor is on the last line of text
 * - shouldExitOnArrowKey: Determines when arrow keys should exit the edit area
 *
 * Component behavior (UI interactions, state management) is tested
 * via Playwright E2E tests in e2e/mermaid-interactions.spec.ts
 */
```

**Dependencies**: Phase 3 complete

**Verification**: Comment accurately reflects file contents.

---

### Phase 5: Run Tests and Verify

**Goal**: Ensure all remaining tests pass.

**Key Steps**:
1. Run `npm run test:run` to execute unit tests
2. Run `npm run test:e2e` to execute E2E tests
3. Verify no regressions

**Dependencies**: Phase 4 complete

**Verification**:
- Unit tests pass
- E2E tests pass
- No TypeScript compilation errors

---

## Final File Structure

After refactoring, `MermaidDiagramView.test.tsx` will contain:

```typescript
/**
 * @vitest-environment node
 *
 * Unit tests for exported pure functions from MermaidDiagramView.
 * (header comment as described in Phase 4)
 */

import { describe, it, expect } from 'vitest';
import { isOnFirstLine, isOnLastLine, shouldExitOnArrowKey } from './MermaidDiagramView';

// ============================================================================
// Textarea Boundary Detection Tests
// ============================================================================

describe('isOnFirstLine', () => { ... });    // ~42 lines

describe('isOnLastLine', () => { ... });     // ~54 lines

// ============================================================================
// Exit Navigation Decision Logic Tests
// ============================================================================

describe('shouldExitOnArrowKey', () => { ... });  // ~80 lines
```

**Estimated final line count**: ~180 lines (down from ~877)

---

## Testing Strategy

### Unit Tests (Vitest)
- Test pure functions: `isOnFirstLine`, `isOnLastLine`, `shouldExitOnArrowKey`
- These are boundary detection utilities with well-defined inputs/outputs
- Edge cases: empty string, single line, multi-line, trailing newlines

### E2E Tests (Playwright)
- Test actual component behavior in browser
- Already comprehensive in `e2e/mermaid-interactions.spec.ts`
- Covers: entry methods, exit methods, newline insertion, auto-expand

---

## Open Questions / Decisions Needed

None - the plan is straightforward deletion of tests that provide false confidence.

---

## Risk Mitigation

1. **Risk**: Deleting tests that actually catch bugs
   - **Mitigation**: E2E tests provide real coverage of component behavior
   - **Verification**: Run E2E tests before and after to confirm no regression

2. **Risk**: Removing tests that document expected behavior
   - **Mitigation**: E2E test names clearly document behavior (e.g., "GIVEN mermaid in code mode WHEN Escape pressed THEN saves and exits")

---

## Summary

This refactor removes ~700 lines of tests that:
- Test local reimplementations instead of production code
- Provide false confidence (tests pass even if production code is wrong)
- Create maintenance burden (two places to update)

The remaining ~180 lines test actual exported functions. Component behavior is thoroughly covered by existing Playwright E2E tests.
