/**
 * Tests for remarkWikiLink remark plugin.
 *
 * Verifies MDAST transformation of wiki-link syntax.
 *
 * @vitest-environment node
 */

import { describe, it, expect } from 'vitest';
import { parseWikiLinksFromText, type WikiLinkMdastNode } from './remarkWikiLink';

describe('parseWikiLinksFromText', () => {
  describe('GIVEN basic wiki-link syntax', () => {
    it('WHEN parsing [[target]] THEN returns wikiLink node with target', () => {
      const result = parseWikiLinksFromText('[[welcome]]');

      expect(result).toHaveLength(1);
      expect(result[0]).toEqual({
        type: 'wikiLink',
        target: 'welcome',
        alias: '',
      });
    });

    it('WHEN parsing [[target]] THEN target property is preserved', () => {
      const result = parseWikiLinksFromText('[[my-note]]');
      const wikiLink = result[0] as WikiLinkMdastNode;

      expect(wikiLink.target).toBe('my-note');
    });
  });

  describe('GIVEN aliased wiki-link syntax', () => {
    it('WHEN parsing [[target|alias]] THEN returns wikiLink node with both', () => {
      const result = parseWikiLinksFromText('[[welcome|Hello World]]');

      expect(result).toHaveLength(1);
      expect(result[0]).toEqual({
        type: 'wikiLink',
        target: 'welcome',
        alias: 'Hello World',
      });
    });

    it('WHEN parsing [[target|alias]] THEN both properties survive', () => {
      const result = parseWikiLinksFromText('[[features|the features page]]');
      const wikiLink = result[0] as WikiLinkMdastNode;

      expect(wikiLink.target).toBe('features');
      expect(wikiLink.alias).toBe('the features page');
    });
  });

  describe('GIVEN text with surrounding content', () => {
    it('WHEN parsing "Hello [[a]] world" THEN splits into text + wikiLink + text', () => {
      const result = parseWikiLinksFromText('Hello [[a]] world');

      expect(result).toHaveLength(3);
      expect(result[0]).toEqual({ type: 'text', value: 'Hello ' });
      expect(result[1]).toEqual({ type: 'wikiLink', target: 'a', alias: '' });
      expect(result[2]).toEqual({ type: 'text', value: ' world' });
    });

    it('WHEN parsing "See [[a]] and [[b]]" THEN returns two wikiLink nodes', () => {
      const result = parseWikiLinksFromText('See [[a]] and [[b]]');

      expect(result).toHaveLength(4);
      expect(result[0]).toEqual({ type: 'text', value: 'See ' });
      expect(result[1]).toEqual({ type: 'wikiLink', target: 'a', alias: '' });
      expect(result[2]).toEqual({ type: 'text', value: ' and ' });
      expect(result[3]).toEqual({ type: 'wikiLink', target: 'b', alias: '' });
    });

    it('WHEN parsing consecutive links "[[a]][[b]]" THEN returns both without separator', () => {
      const result = parseWikiLinksFromText('[[a]][[b]]');

      expect(result).toHaveLength(2);
      expect(result[0]).toEqual({ type: 'wikiLink', target: 'a', alias: '' });
      expect(result[1]).toEqual({ type: 'wikiLink', target: 'b', alias: '' });
    });
  });

  describe('GIVEN empty or invalid syntax', () => {
    it('WHEN parsing [[]] THEN returns original text (empty target skipped)', () => {
      const result = parseWikiLinksFromText('[[]]');

      // Empty brackets should be preserved as text since target is empty
      expect(result).toHaveLength(1);
      expect(result[0]).toEqual({ type: 'text', value: '[[]]' });
    });

    it('WHEN parsing text without wiki-links THEN returns single text node', () => {
      const result = parseWikiLinksFromText('Hello world');

      expect(result).toHaveLength(1);
      expect(result[0]).toEqual({ type: 'text', value: 'Hello world' });
    });

    it('WHEN parsing empty string THEN returns empty array', () => {
      const result = parseWikiLinksFromText('');

      expect(result).toHaveLength(0);
    });
  });

  describe('GIVEN special characters in wiki-links', () => {
    it('WHEN target contains spaces THEN preserves them', () => {
      const result = parseWikiLinksFromText('[[my note]]');
      const wikiLink = result[0] as WikiLinkMdastNode;

      expect(wikiLink.target).toBe('my note');
    });

    it('WHEN target contains hyphens THEN preserves them', () => {
      const result = parseWikiLinksFromText('[[getting-started]]');
      const wikiLink = result[0] as WikiLinkMdastNode;

      expect(wikiLink.target).toBe('getting-started');
    });

    it('WHEN alias contains multiple pipes THEN first pipe is divider', () => {
      // [[a|b|c]] should have target='a' and alias='b|c'
      const result = parseWikiLinksFromText('[[a|b|c]]');
      const wikiLink = result[0] as WikiLinkMdastNode;

      expect(wikiLink.target).toBe('a');
      expect(wikiLink.alias).toBe('b|c');
    });
  });

  describe('GIVEN edge case bracket patterns', () => {
    it('WHEN parsing incomplete [[target THEN treats as plain text', () => {
      const result = parseWikiLinksFromText('[[incomplete');

      expect(result).toHaveLength(1);
      expect(result[0]).toEqual({ type: 'text', value: '[[incomplete' });
    });

    it('WHEN parsing single brackets [target] THEN treats as plain text', () => {
      const result = parseWikiLinksFromText('[single]');

      expect(result).toHaveLength(1);
      expect(result[0]).toEqual({ type: 'text', value: '[single]' });
    });
  });

  describe('GIVEN beforeTarget alias position', () => {
    it('WHEN parsing [[alias|target]] THEN alias is first part and target is second part', () => {
      const result = parseWikiLinksFromText('[[Display Text|actual-note]]', 'beforeTarget');
      const wikiLink = result[0] as WikiLinkMdastNode;

      expect(wikiLink.target).toBe('actual-note');
      expect(wikiLink.alias).toBe('Display Text');
    });

    it('WHEN parsing [[target]] without alias THEN target is preserved and alias is empty', () => {
      const result = parseWikiLinksFromText('[[my-note]]', 'beforeTarget');
      const wikiLink = result[0] as WikiLinkMdastNode;

      expect(wikiLink.target).toBe('my-note');
      expect(wikiLink.alias).toBe('');
    });

    it('WHEN parsing [[a|b|c]] THEN first part is alias and rest is target', () => {
      const result = parseWikiLinksFromText('[[a|b|c]]', 'beforeTarget');
      const wikiLink = result[0] as WikiLinkMdastNode;

      // In beforeTarget mode: alias = 'a', target = 'b|c'
      expect(wikiLink.target).toBe('b|c');
      expect(wikiLink.alias).toBe('a');
    });
  });

  describe('GIVEN explicit afterTarget alias position', () => {
    it('WHEN parsing [[target|alias]] THEN target is first part and alias is second part', () => {
      const result = parseWikiLinksFromText('[[actual-note|Display Text]]', 'afterTarget');
      const wikiLink = result[0] as WikiLinkMdastNode;

      expect(wikiLink.target).toBe('actual-note');
      expect(wikiLink.alias).toBe('Display Text');
    });

    it('WHEN parsing [[a|b|c]] THEN target is first part and rest is alias', () => {
      const result = parseWikiLinksFromText('[[a|b|c]]', 'afterTarget');
      const wikiLink = result[0] as WikiLinkMdastNode;

      // In afterTarget mode: target = 'a', alias = 'b|c'
      expect(wikiLink.target).toBe('a');
      expect(wikiLink.alias).toBe('b|c');
    });
  });
});
