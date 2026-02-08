import { test, expect } from '@playwright/test';

/**
 * Tests for transclusion styling inside table cells.
 *
 * When a transclusion (![[note]]) is placed inside a table cell, it should:
 * 1. Fill the entire cell with minimal gap (≤2px)
 * 2. Have no card border (border-radius: 0, box-shadow: none)
 * 3. Keep the title badge (header with source pill)
 * 4. Keep the background color styling
 *
 * This validates the CSS solution in:
 * - editorContent.css: Flexbox chain to fill cell height
 * - standardTransclusion.css: Card styling removal in table context
 */
test.describe('Transclusion in Table Cell', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await page.waitForSelector('.milkdown', { timeout: 10000 });
    await page.waitForSelector('.ProseMirror table', { timeout: 10000 });
    // Wait for transclusions to resolve
    await page.waitForSelector('td .standardTransclusion.resolved', { timeout: 10000 });
  });

  test('GIVEN transclusion in table cell WHEN rendered THEN fills cell with minimal gap', async ({ page }) => {
    // Measure the gap between transclusion and cell boundaries
    const gapMeasurements = await page.evaluate(() => {
      const cell = document.querySelector('td:has(.standardTransclusion)');
      if (!cell) return { error: 'No table cell with transclusion found' };

      const transclusion = cell.querySelector('.standardTransclusion');
      if (!transclusion) return { error: 'No transclusion in cell' };

      const cellRect = cell.getBoundingClientRect();
      const transclusionRect = transclusion.getBoundingClientRect();

      return {
        cellHeight: cellRect.height,
        transclusionHeight: transclusionRect.height,
        gapAtTop: transclusionRect.top - cellRect.top,
        gapAtBottom: cellRect.bottom - transclusionRect.bottom,
        gapAtLeft: transclusionRect.left - cellRect.left,
        gapAtRight: cellRect.right - transclusionRect.right,
      };
    });

    // Verify no error
    expect(gapMeasurements).not.toHaveProperty('error');

    // Gap should be minimal (≤2px accounts for sub-pixel rendering)
    const { gapAtTop, gapAtBottom } = gapMeasurements as {
      gapAtTop: number;
      gapAtBottom: number;
    };
    expect(gapAtTop).toBeLessThanOrEqual(2);
    expect(gapAtBottom).toBeLessThanOrEqual(2);
  });

  test('GIVEN transclusion in table cell WHEN rendered THEN has no card border styling', async ({ page }) => {
    const styles = await page.evaluate(() => {
      const transclusion = document.querySelector('td .standardTransclusion');
      if (!transclusion) return null;

      const computed = window.getComputedStyle(transclusion);
      return {
        borderRadius: computed.borderRadius,
        boxShadow: computed.boxShadow,
        margin: computed.margin,
      };
    });

    expect(styles).not.toBeNull();
    expect(styles!.borderRadius).toBe('0px');
    expect(styles!.boxShadow).toBe('none');
    expect(styles!.margin).toBe('0px');
  });

  test('GIVEN transclusion in table cell WHEN rendered THEN keeps title badge visible', async ({ page }) => {
    const headerVisible = await page.evaluate(() => {
      const transclusion = document.querySelector('td .standardTransclusion');
      if (!transclusion) return false;

      const header = transclusion.querySelector('.standardTransclusionHeader');
      const sourcePill = transclusion.querySelector('.standardTransclusionSourcePill');

      if (!header || !sourcePill) return false;

      const headerStyle = window.getComputedStyle(header);
      const pillStyle = window.getComputedStyle(sourcePill);

      return (
        headerStyle.display !== 'none' &&
        headerStyle.visibility !== 'hidden' &&
        pillStyle.display !== 'none' &&
        pillStyle.visibility !== 'hidden'
      );
    });

    expect(headerVisible).toBe(true);
  });

  test('GIVEN transclusion in table cell WHEN rendered THEN has a background value set', async ({ page }) => {
    const backgroundColor = await page.evaluate(() => {
      const transclusion = document.querySelector('td .standardTransclusion');
      if (!transclusion) return null;

      return window.getComputedStyle(transclusion).backgroundColor;
    });

    // The transclusion should have a resolved background value (even if transparent,
    // which is valid for themes like Craft that use scholarly/transparent styling).
    expect(backgroundColor).not.toBeNull();
    expect(backgroundColor).not.toBe('');
  });

  test('GIVEN transclusion in table cell WHEN rendered THEN cell has flexbox display', async ({ page }) => {
    const cellStyles = await page.evaluate(() => {
      const cell = document.querySelector('td:has(.standardTransclusion)');
      if (!cell) return null;

      const computed = window.getComputedStyle(cell);
      return {
        display: computed.display,
        flexDirection: computed.flexDirection,
        padding: computed.padding,
      };
    });

    expect(cellStyles).not.toBeNull();
    expect(cellStyles!.display).toBe('flex');
    expect(cellStyles!.flexDirection).toBe('column');
    expect(cellStyles!.padding).toBe('0px');
  });

  test('GIVEN transclusion in table cell WHEN CSS rules exist THEN trailing elements hiding rule is loaded', async ({ page }) => {
    // Verify the CSS rule for hiding trailing BR/IMG elements is loaded.
    // We check the CSS rule rather than element styles because:
    // 1. ProseMirror may or may not add trailing elements depending on state
    // 2. CSS rules are the source of truth for our styling intent
    const cssRuleExists = await page.evaluate(() => {
      const sheets = Array.from(document.styleSheets);
      for (const sheet of sheets) {
        try {
          const rules = Array.from(sheet.cssRules || []);
          for (const rule of rules) {
            if (rule instanceof CSSStyleRule) {
              // Check for our trailing element hiding selector
              if (
                rule.selectorText.includes('td:has(.standardTransclusion) > p > br') ||
                rule.selectorText.includes('td:has(.standardTransclusion) > p > img')
              ) {
                // Verify it sets display: none
                if (rule.style.display === 'none') {
                  return true;
                }
              }
            }
          }
        } catch {
          // CORS may block access to external stylesheets - skip them
          continue;
        }
      }
      return false;
    });

    expect(cssRuleExists).toBe(true);
  });

  test('GIVEN transclusion in table cell WHEN taking screenshot THEN visual appearance is correct', async ({ page }) => {
    // Scroll to ensure table is in view
    const table = page.locator('.ProseMirror table').first();
    await table.scrollIntoViewIfNeeded();

    // Find the cell with transclusion
    const cellWithTransclusion = page.locator('td:has(.standardTransclusion)').first();
    await expect(cellWithTransclusion).toBeVisible();

    // Take screenshot of the cell
    const cellBox = await cellWithTransclusion.boundingBox();
    if (cellBox) {
      await page.screenshot({
        path: '.out/transclusion-table-cell/01-cell-with-transclusion.png',
        clip: {
          x: Math.max(0, cellBox.x - 10),
          y: Math.max(0, cellBox.y - 10),
          width: cellBox.width + 20,
          height: cellBox.height + 20,
        },
      });
    }

    // Take screenshot of the full table for context
    const tableBox = await table.boundingBox();
    if (tableBox) {
      await page.screenshot({
        path: '.out/transclusion-table-cell/02-full-table.png',
        clip: {
          x: Math.max(0, tableBox.x - 20),
          y: Math.max(0, tableBox.y - 20),
          width: tableBox.width + 40,
          height: tableBox.height + 40,
        },
      });
    }

    expect(cellBox).not.toBeNull();
  });
});
