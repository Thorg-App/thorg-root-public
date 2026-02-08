import { AsgardInputValidator } from '../../AsgardInputValidator';
import { AsgardValidationResult } from '../../../data';

/** Maximum allowed file name length (cross-platform safe limit) */
const MAX_FILE_NAME_LENGTH = 255;

/** Characters not allowed in file names on Windows/macOS/Linux */
const INVALID_CHARS_REGEX = /[<>:"/\\|?*]/;

/** Reserved Windows file names (case-insensitive) */
const WINDOWS_RESERVED_NAMES = new Set([
  'CON',
  'PRN',
  'AUX',
  'NUL',
  'COM1',
  'COM2',
  'COM3',
  'COM4',
  'COM5',
  'COM6',
  'COM7',
  'COM8',
  'COM9',
  'LPT1',
  'LPT2',
  'LPT3',
  'LPT4',
  'LPT5',
  'LPT6',
  'LPT7',
  'LPT8',
  'LPT9',
]);

/**
 * Validates input strings for valid cross-platform file/folder names.
 *
 * Validation rules:
 * - Non-empty after trim
 * - No spaces (vault names should be space-free for path safety)
 * - No characters: < > : " / \ | ? *
 * - No reserved Windows names: CON, PRN, AUX, NUL, COM1-9, LPT1-9
 * - Maximum length of 255 characters
 */
export class AsgardFileNameValidator implements AsgardInputValidator {
  async validate(value: string): Promise<AsgardValidationResult> {
    const trimmed = value.trim();

    // Check empty
    if (trimmed.length === 0) {
      return {
        value,
        isValid: false,
        message: 'Vault name cannot be empty',
      };
    }

    // Check for spaces
    if (/\s/.test(trimmed)) {
      return {
        value,
        isValid: false,
        message: 'Vault name cannot contain spaces',
      };
    }

    // Check for invalid characters
    if (INVALID_CHARS_REGEX.test(trimmed)) {
      return {
        value,
        isValid: false,
        message: 'Vault name cannot contain: < > : " / \\ | ? *',
      };
    }

    // Check for Windows reserved names
    const upperName = trimmed.toUpperCase();
    if (WINDOWS_RESERVED_NAMES.has(upperName)) {
      return {
        value,
        isValid: false,
        message: `'${trimmed}' is a reserved system name`,
      };
    }

    // Check length
    if (trimmed.length > MAX_FILE_NAME_LENGTH) {
      return {
        value,
        isValid: false,
        message: `Vault name cannot exceed ${MAX_FILE_NAME_LENGTH} characters`,
      };
    }

    return {
      value: trimmed,
      isValid: true,
    };
  }
}
