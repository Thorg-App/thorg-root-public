/**
 * Superscript mark schema for Milkdown.
 *
 * Handles `<sup>` HTML tags, rendering them with superscript styling.
 * Serializes to `<sup>` tag for HTML output (not markdown).
 */

import { $markSchema } from '@milkdown/utils';
import type { MarkMdastNode } from './remarkHtmlMarks';

/**
 * Superscript mark schema.
 *
 * Handles `<sup>text</sup>` HTML elements for superscript styling.
 * Round-trips to `<sup>` tags.
 */
export const supMark = $markSchema('superscript', () => ({
  // Parse from DOM - accept <sup> tag
  parseDOM: [{ tag: 'sup' }],

  // Render to DOM - use <sup> tag
  toDOM: () => ['sup', 0],

  // Parse from MDAST (from remarkHtmlMarks transformation)
  parseMarkdown: {
    match: (mdastNode: unknown): mdastNode is MarkMdastNode => {
      return (
        typeof mdastNode === 'object' &&
        mdastNode !== null &&
        'type' in mdastNode &&
        (mdastNode as { type: unknown }).type === 'superscript'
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
    match: (mark) => mark.type.name === 'superscript',
    runner: (state, mark) => {
      state.withMark(mark, 'html', undefined, {
        open: '<sup>',
        close: '</sup>',
      });
    },
  },
}));
