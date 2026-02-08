# Test Fixtures System - Implementation Summary

## What Was Implemented

A URL-based test fixtures system that enables E2E tests to load focused, minimal markdown content instead of the complex `DEFAULT_MARKDOWN`.

## Key Files Changed

| File | Change |
|------|--------|
| `src/internal/dev/test-fixtures.ts` | **NEW** - Fixture definitions and registry |
| `src/internal/dev/DevBootstrapApp.tsx` | Added `initialMarkdown` prop |
| `src/internal/dev/index.ts` | Exported new types |
| `src/App.tsx` | URL query param parsing for fixtures |
| `e2e/helpers/editor-helpers.ts` | Added `gotoWithFixture()` helper |
| `e2e/table-navigation.spec.ts` | Unskipped, uses `simple-table` fixture |
| `e2e/mermaid-interactions.spec.ts` | Unskipped M-E3/M-E4, uses `mermaid-with-paragraphs` fixture |

## Available Fixtures

| Fixture ID | Description | Tests Using It |
|------------|-------------|----------------|
| `simple-table` | 2x2 table with plain text cells | T-N1, T-N2, T-N3 (table navigation) |
| `mermaid-with-paragraphs` | Mermaid block with paragraphs above/below | M-E3, M-E4 (cursor entry) |

## Usage in E2E Tests

```typescript
import { gotoWithFixture } from './helpers/editor-helpers';

test.beforeEach(async ({ page }) => {
  await gotoWithFixture(page, 'simple-table');
});
```

Or via direct URL:
```typescript
await page.goto('/?fixture=simple-table');
await waitForEditorReady(page);
```

## Deviations from Plan

1. **Merged fixtures**: Per reviewer feedback, merged `mermaid-paragraph-above` and `mermaid-paragraph-below` into single `mermaid-with-paragraphs` fixture (DRY)

2. **Added timing waits**: Table and mermaid tests required `waitForTimeout()` calls after click/keyboard actions for reliable ProseMirror processing:
   - 100ms after cell clicks for focus establishment
   - 50ms after Tab/arrow key presses for navigation processing

3. **Different cursor positioning for M-E4**: Instead of `Control+End` + `Home`, used direct paragraph click + `Home` for more reliable cursor positioning at visual boundary

## Test Results

All 46 E2E tests pass consistently (verified across 3 consecutive runs):
- 3 table navigation tests (previously skipped)
- 2 mermaid entry tests (previously skipped)
- 41 existing tests (unchanged behavior)

## Adding New Fixtures

1. Add fixture definition to `src/internal/dev/test-fixtures.ts`
2. Add fixture ID to the `FixtureId` type
3. Add fixture to `TEST_FIXTURES` map
4. Use `gotoWithFixture(page, 'new-fixture-id')` in tests
