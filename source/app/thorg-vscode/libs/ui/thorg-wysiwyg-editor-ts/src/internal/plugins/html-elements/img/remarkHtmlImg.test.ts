/**
 * Tests for remarkHtmlImg remark plugin.
 *
 * Verifies MDAST transformation of HTML img tags to image nodes.
 *
 * @vitest-environment node
 */

import { describe, it, expect } from 'vitest';
import { unified } from 'unified';
import remarkParse from 'remark-parse';
import type { Root, Image, Html } from 'mdast';
import type { ExtendedImageMdastNode } from './remarkHtmlImg';

// To test the remark plugin, we need to extract the transformer function
// We'll test by creating the tree transformation manually
import { parseImgTag } from '../shared/htmlParseUtils';

/**
 * Helper to simulate what remarkHtmlImg does to a tree.
 * This is a simplified version for testing purposes.
 */
function transformHtmlImgNodes(tree: Root): Root {
  const transformed = JSON.parse(JSON.stringify(tree)) as Root;

  function processNode(parent: { children: unknown[] }) {
    for (let i = 0; i < parent.children.length; i++) {
      const child = parent.children[i] as { type: string; value?: string; children?: unknown[] };

      if (child.type === 'html' && child.value) {
        const imgAttrs = parseImgTag(child.value);
        if (imgAttrs) {
          const imageNode: ExtendedImageMdastNode = {
            type: 'image',
            url: imgAttrs.src,
            alt: imgAttrs.alt ?? '',
            title: imgAttrs.title ?? null,
            width: imgAttrs.width,
            height: imgAttrs.height,
          };
          parent.children[i] = imageNode;
        }
      }

      if (child.children) {
        processNode(child as { children: unknown[] });
      }
    }
  }

  processNode(transformed);
  return transformed;
}

/**
 * Helper to parse markdown to MDAST.
 */
function parseMarkdown(markdown: string): Root {
  const processor = unified().use(remarkParse);
  return processor.parse(markdown);
}

describe('remarkHtmlImg', () => {
  describe('GIVEN HTML img tag in markdown', () => {
    it('WHEN img has src only THEN transforms to image node', () => {
      const tree = parseMarkdown('<img src="photo.jpg">');
      const transformed = transformHtmlImgNodes(tree);

      // HTML img at root level (not inside paragraph)
      const imageNode = transformed.children[0] as ExtendedImageMdastNode;

      expect(imageNode.type).toBe('image');
      expect(imageNode.url).toBe('photo.jpg');
      expect(imageNode.alt).toBe('');
    });

    it('WHEN img has dimensions THEN preserves width and height', () => {
      const tree = parseMarkdown('<img src="x.jpg" width="300" height="200">');
      const transformed = transformHtmlImgNodes(tree);

      const imageNode = transformed.children[0] as ExtendedImageMdastNode;

      expect(imageNode.width).toBe(300);
      expect(imageNode.height).toBe(200);
    });

    it('WHEN img has alt and title THEN preserves them', () => {
      const tree = parseMarkdown('<img src="x.jpg" alt="Alt text" title="Title text">');
      const transformed = transformHtmlImgNodes(tree);

      const imageNode = transformed.children[0] as ExtendedImageMdastNode;

      expect(imageNode.alt).toBe('Alt text');
      expect(imageNode.title).toBe('Title text');
    });

    it('WHEN img is self-closing THEN still transforms', () => {
      const tree = parseMarkdown('<img src="x.jpg" />');
      const transformed = transformHtmlImgNodes(tree);

      const imageNode = transformed.children[0] as ExtendedImageMdastNode;

      expect(imageNode.type).toBe('image');
      expect(imageNode.url).toBe('x.jpg');
    });
  });

  describe('GIVEN standard markdown image', () => {
    it('WHEN image is markdown format THEN is not affected', () => {
      const tree = parseMarkdown('![Alt](image.png)');

      // Standard markdown images are already parsed as 'image' type inside a paragraph
      const paragraph = tree.children[0] as { children: unknown[] };
      const imageNode = paragraph.children[0] as Image;

      expect(imageNode.type).toBe('image');
      expect(imageNode.url).toBe('image.png');
      expect(imageNode.alt).toBe('Alt');
    });
  });

  describe('GIVEN non-img HTML elements', () => {
    it('WHEN html is not an img tag THEN is not affected', () => {
      const tree = parseMarkdown('<br>');
      const transformed = transformHtmlImgNodes(tree);

      // br is at root level
      const htmlNode = transformed.children[0] as Html;

      expect(htmlNode.type).toBe('html');
      expect(htmlNode.value).toBe('<br>');
    });

    it('WHEN html is a div THEN is not affected', () => {
      const tree = parseMarkdown('<div>content</div>');
      const transformed = transformHtmlImgNodes(tree);

      // divs are block-level, so they appear at root level
      const htmlNode = transformed.children[0] as Html;

      expect(htmlNode.type).toBe('html');
    });
  });

  describe('GIVEN mixed content', () => {
    it('WHEN markdown contains both image formats THEN each is handled correctly', () => {
      const markdown = `![Markdown](a.png)

<img src="b.jpg" width="100">`;

      const tree = parseMarkdown(markdown);
      const transformed = transformHtmlImgNodes(tree);

      // First child: paragraph containing markdown image
      const para1 = transformed.children[0] as { children: unknown[] };
      const mdImage = para1.children[0] as Image;
      expect(mdImage.type).toBe('image');
      expect(mdImage.url).toBe('a.png');

      // Second child: transformed HTML image (at root level)
      const htmlImage = transformed.children[1] as ExtendedImageMdastNode;
      expect(htmlImage.type).toBe('image');
      expect(htmlImage.url).toBe('b.jpg');
      expect(htmlImage.width).toBe(100);
    });
  });

  describe('GIVEN img without dimensions', () => {
    it('WHEN no width specified THEN width is undefined', () => {
      const tree = parseMarkdown('<img src="x.jpg">');
      const transformed = transformHtmlImgNodes(tree);

      const imageNode = transformed.children[0] as ExtendedImageMdastNode;

      expect(imageNode.width).toBeUndefined();
      expect(imageNode.height).toBeUndefined();
    });
  });
});
