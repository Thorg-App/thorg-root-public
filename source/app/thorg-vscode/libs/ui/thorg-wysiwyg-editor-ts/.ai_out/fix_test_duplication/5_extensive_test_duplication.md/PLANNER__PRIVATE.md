# PLANNER Private Notes: Test Duplication Fix

## Analysis Summary

### File Structure Breakdown

The test file has clear sections marked by comment banners. Here's the mapping:

| Lines | Section | Keep/Delete | Reason |
|-------|---------|-------------|--------|
| 1-9 | Header comment | MODIFY | Update to reflect new scope |
| 10-12 | Imports | MODIFY | Remove unused imports |
| 14-25 | Test Utilities | DELETE | Mock functions no longer needed |
| 27-39 | Type guards | DELETE | Local reimplementations |
| 42-78 | Ephemeral ID Generation | DELETE | Tests local reimplementation |
| 80-107 | View Mode State | DELETE | Tests trivial variable assignment |
| 109-134 | Render State | DELETE | Tests type/state logic locally |
| 136-164 | Render Result Type Guards | DELETE | Tests local reimplementations |
| 166-214 | renderDiagram Behavior | DELETE | Tests mock contract |
| 216-248 | Code Editing State | DELETE | Tests variable assignment |
| 250-297 | Keyboard Event Handlers | DELETE | Tests local `shouldSaveOnKeyDown` |
| 299-390 | Newline Insertion Logic | DELETE | Tests local `insertNewlineAtCursor` |
| 392-450 | Debounce Logic | DELETE | Tests local debounce simulation |
| 452-484 | CSS Class Generation | DELETE | Tests local `generateClassName` |
| 486-553 | Double-Click Handler | DELETE | Tests local simulation |
| 555-593 | Toggle Button State | DELETE | Tests local icon/label functions |
| 595-620 | Error Display | DELETE | Tests local type guard usage |
| 622-651 | Node Attrs Interface | DELETE | Tests TypeScript interface shape |
| 653-699 | isOnFirstLine | KEEP | Tests actual exported function |
| 701-754 | isOnLastLine | KEEP | Tests actual exported function |
| 756-839 | shouldExitOnArrowKey | KEEP | Tests actual exported function |
| 841-877 | Blur Handler | DELETE | Tests local `shouldSaveOnBlur` |

### The Core Problem Pattern

Every deleted section follows this anti-pattern:

```typescript
describe('Some Feature', () => {
  // 1. Define a local function that MIMICS production code
  function someFunction() {
    // reimplementation of production logic
  }

  // 2. Test the LOCAL function, not the production code
  it('should do something', () => {
    expect(someFunction()).toBe(expected);
  });
});
```

This creates tests that:
- Pass even if production code is completely broken
- Need maintenance when production code changes (but in a different file)
- Give false confidence in code coverage metrics

### E2E Coverage Verification

I checked `e2e/mermaid-interactions.spec.ts` and confirmed coverage:

| Unit Test Section | Covered By E2E Test |
|-------------------|---------------------|
| `shouldSaveOnKeyDown` (Escape) | M-X2: Escape pressed |
| `shouldSaveOnKeyDown` (Enter) | M-X3: Enter pressed |
| `shouldSaveOnKeyDown` (modifiers) | M-N1/M-N2/M-N3: Ctrl/Meta/Shift+Enter |
| `insertNewlineAtCursor` | M-N1/M-N2/M-N3: Newline insertion |
| `handleDoubleClickResult` | M-E2: Double-click entry |
| `shouldSaveOnBlur` | M-X7: Clicking outside |
| View mode toggling | M-E1, M-X1: Toggle button |
| Arrow key exit | M-X4, M-X5, M-X6: ArrowUp/Down on boundary |

### Why Type Guard Tests Are Deleted

The file has:
```typescript
function isRenderError(result: RenderResult): result is RenderError {
  return 'error' in result;
}
```

Then tests this LOCAL function. The production `isRenderError` is in `mermaidRenderer.ts`. If production code changes to use a different property check, these tests would still pass.

### Import Changes Needed

Before:
```typescript
import { describe, it, expect, vi, beforeEach } from 'vitest';
import type { RenderResult, RenderError, RenderSuccess } from './mermaidRenderer';
import { isOnFirstLine, isOnLastLine, shouldExitOnArrowKey } from './MermaidDiagramView';
```

After:
```typescript
import { describe, it, expect } from 'vitest';
import { isOnFirstLine, isOnLastLine, shouldExitOnArrowKey } from './MermaidDiagramView';
```

### Decision: Keep vs Delete Type Guard Tests

I chose to DELETE the type guard tests because:
1. They test LOCAL reimplementations
2. The type guards are trivial (`'error' in result`)
3. E2E tests verify the actual component handles errors correctly
4. If we wanted to unit test type guards, we should import and test the real ones from `mermaidRenderer.ts`

### Considerations Not Included in Public Plan

1. **Could we export and test more functions?**
   - Functions like `generateClassName`, `shouldSaveOnKeyDown` could be exported
   - But they're internal implementation details
   - E2E tests verify the observable behavior
   - Exporting them creates a larger public API surface to maintain

2. **Could we use React Testing Library instead of deleting?**
   - Yes, but RTL tests for these behaviors would be slower
   - Playwright E2E already covers this comprehensively
   - Unit tests for pure functions + E2E for behavior is the right split

3. **Line count estimation**
   - isOnFirstLine: lines 657-699 = 43 lines
   - isOnLastLine: lines 701-754 = 54 lines
   - shouldExitOnArrowKey: lines 760-839 = 80 lines
   - Header + imports: ~15 lines
   - Total: ~190 lines (rounded to ~180 in plan)

### Execution Order Matters

The plan phases are sequenced carefully:
1. Phase 1 (verify E2E) - ensures safety net exists
2. Phase 2 (delete tests) - main deletion
3. Phase 3 (clean utilities) - can only happen after deletions
4. Phase 4 (update header) - cosmetic, last
5. Phase 5 (verify) - final sanity check

### Potential Issues During Execution

1. **Line numbers may shift**: The line numbers in the plan are based on current file. Implementor should work from bottom to top to avoid line number drift.

2. **Vitest global imports**: The file header says `@vitest-environment node` but uses `import { describe, it, expect } from 'vitest'`. This is correct - globals mode doesn't affect explicit imports.

3. **No beforeEach needed**: After cleanup, no test setup is needed since we're testing pure functions.
