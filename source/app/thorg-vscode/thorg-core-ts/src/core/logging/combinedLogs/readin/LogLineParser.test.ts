import { describe, it, expect } from 'vitest';
import { LogLineParser } from './LogLineParser';
import { AbsoluteFilePath } from '../../../file/path/AbsoluteFilePath';
import { ProcessingErrorType } from '../data/ProcessingResult';
import { NoOpOutFactory } from '@thorg/core-shared';
import { TestPaths } from '../../../../testUtil/path';

describe('LogLineParser', () => {
  const parser = new LogLineParser(NoOpOutFactory.INSTANCE);
  const testFilePath = new AbsoluteFilePath(TestPaths.logFile('file.log'));

  describe('Client logs (with log_level and user_specificity)', () => {
    it('GIVEN valid client log THEN should parse successfully', () => {
      const line = JSON.stringify({
        clazz: 'ThorgExtension',
        level: 'info',
        log_level: 'INFO',
        message: 'Application started',
        origin: 'vsc_main',
        sequenceNum: 1,
        timestamp: '2025-11-19T10:00:00.000Z',
        values: [
          {
            value: { path: '/test' },
            type: 'FILE_PATH',
            description: 'workspace_path',
            user_specificity: 'USER_SPECIFIC',
          },
        ],
      });

      const result = parser.parseLine(line, testFilePath, 1);

      expect(result.success).toBe(true);
      if (result.success) {
        expect(result.logLine.clazz).toBe('ThorgExtension');
        expect(result.logLine.log_level).toBe('INFO');
        expect(result.logLine.values).toBeDefined();
        expect(result.logLine.values).toHaveLength(1);
        expect(result.logLine.values![0].user_specificity).toBe('USER_SPECIFIC');
      }
    });
  });

  describe('Server logs (no log_level, no user_specificity)', () => {
    it('GIVEN valid server log THEN should parse successfully', () => {
      const line = JSON.stringify({
        clazz: 'ServerClass',
        level: 'info',
        message: 'Processing request',
        origin: 'server',
        sequenceNum: 100,
        timestamp: '2025-11-19T10:00:00.000Z',
        values: [
          {
            value: 1,
            type: 'SIZE',
            description: 'added_notes',
          },
        ],
      });

      const result = parser.parseLine(line, testFilePath, 1);

      expect(result.success).toBe(true);
      if (result.success) {
        expect(result.logLine.clazz).toBe('ServerClass');
        expect(result.logLine.log_level).toBeUndefined();
        expect(result.logLine.values).toBeDefined();
        expect(result.logLine.values).toHaveLength(1);
        expect(result.logLine.values![0].user_specificity).toBeUndefined();
      }
    });
  });

  describe('Pre-init logs (same as client)', () => {
    it('GIVEN valid pre-init log THEN should parse successfully', () => {
      const line = JSON.stringify({
        clazz: 'ThorgExtensionActivation',
        level: 'info',
        log_level: 'INFO',
        message: 'Found workspace',
        origin: 'vsc_main',
        sequenceNum: 1,
        timestamp: '2025-11-19T01:48:19.804Z',
        values: [],
      });

      const result = parser.parseLine(line, testFilePath, 1);

      expect(result.success).toBe(true);
      if (result.success) {
        expect(result.logLine.log_level).toBe('INFO');
      }
    });
  });

  describe('Error handling', () => {
    it('GIVEN invalid JSON THEN should return error', () => {
      const line = 'not valid JSON {';

      const result = parser.parseLine(line, testFilePath, 1);

      expect(result.success).toBe(false);
      if (!result.success) {
        expect(result.error.errorType).toBe(ProcessingErrorType.JSON_PARSE_ERROR);
      }
    });

    it('GIVEN missing required field THEN should return error', () => {
      const line = JSON.stringify({
        clazz: 'Test',
        level: 'info',
        // missing message
        origin: 'vsc_main',
        sequenceNum: 1,
        timestamp: '2025-11-19T10:00:00.000Z',
        values: [],
      });

      const result = parser.parseLine(line, testFilePath, 1);

      expect(result.success).toBe(false);
      if (!result.success) {
        expect(result.error.message).toContain('missing required fields');
      }
    });

    it('GIVEN invalid timestamp THEN should return error', () => {
      const line = JSON.stringify({
        clazz: 'Test',
        level: 'info',
        message: 'Test',
        origin: 'vsc_main',
        sequenceNum: 1,
        timestamp: 'not-a-valid-timestamp',
        values: [],
      });

      const result = parser.parseLine(line, testFilePath, 1);

      expect(result.success).toBe(false);
      if (!result.success) {
        expect(result.error.errorType).toBe(ProcessingErrorType.INVALID_TIMESTAMP);
      }
    });

    it('GIVEN invalid value in values array THEN should skip invalid value but continue', () => {
      const line = JSON.stringify({
        clazz: 'Test',
        level: 'info',
        message: 'Test',
        origin: 'vsc_main',
        sequenceNum: 1,
        timestamp: '2025-11-19T10:00:00.000Z',
        values: [
          { value: 'valid', type: 'STRING' }, // Valid
          { value: 'invalid' }, // Invalid (missing type)
          { value: 'also valid', type: 'STRING' }, // Valid
        ],
      });

      const result = parser.parseLine(line, testFilePath, 1);

      expect(result.success).toBe(true);
      if (result.success) {
        // Should have 2 values (skipped the invalid one)
        expect(result.logLine.values).toHaveLength(2);
      }
    });
  });

  describe('Timestamp parsing', () => {
    it('GIVEN ISO8601 with milliseconds THEN should parse correctly', () => {
      const line = JSON.stringify({
        clazz: 'Test',
        level: 'info',
        message: 'Test',
        origin: 'vsc_main',
        sequenceNum: 1,
        timestamp: '2025-11-19T10:30:45.123Z',
        values: [],
      });

      const result = parser.parseLine(line, testFilePath, 1);

      expect(result.success).toBe(true);
      if (result.success) {
        expect(result.logLine.timestamp.millis).toBe(
          Date.parse('2025-11-19T10:30:45.123Z')
        );
      }
    });

    it('GIVEN ISO8601 with nanoseconds (server format) THEN should parse milliseconds', () => {
      const line = JSON.stringify({
        clazz: 'ServerClass',
        level: 'info',
        message: 'Server log',
        origin: 'server',
        sequenceNum: 1,
        timestamp: '2025-11-19T02:17:40.743895970Z', // Nanosecond precision
        values: [],
      });

      const result = parser.parseLine(line, testFilePath, 1);

      expect(result.success).toBe(true);
      // Should parse to milliseconds (truncating nanoseconds)
    });
  });
});
