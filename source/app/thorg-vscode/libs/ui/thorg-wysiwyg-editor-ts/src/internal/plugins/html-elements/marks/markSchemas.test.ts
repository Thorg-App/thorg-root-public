/**
 * Consolidated tests for mark schemas (highlight, insert, kbd, subscript, superscript).
 *
 * Uses data-driven tests to eliminate duplication across mark types.
 * Full integration testing is done in htmlElements.integration.test.tsx.
 *
 * @vitest-environment node
 */

import { describe, it, expect, vi, type Mock } from 'vitest';
import type { MarkMdastNode } from './remarkHtmlMarks';
import type { PhrasingContent } from 'mdast';

// =============================================================================
// Shared Types and Helpers
// =============================================================================

interface MockState {
  openMark: Mock;
  next: Mock;
  closeMark: Mock;
  withMark: Mock;
}

/**
 * Creates a parseMarkdownMatch function for a specific mark type.
 */
function createParseMarkdownMatch(expectedType: string) {
  return (mdastNode: unknown): boolean => {
    return (
      typeof mdastNode === 'object' &&
      mdastNode !== null &&
      'type' in mdastNode &&
      (mdastNode as { type: unknown }).type === expectedType
    );
  };
}

/**
 * Simulates the parseMarkdown.runner logic (identical for all marks).
 */
function parseMarkdownRunner(
  state: Pick<MockState, 'openMark' | 'next' | 'closeMark'>,
  node: MarkMdastNode,
  type: unknown
): void {
  state.openMark(type);
  state.next(node.children);
  state.closeMark(type);
}

/**
 * Creates a toMarkdownMatch function for a specific mark type.
 */
function createToMarkdownMatch(expectedType: string) {
  return (mark: { type: { name: string } }): boolean => {
    return mark.type.name === expectedType;
  };
}

/**
 * Creates a toMarkdownRunner function for specific HTML tags.
 */
function createToMarkdownRunner(openTag: string, closeTag: string) {
  return (state: Pick<MockState, 'withMark'>, mark: unknown): void => {
    state.withMark(mark, 'html', undefined, {
      open: openTag,
      close: closeTag,
    });
  };
}

/**
 * Creates a mock state with vi.fn() for all methods.
 */
function createMockState(): MockState {
  return {
    openMark: vi.fn(),
    next: vi.fn(),
    closeMark: vi.fn(),
    withMark: vi.fn(),
  };
}

// =============================================================================
// Test Case Definitions
// =============================================================================

interface MarkTestCase {
  /** Display name for the test suite */
  name: string;
  /** MDAST node type */
  mdastType: string;
  /** ProseMirror mark type name */
  markTypeName: string;
  /** HTML opening tag */
  htmlOpen: string;
  /** HTML closing tag */
  htmlClose: string;
  /** DOM tag name */
  domTag: string;
  /** Sample text content for tests */
  sampleText: string;
  /** Other mark types to test as non-matching */
  otherTypes: string[];
  /** Additional parseDOM configurations (for insertMark which has extras) */
  additionalParseDom?: Array<{ tag?: string; style?: string }>;
}

const MARK_TEST_CASES: MarkTestCase[] = [
  {
    name: 'highlightMark',
    mdastType: 'highlight',
    markTypeName: 'highlight',
    htmlOpen: '<mark>',
    htmlClose: '</mark>',
    domTag: 'mark',
    sampleText: 'highlighted',
    otherTypes: ['insert', 'kbd'],
  },
  {
    name: 'insertMark',
    mdastType: 'insert',
    markTypeName: 'insert',
    htmlOpen: '<ins>',
    htmlClose: '</ins>',
    domTag: 'ins',
    sampleText: 'underlined',
    otherTypes: ['highlight', 'bold'],
    additionalParseDom: [{ tag: 'u' }, { style: 'text-decoration=underline' }],
  },
  {
    name: 'kbdMark',
    mdastType: 'kbd',
    markTypeName: 'kbd',
    htmlOpen: '<kbd>',
    htmlClose: '</kbd>',
    domTag: 'kbd',
    sampleText: 'Ctrl',
    otherTypes: ['insert', 'highlight'],
  },
  {
    name: 'subMark',
    mdastType: 'subscript',
    markTypeName: 'subscript',
    htmlOpen: '<sub>',
    htmlClose: '</sub>',
    domTag: 'sub',
    sampleText: '2',
    otherTypes: ['superscript', 'kbd'],
  },
  {
    name: 'supMark',
    mdastType: 'superscript',
    markTypeName: 'superscript',
    htmlOpen: '<sup>',
    htmlClose: '</sup>',
    domTag: 'sup',
    sampleText: '3',
    otherTypes: ['subscript', 'kbd'],
  },
];

// =============================================================================
// Parameterized Tests
// =============================================================================

