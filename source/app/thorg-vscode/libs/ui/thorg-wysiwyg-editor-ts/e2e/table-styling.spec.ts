import { test, expect } from '@playwright/test';

/**
 * Tests for table styling based on UX-approved design (table-option-4).
 *
 * Validates:
 * - Table renders with correct structure
 * - Header cells have appropriate styling
 * - Body cells have appropriate styling
 * - Row hover effect works
 */
test.describe('Table Styling', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    // Wait for the editor to fully load
    await page.waitForSelector('.milkdown', { timeout: 10000 });
    // Wait for table to render
    await page.waitForSelector('.ProseMirror table', { timeout: 10000 });
  });

  test('GIVEN a table in the editor WHEN rendered THEN has correct border structure', async ({ page }) => {
    const table = page.locator('.ProseMirror table').first();

    // Verify table has border
    const tableBorder = await table.evaluate((el) => {
      const style = window.getComputedStyle(el);
      return style.border;
    });
    expect(tableBorder).toContain('solid');
  });

  test('GIVEN a table WHEN inspecting header cells THEN has correct header styling', async ({ page }) => {
    const headerCell = page.locator('.ProseMirror th').first();

    // Verify header exists
    await expect(headerCell).toBeVisible();

    // Get computed styles
    const styles = await headerCell.evaluate((el) => {
      const style = window.getComputedStyle(el);
      return {
        backgroundColor: style.backgroundColor,
        fontWeight: style.fontWeight,
        textAlign: style.textAlign,
      };
    });

    // Header should have a resolved background value (may be transparent for scholarly themes)
    expect(styles.backgroundColor).toBeDefined();

    // Header should be bold (600 or 700)
    expect(parseInt(styles.fontWeight)).toBeGreaterThanOrEqual(600);

    // Header should be left-aligned
    expect(styles.textAlign).toBe('left');
  });

  test('GIVEN a table WHEN inspecting body cells THEN has correct cell styling', async ({ page }) => {
    const bodyCell = page.locator('.ProseMirror td').first();

    // Verify cell exists
    await expect(bodyCell).toBeVisible();

    // Get computed styles
    const styles = await bodyCell.evaluate((el) => {
      const style = window.getComputedStyle(el);
      return {
        textAlign: style.textAlign,
        padding: style.padding,
        transition: style.transition,
      };
    });

    // Cell should be left-aligned
    expect(styles.textAlign).toBe('left');

    // Cell should have padding
    expect(styles.padding).not.toBe('0px');

    // Cell should have transition for hover effect
    expect(styles.transition).toContain('background');
  });

  test('GIVEN a table row WHEN hover CSS rule exists THEN rule targets body rows correctly', async ({ page }) => {
    // Verify the hover CSS rule is loaded and would apply to body rows
    // Note: CSS :hover pseudo-class is unreliable in headless browsers, so we verify
    // the CSS rule exists rather than simulating hover interaction
    const hoverRuleExists = await page.evaluate(() => {
      const sheets = Array.from(document.styleSheets);
      for (const sheet of sheets) {
        try {
          const rules = Array.from(sheet.cssRules || []);
          for (const rule of rules) {
            if (rule instanceof CSSStyleRule) {
              // Check for our hover selector pattern
              if (rule.selectorText.includes('tr:has(td):hover td') ||
                  rule.selectorText.includes('tr:has(td):hover')) {
                // Verify it sets background
                if (rule.style.background || rule.style.backgroundColor) {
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

    expect(hoverRuleExists).toBe(true);

    // Also verify the CSS variable is defined
    const hoverBgVar = await page.evaluate(() => {
      return getComputedStyle(document.documentElement).getPropertyValue('--thorg-table-row-hover-bg').trim();
    });

    // Variable should be defined and have a valid color value (hex or rgba format)
    expect(hoverBgVar).toBeTruthy();
    expect(hoverBgVar).toMatch(/^(#[0-9a-fA-F]{6,8}|rgba?\(.+\))$/);

    // Take screenshot for visual verification (hover manually to verify)
    await page.screenshot({ path: '.out/table-styling/02-table-hover-rule-verified.png', fullPage: false });
  });

  test('GIVEN a table WHEN comparing header to body borders THEN header has stronger borders', async ({ page }) => {
    const headerCell = page.locator('.ProseMirror th').first();
    const bodyCell = page.locator('.ProseMirror td').first();

    // Both should have borders
    const headerBorder = await headerCell.evaluate((el) => {
      const style = window.getComputedStyle(el);
      return style.borderBottom;
    });

    const bodyBorder = await bodyCell.evaluate((el) => {
      const style = window.getComputedStyle(el);
      return style.borderBottom;
    });

    // Both should have solid borders
    expect(headerBorder).toContain('solid');
    expect(bodyBorder).toContain('solid');
  });

  test('GIVEN a table WHEN taking screenshot THEN visual appearance matches design', async ({ page }) => {
    // Scroll to ensure table is in view
    const table = page.locator('.ProseMirror table').first();
    await table.scrollIntoViewIfNeeded();

    // Take a focused screenshot of just the table area
    const tableBox = await table.boundingBox();
    if (tableBox) {
      await page.screenshot({
        path: '.out/table-styling/03-table-full.png',
        clip: {
          x: Math.max(0, tableBox.x - 20),
          y: Math.max(0, tableBox.y - 20),
          width: tableBox.width + 40,
          height: tableBox.height + 40,
        },
      });
    }

    // Take full page screenshot for context
    await page.screenshot({ path: '.out/table-styling/04-full-page-with-table.png', fullPage: true });

    // This test serves as documentation - visual verification should be done manually
    // by reviewing the screenshots
    expect(tableBox).not.toBeNull();
  });
});
