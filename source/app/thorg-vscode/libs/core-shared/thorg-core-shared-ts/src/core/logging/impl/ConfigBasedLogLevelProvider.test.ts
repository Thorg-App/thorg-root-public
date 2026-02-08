import { describe, it, expect } from 'vitest';
import { ConfigBasedLogLevelProvider } from './ConfigBasedLogLevelProvider';
import { LogLevel } from '../data/LogLevel';

describe('ConfigBasedLogLevelProvider', () => {
  describe('shouldWeLog', () => {
    it('should filter based on configured level', () => {
      // GIVEN: Provider configured with INFO level
      const provider = new ConfigBasedLogLevelProvider(LogLevel.INFO);

      // WHEN: Checking various log levels
      // THEN: INFO and above allowed, below filtered
      expect(provider.shouldWeLog(LogLevel.ERROR, 'TestClass')).toBe(true);
      expect(provider.shouldWeLog(LogLevel.WARN, 'TestClass')).toBe(true);
      expect(provider.shouldWeLog(LogLevel.DATA_ERROR, 'TestClass')).toBe(true);
      expect(provider.shouldWeLog(LogLevel.INFO, 'TestClass')).toBe(true);
      expect(provider.shouldWeLog(LogLevel.DEBUG, 'TestClass')).toBe(false);
      expect(provider.shouldWeLog(LogLevel.TRACE, 'TestClass')).toBe(false);
    });

    it('should work with ERROR configured level', () => {
      // GIVEN: Provider configured with ERROR level (most restrictive)
      const provider = new ConfigBasedLogLevelProvider(LogLevel.ERROR);

      // WHEN: Checking various log levels
      // THEN: Only ERROR allowed
      expect(provider.shouldWeLog(LogLevel.ERROR, 'TestClass')).toBe(true);
      expect(provider.shouldWeLog(LogLevel.WARN, 'TestClass')).toBe(false);
      expect(provider.shouldWeLog(LogLevel.INFO, 'TestClass')).toBe(false);
    });

    it('should work with TRACE configured level', () => {
      // GIVEN: Provider configured with TRACE level (most permissive)
      const provider = new ConfigBasedLogLevelProvider(LogLevel.TRACE);

      // WHEN: Checking all log levels
      // THEN: All allowed
      expect(provider.shouldWeLog(LogLevel.ERROR, 'TestClass')).toBe(true);
      expect(provider.shouldWeLog(LogLevel.WARN, 'TestClass')).toBe(true);
      expect(provider.shouldWeLog(LogLevel.DATA_ERROR, 'TestClass')).toBe(true);
      expect(provider.shouldWeLog(LogLevel.INFO, 'TestClass')).toBe(true);
      expect(provider.shouldWeLog(LogLevel.DEBUG, 'TestClass')).toBe(true);
      expect(provider.shouldWeLog(LogLevel.TRACE, 'TestClass')).toBe(true);
    });

    it('should not depend on className for filtering', () => {
      // GIVEN: Provider configured with INFO level
      const provider = new ConfigBasedLogLevelProvider(LogLevel.INFO);

      // WHEN: Checking same level with different class names
      // THEN: Result is the same (className not used for filtering)
      expect(provider.shouldWeLog(LogLevel.DEBUG, 'ClassA')).toBe(false);
      expect(provider.shouldWeLog(LogLevel.DEBUG, 'ClassB')).toBe(false);
      expect(provider.shouldWeLog(LogLevel.INFO, 'ClassA')).toBe(true);
      expect(provider.shouldWeLog(LogLevel.INFO, 'ClassB')).toBe(true);
    });
  });

  describe('getConfiguredLevel', () => {
    it('should return the configured level', () => {
      // GIVEN: Provider configured with DEBUG level
      const provider = new ConfigBasedLogLevelProvider(LogLevel.DEBUG);

      // WHEN: Getting configured level
      // THEN: Returns DEBUG
      expect(provider.getConfiguredLevel()).toBe(LogLevel.DEBUG);
    });
  });
});
