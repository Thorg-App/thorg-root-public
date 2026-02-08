/**
 * Tests for HTML parsing utilities.
 *
 * @vitest-environment node
 */

import { describe, it, expect } from 'vitest';
import { isImgTag, parseImgTag } from './htmlParseUtils';

describe('isImgTag', () => {
  describe('GIVEN valid img tag patterns', () => {
    it('WHEN checking self-closing img tag THEN returns true', () => {
      expect(isImgTag('<img src="photo.jpg" />')).toBe(true);
    });

    it('WHEN checking void img tag THEN returns true', () => {
      expect(isImgTag('<img src="photo.jpg">')).toBe(true);
    });

    it('WHEN checking img with multiple attributes THEN returns true', () => {
      expect(isImgTag('<img src="x.jpg" width="100" height="200" />')).toBe(true);
    });

    it('WHEN checking uppercase IMG tag THEN returns true (case-insensitive)', () => {
      expect(isImgTag('<IMG src="photo.jpg">')).toBe(true);
    });

    it('WHEN checking img with extra whitespace THEN returns true', () => {
      expect(isImgTag('  <img src="photo.jpg" />  ')).toBe(true);
    });
  });

  describe('GIVEN invalid patterns', () => {
    it('WHEN checking non-img tag THEN returns false', () => {
      expect(isImgTag('<div>content</div>')).toBe(false);
    });

    it('WHEN checking img with content THEN returns false', () => {
      expect(isImgTag('<img src="x.jpg">content</img>')).toBe(false);
    });

    it('WHEN checking plain text THEN returns false', () => {
      expect(isImgTag('just text')).toBe(false);
    });

    it('WHEN checking empty string THEN returns false', () => {
      expect(isImgTag('')).toBe(false);
    });

    it('WHEN checking partial img tag THEN returns false', () => {
      expect(isImgTag('<img src="x.jpg"')).toBe(false);
    });
  });
});

describe('parseImgTag', () => {
  describe('GIVEN img tag with src only', () => {
    it('WHEN parsing THEN returns src and undefined for other attributes', () => {
      const result = parseImgTag('<img src="photo.jpg">');

      expect(result).not.toBeNull();
      expect(result?.src).toBe('photo.jpg');
      expect(result?.alt).toBeUndefined();
      expect(result?.title).toBeUndefined();
      expect(result?.width).toBeUndefined();
      expect(result?.height).toBeUndefined();
    });
  });

  describe('GIVEN img tag with all standard attributes', () => {
    it('WHEN parsing THEN extracts all attributes', () => {
      const result = parseImgTag('<img src="photo.jpg" alt="A photo" title="My photo">');

      expect(result?.src).toBe('photo.jpg');
      expect(result?.alt).toBe('A photo');
      expect(result?.title).toBe('My photo');
    });
  });

  describe('GIVEN img tag with dimensions', () => {
    it('WHEN parsing width only THEN returns width as number', () => {
      const result = parseImgTag('<img src="x.jpg" width="300">');

      expect(result?.width).toBe(300);
      expect(result?.height).toBeUndefined();
    });

    it('WHEN parsing height only THEN returns height as number', () => {
      const result = parseImgTag('<img src="x.jpg" height="200">');

      expect(result?.height).toBe(200);
      expect(result?.width).toBeUndefined();
    });

    it('WHEN parsing both dimensions THEN returns both as numbers', () => {
      const result = parseImgTag('<img src="x.jpg" width="300" height="200">');

      expect(result?.width).toBe(300);
      expect(result?.height).toBe(200);
    });

    it('WHEN width is not a valid number THEN width is undefined', () => {
      const result = parseImgTag('<img src="x.jpg" width="auto">');

      expect(result?.width).toBeUndefined();
    });
  });

  describe('GIVEN different quote styles', () => {
    it('WHEN attributes use single quotes THEN parses correctly', () => {
      const result = parseImgTag("<img src='photo.jpg' alt='A photo'>");

      expect(result?.src).toBe('photo.jpg');
      expect(result?.alt).toBe('A photo');
    });

    it('WHEN attributes use mixed quotes THEN parses correctly', () => {
      const result = parseImgTag(`<img src="photo.jpg" alt='A photo'>`);

      expect(result?.src).toBe('photo.jpg');
      expect(result?.alt).toBe('A photo');
    });

    it('WHEN attributes are unquoted THEN parses correctly', () => {
      const result = parseImgTag('<img src=photo.jpg width=100>');

      expect(result?.src).toBe('photo.jpg');
      expect(result?.width).toBe(100);
    });
  });

  describe('GIVEN self-closing vs void forms', () => {
    it('WHEN tag is self-closing THEN parses correctly', () => {
      const result = parseImgTag('<img src="photo.jpg" />');

      expect(result?.src).toBe('photo.jpg');
    });

    it('WHEN tag is void (no slash) THEN parses correctly', () => {
      const result = parseImgTag('<img src="photo.jpg">');

      expect(result?.src).toBe('photo.jpg');
    });
  });

  describe('GIVEN edge cases', () => {
    it('WHEN img has no src THEN returns null', () => {
      const result = parseImgTag('<img alt="no source">');

      expect(result).toBeNull();
    });

    it('WHEN input is not an img tag THEN returns null', () => {
      const result = parseImgTag('<div>not an img</div>');

      expect(result).toBeNull();
    });

    it('WHEN src contains special characters THEN preserves them', () => {
      const result = parseImgTag('<img src="path/to/image.jpg?v=123&w=100">');

      expect(result?.src).toBe('path/to/image.jpg?v=123&w=100');
    });

    it('WHEN alt contains special characters THEN preserves them', () => {
      const result = parseImgTag('<img src="x.jpg" alt="Photo &amp; description">');

      expect(result?.alt).toBe('Photo &amp; description');
    });

    it('WHEN attributes have extra spacing THEN parses correctly', () => {
      const result = parseImgTag('<img   src="x.jpg"   width="100"  >');

      expect(result?.src).toBe('x.jpg');
      expect(result?.width).toBe(100);
    });
  });

  describe('GIVEN attribute name edge cases', () => {
    it('WHEN data-src is present THEN does not confuse with src', () => {
      const result = parseImgTag('<img data-src="lazy.jpg" src="actual.jpg">');

      expect(result?.src).toBe('actual.jpg');
    });
  });
});