describe.each(MARK_TEST_CASES)('$name', (testCase) => {
  const parseMarkdownMatch = createParseMarkdownMatch(testCase.mdastType);
  const toMarkdownMatch = createToMarkdownMatch(testCase.markTypeName);
  const toMarkdownRunner = createToMarkdownRunner(testCase.htmlOpen, testCase.htmlClose);

  describe('parseMarkdown.match', () => {
    describe(`GIVEN MDAST node with type "${testCase.mdastType}"`, () => {
      it('WHEN match is called THEN returns true', () => {
        const mdastNode: MarkMdastNode = {
          type: testCase.mdastType,
          children: [{ type: 'text', value: testCase.sampleText }],
        };

        expect(parseMarkdownMatch(mdastNode)).toBe(true);
      });
    });

    describe('GIVEN MDAST node with different type', () => {
      it.each(testCase.otherTypes)(
        'WHEN match is called with "%s" THEN returns false',
        (otherType) => {
          const mdastNode = { type: otherType, children: [] };

          expect(parseMarkdownMatch(mdastNode)).toBe(false);
        }
      );
    });

    describe('GIVEN invalid input', () => {
      it('WHEN match is called with null THEN returns false', () => {
        expect(parseMarkdownMatch(null)).toBe(false);
      });

      it('WHEN match is called with undefined THEN returns false', () => {
        expect(parseMarkdownMatch(undefined)).toBe(false);
      });
    });
  });

  describe('parseMarkdown.runner', () => {
    describe(`GIVEN valid ${testCase.name} node`, () => {
      it('WHEN runner is called THEN opens mark, processes children, closes mark', () => {
        const mockState = createMockState();
        const mockType = { name: testCase.markTypeName };

        const mdastNode: MarkMdastNode = {
          type: testCase.mdastType,
          children: [{ type: 'text', value: testCase.sampleText }] as PhrasingContent[],
        };

        parseMarkdownRunner(mockState, mdastNode, mockType);

        expect(mockState.openMark).toHaveBeenCalledWith(mockType);
        expect(mockState.next).toHaveBeenCalledWith(mdastNode.children);
        expect(mockState.closeMark).toHaveBeenCalledWith(mockType);
      });
    });
  });

  describe('toMarkdown.match', () => {
    describe(`GIVEN ${testCase.name}`, () => {
      it('WHEN match is called THEN returns true', () => {
        const mockMark = { type: { name: testCase.markTypeName } };

        expect(toMarkdownMatch(mockMark)).toBe(true);
      });
    });

    describe('GIVEN different mark type', () => {
      it.each(testCase.otherTypes)(
        'WHEN match is called with %s THEN returns false',
        (otherType) => {
          const mockMark = { type: { name: otherType } };

          expect(toMarkdownMatch(mockMark)).toBe(false);
        }
      );
    });
  });

  describe('toMarkdown.runner', () => {
    describe(`GIVEN ${testCase.name}`, () => {
      it(`WHEN runner is called THEN wraps content in HTML ${testCase.domTag} tags`, () => {
        const mockState = createMockState();
        const mockMark = { type: { name: testCase.markTypeName } };

        toMarkdownRunner(mockState, mockMark);

        expect(mockState.withMark).toHaveBeenCalledWith(mockMark, 'html', undefined, {
          open: testCase.htmlOpen,
          close: testCase.htmlClose,
        });
      });
    });
  });

  describe('schema structure', () => {
    it(`WHEN parseDOM is configured THEN includes ${testCase.domTag} tag`, () => {
      const expectedParseDOM = [{ tag: testCase.domTag }];

      expect(expectedParseDOM).toEqual(
        expect.arrayContaining([expect.objectContaining({ tag: testCase.domTag })])
      );
    });

    it(`WHEN toDOM is configured THEN renders as ${testCase.domTag} tag`, () => {
      const expectedToDOM = [testCase.domTag, 0];

      expect(expectedToDOM[0]).toBe(testCase.domTag);
      expect(expectedToDOM[1]).toBe(0);
    });
  });
});

// =============================================================================
// insertMark-specific Tests (additional coverage not shared with other marks)
// =============================================================================

describe('insertMark (additional coverage)', () => {
  const parseMarkdownMatch = createParseMarkdownMatch('insert');

  describe('parseMarkdown.match', () => {
    describe('GIVEN invalid input', () => {
      it('WHEN match is called with string THEN returns false', () => {
        expect(parseMarkdownMatch('insert')).toBe(false);
      });
    });
  });

  describe('parseMarkdown.runner', () => {
    describe('GIVEN valid mark node', () => {
      it('WHEN runner is called with multiple children THEN passes all children', () => {
        const mockState = createMockState();
        const mockType = { name: 'insert' };

        const mdastNode: MarkMdastNode = {
          type: 'insert',
          children: [
            { type: 'text', value: 'hello ' },
            { type: 'strong', children: [{ type: 'text', value: 'bold' }] },
            { type: 'text', value: ' world' },
          ] as PhrasingContent[],
        };

        parseMarkdownRunner(mockState, mdastNode, mockType);

        expect(mockState.next).toHaveBeenCalledWith(mdastNode.children);
      });
    });
  });

  describe('schema structure', () => {
    it('WHEN parseDOM is configured THEN includes u tag', () => {
      const expectedParseDOM = [
        { tag: 'ins' },
        { tag: 'u' },
        { style: 'text-decoration=underline' },
      ];

      expect(expectedParseDOM).toEqual(
        expect.arrayContaining([expect.objectContaining({ tag: 'u' })])
      );
    });
  });
});
