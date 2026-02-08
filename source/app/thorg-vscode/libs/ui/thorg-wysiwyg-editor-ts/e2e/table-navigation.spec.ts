import { test, expect } from '@playwright/test';
import {
  gotoWithFixture,
  waitForTable,
  clickTableCell,
  getFocusedCellPosition,
} from './helpers/editor-helpers';

/**
 * Tests for table keyboard navigation behavior.
 *
 * These tests verify Tab and Shift+Tab navigation within table cells
 * as provided by Milkdown's GFM preset.
 *
 * Uses the 'simple-table' fixture which provides a clean 2x2 table
 * without wiki-links or transclusions that could interfere with focus.
 *
 * Simple table structure:
 *   Row 0 (header): Col A (idx 0) | Col B (idx 1)
 *   Row 1 (data):   A1 (idx 2)    | B1 (idx 3)
 *   Row 2 (data):   A2 (idx 4)    | B2 (idx 5)
 */

// -----------------------------------------------------------------------------
// Table Navigation Tests
// -----------------------------------------------------------------------------

test.describe('Table Cell Navigation', () => {
  test.beforeEach(async ({ page }) => {
    await gotoWithFixture(page, 'simple-table');
  });

  test('T-N1: GIVEN cursor in table cell WHEN Tab pressed THEN cursor moves to next cell', async ({
    page,
  }) => {
    // Arrange: Wait for table and click on first data cell
    const table = await waitForTable(page);

    // Click on first data cell A1 (index 2 - row 1, col 0)
    await clickTableCell(table, 2);

    // Wait for ProseMirror to process the click and establish focus
    await page.waitForTimeout(100);

    // Verify we're in the first data cell
    const initialPos = await getFocusedCellPosition(page);
    expect(initialPos).toEqual({ row: 1, col: 0 });

    // Act: Press Tab
    await page.keyboard.press('Tab');

    // Wait for ProseMirror to process the Tab navigation
    await page.waitForTimeout(50);

    // Assert: Cursor should move to next cell B1 (row 1, col 1)
    const newPos = await getFocusedCellPosition(page);
    expect(newPos).toEqual({ row: 1, col: 1 });
  });

  test('T-N2: GIVEN cursor in last cell of row WHEN Tab pressed THEN cursor moves to first cell of next row', async ({
    page,
  }) => {
    // Arrange: Wait for table and click on last cell of first data row
    const table = await waitForTable(page);

    // Click on last cell of first data row B1 (index 3 - row 1, col 1)
    await clickTableCell(table, 3);

    // Wait for ProseMirror to process the click and establish focus
    await page.waitForTimeout(100);

    // Verify we're in the last cell of row 1
    const initialPos = await getFocusedCellPosition(page);
    expect(initialPos).toEqual({ row: 1, col: 1 });

    // Act: Press Tab
    await page.keyboard.press('Tab');

    // Wait for ProseMirror to process the Tab navigation
    await page.waitForTimeout(50);

    // Assert: Cursor should move to first cell of next row A2 (row 2, col 0)
    const newPos = await getFocusedCellPosition(page);
    expect(newPos).toEqual({ row: 2, col: 0 });
  });

  test('T-N3: GIVEN cursor in table cell WHEN Shift+Tab pressed THEN cursor moves to previous cell', async ({
    page,
  }) => {
    // Arrange: Wait for table and click on second data cell (row 1, col 1)
    const table = await waitForTable(page);

    // Click on second data cell B1 (index 3 - row 1, col 1)
    await clickTableCell(table, 3);

    // Wait for ProseMirror to process the click and establish focus
    await page.waitForTimeout(100);

    // Verify we're in the second data cell (row 1, col 1)
    const initialPos = await getFocusedCellPosition(page);
    expect(initialPos).toEqual({ row: 1, col: 1 });

    // Act: Press Shift+Tab
    await page.keyboard.press('Shift+Tab');

    // Wait for ProseMirror to process the Tab navigation
    await page.waitForTimeout(50);

    // Assert: Cursor should move to previous cell A1 (row 1, col 0)
    const newPos = await getFocusedCellPosition(page);
    expect(newPos).toEqual({ row: 1, col: 0 });
  });
});
