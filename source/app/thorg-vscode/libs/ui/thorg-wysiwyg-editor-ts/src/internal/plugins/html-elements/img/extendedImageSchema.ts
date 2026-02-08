/**
 * Extended image node schema with width/height support.
 *
 * Replaces the commonmark preset's image schema to add:
 * - Width and height attributes
 * - Conditional serialization: HTML when dimensions present, markdown otherwise
 *
 * IMPORTANT: Must be loaded AFTER commonmark preset for schema replacement to work.
 */

import { $nodeSchema } from '@milkdown/utils';
import type { ExtendedImageMdastNode } from './remarkHtmlImg';

/**
 * Attributes for the extended image ProseMirror node.
 */
export interface ExtendedImageNodeAttrs {
  /** Image source URL */
  src: string;
  /** Alt text for accessibility */
  alt: string;
  /** Title for tooltip */
  title: string;
  /** Optional width in pixels */
  width: number | null;
  /** Optional height in pixels */
  height: number | null;
}

/**
 * Extended image schema that replaces commonmark's image node.
 *
 * Key behaviors:
 * - Parses standard markdown images and HTML img tags (via remarkHtmlImg)
 * - Stores width/height in node attributes
 * - Serializes to HTML when dimensions present, markdown otherwise
 */
export const extendedImageSchema = $nodeSchema('image', () => ({
  inline: true,
  group: 'inline',
  selectable: true,
  draggable: true,
  marks: '',
  atom: true,
  defining: true,
  isolating: true,
  attrs: {
    src: { default: '' },
    alt: { default: '' },
    title: { default: '' },
    // Extended: optional dimensions
    width: { default: null },
    height: { default: null },
  },

  parseDOM: [
    {
      tag: 'img[src]',
      getAttrs: (dom): ExtendedImageNodeAttrs => {
        const element = dom as HTMLElement;
        const widthAttr = element.getAttribute('width');
        const heightAttr = element.getAttribute('height');

        return {
          src: element.getAttribute('src') ?? '',
          alt: element.getAttribute('alt') ?? '',
          title: element.getAttribute('title') ?? element.getAttribute('alt') ?? '',
          width: widthAttr ? parseInt(widthAttr, 10) : null,
          height: heightAttr ? parseInt(heightAttr, 10) : null,
        };
      },
    },
  ],

  toDOM: (node): readonly [string, Record<string, string>] => {
    const attrs = node.attrs as ExtendedImageNodeAttrs;
    const domAttrs: Record<string, string> = {
      src: attrs.src,
    };

    if (attrs.alt) domAttrs.alt = attrs.alt;
    if (attrs.title) domAttrs.title = attrs.title;
    if (attrs.width !== null) domAttrs.width = String(attrs.width);
    if (attrs.height !== null) domAttrs.height = String(attrs.height);

    return ['img', domAttrs];
  },

  parseMarkdown: {
    match: (mdastNode: unknown): mdastNode is ExtendedImageMdastNode => {
      return (
        typeof mdastNode === 'object' &&
        mdastNode !== null &&
        'type' in mdastNode &&
        (mdastNode as { type: unknown }).type === 'image'
      );
    },
    runner: (state, mdastNode, type) => {
      // Cast through unknown since TypeScript doesn't know about our extended MDAST type
      const image = mdastNode as unknown as ExtendedImageMdastNode;
      state.addNode(type, {
        src: image.url ?? '',
        alt: image.alt ?? '',
        title: image.title ?? '',
        // Extended properties from remarkHtmlImg (undefined if standard markdown image)
        width: image.width ?? null,
        height: image.height ?? null,
      });
    },
  },

  toMarkdown: {
    match: (pmNode) => pmNode.type.name === 'image',
    runner: (state, pmNode) => {
      const attrs = pmNode.attrs as ExtendedImageNodeAttrs;
      const { src, alt, title, width, height } = attrs;

      // Conditional serialization: HTML when dimensions present
      if (width !== null || height !== null) {
        // Build HTML img tag
        let html = `<img src="${escapeHtmlAttr(src)}"`;
        // Always include alt for accessibility
        html += ` alt="${escapeHtmlAttr(alt)}"`;
        if (title) {
          html += ` title="${escapeHtmlAttr(title)}"`;
        }
        if (width !== null) {
          html += ` width="${width}"`;
        }
        if (height !== null) {
          html += ` height="${height}"`;
        }
        html += ' />';

        state.addNode('html', undefined, undefined, { value: html });
      } else {
        // Standard markdown image
        state.addNode('image', undefined, undefined, {
          url: src,
          alt,
          title: title || null,
        });
      }
    },
  },
}));

/**
 * Escape special characters for use in HTML attributes.
 * Handles quotes and ampersands.
 */
function escapeHtmlAttr(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/"/g, '&quot;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
}
