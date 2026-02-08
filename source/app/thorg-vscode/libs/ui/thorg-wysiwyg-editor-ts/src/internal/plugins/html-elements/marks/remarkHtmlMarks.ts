/**
 * Remark plugin for parsing HTML mark elements in Markdown.
 *
 * Transforms HTML mark tags (ins, u, mark, kbd, sub, sup) into custom MDAST nodes.
 * Uses a tag map for extensibility and handles nesting via stack-based parsing.
 *
 * MDAST Input Structure (from remark):
 *   paragraph
 *     html: "<mark>"
 *     text: "content"
 *     html: "</mark>"
 *
 * MDAST Output Structure:
 *   paragraph
 *     highlight:
 *       children: [text: "content"]
 *
 * Supports:
 * - Simple marks: `<mark>text</mark>`
 * - Surrounding text: `before <mark>text</mark> after`
 * - Nested content: `<mark>text **bold** text</mark>`
 * - Nested marks: `<mark><ins>both</ins></mark>`
 */

import { $remark } from '@milkdown/utils';
import { visit } from 'unist-util-visit';
import type { Root, Html, Paragraph, PhrasingContent, Parent } from 'mdast';

/**
 * Map of HTML tag names to MDAST mark type names.
 *
 * Note: Both 'ins' and 'u' map to 'insert' (same visual result).
 */
export const HTML_MARK_TAGS: Record<string, string> = {
  ins: 'insert',
  u: 'insert',
  mark: 'highlight',
  kbd: 'kbd',
  sub: 'subscript',
  sup: 'superscript',
} as const;

/** Set of supported mark tag names for quick lookup. */
const SUPPORTED_TAGS = new Set(Object.keys(HTML_MARK_TAGS));

/**
 * Custom MDAST node type for marks.
 * Used for all mark types (insert, highlight, kbd, subscript, superscript).
 */
export interface MarkMdastNode {
  type: string; // 'insert' | 'highlight' | 'kbd' | 'subscript' | 'superscript'
  children: PhrasingContent[];
}

/**
 * Regex to match an opening mark tag.
 * Captures the tag name. Case-insensitive.
 * Examples: <mark>, <ins>, <KBD>, <sub>, <sup>
 */
const OPENING_TAG_REGEX = /^<(ins|u|mark|kbd|sub|sup)>$/i;

/**
 * Regex to match a closing mark tag.
 * Captures the tag name. Case-insensitive.
 * Examples: </mark>, </ins>, </KBD>, </sub>, </sup>
 */
const CLOSING_TAG_REGEX = /^<\/(ins|u|mark|kbd|sub|sup)>$/i;

/**
 * Check if an HTML string is an opening mark tag.
 *
 * @returns The lowercase tag name if it's an opening tag, null otherwise.
 */
export function getOpeningTagName(html: string): string | null {
  const match = html.trim().match(OPENING_TAG_REGEX);
  if (!match) return null;
  const tagName = match[1].toLowerCase();
  return SUPPORTED_TAGS.has(tagName) ? tagName : null;
}

/**
 * Check if an HTML string is a closing mark tag.
 *
 * @returns The lowercase tag name if it's a closing tag, null otherwise.
 */
export function getClosingTagName(html: string): string | null {
  const match = html.trim().match(CLOSING_TAG_REGEX);
  if (!match) return null;
  const tagName = match[1].toLowerCase();
  return SUPPORTED_TAGS.has(tagName) ? tagName : null;
}

/**
 * Entry on the mark stack for tracking open tags during parsing.
 */
interface MarkStackEntry {
  /** The tag name (e.g., 'mark', 'ins') */
  tagName: string;
  /** Index in the children array where the opening tag was found */
  startIndex: number;
}

/**
 * Process a paragraph's children to transform mark tags into mark nodes.
 *
 * Uses a stack-based approach to handle nested marks correctly.
 *
 * @param children - The paragraph's children array to process
 * @returns New children array with marks transformed
 */
export function processMarkChildren(children: PhrasingContent[]): PhrasingContent[] {
  const result: PhrasingContent[] = [];
  const stack: MarkStackEntry[] = [];
  let pendingContent: PhrasingContent[] = [];

  for (let i = 0; i < children.length; i++) {
    const child = children[i];

    // Check if this is an HTML node
    if (child.type === 'html') {
      const htmlNode = child as Html;

      // Check for opening tag
      const openTag = getOpeningTagName(htmlNode.value);
      if (openTag !== null) {
        if (stack.length === 0) {
          // Starting a new mark at top level - flush pending content
          result.push(...pendingContent);
          pendingContent = [];
        }
        stack.push({ tagName: openTag, startIndex: pendingContent.length });
        continue;
      }

      // Check for closing tag
      const closeTag = getClosingTagName(htmlNode.value);
      if (closeTag !== null && stack.length > 0) {
        // Find the matching opening tag on the stack
        const lastEntry = stack[stack.length - 1];

        // Check if it matches (ins and u both map to same type, so check normalized)
        const normalizedClose = closeTag === 'u' ? 'ins' : closeTag;
        const normalizedOpen = lastEntry.tagName === 'u' ? 'ins' : lastEntry.tagName;

        if (normalizedClose === normalizedOpen || closeTag === lastEntry.tagName) {
          // Pop the stack and create mark node
          stack.pop();

          // Collect content for this mark
          const markContent = pendingContent.splice(lastEntry.startIndex);

          // Recursively process nested content
          const processedContent = processMarkChildren(markContent);

          // Create the mark node
          const markType = HTML_MARK_TAGS[lastEntry.tagName];
          const markNode: MarkMdastNode = {
            type: markType,
            children: processedContent,
          };

          // Add to pending or result depending on nesting level
          if (stack.length > 0) {
            pendingContent.push(markNode as unknown as PhrasingContent);
          } else {
            result.push(markNode as unknown as PhrasingContent);
          }
          continue;
        }
        // Mismatched closing tag - fall through to add as-is
      }
    }

    // Not a mark tag - add to pending content
    if (stack.length > 0) {
      pendingContent.push(child);
    } else {
      result.push(child);
    }
  }

  // Handle unclosed marks - put their content back as-is
  if (stack.length > 0) {
    // Unclosed tags - restore original structure
    // For simplicity, just append pending content
    result.push(...pendingContent);
  }

  return result;
}

/**
 * Remark plugin that transforms HTML mark tags into custom MDAST nodes.
 *
 * Processes paragraphs to find and transform mark elements:
 * - `<mark>text</mark>` -> `{ type: 'highlight', children: [...] }`
 * - `<ins>text</ins>` -> `{ type: 'insert', children: [...] }`
 * - `<u>text</u>` -> `{ type: 'insert', children: [...] }`
 * - `<kbd>key</kbd>` -> `{ type: 'kbd', children: [...] }`
 */
export const remarkHtmlMarks = $remark('remarkHtmlMarks', () => () => (tree: Root) => {
  visit(tree, 'paragraph', (node: Paragraph, index: number | undefined, parent: Parent | undefined) => {
    // Guard: must have parent and index for replacement
    if (parent === undefined || index === undefined) {
      return;
    }

    // Check if paragraph contains any mark tags
    const hasMarkTags = node.children.some(
      (child) =>
        child.type === 'html' &&
        (getOpeningTagName((child as Html).value) !== null ||
          getClosingTagName((child as Html).value) !== null)
    );

    if (!hasMarkTags) {
      return;
    }

    // Process children to transform marks
    const newChildren = processMarkChildren(node.children);

    // Update paragraph children
    node.children = newChildren;
  });
});
