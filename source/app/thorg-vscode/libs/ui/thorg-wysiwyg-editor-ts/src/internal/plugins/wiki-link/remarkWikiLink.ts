/**
 * Remark plugin for parsing wiki-links in Markdown.
 *
 * Transforms text containing [[target]] or [[target|alias]] into MDAST nodes
 * with type 'wikiLink' that can be processed by the ProseMirror node schema.
 */

import { $remark } from '@milkdown/utils';
import { visit } from 'unist-util-visit';
import { WIKI_LINK_PATTERN_CORE } from '../../constants';
import { DEFAULT_WIKI_LINK_CONFIG, type AliasPosition, type WikiLinkConfig } from '@thorg/core-data-only';
import { extractTargetAndAlias } from './wikiLinkUtils';
import { isTextNode } from '../shared/mdastUtils';
import type { Root, Text, Parent, PhrasingContent } from 'mdast';

/**
 * Custom MDAST node type for wiki-links.
 * These properties are preserved through the remark pipeline and
 * accessed by the ProseMirror node's parseMarkdown handler.
 */
export interface WikiLinkMdastNode {
  type: 'wikiLink';
  /** The target note identifier (e.g., 'welcome' in [[welcome]]) */
  target: string;
  /** Optional display alias (e.g., 'Hello' in [[welcome|Hello]]) */
  alias: string;
}

/**
 * Parses wiki-links from text and returns an array of mixed text and wiki-link nodes.
 *
 * @param text - The raw text to parse
 * @param aliasPosition - Configuration for alias position interpretation (defaults to afterTarget)
 * @returns Array of Text and WikiLinkMdastNode nodes
 */
export function parseWikiLinksFromText(
  text: string,
  aliasPosition: AliasPosition = DEFAULT_WIKI_LINK_CONFIG.aliasPosition
): Array<Text | WikiLinkMdastNode> {
  const regex = new RegExp(WIKI_LINK_PATTERN_CORE.source, 'g');
  const result: Array<Text | WikiLinkMdastNode> = [];
  let lastIndex = 0;
  let match: RegExpExecArray | null;

  while ((match = regex.exec(text)) !== null) {
    const group1 = match[1];
    const group2 = match[2];

    // Use utility function to interpret groups based on aliasPosition
    const { target, alias } = extractTargetAndAlias(group1, group2, aliasPosition);

    // Skip empty targets (e.g., [[]])
    if (!target.trim()) {
      continue;
    }

    // Add text before the match
    if (match.index > lastIndex) {
      result.push({
        type: 'text',
        value: text.slice(lastIndex, match.index),
      });
    }

    // Add wiki-link node
    result.push({
      type: 'wikiLink',
      target,
      alias,
    });

    lastIndex = match.index + match[0].length;
  }

  // Add remaining text after last match
  if (lastIndex < text.length) {
    result.push({
      type: 'text',
      value: text.slice(lastIndex),
    });
  }

  return result;
}

/**
 * Creates a remark plugin that transforms text nodes containing wiki-links
 * into wikiLink MDAST nodes with the specified alias position configuration.
 *
 * @param config - Wiki-link configuration for alias position
 * @returns Configured remark plugin
 */
export function createRemarkWikiLink(config: WikiLinkConfig) {
  return $remark('remarkWikiLink', () => () => (tree: Root) => {
    visit(tree, 'text', (node: Text, index: number | undefined, parent: Parent | undefined) => {
      if (parent === undefined || index === undefined) {
        return;
      }

      // Check if text contains any wiki-links
      const regex = new RegExp(WIKI_LINK_PATTERN_CORE.source, 'g');
      if (!regex.test(node.value)) {
        return;
      }

      // Parse wiki-links from text using configured alias position
      const parsed = parseWikiLinksFromText(node.value, config.aliasPosition);

      // Skip if no changes (no wiki-links found after filtering)
      if (parsed.length === 1 && isTextNode(parsed[0])) {
        return;
      }

      // Replace the text node with parsed nodes
      // Cast is needed because WikiLinkMdastNode is a custom type not in standard MDAST
      parent.children.splice(index, 1, ...(parsed as PhrasingContent[]));
    });
  });
}

/**
 * Remark plugin that transforms text nodes containing wiki-links
 * into wikiLink MDAST nodes.
 *
 * Uses default configuration (afterTarget alias position).
 * For custom configuration, use createRemarkWikiLink(config).
 *
 * Example:
 *   Input:  "See [[welcome]] for info"
 *   Output: [Text("See "), WikiLink("welcome"), Text(" for info")]
 */
export const remarkWikiLink = createRemarkWikiLink(DEFAULT_WIKI_LINK_CONFIG);
