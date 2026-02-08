import { describe, it, expect } from 'vitest';
import { ThorgBaseError } from './ThorgBaseError';
import { Val, ValType } from '../logging';

describe('ThorgBaseError', () => {
  describe('toJSON', () => {
    it('should use valuelessMessage instead of embedded message', () => {
      const val1 = new Val('value1', ValType.NOTE, 'description1');
      const error = new ThorgBaseError({
        message: 'Test error',
        values: [val1],
      });

      const json = error.toJSON() as any;

      expect(json.message).toBe('Test error');
      expect(json.message).not.toContain('Details:');
      expect(json.message).not.toContain('value1');
    });

    it('should include full Val objects in values array', () => {
      const val1 = new Val('test-value-1', ValType.NOTE, 'desc1', 'name1');
      const val2 = new Val({ complex: 'object' }, ValType.OBJ_USER_SPECIFIC, 'desc2');

      const error = new ThorgBaseError({
        message: 'Test error',
        values: [val1, val2],
      });

      const json = error.toJSON() as any;

      expect(json.values).toHaveLength(2);
      expect(json.values[0].value).toBe('test-value-1');
      expect(json.values[0].type).toBe('NOTE');
      expect(json.values[0].description).toBe('desc1');
      expect(json.values[0].name).toBe('name1');

      expect(json.values[1].value).toEqual({ complex: 'object' });
      expect(json.values[1].type).toBe('OBJ_USER_SPECIFIC');
    });

    it('should handle error without values', () => {
      const error = new ThorgBaseError({ message: 'Simple error' });
      const json = error.toJSON() as any;

      expect(json.message).toBe('Simple error');
      expect(json.values).toHaveLength(0);
    });

    it('should include error name', () => {
      const error = new ThorgBaseError({ message: 'Test' });
      const json = error.toJSON() as any;

      expect(json.name).toBe('ThorgBaseError');
    });

    it('should include stack trace', () => {
      const error = new ThorgBaseError({ message: 'Test' });
      const json = error.toJSON() as any;

      expect(json.stack).toBeTruthy();
      expect(json.stack).toContain('ThorgBaseError');
    });

    it('should handle cause with escaped newlines', () => {
      const cause = new Error('Cause error');
      cause.stack = 'Error: Cause\n  at line1';

      const error = new ThorgBaseError({
        message: 'Wrapper error',
        cause,
      });

      const json = error.toJSON() as any;

      expect(json.cause).toBeTruthy();
      expect(json.cause.kind).toBe('Error');
      expect(json.cause.message).toBe('Cause error');
      expect(json.cause.stack).toBe('Error: Cause\\n  at line1');
      expect(json.cause.stack).not.toContain('\n');
    });

    it('should produce valid JSON when stringified', () => {
      const error = new ThorgBaseError({
        message: 'Test error',
        values: [new Val('test', ValType.NOTE)],
      });

      const json = error.toJSON() as any;

      // Should not throw
      const jsonString = JSON.stringify(json);
      expect(jsonString).toBeTruthy();

      // Should be parseable
      const parsed = JSON.parse(jsonString);
      expect(parsed.message).toBe('Test error');
    });

    it('should escape newlines in error own stack trace', () => {
      const error = new ThorgBaseError({
        message: 'Test error',
        values: [new Val('test', ValType.NOTE)],
      });

      const json = error.toJSON() as any;

      // Stack should be present and escaped
      expect(json.stack).toBeTruthy();
      expect(json.stack).not.toContain('\n'); // No literal newlines
      expect(json.stack).toContain('\\n'); // Should have escaped newlines
    });
  });

  describe('message field behavior', () => {
    it('should keep embedded values in Error.message for debugging', () => {
      const val1 = new Val('debug-value', ValType.NOTE);
      const error = new ThorgBaseError({
        message: 'Test error',
        values: [val1],
      });

      // Error.message should have embedded values for stack traces
      expect(error.message).toContain('Details:');
      expect(error.message).toContain('debug-value');
    });

    it('should have different message and toJSON().message', () => {
      const val1 = new Val('value1', ValType.NOTE);
      const error = new ThorgBaseError({
        message: 'Test error',
        values: [val1],
      });

      // Error.message has embedded values
      expect(error.message).toContain('Details:');

      // toJSON().message is clean
      const json = error.toJSON() as any;
      expect(json.message).toBe('Test error');
      expect(json.message).not.toContain('Details:');
    });
  });
});
