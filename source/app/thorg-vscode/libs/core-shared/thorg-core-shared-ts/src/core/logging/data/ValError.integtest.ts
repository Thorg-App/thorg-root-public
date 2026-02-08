import { describe, it, expect } from 'vitest';
import { ThorgBaseError } from '../../exception/ThorgBaseError';
import { Val, ValType, LogEntryFactory, ClientLogOrigin, ValError } from '../data';
import { LogLevel } from './LogLevel';

describe('Error Logging Integration', () => {
  it('should produce valid JSONL for ThorgBaseError with values', () => {
    const factory = new LogEntryFactory(ClientLogOrigin.TESTS);

    const error = new ThorgBaseError({
      message: 'Test operation failed',
      values: [
        new Val('file.txt', ValType.FILE_PATH, 'affected file'),
        new Val(42, ValType.COUNT, 'line number'),
      ],
    });

    const logEntry = factory.createLogEntry({
      logLevel: LogLevel.ERROR,
      className: 'TestClass',
      message: 'An error occurred',
      values: [new ValError(error)],
    });

    // Should stringify without errors (valid JSON)
    const jsonString = JSON.stringify(logEntry);
    expect(jsonString).toBeTruthy();

    // Should not contain literal newlines (valid JSONL)
    expect(jsonString).not.toContain('\n'); // No actual newline characters

    // Should be parseable
    const parsed = JSON.parse(jsonString);
    expect(parsed.values[0].value.message).toBe('Test operation failed');
    expect(parsed.values[0].value.values).toHaveLength(2);
  });

  it('should separate message from values in logged errors', () => {
    const factory = new LogEntryFactory(ClientLogOrigin.TESTS);

    const error = new ThorgBaseError({
      message: 'Operation failed',
      values: [new Val('secret-data', ValType.NOTE)],
    });

    const logEntry = factory.createLogEntry({
      logLevel: LogLevel.ERROR,
      className: 'TestClass',
      message: 'Error occurred',
      values: [new ValError(error)],
    });

    const parsed = JSON.parse(JSON.stringify(logEntry));
    const errorValue = parsed.values[0].value;

    // Message should be clean
    expect(errorValue.message).toBe('Operation failed');
    expect(errorValue.message).not.toContain('Details:');
    expect(errorValue.message).not.toContain('secret-data');

    // Values should be available separately
    expect(errorValue.values).toHaveLength(1);
    expect(errorValue.values[0].value).toBe('secret-data');
  });
});
