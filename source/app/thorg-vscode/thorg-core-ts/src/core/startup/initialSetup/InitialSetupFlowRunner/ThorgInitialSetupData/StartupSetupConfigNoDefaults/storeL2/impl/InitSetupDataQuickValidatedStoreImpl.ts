import { UserNotifierL1 } from '../../../../../../../userIO';
import { InitSetupPersistableFilteringValidator } from './InitSetupPersistableFilteringValidator';
import {
  InitSetupDataQuickValidated,
  StartupSetupConfigNoDefaults,
  StartupSetupConfigNoDefaultsStore,
} from '../../index';
import { InitSetupDataQuickValidatedStore } from '../InitSetupDataQuickValidatedStore';
import { ThorgBaseError, Val, ValType } from '@thorg/core-shared';

export class InitSetupDataQuickValidatedStoreImpl implements InitSetupDataQuickValidatedStore {
  constructor(
    private readonly storeL1: StartupSetupConfigNoDefaultsStore,
    private readonly userNotifierL1: UserNotifierL1
  ) {}

  private readonly validator: InitSetupPersistableFilteringValidator =
    new InitSetupPersistableFilteringValidator();

  async writeQuickValidated(data: StartupSetupConfigNoDefaults) {
    await this.performQuickValidation(data);

    await this.storeL1.writeUnchecked(data);

    return data;
  }

  private async performQuickValidation(data: StartupSetupConfigNoDefaults) {
    const validated = await this.validator.onlyAllowValidValuesThroughQuickValidation(data);

    if (validated.hadValidationIssues()) {
      throw new ThorgBaseError({
        message: 'Attempted to write initial setup data that does not pass quick validation',
        values: validated.issues.map((issue) => new Val(issue.message, ValType.ISSUE_MESSAGE)),
      });
    }
  }

  async readFilteringToQuickValidated(): Promise<InitSetupDataQuickValidated> {
    const raw = await this.readInitialSetupData();

    return this.validator.onlyAllowValidValuesThroughQuickValidation(raw);
  }

  private async readInitialSetupData(): Promise<StartupSetupConfigNoDefaults> {
    return await this.storeL1.readUnchecked();
  }
}
