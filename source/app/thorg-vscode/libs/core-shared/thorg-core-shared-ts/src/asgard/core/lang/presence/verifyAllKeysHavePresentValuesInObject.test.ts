import { describe, it, expect } from 'vitest';
import { verifyAllKeysHavePresentValuesInObject } from './verifyAllKeysHavePresentValuesInObject';

describe('verifyAllKeysHavePresentValuesInObject', () => {
  describe('happy path - should not throw', () => {
    it('should pass for object with all present string values', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({
          name: 'John',
          email: 'john@example.com',
          city: 'NYC',
        });
      }).not.toThrow();
    });

    it('should pass for object with all present number values', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({
          age: 30,
          score: 100,
          rank: 1,
        });
      }).not.toThrow();
    });

    it('should pass for object with mixed present values', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({
          name: 'Alice',
          age: 25,
          id: 'abc123',
          score: 95,
        });
      }).not.toThrow();
    });

    it('should pass when number value is 0 (zero is present)', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({
          count: 0,
          score: 0,
          balance: 0,
        });
      }).not.toThrow();
    });

    it('should pass for empty object', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({});
      }).not.toThrow();
    });
  });

  describe('error cases - should throw', () => {
    it('should throw for empty string value', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({
          name: '',
          age: 30,
        });
      }).toThrow('Keys with non-present values: name');
    });

    it('should throw for null string value', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({
          name: null,
          age: 30,
        });
      }).toThrow('Keys with non-present values: name');
    });

    it('should throw for undefined string value', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({
          name: undefined,
          age: 30,
        });
      }).toThrow('Keys with non-present values: name');
    });

    it('should throw for null number value', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({
          age: null,
          name: 'John',
        });
      }).toThrow('Keys with non-present values: age');
    });

    it('should throw for undefined number value', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({
          age: undefined,
          name: 'John',
        });
      }).toThrow('Keys with non-present values: age');
    });

    it('should throw for multiple non-present values and list all keys', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({
          name: '',
          age: null,
          email: undefined,
          score: 100,
        });
      }).toThrow('Keys with non-present values: name, age, email');
    });

    it('should include stringified object in error message', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({
          name: '',
          age: 30,
        });
      }).toThrow('Object: {"name":"","age":30}');
    });

    it('should handle all values being non-present', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({
          a: null,
          b: undefined,
          c: '',
        });
      }).toThrow('Keys with non-present values: a, b, c');
    });
  });

  describe('edge cases', () => {
    it('should handle object with circular reference in error message', () => {
      const circular: any = { name: '', age: 30 };
      circular.self = circular;

      expect(() => {
        verifyAllKeysHavePresentValuesInObject(circular);
      }).toThrow(/Keys with non-present values: name.*\[Unable to stringify object\]/);
    });

    it('should handle object with single key', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({ name: 'John' });
      }).not.toThrow();

      expect(() => {
        verifyAllKeysHavePresentValuesInObject({ name: '' });
      }).toThrow('Keys with non-present values: name');
    });

    it('should preserve key order in error message', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({
          zebra: null,
          apple: '',
          middle: undefined,
        });
      }).toThrow('Keys with non-present values: zebra, apple, middle');
    });

    it('should not throw for string with only spaces (spaces are present)', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({
          name: '   ',
          description: '\t\n',
        });
      }).not.toThrow();
    });

    it('should not throw for negative numbers', () => {
      expect(() => {
        verifyAllKeysHavePresentValuesInObject({
          temperature: -10,
          balance: -500.25,
        });
      }).not.toThrow();
    });
  });
});
