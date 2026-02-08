/**
 * ProseMirror node schema for standard transclusion.
 *
 * Defines how standard transclusions are represented in the ProseMirror document model,
 * including DOM serialization and markdown round-trip handling.
 *
 * V1 Note: Transclusion is rendered as a block-level element. When parsed inline
 * (e.g., "text ![[note]] more"), it breaks the paragraph into separate blocks.
 */

import { $node } from '@milkdown/utils';
import { DEFAULT_WIKI_LINK_CONFIG, type WikiLinkConfig } from '@thorg/core-data-only';
import { serializeTransclusionSyntax } from '../wiki-link/wikiLinkUtils';
import type { StandardTransclusionMdastNode } from './remarkStandardTransclusion';

/** Attributes stored on standardTransclusion ProseMirror nodes */
export interface StandardTransclusionNodeAttrs {
  /** The target note identifier */
  target: string;
  /** Optional display alias */
  alias: string;
}

/**
 * Creates a ProseMirror node schema for standard transclusion with the specified configuration.
 *
 * Features:
 * - Block-level, atomic node (cursor cannot enter)
 * - Displays target or alias in static rendering
 * - Round-trips correctly: ![[target]] or ![[target|alias]] (or ![[alias|target]] in beforeTarget mode)
 *
 * @param config - Wiki-link configuration for alias position in serialization
 * @returns Configured $node for standard transclusion
 */
export function createStandardTransclusionNode(config: WikiLinkConfig) {
  return $node('standardTransclusion', () => ({
    // Inline group to allow transclusion within paragraphs (rendered as block via CSS)
    // V1: This allows ![[note]] to be parsed inline, but rendered as block via CSS display: block
    group: 'inline',
    inline: true,
    // Cursor cannot enter the node
    atom: true,
    attrs: {
      target: { default: '' },
      alias: { default: '' },
    },

    parseDOM: [
      {
        tag: 'span[data-standard-transclusion]',
        getAttrs: (dom): StandardTransclusionNodeAttrs => {
          const element = dom as HTMLElement;
          return {
            target: element.getAttribute('data-target') ?? '',
            alias: element.getAttribute('data-alias') ?? '',
          };
        },
      },
    ],

    toDOM: (node): { dom: HTMLSpanElement } => {
      const attrs = node.attrs as StandardTransclusionNodeAttrs;
      const displayText = attrs.alias || attrs.target;

      // Use span for inline compatibility, CSS handles block display
      const span = document.createElement('span');
      span.className = 'standardTransclusion';
      span.setAttribute('data-standard-transclusion', '');
      span.setAttribute('data-target', attrs.target);
      span.setAttribute('data-alias', attrs.alias);
      span.contentEditable = 'false';

      // Static rendering: show ![[target]] or ![[target|alias]] placeholder
      const placeholder = document.createElement('span');
      placeholder.className = 'standardTransclusionStatusMessage standardTransclusionPlaceholder';
      placeholder.textContent = `![[${displayText}]]`;
      span.appendChild(placeholder);

      return { dom: span };
    },

    parseMarkdown: {
      match: (mdastNode: unknown): mdastNode is StandardTransclusionMdastNode => {
        return (
          typeof mdastNode === 'object' &&
          mdastNode !== null &&
          'type' in mdastNode &&
          (mdastNode as { type: unknown }).type === 'standardTransclusion'
        );
      },
      runner: (state, mdastNode, type) => {
        // Cast through unknown since TypeScript doesn't know about our custom MDAST type
        const transclusion = mdastNode as unknown as StandardTransclusionMdastNode;
        state.addNode(type, {
          target: transclusion.target,
          alias: transclusion.alias ?? '',
        });
      },
    },

    toMarkdown: {
      match: (pmNode) => pmNode.type.name === 'standardTransclusion',
      runner: (state, pmNode) => {
        const attrs = pmNode.attrs as StandardTransclusionNodeAttrs;
        const { target, alias } = attrs;

        // Serialize using configured alias position
        const value = serializeTransclusionSyntax(target, alias, config.aliasPosition);

        // Add as text node to MDAST output
        state.addNode('text', undefined, undefined, { value });
      },
    },
  }));
}

/**
 * ProseMirror node schema for standard transclusion.
 *
 * Uses default configuration (afterTarget alias position).
 * For custom configuration, use createStandardTransclusionNode(config).
 *
 * When StandardTransclusionView (React NodeView) is loaded, it replaces toDOM rendering
 * and handles content fetching and nested Milkdown rendering. The toDOM serves as a
 * fallback for static rendering when no resolver is provided.
 */
export const standardTransclusionNode = createStandardTransclusionNode(DEFAULT_WIKI_LINK_CONFIG);
