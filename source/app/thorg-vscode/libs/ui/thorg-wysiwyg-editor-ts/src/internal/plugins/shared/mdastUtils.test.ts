/**
 * Tests for shared MDAST utilities.
 *
 * @vitest-environment node
 */

import { describe, it, expect } from 'vitest';
import { isTextNode } from './mdastUtils';
import type { Text } from 'mdast';

describe('isTextNode', () => {
  describe('GIVEN valid Text node', () => {
    it('WHEN checking Text node THEN returns true', () => {
      const textNode: Text = { type: 'text', value: 'hello' };
      expect(isTextNode(textNode)).toBe(true);
    });

    it('WHEN checking Text node with empty value THEN returns true', () => {
      const textNode: Text = { type: 'text', value: '' };
      expect(isTextNode(textNode)).toBe(true);
    });
  });

  describe('GIVEN non-Text nodes', () => {
    it('WHEN checking paragraph node THEN returns false', () => {
      const paragraphNode = { type: 'paragraph', children: [] };
      expect(isTextNode(paragraphNode)).toBe(false);
    });

    it('WHEN checking wikiLink node THEN returns false', () => {
      const wikiLinkNode = { type: 'wikiLink', target: 'test', alias: '' };
      expect(isTextNode(wikiLinkNode)).toBe(false);
    });

    it('WHEN checking standardTransclusion node THEN returns false', () => {
      const transclusionNode = { type: 'standardTransclusion', target: 'test', alias: '' };
      expect(isTextNode(transclusionNode)).toBe(false);
    });
  });

  describe('GIVEN invalid inputs', () => {
    it('WHEN checking null THEN returns false', () => {
      expect(isTextNode(null)).toBe(false);
    });

    it('WHEN checking undefined THEN returns false', () => {
      expect(isTextNode(undefined)).toBe(false);
    });

    it('WHEN checking string THEN returns false', () => {
      expect(isTextNode('text')).toBe(false);
    });

    it('WHEN checking number THEN returns false', () => {
      expect(isTextNode(42)).toBe(false);
    });

    it('WHEN checking object without type THEN returns false', () => {
      expect(isTextNode({ value: 'hello' })).toBe(false);
    });

    it('WHEN checking empty object THEN returns false', () => {
      expect(isTextNode({})).toBe(false);
    });

    it('WHEN checking array THEN returns false', () => {
      expect(isTextNode([])).toBe(false);
    });
  });
});
