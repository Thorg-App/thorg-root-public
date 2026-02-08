import { describe, it, expect } from 'vitest';
import { TruncationUtil } from './TruncationUtil';

describe('TruncationUtil', () => {
  describe('truncateFromFront', () => {
    describe('GIVEN text shorter than maxLength', () => {
      it('THEN returns text unchanged', () => {
        const result = TruncationUtil.truncateFromFront('short', 10);
        expect(result).toBe('short');
      });
    });

    describe('GIVEN text exactly at maxLength', () => {
      it('THEN returns text unchanged', () => {
        const result = TruncationUtil.truncateFromFront('exactly10!', 10);
        expect(result).toBe('exactly10!');
      });
    });

    describe('GIVEN text longer than maxLength', () => {
      it('THEN truncates from front with ellipsis prefix', () => {
        // "verylongpath" = 12 chars, maxLength = 8, ellipsis = '...' (3 chars)
        // Available = 8 - 3 = 5 chars, take last 5 chars = "gpath"
        const result = TruncationUtil.truncateFromFront('verylongpath', 8);
        expect(result).toBe('...gpath');
        expect(result.length).toBe(8);
      });

      it('THEN takes characters from end of original text', () => {
        const result = TruncationUtil.truncateFromFront('/home/user/workspace/project', 15);
        // maxLength=15, ellipsis=3, available=12
        // Last 12 chars of "/home/user/workspace/project" = "pace/project"
        expect(result).toBe('...pace/project');
        expect(result.length).toBe(15);
      });
    });

    describe('GIVEN custom ellipsis', () => {
      it('THEN uses provided ellipsis', () => {
        const result = TruncationUtil.truncateFromFront('longtexthere', 8, '..');
        // maxLength=8, ellipsis=2, available=6
        // Last 6 chars of "longtexthere" = "xthere"
        expect(result).toBe('..xthere');
        expect(result.length).toBe(8);
      });

      it('THEN handles single character ellipsis', () => {
        const result = TruncationUtil.truncateFromFront('abcdefgh', 5, '~');
        // maxLength=5, ellipsis=1, available=4
        // Last 4 chars = "efgh"
        expect(result).toBe('~efgh');
        expect(result.length).toBe(5);
      });
    });

    describe('GIVEN maxLength less than or equal to ellipsis length', () => {
      it('THEN returns truncated ellipsis when maxLength equals ellipsis length', () => {
        const result = TruncationUtil.truncateFromFront('anything', 3);
        expect(result).toBe('...');
      });

      it('THEN returns partial ellipsis when maxLength less than ellipsis length', () => {
        const result = TruncationUtil.truncateFromFront('anything', 2);
        expect(result).toBe('..');
      });

      it('THEN returns single char when maxLength is 1', () => {
        const result = TruncationUtil.truncateFromFront('anything', 1);
        expect(result).toBe('.');
      });
    });

    describe('GIVEN empty text', () => {
      it('THEN returns empty string', () => {
        const result = TruncationUtil.truncateFromFront('', 10);
        expect(result).toBe('');
      });
    });
  });
});
