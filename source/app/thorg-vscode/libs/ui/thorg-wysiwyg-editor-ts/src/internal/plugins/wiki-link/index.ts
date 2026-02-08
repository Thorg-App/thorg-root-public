/**
 * Wiki-link Milkdown plugin.
 *
 * Provides wiki-link syntax support ([[target]] and [[target|alias]]) for
 * the Thorg WYSIWYG editor.
 *
 * Components:
 * - remarkWikiLink: Parses wiki-link syntax in Markdown to MDAST
 * - wikiLinkNode: ProseMirror node schema for wiki-links
 * - wikiLinkInputRule: Live typing creates wiki-link nodes
 * - createWikiLinkView: React NodeView for async resolution (Phase 3)
 *
 * Usage:
 *   import { wikiLinkPlugin, createWikiLinkView } from '../internal/plugins/wiki-link';
 *   Editor.make()
 *     .use(wikiLinkPlugin)  // Always load for parsing
 *     .use(resolver ? createWikiLinkView(nodeViewFactory) : []);  // Conditional
 *
 * For custom alias position configuration:
 *   import { createWikiLinkPlugin } from '../internal/plugins/wiki-link';
 *   Editor.make()
 *     .use(createWikiLinkPlugin({ aliasPosition: 'beforeTarget' }))
 */

// Import CSS for global .wikiLink styles
import './wikiLink.css';

import type { MilkdownPlugin } from '@milkdown/ctx';
import type { WikiLinkConfig } from '@thorg/core-data-only';

// Individual component exports for testing/debugging
export { remarkWikiLink, createRemarkWikiLink, type WikiLinkMdastNode } from './remarkWikiLink';
export { wikiLinkNode, createWikiLinkNode, type WikiLinkNodeAttrs } from './wikiLinkNode';
export { wikiLinkInputRule, createWikiLinkInputRule } from './wikiLinkInputRule';

// Utility exports
export { extractTargetAndAlias, serializeWikiLinkSyntax, serializeTransclusionSyntax } from './wikiLinkUtils';

// React NodeView export (Phase 3)
export { createWikiLinkView } from './wikiLinkView';
export { WikiLinkView } from './WikiLinkView';

// Internal imports for combined plugin
import { createRemarkWikiLink, remarkWikiLink } from './remarkWikiLink';
import { createWikiLinkNode, wikiLinkNode } from './wikiLinkNode';
import { createWikiLinkInputRule, wikiLinkInputRule } from './wikiLinkInputRule';

/**
 * Result of creating a wiki-link plugin with configuration.
 */
export interface WikiLinkPluginResult {
  /** The plugin array to pass to editor.use() */
  plugins: MilkdownPlugin[];
  /** The node schema instance - needed for view registration */
  nodeSchema: ReturnType<typeof createWikiLinkNode>;
}

/**
 * Creates a wiki-link plugin with the specified configuration.
 *
 * @param config - Wiki-link configuration for alias position
 * @returns Object with plugins array and nodeSchema for view registration
 *
 * @example
 *   // Use beforeTarget alias position: [[alias|target]]
 *   const { plugins, nodeSchema } = createWikiLinkPlugin({ aliasPosition: 'beforeTarget' });
 *   Editor.make()
 *     .use(plugins)
 *     .use(createWikiLinkView(nodeViewFactory, nodeSchema))
 */
export function createWikiLinkPlugin(config: WikiLinkConfig): WikiLinkPluginResult {
  const remarkPlugin = createRemarkWikiLink(config);
  const nodeSchema = createWikiLinkNode(config);
  const inputRule = createWikiLinkInputRule(config, nodeSchema);
  return {
    plugins: [remarkPlugin, nodeSchema, inputRule].flat(),
    nodeSchema,
  };
}

/**
 * Combined wiki-link plugin for Milkdown (parsing/schema).
 *
 * Uses default configuration (afterTarget alias position).
 * For custom configuration, use createWikiLinkPlugin(config).
 *
 * Always load this plugin for wiki-link syntax parsing.
 * For async resolution, also load createWikiLinkView conditionally.
 *
 * Order matters: remark plugin must come before node schema.
 */
export const wikiLinkPlugin = [
  remarkWikiLink,
  wikiLinkNode,
  wikiLinkInputRule,
].flat();
