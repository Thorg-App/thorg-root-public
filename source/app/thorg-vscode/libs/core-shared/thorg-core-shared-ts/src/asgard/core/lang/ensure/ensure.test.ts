import { describe, it, expect } from 'vitest';
import { ensure } from './ensure';

describe('ensure', () => {
  describe('when value is valid', () => {
    it('should return the value when given a non-null, non-undefined value', () => {
      // GIVEN
      const value = 'test';

      // WHEN
      const result = ensure(value);

      // THEN
      expect(result).toBe('test');
    });

    it('should return the value when given a number', () => {
      // GIVEN
      const value = 42;

      // WHEN
      const result = ensure(value);

      // THEN
      expect(result).toBe(42);
    });

    it('should return the value when given a boolean', () => {
      // GIVEN
      const value = true;

      // WHEN
      const result = ensure(value);

      // THEN
      expect(result).toBe(true);
    });

    it('should return the value when given an object', () => {
      // GIVEN
      const value = { key: 'value' };

      // WHEN
      const result = ensure(value);

      // THEN
      expect(result).toBe(value);
    });

    it('should return the value when given an array', () => {
      // GIVEN
      const value = [1, 2, 3];

      // WHEN
      const result = ensure(value);

      // THEN
      expect(result).toBe(value);
    });

    it('should return the value when given zero', () => {
      // GIVEN
      const value = 0;

      // WHEN
      const result = ensure(value);

      // THEN
      expect(result).toBe(0);
    });

    it('should return the value when given empty string', () => {
      // GIVEN
      const value = '';

      // WHEN
      const result = ensure(value);

      // THEN
      expect(result).toBe('');
    });

    it('should return the value when given false', () => {
      // GIVEN
      const value = false;

      // WHEN
      const result = ensure(value);

      // THEN
      expect(result).toBe(false);
    });
  });

  describe('when value is undefined', () => {
    it('should throw error with default message when value is undefined and no name provided', () => {
      // GIVEN
      const value = undefined;

      // WHEN / THEN
      expect(() => ensure(value)).toThrow('Value is required but was undefined');
    });

    it('should throw error with custom name when value is undefined and name provided', () => {
      // GIVEN
      const value = undefined;
      const name = 'customField';

      // WHEN / THEN
      expect(() => ensure(value, name)).toThrow('customField is required but was undefined');
    });
  });

  describe('when value is null', () => {
    it('should throw error with default message when value is null and no name provided', () => {
      // GIVEN
      const value = null;

      // WHEN / THEN
      expect(() => ensure(value)).toThrow('Value is required but was null');
    });

    it('should throw error with custom name when value is null and name provided', () => {
      // GIVEN
      const value = null;
      const name = 'customField';

      // WHEN / THEN
      expect(() => ensure(value, name)).toThrow('customField is required but was null');
    });
  });

  describe('type safety', () => {
    it('should preserve type information for valid values', () => {
      // GIVEN
      const stringValue: string | null = 'test';
      const numberValue: number | undefined = 42;

      // WHEN
      const ensuredString = ensure(stringValue);
      const ensuredNumber = ensure(numberValue);

      // THEN
      // TypeScript should infer these as string and number respectively
      expect(typeof ensuredString).toBe('string');
      expect(typeof ensuredNumber).toBe('number');
      expect(ensuredString).toBe('test');
      expect(ensuredNumber).toBe(42);
    });
  });
});
