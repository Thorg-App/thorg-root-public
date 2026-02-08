import { describe, it, expect } from 'vitest';
import { MERMAID_ENTER_EDIT_EVENT } from './mermaidNavigationPlugin';

/**
 * Mermaid Navigation Plugin Tests.
 *
 * Note: The keyboard navigation behaviors (ArrowDown/Up into mermaid edit area)
 * are best tested through Playwright because ProseMirror intercepts and handles
 * keyboard events in ways that cannot be easily simulated with fireEvent/userEvent
 * in jsdom. Custom DOM events and NodeView rendering also require a real browser.
 *
 * These tests verify the plugin exports, constants, and structure.
 * See Playwright visual tests for actual keyboard behavior verification.
 */

describe('mermaidNavigationPlugin', () => {
  describe('GIVEN the plugin module', () => {
    it('WHEN imported THEN exports mermaidNavigationPlugin', async () => {
      const { mermaidNavigationPlugin } = await import('./mermaidNavigationPlugin');
      expect(mermaidNavigationPlugin).toBeDefined();
    });

    it('WHEN imported THEN exports mermaidNavigationPluginKey', async () => {
      const { mermaidNavigationPluginKey } = await import('./mermaidNavigationPlugin');
      expect(mermaidNavigationPluginKey).toBeDefined();
    });

    it('WHEN imported THEN exports MERMAID_ENTER_EDIT_EVENT constant', async () => {
      const { MERMAID_ENTER_EDIT_EVENT: eventName } = await import('./mermaidNavigationPlugin');
      expect(eventName).toBe('mermaid-enter-edit');
    });
  });

  describe('GIVEN the mermaid index module', () => {
    it('WHEN imported THEN re-exports mermaidNavigationPlugin', async () => {
      const { mermaidNavigationPlugin } = await import('./index');
      expect(mermaidNavigationPlugin).toBeDefined();
    });

    it('WHEN imported THEN re-exports mermaidNavigationPluginKey', async () => {
      const { mermaidNavigationPluginKey } = await import('./index');
      expect(mermaidNavigationPluginKey).toBeDefined();
    });
  });

  describe('GIVEN the MERMAID_ENTER_EDIT_EVENT constant', () => {
    it('WHEN used as event name THEN CustomEvent can be created and dispatched', () => {
      const div = document.createElement('div');
      let received = false;
      let receivedDetail: unknown = null;

      div.addEventListener(MERMAID_ENTER_EDIT_EVENT, (e: Event) => {
        received = true;
        receivedDetail = (e as CustomEvent).detail;
      });

      const event = new CustomEvent(MERMAID_ENTER_EDIT_EVENT, {
        bubbles: false,
        detail: { cursorPlacement: 'end' },
      });
      div.dispatchEvent(event);

      expect(received).toBe(true);
      expect(receivedDetail).toEqual({ cursorPlacement: 'end' });
    });

    it('WHEN dispatched with cursorPlacement start THEN detail is received correctly', () => {
      const div = document.createElement('div');
      let receivedDetail: unknown = null;

      div.addEventListener(MERMAID_ENTER_EDIT_EVENT, (e: Event) => {
        receivedDetail = (e as CustomEvent).detail;
      });

      const event = new CustomEvent(MERMAID_ENTER_EDIT_EVENT, {
        bubbles: false,
        detail: { cursorPlacement: 'start' },
      });
      div.dispatchEvent(event);

      expect(receivedDetail).toEqual({ cursorPlacement: 'start' });
    });
  });
});
