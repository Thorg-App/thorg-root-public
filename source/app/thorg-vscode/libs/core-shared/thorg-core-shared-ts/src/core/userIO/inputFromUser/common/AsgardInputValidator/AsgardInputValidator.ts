import { AsgardValidationResult } from '../data';

/**
 * Interface for validating quick input values
 */
export interface AsgardInputValidator {
  /**
   * Validate an input value
   *
   * @param value - The input value to validate
   * @returns Promise resolving to validation result
   */
  validate(value: string): Promise<AsgardValidationResult>;
}

/**
 * No-op implementation that accepts all input
 */
export class NoOpAsgardQuickInputValidator implements AsgardInputValidator {
  async validate(_value: string): Promise<AsgardValidationResult> {
    return { value: _value, isValid: true };
  }
}
