import { describe, it, expect } from 'vitest';
import { getTypedKeys } from './getTypedKeys';

describe('getTypedKeys', () => {
  it('should return keys for a simple object', () => {
    const obj = { a: 1, b: 2, c: 3 };
    const keys = getTypedKeys(obj);

    expect(keys).toEqual(['a', 'b', 'c']);
    expect(keys).toHaveLength(3);
  });

  it('should return empty array for empty object', () => {
    const obj = {};
    const keys = getTypedKeys(obj);

    expect(keys).toEqual([]);
    expect(keys).toHaveLength(0);
  });

  it('should work with different value types', () => {
    const obj = {
      str: 'hello',
      num: 123,
      bool: true,
      arr: [1, 2, 3],
      obj: { nested: true },
      nil: null,
      undef: undefined,
    };
    const keys = getTypedKeys(obj);

    expect(keys).toEqual(['str', 'num', 'bool', 'arr', 'obj', 'nil', 'undef']);
    expect(keys).toContain('str');
    expect(keys).toContain('nil');
  });

  it('should work with const assertions', () => {
    const obj = {
      foo: 'bar',
      baz: 42,
    } as const;
    const keys = getTypedKeys(obj);

    expect(keys).toEqual(['foo', 'baz']);
    // TypeScript should infer keys as ('foo' | 'baz')[]
  });

  it('should work with enum-like objects', () => {
    const Status = {
      PENDING: 'pending',
      ACTIVE: 'active',
      COMPLETED: 'completed',
    } as const;
    const keys = getTypedKeys(Status);

    expect(keys).toEqual(['PENDING', 'ACTIVE', 'COMPLETED']);
  });

  it('should work with symbol keys (but not return them)', () => {
    const sym = Symbol('test');
    const obj = {
      regular: 'value',
      [sym]: 'symbol value',
    };
    const keys = getTypedKeys(obj);

    // Object.keys doesn't return symbol keys
    expect(keys).toEqual(['regular']);
    expect(keys).not.toContain(sym);
  });

  it('should work with classes/instances', () => {
    class TestClass {
      public prop1 = 'value1';
      public prop2 = 'value2';
      private prop3 = 'value3';

      method() {
        return 'method';
      }
    }

    const instance = new TestClass();
    const keys = getTypedKeys(instance);

    // Should get own enumerable properties
    expect(keys).toContain('prop1');
    expect(keys).toContain('prop2');
    expect(keys).toContain('prop3');
    // Methods defined on prototype won't appear in Object.keys
    expect(keys).not.toContain('method');
  });

  it('should handle objects with numeric keys', () => {
    const obj = {
      0: 'zero',
      1: 'one',
      2: 'two',
      str: 'string',
    };
    const keys = getTypedKeys(obj);

    expect(keys).toContain('0');
    expect(keys).toContain('1');
    expect(keys).toContain('2');
    expect(keys).toContain('str');
  });

  it('should preserve type information (compile-time test)', () => {
    const obj = {
      name: 'John',
      age: 30,
      email: 'john@example.com',
    };

    const keys = getTypedKeys(obj);

    // This is mainly a TypeScript compile-time test
    // keys should be typed as ('name' | 'age' | 'email')[]
    type KeyType = (typeof keys)[0];
    type Expected = 'name' | 'age' | 'email';

    // These assertions ensure TypeScript types work correctly
    const _typeTest1: KeyType extends Expected ? true : false = true;
    const _typeTest2: Expected extends KeyType ? true : false = true;

    expect(keys).toBeDefined();
  });

  it('should work with inherited properties (negative test)', () => {
    const parent = { inherited: 'value' };
    const child = Object.create(parent);
    child.own = 'ownValue';

    const keys = getTypedKeys(child);

    // Object.keys only returns own enumerable properties
    expect(keys).toEqual(['own']);
    expect(keys).not.toContain('inherited');
  });

  it('should handle objects with non-enumerable properties', () => {
    const obj = {};
    Object.defineProperty(obj, 'enumerable', {
      value: 'yes',
      enumerable: true,
    });
    Object.defineProperty(obj, 'nonEnumerable', {
      value: 'no',
      enumerable: false,
    });

    const keys = getTypedKeys(obj);

    expect(keys).toContain('enumerable');
    expect(keys).not.toContain('nonEnumerable');
  });

  describe('edge cases', () => {
    it('should handle objects created with Object.create(null)', () => {
      const obj = Object.create(null);
      obj.key1 = 'value1';
      obj.key2 = 'value2';

      const keys = getTypedKeys(obj);

      expect(keys).toEqual(['key1', 'key2']);
    });

    it('should work with frozen objects', () => {
      const obj = Object.freeze({ a: 1, b: 2 });
      const keys = getTypedKeys(obj);

      expect(keys).toEqual(['a', 'b']);
    });

    it('should work with sealed objects', () => {
      const obj = Object.seal({ x: 10, y: 20 });
      const keys = getTypedKeys(obj);

      expect(keys).toEqual(['x', 'y']);
    });
  });

  describe('real-world use cases', () => {
    it('should work with configuration objects', () => {
      const config = {
        apiUrl: 'https://api.example.com',
        timeout: 5000,
        retryAttempts: 3,
        enableLogging: true,
      };

      const keys = getTypedKeys(config);

      expect(keys).toEqual(['apiUrl', 'timeout', 'retryAttempts', 'enableLogging']);

      // Simulate iterating over config keys
      keys.forEach((key) => {
        expect(config[key]).toBeDefined();
      });
    });

    it('should work with your PreProperty-like structure', () => {
      const prePropertySection = {
        fontSize: 14,
        fontFamily: 'Monaco',
        theme: 'dark',
        showLineNumbers: true,
      };

      const keys = getTypedKeys(prePropertySection);

      expect(keys).toEqual(['fontSize', 'fontFamily', 'theme', 'showLineNumbers']);

      // Should be able to use keys to access values safely
      keys.forEach((key) => {
        const value = prePropertySection[key];
        expect(value).toBeDefined();
      });
    });
  });
});
