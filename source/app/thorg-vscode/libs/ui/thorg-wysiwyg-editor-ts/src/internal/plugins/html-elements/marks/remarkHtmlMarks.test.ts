/**
 * Tests for remarkHtmlMarks remark plugin.
 *
 * Tests the transformation of HTML mark tags into custom MDAST nodes.
 */

import { describe, it, expect } from 'vitest';
import { unified } from 'unified';
import remarkParse from 'remark-parse';
import type { Root, Paragraph, Text, Strong } from 'mdast';
import {
  getOpeningTagName,
  getClosingTagName,
  processMarkChildren,
  HTML_MARK_TAGS,
  type MarkMdastNode,
} from './remarkHtmlMarks';

/**
 * Helper to parse markdown and return the MDAST.
 */
function parseMarkdown(markdown: string): Root {
  return unified().use(remarkParse).parse(markdown) as Root;
}

/**
 * Helper to get the first paragraph from parsed markdown.
 */
function getFirstParagraph(markdown: string): Paragraph {
  const ast = parseMarkdown(markdown);
  return ast.children[0] as Paragraph;
}

describe('remarkHtmlMarks', () => {
  describe('getOpeningTagName', () => {
    describe('GIVEN supported opening tags', () => {
      it.each([
        ['<mark>', 'mark'],
        ['<ins>', 'ins'],
        ['<u>', 'u'],
        ['<kbd>', 'kbd'],
        ['<sub>', 'sub'],
        ['<sup>', 'sup'],
        ['<MARK>', 'mark'],
        ['<INS>', 'ins'],
        ['<Kbd>', 'kbd'],
        ['<SUB>', 'sub'],
        ['<SUP>', 'sup'],
      ])('WHEN parsing %s THEN returns %s', (html, expected) => {
        expect(getOpeningTagName(html)).toBe(expected);
      });
    });

    describe('GIVEN non-opening tags', () => {
      it.each([
        ['</mark>', 'closing tag'],
        ['<div>', 'unsupported tag'],
        ['mark', 'plain text'],
        ['<mark attr="foo">', 'tag with attributes'],
        ['<mark/>', 'self-closing'],
        ['', 'empty string'],
      ])('WHEN parsing %s (%s) THEN returns null', (html) => {
        expect(getOpeningTagName(html)).toBeNull();
      });
    });
  });

  describe('getClosingTagName', () => {
    describe('GIVEN supported closing tags', () => {
      it.each([
        ['</mark>', 'mark'],
        ['</ins>', 'ins'],
        ['</u>', 'u'],
        ['</kbd>', 'kbd'],
        ['</sub>', 'sub'],
        ['</sup>', 'sup'],
        ['</MARK>', 'mark'],
        ['</INS>', 'ins'],
        ['</SUB>', 'sub'],
        ['</SUP>', 'sup'],
      ])('WHEN parsing %s THEN returns %s', (html, expected) => {
        expect(getClosingTagName(html)).toBe(expected);
      });
    });

    describe('GIVEN non-closing tags', () => {
      it.each([
        ['<mark>', 'opening tag'],
        ['</div>', 'unsupported tag'],
        ['/mark', 'plain text'],
        ['', 'empty string'],
      ])('WHEN parsing %s (%s) THEN returns null', (html) => {
        expect(getClosingTagName(html)).toBeNull();
      });
    });
  });

  describe('HTML_MARK_TAGS mapping', () => {
    it('WHEN checking tag map THEN ins maps to insert', () => {
      expect(HTML_MARK_TAGS['ins']).toBe('insert');
    });

    it('WHEN checking tag map THEN u maps to insert (same as ins)', () => {
      expect(HTML_MARK_TAGS['u']).toBe('insert');
    });

    it('WHEN checking tag map THEN mark maps to highlight', () => {
      expect(HTML_MARK_TAGS['mark']).toBe('highlight');
    });

    it('WHEN checking tag map THEN kbd maps to kbd', () => {
      expect(HTML_MARK_TAGS['kbd']).toBe('kbd');
    });

    it('WHEN checking tag map THEN sub maps to subscript', () => {
      expect(HTML_MARK_TAGS['sub']).toBe('subscript');
    });

    it('WHEN checking tag map THEN sup maps to superscript', () => {
      expect(HTML_MARK_TAGS['sup']).toBe('superscript');
    });
  });

  describe('processMarkChildren', () => {
    describe('GIVEN simple mark element', () => {
      it('WHEN processing <mark>text</mark> THEN transforms to highlight node', () => {
        const paragraph = getFirstParagraph('<mark>highlighted</mark>');
        const result = processMarkChildren(paragraph.children);

        expect(result).toHaveLength(1);

        const markNode = result[0] as unknown as MarkMdastNode;
        expect(markNode.type).toBe('highlight');
        expect(markNode.children).toHaveLength(1);
        expect((markNode.children[0] as Text).type).toBe('text');
        expect((markNode.children[0] as Text).value).toBe('highlighted');
      });

      it('WHEN processing <ins>text</ins> THEN transforms to insert node', () => {
        const paragraph = getFirstParagraph('<ins>inserted</ins>');
        const result = processMarkChildren(paragraph.children);

        expect(result).toHaveLength(1);

        const markNode = result[0] as unknown as MarkMdastNode;
        expect(markNode.type).toBe('insert');
        expect(markNode.children).toHaveLength(1);
        expect((markNode.children[0] as Text).value).toBe('inserted');
      });

      it('WHEN processing <u>text</u> THEN transforms to insert node (same as ins)', () => {
        const paragraph = getFirstParagraph('<u>underlined</u>');
        const result = processMarkChildren(paragraph.children);

        expect(result).toHaveLength(1);

        const markNode = result[0] as unknown as MarkMdastNode;
        expect(markNode.type).toBe('insert');
      });

      it('WHEN processing <kbd>key</kbd> THEN transforms to kbd node', () => {
        const paragraph = getFirstParagraph('<kbd>Ctrl</kbd>');
        const result = processMarkChildren(paragraph.children);

        expect(result).toHaveLength(1);

        const markNode = result[0] as unknown as MarkMdastNode;
        expect(markNode.type).toBe('kbd');
        expect(markNode.children).toHaveLength(1);
        expect((markNode.children[0] as Text).value).toBe('Ctrl');
      });

      it('WHEN processing <sub>text</sub> THEN transforms to subscript node', () => {
        const paragraph = getFirstParagraph('<sub>2</sub>');
        const result = processMarkChildren(paragraph.children);

        expect(result).toHaveLength(1);

        const markNode = result[0] as unknown as MarkMdastNode;
        expect(markNode.type).toBe('subscript');
        expect(markNode.children).toHaveLength(1);
        expect((markNode.children[0] as Text).value).toBe('2');
      });

      it('WHEN processing <sup>text</sup> THEN transforms to superscript node', () => {
        const paragraph = getFirstParagraph('<sup>3</sup>');
        const result = processMarkChildren(paragraph.children);

        expect(result).toHaveLength(1);

        const markNode = result[0] as unknown as MarkMdastNode;
        expect(markNode.type).toBe('superscript');
        expect(markNode.children).toHaveLength(1);
        expect((markNode.children[0] as Text).value).toBe('3');
      });
    });

    describe('GIVEN mark with surrounding text', () => {
      it('WHEN processing "before <mark>middle</mark> after" THEN preserves structure', () => {
        const paragraph = getFirstParagraph('before <mark>middle</mark> after');
        const result = processMarkChildren(paragraph.children);

        expect(result).toHaveLength(3);

        // Before text
        expect((result[0] as Text).type).toBe('text');
        expect((result[0] as Text).value).toBe('before ');

        // Mark node
        const markNode = result[1] as unknown as MarkMdastNode;
        expect(markNode.type).toBe('highlight');
        expect(markNode.children).toHaveLength(1);
        expect((markNode.children[0] as Text).value).toBe('middle');

        // After text
        expect((result[2] as Text).type).toBe('text');
        expect((result[2] as Text).value).toBe(' after');
      });
    });

    describe('GIVEN nested markdown content within mark', () => {
      it('WHEN processing <mark>hello **bold** world</mark> THEN preserves markdown formatting', () => {
        const paragraph = getFirstParagraph('<mark>hello **bold** world</mark>');
        const result = processMarkChildren(paragraph.children);

        expect(result).toHaveLength(1);

        const markNode = result[0] as unknown as MarkMdastNode;
        expect(markNode.type).toBe('highlight');
        expect(markNode.children).toHaveLength(3);

        // First text
        expect((markNode.children[0] as Text).type).toBe('text');
        expect((markNode.children[0] as Text).value).toBe('hello ');

        // Strong node
        expect(markNode.children[1].type).toBe('strong');
        const strong = markNode.children[1] as Strong;
        expect((strong.children[0] as Text).value).toBe('bold');

        // Last text
        expect((markNode.children[2] as Text).type).toBe('text');
        expect((markNode.children[2] as Text).value).toBe(' world');
      });
    });

    describe('GIVEN nested marks', () => {
      it('WHEN processing <mark><ins>both</ins></mark> THEN creates nested mark nodes', () => {
        const paragraph = getFirstParagraph('<mark><ins>both styles</ins></mark>');
        const result = processMarkChildren(paragraph.children);

        expect(result).toHaveLength(1);

        const outerMark = result[0] as unknown as MarkMdastNode;
        expect(outerMark.type).toBe('highlight');
        expect(outerMark.children).toHaveLength(1);

        const innerMark = outerMark.children[0] as unknown as MarkMdastNode;
        expect(innerMark.type).toBe('insert');
        expect(innerMark.children).toHaveLength(1);
        expect((innerMark.children[0] as Text).value).toBe('both styles');
      });
    });

    describe('GIVEN multiple separate marks', () => {
      it('WHEN processing "<kbd>Ctrl</kbd>+<kbd>C</kbd>" THEN creates two kbd nodes', () => {
        const paragraph = getFirstParagraph('Press <kbd>Ctrl</kbd>+<kbd>C</kbd> to copy');
        const result = processMarkChildren(paragraph.children);

        expect(result).toHaveLength(5);

        // "Press "
        expect((result[0] as Text).value).toBe('Press ');

        // First kbd
        const kbd1 = result[1] as unknown as MarkMdastNode;
        expect(kbd1.type).toBe('kbd');
        expect((kbd1.children[0] as Text).value).toBe('Ctrl');

        // "+"
        expect((result[2] as Text).value).toBe('+');

        // Second kbd
        const kbd2 = result[3] as unknown as MarkMdastNode;
        expect(kbd2.type).toBe('kbd');
        expect((kbd2.children[0] as Text).value).toBe('C');

        // " to copy"
        expect((result[4] as Text).value).toBe(' to copy');
      });
    });

    describe('GIVEN no mark tags', () => {
      it('WHEN processing plain text THEN returns unchanged', () => {
        const paragraph = getFirstParagraph('just plain text');
        const result = processMarkChildren(paragraph.children);

        expect(result).toHaveLength(1);
        expect((result[0] as Text).type).toBe('text');
        expect((result[0] as Text).value).toBe('just plain text');
      });
    });

    describe('GIVEN unclosed mark tag', () => {
      it('WHEN processing "<mark>unclosed" THEN includes content as-is', () => {
        const paragraph = getFirstParagraph('<mark>unclosed text');
        const result = processMarkChildren(paragraph.children);

        // Unclosed tags - content should be preserved but not transformed
        // The exact behavior depends on implementation - just verify it doesn't crash
        expect(result.length).toBeGreaterThan(0);
      });
    });

    describe('GIVEN subscript/superscript with surrounding text', () => {
      it('WHEN processing "H<sub>2</sub>O" THEN preserves structure', () => {
        const paragraph = getFirstParagraph('H<sub>2</sub>O');
        const result = processMarkChildren(paragraph.children);

        expect(result).toHaveLength(3);

        // "H"
        expect((result[0] as Text).type).toBe('text');
        expect((result[0] as Text).value).toBe('H');

        // Subscript node
        const subNode = result[1] as unknown as MarkMdastNode;
        expect(subNode.type).toBe('subscript');
        expect(subNode.children).toHaveLength(1);
        expect((subNode.children[0] as Text).value).toBe('2');

        // "O"
        expect((result[2] as Text).type).toBe('text');
        expect((result[2] as Text).value).toBe('O');
      });

      it('WHEN processing "10<sup>3</sup>" THEN creates superscript', () => {
        const paragraph = getFirstParagraph('10<sup>3</sup>');
        const result = processMarkChildren(paragraph.children);

        expect(result).toHaveLength(2);

        // "10"
        expect((result[0] as Text).type).toBe('text');
        expect((result[0] as Text).value).toBe('10');

        // Superscript node
        const supNode = result[1] as unknown as MarkMdastNode;
        expect(supNode.type).toBe('superscript');
        expect(supNode.children).toHaveLength(1);
        expect((supNode.children[0] as Text).value).toBe('3');
      });
    });
  });
});
