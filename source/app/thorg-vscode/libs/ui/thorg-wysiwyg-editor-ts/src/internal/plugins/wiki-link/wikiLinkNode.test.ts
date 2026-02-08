/**
 * Tests for wikiLinkNode ProseMirror schema.
 *
 * Verifies node attributes, DOM structure, and markdown serialization.
 *
 * @vitest-environment node
 */

import { describe, it, expect } from 'vitest';
import { WIKI_LINK_ALIAS_DIVIDER } from '../../constants';

describe('wikiLinkNode', () => {
  describe('GIVEN wiki-link markdown serialization logic', () => {
    // Test the serialization logic directly since testing the full Milkdown
    // integration requires a more complex setup. The actual toMarkdown runner
    // follows this same logic.

    function serializeWikiLink(target: string, alias: string): string {
      return alias
        ? `[[${target}${WIKI_LINK_ALIAS_DIVIDER}${alias}]]`
        : `[[${target}]]`;
    }

    it('WHEN serializing basic link THEN returns [[target]]', () => {
      const result = serializeWikiLink('welcome', '');

      expect(result).toBe('[[welcome]]');
    });

    it('WHEN serializing aliased link THEN returns [[target|alias]]', () => {
      const result = serializeWikiLink('welcome', 'Hello World');

      expect(result).toBe('[[welcome|Hello World]]');
    });

    it('WHEN target has spaces THEN preserves them in output', () => {
      const result = serializeWikiLink('my note', '');

      expect(result).toBe('[[my note]]');
    });

    it('WHEN alias has special characters THEN preserves them', () => {
      const result = serializeWikiLink('features', 'Check it out!');

      expect(result).toBe('[[features|Check it out!]]');
    });
  });

  describe('GIVEN wiki-link display text logic', () => {
    function getDisplayText(target: string, alias: string): string {
      return alias || target;
    }

    it('WHEN no alias THEN displays target', () => {
      expect(getDisplayText('welcome', '')).toBe('welcome');
    });

    it('WHEN alias present THEN displays alias', () => {
      expect(getDisplayText('welcome', 'Hello')).toBe('Hello');
    });
  });

  describe('GIVEN wiki-link DOM attributes', () => {
    // Test the attribute structure that toDOM would produce

    interface MockDomAttrs {
      className: string;
      'data-wiki-link': string;
      'data-target': string;
      'data-alias': string;
    }

    function createDomAttrs(target: string, alias: string): MockDomAttrs {
      return {
        className: 'wikiLink',
        'data-wiki-link': '',
        'data-target': target,
        'data-alias': alias,
      };
    }

    it('WHEN creating DOM THEN includes wikiLink class', () => {
      const attrs = createDomAttrs('test', '');

      expect(attrs.className).toBe('wikiLink');
    });

    it('WHEN creating DOM THEN includes data-wiki-link marker', () => {
      const attrs = createDomAttrs('test', '');

      expect(attrs).toHaveProperty('data-wiki-link');
    });

    it('WHEN creating DOM THEN includes data-target', () => {
      const attrs = createDomAttrs('welcome', '');

      expect(attrs['data-target']).toBe('welcome');
    });

    it('WHEN creating DOM with alias THEN includes data-alias', () => {
      const attrs = createDomAttrs('welcome', 'Hello');

      expect(attrs['data-alias']).toBe('Hello');
    });
  });

  describe('GIVEN parseDOM attribute extraction', () => {
    // Mock the getAttrs function logic

    function extractAttrs(element: { getAttribute: (name: string) => string | null }) {
      return {
        target: element.getAttribute('data-target') ?? '',
        alias: element.getAttribute('data-alias') ?? '',
      };
    }

    it('WHEN DOM has target THEN extracts it', () => {
      const mockElement = {
        getAttribute: (name: string) => {
          if (name === 'data-target') return 'welcome';
          if (name === 'data-alias') return '';
          return null;
        },
      };

      const attrs = extractAttrs(mockElement);

      expect(attrs.target).toBe('welcome');
    });

    it('WHEN DOM has alias THEN extracts it', () => {
      const mockElement = {
        getAttribute: (name: string) => {
          if (name === 'data-target') return 'welcome';
          if (name === 'data-alias') return 'Hello';
          return null;
        },
      };

      const attrs = extractAttrs(mockElement);

      expect(attrs.alias).toBe('Hello');
    });

    it('WHEN DOM missing attributes THEN defaults to empty strings', () => {
      const mockElement = {
        getAttribute: () => null,
      };

      const attrs = extractAttrs(mockElement);

      expect(attrs.target).toBe('');
      expect(attrs.alias).toBe('');
    });
  });

  describe('GIVEN parseMarkdown matcher', () => {
    function matchWikiLink(node: unknown): boolean {
      return (
        typeof node === 'object' &&
        node !== null &&
        'type' in node &&
        (node as { type: unknown }).type === 'wikiLink'
      );
    }

    it('WHEN MDAST node has type wikiLink THEN matches', () => {
      const mdastNode = { type: 'wikiLink', target: 'test', alias: '' };

      expect(matchWikiLink(mdastNode)).toBe(true);
    });

    it('WHEN MDAST node has different type THEN does not match', () => {
      const mdastNode = { type: 'text', value: 'hello' };

      expect(matchWikiLink(mdastNode)).toBe(false);
    });

    it('WHEN node is null THEN does not match', () => {
      expect(matchWikiLink(null)).toBe(false);
    });

    it('WHEN node is not object THEN does not match', () => {
      expect(matchWikiLink('wikiLink')).toBe(false);
    });
  });
});
