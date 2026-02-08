import { describe, expect, it } from 'vitest';
import { Val } from './Val';
import { ValType } from './ValType';
import { UserSpecificity } from './UserSpecificity';

describe('Val', () => {
  describe('constructor', () => {
    it('should create Val with all parameters', () => {
      const val = new Val('test value', ValType.NOTE, 'test description', 'test name');

      expect(val.value).toBe('test value');
      expect(val.valType).toBe(ValType.NOTE);
      expect(val.description).toBe('test description');
      expect(val.name).toBe('test name');
    });

    it('should create Val with only required parameters', () => {
      const val = new Val('test value', ValType.NOTE);

      expect(val.value).toBe('test value');
      expect(val.valType).toBe(ValType.NOTE);
      expect(val.description).toBeUndefined();
      expect(val.name).toBeUndefined();
    });

    it('should handle undefined value correctly', () => {
      const val = new Val(undefined, ValType.COUNT);

      expect(val.value).toBeUndefined();
      expect(val.valType).toBe(ValType.COUNT);
    });

    it('should handle null value correctly', () => {
      const val = new Val(null, ValType.COUNT);

      expect(val.value).toBeNull();
      expect(val.valType).toBe(ValType.COUNT);

      const serialized = val.toJson();
      expect(serialized.value).toBeNull();
      expect(serialized.type).toBe('COUNT');
      expect(serialized.user_specificity).toBe(UserSpecificity.USER_NON_IDENTIFYING);
    });
  });

  describe('toString', () => {
    it('should return JSON string representation', () => {
      const val = new Val('test', ValType.NOTE);
      const jsonObj = val.toJson();

      expect(val.toString()).toBe(JSON.stringify(jsonObj));
    });
  });

  describe('toUserString', () => {
    it('should format value only when no description or name', () => {
      const val = new Val('test value', ValType.NOTE);

      expect(val.toUserString()).toBe('test value (NOTE)');
    });

    it('should format value with description', () => {
      const val = new Val('test value', ValType.NOTE, 'test description');

      expect(val.toUserString()).toBe('test value: test description (NOTE)');
    });

    it('should format value with name', () => {
      const val = new Val('test value', ValType.NOTE, undefined, 'test name');

      expect(val.toUserString()).toBe('test value (test name) (NOTE)');
    });

    it('should format value with both description and name', () => {
      const val = new Val('test value', ValType.NOTE, 'test description', 'test name');

      expect(val.toUserString()).toBe('test value: test description (test name) (NOTE)');
    });

    it('should handle undefined value in user string', () => {
      const val = new Val(undefined, ValType.COUNT);

      expect(val.toUserString()).toBe('undefined (COUNT)');
    });

    it('should handle null value in user string', () => {
      const val = new Val(null, ValType.COUNT);

      expect(val.toUserString()).toBe('null (COUNT)');
    });
  });

  describe('toJson', () => {
    it('should serialize complete Val to object', () => {
      const val = new Val('test value', ValType.NOTE, 'test description', 'test name');
      const serialized = val.toJson();

      expect(serialized.value).toBe('test value');
      expect(serialized.type).toBe('NOTE');
      expect(serialized.user_specificity).toBe(UserSpecificity.USER_SPECIFIC);
      expect(serialized.description).toBe('test description');
      expect(serialized.name).toBe('test name');
    });

    it('should serialize Val with minimal data to object', () => {
      const val = new Val('test', ValType.COUNT);
      const serialized = val.toJson();

      expect(serialized.value).toBe('test');
      expect(serialized.type).toBe('COUNT');
      // Custom property to indicate undefined, not set when value is defined
      expect(serialized.isUndefined).toBeUndefined();
      expect(serialized.user_specificity).toBe(UserSpecificity.USER_NON_IDENTIFYING);
      expect(serialized.description).toBeUndefined();
      expect(serialized.name).toBeUndefined();
    });

    it('should handle undefined value in serialization', () => {
      const val = new Val(undefined, ValType.COUNT);
      const serialized = val.toJson();

      expect(serialized.value).toBeUndefined();
      expect(serialized.isUndefined).toBe(true); // Custom property to indicate undefined
      expect(serialized.type).toBe('COUNT');
      expect(serialized.user_specificity).toBe(UserSpecificity.USER_NON_IDENTIFYING);
    });

    it('should handle null value in serialization', () => {
      const val = new Val(null, ValType.COUNT);
      const serialized = val.toJson();

      expect(serialized.value).toBe(null);
      expect(serialized.type).toBe('COUNT');
      expect(serialized.user_specificity).toBe(UserSpecificity.USER_NON_IDENTIFYING);
    });

    it('should handle complex objects in serialization', () => {
      const complexObj = { nested: { value: 42 }, array: [1, 2, 3] };
      const val = new Val(complexObj, ValType.OBJ_USER_SPECIFIC);
      const serialized = val.toJson();

      expect(serialized.value.nested.value).toBe(42);
      expect(serialized.value.array).toEqual([1, 2, 3]);
    });

    it('should handle arrays in serialization', () => {
      const array = [1, 'test', { key: 'value' }];
      const val = new Val(array, ValType.ARR_USER_SPECIFIC);
      const serialized = val.toJson();

      expect(serialized.value).toEqual([1, 'test', { key: 'value' }]);
    });

    it('should handle numbers in serialization', () => {
      const val = new Val(42, ValType.COUNT);
      const serialized = val.toJson();

      expect(serialized.value).toBe(42);
    });

    it('should handle booleans in serialization', () => {
      const val = new Val(true, ValType.BOOLEAN);
      const serialized = val.toJson();

      expect(serialized.value).toBe(true);
    });
  });

  describe('edge cases', () => {
    it('should handle empty string value', () => {
      const val = new Val('', ValType.NOTE);
      const serialized = val.toJson();

      expect(serialized.value).toBe('');
      expect(val.toUserString()).toBe(' (NOTE)');
    });

    it('should handle zero value', () => {
      const val = new Val(0, ValType.COUNT);
      const serialized = val.toJson();

      expect(serialized.value).toBe(0);
    });

    it('should handle false value', () => {
      const val = new Val(false, ValType.BOOLEAN);
      const serialized = val.toJson();

      expect(serialized.value).toBe(false);
    });

    it('should handle circular reference in object', () => {
      const circularObj: any = { name: 'test' };
      circularObj.self = circularObj;

      const val = new Val(circularObj, ValType.OBJ_USER_SPECIFIC);

      // toJson() returns object with circular reference - no error at this stage
      const serialized = val.toJson();
      expect(serialized.value).toBe(circularObj);

      // Error will occur when Winston tries to serialize to JSON string
      expect(() => JSON.stringify(serialized)).toThrow();
    });
  });
});
