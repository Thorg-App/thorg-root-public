/**
 * Extended hardbreak node schema with HTML br origin tracking.
 *
 * Replaces the commonmark preset's hardbreak schema to add:
 * - `isHtmlBr` attribute to track origin
 * - Conditional serialization: HTML <br> when isHtmlBr true, markdown otherwise
 *
 * IMPORTANT: Must be loaded AFTER commonmark preset for schema replacement to work.
 */

import { $nodeSchema } from '@milkdown/utils';
import type { HtmlBreakMdastNode } from './remarkHtmlBr';

/**
 * Attributes for the extended hardbreak ProseMirror node.
 */
export interface ExtendedHardbreakNodeAttrs {
  /** Whether the hardbreak is inline (existing Milkdown attribute) */
  isInline: boolean;
  /** Whether this break originated from an HTML <br> tag */
  isHtmlBr: boolean;
}

/**
 * Extended hardbreak schema that replaces commonmark's hardbreak node.
 *
 * Key behaviors:
 * - Parses standard markdown hard breaks and HTML <br> tags (via remarkHtmlBr)
 * - Tracks origin via isHtmlBr attribute
 * - Serializes to <br> when isHtmlBr true, markdown break otherwise
 */
export const extendedHardbreakSchema = $nodeSchema('hardbreak', () => ({
  inline: true,
  group: 'inline',
  attrs: {
    isInline: {
      default: false,
    },
    // Extended: track HTML br origin
    isHtmlBr: {
      default: false,
    },
  },
  selectable: false,

  parseDOM: [
    {
      tag: 'br',
      // When parsing from DOM, we can't know if it was HTML br or markdown
      // Default to not isHtmlBr; round-trip will preserve the flag
      getAttrs: () => ({ isInline: false, isHtmlBr: false }),
    },
    {
      tag: 'span[data-type="hardbreak"]',
      getAttrs: () => ({ isInline: true, isHtmlBr: false }),
    },
  ],

  toDOM: (node): readonly [string, Record<string, string>] | readonly [string, Record<string, string>, string] => {
    const attrs = node.attrs as ExtendedHardbreakNodeAttrs;
    if (attrs.isInline) {
      return ['span', { 'data-type': 'hardbreak', 'data-is-inline': 'true' }, ' '];
    }
    return ['br', { 'data-type': 'hardbreak' }];
  },

  parseMarkdown: {
    match: (mdastNode: unknown): mdastNode is HtmlBreakMdastNode => {
      return (
        typeof mdastNode === 'object' &&
        mdastNode !== null &&
        'type' in mdastNode &&
        (mdastNode as { type: unknown }).type === 'break'
      );
    },
    runner: (state, mdastNode, type) => {
      const node = mdastNode as HtmlBreakMdastNode;
      state.addNode(type, {
        isInline: Boolean(
          (node.data as undefined | { isInline?: boolean })?.isInline
        ),
        // Extended: read isHtmlBr flag from remarkHtmlBr
        isHtmlBr: Boolean(node.data?.isHtmlBr),
      });
    },
  },

  leafText: () => '\n',

  toMarkdown: {
    match: (pmNode) => pmNode.type.name === 'hardbreak',
    runner: (state, pmNode) => {
      const attrs = pmNode.attrs as ExtendedHardbreakNodeAttrs;

      if (attrs.isHtmlBr) {
        // Serialize to HTML <br> for HTML-originated breaks
        state.addNode('html', undefined, undefined, { value: '<br>' });
      } else if (attrs.isInline) {
        // Inline break: just a newline character
        state.addNode('text', undefined, '\n');
      } else {
        // Standard markdown break
        state.addNode('break');
      }
    },
  },
}));
