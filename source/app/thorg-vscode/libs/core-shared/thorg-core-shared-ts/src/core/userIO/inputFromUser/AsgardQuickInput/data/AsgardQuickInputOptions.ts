import { AsgardInputValidator } from '../../common/AsgardInputValidator/AsgardInputValidator';
import { AsgardOnValidationChange } from '../../common/AsgardInputValidator/AsgardOnValidationChange';

/**
 * Options for quick input operations
 */
export interface AsgardQuickInputOptions {
  /** Title shown in the input box */
  title?: string;

  /** Prompt text describing what to enter */
  prompt: string;

  /** Default value to pre-populate */
  defaultValue?: string;

  /** Placeholder text shown when input is empty */
  placeholder?: string;

  /** Whether input should be treated as password (hidden) */
  password?: boolean;

  /** Whether operation can be cancelled */
  cancellable?: boolean;

  /** Optional validator for input values */
  validator?: AsgardInputValidator;

  onValidationChange?: AsgardOnValidationChange;
}
