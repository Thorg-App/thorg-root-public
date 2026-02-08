import { useEffect, useRef, useMemo } from 'react';
import { Editor, rootCtx, defaultValueCtx, remarkStringifyOptionsCtx, editorViewCtx, parserCtx } from '@milkdown/core';
import { commonmark } from '@milkdown/preset-commonmark';
import { gfm } from '@milkdown/preset-gfm';
import { nord } from '@milkdown/theme-nord';
import { Slice } from '@milkdown/prose/model';
import { listener, listenerCtx } from '@milkdown/plugin-listener';
import { Milkdown, MilkdownProvider, useEditor, useInstance } from '@milkdown/react';
import { ProsemirrorAdapterProvider, useNodeViewFactory } from '@prosemirror-adapter/react';
import type { NoteFrontmatter } from '@thorg/core-data-only';

import '@milkdown/theme-nord/style.css';

import { createWikiLinkView } from '../internal/plugins/wiki-link';
import { createStandardTransclusionView } from '../internal/plugins/standard-transclusion';
import { createWikiFeaturePlugins } from '../internal/plugins/wikiFeaturePlugins';
import { tableControlsPlugin } from '../internal/plugins/table-controls';
import { tableNavigationPlugin } from '../internal/plugins/table-navigation';
import { createMermaidPlugin, createMermaidDiagramView, mermaidNavigationPlugin } from '../internal/plugins/mermaid';
import '../internal/plugins/mermaid/mermaidDiagram.css';
import { htmlElementsRemarkPlugins, htmlElementsSchemaPlugins } from '../internal/plugins/html-elements';
import '../internal/plugins/html-elements/htmlElements.css';
import { WikiLinkContextProvider, useWikiLinkContext } from '../internal/context';
import { DEFAULT_WIKI_LINK_CONFIG, type WikiLinkConfig, type WikiLinkTarget, type WikiLinkResolver } from '@thorg/core-data-only';

export interface UserEdit {
  /** Markdown content after user edit */
  outMarkdown: string;
  /**
   * Frontmatter passed through unchanged from `inFrontmatter`.
   * The editor does not modify frontmatter - this enables consumers to
   * reconstruct the complete note after edits.
   */
  outFrontmatter: NoteFrontmatter;
  /** When the edit occurred (Date.now()) */
  timestampMillis: number;
}

export interface ThorgEditorProps {
  /** Markdown coming in from external source */
  inMarkdown: string;

  /**
   * Frontmatter data for the current note.
   * The `id` field is used for loop detection in transclusion.
   * Import type from: `import type { NoteFrontmatter } from '@thorg/core-data-only';`
   */
  inFrontmatter: NoteFrontmatter;

  /** Called when user edits content (not called for programmatic updates) */
  onUserEdit: (edit: UserEdit) => void;

  /** Async resolver for wiki link metadata and transclusion content. */
  wikiLinkResolver: WikiLinkResolver;

  /** Called when user clicks a wiki link. */
  onWikiLinkClick?: (target: WikiLinkTarget) => void;

  /**
   * Configuration for wiki-link alias position.
   * - `afterTarget` (default): `[[target|alias]]` (Obsidian/Wikipedia style)
   * - `beforeTarget`: `[[alias|target]]` (some other wiki systems)
   *
   * Note: Changing config requires editor recreation.
   */
  wikiLinkConfig?: WikiLinkConfig;
}

interface MilkdownEditorCoreProps {
  inMarkdown: string;
  inFrontmatter: NoteFrontmatter;
  onUserEdit: (edit: UserEdit) => void;
  config: WikiLinkConfig;
}

