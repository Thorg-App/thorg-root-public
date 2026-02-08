import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import { EnvUtil } from './EnvUtil';

describe('EnvUtil', () => {
  describe('envOrThrow', () => {
    beforeEach(() => {
      process.env['TEST_VAR'] = 'test_value';
    });

    afterEach(() => {
      delete process.env['TEST_VAR'];
    });

    it('should return environment variable when it exists', () => {
      // Act
      const result = EnvUtil.envOrThrow('TEST_VAR');

      // Assert
      expect(result).toBe('test_value');
    });

    it('should throw error when environment variable does not exist', () => {
      // Act & Assert
      expect(() => EnvUtil.envOrThrow('NON_EXISTENT_VAR')).toThrow(
        'Environment variable [NON_EXISTENT_VAR] is not set.'
      );
    });
  });

  describe('envOrNull', () => {
    beforeEach(() => {
      process.env['TEST_VAR'] = 'test_value';
    });

    afterEach(() => {
      delete process.env['TEST_VAR'];
    });

    it('should return environment variable when it exists', () => {
      // Act
      const result = EnvUtil.envOrNull('TEST_VAR');

      // Assert
      expect(result).toBe('test_value');
    });

    it('should return null when environment variable does not exist', () => {
      // Act
      const result = EnvUtil.envOrNull('NON_EXISTENT_VAR');

      // Assert
      expect(result).toBeNull();
    });
  });

  describe('shouldSkipServerShutdownOnStartup', () => {
    afterEach(() => {
      delete process.env['THORG_DEV_DONT_STOP_SERVER_ON_STARTUP'];
    });

    it('should return true when env var is set to "true"', () => {
      // Arrange
      process.env['THORG_DEV_DONT_STOP_SERVER_ON_STARTUP'] = 'true';

      // Act
      const result = EnvUtil.shouldSkipServerShutdownOnStartup();

      // Assert
      expect(result).toBe(true);
    });

    it('should return true when env var is set to "TRUE" (case insensitive)', () => {
      // Arrange
      process.env['THORG_DEV_DONT_STOP_SERVER_ON_STARTUP'] = 'TRUE';

      // Act
      const result = EnvUtil.shouldSkipServerShutdownOnStartup();

      // Assert
      expect(result).toBe(true);
    });

    it('should return true when env var is set to "TrUe" (mixed case)', () => {
      // Arrange
      process.env['THORG_DEV_DONT_STOP_SERVER_ON_STARTUP'] = 'TrUe';

      // Act
      const result = EnvUtil.shouldSkipServerShutdownOnStartup();

      // Assert
      expect(result).toBe(true);
    });

    it('should return false when env var is set to "false"', () => {
      // Arrange
      process.env['THORG_DEV_DONT_STOP_SERVER_ON_STARTUP'] = 'false';

      // Act
      const result = EnvUtil.shouldSkipServerShutdownOnStartup();

      // Assert
      expect(result).toBe(false);
    });

    it('should return false when env var is not set', () => {
      // Act
      const result = EnvUtil.shouldSkipServerShutdownOnStartup();

      // Assert
      expect(result).toBe(false);
    });

    it('should return false when env var is set to some other value', () => {
      // Arrange
      process.env['THORG_DEV_DONT_STOP_SERVER_ON_STARTUP'] = 'yes';

      // Act
      const result = EnvUtil.shouldSkipServerShutdownOnStartup();

      // Assert
      expect(result).toBe(false);
    });

    it('should return false when env var is an empty string', () => {
      // Arrange
      process.env['THORG_DEV_DONT_STOP_SERVER_ON_STARTUP'] = '';

      // Act
      const result = EnvUtil.shouldSkipServerShutdownOnStartup();

      // Assert
      expect(result).toBe(false);
    });
  });
});
