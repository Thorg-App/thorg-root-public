import { describe, it, expect } from 'vitest';
import { ValError } from './ValError';

describe('ValError', () => {
  describe('toJson with Error objects', () => {
    it('should escape newlines in stack trace', () => {
      const error = new Error('Test error');
      // Simulate multiline stack trace
      error.stack = 'Error: Test error\n  at func1 (file.ts:10)\n  at func2 (file.ts:20)';

      const valError = new ValError(error);
      const serialized = valError.toJson();

      expect(serialized.value.stack).toBe('Error: Test error\\n  at func1 (file.ts:10)\\n  at func2 (file.ts:20)');
      expect(serialized.value.stack).not.toContain('\n');
    });

    it('should handle error without stack trace', () => {
      const error = new Error('Test error');
      error.stack = undefined;

      const valError = new ValError(error);
      const serialized = valError.toJson();

      expect(serialized.value.stack).toBeUndefined();
    });

    it('should preserve error name and message', () => {
      const error = new Error('Test message');
      error.name = 'CustomError';

      const valError = new ValError(error);
      const serialized = valError.toJson();

      expect(serialized.value.name).toBe('CustomError');
      expect(serialized.value.message).toBe('Test message');
    });

    it('should have correct ValType', () => {
      const error = new Error('Test');
      const valError = new ValError(error);
      const serialized = valError.toJson();

      expect(serialized.type).toBe('ERROR_TS');
    });
  });

  describe('toJson with non-Error objects', () => {
    it('should handle null', () => {
      const valError = new ValError(null);
      const serialized = valError.toJson();

      expect(serialized.value).toBe('null');
    });

    it('should handle undefined', () => {
      const valError = new ValError(undefined);
      const serialized = valError.toJson();

      expect(serialized.value).toBe('undefined');
    });

    it('should handle plain object', () => {
      const obj = { key: 'value' };
      const valError = new ValError(obj);
      const serialized = valError.toJson();

      expect(serialized.value).toContain('Non-Error object thrown');
      expect(serialized.value).toContain('{"key":"value"}');
    });

    it('should handle primitives', () => {
      const valError = new ValError('string error');
      const serialized = valError.toJson();

      expect(serialized.value).toBe('string error');
    });
  });

  describe('toUserString', () => {
    it('should return stringified JSON', () => {
      const error = new Error('Test');
      const valError = new ValError(error);
      const jsonObj = valError.toJson();

      expect(valError.toUserString()).toBe(JSON.stringify(jsonObj));
    });
  });

  describe('JSONL validity', () => {
    it('should produce valid JSON when stringified', () => {
      const error = new Error('Test error');
      error.stack = 'Error: Test\n  at line1\n  at line2';

      const valError = new ValError(error);
      const serialized = valError.toJson();

      // Should not throw
      const jsonString = JSON.stringify(serialized);
      expect(jsonString).toBeTruthy();

      // Should be parseable back
      const parsed = JSON.parse(jsonString);
      expect(parsed.value.stack).toBe('Error: Test\\n  at line1\\n  at line2');
    });
  });
});
