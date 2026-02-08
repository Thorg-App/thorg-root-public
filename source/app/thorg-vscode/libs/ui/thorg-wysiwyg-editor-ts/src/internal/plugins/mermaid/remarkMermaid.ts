/**
 * Remark plugin for parsing Mermaid diagram code blocks in Markdown.
 *
 * Transforms code nodes with lang='mermaid' into mermaidDiagram MDAST nodes
 * that can be processed by the ProseMirror node schema.
 *
 * Unlike wiki-link (which splits text nodes), this plugin visits code nodes
 * that are already parsed by commonmark.
 */

import { $remark } from '@milkdown/utils';
import { visit } from 'unist-util-visit';
import type { Root, Code, Parent } from 'mdast';

/**
 * Custom MDAST node type for Mermaid diagrams.
 * This is the intermediate representation between Markdown and ProseMirror.
 */
export interface MermaidDiagramMdastNode {
  /** Node type identifier for MDAST matching */
  type: 'mermaidDiagram';
  /** The Mermaid source code (diagram definition) */
  value: string;
}

/**
 * Remark plugin that transforms code blocks with lang='mermaid' into
 * mermaidDiagram MDAST nodes.
 *
 * Example:
 *   Input:  ```mermaid
 *           graph TD
 *             A --> B
 *           ```
 *   Output: { type: 'mermaidDiagram', value: 'graph TD\n  A --> B' }
 */
export const remarkMermaid = $remark('remarkMermaid', () => () => (tree: Root) => {
  visit(tree, 'code', (node: Code, index: number | undefined, parent: Parent | undefined) => {
    // Guard: must have parent and index for replacement
    if (parent === undefined || index === undefined) {
      return;
    }

    // Only transform mermaid code blocks
    if (node.lang !== 'mermaid') {
      return;
    }

    // Create the mermaidDiagram MDAST node
    const mermaidNode: MermaidDiagramMdastNode = {
      type: 'mermaidDiagram',
      value: node.value,
    };

    // Replace the code node with the mermaid node
    // Cast needed because MermaidDiagramMdastNode is a custom type not in standard MDAST
    parent.children.splice(index, 1, mermaidNode as unknown as Code);
  });
});
