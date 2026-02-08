# Implementation Review: Phase C -- Test Fixtures & Playwright E2E Tests

## Verdict: NEEDS_FIXES

One IMPORTANT issue (DRY violation in test setup) must be addressed. Everything else is solid.

## Summary

Phase C adds 3 focused test fixtures, 2 new Playwright E2E spec files (18 total tests), updates 2 existing test files for Craft theme compatibility, and applies a targeted CSS specificity fix. All 65 Playwright tests and all vitest tests pass. Screenshot baselines are committed and visually correct.

## Review Results

### Correctness: PASS
- All new Playwright tests pass (65/65 including 18 new)
- All vitest tests pass
- Screenshot baselines match expected Craft scholarly design
- CSS specificity fix is minimal and targeted (`.milkdown` ancestor prefix on 2 selectors)

### Completeness: PASS (against plan acceptance criteria)
- Plan Section 10: Fixtures `craft-table`, `craft-transclusion`, `craft-transclusion-nested` all added with correct structure
- Plan Section 12.1: `craft-table-design.spec.ts` covers screenshot + header border (2px bottom, 0px right) + body border (1px bottom, 0px right) + 0px border-radius
- Plan Section 12.2: `craft-transclusion-design.spec.ts` covers screenshot + all 4 border sides + border-radius + box-shadow + source pill (small-caps, transparent bg, no border, "source:" prefix) + gradient lines hidden + terminal marks visible
- Plan Section 12.3: `table-styling.spec.ts` updated for theme-agnostic assertions
- Plan Section 15: `transclusion-table-cell.spec.ts` background assertion updated

### Test Quality: NEEDS_FIXES (see IMPORTANT issue below)

### No Behavior Removed: PASS
- No existing tests were deleted
- 2 tests were relaxed (not removed): `table-styling.spec.ts` header background assertion and `transclusion-table-cell.spec.ts` background assertion
- Both relaxations are justified: the original assertions assumed a non-transparent background, which is no longer a universal invariant with the Craft scholarly theme
- The relaxed assertions still verify meaningful properties (value is defined and resolves)

### CSS Specificity Fix: PASS
- Targeted: only the table container selector modified (2 selectors gained `.milkdown` ancestor)
- Correct approach: increases specificity to beat the Tailwind prose `@media` rule
- Well-commented: explains WHY the prefix is needed
- Does not affect any other CSS rules

### Fixture Quality: PASS
- Each fixture is focused and minimal
- `craft-table`: 3 columns + 4 rows -- correct dimensions for testing both horizontal rules and absence of vertical borders
- `craft-transclusion`: single transclusion with surrounding paragraphs -- clean isolation
- `craft-transclusion-nested`: uses `features` note for nesting level verification
- All follow the existing `TestFixture` pattern with `id`, `description`, `markdown`
- `FixtureId` type union updated correctly

### Screenshot Baselines: PASS
- Table screenshot shows scholarly design: horizontal rules, no visible vertical borders, emphasized header rule
- Transclusion screenshot shows scholarly design: "source:" prefix, left border, transparent background, no card styling

## No CRITICAL Issues

## IMPORTANT Issues

### 1. DRY violation: Repeated test setup in E2E specs

Both new spec files repeat the same setup code in every test body instead of using `test.beforeEach`, which is the established pattern in this codebase (used by `table-navigation.spec.ts`, `table-styling.spec.ts`, `transclusion-table-cell.spec.ts`, `mermaid-interactions.spec.ts`, etc.).

**`craft-transclusion-design.spec.ts`** repeats this 3-line block 12 times:
```typescript
await gotoWithFixture(page, 'craft-transclusion');
const transclusion = page.locator('.standardTransclusion').first();
await transclusion.waitFor({ state: 'visible' });
```

**`craft-table-design.spec.ts`** repeats this 2-line block 6 times:
```typescript
await gotoWithFixture(page, 'craft-table');
const table = await waitForTable(page);
```

**Fix:** Extract shared setup into `test.beforeEach` blocks. For the transclusion spec, store the locator in a variable that can be reused. Example:

```typescript
test.describe('Craft Transclusion Design', () => {
  test.describe('GIVEN a transclusion rendered with the Craft theme', () => {
    let transclusion: Locator;

    test.beforeEach(async ({ page }) => {
      await gotoWithFixture(page, 'craft-transclusion');
      transclusion = page.locator('.standardTransclusion').first();
      await transclusion.waitFor({ state: 'visible' });
    });

    test('THEN container should have 1px left border', async () => {
      const borderLeftWidth = await transclusion.evaluate(
        (el) => getComputedStyle(el).borderLeftWidth
      );
      expect(borderLeftWidth).toBe('1px');
    });
    // ...
  });
});
```

Similarly for the table spec. This follows the established codebase pattern and reduces duplication significantly.

For the source pill tests within the transclusion spec, you could add a nested `describe` with its own `beforeEach` that locates the pill:

```typescript
test.describe('AND inspecting the source pill', () => {
  let pill: Locator;

  test.beforeEach(async ({ page }) => {
    pill = page.locator('.standardTransclusionSourcePill').first();
    await pill.waitFor({ state: 'visible' });
  });

  test('THEN it should have small-caps font variant', async () => {
    // ...
  });
});
```

## Suggestions (Minor, Non-Blocking)

### 1. `waitForEditorReady` imported but unused in `craft-transclusion-design.spec.ts`

Line 2 imports `waitForEditorReady` from the helpers, but it's never called directly -- `gotoWithFixture` already calls it internally. The import should be removed.

File: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/e2e/craft-transclusion-design.spec.ts`, line 2.

### 2. `craft-transclusion-nested` fixture defined but not used in any test

The fixture is registered in `test-fixtures.ts` but no spec file references it. The plan (Section 11, C1) mentions it for nesting level verification, but no corresponding test was written. This is fine for now (the fixture is small and provides a foundation for future tests), but documenting that it's intentionally "test-fixture-only for now" would be helpful.
