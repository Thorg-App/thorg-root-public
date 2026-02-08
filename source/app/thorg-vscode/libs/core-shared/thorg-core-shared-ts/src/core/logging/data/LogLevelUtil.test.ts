import { describe, it, expect } from 'vitest';
import { getLogLevelSeverity, shouldLogAtLevel } from './LogLevelUtil';
import { LogLevel } from './LogLevel';

describe('LogLevelUtil', () => {
  describe('getLogLevelSeverity', () => {
    it('should recognize all LogLevel enum values', () => {
      // GIVEN: All LogLevel enum values
      // WHEN: Getting severity for each
      // THEN: None should return -1 (unrecognized)
      const allLogLevels = Object.values(LogLevel);
      for (const level of allLogLevels) {
        expect(getLogLevelSeverity(level)).toBeGreaterThanOrEqual(0);
      }
    });

    it('should have increasing severity', () => {
      // GIVEN: Consecutive log levels
      // WHEN: Comparing severities
      // THEN: Each level is more severe than previous
      expect(getLogLevelSeverity(LogLevel.DEBUG)).toBeGreaterThan(getLogLevelSeverity(LogLevel.TRACE));
      expect(getLogLevelSeverity(LogLevel.INFO)).toBeGreaterThan(getLogLevelSeverity(LogLevel.DEBUG));
      expect(getLogLevelSeverity(LogLevel.INFO_HIGHLIGHT)).toBeGreaterThan(getLogLevelSeverity(LogLevel.INFO));
      expect(getLogLevelSeverity(LogLevel.DATA_ERROR)).toBeGreaterThan(getLogLevelSeverity(LogLevel.INFO_HIGHLIGHT));
      expect(getLogLevelSeverity(LogLevel.WARN)).toBeGreaterThan(getLogLevelSeverity(LogLevel.DATA_ERROR));
      expect(getLogLevelSeverity(LogLevel.ERROR)).toBeGreaterThan(getLogLevelSeverity(LogLevel.WARN));
    });
  });

  describe('shouldLogAtLevel', () => {
    describe('when configured level is INFO', () => {
      it('should allow INFO and above', () => {
        // GIVEN: Configured level is INFO
        const configuredLevel = LogLevel.INFO;

        // WHEN: Checking various message levels
        // THEN: INFO and above are allowed
        expect(shouldLogAtLevel(LogLevel.ERROR, configuredLevel)).toBe(true);
        expect(shouldLogAtLevel(LogLevel.WARN, configuredLevel)).toBe(true);
        expect(shouldLogAtLevel(LogLevel.DATA_ERROR, configuredLevel)).toBe(true);
        expect(shouldLogAtLevel(LogLevel.INFO, configuredLevel)).toBe(true);
      });

      it('should filter DEBUG and TRACE', () => {
        // GIVEN: Configured level is INFO
        const configuredLevel = LogLevel.INFO;

        // WHEN: Checking lower levels
        // THEN: They are filtered
        expect(shouldLogAtLevel(LogLevel.DEBUG, configuredLevel)).toBe(false);
        expect(shouldLogAtLevel(LogLevel.TRACE, configuredLevel)).toBe(false);
      });
    });

    describe('when configured level is ERROR', () => {
      it('should only allow ERROR', () => {
        // GIVEN: Configured level is ERROR
        const configuredLevel = LogLevel.ERROR;

        // WHEN: Checking various message levels
        // THEN: Only ERROR is allowed
        expect(shouldLogAtLevel(LogLevel.ERROR, configuredLevel)).toBe(true);
        expect(shouldLogAtLevel(LogLevel.WARN, configuredLevel)).toBe(false);
        expect(shouldLogAtLevel(LogLevel.DATA_ERROR, configuredLevel)).toBe(false);
        expect(shouldLogAtLevel(LogLevel.INFO, configuredLevel)).toBe(false);
        expect(shouldLogAtLevel(LogLevel.DEBUG, configuredLevel)).toBe(false);
        expect(shouldLogAtLevel(LogLevel.TRACE, configuredLevel)).toBe(false);
      });
    });

    describe('when configured level is TRACE', () => {
      it('should allow all levels', () => {
        // GIVEN: Configured level is TRACE (most permissive)
        const configuredLevel = LogLevel.TRACE;

        // WHEN: Checking all message levels
        // THEN: All are allowed
        expect(shouldLogAtLevel(LogLevel.ERROR, configuredLevel)).toBe(true);
        expect(shouldLogAtLevel(LogLevel.WARN, configuredLevel)).toBe(true);
        expect(shouldLogAtLevel(LogLevel.DATA_ERROR, configuredLevel)).toBe(true);
        expect(shouldLogAtLevel(LogLevel.INFO, configuredLevel)).toBe(true);
        expect(shouldLogAtLevel(LogLevel.DEBUG, configuredLevel)).toBe(true);
        expect(shouldLogAtLevel(LogLevel.TRACE, configuredLevel)).toBe(true);
      });
    });

    describe('boundary cases', () => {
      it('should allow log when message level equals configured level', () => {
        // GIVEN: Message level equals configured level
        // WHEN: Checking each level
        // THEN: Each level allows itself
        expect(shouldLogAtLevel(LogLevel.ERROR, LogLevel.ERROR)).toBe(true);
        expect(shouldLogAtLevel(LogLevel.WARN, LogLevel.WARN)).toBe(true);
        expect(shouldLogAtLevel(LogLevel.DATA_ERROR, LogLevel.DATA_ERROR)).toBe(true);
        expect(shouldLogAtLevel(LogLevel.INFO_HIGHLIGHT, LogLevel.INFO_HIGHLIGHT)).toBe(true);
        expect(shouldLogAtLevel(LogLevel.INFO, LogLevel.INFO)).toBe(true);
        expect(shouldLogAtLevel(LogLevel.DEBUG, LogLevel.DEBUG)).toBe(true);
        expect(shouldLogAtLevel(LogLevel.TRACE, LogLevel.TRACE)).toBe(true);
      });
    });
  });
});
