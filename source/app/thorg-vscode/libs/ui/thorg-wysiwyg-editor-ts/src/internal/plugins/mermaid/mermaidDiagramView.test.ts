import { describe, it, expect } from 'vitest';
import { shouldStopEvent } from './mermaidDiagramView';

/**
 * Tests for the shouldStopEvent function used by the mermaid NodeView.
 *
 * shouldStopEvent tells ProseMirror to NOT process events originating inside
 * the mermaid component, letting the textarea handle them natively.
 *
 * NOTE: Negative tests (e.g. FocusEvent, InputEvent returning false) cannot be
 * reliably tested in happy-dom due to a bug where `new Event() instanceof DragEvent`
 * and `instanceof CompositionEvent` return true. The positive cases below are
 * sufficient to verify the function recognizes all required event types.
 * Negative behavior is validated via Playwright end-to-end tests.
 */
describe('shouldStopEvent', () => {
  describe('GIVEN events that ProseMirror has dedicated handlers for', () => {
    it('WHEN event is KeyboardEvent THEN returns true', () => {
      const event = new KeyboardEvent('keydown', { key: 'a' });
      expect(shouldStopEvent(event)).toBe(true);
    });

    it('WHEN event is MouseEvent THEN returns true', () => {
      const event = new MouseEvent('click');
      expect(shouldStopEvent(event)).toBe(true);
    });

    it('WHEN event is ClipboardEvent (paste) THEN returns true', () => {
      const event = new ClipboardEvent('paste');
      expect(shouldStopEvent(event)).toBe(true);
    });

    it('WHEN event is ClipboardEvent (copy) THEN returns true', () => {
      const event = new ClipboardEvent('copy');
      expect(shouldStopEvent(event)).toBe(true);
    });

    it('WHEN event is ClipboardEvent (cut) THEN returns true', () => {
      const event = new ClipboardEvent('cut');
      expect(shouldStopEvent(event)).toBe(true);
    });

    it('WHEN event is DragEvent THEN returns true', () => {
      const event = new DragEvent('drop');
      expect(shouldStopEvent(event)).toBe(true);
    });

    it('WHEN event is CompositionEvent THEN returns true', () => {
      const event = new CompositionEvent('compositionstart');
      expect(shouldStopEvent(event)).toBe(true);
    });
  });
});
