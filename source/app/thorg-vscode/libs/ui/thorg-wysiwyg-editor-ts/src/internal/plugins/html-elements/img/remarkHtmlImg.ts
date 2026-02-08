/**
 * Remark plugin for parsing HTML img tags in Markdown.
 *
 * Transforms MDAST `html` nodes containing img tags into `image` MDAST nodes
 * with extended properties (width, height). This allows HTML images to converge
 * with standard markdown images at the MDAST level.
 *
 * Example:
 *   Input:  <img src="photo.jpg" width="300" alt="A photo">
 *   Output: { type: 'image', url: 'photo.jpg', alt: 'A photo', width: 300 }
 */

import { $remark } from '@milkdown/utils';
import { visit } from 'unist-util-visit';
import type { Root, Html, Parent, Image } from 'mdast';
import { parseImgTag } from '../shared/htmlParseUtils';

/**
 * Extended MDAST image node with optional dimensions.
 * These extended properties are read by the ProseMirror node schema.
 */
export interface ExtendedImageMdastNode extends Image {
  /** Width in pixels (from HTML img tag) */
  width?: number;
  /** Height in pixels (from HTML img tag) */
  height?: number;
}

/**
 * Remark plugin that transforms HTML img nodes into extended image MDAST nodes.
 *
 * Why transform to image type:
 * - Single image concept in editor (not "two types of images")
 * - Markdown ![](url) and HTML <img> are semantically the same
 * - Serialization decides output format based on presence of width/height
 */
export const remarkHtmlImg = $remark('remarkHtmlImg', () => () => (tree: Root) => {
  visit(tree, 'html', (node: Html, index: number | undefined, parent: Parent | undefined) => {
    // Guard: must have parent and index for replacement
    if (parent === undefined || index === undefined) {
      return;
    }

    // Try to parse as img tag
    const imgAttrs = parseImgTag(node.value);
    if (!imgAttrs) {
      return; // Not an img tag
    }

    // Create extended image MDAST node
    const imageNode: ExtendedImageMdastNode = {
      type: 'image',
      url: imgAttrs.src,
      alt: imgAttrs.alt ?? '',
      title: imgAttrs.title ?? null,
      // Extended properties for dimensions
      width: imgAttrs.width,
      height: imgAttrs.height,
    };

    // If the parent is root, wrap image in a paragraph (images are inline nodes)
    // HTML blocks at root level need to become block-level content
    if (parent.type === 'root') {
      const paragraphNode = {
        type: 'paragraph' as const,
        children: [imageNode],
      };
      parent.children.splice(index, 1, paragraphNode as unknown as Html);
    } else {
      // Replace html node with image node (inline context)
      parent.children.splice(index, 1, imageNode as unknown as Html);
    }
  });
});
