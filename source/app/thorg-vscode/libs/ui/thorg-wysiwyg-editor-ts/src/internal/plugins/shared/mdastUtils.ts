/**
 * Shared MDAST utility functions for remark plugins.
 *
 * These utilities are used by both wiki-link and transclusion remark plugins
 * for consistent MDAST node handling.
 */

import type { Text } from 'mdast';

/**
 * Type guard for Text nodes in MDAST.
 *
 * Used to safely check if an MDAST node is a Text node before
 * accessing text-specific properties.
 *
 * @param node - The node to check
 * @returns True if the node is a Text node
 */
export function isTextNode(node: unknown): node is Text {
  return (
    typeof node === 'object' &&
    node !== null &&
    'type' in node &&
    (node as { type: unknown }).type === 'text'
  );
}
