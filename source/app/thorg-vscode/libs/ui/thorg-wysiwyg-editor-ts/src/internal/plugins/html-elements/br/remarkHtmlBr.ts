/**
 * Remark plugin for parsing HTML br tags in Markdown.
 *
 * Transforms MDAST `html` nodes containing br tags into `break` MDAST nodes
 * with origin tracking. The `isHtmlBr` flag in the data property allows
 * the serializer to output `<br>` instead of markdown hard break syntax.
 *
 * Example:
 *   Input:  line1<br>line2
 *   Output: { type: 'break', data: { isHtmlBr: true } }
 */

import { $remark } from '@milkdown/utils';
import { visit } from 'unist-util-visit';
import type { Root, Html, Parent, Break } from 'mdast';

/**
 * Regex pattern for matching br tags.
 * Matches: <br>, <br/>, <br />, <BR>, etc.
 * Case-insensitive, allows optional whitespace before self-close.
 */
const BR_TAG_PATTERN = /^<br\s*\/?>$/i;

/**
 * Extended break MDAST node with origin tracking.
 */
export interface HtmlBreakMdastNode extends Break {
  data?: {
    /** True if this break originated from an HTML <br> tag */
    isHtmlBr?: boolean;
  };
}

/**
 * Check if an HTML string is a br tag.
 *
 * @param html - The HTML string to check
 * @returns True if the string is a br tag
 */
export function isBrTag(html: string): boolean {
  return BR_TAG_PATTERN.test(html.trim());
}

/**
 * Remark plugin that transforms HTML br nodes into break MDAST nodes
 * with origin tracking.
 *
 * The `data.isHtmlBr` flag allows the hardbreak schema to serialize
 * back to `<br>` instead of markdown syntax, preserving user intent.
 */
export const remarkHtmlBr = $remark('remarkHtmlBr', () => () => (tree: Root) => {
  visit(tree, 'html', (node: Html, index: number | undefined, parent: Parent | undefined) => {
    // Guard: must have parent and index for replacement
    if (parent === undefined || index === undefined) {
      return;
    }

    // Check if this is a br tag
    if (!isBrTag(node.value)) {
      return;
    }

    // Create break MDAST node with origin tracking
    const breakNode: HtmlBreakMdastNode = {
      type: 'break',
      data: {
        isHtmlBr: true,
      },
    };

    // If the parent is root, wrap break in a paragraph (breaks are inline nodes)
    // HTML blocks at root level need to become block-level content
    if (parent.type === 'root') {
      const paragraphNode = {
        type: 'paragraph' as const,
        children: [breakNode],
      };
      parent.children.splice(index, 1, paragraphNode as unknown as Html);
    } else {
      // Replace html node with break node (inline context)
      parent.children.splice(index, 1, breakNode as unknown as Html);
    }
  });
});
