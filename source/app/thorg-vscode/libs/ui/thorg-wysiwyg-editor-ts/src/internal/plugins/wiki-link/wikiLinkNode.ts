/**
 * ProseMirror node schema for wiki-links.
 *
 * Defines how wiki-links are represented in the ProseMirror document model,
 * including DOM serialization and markdown round-trip handling.
 */

import { $node } from '@milkdown/utils';
import { DEFAULT_WIKI_LINK_CONFIG, type WikiLinkConfig } from '@thorg/core-data-only';
import { serializeWikiLinkSyntax } from './wikiLinkUtils';
import type { WikiLinkMdastNode } from './remarkWikiLink';

/** Attributes stored on wiki-link ProseMirror nodes */
export interface WikiLinkNodeAttrs {
  /** The target note identifier */
  target: string;
  /** Optional display alias */
  alias: string;
}

/**
 * Creates a ProseMirror node schema for wiki-links with the specified configuration.
 *
 * Features:
 * - Inline, atomic node (cursor cannot enter)
 * - Displays alias if present, otherwise target
 * - Round-trips correctly: [[target]] or [[target|alias]] (or [[alias|target]] in beforeTarget mode)
 *
 * @param config - Wiki-link configuration for alias position in serialization
 * @returns Configured $node for wiki-links
 */
export function createWikiLinkNode(config: WikiLinkConfig) {
  return $node('wikiLink', () => ({
    group: 'inline',
    inline: true,
    atom: true,
    attrs: {
      target: { default: '' },
      alias: { default: '' },
    },

    parseDOM: [
      {
        tag: 'span[data-wiki-link]',
        getAttrs: (dom): WikiLinkNodeAttrs => {
          const element = dom as HTMLElement;
          return {
            target: element.getAttribute('data-target') ?? '',
            alias: element.getAttribute('data-alias') ?? '',
          };
        },
      },
    ],

    toDOM: (node): { dom: HTMLSpanElement } => {
      const attrs = node.attrs as WikiLinkNodeAttrs;
      const displayText = attrs.alias || attrs.target;

      const span = document.createElement('span');
      span.className = 'wikiLink';
      span.setAttribute('data-wiki-link', '');
      span.setAttribute('data-target', attrs.target);
      span.setAttribute('data-alias', attrs.alias);
      span.textContent = displayText;
      span.contentEditable = 'false';

      // Note: Click handling is done by WikiLinkView when resolver is provided.
      // This toDOM is used only for static rendering (no resolver).

      return { dom: span };
    },

    parseMarkdown: {
      match: (mdastNode: unknown): mdastNode is WikiLinkMdastNode => {
        return (
          typeof mdastNode === 'object' &&
          mdastNode !== null &&
          'type' in mdastNode &&
          (mdastNode as { type: unknown }).type === 'wikiLink'
        );
      },
      runner: (state, mdastNode, type) => {
        // Cast through unknown since TypeScript doesn't know about our custom MDAST type
        const wikiLink = mdastNode as unknown as WikiLinkMdastNode;
        state.addNode(type, {
          target: wikiLink.target,
          alias: wikiLink.alias ?? '',
        });
      },
    },

    toMarkdown: {
      match: (pmNode) => pmNode.type.name === 'wikiLink',
      runner: (state, pmNode) => {
        const attrs = pmNode.attrs as WikiLinkNodeAttrs;
        const { target, alias } = attrs;

        // Serialize using configured alias position
        const value = serializeWikiLinkSyntax(target, alias, config.aliasPosition);

        // Add as text node to MDAST output
        state.addNode('text', undefined, undefined, { value });
      },
    },
  }));
}

/**
 * ProseMirror node schema for wiki-links.
 *
 * Uses default configuration (afterTarget alias position).
 * For custom configuration, use createWikiLinkNode(config).
 *
 * When WikiLinkView (React NodeView) is loaded, it replaces toDOM rendering
 * and handles click events. The toDOM serves as a fallback for static rendering
 * when no resolver is provided.
 */
export const wikiLinkNode = createWikiLinkNode(DEFAULT_WIKI_LINK_CONFIG);
