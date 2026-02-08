import { describe, it, expect } from 'vitest';
import {
  hasRequiredLogLineFields,
  type ReadInLogLine,
} from './ReadInLogLine';
import { EpochMillis } from '../../data/EpochMillis';

describe('ReadInLogLine', () => {
  describe('hasRequiredLogLineFields', () => {
    it('GIVEN valid log line structure THEN should return true', () => {
      const valid = {
        clazz: 'TestClass',
        level: 'info',
        message: 'Test message',
        origin: 'vsc_main',
        sequenceNum: 1,
        timestamp: '2025-11-19T00:00:00.000Z',
        values: [],
      };

      expect(hasRequiredLogLineFields(valid)).toBe(true);
    });

    it('GIVEN missing required field THEN should return false', () => {
      const missing = {
        clazz: 'TestClass',
        level: 'info',
        // missing message
        origin: 'vsc_main',
        sequenceNum: 1,
        timestamp: '2025-11-19T00:00:00.000Z',
        values: [],
      };

      expect(hasRequiredLogLineFields(missing)).toBe(false);
    });

    it('GIVEN wrong type for field THEN should return false', () => {
      const wrongType = {
        clazz: 'TestClass',
        level: 'info',
        message: 'Test',
        origin: 'vsc_main',
        sequenceNum: '1', // Should be number
        timestamp: '2025-11-19T00:00:00.000Z',
        values: [],
      };

      expect(hasRequiredLogLineFields(wrongType)).toBe(false);
    });

    it('GIVEN null THEN should return false', () => {
      expect(hasRequiredLogLineFields(null)).toBe(false);
    });

    it('GIVEN non-array values THEN should return false', () => {
      const invalidValues = {
        clazz: 'TestClass',
        level: 'info',
        message: 'Test',
        origin: 'vsc_main',
        sequenceNum: 1,
        timestamp: '2025-11-19T00:00:00.000Z',
        values: 'not an array',
      };

      expect(hasRequiredLogLineFields(invalidValues)).toBe(false);
    });

    it('GIVEN log with optional log_level THEN should still validate required fields', () => {
      const withLogLevel = {
        clazz: 'TestClass',
        level: 'info',
        log_level: 'INFO',
        message: 'Test',
        origin: 'vsc_main',
        sequenceNum: 1,
        timestamp: '2025-11-19T00:00:00.000Z',
        values: [],
      };

      expect(hasRequiredLogLineFields(withLogLevel)).toBe(true);
    });

    it('GIVEN log without values field THEN should return true (values is optional)', () => {
      const withoutValues = {
        clazz: 'TestClass',
        level: 'info',
        message: 'Test',
        origin: 'vsc_main',
        sequenceNum: 1,
        timestamp: '2025-11-19T00:00:00.000Z',
        // values field omitted
      };

      expect(hasRequiredLogLineFields(withoutValues)).toBe(true);
    });
  });

  describe('ReadInLogLine type', () => {
    it('GIVEN client log line THEN should have all required and optional fields', () => {
      const clientLine: ReadInLogLine = {
        timestamp: EpochMillis.now(),
        clazz: 'ThorgExtension',
        level: 'info',
        log_level: 'INFO', // Optional field present
        message: 'Application started',
        origin: 'vsc_main',
        sequenceNum: 1,
        values: [],
      };

      expect(clientLine.timestamp).toBeDefined();
      expect(clientLine.log_level).toBe('INFO');
    });

    it('GIVEN server log line THEN should have only required fields', () => {
      const serverLine: ReadInLogLine = {
        timestamp: EpochMillis.now(),
        clazz: 'ServerClass',
        level: 'info',
        // log_level is undefined (optional)
        message: 'Server processing',
        origin: 'server',
        sequenceNum: 1,
        values: [],
      };

      expect(serverLine.timestamp).toBeDefined();
      expect(serverLine.log_level).toBeUndefined();
    });
  });
});
