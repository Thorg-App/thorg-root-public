/**
 * Subscript mark schema for Milkdown.
 *
 * Handles `<sub>` HTML tags, rendering them with subscript styling.
 * Serializes to `<sub>` tag for HTML output (not markdown).
 */

import { $markSchema } from '@milkdown/utils';
import type { MarkMdastNode } from './remarkHtmlMarks';

/**
 * Subscript mark schema.
 *
 * Handles `<sub>text</sub>` HTML elements for subscript styling.
 * Round-trips to `<sub>` tags.
 */
export const subMark = $markSchema('subscript', () => ({
  // Parse from DOM - accept <sub> tag
  parseDOM: [{ tag: 'sub' }],

  // Render to DOM - use <sub> tag
  toDOM: () => ['sub', 0],

  // Parse from MDAST (from remarkHtmlMarks transformation)
  parseMarkdown: {
    match: (mdastNode: unknown): mdastNode is MarkMdastNode => {
      return (
        typeof mdastNode === 'object' &&
        mdastNode !== null &&
        'type' in mdastNode &&
        (mdastNode as { type: unknown }).type === 'subscript'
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
    match: (mark) => mark.type.name === 'subscript',
    runner: (state, mark) => {
      state.withMark(mark, 'html', undefined, {
        open: '<sub>',
        close: '</sub>',
      });
    },
  },
}));
