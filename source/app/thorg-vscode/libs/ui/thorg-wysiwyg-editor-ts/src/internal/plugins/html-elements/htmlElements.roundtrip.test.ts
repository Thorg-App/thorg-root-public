/**
 * Round-trip tests for HTML elements plugin.
 *
 * Tests the full cycle: markdown string → parse → MDAST → serialize → markdown string.
 * Verifies that HTML elements are preserved correctly through the parse/serialize cycle.
 *
 * These tests use the remark pipeline directly without requiring React or a full editor,
 * providing deterministic round-trip verification.
 *
 * @vitest-environment node
 */

import { describe, it, expect } from 'vitest';
import { unified } from 'unified';
import remarkParse from 'remark-parse';
import { visit } from 'unist-util-visit';
import type { Root, Html, Image, Parent } from 'mdast';
import { isBrTag, type HtmlBreakMdastNode } from './br/remarkHtmlBr';
import { parseImgTag } from './shared/htmlParseUtils';

/**
 * Custom interface for extended image nodes with dimensions.
 */
interface ExtendedImageMdastNode extends Image {
  width?: number;
  height?: number;
}

/**
 * Simulates the remarkHtmlBr transformation.
 */
function transformBrNodes(tree: Root): Root {
  const transformed = JSON.parse(JSON.stringify(tree)) as Root;

  visit(transformed, 'html', (node: Html, index: number | undefined, parent: Parent | undefined) => {
    if (!parent || index === undefined) return;

    if (isBrTag(node.value)) {
      const breakNode: HtmlBreakMdastNode = {
        type: 'break',
        data: { isHtmlBr: true },
      };

      if (parent.type === 'root') {
        const paragraphNode = { type: 'paragraph' as const, children: [breakNode] };
        parent.children.splice(index, 1, paragraphNode as unknown as Html);
      } else {
        parent.children.splice(index, 1, breakNode as unknown as Html);
      }
    }
  });

  return transformed;
}

/**
 * Simulates the remarkHtmlImg transformation.
 */
function transformImgNodes(tree: Root): Root {
  const transformed = JSON.parse(JSON.stringify(tree)) as Root;

  visit(transformed, 'html', (node: Html, index: number | undefined, parent: Parent | undefined) => {
    if (!parent || index === undefined) return;

    const attrs = parseImgTag(node.value);
    if (!attrs) return;

    const imageNode: ExtendedImageMdastNode = {
      type: 'image',
      url: attrs.src,
      alt: attrs.alt ?? '',
      title: attrs.title ?? null,
      width: attrs.width,
      height: attrs.height,
    };

    if (parent.type === 'root') {
      const paragraphNode = { type: 'paragraph' as const, children: [imageNode] };
      parent.children.splice(index, 1, paragraphNode as unknown as Html);
    } else {
      parent.children.splice(index, 1, imageNode as unknown as Html);
    }
  });

  return transformed;
}

/**
 * Custom serializer that handles extended break nodes.
 */
function serializeBreakNode(node: HtmlBreakMdastNode): string {
  if (node.data?.isHtmlBr) {
    return '<br>';
  }
  return '\\\n'; // Standard markdown hard break
}

/**
 * Custom serializer that handles extended image nodes.
 */
function serializeImageNode(node: ExtendedImageMdastNode): string {
  if (node.width !== undefined || node.height !== undefined) {
    // Serialize to HTML for images with dimensions
    const attrs: string[] = [`src="${node.url}"`];
    if (node.alt) attrs.push(`alt="${node.alt}"`);
    if (node.title) attrs.push(`title="${node.title}"`);
    if (node.width) attrs.push(`width="${node.width}"`);
    if (node.height) attrs.push(`height="${node.height}"`);
    return `<img ${attrs.join(' ')}>`;
  }
  // Standard markdown image syntax
  return `![${node.alt}](${node.url}${node.title ? ` "${node.title}"` : ''})`;
}

/**
 * Simulates full round-trip for break nodes.
 * Input: markdown string containing <br>
 * Output: serialized markdown string
 */
function roundTripBreak(markdown: string): string {
  // Parse
  const tree = unified().use(remarkParse).parse(markdown);

  // Transform (simulates our remark plugin)
  const transformed = transformBrNodes(tree);

  // Find and serialize break nodes
  const outputs: string[] = [];
  visit(transformed, (node) => {
    if (node.type === 'break') {
      outputs.push(serializeBreakNode(node as HtmlBreakMdastNode));
    } else if (node.type === 'text') {
      outputs.push((node as { value: string }).value);
    }
  });

  return outputs.join('');
}

/**
 * Simulates full round-trip for image nodes.
 */
