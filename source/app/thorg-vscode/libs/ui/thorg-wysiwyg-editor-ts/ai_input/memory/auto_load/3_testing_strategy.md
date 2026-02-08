## Testing Strategy

The project follows a collocated testing approach - test files are placed alongside the source files they test:

```
src/
  |- feature.ts           # Source file
  |- feature.test.ts      # Test file for feature.ts
```

### Test Structure

Tests use Vitest and follow the BDD GIVEN/WHEN/THEN pattern:

```typescript
import { describe, it, expect } from 'vitest';
import { myFunction } from './myFile';

describe('My Feature', () => {
  describe('GIVEN some initial state', () => {
    it('WHEN action occurs THEN expected result', () => {
      // Arrange (GIVEN)
      const input = setupTestData();
      
      // Act (WHEN)
      const result = myFunction(input);
      
      // Assert (THEN)
      expect(result).toBe(expectedResult);
    });
  });
});
```

### Testing Best Practices

- **One assertion per test block**: Structure tests with separate `it` blocks for each assertion
- **Data-driven tests**: Use parameterized tests to eliminate code duplication
- **Avoid duplicate GIVEN/WHEN**: Use `describe` to group related tests
- **Never use blind delays**: Use `waitFor`, `findBy*` queries, or proper async utilities
- **Tests must fail explicitly**: Never silently skip or mask test failures

### UI Component Testing
- Use React Testing Library for component tests
- Test behavior, not implementation details
- Query by accessible roles/labels when possible

### Testing Notes
- Vitest configured with `globals: true` (no need to import `describe`, `it`, `expect`)
- jsdom environment for DOM testing
- Jest-DOM matchers available via setup file

### Playwright E2E Testing

E2E tests live in `e2e/` directory and use Playwright.

**Commands:**
```bash
npm run test        # Runs unit (vitest) + E2E (playwright)
npm run test:unit   # Fast unit tests only (watch mode)
npm run test:e2e    # Playwright E2E tests only
```

**Configuration:** `playwright.config.ts`
- Uses port 5174 (avoids conflict with dev server on 5173)
- Auto-starts dev server via `webServer` config
- Chromium only, clipboard permissions enabled

**When to use Playwright:**
- UI behavior changes (interactions, events)
- Visual changes (take screenshots to verify)
- Integration testing browser APIs (clipboard, drag-drop)

**Test structure:**
```typescript
import { test, expect } from '@playwright/test';

test.describe('Feature', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await page.waitForSelector('.milkdown');
  });

  test('GIVEN x WHEN y THEN z', async ({ page }) => {
    // Arrange, Act, Assert
  });
});
```

**Screenshots:** Playwright auto-captures on failure via `screenshot: 'only-on-failure'` config. Manual screenshots for visual verification tests save to `.out/` (do NOT commit screenshots).

**Test Fixtures:** Load focused content to avoid flaky tests caused by complex DEFAULT_MARKDOWN:
```typescript
import { gotoWithFixture } from './helpers/editor-helpers';

test.beforeEach(async ({ page }) => {
  await gotoWithFixture(page, 'simple-table');  // Loads minimal content
});
```

Available fixtures (defined in `src/internal/dev/test-fixtures.ts`):
- `simple-table` - 2x2 table with plain text cells (no wiki-links/transclusions)
- `mermaid-with-paragraphs` - Mermaid block with paragraphs above/below

Adding new fixtures:
1. Add fixture to `src/internal/dev/test-fixtures.ts`
2. Add fixture ID to `FixtureId` type
3. Use via `gotoWithFixture(page, 'new-fixture-id')` or `/?fixture=new-fixture-id`
