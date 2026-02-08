import { test, expect, Locator } from '@playwright/test';
import { gotoWithFixture, waitForTable } from './helpers/editor-helpers';

/**
 * Tests for Craft theme scholarly table design.
 *
 * The Craft theme renders tables with a scholarly appearance:
 * - Horizontal rules only (no vertical column separators)
 * - 2px header-to-body separator (emphasized header rule)
 * - 1px row separators between data rows
 * - No outer border, no border-radius
 */
test.describe('Craft Table Design', () => {
  test.describe('GIVEN a table rendered with the Craft theme', () => {
    let table: Locator;

    test.beforeEach(async ({ page }) => {
      await gotoWithFixture(page, 'craft-table');
      table = await waitForTable(page);
    });

    test('THEN it should display Craft scholarly style (screenshot)', async () => {
      // THEN: visual verification via screenshot
      await expect(table).toHaveScreenshot('craft-table-scholarly.png');
    });

    test('THEN header cells should have 2px bottom border', async () => {
      // WHEN: inspect header cell computed styles
      const headerCell = table.locator('th').first();
      const borderBottom = await headerCell.evaluate(
        (el) => getComputedStyle(el).borderBottomWidth
      );

      // THEN: scholarly emphasized header rule
      expect(borderBottom).toBe('2px');
    });

    test('THEN header cells should have no right border', async () => {
      // WHEN
      const headerCell = table.locator('th').first();
      const borderRight = await headerCell.evaluate(
        (el) => getComputedStyle(el).borderRightWidth
      );

      // THEN: no vertical column separator
      expect(borderRight).toBe('0px');
    });

    test('THEN body cells should have 1px bottom border', async () => {
      // WHEN: inspect first body cell
      const bodyCell = table.locator('td').first();
      const borderBottom = await bodyCell.evaluate(
        (el) => getComputedStyle(el).borderBottomWidth
      );

      // THEN: subtle row separator
      expect(borderBottom).toBe('1px');
    });

    test('THEN body cells should have no right border', async () => {
      // WHEN
      const bodyCell = table.locator('td').first();
      const borderRight = await bodyCell.evaluate(
        (el) => getComputedStyle(el).borderRightWidth
      );

      // THEN: no vertical column separator
      expect(borderRight).toBe('0px');
    });

    test('THEN table should have 0px border-radius', async () => {
      // WHEN
      const borderRadius = await table.evaluate(
        (el) => getComputedStyle(el).borderRadius
      );

      // THEN: Craft sets borderRadius: '0'
      expect(borderRadius).toBe('0px');
    });
  });
});
