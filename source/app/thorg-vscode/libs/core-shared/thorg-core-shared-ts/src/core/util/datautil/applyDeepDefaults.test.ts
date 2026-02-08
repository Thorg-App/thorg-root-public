// applyDeepDefaults.test.ts
import { describe, it, expect } from 'vitest';
import { applyDeepDefaults } from './applyDeepDefaults'; // Adjust path as needed

interface NestedConfig {
  propA: string;
  propB?: number;
  deep?: {
    deepProp: boolean;
  };
}

interface TestConfig {
  name: string;
  version?: number;
  isEnabled: boolean;
  nested?: NestedConfig;
  tags?: string[];
  metadata?: Record<string, any> | null;
}

// For testing undefined fields in both defaults and input
interface SparseConfig {
  requiredField: string;
  optionalField?: string;
  anotherOptional?: number;
}

const DEFAULT_NESTED_CONFIG: Required<NestedConfig> = {
  propA: 'defaultA',
  propB: 100,
  deep: {
    deepProp: true,
  },
};

const DEFAULT_CONFIG: Required<TestConfig> = {
  name: 'DefaultApp',
  version: 1,
  isEnabled: false,
  nested: DEFAULT_NESTED_CONFIG,
  tags: ['default', 'tag'],
  metadata: { defaultKey: 'defaultValue' },
};

