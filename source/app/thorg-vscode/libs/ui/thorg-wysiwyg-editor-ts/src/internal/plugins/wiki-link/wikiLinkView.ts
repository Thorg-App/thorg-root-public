/**
 * Milkdown $view plugin registration for wiki-links.
 *
 * Creates a React NodeView that replaces the static toDOM rendering
 * with the WikiLinkView component for async resolution and click handling.
 */

import { $view, type $Node } from '@milkdown/utils';
import type { useNodeViewFactory } from '@prosemirror-adapter/react';
import { wikiLinkNode, createWikiLinkNode } from './wikiLinkNode';
import { WikiLinkView } from './WikiLinkView';

type WikiLinkNodeSchema = ReturnType<typeof createWikiLinkNode>;

/**
 * Creates the Milkdown $view plugin for wiki-link nodes.
 *
 * Must be called inside MilkdownEditorCore with access to useNodeViewFactory.
 * The created view replaces the static toDOM rendering with a React component
 * that handles async resolution and visual state display.
 *
 * IMPORTANT: The nodeSchema parameter MUST be the same instance that was used
 * in the editor's plugin chain (via createWikiLinkPlugin or wikiLinkPlugin).
 * Milkdown's $view matches by object identity, not type name.
 *
 * @param nodeViewFactory - Factory from @prosemirror-adapter/react
 * @param nodeSchema - The wiki-link node schema instance (optional, defaults to wikiLinkNode)
 * @returns Milkdown $view plugin
 */
export function createWikiLinkView(
  nodeViewFactory: ReturnType<typeof useNodeViewFactory>,
  nodeSchema: WikiLinkNodeSchema = wikiLinkNode
) {
  return $view(nodeSchema as $Node, () =>
    nodeViewFactory({
      component: WikiLinkView,
      as: 'span',
      contentAs: 'span',
    })
  );
}
