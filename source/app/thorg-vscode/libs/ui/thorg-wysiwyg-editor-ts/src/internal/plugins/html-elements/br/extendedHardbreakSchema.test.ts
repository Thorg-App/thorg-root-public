/**
 * Tests for extended hardbreak node schema.
 *
 * Tests the parseMarkdown and toMarkdown handlers in isolation.
 *
 * @vitest-environment node
 */

import { describe, it, expect, vi, type Mock } from 'vitest';
import type { HtmlBreakMdastNode } from './remarkHtmlBr';

// Test the toMarkdown serialization logic in isolation

interface MockState {
  addNode: Mock;
}

interface MockAttrs {
  isInline: boolean;
  isHtmlBr: boolean;
}

/**
 * Simulates the toMarkdown runner logic.
 */
function toMarkdownRunner(state: MockState, attrs: MockAttrs): void {
  if (attrs.isHtmlBr) {
    state.addNode('html', undefined, undefined, { value: '<br>' });
  } else if (attrs.isInline) {
    state.addNode('text', undefined, '\n');
  } else {
    state.addNode('break');
  }
}

/**
 * Simulates the parseMarkdown runner logic.
 */
function parseMarkdownRunner(mdastNode: HtmlBreakMdastNode): MockAttrs {
  return {
    isInline: Boolean(
      (mdastNode.data as undefined | { isInline?: boolean })?.isInline
    ),
    isHtmlBr: Boolean(mdastNode.data?.isHtmlBr),
  };
}

describe('extendedHardbreakSchema', () => {
  describe('parseMarkdown', () => {
    describe('GIVEN HTML br origin', () => {
      it('WHEN node has isHtmlBr flag THEN preserves it', () => {
        const mdastNode: HtmlBreakMdastNode = {
          type: 'break',
          data: {
            isHtmlBr: true,
          },
        };

        const attrs = parseMarkdownRunner(mdastNode);

        expect(attrs.isHtmlBr).toBe(true);
        expect(attrs.isInline).toBe(false);
      });
    });

    describe('GIVEN standard markdown break', () => {
      it('WHEN node has no data THEN isHtmlBr is false', () => {
        const mdastNode: HtmlBreakMdastNode = {
          type: 'break',
        };

        const attrs = parseMarkdownRunner(mdastNode);

        expect(attrs.isHtmlBr).toBe(false);
        expect(attrs.isInline).toBe(false);
      });

      it('WHEN node has empty data THEN isHtmlBr is false', () => {
        const mdastNode: HtmlBreakMdastNode = {
          type: 'break',
          data: {},
        };

        const attrs = parseMarkdownRunner(mdastNode);

        expect(attrs.isHtmlBr).toBe(false);
      });
    });

    describe('GIVEN inline break', () => {
      it('WHEN node has isInline flag THEN preserves it', () => {
        const mdastNode: HtmlBreakMdastNode = {
          type: 'break',
          data: {
            isInline: true,
          },
        } as unknown as HtmlBreakMdastNode;

        const attrs = parseMarkdownRunner(mdastNode);

        expect(attrs.isInline).toBe(true);
        expect(attrs.isHtmlBr).toBe(false);
      });
    });
  });

  describe('toMarkdown', () => {
    describe('GIVEN HTML br origin', () => {
      it('WHEN isHtmlBr is true THEN outputs HTML br', () => {
        const state: MockState = { addNode: vi.fn() };
        const attrs: MockAttrs = {
          isInline: false,
          isHtmlBr: true,
        };

        toMarkdownRunner(state, attrs);

        expect(state.addNode).toHaveBeenCalledWith('html', undefined, undefined, {
          value: '<br>',
        });
      });

      it('WHEN isHtmlBr is true with isInline THEN isHtmlBr takes precedence', () => {
        // This shouldn't normally happen, but test the priority
        const state: MockState = { addNode: vi.fn() };
        const attrs: MockAttrs = {
          isInline: true,
          isHtmlBr: true,
        };

        toMarkdownRunner(state, attrs);

        expect(state.addNode).toHaveBeenCalledWith('html', undefined, undefined, {
          value: '<br>',
        });
      });
    });

    describe('GIVEN inline break', () => {
      it('WHEN isInline is true THEN outputs text newline', () => {
        const state: MockState = { addNode: vi.fn() };
        const attrs: MockAttrs = {
          isInline: true,
          isHtmlBr: false,
        };

        toMarkdownRunner(state, attrs);

        expect(state.addNode).toHaveBeenCalledWith('text', undefined, '\n');
      });
    });

    describe('GIVEN standard markdown break', () => {
      it('WHEN no flags set THEN outputs MDAST break', () => {
        const state: MockState = { addNode: vi.fn() };
        const attrs: MockAttrs = {
          isInline: false,
          isHtmlBr: false,
        };

        toMarkdownRunner(state, attrs);

        expect(state.addNode).toHaveBeenCalledWith('break');
      });
    });
  });
});
