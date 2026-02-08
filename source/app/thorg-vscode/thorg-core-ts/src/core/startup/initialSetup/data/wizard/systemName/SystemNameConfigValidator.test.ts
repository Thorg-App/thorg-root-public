import { describe, expect, it } from 'vitest';
import { SystemNameConfigValidator } from './SystemNameConfigValidator';
import { SystemNameType } from './SYSTEM_NAME_CONFIG_CONSTANTS';

describe('SystemNameConfigValidator', () => {
  const machineNameType: SystemNameType = 'Machine Name';
  const thorgUsernameType: SystemNameType = 'Thorg Username';

  describe('empty/null value validation', () => {
    it('should reject empty string for Machine Name', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, '');
      expect(result.isValid).toBe(false);
      expect(result.message).toBe('Machine Name is required');
    });

    it('should reject empty string for Thorg Username', async () => {
      const result = SystemNameConfigValidator.checkIfValid(thorgUsernameType, '');
      expect(result.isValid).toBe(false);
      expect(result.message).toBe('Thorg Username is required');
    });
  });

  describe('minimum length validation', () => {
    it('should reject Machine Name shorter than 3 characters', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'ab');
      expect(result.isValid).toBe(false);
      expect(result.message).toBe('Machine Name must be at least 3 characters');
    });

    it('should reject Thorg Username shorter than 3 characters', async () => {
      const result = SystemNameConfigValidator.checkIfValid(thorgUsernameType, 'xy');
      expect(result.isValid).toBe(false);
      expect(result.message).toBe('Thorg Username must be at least 3 characters');
    });

    it('should accept Machine Name with exactly 3 characters', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'abc');
      expect(result.isValid).toBe(true);
    });

    it('should accept Thorg Username with exactly 3 characters', async () => {
      const result = SystemNameConfigValidator.checkIfValid(thorgUsernameType, 'xyz');
      expect(result.isValid).toBe(true);
    });
  });

  describe('maximum length validation', () => {
    it('should reject Machine Name longer than 20 characters', async () => {
      const longName = 'a'.repeat(21); // 21 characters
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, longName);
      expect(result.isValid).toBe(false);
      expect(result.message).toBe('Machine Name must be at most 20 characters');
    });

    it('should reject Thorg Username longer than 40 characters', async () => {
      const longName = 'a'.repeat(41); // 41 characters
      const result = SystemNameConfigValidator.checkIfValid(thorgUsernameType, longName);
      expect(result.isValid).toBe(false);
      expect(result.message).toBe('Thorg Username must be at most 40 characters');
    });

    it('should accept Machine Name with exactly 20 characters', async () => {
      const maxLengthName = 'a'.repeat(20);
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, maxLengthName);
      expect(result.isValid).toBe(true);
    });

    it('should accept Thorg Username with exactly 40 characters', async () => {
      const maxLengthName = 'a'.repeat(40);
      const result = SystemNameConfigValidator.checkIfValid(thorgUsernameType, maxLengthName);
      expect(result.isValid).toBe(true);
    });
  });

  describe('must start with lowercase letter rule', () => {
    it('should reject Machine Name starting with number', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, '123machine');
      expect(result.isValid).toBe(false);
      expect(result.message).toBe('Machine Name must start with a lowercase letter');
    });

    it('should reject Machine Name starting with hyphen', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, '-machine');
      expect(result.isValid).toBe(false);
      expect(result.message).toBe('Machine Name must start with a lowercase letter');
    });

    it('should reject Machine Name starting with underscore', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, '_machine');
      expect(result.isValid).toBe(false);
      expect(result.message).toBe('Machine Name must start with a lowercase letter');
    });

    it('should accept Machine Name starting with lowercase letter', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'machine');
      expect(result.isValid).toBe(true);
    });
  });

  describe('valid format with allowed characters', () => {
    it('should accept Machine Name with lowercase letters only', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'desktop');
      expect(result.isValid).toBe(true);
    });

    it('should accept Machine Name with lowercase letters and numbers', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'desktop123');
      expect(result.isValid).toBe(true);
    });

    it('should accept Machine Name with lowercase letters and hyphens', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'desktop-pc');
      expect(result.isValid).toBe(true);
    });

    it('should accept Machine Name with lowercase letters and underscores', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'desktop_pc');
      expect(result.isValid).toBe(true);
    });

    it('should accept Machine Name with all allowed characters', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'my-desktop_123');
      expect(result.isValid).toBe(true);
    });

    it('should accept Thorg Username with all allowed characters', async () => {
      const result = SystemNameConfigValidator.checkIfValid(thorgUsernameType, 'user-name_123');
      expect(result.isValid).toBe(true);
    });
  });

  describe('invalid characters including spaces', () => {
    it('should reject Machine Name with spaces and provide special message', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'my desktop');
      expect(result.isValid).toBe(false);
      expect(result.message).toContain('Machine Name cannot contain spaces.');
      expect(result.message).toContain(
        'Machine Name can only contain lowercase letters, numbers, hyphens, and underscores'
      );
      expect(result.message).toContain('Not-allowed characters: [ ]');
    });

    it('should reject Machine Name with uppercase letters (not at start)', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'myDesktop');
      expect(result.isValid).toBe(false);
      expect(result.message).toBe(
        'Machine Name can only contain lowercase letters, numbers, hyphens, and underscores. Not-allowed characters: [D]'
      );
    });

    it('should reject Machine Name starting with uppercase (fails on start rule)', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'Desktop');
      expect(result.isValid).toBe(false);
      expect(result.message).toBe('Machine Name must start with a lowercase letter');
    });

    it('should reject Machine Name with special characters', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'my@desktop');
      expect(result.isValid).toBe(false);
      expect(result.message).toContain('Not-allowed characters: [@]');
    });

    it('should reject Machine Name with multiple invalid characters', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'my@desktop!');
      expect(result.isValid).toBe(false);
      expect(result.message).toContain('Not-allowed characters: [@, !]');
    });

    it('should reject Machine Name with periods', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'my.desktop');
      expect(result.isValid).toBe(false);
      expect(result.message).toContain('Not-allowed characters: [.]');
    });

    it('should reject Thorg Username with invalid characters', async () => {
      const result = SystemNameConfigValidator.checkIfValid(thorgUsernameType, 'user@domain');
      expect(result.isValid).toBe(false);
      expect(result.message).toContain('Not-allowed characters: [@]');
    });

    it('should reject Thorg Username with emojis', async () => {
      const result = SystemNameConfigValidator.checkIfValid(thorgUsernameType, 'user123✅');
      expect(result.isValid).toBe(false);
      expect(result.message).toContain('Not-allowed characters: [✅]');
    });
  });

  describe('edge cases and boundary conditions', () => {
    it('should handle Machine Name with repeated invalid characters correctly', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'my@@desktop');
      expect(result.isValid).toBe(false);
      expect(result.message).toContain('Not-allowed characters: [@]');
      // Should not duplicate @ in the error message
      expect(result.message?.match(/@/g)?.length).toBe(1);
    });

    it('should handle mixed spaces and other invalid characters', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'my Desktop@');
      expect(result.isValid).toBe(false);
      expect(result.message).toContain('Machine Name cannot contain spaces.');
      expect(result.message).toContain('Not-allowed characters: [ , D, @]');
    });

    it('should validate realistic Machine Name examples', async () => {
      const validNames = ['popos-desktop', 'macos-laptop', 'windows-desktop-12', 'ubuntu-vm'];
      for (const name of validNames) {
        const result = SystemNameConfigValidator.checkIfValid(machineNameType, name);
        expect(result.isValid).toBe(true);
      }
    });

    it('should validate realistic Thorg Username examples', async () => {
      const validUsernames = ['john-doe', 'user_123', 'developer-name', 'test_user_long_name_here'];
      for (const username of validUsernames) {
        const result = SystemNameConfigValidator.checkIfValid(thorgUsernameType, username);
        expect(result.isValid).toBe(true);
      }
    });

    it('should handle leading space (fails on start with lowercase rule)', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, ' desktop ');
      expect(result.isValid).toBe(false);
      expect(result.message).toBe('Machine Name must start with a lowercase letter');
    });

    it('should handle trailing spaces (passes lowercase start but fails on invalid chars)', async () => {
      const result = SystemNameConfigValidator.checkIfValid(machineNameType, 'desktop ');
      expect(result.isValid).toBe(false);
      expect(result.message).toContain('Machine Name cannot contain spaces.');
      expect(result.message).toContain('Not-allowed characters: [ ]');
    });

    it('should properly handle names that are exactly at length boundaries', async () => {
      // Test exactly 3 characters (minimum)
      const minResult = SystemNameConfigValidator.checkIfValid(machineNameType, 'abc');
      expect(minResult.isValid).toBe(true);

      // Test exactly 20 characters (maximum for Machine Name)
      const maxResult = SystemNameConfigValidator.checkIfValid(machineNameType, 'abcdefghij1234567890');
      expect(maxResult.isValid).toBe(true);
    });
  });
});
