import { describe, it, expect } from 'vitest';
import { EulaVersion } from './EulaVersion';

describe('EulaVersion', () => {
  describe('fromString', () => {
    it('should create version from valid YYYY-MM-DD format', () => {
      // GIVEN - valid date string
      const versionString = '2025-09-01';

      // WHEN
      const version = EulaVersion.fromString(versionString);

      // THEN
      expect(version).toBe(versionString);
    });

    it('should throw error for invalid format (missing dashes)', () => {
      // GIVEN - invalid format
      const versionString = '20250901';

      // WHEN/THEN
      expect(() => EulaVersion.fromString(versionString)).toThrow(
        /Invalid EULA version format.*Expected YYYY-MM-DD/
      );
    });

    it('should throw error for invalid format (wrong number of digits)', () => {
      // GIVEN - invalid format
      const versionString = '2025-9-1';

      // WHEN/THEN
      expect(() => EulaVersion.fromString(versionString)).toThrow(
        /Invalid EULA version format/
      );
    });

    it('should throw error for non-date string', () => {
      // GIVEN - completely wrong format
      const versionString = 'not-a-date';

      // WHEN/THEN
      expect(() => EulaVersion.fromString(versionString)).toThrow(
        /Invalid EULA version format/
      );
    });

    it('should accept edge case dates', () => {
      // GIVEN - edge dates
      const dates = ['2025-01-01', '2025-12-31', '2030-06-15'];

      // WHEN/THEN
      dates.forEach((date) => {
        expect(() => EulaVersion.fromString(date)).not.toThrow();
      });
    });
  });

  describe('toString', () => {
    it('should convert version back to string', () => {
      // GIVEN
      const versionString = '2025-09-01';
      const version = EulaVersion.fromString(versionString);

      // WHEN
      const result = EulaVersion.toString(version);

      // THEN
      expect(result).toBe(versionString);
    });
  });
});
