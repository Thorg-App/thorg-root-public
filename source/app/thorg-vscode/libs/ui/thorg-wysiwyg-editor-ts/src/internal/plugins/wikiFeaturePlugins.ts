/**
 * Factory for creating wiki feature plugins with correct loading order.
 *
 * This module encapsulates the plugin ordering requirement:
 * Transclusion must load BEFORE wiki-link because `![[...]]` must be parsed
 * before `[[...]]` (transclusion pattern includes `!`, wiki-link doesn't).
 *
 * Without this factory, consumers need to know about the ordering dependency,
 * which is fragile and error-prone.
 */

import type { MilkdownPlugin } from '@milkdown/ctx';
import { createWikiLinkPlugin, type WikiLinkPluginResult } from './wiki-link';
import { createStandardTransclusionPlugin, type StandardTransclusionPluginResult } from './standard-transclusion';
import type { WikiLinkConfig } from '@thorg/core-data-only';

/**
 * Result of creating wiki feature plugins.
 */
export interface WikiFeaturePluginsResult {
  /**
   * Combined plugins array in correct loading order.
   * Use this with editor.use() for safe plugin registration.
   */
  readonly plugins: MilkdownPlugin[];

  /**
   * Individual plugin results for view registration.
   * The nodeSchema from each result must be passed to view creators.
   */
  readonly transclusion: StandardTransclusionPluginResult;
  readonly wikiLink: WikiLinkPluginResult;
}

/**
 * Creates wiki feature plugins (transclusion and wiki-link) with correct loading order.
 *
 * IMPORTANT: This factory encapsulates the ordering requirement that transclusion
 * must be loaded before wiki-link. Always use this instead of creating plugins
 * individually to avoid subtle parsing bugs.
 *
 * @param config - Wiki-link configuration (alias position)
 * @returns Combined plugins and individual results for view registration
 *
 * @example
 * ```typescript
 * const { plugins, transclusion, wikiLink } = createWikiFeaturePlugins(config);
 *
 * Editor.make()
 *   .use(plugins)  // Correct order guaranteed
 *   .use(resolver ? createStandardTransclusionView(nodeViewFactory, transclusion.nodeSchema) : [])
 *   .use(resolver ? createWikiLinkView(nodeViewFactory, wikiLink.nodeSchema) : []);
 * ```
 */
export function createWikiFeaturePlugins(config: WikiLinkConfig): WikiFeaturePluginsResult {
  // Create individual plugin results
  const transclusion = createStandardTransclusionPlugin(config);
  const wikiLink = createWikiLinkPlugin(config);

  // Combine in correct order: transclusion FIRST, then wiki-link
  // This ensures ![[...]] patterns are matched before [[...]] patterns
  const plugins: MilkdownPlugin[] = [
    ...transclusion.plugins,
    ...wikiLink.plugins,
  ];

  return {
    plugins,
    transclusion,
    wikiLink,
  };
}
