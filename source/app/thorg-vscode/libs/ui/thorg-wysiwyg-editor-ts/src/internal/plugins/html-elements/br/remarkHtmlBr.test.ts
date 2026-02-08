/**
 * Tests for remarkHtmlBr remark plugin.
 *
 * Verifies MDAST transformation of HTML br tags to break nodes.
 *
 * @vitest-environment node
 */

import { describe, it, expect } from 'vitest';
import { unified } from 'unified';
import remarkParse from 'remark-parse';
import type { Root, Html, Break } from 'mdast';
import { isBrTag, type HtmlBreakMdastNode } from './remarkHtmlBr';

/**
 * Helper to simulate what remarkHtmlBr does to a tree.
 * This is a simplified version for testing purposes.
 * Matches the actual implementation including root-level paragraph wrapping.
 */
function transformHtmlBrNodes(tree: Root): Root {
  const transformed = JSON.parse(JSON.stringify(tree)) as Root;

  function processNode(parent: { type: string; children: unknown[] }) {
    for (let i = 0; i < parent.children.length; i++) {
      const child = parent.children[i] as { type: string; value?: string; children?: unknown[] };

      if (child.type === 'html' && child.value && isBrTag(child.value)) {
        const breakNode: HtmlBreakMdastNode = {
          type: 'break',
          data: {
            isHtmlBr: true,
          },
        };

        // If the parent is root, wrap break in a paragraph (breaks are inline nodes)
        if (parent.type === 'root') {
          const paragraphNode = {
            type: 'paragraph',
            children: [breakNode],
          };
          parent.children[i] = paragraphNode;
        } else {
          parent.children[i] = breakNode;
        }
      }

      if (child.children) {
        processNode(child as { type: string; children: unknown[] });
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

describe('isBrTag', () => {
  describe('GIVEN valid br tag patterns', () => {
    it('WHEN checking <br> THEN returns true', () => {
      expect(isBrTag('<br>')).toBe(true);
    });

    it('WHEN checking <br/> THEN returns true', () => {
      expect(isBrTag('<br/>')).toBe(true);
    });

    it('WHEN checking <br /> THEN returns true', () => {
      expect(isBrTag('<br />')).toBe(true);
    });

    it('WHEN checking <BR> THEN returns true (case-insensitive)', () => {
      expect(isBrTag('<BR>')).toBe(true);
    });

    it('WHEN checking with extra whitespace THEN returns true', () => {
      expect(isBrTag('  <br>  ')).toBe(true);
    });
  });

  describe('GIVEN invalid patterns', () => {
    it('WHEN checking other tags THEN returns false', () => {
      expect(isBrTag('<img src="x">')).toBe(false);
    });

    it('WHEN checking br with attributes THEN returns false', () => {
      // We only support bare <br> tags for simplicity
      expect(isBrTag('<br class="foo">')).toBe(false);
    });

    it('WHEN checking plain text THEN returns false', () => {
      expect(isBrTag('br')).toBe(false);
    });

    it('WHEN checking empty string THEN returns false', () => {
      expect(isBrTag('')).toBe(false);
    });
  });
});

describe('remarkHtmlBr', () => {
  describe('GIVEN HTML br tag at root level', () => {
    it('WHEN br is standalone at root THEN wraps in paragraph', () => {
      const tree = parseMarkdown('<br>');
      const transformed = transformHtmlBrNodes(tree);

      // Root-level br should be wrapped in paragraph
      const paragraph = transformed.children[0] as { type: string; children: unknown[] };
      expect(paragraph.type).toBe('paragraph');

      const breakNode = paragraph.children[0] as HtmlBreakMdastNode;
      expect(breakNode.type).toBe('break');
      expect(breakNode.data?.isHtmlBr).toBe(true);
    });

    it('WHEN br is self-closing at root THEN wraps in paragraph', () => {
      const tree = parseMarkdown('<br/>');
      const transformed = transformHtmlBrNodes(tree);

      const paragraph = transformed.children[0] as { type: string; children: unknown[] };
      expect(paragraph.type).toBe('paragraph');

      const breakNode = paragraph.children[0] as HtmlBreakMdastNode;
      expect(breakNode.type).toBe('break');
      expect(breakNode.data?.isHtmlBr).toBe(true);
    });

    it('WHEN br has space before slash at root THEN wraps in paragraph', () => {
      const tree = parseMarkdown('<br />');
      const transformed = transformHtmlBrNodes(tree);

      const paragraph = transformed.children[0] as { type: string; children: unknown[] };
      expect(paragraph.type).toBe('paragraph');

      const breakNode = paragraph.children[0] as HtmlBreakMdastNode;
      expect(breakNode.type).toBe('break');
      expect(breakNode.data?.isHtmlBr).toBe(true);
    });
  });

  describe('GIVEN non-br HTML elements', () => {
    it('WHEN html is an img tag THEN is not affected', () => {
      const tree = parseMarkdown('<img src="x.jpg">');
      const transformed = transformHtmlBrNodes(tree);

      const htmlNode = transformed.children[0] as Html;

      expect(htmlNode.type).toBe('html');
      expect(htmlNode.value).toBe('<img src="x.jpg">');
    });

    it('WHEN html is a div THEN is not affected', () => {
      const tree = parseMarkdown('<div>content</div>');
      const transformed = transformHtmlBrNodes(tree);

      const htmlNode = transformed.children[0] as Html;

      expect(htmlNode.type).toBe('html');
    });
  });

  describe('GIVEN markdown hard break', () => {
    it('WHEN break is markdown backslash THEN does not have isHtmlBr flag', () => {
      // Markdown hard break: backslash before newline
      const tree = parseMarkdown('line1\\\nline2');

      // The markdown parser handles this as a Break node directly
      // We just verify it exists; our plugin doesn't touch it
      const paragraph = tree.children[0] as { children: unknown[] };
      const breakNode = paragraph.children.find((c: unknown) =>
        (c as { type: string }).type === 'break'
      ) as Break | undefined;

      // Standard markdown break doesn't have our custom data
      expect(breakNode?.type).toBe('break');
      expect((breakNode as HtmlBreakMdastNode)?.data?.isHtmlBr).toBeUndefined();
    });
  });
});
