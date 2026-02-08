import { test, expect, Locator } from '@playwright/test';
import { gotoWithFixture } from './helpers/editor-helpers';

/**
 * Tests for Craft theme scholarly transclusion design.
 *
 * The Craft theme renders transclusions with a scholarly appearance:
 * - Left border only (no top/right/bottom borders)
 * - No border-radius, no box-shadow (no card styling)
 * - Diamond terminal marks at top and bottom of left border
 * - Scholarly source pill: small-caps, "source:" prefix, transparent background
 * - Gradient header lines hidden
 */
test.describe('Craft Transclusion Design', () => {
  test.describe('GIVEN a transclusion rendered with the Craft theme', () => {
    test.beforeEach(async ({ page }) => {
      await gotoWithFixture(page, 'craft-transclusion');
    });

    test.describe('container styling', () => {
      let transclusion: Locator;

      test.beforeEach(async ({ page }) => {
        transclusion = page.locator('.standardTransclusion').first();
        await transclusion.waitFor({ state: 'visible' });
      });

      test('THEN it should display Craft scholarly style (screenshot)', async () => {
        // THEN: visual verification via screenshot
        await expect(transclusion).toHaveScreenshot('craft-transclusion-scholarly.png');
      });

      test('THEN container should have 1px left border', async () => {
        // WHEN
        const borderLeftWidth = await transclusion.evaluate(
          (el) => getComputedStyle(el).borderLeftWidth
        );

        // THEN
        expect(borderLeftWidth).toBe('1px');
      });

      test('THEN container should have 0px top border', async () => {
        // WHEN
        const borderTopWidth = await transclusion.evaluate(
          (el) => getComputedStyle(el).borderTopWidth
        );

        // THEN
        expect(borderTopWidth).toBe('0px');
      });

      test('THEN container should have 0px right border', async () => {
        // WHEN
        const borderRightWidth = await transclusion.evaluate(
          (el) => getComputedStyle(el).borderRightWidth
        );

        // THEN
        expect(borderRightWidth).toBe('0px');
      });

      test('THEN container should have 0px bottom border', async () => {
        // WHEN
        const borderBottomWidth = await transclusion.evaluate(
          (el) => getComputedStyle(el).borderBottomWidth
        );

        // THEN
        expect(borderBottomWidth).toBe('0px');
      });

      test('THEN container should have 0px border-radius', async () => {
        // WHEN
        const borderRadius = await transclusion.evaluate(
          (el) => getComputedStyle(el).borderRadius
        );

        // THEN
        expect(borderRadius).toBe('0px');
      });

      test('THEN container should have no box-shadow', async () => {
        // WHEN
        const boxShadow = await transclusion.evaluate(
          (el) => getComputedStyle(el).boxShadow
        );

        // THEN
        expect(boxShadow).toBe('none');
      });

      test('THEN terminal diamond marks should be visible', async () => {
        // WHEN: inspect ::before pseudo-element (top diamond)
        const beforeDisplay = await transclusion.evaluate(
          (el) => getComputedStyle(el, '::before').display
        );

        // THEN: diamonds are visible
        expect(beforeDisplay).toBe('block');
      });
    });

    test.describe('source pill styling', () => {
      let pill: Locator;

      test.beforeEach(async ({ page }) => {
        pill = page.locator('.standardTransclusionSourcePill').first();
        await pill.waitFor({ state: 'visible' });
      });

      test('THEN source pill should have small-caps font variant', async () => {
        // WHEN
        const fontVariant = await pill.evaluate(
          (el) => getComputedStyle(el).fontVariant
        );

        // THEN
        expect(fontVariant).toContain('small-caps');
      });

      test('THEN source pill should have transparent background', async () => {
        // WHEN
        const background = await pill.evaluate(
          (el) => getComputedStyle(el).backgroundColor
        );

        // THEN
        expect(background).toBe('rgba(0, 0, 0, 0)');
      });

      test('THEN source pill should have no border', async () => {
        // WHEN
        const borderStyle = await pill.evaluate(
          (el) => getComputedStyle(el).borderStyle
        );

        // THEN
        expect(borderStyle).toBe('none');
      });

      test('THEN source pill should show "source:" prefix', async () => {
        // WHEN: inspect ::before pseudo-element content
        const prefix = await pill.evaluate(
          (el) => getComputedStyle(el, '::before').content
        );

        // THEN: CSS content value contains "source:"
        expect(prefix).toContain('source:');
      });
    });

    test('THEN gradient header lines should be hidden', async ({ page }) => {
      const headerLine = page.locator('.standardTransclusionHeaderLine').first();

      // WHEN: the line element exists in DOM but should be display:none
      const display = await headerLine.evaluate(
        (el) => getComputedStyle(el).display
      );

      // THEN
      expect(display).toBe('none');
    });
  });
});
