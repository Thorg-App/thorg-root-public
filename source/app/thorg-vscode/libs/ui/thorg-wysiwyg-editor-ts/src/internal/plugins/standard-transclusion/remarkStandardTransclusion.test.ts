/**
 * Tests for remarkStandardTransclusion remark plugin.
 *
 * Verifies MDAST transformation of standard transclusion syntax.
 *
 * @vitest-environment node
 */

import { describe, it, expect } from 'vitest';
import {
  parseStandardTransclusionsFromText,
  type StandardTransclusionMdastNode,
} from './remarkStandardTransclusion';

describe('parseStandardTransclusionsFromText', () => {
  describe('GIVEN basic transclusion syntax', () => {
    it('WHEN parsing ![[target]] THEN returns standardTransclusion node with target', () => {
      const result = parseStandardTransclusionsFromText('![[welcome]]');

      expect(result).toHaveLength(1);
      expect(result[0]).toEqual({
        type: 'standardTransclusion',
        target: 'welcome',
        alias: '',
      });
    });

    it('WHEN parsing ![[target]] THEN target property is preserved', () => {
      const result = parseStandardTransclusionsFromText('![[my-note]]');
      const transclusion = result[0] as StandardTransclusionMdastNode;

      expect(transclusion.target).toBe('my-note');
    });
  });

  describe('GIVEN aliased transclusion syntax', () => {
    it('WHEN parsing ![[target|alias]] THEN returns standardTransclusion node with both', () => {
      const result = parseStandardTransclusionsFromText('![[welcome|Hello World]]');

      expect(result).toHaveLength(1);
      expect(result[0]).toEqual({
        type: 'standardTransclusion',
        target: 'welcome',
        alias: 'Hello World',
      });
    });

    it('WHEN parsing ![[target|alias]] THEN both properties survive', () => {
      const result = parseStandardTransclusionsFromText('![[features|the features page]]');
      const transclusion = result[0] as StandardTransclusionMdastNode;

      expect(transclusion.target).toBe('features');
      expect(transclusion.alias).toBe('the features page');
    });
  });

  describe('GIVEN text with surrounding content', () => {
    it('WHEN parsing "Content: ![[a]] end" THEN splits into text + transclusion + text', () => {
      const result = parseStandardTransclusionsFromText('Content: ![[a]] end');

      expect(result).toHaveLength(3);
      expect(result[0]).toEqual({ type: 'text', value: 'Content: ' });
      expect(result[1]).toEqual({ type: 'standardTransclusion', target: 'a', alias: '' });
      expect(result[2]).toEqual({ type: 'text', value: ' end' });
    });

    it('WHEN parsing "See ![[a]] and ![[b]]" THEN returns two transclusion nodes', () => {
      const result = parseStandardTransclusionsFromText('See ![[a]] and ![[b]]');

      expect(result).toHaveLength(4);
      expect(result[0]).toEqual({ type: 'text', value: 'See ' });
      expect(result[1]).toEqual({ type: 'standardTransclusion', target: 'a', alias: '' });
      expect(result[2]).toEqual({ type: 'text', value: ' and ' });
      expect(result[3]).toEqual({ type: 'standardTransclusion', target: 'b', alias: '' });
    });

    it('WHEN parsing consecutive "![[a]]![[b]]" THEN returns both without separator', () => {
      const result = parseStandardTransclusionsFromText('![[a]]![[b]]');

      expect(result).toHaveLength(2);
      expect(result[0]).toEqual({ type: 'standardTransclusion', target: 'a', alias: '' });
      expect(result[1]).toEqual({ type: 'standardTransclusion', target: 'b', alias: '' });
    });
  });

  describe('GIVEN wiki-link syntax (not transclusion)', () => {
    it('WHEN parsing [[target]] THEN treats as plain text (not transclusion)', () => {
      const result = parseStandardTransclusionsFromText('[[welcome]]');

      expect(result).toHaveLength(1);
      expect(result[0]).toEqual({ type: 'text', value: '[[welcome]]' });
    });

    it('WHEN parsing mixed "[[link]] and ![[embed]]" THEN only parses transclusion', () => {
      const result = parseStandardTransclusionsFromText('[[link]] and ![[embed]]');

      expect(result).toHaveLength(2);
      expect(result[0]).toEqual({ type: 'text', value: '[[link]] and ' });
      expect(result[1]).toEqual({ type: 'standardTransclusion', target: 'embed', alias: '' });
    });
  });

  describe('GIVEN empty or invalid syntax', () => {
    it('WHEN parsing ![[]] THEN returns original text (empty target skipped)', () => {
      const result = parseStandardTransclusionsFromText('![[]]');

      // Empty brackets should be preserved as text since target is empty
      expect(result).toHaveLength(1);
      expect(result[0]).toEqual({ type: 'text', value: '![[]]' });
    });

    it('WHEN parsing text without transclusions THEN returns single text node', () => {
      const result = parseStandardTransclusionsFromText('Hello world');

      expect(result).toHaveLength(1);
      expect(result[0]).toEqual({ type: 'text', value: 'Hello world' });
    });

    it('WHEN parsing empty string THEN returns empty array', () => {
      const result = parseStandardTransclusionsFromText('');

      expect(result).toHaveLength(0);
    });
  });

  describe('GIVEN special characters in transclusions', () => {
    it('WHEN target contains spaces THEN preserves them', () => {
      const result = parseStandardTransclusionsFromText('![[my note]]');
      const transclusion = result[0] as StandardTransclusionMdastNode;

      expect(transclusion.target).toBe('my note');
    });

    it('WHEN target contains hyphens THEN preserves them', () => {
      const result = parseStandardTransclusionsFromText('![[getting-started]]');
      const transclusion = result[0] as StandardTransclusionMdastNode;

      expect(transclusion.target).toBe('getting-started');
    });

    it('WHEN alias contains multiple pipes THEN first pipe is divider', () => {
      // ![[a|b|c]] should have target='a' and alias='b|c'
      const result = parseStandardTransclusionsFromText('![[a|b|c]]');
      const transclusion = result[0] as StandardTransclusionMdastNode;

      expect(transclusion.target).toBe('a');
      expect(transclusion.alias).toBe('b|c');
    });
  });

  describe('GIVEN edge case bracket patterns', () => {
    it('WHEN parsing incomplete ![[target THEN treats as plain text', () => {
      const result = parseStandardTransclusionsFromText('![[incomplete');

      expect(result).toHaveLength(1);
      expect(result[0]).toEqual({ type: 'text', value: '![[incomplete' });
    });

    it('WHEN parsing single brackets ![target] THEN treats as plain text', () => {
      const result = parseStandardTransclusionsFromText('![single]');

      expect(result).toHaveLength(1);
      expect(result[0]).toEqual({ type: 'text', value: '![single]' });
    });

    it('WHEN parsing ![[ without closing THEN treats as plain text', () => {
      const result = parseStandardTransclusionsFromText('![[no-close');

      expect(result).toHaveLength(1);
      expect(result[0]).toEqual({ type: 'text', value: '![[no-close' });
    });
  });
});
