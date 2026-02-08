import { InitSetupDataQuickValidated, StartupSetupConfigNoDefaults } from '../data';

export interface InitSetupDataQuickValidatedStore {
  writeQuickValidated(
    startupSetupConfigNoDefaults: StartupSetupConfigNoDefaults
  ): Promise<StartupSetupConfigNoDefaults>;

  readFilteringToQuickValidated(): Promise<InitSetupDataQuickValidated>;
}
