/**
 * Milkdown $view plugin registration for standard transclusion.
 *
 * Creates a React NodeView that replaces the static toDOM rendering
 * with the StandardTransclusionView component for async content loading.
 */

import { $view, type $Node } from '@milkdown/utils';
import type { useNodeViewFactory } from '@prosemirror-adapter/react';
import { standardTransclusionNode, createStandardTransclusionNode } from './standardTransclusionNode';
import { StandardTransclusionView } from './StandardTransclusionView';

type StandardTransclusionNodeSchema = ReturnType<typeof createStandardTransclusionNode>;

/**
 * Creates the Milkdown $view plugin for standard transclusion nodes.
 *
 * Must be called inside MilkdownEditorCore with access to useNodeViewFactory.
 * The created view replaces the static toDOM rendering with a React component
 * that handles async content fetching and nested Milkdown rendering.
 *
 * IMPORTANT: The nodeSchema parameter MUST be the same instance that was used
 * in the editor's plugin chain (via createStandardTransclusionPlugin or standardTransclusionPlugin).
 * Milkdown's $view matches by object identity, not type name.
 *
 * @param nodeViewFactory - Factory from @prosemirror-adapter/react
 * @param nodeSchema - The transclusion node schema instance (optional, defaults to standardTransclusionNode)
 * @returns Milkdown $view plugin
 */
export function createStandardTransclusionView(
  nodeViewFactory: ReturnType<typeof useNodeViewFactory>,
  nodeSchema: StandardTransclusionNodeSchema = standardTransclusionNode
) {
  return $view(nodeSchema as $Node, () =>
    nodeViewFactory({
      component: StandardTransclusionView,
      // Use span for inline compatibility; CSS handles block display
      as: 'span',
      contentAs: 'span',
    })
  );
}
