import { describe, it, expect } from 'vitest';

/**
 * Table Navigation Plugin Tests
 *
 * Note: The keyboard navigation behaviors are best tested through Playwright
 * because ProseMirror intercepts and handles keyboard events in ways that
 * cannot be easily simulated with fireEvent/userEvent in jsdom.
 *
 * These tests verify the plugin exports and structure.
 * See visual tests for actual keyboard behavior verification.
 */

describe('tableNavigationPlugin', () => {
  describe('GIVEN the plugin module', () => {
    it('WHEN imported THEN exports tableNavigationPlugin', async () => {
      const { tableNavigationPlugin } = await import('./tableNavigationPlugin');
      expect(tableNavigationPlugin).toBeDefined();
    });

    it('WHEN imported THEN exports tableNavigationPluginKey', async () => {
      const { tableNavigationPluginKey } = await import('./tableNavigationPlugin');
      expect(tableNavigationPluginKey).toBeDefined();
    });
  });

  describe('GIVEN the index module', () => {
    it('WHEN imported THEN re-exports tableNavigationPlugin', async () => {
      const { tableNavigationPlugin } = await import('./index');
      expect(tableNavigationPlugin).toBeDefined();
    });

    it('WHEN imported THEN re-exports tableNavigationPluginKey', async () => {
      const { tableNavigationPluginKey } = await import('./index');
      expect(tableNavigationPluginKey).toBeDefined();
    });
  });
});