function MilkdownEditorCore({ inMarkdown, inFrontmatter, onUserEdit, config }: MilkdownEditorCoreProps) {
  const isProgrammaticUpdate = useRef(false);
  // Track last emitted markdown to ignore echoes of our own edits
  const lastEmittedMarkdown = useRef<string | null>(null);
  const onUserEditRef = useRef(onUserEdit);
  // Store frontmatter in ref for stable access in listener callback
  const inFrontmatterRef = useRef(inFrontmatter);
  const [loading, getEditor] = useInstance();

  // NodeView factory for React-based wiki-link rendering
  const nodeViewFactory = useNodeViewFactory();

  // Get resolver from context to conditionally load WikiLinkView
  const { resolver } = useWikiLinkContext();

  // Create wiki feature plugins with correct ordering (transclusion before wiki-link)
  // IMPORTANT: The nodeSchema instances returned here MUST be passed to the view creators
  // because Milkdown's $view matches by object identity, not type name.
  const wikiFeaturePlugins = useMemo(() => createWikiFeaturePlugins(config), [config]);

  // Create mermaid plugin bundle (always enabled)
  // Uses factory to ensure nodeSchema identity matches between plugins and view
  const mermaidPlugin = useMemo(() => createMermaidPlugin(), []);

  // Keep refs updated to avoid stale closures
  useEffect(() => {
    onUserEditRef.current = onUserEdit;
  }, [onUserEdit]);

  useEffect(() => {
    inFrontmatterRef.current = inFrontmatter;
  }, [inFrontmatter]);

  useEditor((root) =>
    Editor.make()
      .config((ctx) => {
        ctx.set(rootCtx, root);
        ctx.set(defaultValueCtx, inMarkdown);

        const listenerManager = ctx.get(listenerCtx);
        listenerManager.markdownUpdated((_ctx, markdown, prevMarkdown) => {
          if (isProgrammaticUpdate.current) {
            return;
          }
          if (markdown !== prevMarkdown) {
            lastEmittedMarkdown.current = markdown;
            onUserEditRef.current({
              outMarkdown: markdown,
              outFrontmatter: inFrontmatterRef.current,
              timestampMillis: Date.now(),
            });
          }
        });

        // Customize markdown serialization to prevent unwanted bracket escaping.
        // By default, remark-stringify escapes brackets ([, ], (, )) which breaks
        // wiki-links [[...]] and empty link syntax [](). We unescape these after
        // the standard safe() processing.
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
      // HTML remark plugins MUST be BEFORE commonmark.
      // Why: Commonmark's remarkPreserveEmptyLinePlugin removes <br> html nodes.
      // Our plugins transform them to break/image MDAST nodes first.
      .use(htmlElementsRemarkPlugins)
      .use(commonmark)
      .use(gfm)
      .use(listener)
      // HTML schema overrides MUST be AFTER commonmark to replace schemas
      .use(htmlElementsSchemaPlugins)
      // Table controls for add row/column UI
      .use(tableControlsPlugin)
      // Table keyboard navigation (Enter/arrows)
      .use(tableNavigationPlugin)
      // Wiki features with correct ordering encapsulated in factory
      .use(wikiFeaturePlugins.plugins)
      // Conditionally load React NodeViews when resolver is provided
      // CRITICAL: Pass the same nodeSchema instances that were used above
      .use(resolver ? createStandardTransclusionView(nodeViewFactory, wikiFeaturePlugins.transclusion.nodeSchema) : [])
      .use(resolver ? createWikiLinkView(nodeViewFactory, wikiFeaturePlugins.wikiLink.nodeSchema) : [])
      // Mermaid diagram support (always enabled)
      .use(mermaidPlugin.plugins)
      .use(createMermaidDiagramView(nodeViewFactory, mermaidPlugin.nodeSchema))
      // Mermaid keyboard navigation (ArrowDown/Up into edit area)
      .use(mermaidNavigationPlugin)
  , [resolver, nodeViewFactory, wikiFeaturePlugins, mermaidPlugin]);

  useEffect(() => {
    if (loading) return;

    const editor = getEditor();
    if (!editor) return;

    // Skip if this is an echo of our own edit
    if (inMarkdown === lastEmittedMarkdown.current) {
      return;
    }

    // Defer to microtask to avoid React 19 "flushSync during lifecycle" warning.
    // @prosemirror-adapter/react uses flushSync internally when NodeViews render,
    // and React 19 disallows flushSync during useEffect.
    queueMicrotask(() => {
      // Parse incoming markdown and compare at the document level to avoid
      // unnecessary DOM rebuilds from whitespace-only differences.
      editor.action((ctx) => {
        const view = ctx.get(editorViewCtx);
        const parser = ctx.get(parserCtx);
        const newDoc = parser(inMarkdown);
        if (!newDoc) return;

        if (view.state.doc.eq(newDoc)) return;

        isProgrammaticUpdate.current = true;
        try {
          const { state } = view;
          view.dispatch(
            state.tr.replace(0, state.doc.content.size, new Slice(newDoc.content, 0, 0))
          );
        } finally {
          isProgrammaticUpdate.current = false;
        }
      });
    });
  }, [inMarkdown, loading, getEditor]);

  return <Milkdown />;
}

/**
 * A controlled Milkdown markdown editor with Nord theme.
 *
 * Accepts markdown via `inMarkdown` prop and emits user edits via `onUserEdit`.
 * Programmatic updates (via inMarkdown changes) do not trigger onUserEdit.
 *
 * Wiki-links are rendered with async resolution via the required `wikiLinkResolver`
 * prop (title lookup, broken state detection). Loop detection uses `inFrontmatter.id`.
 */
export function ThorgMarkdownEditor({
  inMarkdown,
  inFrontmatter,
  onUserEdit,
  wikiLinkResolver,
  onWikiLinkClick,
  wikiLinkConfig,
}: ThorgEditorProps) {
  const effectiveConfig = wikiLinkConfig ?? DEFAULT_WIKI_LINK_CONFIG;

  return (
    <WikiLinkContextProvider
      resolver={wikiLinkResolver}
      currentNoteId={inFrontmatter.id}
      onWikiLinkClick={onWikiLinkClick}
      config={effectiveConfig}
    >
      <ProsemirrorAdapterProvider>
        <MilkdownProvider>
          <MilkdownEditorCore
            inMarkdown={inMarkdown}
            inFrontmatter={inFrontmatter}
            onUserEdit={onUserEdit}
            config={effectiveConfig}
          />
        </MilkdownProvider>
      </ProsemirrorAdapterProvider>
    </WikiLinkContextProvider>
  );
}
