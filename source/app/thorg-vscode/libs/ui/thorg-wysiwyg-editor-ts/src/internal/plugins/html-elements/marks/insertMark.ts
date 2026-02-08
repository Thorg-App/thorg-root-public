/**
 * Insert/Underline mark schema for Milkdown.
 *
 * Handles both `<ins>` and `<u>` HTML tags, rendering them as underlined text.
 * Both tags map to the same ProseMirror mark type 'insert'.
 *
 * Serializes to `<ins>` tag for HTML output (not markdown).
 */

import { $markSchema } from '@milkdown/utils';
import type { MarkMdastNode } from './remarkHtmlMarks';

/**
 * Insert mark schema.
 *
 * Handles:
 * - `<ins>text</ins>` - Standard insert element
 * - `<u>text</u>` - Underline element (legacy HTML, maps to same visual result)
 *
 * Both are parsed from HTML and round-trip to `<ins>` tags.
 */
export const insertMark = $markSchema('insert', () => ({
  // Parse from DOM - accept both <ins> and <u> tags
  parseDOM: [
    { tag: 'ins' },
    { tag: 'u' },
    { style: 'text-decoration=underline' },
  ],

  // Render to DOM - always use <ins> tag
  toDOM: () => ['ins', 0],

  // Parse from MDAST (from remarkHtmlMarks transformation)
  parseMarkdown: {
    match: (mdastNode: unknown): mdastNode is MarkMdastNode => {
      return (
        typeof mdastNode === 'object' &&
        mdastNode !== null &&
        'type' in mdastNode &&
        (mdastNode as { type: unknown }).type === 'insert'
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
    match: (mark) => mark.type.name === 'insert',
    runner: (state, mark) => {
      // Open HTML tag
      state.withMark(mark, 'html', undefined, {
        open: '<ins>',
        close: '</ins>',
      });
    },
  },
}));
