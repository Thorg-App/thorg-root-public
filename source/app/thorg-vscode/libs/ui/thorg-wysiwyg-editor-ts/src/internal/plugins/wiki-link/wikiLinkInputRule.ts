/**
 * Input rule for creating wiki-links during live typing.
 *
 * Transforms typed [[target]] or [[target|alias]] into wiki-link nodes
 * when the user completes the closing brackets.
 */

import { $inputRule } from '@milkdown/utils';
import { InputRule } from '@milkdown/prose/inputrules';
import { WIKI_LINK_PATTERN_CORE } from '../../constants';
import { DEFAULT_WIKI_LINK_CONFIG, type WikiLinkConfig } from '@thorg/core-data-only';
import { createWikiLinkNode } from './wikiLinkNode';
import { extractTargetAndAlias } from './wikiLinkUtils';

/**
 * Creates an input rule that triggers on completing wiki-link syntax.
 *
 * When user types `[[target]]` or `[[target|alias]]` and completes with `]]`,
 * the matched text is replaced with a wiki-link node.
 *
 * Pattern: /\[\[([^\]|]+)(?:\|([^\]]+))?\]\]$/
 * - Must end with $ (input rule requirement)
 * - Captures target (group 1) and optional alias (group 2)
 *
 * @param config - Wiki-link configuration for alias position interpretation
 * @param nodeSchema - The wiki-link node schema (must match the config used)
 * @returns Configured input rule
 */
export function createWikiLinkInputRule(
  config: WikiLinkConfig,
  nodeSchema: ReturnType<typeof createWikiLinkNode>
) {
  return $inputRule((ctx) => {
    // Create regex that matches at end of input (required for input rules)
    const pattern = new RegExp(WIKI_LINK_PATTERN_CORE.source + '$');

    return new InputRule(pattern, (state, match, start, end) => {
      const group1 = match[1];
      const group2 = match[2];

      // Use utility function to interpret groups based on aliasPosition
      const { target, alias } = extractTargetAndAlias(group1, group2, config.aliasPosition);

      // Skip empty targets
      if (!target.trim()) {
        return null;
      }

      // Create wiki-link node with extracted attributes
      const node = nodeSchema.type(ctx).create({ target, alias });

      // Replace the matched text with the node
      return state.tr.replaceWith(start, end, node);
    });
  });
}

/**
 * Input rule that triggers on completing wiki-link syntax.
 *
 * Uses default configuration (afterTarget alias position).
 * For custom configuration, use createWikiLinkInputRule(config, nodeSchema).
 */
export const wikiLinkInputRule = createWikiLinkInputRule(
  DEFAULT_WIKI_LINK_CONFIG,
  createWikiLinkNode(DEFAULT_WIKI_LINK_CONFIG)
);
