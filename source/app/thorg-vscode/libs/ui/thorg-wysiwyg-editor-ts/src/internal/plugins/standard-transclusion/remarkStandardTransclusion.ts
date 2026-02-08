/**
 * Remark plugin for parsing standard transclusion syntax in Markdown.
 *
 * Transforms text containing ![[target]] or ![[target|alias]] into MDAST nodes
 * with type 'standardTransclusion' that can be processed by the ProseMirror node schema.
 */

import { $remark } from '@milkdown/utils';
import { visit } from 'unist-util-visit';
import { WIKI_LINK_ALIAS_DIVIDER } from '../../constants';
import { DEFAULT_WIKI_LINK_CONFIG, type AliasPosition, type WikiLinkConfig } from '@thorg/core-data-only';
import { extractTargetAndAlias } from '../wiki-link/wikiLinkUtils';
import { isTextNode } from '../shared/mdastUtils';
import type { Root, Text, Parent, PhrasingContent } from 'mdast';

/**
 * Custom MDAST node type for standard transclusion.
 * These properties are preserved through the remark pipeline and
 * accessed by the ProseMirror node's parseMarkdown handler.
 */
export interface StandardTransclusionMdastNode {
  type: 'standardTransclusion';
  /** The target note identifier (e.g., 'welcome' in ![[welcome]]) */
  target: string;
  /** Optional display alias (e.g., 'Title' in ![[welcome|Title]]) */
  alias: string;
}

/**
 * Regex pattern for matching standard transclusion: ![[target]] or ![[target|alias]]
 * Uses the same alias divider as wiki-links for consistency.
 */
export const STANDARD_TRANSCLUSION_PATTERN = new RegExp(
  `!\\[\\[([^\\]${WIKI_LINK_ALIAS_DIVIDER}]+)(?:\\${WIKI_LINK_ALIAS_DIVIDER}([^\\]]+))?\\]\\]`,
  'g'
);

/**
 * Parses standard transclusions from text and returns an array of mixed text and transclusion nodes.
 *
 * @param text - The raw text to parse
 * @param aliasPosition - Configuration for alias position interpretation (defaults to afterTarget)
 * @returns Array of Text and StandardTransclusionMdastNode nodes
 */
export function parseStandardTransclusionsFromText(
  text: string,
  aliasPosition: AliasPosition = DEFAULT_WIKI_LINK_CONFIG.aliasPosition
): Array<Text | StandardTransclusionMdastNode> {
  const regex = new RegExp(STANDARD_TRANSCLUSION_PATTERN.source, 'g');
  const result: Array<Text | StandardTransclusionMdastNode> = [];
  let lastIndex = 0;
  let match: RegExpExecArray | null;

  while ((match = regex.exec(text)) !== null) {
    const group1 = match[1];
    const group2 = match[2];

    // Use utility function to interpret groups based on aliasPosition
    const { target, alias } = extractTargetAndAlias(group1, group2, aliasPosition);

    // Skip empty targets (e.g., ![[]]])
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

    // Add transclusion node
    result.push({
      type: 'standardTransclusion',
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
 * Creates a remark plugin that transforms text nodes containing standard transclusions
 * into standardTransclusion MDAST nodes with the specified alias position configuration.
 *
 * @param config - Wiki-link configuration for alias position
 * @returns Configured remark plugin
 */
export function createRemarkStandardTransclusion(config: WikiLinkConfig) {
  return $remark('remarkStandardTransclusion', () => () => (tree: Root) => {
    visit(tree, 'text', (node: Text, index: number | undefined, parent: Parent | undefined) => {
      if (parent === undefined || index === undefined) {
        return;
      }

      // Check if text contains any standard transclusions
      const regex = new RegExp(STANDARD_TRANSCLUSION_PATTERN.source, 'g');
      if (!regex.test(node.value)) {
        return;
      }

      // Parse transclusions from text using configured alias position
      const parsed = parseStandardTransclusionsFromText(node.value, config.aliasPosition);

      // Skip if no changes (no transclusions found after filtering)
      if (parsed.length === 1 && isTextNode(parsed[0])) {
        return;
      }

      // Replace the text node with parsed nodes
      // Cast is needed because StandardTransclusionMdastNode is a custom type not in standard MDAST
      parent.children.splice(index, 1, ...(parsed as PhrasingContent[]));
    });
  });
}

/**
 * Remark plugin that transforms text nodes containing standard transclusions
 * into standardTransclusion MDAST nodes.
 *
 * Uses default configuration (afterTarget alias position).
 * For custom configuration, use createRemarkStandardTransclusion(config).
 *
 * Example:
 *   Input:  "Content: ![[welcome]]"
 *   Output: [Text("Content: "), StandardTransclusion("welcome")]
 */
export const remarkStandardTransclusion = createRemarkStandardTransclusion(DEFAULT_WIKI_LINK_CONFIG);
