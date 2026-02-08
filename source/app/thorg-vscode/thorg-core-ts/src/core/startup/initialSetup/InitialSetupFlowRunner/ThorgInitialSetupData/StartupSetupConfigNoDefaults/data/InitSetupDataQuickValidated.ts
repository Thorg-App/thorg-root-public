import { StartupSetupConfigNoDefaults } from './StartupSetupConfigNoDefaults';
import { ValidationIssue } from '../storeL2/impl/InitSetupPersistableFilteringValidator';

export class InitSetupDataQuickValidated {
  constructor(
    public readonly validated: StartupSetupConfigNoDefaults,
    public readonly issues: ValidationIssue[] = []
  ) {}

  passedQuickValidation() {
    return this.issues.length === 0;
  }

  hadValidationIssues() {
    return this.issues.length > 0;
  }
}
