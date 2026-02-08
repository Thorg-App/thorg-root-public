/**
 * Validation result for quick input
 */
export interface AsgardValidationResult {
  /** Value that we were validating. */
  value: string;

  /** Whether the input is valid */
  isValid: boolean;

  /** Error message if validation failed */
  message?: string;
}
