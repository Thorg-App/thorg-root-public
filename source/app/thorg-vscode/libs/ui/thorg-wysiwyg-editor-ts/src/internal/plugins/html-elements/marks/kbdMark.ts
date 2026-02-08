/**
 * Keyboard mark schema for Milkdown.
 *
 * Handles `<kbd>` HTML tags, rendering them with keyboard key styling.
 * Serializes to `<kbd>` tag for HTML output (not markdown).
 */

import { $markSchema } from '@milkdown/utils';
import type { MarkMdastNode } from './remarkHtmlMarks';

/**
 * Keyboard mark schema.
 *
 * Handles `<kbd>text</kbd>` HTML elements for keyboard key styling.
 * Round-trips to `<kbd>` tags.
 */
export const kbdMark = $markSchema('kbd', () => ({
  // Parse from DOM - accept <kbd> tag
  parseDOM: [{ tag: 'kbd' }],

  // Render to DOM - use <kbd> tag
  toDOM: () => ['kbd', 0],

  // Parse from MDAST (from remarkHtmlMarks transformation)
  parseMarkdown: {
    match: (mdastNode: unknown): mdastNode is MarkMdastNode => {
      return (
        typeof mdastNode === 'object' &&
        mdastNode !== null &&
        'type' in mdastNode &&
        (mdastNode as { type: unknown }).type === 'kbd'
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
    match: (mark) => mark.type.name === 'kbd',
    runner: (state, mark) => {
      state.withMark(mark, 'html', undefined, {
        open: '<kbd>',
        close: '</kbd>',
      });
    },
  },
}));
