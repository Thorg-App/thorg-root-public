import { describe, it, expect } from 'vitest';
import { isValidReadInVal, type ReadInVal } from './ReadInVal';
import { TestPaths } from '../../../../../testUtil/path';

describe('ReadInVal', () => {
  describe('isValidReadInVal', () => {
    it('GIVEN valid structure with required fields THEN should return true', () => {
      const valid = {
        value: 'test',
        type: 'STRING',
      };

      expect(isValidReadInVal(valid)).toBe(true);
    });

    it('GIVEN valid structure with all optional fields THEN should return true', () => {
      const valid: ReadInVal = {
        value: 'test',
        type: 'STRING',
        description: 'test description',
        name: 'test-name',
        user_specificity: 'USER_SPECIFIC',
        isUndefined: false,
      };

      expect(isValidReadInVal(valid)).toBe(true);
    });

    it('GIVEN missing value field THEN should return false', () => {
      const invalid = {
        type: 'STRING',
        description: 'test',
      };

      expect(isValidReadInVal(invalid)).toBe(false);
    });

    it('GIVEN missing type THEN should return false', () => {
      const invalid = {
        value: 'test',
        description: 'test',
      };

      expect(isValidReadInVal(invalid)).toBe(false);
    });

    it('GIVEN non-string type THEN should return false', () => {
      const invalid = {
        value: 'test',
        type: 123,
      };

      expect(isValidReadInVal(invalid)).toBe(false);
    });

    it('GIVEN null THEN should return false', () => {
      expect(isValidReadInVal(null)).toBe(false);
    });

    it('GIVEN undefined value field THEN should return true', () => {
      const valid = {
        value: undefined,
        type: 'UNDEFINED_TYPE',
        isUndefined: true,
      };

      expect(isValidReadInVal(valid)).toBe(true);
    });

    it('GIVEN invalid optional field types THEN should return false', () => {
      const invalidDescription = {
        value: 'test',
        type: 'STRING',
        description: 123, // Should be string
      };

      expect(isValidReadInVal(invalidDescription)).toBe(false);

      const invalidName = {
        value: 'test',
        type: 'STRING',
        name: true, // Should be string
      };

      expect(isValidReadInVal(invalidName)).toBe(false);

      const invalidUserSpecificity = {
        value: 'test',
        type: 'STRING',
        user_specificity: 123, // Should be string
      };

      expect(isValidReadInVal(invalidUserSpecificity)).toBe(false);
    });

    it('GIVEN client log Val with user_specificity THEN should be valid', () => {
      const clientVal: ReadInVal = {
        value: { path: TestPaths.custom('test', 'path') },
        type: 'FILE_PATH',
        description: 'workspace_path',
        user_specificity: 'USER_SPECIFIC',
      };

      expect(isValidReadInVal(clientVal)).toBe(true);
    });

    it('GIVEN server log Val without user_specificity THEN should be valid', () => {
      const serverVal: ReadInVal = {
        value: 1,
        type: 'SIZE',
        description: 'added_notes',
      };

      expect(isValidReadInVal(serverVal)).toBe(true);
    });
  });
});
