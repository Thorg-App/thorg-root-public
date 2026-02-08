/**
 * Tests for wikiLinkInputRule.
 *
 * Verifies input rule regex matching and attribute extraction.
 *
 * @vitest-environment node
 */

import { describe, it, expect } from 'vitest';
import { WIKI_LINK_PATTERN_CORE } from '../../constants';

describe('wikiLinkInputRule', () => {
  // The input rule uses this pattern with $ anchor
  const inputRulePattern = new RegExp(WIKI_LINK_PATTERN_CORE.source + '$');

  describe('GIVEN wiki-link input rule pattern', () => {
    it('WHEN matching [[target]] THEN captures target', () => {
      const match = 'hello [[test]]'.match(inputRulePattern);

      expect(match).not.toBeNull();
      expect(match![1]).toBe('test');
      expect(match![2]).toBeUndefined();
    });

    it('WHEN matching [[target|alias]] THEN captures both', () => {
      const match = 'hello [[welcome|Hello World]]'.match(inputRulePattern);

      expect(match).not.toBeNull();
      expect(match![1]).toBe('welcome');
      expect(match![2]).toBe('Hello World');
    });

    it('WHEN text ends with [[target]] THEN matches', () => {
      const match = '[[test]]'.match(inputRulePattern);

      expect(match).not.toBeNull();
    });

    it('WHEN [[target]] not at end THEN does not match', () => {
      const match = '[[test]] more text'.match(inputRulePattern);

      expect(match).toBeNull();
    });

    it('WHEN incomplete [[target THEN does not match', () => {
      const match = '[[incomplete'.match(inputRulePattern);

      expect(match).toBeNull();
    });

    it('WHEN single brackets [target] THEN does not match', () => {
      const match = '[single]'.match(inputRulePattern);

      expect(match).toBeNull();
    });
  });

  describe('GIVEN input rule attribute extraction logic', () => {
    function extractAttrs(match: RegExpMatchArray | null) {
      if (!match) return null;
      const target = match[1];
      const alias = match[2] ?? '';
      if (!target.trim()) return null;
      return { target, alias };
    }

    it('WHEN basic match THEN returns target with empty alias', () => {
      const match = '[[test]]'.match(inputRulePattern);
      const attrs = extractAttrs(match);

      expect(attrs).toEqual({ target: 'test', alias: '' });
    });

    it('WHEN aliased match THEN returns both attributes', () => {
      const match = '[[test|alias]]'.match(inputRulePattern);
      const attrs = extractAttrs(match);

      expect(attrs).toEqual({ target: 'test', alias: 'alias' });
    });

    it('WHEN empty target [[]] THEN returns null', () => {
      // This pattern won't match [[]] due to the [^\]|]+ requirement
      const match = '[[]]'.match(inputRulePattern);

      expect(match).toBeNull();
    });

    it('WHEN target has spaces THEN preserves them', () => {
      const match = '[[my note]]'.match(inputRulePattern);
      const attrs = extractAttrs(match);

      expect(attrs).toEqual({ target: 'my note', alias: '' });
    });

    it('WHEN alias has multiple pipes THEN first pipe is divider', () => {
      const match = '[[a|b|c]]'.match(inputRulePattern);
      const attrs = extractAttrs(match);

      expect(attrs).toEqual({ target: 'a', alias: 'b|c' });
    });
  });

  describe('GIVEN text with wiki-link mid-sentence', () => {
    it('WHEN typing completes link THEN match starts at [[', () => {
      const text = 'See also [[welcome]]';
      const match = text.match(inputRulePattern);

      expect(match).not.toBeNull();
      expect(match!.index).toBe(9); // Position of [[
    });

    it('WHEN multiple links typed THEN only last matches', () => {
      const text = '[[first]] and [[second]]';
      const match = text.match(inputRulePattern);

      expect(match).not.toBeNull();
      expect(match![1]).toBe('second');
    });
  });
});
