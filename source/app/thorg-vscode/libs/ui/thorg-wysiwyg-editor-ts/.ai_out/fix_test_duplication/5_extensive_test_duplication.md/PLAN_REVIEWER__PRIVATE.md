# Plan Review - Private Notes

## Analysis Process

1. Read the plan at `PLANNER__PUBLIC.md` - 263 lines
2. Read the test file being modified - 877 lines
3. Read the E2E tests to verify coverage claims - 517 lines
4. Read the production component to confirm what is exported - 498 lines

## Key Observations

### The problem is real and significant

Looking at the test file, the pattern is clear. For example, lines 254-297:

```typescript
describe('Keyboard Event Handlers', () => {
  // ...
  function shouldSaveOnKeyDown(key: string, modifiers: KeyModifiers = {}): boolean {
    const { shiftKey = false, ctrlKey = false, metaKey = false } = modifiers;
    if (key === 'Escape') return true;
    if (key === 'Enter' && !shiftKey && !ctrlKey && !metaKey) return true;
    return false;
  }
  // Tests call this local function, not production code
});
```

Meanwhile, the production code in `MermaidDiagramView.tsx` has this logic embedded in `handleKeyDown` (lines 392-422) - it is NOT exported. So these tests literally cannot test the real behavior.

### What IS exported from production

From `MermaidDiagramView.tsx`:
- `isOnFirstLine` (line 77) - exported
- `isOnLastLine` (line 85) - exported
- `shouldExitOnArrowKey` (line 98) - exported
- `MermaidDiagramView` (line 129) - exported (component)

The tests for `isOnFirstLine`, `isOnLastLine`, and `shouldExitOnArrowKey` (lines 657-839) are legitimate - they call the actual exported functions.

### E2E coverage verification

The E2E tests comprehensively cover:

| Deleted Unit Test Behavior | E2E Coverage |
|---------------------------|--------------|
| Toggle button entry/exit | M-E1, M-X1 |
| Double-click entry | M-E2 |
| Escape to save/exit | M-X2 |
| Enter to save/exit | M-X3 |
| ArrowUp on first line exits | M-X4 |
| ArrowDown on last line exits | M-X5 |
| Arrow in middle does not exit | M-X6 |
| Blur saves/exits | M-X7 |
| Ctrl+Enter inserts newline | M-N1 |
| Meta+Enter inserts newline | M-N2 |
| Shift+Enter inserts newline | M-N3 |

### Some local reimplementations may differ from production

Example: The local `shouldSaveOnKeyDown` function (test file line 265-270) handles Escape and Enter. But the production `handleKeyDown` (component lines 392-422) has more nuanced logic including the Ctrl/Meta+Enter handling and ArrowUp/ArrowDown detection.

This is exactly why these tests are dangerous - they may pass while production behaves differently.

### Line count math

Keeping:
- `isOnFirstLine` tests: lines 657-699 = 42 lines
- `isOnLastLine` tests: lines 701-754 = 53 lines
- `shouldExitOnArrowKey` tests: lines 760-839 = 79 lines
- Boilerplate (imports, header): ~20 lines

Total kept: ~194 lines (plan estimates ~180)

Deleted: 877 - 194 = ~683 lines

## Why APPROVED WITH MINOR REVISIONS

The plan is fundamentally correct:
1. Correctly identifies the problem (tests test reimplementations, not production)
2. Correctly identifies what to keep (tests for exported pure functions)
3. Correctly relies on E2E for component behavior
4. E2E coverage is genuinely comprehensive

Minor issues:
1. Line number deletion order needs clarification
2. Could consolidate phases 2-4
3. Should explicitly run unit tests in verification steps

These are execution details, not plan flaws.

## Risk Assessment

**Low risk**: We are deleting tests that provide false confidence. The E2E tests cover the same behaviors against real component code. The pure function unit tests remain.

**Only risk**: If E2E tests are flaky or skipped, coverage could silently drop. But this is a general CI concern, not specific to this change.

## Recommendation

Approve with minor revisions. This is a clean refactor that improves test quality by removing misleading tests.
