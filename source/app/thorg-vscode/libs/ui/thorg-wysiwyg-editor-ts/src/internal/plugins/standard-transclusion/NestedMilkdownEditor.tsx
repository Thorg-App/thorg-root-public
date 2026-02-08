/**
 * Read-only nested Milkdown editor for rendering transcluded content.
 *
 * This component creates a new Milkdown instance with:
 * - Read-only mode (editable: false)
 * - Same plugins as parent (wiki-links and transclusions work inside)
 * - Extended ancestorPath for loop detection
 * - Inherited config from parent context (for consistent alias position)
 */

import { useMemo } from 'react';
import { Editor, rootCtx, defaultValueCtx, editorViewOptionsCtx, remarkStringifyOptionsCtx } from '@milkdown/core';
import { commonmark } from '@milkdown/preset-commonmark';
import { gfm } from '@milkdown/preset-gfm';
import { nord } from '@milkdown/theme-nord';
import { Milkdown, MilkdownProvider, useEditor } from '@milkdown/react';
import { ProsemirrorAdapterProvider, useNodeViewFactory } from '@prosemirror-adapter/react';

import { createWikiLinkView } from '../wiki-link';
import { createStandardTransclusionView } from './index';
import { createWikiFeaturePlugins } from '../wikiFeaturePlugins';
import { WikiLinkContextProvider, useWikiLinkContext } from '../../context';

export interface NestedMilkdownEditorProps {
  /** Raw markdown content to render */
  readonly content: string;
  /** Note ID for extending ancestorPath */
  readonly noteId: string;
}

/**
 * Internal editor core that uses the context.
 */
function NestedEditorCore({ content }: { content: string }) {
  const nodeViewFactory = useNodeViewFactory();
  const { resolver, config } = useWikiLinkContext();

  // Create wiki feature plugins with correct ordering (transclusion before wiki-link)
  // IMPORTANT: The nodeSchema instances returned here MUST be passed to the view creators
  // because Milkdown's $view matches by object identity, not type name.
  const wikiFeaturePlugins = useMemo(() => createWikiFeaturePlugins(config), [config]);

  useEditor((root) =>
    Editor.make()
      .config((ctx) => {
        ctx.set(rootCtx, root);
        ctx.set(defaultValueCtx, content);

        // Set editor to read-only mode
        ctx.update(editorViewOptionsCtx, (prev) => ({
          ...prev,
          editable: () => false,
        }));

        // Same markdown options as parent editor (bracket unescaping)
        ctx.update(remarkStringifyOptionsCtx, (prev) => ({
          ...prev,
          handlers: {
            ...prev.handlers,
            text: (node, _parent, state, info) => {
              const escaped = state.safe(node.value, { ...info, encode: [] });
              return escaped
                .replace(/\\\[/g, '[')
                .replace(/\\\]/g, ']')
                .replace(/\\\(/g, '(')
                .replace(/\\\)/g, ')');
            },
          },
        }));
      })
      .config(nord)
      .use(commonmark)
      .use(gfm)
      // Wiki features with correct ordering encapsulated in factory
      .use(wikiFeaturePlugins.plugins)
      // CRITICAL: Pass the same nodeSchema instances that were used above
      .use(resolver ? createStandardTransclusionView(nodeViewFactory, wikiFeaturePlugins.transclusion.nodeSchema) : [])
      .use(resolver ? createWikiLinkView(nodeViewFactory, wikiFeaturePlugins.wikiLink.nodeSchema) : [])
  , [resolver, nodeViewFactory, wikiFeaturePlugins]);

  return <Milkdown />;
}

/**
 * Read-only nested Milkdown editor for transcluded content.
 *
 * Wraps content in a new WikiLinkContext with extended ancestorPath
 * to enable loop detection for nested transclusions.
 * Inherits config from parent context for consistent alias position.
 */
export function NestedMilkdownEditor({ content, noteId }: NestedMilkdownEditorProps) {
  const parentContext = useWikiLinkContext();

  return (
    <WikiLinkContextProvider
      resolver={parentContext.resolver ?? undefined}
      currentNoteId={noteId}
      inheritedAncestorPath={parentContext.ancestorPath}
      onWikiLinkClick={parentContext.onWikiLinkClick}
      config={parentContext.config}
    >
      <ProsemirrorAdapterProvider>
        <MilkdownProvider>
          <NestedEditorCore content={content} />
        </MilkdownProvider>
      </ProsemirrorAdapterProvider>
    </WikiLinkContextProvider>
  );
}