describe('applyDeepDefaults', () => {
  it('should return a deep copy of defaults when no input is provided', () => {
    const result = applyDeepDefaults(DEFAULT_CONFIG);
    expect(result).toEqual(DEFAULT_CONFIG);
    expect(result).not.toBe(DEFAULT_CONFIG); // Ensure it's a copy
    expect(result.nested).not.toBe(DEFAULT_CONFIG.nested); // Ensure nested is also a copy
    expect(result.nested.deep).not.toBe(DEFAULT_CONFIG.nested.deep);
    expect(result.tags).not.toBe(DEFAULT_CONFIG.tags);
  });

  it('should return a deep copy of defaults when input is undefined', () => {
    const result = applyDeepDefaults(DEFAULT_CONFIG, undefined);
    expect(result).toEqual(DEFAULT_CONFIG);
    expect(result).not.toBe(DEFAULT_CONFIG);
    expect(result.nested).not.toBe(DEFAULT_CONFIG.nested);
  });

  it('should return a deep copy of defaults when input is null (treated as no input)', () => {
    const result = applyDeepDefaults(DEFAULT_CONFIG, null as any);
    expect(result).toEqual(DEFAULT_CONFIG);
    expect(result).not.toBe(DEFAULT_CONFIG);
    expect(result.nested).not.toBe(DEFAULT_CONFIG.nested);
  });

  it('should merge input with defaults, input taking precedence for top-level properties', () => {
    const input: Partial<TestConfig> = {
      name: 'CustomApp',
      isEnabled: true,
    };
    const result = applyDeepDefaults(DEFAULT_CONFIG, input);
    expect(result.name).toBe('CustomApp');
    expect(result.version).toBe(DEFAULT_CONFIG.version);
    expect(result.isEnabled).toBe(true);
    expect(result.nested).toEqual(DEFAULT_CONFIG.nested);
    expect(result.nested).not.toBe(DEFAULT_CONFIG.nested); // Should be a copy from defaults
  });

  it('should deeply merge nested objects', () => {
    const input: Partial<TestConfig> = {
      nested: {
        propA: 'overriddenA',
        propB: 200,
      } as NestedConfig,
    };
    const result = applyDeepDefaults(DEFAULT_CONFIG, input);
    expect(result.name).toBe(DEFAULT_CONFIG.name);
    expect(result.nested?.propA).toBe('overriddenA');
    expect(result.nested?.propB).toBe(200);
    expect(result.nested?.deep?.deepProp).toBe(DEFAULT_NESTED_CONFIG.deep.deepProp);
  });

  it('should handle input providing a completely new nested object', () => {
    const newNested: NestedConfig = { propA: 'newA', propB: 999, deep: { deepProp: false } };
    const input: Partial<TestConfig> = {
      nested: newNested,
    };
    const result = applyDeepDefaults(DEFAULT_CONFIG, input);
    expect(result.nested).toEqual(newNested);
    expect(result.nested).not.toBe(newNested); // Should be a copy of input's nested
  });

  it('should preserve keys from input that are not in defaults', () => {
    const input = {
      name: 'CustomApp',
      extraKey: 'extraValue',
      anotherNested: { foo: 'bar' },
    };
    // Casting to any because extraKey is not in TestConfig, but the function should handle it
    const result = applyDeepDefaults(DEFAULT_CONFIG, input as any);
    expect(result.name).toBe('CustomApp');
    expect(result.version).toBe(DEFAULT_CONFIG.version);
    expect((result as any).extraKey).toBe('extraValue');
    expect((result as any).anotherNested).toEqual({ foo: 'bar' });
  });

  it('should handle arrays: input array replaces default array', () => {
    const input: Partial<TestConfig> = {
      tags: ['custom1', 'custom2'],
    };

    const result = applyDeepDefaults(DEFAULT_CONFIG, input);
    expect(result.tags).toEqual(['custom1', 'custom2']);

    if (result.tags) {
      result.tags.push('new_tag');
      expect(result.tags).toEqual(['custom1', 'custom2', 'new_tag']);
    }

    expect(input.tags).toEqual(['custom1', 'custom2']); // Input should remain unchanged
  });

  it('should use default array if input does not provide one', () => {
    const input: Partial<TestConfig> = {
      name: 'AppWithoutTags',
    };
    const result = applyDeepDefaults(DEFAULT_CONFIG, input);
    expect(result.tags).toEqual(DEFAULT_CONFIG.tags);
    expect(result.tags).not.toBe(DEFAULT_CONFIG.tags); // Should be a copy
  });

  it('should allow input to override a default object with null', () => {
    const input: Partial<TestConfig> = {
      nested: null as any, // Explicitly setting nested to null
    };
    const result = applyDeepDefaults(DEFAULT_CONFIG, input);
    expect(result.nested).toBeNull();
    expect(result.name).toBe(DEFAULT_CONFIG.name);
  });

  it('should allow input to override a default object with a primitive', () => {
    const input = {
      nested: 'notAnObjectAnymore',
    };
    // Casting to any for the test structure
    const result = applyDeepDefaults(DEFAULT_CONFIG, input as any);
    expect(result.nested).toBe('notAnObjectAnymore');
    expect(result.name).toBe(DEFAULT_CONFIG.name);
  });

  it('should not modify the original defaults object', () => {
    const defaultsCopy = JSON.parse(JSON.stringify(DEFAULT_CONFIG));
    const input: Partial<TestConfig> = { name: 'Changed' };
    applyDeepDefaults(DEFAULT_CONFIG, input);
    expect(DEFAULT_CONFIG).toEqual(defaultsCopy); // Original should be unchanged
  });

  it('should not modify the original input object', () => {
    const input: Partial<TestConfig> = { name: 'MyInput', nested: { propA: 'inputA' } };
    const inputCopy = JSON.parse(JSON.stringify(input));
    applyDeepDefaults(DEFAULT_CONFIG, input);
    expect(input).toEqual(inputCopy); // Original input should be unchanged
  });

  it('should handle deeply nested properties correctly', () => {
    const input: Partial<TestConfig> = {
      nested: {
        propA: 'overriddenA',
        deep: {
          deepProp: false,
        },
      } as NestedConfig,
    };
    const result = applyDeepDefaults(DEFAULT_CONFIG, input);
    expect(result.nested?.propA).toBe('overriddenA');
    expect(result.nested?.propB).toBe(DEFAULT_NESTED_CONFIG.propB);
    expect(result.nested?.deep?.deepProp).toBe(false);
  });

  it('should handle cases where default is null and input provides an object', () => {
    const defaultsWithNull: TestConfig = {
      ...DEFAULT_CONFIG,
      metadata: null,
    };
    const input: Partial<TestConfig> = {
      metadata: { newKey: 'newValue' },
    };
    const result = applyDeepDefaults(defaultsWithNull, input);
    expect(result.metadata).toEqual({ newKey: 'newValue' });
  });

  it('should handle cases where default is an object and input provides null for a sub-property', () => {
    const input: Partial<TestConfig> = {
      // metadata is an object in defaults
      metadata: null,
    };
    const result = applyDeepDefaults(DEFAULT_CONFIG, input);
    expect(result.metadata).toBeNull();
  });

  it('should handle input with explicit undefined for a property that is an object in defaults', () => {
    const input: Partial<TestConfig> = {
      nested: undefined,
    };
    const result = applyDeepDefaults(DEFAULT_CONFIG, input);
    // When input provides 'undefined' for a key, the default for that key should be used.
    // And that default (if an object) should be a deep copy.
    expect(result.nested).toEqual(DEFAULT_CONFIG.nested);
    expect(result.nested).not.toBe(DEFAULT_CONFIG.nested);
    expect(result.nested?.deep).not.toBe(DEFAULT_CONFIG.nested.deep);
  });

  it('should handle input with explicit undefined for a primitive property', () => {
    const input: Partial<TestConfig> = {
      version: undefined,
    };
    const result = applyDeepDefaults(DEFAULT_CONFIG, input);
    expect(result.version).toBe(DEFAULT_CONFIG.version); // Default value should be used
  });

  it('should correctly merge when input has an object and default does not for a key', () => {
    const simpleDefaults = { a: 1 };
    const inputWithObject = { b: { c: 2 } } as any;
    const result = applyDeepDefaults(simpleDefaults, inputWithObject);
    expect(result).toEqual({ a: 1, b: { c: 2 } });
    expect((result as any).b).not.toBe(inputWithObject.b); // Should be a copy
  });

  it('should handle empty default and empty input', () => {
    const result = applyDeepDefaults({}, {});
    expect(result).toEqual({});
  });

  it('should handle empty default and some input', () => {
    const input = { a: 1, b: { c: 2 } };
    const result = applyDeepDefaults({}, input as any);
    expect(result).toEqual({ a: 1, b: { c: 2 } });
    expect(result).not.toBe(input);
    expect((result as any).b).not.toBe(input.b);
  });

  it('should keep fields undefined when they are undefined in both defaults and input', () => {
    // Create defaults with only required field and one optional field defined
    const sparseDefaults: SparseConfig = {
      requiredField: 'defaultRequired',
      optionalField: 'defaultOptional',
      // anotherOptional is intentionally not defined (undefined in defaults)
    };

    // Create input that also doesn't define anotherOptional
    const sparseInput: Partial<SparseConfig> = {
      requiredField: 'inputRequired',
      // both optionalField and anotherOptional are intentionally not defined
    };

    const result = applyDeepDefaults(sparseDefaults, sparseInput);

    // Check that input took precedence for requiredField
    expect(result.requiredField).toBe('inputRequired');

    // Check that default was used for optionalField since input didn't provide it
    expect(result.optionalField).toBe('defaultOptional');

    // Check that anotherOptional remains undefined since it was undefined in both
    expect(result.anotherOptional).toBeUndefined();
    expect('anotherOptional' in result).toBe(false); // Should not even have the property
  });

  it('should not add properties that exist in neither defaults nor input', () => {
    const defaults = { a: 1, b: 2 };
    const input = { a: 10, c: 3 };

    const result = applyDeepDefaults(defaults, input as any);

    expect(result.a).toBe(10); // Input overrides default
    expect(result.b).toBe(2); // Default used since not in input
    expect((result as any).c).toBe(3); // New property from input
    expect('d' in result).toBe(false); // Property 'd' should not exist
  });
});
