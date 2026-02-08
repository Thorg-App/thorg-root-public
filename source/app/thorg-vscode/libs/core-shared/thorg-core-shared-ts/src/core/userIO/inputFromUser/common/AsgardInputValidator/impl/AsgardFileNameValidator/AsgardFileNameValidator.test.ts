import { describe, it, expect } from 'vitest';
import { AsgardFileNameValidator } from './AsgardFileNameValidator';

describe('AsgardFileNameValidator', () => {
  const validator = new AsgardFileNameValidator();

  describe('validate', () => {
    describe('GIVEN empty string', () => {
      it('THEN returns invalid with appropriate message', async () => {
        const result = await validator.validate('');
        expect(result.isValid).toBe(false);
        expect(result.message).toBe('Vault name cannot be empty');
      });
    });

    describe('GIVEN whitespace only', () => {
      it('THEN returns invalid with empty message', async () => {
        const result = await validator.validate('   ');
        expect(result.isValid).toBe(false);
        expect(result.message).toBe('Vault name cannot be empty');
      });
    });

    describe('GIVEN valid name (alphanumeric)', () => {
      it('THEN returns valid', async () => {
        const result = await validator.validate('my-vault-123');
        expect(result.isValid).toBe(true);
        expect(result.message).toBeUndefined();
      });
    });

    describe('GIVEN valid name with underscores', () => {
      it('THEN returns valid', async () => {
        const result = await validator.validate('my_vault_name');
        expect(result.isValid).toBe(true);
      });
    });

    describe('GIVEN valid name with dots', () => {
      it('THEN returns valid', async () => {
        const result = await validator.validate('my.vault.name');
        expect(result.isValid).toBe(true);
      });
    });

    describe('GIVEN name with spaces', () => {
      it('THEN returns invalid with appropriate message', async () => {
        const result = await validator.validate('my vault');
        expect(result.isValid).toBe(false);
        expect(result.message).toBe('Vault name cannot contain spaces');
      });
    });

    describe('GIVEN name with leading/trailing spaces', () => {
      it('THEN returns valid after trimming if no internal spaces', async () => {
        const result = await validator.validate('  valid-name  ');
        expect(result.isValid).toBe(true);
        expect(result.value).toBe('valid-name');
      });
    });

    describe('GIVEN name with special characters', () => {
      const specialChars = ['<', '>', ':', '"', '/', '\\', '|', '?', '*'];

      specialChars.forEach((char) => {
        it(`THEN returns invalid for character '${char}'`, async () => {
          const result = await validator.validate(`name${char}test`);
          expect(result.isValid).toBe(false);
          expect(result.message).toContain('Vault name cannot contain');
        });
      });
    });

    describe('GIVEN Windows reserved names', () => {
      const reservedNames = ['CON', 'PRN', 'AUX', 'NUL', 'COM1', 'COM9', 'LPT1', 'LPT9'];

      reservedNames.forEach((name) => {
        it(`THEN returns invalid for '${name}'`, async () => {
          const result = await validator.validate(name);
          expect(result.isValid).toBe(false);
          expect(result.message).toContain('is a reserved system name');
        });

        it(`THEN returns invalid for lowercase '${name.toLowerCase()}'`, async () => {
          const result = await validator.validate(name.toLowerCase());
          expect(result.isValid).toBe(false);
          expect(result.message).toContain('is a reserved system name');
        });
      });
    });

    describe('GIVEN excessively long name', () => {
      it('THEN returns invalid with appropriate message', async () => {
        const longName = 'a'.repeat(256);
        const result = await validator.validate(longName);
        expect(result.isValid).toBe(false);
        expect(result.message).toBe('Vault name cannot exceed 255 characters');
      });
    });

    describe('GIVEN name at exactly max length', () => {
      it('THEN returns valid', async () => {
        const maxLengthName = 'a'.repeat(255);
        const result = await validator.validate(maxLengthName);
        expect(result.isValid).toBe(true);
      });
    });
  });
});
