import { test, expect } from '@playwright/test';

test.describe('Button Component', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
  });

  test('GIVEN the showcase page WHEN viewed THEN displays button variants', async ({ page }) => {
    // Verify all button variants are visible (exact: true to avoid matching "Primary Disabled" etc.)
    await expect(page.getByRole('button', { name: 'Primary', exact: true })).toBeVisible();
    await expect(page.getByRole('button', { name: 'Secondary', exact: true })).toBeVisible();
    await expect(page.getByRole('button', { name: 'Ghost', exact: true })).toBeVisible();
  });

  test('GIVEN disabled buttons WHEN viewed THEN are visually disabled', async ({ page }) => {
    const disabledPrimary = page.getByRole('button', { name: 'Primary Disabled' });

    await expect(disabledPrimary).toBeVisible();
    await expect(disabledPrimary).toBeDisabled();
  });

  test('GIVEN click me button WHEN clicked THEN shows alert', async ({ page }) => {
    // Set up dialog handler before clicking
    page.on('dialog', async (dialog) => {
      expect(dialog.message()).toBe('Button clicked!');
      await dialog.accept();
    });

    await page.getByRole('button', { name: 'Click Me' }).click();
  });
});
