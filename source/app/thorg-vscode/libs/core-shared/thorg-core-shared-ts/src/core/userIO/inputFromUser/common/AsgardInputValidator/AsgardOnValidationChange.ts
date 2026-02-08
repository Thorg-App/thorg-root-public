import { AsgardValidationResult } from '../data';

export interface AsgardOnValidationChange {
  onValid: (validationResult: AsgardValidationResult) => Promise<void>;

  onInvalid: (validationResult: AsgardValidationResult) => Promise<void>;
}