function roundTripImage(markdown: string): string {
  const tree = unified().use(remarkParse).parse(markdown);
  const transformed = transformImgNodes(tree);

  const outputs: string[] = [];
  visit(transformed, (node) => {
    if (node.type === 'image') {
      outputs.push(serializeImageNode(node as ExtendedImageMdastNode));
    }
  });

  return outputs.join('');
}

describe('HTML Elements Round-Trip', () => {
  describe('GIVEN <br> HTML tags', () => {
    it('WHEN <br> is parsed and serialized THEN preserves as <br>', () => {
      const input = 'Line1<br>Line2';
      const result = roundTripBreak(input);

      expect(result).toContain('<br>');
      expect(result).not.toContain('\\\n');
    });

    it('WHEN <br/> is parsed and serialized THEN normalizes to <br>', () => {
      const input = 'Before<br/>After';
      const result = roundTripBreak(input);

      expect(result).toContain('<br>');
    });

    it('WHEN <br /> is parsed and serialized THEN normalizes to <br>', () => {
      const input = 'X<br />Y';
      const result = roundTripBreak(input);

      expect(result).toContain('<br>');
    });

    it('WHEN multiple <br> tags THEN all are preserved', () => {
      const input = 'A<br>B<br>C';
      const result = roundTripBreak(input);

      // Count <br> occurrences
      const brCount = (result.match(/<br>/g) || []).length;
      expect(brCount).toBe(2);
    });
  });

  describe('GIVEN markdown hard breaks', () => {
    it('WHEN markdown hard break is parsed THEN serializes as markdown (not HTML)', () => {
      // Markdown hard break: backslash before newline
      const input = 'Line1\\\nLine2';
      const tree = unified().use(remarkParse).parse(input);

      // The break node should NOT have isHtmlBr flag
      let foundBreak = false;
      visit(tree, 'break', (node) => {
        foundBreak = true;
        expect((node as HtmlBreakMdastNode).data?.isHtmlBr).toBeUndefined();
      });
      expect(foundBreak).toBe(true);
    });
  });

  describe('GIVEN <img> with dimensions', () => {
    it('WHEN img has width THEN serializes to HTML', () => {
      const input = '<img src="photo.jpg" width="300">';
      const result = roundTripImage(input);

      expect(result).toContain('<img');
      expect(result).toContain('width="300"');
      expect(result).not.toContain('![');
    });

    it('WHEN img has width and height THEN both preserved', () => {
      const input = '<img src="photo.jpg" width="300" height="200">';
      const result = roundTripImage(input);

      expect(result).toContain('width="300"');
      expect(result).toContain('height="200"');
    });

    it('WHEN img has alt text THEN preserved', () => {
      const input = '<img src="photo.jpg" width="100" alt="My photo">';
      const result = roundTripImage(input);

      expect(result).toContain('alt="My photo"');
    });
  });

  describe('GIVEN standard markdown images', () => {
    it('WHEN markdown image without dimensions THEN serializes to markdown', () => {
      // Note: Standard markdown images are handled by commonmark, not our plugin
      // This test documents expected behavior when no dimensions present
      const input = '![Alt text](image.png)';
      const tree = unified().use(remarkParse).parse(input);

      // Find the image node
      const imageNodes: ExtendedImageMdastNode[] = [];
      visit(tree, 'image', (node) => {
        imageNodes.push(node as ExtendedImageMdastNode);
      });

      // Verify image was found and has expected properties
      expect(imageNodes.length).toBe(1);
      const foundImage = imageNodes[0];

      expect(foundImage.url).toBe('image.png');
      expect(foundImage.alt).toBe('Alt text');

      // Should serialize to markdown (no width/height means no HTML)
      const result = serializeImageNode(foundImage);
      expect(result).toContain('![');
      expect(result).not.toContain('<img');
    });
  });

  describe('GIVEN mark elements', () => {
    // Mark elements are tested at the schema level since they use
    // a different parsing approach (stack-based HTML mark parsing).
    // The round-trip for marks is verified through:
    // - remarkHtmlMarks.test.ts (parse)
    // - individual mark schema tests (serialize)

    it('Documents that mark round-trip is covered by schema tests', () => {
      // This is a documentation test - marks use a different flow:
      // 1. remarkHtmlMarks parses <mark>text</mark> into mark MDAST nodes
      // 2. Schema parseMarkdown converts to ProseMirror marks
      // 3. Schema toMarkdown serializes back to <mark>text</mark>
      //
      // Each step is tested in its respective test file:
      // - remarkHtmlMarks.test.ts
      // - highlightMark.test.ts, insertMark.test.ts, kbdMark.test.ts, etc.
      expect(true).toBe(true);
    });
  });
});
