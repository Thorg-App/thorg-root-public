/**
 * Highlight mark schema for Milkdown.
 *
 * Handles `<mark>` HTML tags, rendering them as highlighted text.
 * Serializes to `<mark>` tag for HTML output (not markdown).
 */

import { $markSchema } from '@milkdown/utils';
import type { MarkMdastNode } from './remarkHtmlMarks';

/**
 * Highlight mark schema.
 *
 * Handles `<mark>text</mark>` HTML elements, rendering highlighted text.
 * Round-trips to `<mark>` tags.
 */
export const highlightMark = $markSchema('highlight', () => ({
  // Parse from DOM - accept <mark> tag
  parseDOM: [{ tag: 'mark' }],

  // Render to DOM - use <mark> tag
  toDOM: () => ['mark', 0],

  // Parse from MDAST (from remarkHtmlMarks transformation)
  parseMarkdown: {
    match: (mdastNode: unknown): mdastNode is MarkMdastNode => {
      return (
        typeof mdastNode === 'object' &&
        mdastNode !== null &&
        'type' in mdastNode &&
        (mdastNode as { type: unknown }).type === 'highlight'
      );
    },
    runner: (state, node, type) => {
      const markNode = node as MarkMdastNode;
      state.openMark(type);
      // Cast to unknown: MDAST PhrasingContent[] is compatible with Milkdown's MarkdownNode[]
      state.next(markNode.children as unknown as Parameters<typeof state.next>[0]);
      state.closeMark(type);
    },
  },

  // Serialize to MDAST (outputs HTML for round-trip)
  toMarkdown: {
    match: (mark) => mark.type.name === 'highlight',
    runner: (state, mark) => {
      state.withMark(mark, 'html', undefined, {
        open: '<mark>',
        close: '</mark>',
      });
    },
  },
}));
