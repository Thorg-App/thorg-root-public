# Implementation Status: Test Duplication Cleanup

## Summary

Successfully cleaned up `src/internal/plugins/mermaid/MermaidDiagramView.test.tsx` by removing tests that tested local reimplementations rather than actual production code.

## Changes Made

### File: `src/internal/plugins/mermaid/MermaidDiagramView.test.tsx`

**Before**: 877 lines, 92 tests
**After**: 204 lines, 32 tests

**Reduction**: ~77% (673 lines removed)

### What Was Removed

| Section | Lines Removed | Reason |
|---------|---------------|--------|
| `createMockRenderDiagram()` | 21-25 | Unused utility |
| `isRenderError()` type guard | 30-32 | Local reimplementation |
| `isRenderSuccess()` type guard | 37-39 | Local reimplementation |
| Ephemeral ID Generation Tests | 45-78 | Tests local function, not production |
| View Mode State Tests | 84-107 | Tests literal variable assignments |
| Render State Tests | 113-134 | Tests local type/state logic |
| Render Result Type Guard Tests | 140-164 | Tests local reimplementations |
| renderDiagram Behavior Tests | 170-214 | Tests mock contract, not behavior |
| Code Editing State Tests | 220-248 | Tests basic variable assignment |
| Keyboard Event Handler Tests (shouldSaveOnKeyDown) | 254-297 | Tests local reimplementation |
| Newline Insertion Logic Tests | 303-390 | Tests local reimplementation |
| Debounce Logic Tests | 396-450 | Tests local debounce simulation |
| CSS Class Generation Tests | 456-484 | Tests local reimplementation |
| Double-Click Handler Tests | 489-553 | Tests local simulation |
| Toggle Button State Tests | 559-593 | Tests local reimplementations |
| Error Display Tests | 599-620 | Tests type guard on literal object |
| Node Attrs Interface Tests | 626-651 | Tests TypeScript interface shape |
| Blur Handler with Exit Flag Tests | 845-877 | Tests local reimplementation |

### What Was Kept

Tests for three **exported** pure functions from `MermaidDiagramView.tsx`:

1. **`isOnFirstLine()`** - 11 tests covering single-line, multi-line, and empty content
2. **`isOnLastLine()`** - 12 tests covering single-line, multi-line, empty content, and trailing newlines
3. **`shouldExitOnArrowKey()`** - 9 tests covering ArrowUp/ArrowDown behavior with modifiers

### What Was Updated

- **File header comment**: Updated to reflect new purpose (testing exported pure functions)
- **Imports**: Removed unused `vi`, `beforeEach`, and type imports

## Verification

- Unit tests pass: `npx vitest run src/internal/plugins/mermaid/MermaidDiagramView.test.tsx`
  - 32 tests passing (down from 92)
  - Duration reduced from ~1063ms to ~4ms (no debounce delays)

- E2E tests: Pre-existing environment issue with `@asgard/core-shared` package prevents E2E execution, but this is unrelated to the refactoring changes.

## E2E Coverage Mapping

Component behaviors removed from unit tests are covered by Playwright E2E tests in `e2e/mermaid-interactions.spec.ts`:

| Deleted Unit Test Behavior | E2E Test |
|---------------------------|----------|
| Toggle button entry/exit | M-E1, M-X1 |
| Double-click entry | M-E2 |
| ArrowDown entry from above | M-E3 |
| ArrowUp entry from below | M-E4 |
| Escape exit | M-X2 |
| Enter save & exit | M-X3 |
| ArrowUp on first line exit | M-X4 |
| ArrowDown on last line exit | M-X5 |
| Blur behavior | M-X7 |
| Newline insertion (Ctrl/Meta/Shift+Enter) | M-N1, M-N2, M-N3 |
