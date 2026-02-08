/**
 * @vitest-environment node
 *
 * Unit tests for getNestingLevelClass - maps ancestor path depth to CSS nesting level class.
 */

import { describe, it, expect } from 'vitest';
import { getNestingLevelClass } from './getNestingLevelClass';

describe('getNestingLevelClass', () => {
  describe('GIVEN ancestorPath of various lengths', () => {
    it('WHEN length is 0 THEN returns empty (default/cyan)', () => {
      expect(getNestingLevelClass([])).toBe('');
    });

    it('WHEN length is 1 THEN returns empty (top-level embed, cyan)', () => {
      expect(getNestingLevelClass(['root'])).toBe('');
    });

    it('WHEN length is 2 THEN returns level-2 (purple)', () => {
      expect(getNestingLevelClass(['root', 'embed'])).toBe('level-2');
    });

    it('WHEN length is 3 or more THEN returns level-3 (orange)', () => {
      expect(getNestingLevelClass(['a', 'b', 'c'])).toBe('level-3');
      expect(getNestingLevelClass(['a', 'b', 'c', 'd'])).toBe('level-3');
    });
  });
});
