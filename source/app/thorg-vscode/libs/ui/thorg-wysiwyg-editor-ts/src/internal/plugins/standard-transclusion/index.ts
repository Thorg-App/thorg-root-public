/**
 * Standard transclusion Milkdown plugin.
 *
 * Provides standard transclusion syntax support (![[target]] and ![[target|alias]])
 * for the Thorg WYSIWYG editor.
 *
 * Components:
 * - remarkStandardTransclusion: Parses transclusion syntax in Markdown to MDAST
 * - standardTransclusionNode: ProseMirror node schema for transclusions
 * - createStandardTransclusionView: React NodeView for async content loading (Phase 4)
 * - detectLoop: Pure function for loop detection
 *
 * Usage:
 *   import { standardTransclusionPlugin, createStandardTransclusionView } from '../internal/plugins/standard-transclusion';
 *   Editor.make()
 *     .use(standardTransclusionPlugin)  // Always load for parsing
 *     .use(resolver ? createStandardTransclusionView(nodeViewFactory) : []);  // Conditional
 *
 * For custom alias position configuration:
 *   import { createStandardTransclusionPlugin } from '../internal/plugins/standard-transclusion';
 *   Editor.make()
 *     .use(createStandardTransclusionPlugin({ aliasPosition: 'beforeTarget' }))
 */

// Import CSS for global .standardTransclusion styles
import './standardTransclusion.css';

import type { MilkdownPlugin } from '@milkdown/ctx';
import type { WikiLinkConfig } from '@thorg/core-data-only';

// Individual component exports for testing/debugging
export {
  remarkStandardTransclusion,
  createRemarkStandardTransclusion,
  parseStandardTransclusionsFromText,
  STANDARD_TRANSCLUSION_PATTERN,
  type StandardTransclusionMdastNode,
} from './remarkStandardTransclusion';

export {
  standardTransclusionNode,
  createStandardTransclusionNode,
  type StandardTransclusionNodeAttrs,
} from './standardTransclusionNode';

export {
  detectLoop,
  type LoopDetectionResult,
} from './loopDetection';

// React NodeView exports
export { createStandardTransclusionView } from './standardTransclusionView';
export { StandardTransclusionView } from './StandardTransclusionView';
export { NestedMilkdownEditor, type NestedMilkdownEditorProps } from './NestedMilkdownEditor';
export { TransclusionErrorBoundary, type TransclusionErrorBoundaryProps } from './TransclusionErrorBoundary';

// Internal imports for combined plugin
import { createRemarkStandardTransclusion, remarkStandardTransclusion } from './remarkStandardTransclusion';
import { createStandardTransclusionNode, standardTransclusionNode } from './standardTransclusionNode';

/**
 * Result of creating a standard transclusion plugin with configuration.
 */
export interface StandardTransclusionPluginResult {
  /** The plugin array to pass to editor.use() */
  plugins: MilkdownPlugin[];
  /** The node schema instance - needed for view registration */
  nodeSchema: ReturnType<typeof createStandardTransclusionNode>;
}

/**
 * Creates a standard transclusion plugin with the specified configuration.
 *
 * @param config - Wiki-link configuration for alias position
 * @returns Object with plugins array and nodeSchema for view registration
 *
 * @example
 *   // Use beforeTarget alias position: ![[alias|target]]
 *   const { plugins, nodeSchema } = createStandardTransclusionPlugin({ aliasPosition: 'beforeTarget' });
 *   Editor.make()
 *     .use(plugins)
 *     .use(createStandardTransclusionView(nodeViewFactory, nodeSchema))
 */
export function createStandardTransclusionPlugin(config: WikiLinkConfig): StandardTransclusionPluginResult {
  const remarkPlugin = createRemarkStandardTransclusion(config);
  const nodeSchema = createStandardTransclusionNode(config);
  return {
    plugins: [remarkPlugin, nodeSchema].flat(),
    nodeSchema,
  };
}

/**
 * Combined standard transclusion plugin for Milkdown (parsing/schema).
 *
 * Uses default configuration (afterTarget alias position).
 * For custom configuration, use createStandardTransclusionPlugin(config).
 *
 * Always load this plugin for transclusion syntax parsing.
 * For async content loading, also load createStandardTransclusionView conditionally.
 *
 * Order matters: remark plugin must come before node schema.
 */
export const standardTransclusionPlugin = [
  remarkStandardTransclusion,
  standardTransclusionNode,
].flat();
