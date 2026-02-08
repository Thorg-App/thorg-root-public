/**
 * ProseMirror node schema for Mermaid diagrams.
 *
 * Defines how Mermaid diagrams are represented in the ProseMirror document model,
 * including DOM serialization and markdown round-trip handling.
 *
 * The node bridges MDAST nodes (from remarkMermaid.ts) to ProseMirror,
 * enabling markdown round-trip fidelity for ```mermaid code blocks.
 */

import { $node } from '@milkdown/utils';
import type { MermaidDiagramMdastNode } from './remarkMermaid';

/** Attributes stored on mermaidDiagram ProseMirror nodes */
export interface MermaidDiagramNodeAttrs {
  /** The Mermaid source code (diagram definition) */
  code: string;
}

/**
 * ProseMirror node schema for Mermaid diagrams.
 *
 * Features:
 * - Block-level node (code blocks are naturally block elements in MDAST)
 * - Atomic node (cursor cannot enter)
 * - Round-trips correctly: ```mermaid ... ```
 *
 * When MermaidDiagramView (React NodeView) is loaded, it replaces toDOM rendering
 * and handles diagram rendering with mermaid.js. The toDOM serves as a static
 * fallback showing the code block content.
 *
 * Note: Unlike wiki-links and transclusions (which are inline text replacements),
 * mermaid diagrams replace code blocks which are block-level in MDAST.
 */
export const mermaidDiagramNode = $node('mermaidDiagram', () => ({
  // Block-level node (code blocks are naturally block elements)
  group: 'block',
  // Cursor cannot enter the node
  atom: true,
  attrs: {
    code: { default: '' },
  },

  parseDOM: [
    {
      tag: 'div[data-mermaid-diagram]',
      getAttrs: (dom): MermaidDiagramNodeAttrs => {
        const element = dom as HTMLElement;
        return {
          code: element.getAttribute('data-code') ?? '',
        };
      },
    },
  ],

  toDOM: (node): { dom: HTMLDivElement } => {
    const attrs = node.attrs as MermaidDiagramNodeAttrs;

    // Block-level element for mermaid diagrams
    const div = document.createElement('div');
    div.className = 'mermaidDiagram';
    div.setAttribute('data-mermaid-diagram', '');
    div.setAttribute('data-code', attrs.code);
    div.contentEditable = 'false';

    // Static rendering: show code block placeholder
    const placeholder = document.createElement('pre');
    placeholder.className = 'mermaidDiagramPlaceholder';
    placeholder.textContent = '```mermaid\n' + attrs.code + '\n```';
    div.appendChild(placeholder);

    return { dom: div };
  },

  parseMarkdown: {
    match: (mdastNode: unknown): mdastNode is MermaidDiagramMdastNode => {
      return (
        typeof mdastNode === 'object' &&
        mdastNode !== null &&
        'type' in mdastNode &&
        (mdastNode as { type: unknown }).type === 'mermaidDiagram'
      );
    },
    runner: (state, mdastNode, type) => {
      // Cast through unknown since TypeScript doesn't know about our custom MDAST type
      const mermaid = mdastNode as unknown as MermaidDiagramMdastNode;
      state.addNode(type, {
        code: mermaid.value,
      });
    },
  },

  toMarkdown: {
    match: (pmNode) => pmNode.type.name === 'mermaidDiagram',
    runner: (state, pmNode) => {
      const attrs = pmNode.attrs as MermaidDiagramNodeAttrs;
      const { code } = attrs;

      // Normalize: trimEnd ensures consistent round-trip (no double newlines)
      const normalizedCode = code.trimEnd();

      // Serialize as MDAST code node with 'mermaid' language.
      // remark-stringify will output the proper fenced code block syntax.
      // Using 'code' (block-level) instead of 'text' (inline) is critical
      // for correct markdown structure.
      state.addNode('code', undefined, normalizedCode, {
        lang: 'mermaid',
      });
    },
  },
}));
